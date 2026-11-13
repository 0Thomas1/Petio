package dev.thomascheng.petio.petio.data.auth

import dev.thomascheng.petio.petio.data.supabase.SupabaseConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.serialization.Serializable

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

    init {
        if (client == null) {
            _authState.value = AuthState.Unauthenticated
        }
        CoroutineScope(Dispatchers.Default).launch {
            if (client == null) {
                _authState.value = AuthState.Unauthenticated
            } else {
                client.auth.sessionStatus.collect { status ->
                    when (status) {
                        is SessionStatus.Authenticated -> {
                            val user = client.auth.currentUserOrNull()
                            if (user != null) {
                                val profile = runCatching {
                                    client.postgrest["profiles"]
                                        .select {
                                            filter { eq("id", user.id) }
                                        }
                                        .decodeSingleOrNull<ProfileUpdate>()
                                }.getOrNull()

                                if (profile != null && !profile.is_active) {
                                    _authState.value = AuthState.Deactivated(user.id, user.email ?: "")
                                } else {
                                    _authState.value = AuthState.Authenticated(user.id, user.email ?: "")
                                }
                            } else {
                                _authState.value = AuthState.Unauthenticated
                            }
                        }
                        is SessionStatus.NotAuthenticated -> {
                            _authState.value = AuthState.Unauthenticated
                        }
                        is SessionStatus.RefreshFailure -> {
                            val user = client.auth.currentUserOrNull()
                            if (user != null) {
                                _authState.value = AuthState.Authenticated(user.id, user.email ?: "")
                            } else {
                                _authState.value = AuthState.Unauthenticated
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
        }.onFailure {
            _authState.value = AuthState.Error(it.message ?: "Sign up failed")
        }
    }

    fun startVerificationPolling(email: String, pass: String) {
        confirmationJob?.cancel()
        val c = client ?: return
        confirmationJob = CoroutineScope(Dispatchers.Default).launch {
            while (isActive) {
                delay(3000)
                val result = runCatching {
                    c.auth.signInWith(Email) {
                        this.email = email
                        this.password = pass
                    }
                }
                if (result.isSuccess) {
                    val user = c.auth.currentUserOrNull()
                    if (user != null) {
                        _authState.value = AuthState.Authenticated(user.id, user.email ?: email)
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
        return runCatching {
            _authState.value = AuthState.Loading
            c.auth.signInWith(Email) {
                this.email = email
                this.password = pass
            }
            val user = c.auth.currentUserOrNull() ?: error("User not found after sign in")
            // Check if profile is soft-deactivated
            val profile = runCatching {
                c.postgrest["profiles"]
                    .select {
                        filter { eq("id", user.id) }
                    }
                    .decodeSingleOrNull<ProfileUpdate>()
            }.getOrNull()

            if (profile != null && !profile.is_active) {
                _authState.value = AuthState.Deactivated(user.id, user.email ?: email)
            } else {
                _authState.value = AuthState.Authenticated(user.id, user.email ?: email)
            }
        }.onFailure {
            _authState.value = AuthState.Error(it.message ?: "Sign in failed")
        }
    }

    suspend fun signOut(): Result<Unit> {
        return runCatching {
            client?.auth?.signOut()
            _authState.value = AuthState.Unauthenticated
        }
    }

    suspend fun deactivateAccount(): Result<Unit> {
        val current = _authState.value
        if (current !is AuthState.Authenticated) {
            return Result.failure(IllegalStateException("Must be authenticated to deactivate"))
        }
        return runCatching {
            if (client != null) {
                client.postgrest["profiles"].update(
                    ProfileUpdate(is_active = false, deactivated_at = Clock.System.now().toString())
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
        val user = client?.auth?.currentUserOrNull()
        if (user != null) {
            _authState.value = AuthState.Authenticated(user.id, user.email ?: "")
        }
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
