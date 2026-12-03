package io.appfactory.cratepin

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import io.appfactory.cratepin.data.local.CratePinDatabase
import io.appfactory.cratepin.domain.model.RoomZone
import io.appfactory.cratepin.domain.model.StorageBin
import io.appfactory.cratepin.domain.model.ZoneType
import io.appfactory.cratepin.platform.AccountState
import io.appfactory.cratepin.platform.AppTier
import io.appfactory.cratepin.platform.EntitlementSource
import io.appfactory.cratepin.ui.AppRoot
import io.appfactory.cratepin.ui.AppSubRoute
import io.appfactory.cratepin.ui.AuthScreenMode
import io.appfactory.cratepin.ui.BillingPlanCycle
import io.appfactory.cratepin.ui.CratePinTab
import io.appfactory.cratepin.ui.CratePinUiState
import io.appfactory.cratepin.ui.CratePinViewModel
import io.appfactory.cratepin.ui.DeleteAccountStep
import io.appfactory.cratepin.ui.theme.AppFactoryTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.file.Files

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp-xxhdpi")
class AuthSubscriptionSettingsTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: CratePinApplication
    private lateinit var tempDir: File
    private lateinit var dsScope: CoroutineScope
    private lateinit var callLog: MutableList<String>
    private lateinit var fakeAuthRepo: FakeAccountAuthRepository
    private lateinit var fakeCloudSyncRepo: FakeCloudSyncRepository
    private lateinit var testContainer: AppContainer

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        tempDir = Files.createTempDirectory("cratepin_auth_settings_test").toFile()
        dsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        callLog = mutableListOf()
        fakeAuthRepo = FakeAccountAuthRepository(callLog)
        fakeCloudSyncRepo = FakeCloudSyncRepository(callLog)
        val prefsDs = PreferenceDataStoreFactory.create(scope = dsScope) { File(tempDir, "prefs.preferences_pb") }
        val entDs = PreferenceDataStoreFactory.create(scope = dsScope) { File(tempDir, "entitlements.preferences_pb") }
        testContainer =
            AppContainer(
                context = context,
                prefsDataStore = prefsDs,
                entitlementDataStore = entDs,
                databaseOverride = CratePinDatabase.buildInMemory(context),
                photosDirOverride = File(tempDir, "photos").apply { mkdirs() },
                accountAuthRepositoryOverride = fakeAuthRepo,
                cloudSyncRepositoryOverride = fakeCloudSyncRepo,
            )
    }

    @After
    fun tearDown() {
        testContainer.database.close()
        dsScope.cancel()
        tempDir.deleteRecursively()
    }

    @Test
    fun viewModel_initialState_isZeroFrictionVaultFreeWithoutSubRoute() {
        runWithViewModel(context, testContainer) { vm ->
            val initial = vm.uiState.value
            assertEquals(AppSubRoute.NONE, initial.subRoute)
            assertEquals(CratePinTab.VAULT, initial.activeTab)
            assertEquals(AppTier.FREE, initial.appTier)

            val collected = awaitState(vm) { it.activeTab == CratePinTab.VAULT }
            assertEquals(AppSubRoute.NONE, collected.subRoute)
            assertEquals(CratePinTab.VAULT, collected.activeTab)
            assertEquals(AppTier.FREE, collected.appTier)
            assertEquals(AccountState.SignedOut, collected.accountState)
        }
    }

    @Test
    fun settingsToSubscription_managesPlanCycleUpgradeRestoreAndSavedStateRotation() {
        val handle = SavedStateHandle()
        runWithViewModel(context, testContainer, handle) { vm ->
            vm.openSettings()
            assertEquals(AppSubRoute.SETTINGS, awaitState(vm) { it.subRoute == AppSubRoute.SETTINGS }.subRoute)

            vm.openSubscription()
            assertEquals(AppSubRoute.SUBSCRIPTION, awaitState(vm) { it.subRoute == AppSubRoute.SUBSCRIPTION }.subRoute)

            vm.selectBillingPlanCycle(BillingPlanCycle.LIFETIME)
            val lifetimeState = awaitState(vm) { it.selectedPlanCycle == BillingPlanCycle.LIFETIME }
            assertEquals(BillingPlanCycle.LIFETIME, lifetimeState.selectedPlanCycle)
        }

        runWithViewModel(context, testContainer, handle) { rotatedVm ->
            val restored = awaitState(rotatedVm) { it.subRoute == AppSubRoute.SUBSCRIPTION }
            assertEquals(AppSubRoute.SUBSCRIPTION, restored.subRoute)

            rotatedVm.selectBillingPlanCycle(BillingPlanCycle.MONTHLY)
            assertEquals(
                BillingPlanCycle.MONTHLY,
                awaitState(rotatedVm) { it.selectedPlanCycle == BillingPlanCycle.MONTHLY }.selectedPlanCycle,
            )

            rotatedVm.upgradeToProPreview()
            val proState = awaitState(rotatedVm) { it.appTier == AppTier.PRO }
            assertEquals(EntitlementSource.LOCAL_PREVIEW_UNLOCK, proState.entitlementSource)

            rotatedVm.consumeSnackbar()
            rotatedVm.restorePurchases()
            val restoredMsgState = awaitState(rotatedVm) { it.snackbarMessage != null }
            assertEquals("CratePin Pro entitlement is active.", restoredMsgState.snackbarMessage)

            rotatedVm.setAppTier(AppTier.FREE)
            awaitState(rotatedVm) { it.appTier == AppTier.FREE }
            rotatedVm.consumeSnackbar()
            rotatedVm.restorePurchases()
            val freeMsgState = awaitState(rotatedVm) { it.snackbarMessage != null }
            assertTrue(freeMsgState.snackbarMessage?.contains("No prior purchase found") == true)

            rotatedVm.closeSubRoute()
            assertEquals(AppSubRoute.NONE, awaitState(rotatedVm) { it.subRoute == AppSubRoute.NONE }.subRoute)
        }
    }

    @Test
    fun appPreferences_persistsHapticsAndDefaultBreakerVoltage() {
        runWithViewModel(context, testContainer) { vm ->
            vm.setHapticsEnabled(false)
            vm.setDefaultBreakerVoltage(230)

            val updated =
                awaitState(vm) {
                    !it.preferences.hapticsEnabled && it.preferences.defaultBreakerVoltage == 230
                }
            assertFalse(updated.preferences.hapticsEnabled)
            assertEquals(230, updated.preferences.defaultBreakerVoltage)
        }

        val persisted = runBlocking { testContainer.preferencesRepository.preferences.first() }
        assertFalse(persisted.hapticsEnabled)
        assertEquals(230, persisted.defaultBreakerVoltage)
    }

    @Test
    fun authScreen_emailSignInFailureShowsFriendlyError_andSuccessReturnsToSettings() {
        fakeAuthRepo.signInError = "Incorrect password for this account."
        composeRule.setContent { AppFactoryTheme { AppRoot(containerOverride = testContainer) } }

        composeRule.onNodeWithText("Studio").performClick()
        composeRule.waitForText("Labels, Reports & Vault Studio", timeoutMs = 10_000L)
        composeRule.scrollToText("Open Settings")
        composeRule.onNodeWithText("Open Settings").performClick()
        composeRule.waitForText("CratePin Settings", timeoutMs = 8_000L)
        composeRule.scrollToText("Sign In / Create Account")
        composeRule.onNodeWithText("Sign In / Create Account").performClick()
        composeRule.waitForText("CratePin Cloud Account", timeoutMs = 8_000L)

        composeRule.scrollToText("Email Address")
        composeRule.onNodeWithText("Email Address").performTextInput("owner@cratepin.dev")
        composeRule.onNodeWithText("Password").performTextInput("wrong-pass")
        composeRule.scrollToText("Sign In with Email")
        composeRule.onNodeWithText("Sign In with Email").performClick()

        composeRule.waitForText("Incorrect password for this account.")
        composeRule.scrollToText("Incorrect password for this account.")
        composeRule.onNodeWithText("Incorrect password for this account.").assertIsDisplayed()

        fakeAuthRepo.signInError = null
        composeRule.scrollToText("Sign In with Email")
        composeRule.onNodeWithText("Sign In with Email").performClick()

        composeRule.waitForText("CratePin Settings", timeoutMs = 8_000L)
        composeRule.scrollToText("owner@cratepin.dev")
        composeRule.onNodeWithText("owner@cratepin.dev").assertIsDisplayed()
    }

    @Test
    fun accountSync_emailSignInSignUpAndPasswordReset_updateAuthState() {
        runWithViewModel(context, testContainer) { vm ->
            vm.openAuth(AuthScreenMode.SIGN_IN)
            awaitState(vm) { it.subRoute == AppSubRoute.AUTH }

            fakeAuthRepo.signInError = "Account temporarily locked."
            vm.signInWithEmail("alex@cratepin.dev", "pass1234")
            val failedSignIn = awaitState(vm) { !it.authUiState.isBusy && it.authUiState.errorMessage != null }
            assertEquals("Account temporarily locked.", failedSignIn.authUiState.errorMessage)
            assertEquals(AccountState.SignedOut, failedSignIn.accountState)

            fakeAuthRepo.signInError = null
            vm.signInWithEmail("alex@cratepin.dev", "pass1234")
            val signedIn = awaitState(vm) { it.accountState is AccountState.SignedIn }
            assertEquals(AppSubRoute.SETTINGS, signedIn.subRoute)
            assertEquals("alex@cratepin.dev", (signedIn.accountState as AccountState.SignedIn).email)

            vm.signOutAccount()
            awaitState(vm) { it.accountState == AccountState.SignedOut }

            vm.openAuth(AuthScreenMode.CREATE_ACCOUNT)
            vm.createAccountWithEmail("Alex Maker", "maker@cratepin.dev", "secret1234")
            val created = awaitState(vm) { it.accountState is AccountState.SignedIn }
            assertEquals(AppSubRoute.SETTINGS, created.subRoute)
            assertEquals("Alex Maker", (created.accountState as AccountState.SignedIn).displayName)
            assertEquals("Account created for Alex Maker.", created.snackbarMessage)

            vm.sendPasswordReset("maker@cratepin.dev")
            val resetState = awaitState(vm) { !it.authUiState.isBusy && it.authUiState.infoMessage != null }
            assertEquals(
                "Password reset link sent to maker@cratepin.dev. Check your inbox.",
                resetState.authUiState.infoMessage,
            )
            assertEquals(listOf("maker@cratepin.dev"), fakeAuthRepo.resetEmailsSent)

            fakeAuthRepo.passwordResetError = "No account found for that email."
            vm.sendPasswordReset("missing@cratepin.dev")
            val resetErrorState = awaitState(vm) { !it.authUiState.isBusy && it.authUiState.errorMessage != null }
            assertEquals("No account found for that email.", resetErrorState.authUiState.errorMessage)
        }
    }

    @Test
    fun signOutAccount_clearsAccountStateWhilePreservingLocalRoomData() {
        runWithViewModel(context, testContainer) { vm ->
            seedRoomAndBin(testContainer)
            vm.signInWithEmail("owner@cratepin.dev", "pass1234")
            awaitState(vm) { it.accountState is AccountState.SignedIn }

            vm.signOutAccount()
            val signedOut = awaitState(vm) { it.accountState == AccountState.SignedOut }
            assertEquals(AccountState.SignedOut, signedOut.accountState)

            assertEquals(listOf("r-local"), testContainer.repository.roomsFlow.first().map { it.id })
            assertEquals(listOf("b-local"), testContainer.repository.binsFlow.first().map { it.id })
        }
    }

    @Test
    fun deleteAccount_happyPath_deletesCloudBeforeAuthClearsSyncSummaryAndPreservesRoom() {
        runWithViewModel(context, testContainer) { vm ->
            seedRoomAndBin(testContainer)
            vm.signInWithEmail("owner@cratepin.dev", "pass1234")
            awaitState(vm) { it.accountState is AccountState.SignedIn }

            vm.syncToTenantCloud()
            val synced = awaitState(vm) { it.preferences.lastSyncSummary.isNotBlank() }
            assertTrue(synced.preferences.lastSyncSummary.contains("Synced"))

            callLog.clear()
            vm.requestDeleteAccount()
            val warnState = awaitState(vm) { it.deleteAccountState.step == DeleteAccountStep.CONFIRM_WARNING }
            assertEquals(DeleteAccountStep.CONFIRM_WARNING, warnState.deleteAccountState.step)
            vm.advanceDeleteAccountConfirm()
            val finalState = awaitState(vm) { it.deleteAccountState.step == DeleteAccountStep.CONFIRM_FINAL }
            assertEquals(DeleteAccountStep.CONFIRM_FINAL, finalState.deleteAccountState.step)
            vm.confirmDeleteAccount()

            val deleted =
                awaitState(vm) {
                    it.accountState == AccountState.SignedOut &&
                        it.deleteAccountState.step == DeleteAccountStep.NONE &&
                        it.preferences.lastSyncSummary.isEmpty()
                }
            assertEquals(0L, deleted.preferences.lastSyncedAtMs)
            assertEquals("", deleted.preferences.lastSyncSummary)
            assertEquals(listOf("cloud:delete:uid-email-1", "auth:deleteUser:uid-email-1"), callLog)
            assertEquals(listOf("r-local"), testContainer.repository.roomsFlow.first().map { it.id })
            assertEquals(listOf("b-local"), testContainer.repository.binsFlow.first().map { it.id })
        }
    }

    @Test
    fun deleteAccount_requiresRecentLogin_preservesCloudUntilReauthThenWipesAndSignsOut() {
        runWithViewModel(context, testContainer) { vm ->
            vm.signInWithEmail("owner@cratepin.dev", "pass1234")
            awaitState(vm) { it.accountState is AccountState.SignedIn }

            fakeAuthRepo.requireRecentLoginBeforeDelete = true
            callLog.clear()

            vm.confirmDeleteAccount()
            val reauthPrompt = awaitState(vm) { it.deleteAccountState.step == DeleteAccountStep.REAUTH_REQUIRED }
            assertTrue(fakeCloudSyncRepo.deletedUids.isEmpty())
            assertTrue(fakeAuthRepo.deletedAuthUids.isEmpty())
            assertTrue(reauthPrompt.accountState is AccountState.SignedIn)

            vm.reauthenticateAndRetryDelete(activity = null, password = "verified-password")
            val finished =
                awaitState(vm) {
                    it.accountState == AccountState.SignedOut &&
                        it.deleteAccountState.step == DeleteAccountStep.NONE
                }
            assertNull(finished.deleteAccountState.errorMessage)
            assertEquals(listOf("uid-email-1"), fakeCloudSyncRepo.deletedUids)
            assertEquals(listOf("uid-email-1"), fakeAuthRepo.deletedAuthUids)
            assertEquals(
                listOf(
                    "auth:deleteRequiresReauth:uid-email-1",
                    "auth:reauthEmail",
                    "cloud:delete:uid-email-1",
                    "auth:deleteUser:uid-email-1",
                ),
                callLog,
            )
        }
    }

    @Test
    fun clearAppCache_removesCacheAndExportsWhilePreservingPhotosAndBackups() {
        val cacheFile = File(context.cacheDir, "temp_render.cache").apply { writeText("tmp") }
        val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
        val exportFile = File(exportsDir, "labels_5163.pdf").apply { writeText("pdf") }
        val containerPhoto = File(testContainer.photosDir, "tote_pin.jpg").apply { writeText("img") }
        val appPhotosDir = File(context.filesDir, "photos").apply { mkdirs() }
        val appPhoto = File(appPhotosDir, "panel_map.jpg").apply { writeText("img2") }
        val backupsDir = File(context.filesDir, "backups").apply { mkdirs() }
        val backupFile = File(backupsDir, "vault.cratepin.zip").apply { writeText("zip") }

        try {
            runWithViewModel(context, testContainer) { vm ->
                vm.clearAppCache()
                val cleared = awaitState(vm) { it.snackbarMessage?.contains("Cleared temporary cache") == true }
                assertTrue(cleared.snackbarMessage != null)
            }

            assertFalse(cacheFile.exists())
            assertFalse(exportFile.exists())
            assertTrue(containerPhoto.exists())
            assertTrue(appPhoto.exists())
            assertTrue(backupFile.exists())
        } finally {
            cacheFile.delete()
            exportFile.delete()
            containerPhoto.delete()
            appPhoto.delete()
            backupFile.delete()
        }
    }
}

