package io.appfactory.cratepin.ui

import android.app.Activity
import android.content.Context
import io.appfactory.cratepin.R
import io.appfactory.cratepin.data.preferences.UserPreferencesRepository
import io.appfactory.cratepin.platform.AccountAuthRepository
import io.appfactory.cratepin.platform.AccountState
import io.appfactory.cratepin.platform.AuthMethod
import io.appfactory.cratepin.platform.CloudSyncRepository
import io.appfactory.cratepin.platform.DeleteAccountResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Coordinates optional account sign-in, sign-up, re-authentication, cloud deletion,
 * and temporary cache cleanup without bloating [CratePinViewModel].
 */
internal class AccountSyncCoordinator(
    private val appContext: Context,
    private val accountAuthRepo: AccountAuthRepository,
    private val cloudSyncRepo: CloudSyncRepository,
    private val preferencesRepo: UserPreferencesRepository,
) {
    suspend fun signInWithGoogle(activity: Activity?): Result<AccountState.SignedIn> =
        accountAuthRepo.signInWithGoogle(activity)

    suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> =
        accountAuthRepo.signInWithEmail(email, password)

    suspend fun createAccountWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> = accountAuthRepo.createAccountWithEmail(displayName, email, password)

    suspend fun sendPasswordReset(email: String): Result<Unit> = accountAuthRepo.sendPasswordReset(email)

    suspend fun signOut() {
        accountAuthRepo.signOut()
    }

    suspend fun executeDeleteAccount(): DeleteAccountResult =
        accountAuthRepo.deleteAccount { uid -> cloudSyncRepo.deleteUserCloudData(uid) }.also { result ->
            if (result is DeleteAccountResult.Deleted) {
                preferencesRepo.clearSyncMetadata()
            }
        }

    suspend fun reauthenticateAndDelete(
        method: AuthMethod,
        activity: Activity?,
        password: String,
    ): DeleteAccountResult {
        val reauthResult =
            when (method) {
                AuthMethod.GOOGLE -> accountAuthRepo.reauthenticateWithGoogle(activity)
                AuthMethod.EMAIL_PASSWORD -> accountAuthRepo.reauthenticateWithEmail(password)
                AuthMethod.LOCAL -> Result.success(Unit)
            }
        return if (reauthResult.isFailure) {
            DeleteAccountResult.RequiresRecentLogin(
                authMethod = method,
                message = reauthResult.exceptionOrNull()?.message
                    ?: appContext.getString(R.string.msg_err_verify_signin),
            )
        } else {
            executeDeleteAccount()
        }
    }

    @Suppress("TooGenericExceptionCaught")
    suspend fun clearTemporaryCache(): Result<Int> = withContext(Dispatchers.IO) {
        try {
            var removedCount = 0
            val targets =
                listOf(
                    appContext.cacheDir,
                    File(appContext.filesDir, "exports"),
                    File(appContext.filesDir, "tenant_preview"),
                )
            for (dir in targets) {
                if (!dir.exists()) continue
                dir.listFiles()?.forEach { child ->
                    if (child.deleteRecursively()) {
                        removedCount++
                    }
                }
            }
            Result.success(removedCount)
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Exception) {
            Result.failure(err)
        }
    }
}
