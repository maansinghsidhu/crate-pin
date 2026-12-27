package io.appfactory.cratepin.ui

import android.app.Activity
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.appfactory.cratepin.AppContainer
import io.appfactory.cratepin.CratePinApplication
import io.appfactory.cratepin.ui.components.DraftingGridBackground
import io.appfactory.cratepin.ui.screens.AuthScreen
import io.appfactory.cratepin.ui.screens.BreakersScreen
import io.appfactory.cratepin.ui.screens.ScanScreen
import io.appfactory.cratepin.ui.screens.SettingsScreen
import io.appfactory.cratepin.ui.screens.StudioScreen
import io.appfactory.cratepin.ui.screens.SubscriptionScreen
import io.appfactory.cratepin.ui.screens.VaultScreen

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class, ExperimentalComposeUiApi::class)
@Composable
fun AppRoot(
    modifier: Modifier = Modifier,
    containerOverride: AppContainer? = null,
    launchAction: String? = null,
    sharedPhotoUri: Uri? = null,
    viewModelOverride: CratePinViewModel? = null,
    onPreferencesObserved: ((io.appfactory.cratepin.data.preferences.UserPreferences) -> Unit)? = null,
    onIntentConsumed: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val resolvedContainer =
        containerOverride
            ?: (context.applicationContext as? CratePinApplication)?.container
            ?: remember(context) { AppContainer(context.applicationContext) }

    val vm: CratePinViewModel =
        viewModelOverride ?: viewModel(
            factory = CratePinViewModel.Factory(context.applicationContext, resolvedContainer),
        )
    val state by vm.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    AppRootEffects(
        state = state,
        launchAction = launchAction,
        sharedPhotoUri = sharedPhotoUri,
        snackbarHostState = snackbarHostState,
        vm = vm,
        onPreferencesObserved = onPreferencesObserved,
        onIntentConsumed = onIntentConsumed,
    )

    val activity = context as? Activity
    val useRail =
        if (activity != null) {
            calculateWindowSizeClass(activity).widthSizeClass != WindowWidthSizeClass.Compact
        } else {
            LocalConfiguration.current.screenWidthDp >= 600
        }
    val showTopChrome = state.subRoute == AppSubRoute.NONE
    val defaultHaptic = LocalHapticFeedback.current
    val effectiveHaptic =
        remember(state.preferences.hapticsEnabled, defaultHaptic) {
            if (state.preferences.hapticsEnabled) defaultHaptic else NoOpHapticFeedback
        }

    CompositionLocalProvider(LocalHapticFeedback provides effectiveHaptic) {
        DraftingGridBackground(modifier = modifier.semantics { testTagsAsResourceId = true }) {
            Scaffold(
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onBackground,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (showTopChrome && !useRail) {
                        CratePinBottomNav(
                            activeTab = state.activeTab,
                            onSelectTab = vm::selectTab,
                        )
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (showTopChrome && useRail) {
                        CratePinSideRail(
                            activeTab = state.activeTab,
                            onSelectTab = vm::selectTab,
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        AppRootContent(state = state, viewModel = vm)
                    }
                }
            }
        }
    }
}

@Composable
private fun AppRootEffects(
    state: CratePinUiState,
    launchAction: String?,
    sharedPhotoUri: Uri?,
    snackbarHostState: SnackbarHostState,
    vm: CratePinViewModel,
    onPreferencesObserved: ((io.appfactory.cratepin.data.preferences.UserPreferences) -> Unit)?,
    onIntentConsumed: (() -> Unit)?,
) {
    LaunchedEffect(state.preferences) {
        onPreferencesObserved?.invoke(state.preferences)
    }

    LaunchedEffect(launchAction, sharedPhotoUri) {
        if (launchAction != null || sharedPhotoUri != null) {
            vm.handleLaunchIntentAction(launchAction, sharedPhotoUri)
            onIntentConsumed?.invoke()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, state.isBillingLive) {
        if (!state.isBillingLive) return@DisposableEffect onDispose {}
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    vm.refreshEntitlements()
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.consumeSnackbar()
    }
}

@Composable
private fun AppRootContent(state: CratePinUiState, viewModel: CratePinViewModel) {
    when (state.subRoute) {
        AppSubRoute.SETTINGS -> SettingsScreen(state = state, viewModel = viewModel)
        AppSubRoute.AUTH -> AuthScreen(state = state, viewModel = viewModel)
        AppSubRoute.SUBSCRIPTION -> SubscriptionScreen(state = state, viewModel = viewModel)
        AppSubRoute.NONE ->
            when (state.activeTab) {
                CratePinTab.VAULT -> VaultScreen(state = state, viewModel = viewModel)
                CratePinTab.BREAKERS -> BreakersScreen(state = state, viewModel = viewModel)
                CratePinTab.SCAN -> ScanScreen(state = state, viewModel = viewModel)
                CratePinTab.STUDIO -> StudioScreen(state = state, viewModel = viewModel)
            }
    }
}

private object NoOpHapticFeedback : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) = Unit
}

@Composable
private fun CratePinBottomNav(activeTab: CratePinTab, onSelectTab: (CratePinTab) -> Unit) {
    NavigationBar {
        CratePinTab.entries.forEach { tab ->
            val label = stringResource(tab.labelRes)
            NavigationBarItem(
                selected = activeTab == tab,
                onClick = { onSelectTab(tab) },
                icon = { Icon(imageVector = tabIcon(tab), contentDescription = label) },
                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        }
    }
}

@Composable
private fun CratePinSideRail(activeTab: CratePinTab, onSelectTab: (CratePinTab) -> Unit) {
    NavigationRail {
        CratePinTab.entries.forEach { tab ->
            val label = stringResource(tab.labelRes)
            NavigationRailItem(
                selected = activeTab == tab,
                onClick = { onSelectTab(tab) },
                icon = { Icon(imageVector = tabIcon(tab), contentDescription = label) },
                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        }
    }
}

private fun tabIcon(tab: CratePinTab): ImageVector = when (tab) {
    CratePinTab.VAULT -> Icons.Rounded.Inventory2
    CratePinTab.BREAKERS -> Icons.Rounded.Bolt
    CratePinTab.SCAN -> Icons.Rounded.QrCodeScanner
    CratePinTab.STUDIO -> Icons.Rounded.Print
}
