package io.appfactory.cratepin.platform

import android.app.Activity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Zero-GMS, 100% FOSS local account repository for F-Droid and GitHub Releases.
 */
class PlatformAccountAuthRepository : AccountAuthRepository {
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()
    override val isFirebaseConfigured: Boolean = false
    override val supportsCloudAccounts: Boolean = false

    override suspend fun signInWithGoogle(activity: Activity?): Result<AccountState.SignedIn> {
        val local =
            AccountState.SignedIn(
                uid = "foss-local",
                displayName = "Local Profile",
                email = "offline@local.device",
                provider = "Local Vault (FOSS)",
                isPreviewSession = true,
                authMethod = AuthMethod.LOCAL,
            )
        _accountState.value = local
        return Result.success(local)
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> =
        Result.failure(UnsupportedOperationException("Cloud accounts are disabled in FOSS builds."))

    override suspend fun createAccountWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> =
        Result.failure(UnsupportedOperationException("Cloud accounts are disabled in FOSS builds."))

    override suspend fun sendPasswordReset(email: String): Result<Unit> =
        Result.failure(UnsupportedOperationException("Cloud accounts are disabled in FOSS builds."))

    override suspend fun reauthenticateWithGoogle(activity: Activity?): Result<Unit> = Result.success(Unit)

    override suspend fun reauthenticateWithEmail(password: String): Result<Unit> = Result.success(Unit)

    override suspend fun signOut() {
        _accountState.value = AccountState.SignedOut
    }

    override suspend fun deleteAccount(
        onBeforeDeleteAuthUser: suspend (uid: String) -> Result<Unit>,
    ): DeleteAccountResult {
        val current = _accountState.value as? AccountState.SignedIn
        if (current != null) {
            onBeforeDeleteAuthUser(current.uid)
        }
        _accountState.value = AccountState.SignedOut
        return DeleteAccountResult.Deleted
    }
}
