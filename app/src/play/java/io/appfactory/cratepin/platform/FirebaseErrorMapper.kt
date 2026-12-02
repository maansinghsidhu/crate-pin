package io.appfactory.cratepin.platform

import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException

/**
 * Maps Firebase Auth, Credential Manager, and Firestore exceptions into clear,
 * user-friendly copy without leaking raw exception names or stack traces.
 */
object FirebaseErrorMapper {
    fun authMessage(error: Throwable, fallback: String): String = when (error) {
        is GetCredentialCancellationException -> "Sign-in was cancelled."
        is NoCredentialException ->
            "No Google account was found on this device. Use Email & Password or Continue Offline."
        is FirebaseAuthRecentLoginRequiredException ->
            "For your security, please verify your sign-in before deleting your account."
        is FirebaseAuthWeakPasswordException ->
            "Choose a stronger password with at least 8 characters."
        is FirebaseAuthInvalidCredentialsException ->
            "Check your email address and password and try again."
        is FirebaseAuthInvalidUserException ->
            "No CratePin account matches that email, or it has been disabled."
        is FirebaseAuthUserCollisionException ->
            "An account with this email already exists. Try signing in instead."
        is FirebaseNetworkException ->
            "You appear to be offline. Connect to the internet or Continue Offline."
        is FirebaseAuthException -> mapAuthCode(error.errorCode, fallback)
        else -> fallback
    }

    fun firestoreMessage(error: Throwable, fallback: String): String = when (error) {
        is FirebaseNetworkException ->
            "Could not reach cloud sync while offline. Your local vault remains safe on this device."
        is FirebaseFirestoreException ->
            when (error.code) {
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED,
                -> "Cloud sync is temporarily unavailable offline. Local data is safe."
                FirebaseFirestoreException.Code.PERMISSION_DENIED,
                FirebaseFirestoreException.Code.UNAUTHENTICATED,
                -> "Please sign in again to sync with your CratePin cloud backup."
                else -> fallback
            }
        else -> fallback
    }

    private fun mapAuthCode(code: String, fallback: String): String = when (code) {
        "ERROR_INVALID_EMAIL" -> "Enter a valid email address."
        "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" -> "Incorrect email or password."
        "ERROR_USER_NOT_FOUND" -> "No account found with that email address."
        "ERROR_EMAIL_ALREADY_IN_USE" -> "An account with this email already exists."
        "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Wait a moment and try again."
        "ERROR_OPERATION_NOT_ALLOWED" -> "This sign-in method is not enabled right now."
        "ERROR_NETWORK_REQUEST_FAILED" -> "Network error. Check your connection or Continue Offline."
        else -> fallback
    }
}
