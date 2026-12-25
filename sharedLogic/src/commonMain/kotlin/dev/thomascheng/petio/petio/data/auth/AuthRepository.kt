package dev.thomascheng.petio.petio.data.auth

import dev.thomascheng.petio.petio.data.supabase.SupabaseConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.SignOutScope
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import dev.thomascheng.petio.petio.util.currentIsoTimestamp
import kotlinx.serialization.Serializable
import kotlin.concurrent.Volatile

sealed class AuthState {
    data object Unauthenticated : AuthState()
    data object Loading : AuthState()
    data class Authenticated(val userId: String, val email: String) : AuthState()
    data class Deactivated(val userId: String, val email: String) : AuthState()
    data class NeedsEmailConfirmation(val email: String, val pass: String) : AuthState()
    data class Error(val message: String) : AuthState()
}

@Serializable
private data class ProfileUpdate(
    val is_active: Boolean,
    val deactivated_at: String?
)

class AuthRepository(private val client: SupabaseClient? = null) {

    companion object {
        fun create(): AuthRepository = AuthRepository(SupabaseConfig.client)
    }

    private val _authState = MutableStateFlow<AuthState>(AuthState.Loading)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()
    private var confirmationJob: Job? = null
    private var sessionCheckJob: Job? = null
    @Volatile
    private var authGeneration: Long = 0L

    private fun isCurrentSessionAndGeneration(c: SupabaseClient, expectedUserId: String, expectedGen: Long): Boolean {
        if (authGeneration != expectedGen) return false
        return runCatching { c.auth.currentUserOrNull()?.id }.getOrNull() == expectedUserId
    }

    private fun formatAuthError(err: Throwable, fallback: String): String {
        val raw = err.message.orEmpty()
        val lower = raw.lowercase()
        return when {
            "invalid_credentials" in lower || "invalid login credentials" in lower ->
                "Invalid email or password. If you don't have an account yet, switch to Create Account."
            "email_not_confirmed" in lower || "email not confirmed" in lower ->
                "Please confirm your email address using the link we sent you before signing in."
            "user_already_exists" in lower || "already registered" in lower ->
                "An account with this email already exists. Try signing in instead."
            "weak_password" in lower ->
                "Please choose a stronger password (at least 6 characters)."
            "rate_limit" in lower || "too many requests" in lower ->
                "Too many attempts. Please wait a moment and try again."
            "unable to resolve host" in lower || "network" in lower || "offline" in lower || "timed out" in lower ->
                "Network error. Check your internet connection or use Continue as Guest."
            else -> raw.lineSequence().firstOrNull()?.take(140)?.ifBlank { fallback } ?: fallback
        }
    }

    init {
        val c = client
        if (c == null) {
            _authState.value = AuthState.Unauthenticated
        } else {
            val authPlugin = runCatching { c.auth }.getOrNull()
            if (authPlugin == null) {
                _authState.value = AuthState.Unauthenticated
            } else {
                CoroutineScope(Dispatchers.Default).launch {
                    authPlugin.sessionStatus.collect { status ->
                    when (status) {
                        is SessionStatus.Authenticated -> {
                            val user = authPlugin.currentUserOrNull()
                            if (user != null) {
                                val gen = authGeneration
                                val activeResult = runCatching { fetchProfileIsActive(c, user.id) }
                                if (!isCurrentSessionAndGeneration(c, user.id, gen)) return@collect
                                activeResult.fold(
                                    onSuccess = { isActive ->
                                        _authState.value = if (!isActive) {
                                            AuthState.Deactivated(user.id, user.email ?: "")
                                        } else {
                                            AuthState.Authenticated(user.id, user.email ?: "")
                                        }
                                    },
                                    onFailure = { err ->
                                        if (_authState.value !is AuthState.Deactivated) {
                                            _authState.value = AuthState.Error(err.message ?: "Failed to verify account status")
                                        }
                                    }
                                )
                            } else {
                                _authState.value = AuthState.Unauthenticated
                            }
                        }
                        is SessionStatus.NotAuthenticated -> {
                            _authState.value = AuthState.Unauthenticated
                        }
                        is SessionStatus.RefreshFailure -> {
                            val user = authPlugin.currentUserOrNull()
                            if (user == null) {
                                _authState.value = AuthState.Unauthenticated
                            } else if (_authState.value !is AuthState.Deactivated) {
                                val gen = authGeneration
                                val activeResult = runCatching { fetchProfileIsActive(c, user.id) }
                                if (!isCurrentSessionAndGeneration(c, user.id, gen)) return@collect
                                activeResult.onSuccess { isActive ->
                                    _authState.value = if (!isActive) {
                                        AuthState.Deactivated(user.id, user.email ?: "")
                                    } else {
                                        AuthState.Authenticated(user.id, user.email ?: "")
                                    }
                                }.onFailure { err ->
                                    _authState.value = AuthState.Error(err.message ?: "Failed to verify account status")
                                }
                            }
                        }
                        is SessionStatus.Initializing -> {
                            _authState.value = AuthState.Loading
                        }
                    }
                    }
                }
            }
        }
    }

