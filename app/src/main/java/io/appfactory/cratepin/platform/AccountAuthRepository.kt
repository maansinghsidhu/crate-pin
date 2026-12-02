package io.appfactory.cratepin.platform

import android.app.Activity
import kotlinx.coroutines.flow.StateFlow

enum class AuthMethod(val label: String) {
    GOOGLE("Google"),
    EMAIL_PASSWORD("Email & Password"),
    LOCAL("Local Profile"),
}

sealed interface AccountState {
    data object SignedOut : AccountState

    data class SignedIn(
        val uid: String,
        val displayName: String,
        val email: String,
        val provider: String,
        val isPreviewSession: Boolean = false,
        val authMethod: AuthMethod = AuthMethod.LOCAL,
    ) : AccountState
}

sealed interface DeleteAccountResult {
    data object Deleted : DeleteAccountResult

    data class RequiresRecentLogin(val authMethod: AuthMethod, val message: String) : DeleteAccountResult

    data class Failure(val message: String) : DeleteAccountResult
}

/**
 * Optional Google OAuth + Email/Password Firebase Auth abstraction.
 * Never blocks offline-first launch; `foss` uses local-only profile storage and
 * `play` uses Credential Manager + tenant-isolated Firebase Auth (with preview fallback until configured).
 */
interface AccountAuthRepository {
    val accountState: StateFlow<AccountState>
    val isFirebaseConfigured: Boolean
    val supportsCloudAccounts: Boolean

    suspend fun signIn(activity: Activity? = null): Result<AccountState.SignedIn> = signInWithGoogle(activity)

    suspend fun signInWithGoogle(activity: Activity? = null): Result<AccountState.SignedIn>

    suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn>

    suspend fun createAccountWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn>

    suspend fun sendPasswordReset(email: String): Result<Unit>

    suspend fun reauthenticateWithGoogle(activity: Activity? = null): Result<Unit>

    suspend fun reauthenticateWithEmail(password: String): Result<Unit>

    suspend fun signOut()

    suspend fun deleteAccount(onBeforeDeleteAuthUser: suspend (uid: String) -> Result<Unit>): DeleteAccountResult
}