private suspend fun seedRoomAndBin(container: AppContainer) {
    val room = RoomZone("r-local", "Garage", ZoneType.GARAGE, createdAtMs = 1L, updatedAtMs = 1L)
    val bin = StorageBin("b-local", room.id, "Tool Tote", "BIN-GAR-01", createdAtMs = 1L, updatedAtMs = 1L)
    container.repository.upsertRoom(room)
    container.repository.upsertBin(bin)
}

@OptIn(ExperimentalCoroutinesApi::class)
private fun runWithViewModel(
    context: CratePinApplication,
    container: AppContainer,
    savedStateHandle: SavedStateHandle = SavedStateHandle(),
    block: suspend CoroutineScope.(CratePinViewModel) -> Unit,
) {
    Dispatchers.setMain(UnconfinedTestDispatcher())
    val store = ViewModelStore()
    val vm = CratePinViewModel(context, container, savedStateHandle)
    store.put("test_vm", vm)
    try {
        runBlocking {
            val collector = launch { vm.uiState.collect {} }
            try {
                block(vm)
            } finally {
                collector.cancel()
            }
        }
    } finally {
        store.clear()
        Dispatchers.resetMain()
    }
}

private suspend fun awaitState(vm: CratePinViewModel, predicate: (CratePinUiState) -> Boolean): CratePinUiState =
    withTimeout(5_000L) {
        vm.uiState.first(predicate)
    }

private fun ComposeContentTestRule.waitForText(text: String, timeoutMs: Long = 5_000L) {
    waitUntil(timeoutMillis = timeoutMs) {
        onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    }
}

private fun ComposeContentTestRule.scrollToText(text: String) {
    onNode(hasScrollToIndexAction()).performScrollToNode(hasText(text))
}
