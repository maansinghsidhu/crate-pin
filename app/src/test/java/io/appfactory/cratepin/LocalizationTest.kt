package io.appfactory.cratepin

import android.content.Context
import android.view.View
import androidx.test.core.app.ApplicationProvider
import io.appfactory.cratepin.platform.AppLocaleManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [31])
class LocalizationTest {
    private val appContext: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun supportedLocalesContainAllThirteenLanguages() {
        val tags = AppLocaleManager.supportedLocales.map { it.languageTag }
        assertEquals(
            listOf("en", "es", "pt-BR", "fr", "de", "it", "ja", "ko", "zh-CN", "hi", "id", "tr", "ar"),
            tags,
        )
    }

    @Test
    fun normalizeSupportedTagHandlesLegacyIndonesianAndRegionFallbacks() {
        assertEquals("id", AppLocaleManager.normalizeSupportedTag("in"))
        assertEquals("id", AppLocaleManager.normalizeSupportedTag("in-ID"))
        assertEquals("pt-BR", AppLocaleManager.normalizeSupportedTag("pt"))
        assertEquals("zh-CN", AppLocaleManager.normalizeSupportedTag("zh_Hans_CN"))
        assertEquals("ar", AppLocaleManager.normalizeSupportedTag("ar-SA"))
        assertEquals("", AppLocaleManager.normalizeSupportedTag("xx-UNKNOWN"))
    }

    @Test
    fun arabicLocaleEnablesRtlLayoutDirectionAndLoadsTranslatedStrings() {
        val enContext = AppLocaleManager.createLocalizedContext(appContext, "en")
        val arContext = AppLocaleManager.createLocalizedContext(appContext, "ar")

        assertEquals(View.LAYOUT_DIRECTION_RTL, arContext.resources.configuration.layoutDirection)
        val enSettings = enContext.getString(R.string.vault_cd_settings)
        val arSettings = arContext.getString(R.string.vault_cd_settings)
        assertTrue(arSettings.isNotBlank())
        assertNotEquals(enSettings, arSettings)
    }

    @Test
    fun allTwelveTargetLocalesResolveCoreStringsWithoutFormatErrors() {
        val enContext = AppLocaleManager.createLocalizedContext(appContext, "en")
        val enSettings = enContext.getString(R.string.vault_cd_settings)
        val enManualDiy = enContext.getString(R.string.scan_engine_manual_diy)
        val enBackupTooLarge = enContext.getString(R.string.msg_err_backup_too_large)
        for (locale in AppLocaleManager.supportedLocales.filter { it.languageTag != "en" }) {
            val localized = AppLocaleManager.createLocalizedContext(appContext, locale.languageTag)
            val appName = localized.getString(R.string.app_name)
            val settingsTitle = localized.getString(R.string.vault_cd_settings)
            val langTitle = localized.getString(R.string.settings_language_title)
            val navVault = localized.getString(R.string.nav_vault)
            val manualDiy = localized.getString(R.string.scan_engine_manual_diy)
            val backupTooLarge = localized.getString(R.string.msg_err_backup_too_large)
            val packetTitle = localized.getString(R.string.studio_insurance_default_title)
            val privacyLabel = localized.getString(R.string.legal_publisher_privacy_label)
            val deletionLabel = localized.getString(R.string.legal_account_deletion_portal_label)
            assertFalse("Blank app_name for ${locale.languageTag}", appName.isBlank())
            assertFalse("Blank vault_cd_settings for ${locale.languageTag}", settingsTitle.isBlank())
            assertFalse("Blank settings_language_title for ${locale.languageTag}", langTitle.isBlank())
            assertFalse("Blank nav_vault for ${locale.languageTag}", navVault.isBlank())
            assertFalse("Blank packetTitle for ${locale.languageTag}", packetTitle.isBlank())
            assertFalse("Blank privacyLabel for ${locale.languageTag}", privacyLabel.isBlank())
            assertFalse("Blank deletionLabel for ${locale.languageTag}", deletionLabel.isBlank())
            assertNotEquals("Untranslated vault_cd_settings for ${locale.languageTag}", enSettings, settingsTitle)
            assertNotEquals("Untranslated scan_engine_manual_diy for ${locale.languageTag}", enManualDiy, manualDiy)
            assertNotEquals(
                "Untranslated msg_err_backup_too_large for ${locale.languageTag}",
                enBackupTooLarge,
                backupTooLarge,
            )
        }
    }
}
