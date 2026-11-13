package dev.thomascheng.petio.petio.data.auth

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AuthRepositoryTest {

    @Test
    fun testInitialAuthStateIsUnauthenticated() = runTest {
        val authRepo = AuthRepository(client = null)
        assertEquals(AuthState.Unauthenticated, authRepo.authState.value)
    }

    @Test
    fun testMockSignInChangesAuthState() = runTest {
        val authRepo = AuthRepository(client = null)
        val result = authRepo.signInMock("test@example.com", "password123")
        assertTrue(result.isSuccess)
        val state = authRepo.authState.value
        assertTrue(state is AuthState.Authenticated)
        assertEquals("test@example.com", state.email)
    }

    @Test
    fun testSignOutResetsToUnauthenticated() = runTest {
        val authRepo = AuthRepository(client = null)
        authRepo.signInMock("test@example.com", "password123")
        assertTrue(authRepo.authState.value is AuthState.Authenticated)

        val result = authRepo.signOut()
        assertTrue(result.isSuccess)
        assertEquals(AuthState.Unauthenticated, authRepo.authState.value)
    }

    @Test
    fun testCancelVerificationPollingResetsToUnauthenticated() = runTest {
        val authRepo = AuthRepository(client = null)
        authRepo.cancelVerificationPolling()
        assertEquals(AuthState.Unauthenticated, authRepo.authState.value)
    }

    @Test
    fun testDeactivateAndReactivateStateTransitions() = runTest {
        val authRepo = AuthRepository(client = null)
        authRepo.signInMock("test@example.com", "password123")
        
        val deactResult = authRepo.deactivateAccountMock()
        assertTrue(deactResult.isSuccess)
        assertTrue(authRepo.authState.value is AuthState.Deactivated)

        val reactResult = authRepo.reactivateAccountMock()
        assertTrue(reactResult.isSuccess)
        assertTrue(authRepo.authState.value is AuthState.Authenticated)
    }

    @Test
    fun testDeactivatedUserSignInEmitsDeactivatedState() = runTest {
        val authRepo = AuthRepository(client = null)
        authRepo.simulateSignIn(email = "deactivated@example.com", isActive = false)
        assertTrue(authRepo.authState.value is AuthState.Deactivated)
    }
}
