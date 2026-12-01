package com.pim.wspolnemieszkanie.ui.login

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pim.wspolnemieszkanie.R
import com.pim.wspolnemieszkanie.data.repository.AuthError
import com.pim.wspolnemieszkanie.data.repository.AuthRepository
import com.pim.wspolnemieszkanie.data.repository.FirebaseAuthRepository
import com.pim.wspolnemieszkanie.data.repository.SignInResult
import kotlinx.coroutines.launch

class AuthViewModel(
    private val repository: AuthRepository = FirebaseAuthRepository(),
) : ViewModel() {

    var isLoggedIn by mutableStateOf(repository.currentUserId != null)
        private set
    var isLoading by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<Int?>(null)
        private set

    // Konto istnieje już przed zapisaniem imienia, a do tego czasu nie wpuszczamy dalej,
    // bo mieszkanie zapisałoby e-mail zamiast imienia.
    private var isRegistering = false

    init {
        viewModelScope.launch {
            repository.observeUserId().collect { userId ->
                isLoggedIn = userId != null && !isRegistering
            }
        }
    }

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isEmpty()) {
            errorMessage = R.string.login_error_missing_credentials
            return
        }
        signIn { repository.login(email.trim(), password) }
    }

    fun register(name: String, email: String, password: String, repeatedPassword: String) {
        if (name.isBlank()) {
            errorMessage = R.string.login_error_missing_name
            return
        }
        if (email.isBlank() || password.isEmpty()) {
            errorMessage = R.string.login_error_missing_credentials
            return
        }
        if (password != repeatedPassword) {
            errorMessage = R.string.login_error_passwords_differ
            return
        }
        isRegistering = true
        signIn { repository.register(name.trim(), email.trim(), password) }
    }

    fun clearError() {
        errorMessage = null
    }

    private fun signIn(action: suspend () -> SignInResult) {
        isLoading = true
        errorMessage = null
        viewModelScope.launch {
            val result = action()
            isLoading = false
            isRegistering = false
            isLoggedIn = repository.currentUserId != null
            when (result) {
                is SignInResult.Success -> Unit
                is SignInResult.Error -> errorMessage = message(result.reason)
            }
        }
    }

    @StringRes
    private fun message(error: AuthError): Int = when (error) {
        AuthError.WEAK_PASSWORD -> R.string.login_error_weak_password
        AuthError.INVALID_CREDENTIALS -> R.string.login_error_invalid_credentials
        AuthError.EMAIL_TAKEN -> R.string.login_error_email_taken
        AuthError.NO_NETWORK -> R.string.login_error_no_network
        AuthError.TOO_MANY_REQUESTS -> R.string.login_error_too_many_requests
        AuthError.UNKNOWN -> R.string.login_error_unknown
    }
}
