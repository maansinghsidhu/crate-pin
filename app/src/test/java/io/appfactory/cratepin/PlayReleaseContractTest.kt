package io.appfactory.cratepin

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PlayReleaseContractTest {
    private fun resolveAppDir(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        return if (File(cwd, "src/main/AndroidManifest.xml").exists()) cwd else File(cwd, "app")
    }

    @Test
    fun playKeepXmlPreservesFirebaseAndOAuthResourcesUnderShrinking() {
        val keepXml = File(resolveAppDir(), "src/play/res/raw/keep.xml")
        assertTrue("Expected src/play/res/raw/keep.xml to exist", keepXml.isFile)
        val content = keepXml.readText(Charsets.UTF_8)
        assertTrue(content.contains("@string/default_web_client_id"))
        assertTrue(content.contains("@string/google_app_id"))
    }

    @Test
    fun playBuildConfigExcludesCrashlyticsAndAnalyticsSdks() {
        val buildGradle = File(resolveAppDir(), "build.gradle.kts").readText(Charsets.UTF_8)
        assertFalse(buildGradle.contains("crashlytics"))
        assertFalse(buildGradle.contains("firebase.analytics"))
        assertTrue(buildGradle.contains("versionCode = 10002"))
    }
}
