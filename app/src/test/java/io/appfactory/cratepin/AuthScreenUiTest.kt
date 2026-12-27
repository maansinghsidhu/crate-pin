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
import androidx.test.core.app.ApplicationProvider
import io.appfactory.cratepin.data.local.CratePinDatabase
import io.appfactory.cratepin.ui.AppRoot
import io.appfactory.cratepin.ui.theme.AppFactoryTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.file.Files

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h915dp-xxhdpi")
class AuthScreenUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var tempDir: File
    private lateinit var dsScope: CoroutineScope
    private lateinit var fakeAuthRepo: FakeAccountAuthRepository
    private lateinit var testContainer: AppContainer

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<CratePinApplication>()
        tempDir = Files.createTempDirectory("cratepin_auth_ui_test").toFile()
        dsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val callLog = mutableListOf<String>()
        fakeAuthRepo = FakeAccountAuthRepository(callLog)
        val fakeCloudSyncRepo = FakeCloudSyncRepository(callLog)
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
                entitlementScope = dsScope,
            )
    }

    @After
    fun tearDown() {
        dsScope.cancel()
        testContainer.database.close()
        tempDir.deleteRecursively()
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

    private fun ComposeContentTestRule.waitForText(text: String, timeoutMs: Long = 5_000L) {
        waitUntil(timeoutMillis = timeoutMs) {
            onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun ComposeContentTestRule.scrollToText(text: String) {
        onNode(hasScrollToIndexAction()).performScrollToNode(hasText(text))
    }
}
