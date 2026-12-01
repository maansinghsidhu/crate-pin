package io.appfactory.cratepin

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import io.appfactory.cratepin.ui.AppRoot
import io.appfactory.cratepin.ui.theme.AppFactoryTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppRootUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun appRoot_displaysAppName() {
        composeRule.setContent {
            AppFactoryTheme {
                AppRoot()
            }
        }
        composeRule.onNodeWithText("CratePin").assertIsDisplayed()
    }
}
