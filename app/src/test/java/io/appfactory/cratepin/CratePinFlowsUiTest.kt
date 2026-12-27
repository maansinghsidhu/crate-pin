package io.appfactory.cratepin

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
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
import io.appfactory.cratepin.data.preferences.ThemePreference
import io.appfactory.cratepin.ui.AppRoot
import io.appfactory.cratepin.ui.theme.AppFactoryTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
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
class CratePinFlowsUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var tempDir: File
    private lateinit var dsScope: CoroutineScope
    private lateinit var testContainer: AppContainer

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<CratePinApplication>()
        tempDir = Files.createTempDirectory("cratepin_ui_test").toFile()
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
    fun vaultEmptyState_loadsDemoBlueprint_andSearchesItemsAndBreakersWithFts5() {
        composeRule.setContent { AppFactoryTheme { AppRoot(containerOverride = testContainer) } }

        composeRule.onNodeWithText("Start Your Home Blueprint").assertIsDisplayed()
        loadDemoFromVault(composeRule, testContainer)
        composeRule.onNodeWithText("Basement Rack").assertIsDisplayed()
        composeRule.onNodeWithText("2-Car Garage").assertIsDisplayed()
        composeRule.scrollToText("East Wall Tool Pegboard")
        composeRule.onNodeWithText("East Wall Tool Pegboard").assertIsDisplayed()

        composeRule.scrollToText("Search bins, items, serials, or breakers...")
        composeRule.onNodeWithText("Search bins, items, serials, or breakers...").performTextInput("DeWalt")
        composeRule.waitForText("20V XR Brushless Hammer Drill")
        composeRule.onNodeWithText("20V XR Brushless Hammer Drill").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Clear search").performClick()
        composeRule.onNodeWithText("Search bins, items, serials, or breakers...").performTextInput("Fridge")
        composeRule.waitForText("Kitchen Fridge & Pantry")
        composeRule.onNodeWithText("Kitchen Fridge & Pantry").assertIsDisplayed()
    }

    @Test
    fun vaultBin_opensBinDetailWithPhotoPins_addsNewItem_andNavigatesBack() {
        composeRule.setContent { AppFactoryTheme { AppRoot(containerOverride = testContainer) } }
        loadDemoFromVault(composeRule, testContainer)

        composeRule.scrollToText("Camping & Trail Gear")
        composeRule.onNodeWithText("Camping & Trail Gear").performClick()
        composeRule.waitForText("Interactive Tote Photo Pins")
        composeRule.waitForContentDescription("Annotated photo canvas")
        composeRule.onNodeWithContentDescription("Annotated photo canvas").assertIsDisplayed()
        composeRule
            .onNodeWithContentDescription("Pin 1: Dual-Fuel Camp Lantern. Drag to move or tap to inspect.")
            .assertIsDisplayed()

        composeRule.scrollToText("Add Item")
        composeRule.onNodeWithText("Stored Items (4)").assertIsDisplayed()
        composeRule.onNodeWithText("Dual-Fuel Camp Lantern").assertIsDisplayed()
        composeRule.onNodeWithText("Add Item").performClick()

        composeRule.onNodeWithText("Item Name").performSemanticsAction(SemanticsActions.SetText) {
            it(AnnotatedString("Camp Coffee Press"))
        }
        composeRule.onNodeWithText("Save Item").performClick()

        composeRule.waitForText("Stored Items (5)")
        composeRule.scrollToText("Camp Coffee Press")
        composeRule.onNodeWithText("Camp Coffee Press").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Back to vault").performClick()
        composeRule.waitForText("Offline Home Inventory & Blueprint Vault")
        composeRule.onNodeWithText("Camping & Trail Gear").assertIsDisplayed()
    }

    @Test
    fun breakersTab_togglesDiagramAndListModes_andCyclesBreakerStatus() {
        composeRule.setContent { AppFactoryTheme { AppRoot(containerOverride = testContainer) } }
        loadDemoFromVault(composeRule, testContainer)

        composeRule.onNodeWithText("Breakers").performClick()
        composeRule.waitForText("Circuit Breaker Map")
        composeRule.onNodeWithText("Main 200A Load Center (200A)").assertIsDisplayed()
        composeRule.onNodeWithText("1 Tripped Circuit(s)").assertIsDisplayed()

        composeRule.onNodeWithText("Panel Diagram").performClick()
        composeRule.waitForText("MAIN 200A LOAD CENTER")
        composeRule.onNodeWithText("Kitchen Fridge & Pantry").assertIsDisplayed()

        composeRule.onNodeWithText("Circuit List").performClick()
        composeRule.waitForText("20A/120V")
        val initialDesc = "Breaker Kitchen Fridge & Pantry, slot 1, status ON. Tap to cycle."
        val cycledDesc = "Breaker Kitchen Fridge & Pantry, slot 1, status OFF. Tap to cycle."
        composeRule.onNodeWithContentDescription(initialDesc).performClick()

        composeRule.waitForContentDescription(cycledDesc)
        composeRule.onNodeWithContentDescription(cycledDesc).assertIsDisplayed()
    }

    @Test
    fun scanTab_freeQrStickerBinding_andProGatesBeforeUnlock() {
        composeRule.setContent { AppFactoryTheme { AppRoot(containerOverride = testContainer) } }
        loadDemoFromVault(composeRule, testContainer)

        composeRule.onNodeWithText("Scan").performClick()
        composeRule.waitForText("QR & AI Inspection Lab")
        composeRule.onNodeWithText("FREE").assertIsDisplayed()

        composeRule.onNodeWithText("QR / Barcode Value (e.g. DIY-BOX-42)").performTextInput("DIY-BOX-42")
        composeRule.onNodeWithText("Resolve Sticker").performClick()
        composeRule.waitForText("Bind DIY Sticker to Selected Bin")
        composeRule.scrollToText("Bind DIY Sticker to Selected Bin")
        composeRule.onNodeWithText("Bind DIY Sticker to Selected Bin").performClick()
        composeRule.waitForText("Open Matched Bin")

        composeRule.scrollToText("AI Bin Tagger (PRO)")
        composeRule.onNodeWithText("AI Bin Tagger (PRO)").performClick()
        composeRule.waitForText("AI Bin Tagger is a CratePin PRO Feature")

        composeRule.onNodeWithText("Serial OCR (PRO)").performClick()
        composeRule.waitForText("Serial OCR is a CratePin PRO Feature")

        composeRule.scrollToText("Unlock CratePin Pro")
        composeRule.onNodeWithText("Unlock CratePin Pro").performClick()
        composeRule.waitForText("Appliance Serial & Model OCR")
        composeRule.scrollToText("QR & AI Inspection Lab")
        composeRule.onNodeWithText("PRO").assertIsDisplayed()
    }

    @Test
    fun scanTab_proPreview_runsNameplateOcrAndAiBinTaggerWorkflows() {
        composeRule.setContent { AppFactoryTheme { AppRoot(containerOverride = testContainer) } }

        composeRule.onNodeWithText("Scan").performClick()
        composeRule.waitForText("QR & AI Inspection Lab")
        composeRule.onNodeWithText("Serial OCR (PRO)").performClick()
        composeRule.waitForText("Serial OCR is a CratePin PRO Feature")
        composeRule.scrollToText("Unlock CratePin Pro")
        composeRule.onNodeWithText("Unlock CratePin Pro").performClick()
        composeRule.waitForText("Appliance Serial & Model OCR")

        composeRule.scrollToText("Test Nameplate")
        composeRule.onNodeWithText("Test Nameplate").performClick()
        composeRule.scrollToText("Brand: Whirlpool")
        composeRule.onNodeWithText("Brand: Whirlpool").assertIsDisplayed()
        composeRule.onNodeWithText("Model: WFW5620HW0").assertIsDisplayed()
        composeRule.onNodeWithText("Serial: C240981234").assertIsDisplayed()

        composeRule.scrollToText("AI Bin Tagger (PRO)")
        composeRule.onNodeWithText("AI Bin Tagger (PRO)").performClick()
        composeRule.scrollToText("Test Demo Tote")
        composeRule.onNodeWithText("Test Demo Tote").performClick()
        composeRule.scrollToText("Power & Hand Tool Kit", substring = true)
        composeRule.onNodeWithText("Power & Hand Tool Kit", substring = true).assertIsDisplayed()
    }

    @Test
    fun studioAndSettings_switchesTierToPro_rendersPdfCards_andSelectsDarkTheme() {
        var latestTheme by mutableStateOf(ThemePreference.SYSTEM)
        composeRule.setContent {
            AppFactoryTheme(darkTheme = latestTheme == ThemePreference.DARK) {
                AppRoot(
                    containerOverride = testContainer,
                    onPreferencesObserved = { latestTheme = it.theme },
                )
            }
        }

        composeRule.onNodeWithText("Studio").performClick()
        composeRule.waitForText("Labels, Reports & Vault Studio", timeoutMs = 12_000L)

        composeRule.scrollToText("Open Settings")
        composeRule.onNodeWithText("Open Settings").performClick()
        composeRule.waitForText("CratePin Settings", timeoutMs = 8_000L)

        composeRule.scrollToText("Developer & Tier Preview")
        composeRule.onNodeWithText("Developer & Tier Preview").performClick()
        composeRule.waitForText("PRO Preview", timeoutMs = 5_000L)
        composeRule.scrollToText("PRO Preview")
        composeRule.onNodeWithText("PRO Preview").performClick()

        composeRule.scrollToText("Navy")
        composeRule.onNodeWithText("Navy").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            composeRule.onAllNodesWithText("Navy").fetchSemanticsNodes()
            latestTheme == ThemePreference.DARK
        }
        assertEquals(ThemePreference.DARK, latestTheme)
        assertEquals(
            ThemePreference.DARK,
            runBlocking { testContainer.preferencesRepository.preferences.first().theme },
        )

        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.waitForText("Labels, Reports & Vault Studio", timeoutMs = 8_000L)
        composeRule.scrollToText("Multi-Up QR Label Sheet PDF")
        composeRule.waitForText("Export QR Sheet PDF", substring = true, timeoutMs = 8_000L)
        composeRule.scrollToText("Export QR Sheet PDF", substring = true)
        composeRule.onNodeWithText("Export QR Sheet PDF", substring = true).assertIsDisplayed()
        composeRule.scrollToText("Generate & Share PDF Packet")
        composeRule.onNodeWithText("Generate & Share PDF Packet").assertIsDisplayed()
    }

    @Test
    fun darkModeAndAccessibility_exposesContentDescriptionsOnPrimaryControls() {
        composeRule.setContent { AppFactoryTheme(darkTheme = true) { AppRoot(containerOverride = testContainer) } }

        composeRule.onNodeWithText("CratePin").assertIsDisplayed()
        composeRule.onNodeWithText("Start Your Home Blueprint").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Search").assertIsDisplayed()
        composeRule.onNode(hasText("Vault") and hasClickAction()).assertIsDisplayed()
        composeRule.onNode(hasText("Breakers") and hasClickAction()).assertIsDisplayed()
        composeRule.onNode(hasText("Scan") and hasClickAction()).assertIsDisplayed()
        composeRule.onNode(hasText("Studio") and hasClickAction()).assertIsDisplayed()
    }

    @Test
    fun launchActionIntent_routesToBreakersScanAndNewBinFlows() {
        var activeAction by mutableStateOf<String?>(MainActivity.ACTION_BREAKER_MAP)
        composeRule.setContent {
            AppFactoryTheme {
                AppRoot(containerOverride = testContainer, launchAction = activeAction)
            }
        }

        composeRule.waitForText("Circuit Breaker Map")
        composeRule.onNodeWithText("Circuit Breaker Map").assertIsDisplayed()

        activeAction = MainActivity.ACTION_SCAN_QR
        composeRule.waitForText("QR & AI Inspection Lab")
        composeRule.onNodeWithText("QR & AI Inspection Lab").assertIsDisplayed()

        activeAction = MainActivity.ACTION_NEW_BIN
        composeRule.waitForText("New Storage Room / Zone")
        composeRule.onNodeWithText("New Storage Room / Zone").assertIsDisplayed()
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
