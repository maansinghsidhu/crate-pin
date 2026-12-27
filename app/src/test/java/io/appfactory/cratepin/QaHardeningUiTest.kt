package io.appfactory.cratepin

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.AnnotatedString
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import io.appfactory.cratepin.data.local.CratePinDatabase
import io.appfactory.cratepin.ui.AppRoot
import io.appfactory.cratepin.ui.theme.AppFactoryTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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
class QaHardeningUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var tempDir: File
    private lateinit var dsScope: CoroutineScope
    private lateinit var testContainer: AppContainer

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<CratePinApplication>()
        tempDir = Files.createTempDirectory("cratepin_qa_ui_test").toFile()
        dsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val prefsDs = PreferenceDataStoreFactory.create(scope = dsScope) { File(tempDir, "prefs.preferences_pb") }
        val entDs = PreferenceDataStoreFactory.create(scope = dsScope) { File(tempDir, "entitlements.preferences_pb") }
        testContainer =
            AppContainer(
                context = context,
                prefsDataStore = prefsDs,
                entitlementDataStore = entDs,
                databaseOverride = CratePinDatabase.buildInMemory(context),
                photosDirOverride = File(tempDir, "photos").apply { mkdirs() },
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
    fun binDetail_pinInspectAndUnpin_removesPinFromPhotoCanvas() {
        composeRule.setContent { AppFactoryTheme { AppRoot(containerOverride = testContainer) } }
        loadDemoFromVault(composeRule, testContainer)

        composeRule.scrollToText("Camping & Trail Gear")
        composeRule.onNodeWithText("Camping & Trail Gear").performClick()
        composeRule.waitForText("Interactive Tote Photo Pins")

        val pinDesc = "Pin 1: Dual-Fuel Camp Lantern. Drag to move or tap to inspect."
        composeRule.waitForContentDescription(pinDesc)
        composeRule.onNodeWithContentDescription(pinDesc).performClick()

        composeRule.waitForText("Unpin")
        composeRule.onNodeWithText("Unpin").assertIsDisplayed()
        composeRule.onNodeWithText("Unpin").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithContentDescription(pinDesc).fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithContentDescription(pinDesc).assertDoesNotExist()
    }

    @Test
    fun itemEditorDialog_validatesPriceInputAndAcceptsFormattedCurrency() {
        composeRule.setContent { AppFactoryTheme { AppRoot(containerOverride = testContainer) } }
        loadDemoFromVault(composeRule, testContainer)

        composeRule.scrollToText("Camping & Trail Gear")
        composeRule.onNodeWithText("Camping & Trail Gear").performClick()
        composeRule.waitForText("Stored Items (4)")
        composeRule.scrollToText("Add Item")
        composeRule.onNodeWithText("Add Item").performClick()

        composeRule.onNodeWithText("Item Name").performSemanticsAction(SemanticsActions.SetText) {
            it(AnnotatedString("Torque Wrench"))
        }
        composeRule.onNodeWithText("Replacement $").performSemanticsAction(SemanticsActions.SetText) {
            it(AnnotatedString("abc"))
        }

        composeRule.onNodeWithText("Enter a valid amount (e.g. 49.99)").assertIsDisplayed()
        composeRule.onNodeWithText("Save Item").assertIsNotEnabled()

        composeRule.onNodeWithText("Replacement $").performSemanticsAction(SemanticsActions.SetText) {
            it(AnnotatedString("$1,250.50"))
        }

        composeRule.onNodeWithText("Save Item").assertIsEnabled()
        composeRule.onNodeWithText("Save Item").performClick()

        composeRule.waitForText("Stored Items (5)")
        composeRule.scrollToText("Torque Wrench")
        composeRule.onNodeWithText("Torque Wrench").assertIsDisplayed()
    }

    @Test
    fun breakersPanelDiagram_exposesAccessibleMiniBreakerHandleSemantics() {
        composeRule.setContent { AppFactoryTheme { AppRoot(containerOverride = testContainer) } }
        loadDemoFromVault(composeRule, testContainer)

        composeRule.onNodeWithText("Breakers").performClick()
        composeRule.waitForText("Circuit Breaker Map")
        composeRule.onNodeWithText("Panel Diagram").performClick()
        composeRule.waitForText("MAIN 200A LOAD CENTER")

        val initialDesc = "Breaker #1 Kitchen Fridge & Pantry, status ON. Tap to toggle."
        val toggledDesc = "Breaker #1 Kitchen Fridge & Pantry, status OFF. Tap to toggle."
        composeRule.waitForContentDescription(initialDesc)
        composeRule.onNodeWithContentDescription(initialDesc).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(initialDesc).performClick()

        composeRule.waitForContentDescription(toggledDesc)
        composeRule.onNodeWithContentDescription(toggledDesc).assertIsDisplayed()
    }

    @Test
    fun studioBackupPassphrase_survivesStateRestoration() {
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent { AppFactoryTheme { AppRoot(containerOverride = testContainer) } }

        composeRule.onNodeWithText("Studio").performClick()
        composeRule.waitForText("Labels, Reports & Vault Studio", timeoutMs = 12_000L)

        composeRule.scrollToText("Backup Passphrase (Optional)")
        composeRule.onNodeWithText("Backup Passphrase (Optional)").performTextInput("vault-secret")

        restorationTester.emulateSavedInstanceStateRestore()

        composeRule.scrollToText("Export Backup")
        composeRule.waitForText("Backup Passphrase (Optional)")
        composeRule.onNodeWithText("Backup Passphrase (Optional)").assertIsDisplayed()
        composeRule.onNodeWithText("Backup Passphrase (Optional)").assertTextContains("\u2022".repeat(12))

        composeRule.scrollToText("Labels, Reports & Vault Studio")
        composeRule.onNodeWithText("Labels, Reports & Vault Studio").assertIsDisplayed()
    }
}

private fun loadDemoFromVault(composeRule: ComposeContentTestRule, container: AppContainer) {
    composeRule.onNodeWithText("Load Demo House (5 Bins + 200A Breaker Map)").performClick()
    composeRule.waitUntil(timeoutMillis = 10_000L) {
        runBlocking {
            container.repository.binsFlow.first().size >= 5 &&
                container.repository.breakersFlow.first().size >= 8
        }
    }
    composeRule.waitForText("Camping & Trail Gear", timeoutMs = 8_000L)
}

private fun ComposeContentTestRule.waitForText(text: String, substring: Boolean = false, timeoutMs: Long = 5_000L) {
    waitUntil(timeoutMillis = timeoutMs) {
        onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()
    }
}

private fun ComposeContentTestRule.waitForContentDescription(description: String, timeoutMs: Long = 5_000L) {
    waitUntil(timeoutMillis = timeoutMs) {
        onAllNodesWithContentDescription(description).fetchSemanticsNodes().isNotEmpty()
    }
}

private fun ComposeContentTestRule.scrollToText(text: String, substring: Boolean = false) {
    onNode(hasScrollToIndexAction()).performScrollToNode(hasText(text, substring = substring))
}
