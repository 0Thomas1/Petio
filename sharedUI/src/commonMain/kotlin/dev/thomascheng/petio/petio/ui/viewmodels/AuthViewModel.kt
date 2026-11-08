package dev.thomascheng.petio.petio.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.thomascheng.petio.petio.data.auth.AuthRepository
import dev.thomascheng.petio.petio.data.auth.AuthState
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class AuthViewModel(private val authRepository: AuthRepository) : ViewModel() {

    val authState: StateFlow<AuthState> = authRepository.authState

    fun signIn(email: String, pass: String) {
        viewModelScope.launch {
            authRepository.signIn(email, pass)
        }
    }

    fun signUp(email: String, pass: String) {
        viewModelScope.launch {
            authRepository.signUp(email, pass)
        }
    }

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
        }
    }

    fun deactivateAccount() {
        viewModelScope.launch {
            authRepository.deactivateAccount()
        }
    }

    fun reactivateAccount() {
        viewModelScope.launch {
            authRepository.reactivateAccount()
        }
    }

    fun resetPassword(email: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val result = authRepository.resetPasswordForEmail(email)
            onResult(result.isSuccess)
        }
    }

    fun checkCurrentSession() {
        authRepository.checkCurrentSession()
    }
}