    suspend fun signUp(email: String, pass: String): Result<Unit> {
        val c = client ?: return Result.failure(IllegalStateException("SupabaseClient not configured"))
        return runCatching {
            _authState.value = AuthState.Loading
            c.auth.signUpWith(Email) {
                this.email = email
                this.password = pass
            }
            val user = c.auth.currentUserOrNull()
            val session = c.auth.currentSessionOrNull()
            if (user != null && session != null) {
                _authState.value = AuthState.Authenticated(user.id, user.email ?: email)
            } else {
                // Email confirmation required by Supabase
                _authState.value = AuthState.NeedsEmailConfirmation(email, pass)
                startVerificationPolling(email, pass)
            }
        }.onFailure { err ->
            println("PetioAuth signUp error: ${err::class.simpleName}: ${err.message}")
            _authState.value = AuthState.Error(formatAuthError(err, "Could not create account. Please try again."))
        }
    }

    fun startVerificationPolling(email: String, pass: String) {
        confirmationJob?.cancel()
        val c = client ?: return
        val gen = authGeneration
        confirmationJob = CoroutineScope(Dispatchers.Default).launch {
            while (isActive && authGeneration == gen) {
                delay(3000)
                val result = runCatching {
                    c.auth.signInWith(Email) {
                        this.email = email
                        this.password = pass
                    }
                }
                if (!isActive || authGeneration != gen) break
                if (result.isSuccess) {
                    val user = c.auth.currentUserOrNull()
                    if (user != null) {
                        val activeResult = runCatching { fetchProfileIsActive(c, user.id) }
                        if (!isActive || !isCurrentSessionAndGeneration(c, user.id, gen)) break
                        activeResult.onSuccess { profileActive ->
                            _authState.value = if (!profileActive) {
                                AuthState.Deactivated(user.id, user.email ?: email)
                            } else {
                                AuthState.Authenticated(user.id, user.email ?: email)
                            }
                        }.onFailure { err ->
                            if (err is CancellationException) throw err
                            if (_authState.value !is AuthState.Deactivated) {
                                _authState.value = AuthState.Error(err.message ?: "Failed to verify account status")
                            }
                        }
                        break
                    }
                }
            }
        }
    }

    fun cancelVerificationPolling() {
        confirmationJob?.cancel()
        _authState.value = AuthState.Unauthenticated
    }

    suspend fun resendConfirmationEmail(email: String, pass: String): Result<Unit> {
        val c = client ?: return Result.failure(IllegalStateException("SupabaseClient not configured"))
        return runCatching {
            c.auth.signUpWith(Email) {
                this.email = email
                this.password = pass
            }
        }
    }

    suspend fun signIn(email: String, pass: String): Result<Unit> {
        val c = client ?: return Result.failure(IllegalStateException("SupabaseClient not configured"))
        authGeneration++
        val gen = authGeneration
        confirmationJob?.cancel()
        sessionCheckJob?.cancel()
        return runCatching {
            _authState.value = AuthState.Loading
            c.auth.signInWith(Email) {
                this.email = email
                this.password = pass
            }
            val user = c.auth.currentUserOrNull() ?: error("User not found after sign in")
            val isActive = fetchProfileIsActive(c, user.id)
            if (!isCurrentSessionAndGeneration(c, user.id, gen)) return@runCatching

            if (!isActive) {
                _authState.value = AuthState.Deactivated(user.id, user.email ?: email)
            } else {
                _authState.value = AuthState.Authenticated(user.id, user.email ?: email)
            }
        }.onFailure { err ->
            if (err is CancellationException) throw err
            println("PetioAuth signIn error: ${err::class.simpleName}: ${err.message}")
            if (authGeneration == gen) {
                _authState.value = AuthState.Error(formatAuthError(err, "Sign in failed. Please try again."))
            }
        }
    }

