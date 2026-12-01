package com.pim.wspolnemieszkanie.ui.login

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
    var errorMessage by mutableStateOf<String?>(null)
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
            errorMessage = "Podaj e-mail i hasło"
            return
        }
        signIn { repository.login(email.trim(), password) }
    }

    fun register(name: String, email: String, password: String, repeatedPassword: String) {
        if (name.isBlank()) {
            errorMessage = "Podaj imię"
            return
        }
        if (email.isBlank() || password.isEmpty()) {
            errorMessage = "Podaj e-mail i hasło"
            return
        }
        if (password != repeatedPassword) {
            errorMessage = "Hasła nie są takie same"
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

    private fun message(error: AuthError): String = when (error) {
        AuthError.WEAK_PASSWORD -> "Hasło musi mieć co najmniej 6 znaków"
        AuthError.INVALID_CREDENTIALS -> "Nieprawidłowy e-mail lub hasło"
        AuthError.EMAIL_TAKEN -> "Konto z tym adresem już istnieje"
        AuthError.NO_NETWORK -> "Brak połączenia z internetem"
        AuthError.TOO_MANY_REQUESTS -> "Zbyt wiele prób, spróbuj ponownie później"
        AuthError.UNKNOWN -> "Coś poszło nie tak, spróbuj ponownie"
    }
}
