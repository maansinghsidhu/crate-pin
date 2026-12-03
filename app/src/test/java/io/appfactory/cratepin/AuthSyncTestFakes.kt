package io.appfactory.cratepin

import android.app.Activity
import io.appfactory.cratepin.platform.AccountAuthRepository
import io.appfactory.cratepin.platform.AccountState
import io.appfactory.cratepin.platform.AuthMethod
import io.appfactory.cratepin.platform.CloudSyncOutcome
import io.appfactory.cratepin.platform.CloudSyncRepository
import io.appfactory.cratepin.platform.CloudSyncSnapshotRequest
import io.appfactory.cratepin.platform.DeleteAccountResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class FakeAccountAuthRepository(private val callLog: MutableList<String> = mutableListOf()) :
    AccountAuthRepository {
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()
    override val isFirebaseConfigured: Boolean = true
    override val supportsCloudAccounts: Boolean = true

    var signInError: String? = null
    var createAccountError: String? = null
    var passwordResetError: String? = null
    var reauthError: String? = null
    var requireRecentLoginBeforeDelete: Boolean = false
    val resetEmailsSent: MutableList<String> = mutableListOf()
    val deletedAuthUids: MutableList<String> = mutableListOf()

    override suspend fun signInWithGoogle(activity: Activity?): Result<AccountState.SignedIn> {
        callLog.add("auth:signInGoogle")
        val signedIn =
            AccountState.SignedIn(
                uid = "uid-google-1",
                displayName = "Google User",
                email = "google@cratepin.dev",
                provider = "Google · Cloud Sync",
                authMethod = AuthMethod.GOOGLE,
            )
        _accountState.value = signedIn
        return Result.success(signedIn)
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> {
        callLog.add("auth:signInEmail:${email.trim()}")
        signInError?.let { return Result.failure(IllegalStateException(it)) }
        val cleanEmail = email.trim()
        val signedIn =
            AccountState.SignedIn(
                uid = "uid-email-1",
                displayName = cleanEmail.substringBefore('@').ifBlank { "CratePin User" },
                email = cleanEmail,
                provider = "Email & Password · Cloud Sync",
                authMethod = AuthMethod.EMAIL_PASSWORD,
            )
        _accountState.value = signedIn
        return Result.success(signedIn)
    }

    override suspend fun createAccountWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> {
        callLog.add("auth:createEmail:${email.trim()}")
        createAccountError?.let { return Result.failure(IllegalStateException(it)) }
        val cleanEmail = email.trim()
        val signedIn =
            AccountState.SignedIn(
                uid = "uid-email-new",
                displayName = displayName.trim().ifEmpty { cleanEmail.substringBefore('@') },
                email = cleanEmail,
                provider = "Email & Password · Cloud Sync",
                authMethod = AuthMethod.EMAIL_PASSWORD,
            )
        _accountState.value = signedIn
        return Result.success(signedIn)
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> {
        val cleanEmail = email.trim()
        callLog.add("auth:reset:$cleanEmail")
        passwordResetError?.let { return Result.failure(IllegalStateException(it)) }
        resetEmailsSent.add(cleanEmail)
        return Result.success(Unit)
    }

    override suspend fun reauthenticateWithGoogle(activity: Activity?): Result<Unit> {
        callLog.add("auth:reauthGoogle")
        reauthError?.let { return Result.failure(IllegalStateException(it)) }
        requireRecentLoginBeforeDelete = false
        return Result.success(Unit)
    }

    override suspend fun reauthenticateWithEmail(password: String): Result<Unit> {
        callLog.add("auth:reauthEmail")
        return when {
            reauthError != null -> Result.failure(IllegalStateException(reauthError))
            password.isBlank() -> Result.failure(IllegalArgumentException("Enter your password to verify."))
            else -> {
                requireRecentLoginBeforeDelete = false
                Result.success(Unit)
            }
        }
    }

    override suspend fun signOut() {
        callLog.add("auth:signOut")
        _accountState.value = AccountState.SignedOut
    }

    override suspend fun deleteAccount(
        onBeforeDeleteAuthUser: suspend (uid: String) -> Result<Unit>,
    ): DeleteAccountResult {
        val current = _accountState.value as? AccountState.SignedIn
        val outcome: DeleteAccountResult =
            if (current == null) {
                DeleteAccountResult.Deleted
            } else if (requireRecentLoginBeforeDelete) {
                callLog.add("auth:deleteRequiresReauth:${current.uid}")
                DeleteAccountResult.RequiresRecentLogin(
                    authMethod = current.authMethod,
                    message = "Please verify your ${current.authMethod.label} sign-in before deleting your account.",
                )
            } else {
                val cloudCleanup = onBeforeDeleteAuthUser(current.uid)
                if (cloudCleanup.isFailure) {
                    DeleteAccountResult.Failure(
                        cloudCleanup.exceptionOrNull()?.message ?: "Cloud cleanup failed.",
                    )
                } else {
                    callLog.add("auth:deleteUser:${current.uid}")
                    deletedAuthUids.add(current.uid)
                    _accountState.value = AccountState.SignedOut
                    DeleteAccountResult.Deleted
                }
            }
        return outcome
    }
}

internal class FakeCloudSyncRepository(private val callLog: MutableList<String> = mutableListOf()) :
    CloudSyncRepository {
    override val isCloudSyncSupported: Boolean = true
    val deletedUids: MutableList<String> = mutableListOf()
    var deleteCloudError: String? = null

    override suspend fun syncTenantMetadata(request: CloudSyncSnapshotRequest): Result<CloudSyncOutcome> {
        val uid = (request.accountState as? AccountState.SignedIn)?.uid ?: "offline"
        callLog.add("cloud:sync:$uid")
        val count = request.rooms.size + request.bins.size + request.breakers.size
        return Result.success(
            CloudSyncOutcome(
                syncedAtMs = 1_760_000_000_000L,
                destinationPath = "tenants/crate-pin/users/$uid",
                recordsSynced = count,
                summary = "Synced $count record(s) to cloud vault.",
            ),
        )
    }

    override suspend fun deleteUserCloudData(uid: String): Result<Unit> {
        callLog.add("cloud:delete:$uid")
        deleteCloudError?.let { return Result.failure(IllegalStateException(it)) }
        deletedUids.add(uid)
        return Result.success(Unit)
    }
}