    suspend fun signOut(): Result<Unit> {
        authGeneration++
        confirmationJob?.cancel()
        sessionCheckJob?.cancel()
        return runCatching {
            val c = client
            if (c != null) {
                val hasSession = runCatching { c.auth.currentSessionOrNull() != null }.getOrDefault(false)
                if (hasSession) {
                    val remoteSignOut = runCatching { c.auth.signOut() }
                    if (remoteSignOut.isFailure) {
                        runCatching { c.auth.clearSession() }
                    }
                }
            }
            _authState.value = AuthState.Unauthenticated
        }
    }

    suspend fun deactivateAccount(): Result<Unit> {
        val current = _authState.value
        if (current !is AuthState.Authenticated) {
            return Result.failure(IllegalStateException("Must be authenticated to deactivate"))
        }
        authGeneration++
        sessionCheckJob?.cancel()
        return runCatching {
            if (client != null) {
                client.postgrest["profiles"].update(
                    ProfileUpdate(is_active = false, deactivated_at = currentIsoTimestamp())
                ) {
                    filter {
                        eq("id", current.userId)
                    }
                }
            }
            _authState.value = AuthState.Deactivated(current.userId, current.email)
        }
    }

    suspend fun reactivateAccount(): Result<Unit> {
        val current = _authState.value
        if (current !is AuthState.Deactivated) {
            return Result.failure(IllegalStateException("Must be deactivated to reactivate"))
        }
        return runCatching {
            if (client != null) {
                client.postgrest["profiles"].update(
                    ProfileUpdate(is_active = true, deactivated_at = null)
                ) {
                    filter {
                        eq("id", current.userId)
                    }
                }
            }
            _authState.value = AuthState.Authenticated(current.userId, current.email)
        }
    }

    suspend fun resetPasswordForEmail(email: String): Result<Unit> {
        val c = client ?: return Result.failure(IllegalStateException("SupabaseClient not configured"))
        return runCatching {
            c.auth.resetPasswordForEmail(email)
        }
    }

    fun checkCurrentSession() {
        val current = _authState.value
        if (current is AuthState.Deactivated || current is AuthState.Error || current is AuthState.Loading) {
            return
        }
        val c = client ?: return
        if (runCatching { c.auth.currentUserOrNull() }.getOrNull() == null) return
        sessionCheckJob?.cancel()
        sessionCheckJob = CoroutineScope(Dispatchers.Default).launch {
            refreshAccountStatus()
        }
    }

    suspend fun refreshAccountStatus(): Result<Unit> {
        val c = client ?: return Result.success(Unit)
        val gen = authGeneration
        val user = runCatching { c.auth.currentUserOrNull() }.getOrNull() ?: run {
            if (authGeneration == gen) {
                _authState.value = AuthState.Unauthenticated
            }
            return Result.success(Unit)
        }
        return runCatching {
            val isActive = fetchProfileIsActive(c, user.id)
            if (!isCurrentSessionAndGeneration(c, user.id, gen)) return@runCatching
            _authState.value = if (!isActive) {
                AuthState.Deactivated(user.id, user.email ?: "")
            } else {
                AuthState.Authenticated(user.id, user.email ?: "")
            }
        }.onFailure { err ->
            if (err is CancellationException) throw err
            if (isCurrentSessionAndGeneration(c, user.id, gen) && _authState.value !is AuthState.Deactivated) {
                _authState.value = AuthState.Error(err.message ?: "Failed to verify account status")
            }
        }
    }

    private suspend fun fetchProfileIsActive(c: SupabaseClient, userId: String): Boolean {
        val profile = c.postgrest["profiles"]
            .select {
                filter { eq("id", userId) }
            }
            .decodeSingleOrNull<ProfileUpdate>()
        return profile?.is_active ?: true
    }

    // Test helpers
    fun signInMock(email: String, pass: String): Result<Unit> {
        _authState.value = AuthState.Authenticated("mock-user-1", email)
        return Result.success(Unit)
    }

    fun deactivateAccountMock(): Result<Unit> {
        val current = _authState.value as? AuthState.Authenticated ?: return Result.failure(IllegalStateException())
        _authState.value = AuthState.Deactivated(current.userId, current.email)
        return Result.success(Unit)
    }

    fun reactivateAccountMock(): Result<Unit> {
        val current = _authState.value as? AuthState.Deactivated ?: return Result.failure(IllegalStateException())
        _authState.value = AuthState.Authenticated(current.userId, current.email)
        return Result.success(Unit)
    }

    fun simulateSignIn(email: String, isActive: Boolean): Result<Unit> {
        _authState.value = if (isActive) {
            AuthState.Authenticated("user-sim", email)
        } else {
            AuthState.Deactivated("user-sim", email)
        }
        return Result.success(Unit)
    }
}
