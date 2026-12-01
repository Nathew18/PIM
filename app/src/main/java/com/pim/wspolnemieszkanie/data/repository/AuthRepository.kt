package com.pim.wspolnemieszkanie.data.repository

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.UserProfileChangeRequest
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

enum class AuthError {
    WEAK_PASSWORD,
    INVALID_CREDENTIALS,
    EMAIL_TAKEN,
    NO_NETWORK,
    TOO_MANY_REQUESTS,
    UNKNOWN,
}

sealed interface SignInResult {
    data object Success : SignInResult
    data class Error(val reason: AuthError) : SignInResult
}

interface AuthRepository {
    val currentUserId: String?

    // null, gdy konto nie ma imienia ani e-maila.
    val currentUserName: String?

    fun observeUserId(): Flow<String?>
    suspend fun login(email: String, password: String): SignInResult
    suspend fun register(name: String, email: String, password: String): SignInResult
    fun logout()
}

class FirebaseAuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
) : AuthRepository {

    override val currentUserId: String?
        get() = auth.currentUser?.uid

    override val currentUserName: String?
        get() {
            val user = auth.currentUser
            return user?.displayName?.takeIf { it.isNotBlank() } ?: user?.email
        }

    override fun observeUserId(): Flow<String?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.uid) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    override suspend fun login(email: String, password: String): SignInResult = signIn {
        auth.signInWithEmailAndPassword(email, password).await()
    }

    override suspend fun register(name: String, email: String, password: String): SignInResult = signIn {
        val user = auth.createUserWithEmailAndPassword(email, password).await().user
        val profile = UserProfileChangeRequest.Builder().setDisplayName(name).build()
        // Błąd zapisu imienia nie cofa rejestracji, wtedy w mieszkaniu pojawi się e-mail.
        try {
            user?.updateProfile(profile)?.await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    override fun logout() {
        auth.signOut()
    }

    private suspend fun signIn(block: suspend () -> Unit): SignInResult = try {
        block()
        SignInResult.Success
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        SignInResult.Error(e.toAuthError())
    }

    private fun Exception.toAuthError(): AuthError = when (this) {
        // Słabe hasło musi być przed złymi danymi, bo dziedziczy po tym wyjątku.
        is FirebaseAuthWeakPasswordException -> AuthError.WEAK_PASSWORD
        is FirebaseAuthInvalidCredentialsException,
        is FirebaseAuthInvalidUserException -> AuthError.INVALID_CREDENTIALS
        is FirebaseAuthUserCollisionException -> AuthError.EMAIL_TAKEN
        is FirebaseNetworkException -> AuthError.NO_NETWORK
        is FirebaseTooManyRequestsException -> AuthError.TOO_MANY_REQUESTS
        else -> AuthError.UNKNOWN
    }
}
