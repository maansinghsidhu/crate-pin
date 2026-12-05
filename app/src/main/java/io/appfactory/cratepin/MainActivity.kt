package io.appfactory.cratepin

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.appfactory.cratepin.data.preferences.ThemePreference
import io.appfactory.cratepin.data.preferences.UserPreferences
import io.appfactory.cratepin.platform.AppLocaleManager
import io.appfactory.cratepin.ui.AppRoot
import io.appfactory.cratepin.ui.theme.AppFactoryTheme

class MainActivity : ComponentActivity() {
    private var launchAction by mutableStateOf<String?>(null)
    private var sharedPhotoUri by mutableStateOf<Uri?>(null)
    private var preferencesState by mutableStateOf(UserPreferences())

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            consumeIntent(intent)
        } else {
            launchAction = savedInstanceState.getString(KEY_LAUNCH_ACTION)
            sharedPhotoUri =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    savedInstanceState.getParcelable(KEY_SHARED_PHOTO_URI, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    savedInstanceState.getParcelable(KEY_SHARED_PHOTO_URI)
                }
        }
        setContent {
            val darkTheme =
                when (preferencesState.theme) {
                    ThemePreference.SYSTEM -> isSystemInDarkTheme()
                    ThemePreference.LIGHT -> false
                    ThemePreference.DARK -> true
                }
            DisposableEffect(darkTheme) {
                val style =
                    if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }
            AppFactoryTheme(
                darkTheme = darkTheme,
                dynamicColor = preferencesState.dynamicColor,
            ) {
                AppRoot(
                    launchAction = launchAction,
                    sharedPhotoUri = sharedPhotoUri,
                    onPreferencesObserved = { preferencesState = it },
                    onIntentConsumed = {
                        launchAction = null
                        sharedPhotoUri = null
                        setIntent(Intent(this, MainActivity::class.java))
                    },
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_LAUNCH_ACTION, launchAction)
        outState.putParcelable(KEY_SHARED_PHOTO_URI, sharedPhotoUri)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeIntent(intent)
    }

    private fun consumeIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action
        val isKnownAction =
            action == ACTION_SCAN_QR ||
                action == ACTION_BREAKER_MAP ||
                action == ACTION_NEW_BIN ||
                action == ACTION_SEARCH_LOOKUP
        launchAction = if (isKnownAction) action else null
        if (action == Intent.ACTION_SEND && intent.type?.startsWith("image/") == true) {
            sharedPhotoUri =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
        }
    }

    companion object {
        const val ACTION_SCAN_QR = "io.appfactory.cratepin.action.SCAN_QR"
        const val ACTION_BREAKER_MAP = "io.appfactory.cratepin.action.BREAKER_MAP"
        const val ACTION_NEW_BIN = "io.appfactory.cratepin.action.NEW_BIN"
        const val ACTION_SEARCH_LOOKUP = "io.appfactory.cratepin.action.SEARCH_LOOKUP"
        private const val KEY_LAUNCH_ACTION = "launch_action"
        private const val KEY_SHARED_PHOTO_URI = "shared_photo_uri"
    }
}
