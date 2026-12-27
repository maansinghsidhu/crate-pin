package io.appfactory.cratepin

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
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
import java.io.File
import java.nio.file.Files

@RunWith(RobolectricTestRunner::class)
class AppRootUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var tempDir: File
    private lateinit var dsScope: CoroutineScope
    private lateinit var testContainer: AppContainer

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<CratePinApplication>()
        tempDir = Files.createTempDirectory("cratepin_approot_ui_test").toFile()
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
    fun appRoot_displaysAppName() {
        composeRule.setContent {
            AppFactoryTheme {
                AppRoot(containerOverride = testContainer)
            }
        }
        composeRule.onNodeWithText("CratePin").assertIsDisplayed()
    }
}
