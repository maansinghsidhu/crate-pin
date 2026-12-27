package io.appfactory.cratepin.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StarRate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.cratepin.BuildConfig
import io.appfactory.cratepin.R
import io.appfactory.cratepin.data.preferences.ThemePreference
import io.appfactory.cratepin.platform.AccountState
import io.appfactory.cratepin.platform.AppLocaleManager
import io.appfactory.cratepin.platform.AppTier
import io.appfactory.cratepin.platform.CratePinShareHelper
import io.appfactory.cratepin.platform.DistributionInfo
import io.appfactory.cratepin.ui.CratePinUiState
import io.appfactory.cratepin.ui.CratePinViewModel
import io.appfactory.cratepin.ui.components.EmbossedLabelTapeBadge
import io.appfactory.cratepin.ui.components.TactileSpecChip

@Composable
fun SettingsScreen(state: CratePinUiState, viewModel: CratePinViewModel, modifier: Modifier = Modifier) {
    BackHandler(onBack = viewModel::closeSubRoute)
    val context = LocalContext.current
    val activity = CratePinShareHelper.findActivity(context)
    var showLogoutConfirm by rememberSaveable { mutableStateOf(false) }
    var showClearCacheConfirm by rememberSaveable { mutableStateOf(false) }
    var showPrivacy by rememberSaveable { mutableStateOf(false) }
    var showTerms by rememberSaveable { mutableStateOf(false) }
    var showLicenses by rememberSaveable { mutableStateOf(false) }
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
    var backupPassphrase by rememberSaveable { mutableStateOf("") }

    val restoreLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) viewModel.restoreBackupFromUri(uri, backupPassphrase)
        }

    SettingsFeedColumn(
        state = state,
        backupPassphrase = backupPassphrase,
        onPassphraseChange = { backupPassphrase = it },
        onRestoreBackup = {
            restoreLauncher.launch(arrayOf("application/zip", "application/json", "*/*"))
        },
        onShowLogout = { showLogoutConfirm = true },
        onShowClearCache = { showClearCacheConfirm = true },
        onShowPrivacy = { showPrivacy = true },
        onShowTerms = { showTerms = true },
        onShowLicenses = { showLicenses = true },
        onShowLanguage = { showLanguageDialog = true },
        viewModel = viewModel,
        modifier = modifier,
    )

    SettingsModalDialogs(
        state = state,
        activity = activity,
        showLogoutConfirm = showLogoutConfirm,
        showClearCacheConfirm = showClearCacheConfirm,
        showPrivacy = showPrivacy,
        showTerms = showTerms,
        showLicenses = showLicenses,
        showLanguageDialog = showLanguageDialog,
        onDismissLogout = { showLogoutConfirm = false },
        onDismissClearCache = { showClearCacheConfirm = false },
        onDismissPrivacy = { showPrivacy = false },
        onDismissTerms = { showTerms = false },
        onDismissLicenses = { showLicenses = false },
        onDismissLanguage = { showLanguageDialog = false },
        viewModel = viewModel,
    )
}

@Suppress("LongParameterList")
@Composable
private fun SettingsFeedColumn(
    state: CratePinUiState,
    backupPassphrase: String,
    onPassphraseChange: (String) -> Unit,
    onRestoreBackup: () -> Unit,
    onShowLogout: () -> Unit,
    onShowClearCache: () -> Unit,
    onShowPrivacy: () -> Unit,
    onShowTerms: () -> Unit,
    onShowLicenses: () -> Unit,
    onShowLanguage: () -> Unit,
    viewModel: CratePinViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Column(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            SettingsTopBar(onBack = viewModel::closeSubRoute)
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                SettingsAccountCard(
                    state = state,
                    onOpenAuth = { viewModel.openAuth() },
                    onSyncNow = viewModel::syncToTenantCloud,
                    onRequestLogout = onShowLogout,
                    onRequestDelete = viewModel::requestDeleteAccount,
                )
            }
            item { SettingsPlanCard(appTier = state.appTier, onOpenSubscription = viewModel::openSubscription) }
            item {
                SettingsPreferencesCard(
                    theme = state.preferences.theme,
                    dynamicColor = state.preferences.dynamicColor,
                    hapticsEnabled = state.preferences.hapticsEnabled,
                    defaultVoltage = state.preferences.defaultBreakerVoltage,
                    onSelectTheme = viewModel::setThemePreference,
                    onToggleDynamicColor = viewModel::setDynamicColor,
                    onToggleHaptics = viewModel::setHapticsEnabled,
                    onSelectVoltage = viewModel::setDefaultBreakerVoltage,
                )
            }
            item { SettingsLanguageCard(onOpenLanguagePicker = onShowLanguage) }
            item {
                SettingsDataPrivacyCard(
                    passphrase = backupPassphrase,
                    onPassphraseChange = onPassphraseChange,
                    onExportBackup = {
                        val chooserTitle = context.getString(R.string.studio_backup_chooser)
                        viewModel.exportEncryptedBackup(backupPassphrase) { zipFile ->
                            CratePinShareHelper.shareFile(context, zipFile, "application/zip", chooserTitle)
                        }
                    },
                    onRestoreBackup = onRestoreBackup,
                    onClearCache = onShowClearCache,
                    onOpenPrivacy = onShowPrivacy,
                    onOpenTerms = onShowTerms,
                )
            }
            item {
                SettingsAboutCard(
                    onRateApp = { openStoreListing(context) },
                    onShareApp = { shareCratePinApp(context) },
                    onSendFeedback = { openFeedbackChannel(context) },
                    onOpenLicenses = onShowLicenses,
                )
            }
            if (BuildConfig.DEBUG || BuildConfig.FLAVOR == "foss") {
                item { CollapsibleDeveloperPreviewCard(appTier = state.appTier, onSelectTier = viewModel::setAppTier) }
            }
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun SettingsModalDialogs(
    state: CratePinUiState,
    activity: Activity?,
    showLogoutConfirm: Boolean,
    showClearCacheConfirm: Boolean,
    showPrivacy: Boolean,
    showTerms: Boolean,
    showLicenses: Boolean,
    showLanguageDialog: Boolean,
    onDismissLogout: () -> Unit,
    onDismissClearCache: () -> Unit,
    onDismissPrivacy: () -> Unit,
    onDismissTerms: () -> Unit,
    onDismissLicenses: () -> Unit,
    onDismissLanguage: () -> Unit,
    viewModel: CratePinViewModel,
) {
    if (showLogoutConfirm) {
        LogoutConfirmDialog(
            onDismiss = onDismissLogout,
            onConfirmLogout = {
                onDismissLogout()
                viewModel.signOutAccount()
            },
        )
    }
    if (showClearCacheConfirm) {
        ClearCacheConfirmDialog(
            onDismiss = onDismissClearCache,
            onConfirmClear = {
                onDismissClearCache()
                viewModel.clearAppCache()
            },
        )
    }
    DeleteAccountFlowDialogs(
        state = state.deleteAccountState,
        activity = activity,
        onAdvanceConfirm = viewModel::advanceDeleteAccountConfirm,
        onConfirmFinalDelete = viewModel::confirmDeleteAccount,
        onReauthAndRetry = viewModel::reauthenticateAndRetryDelete,
        onDismiss = viewModel::dismissDeleteAccount,
    )
    if (showPrivacy) {
        LegalSectionDialog(
            title = stringResource(R.string.legal_privacy_dialog_title),
            sections = CratePinLegalCopy.privacyPolicySections(),
            onDismiss = onDismissPrivacy,
            links = rememberPrivacyLinks(),
        )
    }
    if (showTerms) {
        LegalSectionDialog(
            stringResource(R.string.legal_terms_dialog_title),
            CratePinLegalCopy.termsOfServiceSections(),
            onDismissTerms,
        )
    }
    if (showLicenses) {
        LegalSectionDialog(
            stringResource(R.string.legal_licenses_dialog_title),
            CratePinLegalCopy.openSourceLicenses(),
            onDismissLicenses,
        )
    }
    if (showLanguageDialog) {
        LanguagePickerDialog(onDismiss = onDismissLanguage)
    }
}

@Composable
private fun rememberPrivacyLinks(): List<Pair<String, String>> = buildList {
    add(
        stringResource(R.string.legal_publisher_privacy_label) to
            stringResource(R.string.legal_privacy_policy_url),
    )
    if (!DistributionInfo.IS_FOSS) {
        add(
            stringResource(R.string.legal_account_deletion_portal_label) to
                stringResource(R.string.legal_account_deletion_url),
        )
    }
}

private fun openStoreListing(context: android.content.Context) {
    val url =
        if (DistributionInfo.IS_FOSS) {
            "https://github.com/maansinghsidhu/crate-pin"
        } else {
            "https://play.google.com/store/apps/details?id=${BuildConfig.APPLICATION_ID}"
        }
    CratePinShareHelper.openExternalUrl(context, url)
}

private fun shareCratePinApp(context: android.content.Context) {
    CratePinShareHelper.sharePlainText(
        context = context,
        subject = context.getString(R.string.settings_share_subject),
        text = context.getString(R.string.settings_share_text),
        chooserTitle = context.getString(R.string.settings_share_chooser),
    )
}

private fun openFeedbackChannel(context: android.content.Context) {
    val url = "mailto:maanindersinghsidhu@gmail.com?subject=CratePin%20Feedback%20(v${BuildConfig.VERSION_NAME})"
    if (!CratePinShareHelper.openExternalUrl(context, url)) {
        CratePinShareHelper.openExternalUrl(context, "https://github.com/maansinghsidhu/crate-pin/issues")
    }
}

@Composable
private fun SettingsTopBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.settings_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsAccountCard(
    state: CratePinUiState,
    onOpenAuth: () -> Unit,
    onSyncNow: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.align(Alignment.CenterVertically),
                ) {
                    Icon(Icons.Rounded.CloudSync, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = stringResource(
                            if (state.supportsCloudAccounts) {
                                R.string.settings_account_cloud_title
                            } else {
                                R.string.settings_account_foss_title
                            },
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                TactileSpecChip(
                    text = DistributionInfo.CHANNEL,
                    modifier = Modifier.align(Alignment.CenterVertically),
                )
            }

            if (!state.supportsCloudAccounts) {
                Text(
                    text = stringResource(R.string.settings_account_foss_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                PlayAccountSectionBody(
                    state = state,
                    onOpenAuth = onOpenAuth,
                    onSyncNow = onSyncNow,
                    onRequestLogout = onRequestLogout,
                    onRequestDelete = onRequestDelete,
                )
            }
        }
    }
}

@Composable
private fun PlayAccountSectionBody(
    state: CratePinUiState,
    onOpenAuth: () -> Unit,
    onSyncNow: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    val context = LocalContext.current
    val deletionPortalUrl = stringResource(R.string.legal_account_deletion_url)
    when (val acct = state.accountState) {
        AccountState.SignedOut -> {
            Text(
                text = stringResource(R.string.settings_account_signed_out_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onOpenAuth, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    stringResource(R.string.settings_account_sign_in_btn),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        is AccountState.SignedIn -> {
            SignedInAccountContent(
                acct = acct,
                lastSyncSummary = state.preferences.lastSyncSummary,
                onSyncNow = onSyncNow,
                onRequestLogout = onRequestLogout,
                onRequestDelete = onRequestDelete,
            )
        }
    }
    if (!DistributionInfo.IS_FOSS) {
        TextButton(
            onClick = { openExternalLegalUrl(context, deletionPortalUrl) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(
                text = stringResource(R.string.legal_account_deletion_portal_label),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SignedInAccountContent(
    acct: AccountState.SignedIn,
    lastSyncSummary: String,
    onSyncNow: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    val initials =
        acct.displayName
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "CP" }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = acct.displayName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (acct.email.isNotBlank()) {
                Text(
                    text = acct.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = acct.provider,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
    if (lastSyncSummary.isNotBlank()) {
        Text(
            text = lastSyncSummary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button(onClick = onSyncNow, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
            Text(stringResource(R.string.settings_account_sync_now), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(onClick = onRequestLogout, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.settings_account_log_out), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    TextButton(
        onClick = onRequestDelete,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(stringResource(R.string.settings_account_delete), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SettingsPlanCard(appTier: AppTier, onOpenSubscription: () -> Unit) {
    val isPro = appTier == AppTier.PRO
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                ) {
                    Icon(
                        Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.settings_plan_title),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                EmbossedLabelTapeBadge(
                    codeText = stringResource(if (isPro) R.string.tier_pro else R.string.tier_free),
                )
            }
            Text(
                text = stringResource(if (isPro) R.string.settings_plan_pro_desc else R.string.settings_plan_free_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = onOpenSubscription,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.settings_plan_manage_btn), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun SettingsPreferencesCard(
    theme: ThemePreference,
    dynamicColor: Boolean,
    hapticsEnabled: Boolean,
    defaultVoltage: Int,
    onSelectTheme: (ThemePreference) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onSelectVoltage: (Int) -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.settings_prefs_title), style = MaterialTheme.typography.titleMedium)
            }
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ThemePreference.entries.forEachIndexed { idx, pref ->
                    SegmentedButton(
                        selected = theme == pref,
                        onClick = { onSelectTheme(pref) },
                        shape = SegmentedButtonDefaults.itemShape(idx, ThemePreference.entries.size),
                        label = {
                            Text(
                                text = stringResource(
                                    when (pref) {
                                        ThemePreference.SYSTEM -> R.string.settings_theme_system
                                        ThemePreference.LIGHT -> R.string.settings_theme_light
                                        ThemePreference.DARK -> R.string.settings_theme_dark
                                    },
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }
            SettingsSwitchRow(
                title = stringResource(R.string.settings_dynamic_color_title),
                subtitle = stringResource(R.string.settings_dynamic_color_subtitle),
                checked = dynamicColor,
                onCheckedChange = onToggleDynamicColor,
            )
            SettingsSwitchRow(
                title = stringResource(R.string.settings_haptics_title),
                subtitle = stringResource(R.string.settings_haptics_subtitle),
                checked = hapticsEnabled,
                onCheckedChange = onToggleHaptics,
            )
            Text(stringResource(R.string.settings_voltage_title), style = MaterialTheme.typography.labelLarge)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val options = listOf(
                    120 to stringResource(R.string.settings_voltage_120),
                    230 to stringResource(R.string.settings_voltage_230),
                )
                options.forEachIndexed { idx, (volts, label) ->
                    SegmentedButton(
                        selected = defaultVoltage == volts,
                        onClick = { onSelectVoltage(volts) },
                        shape = SegmentedButtonDefaults.itemShape(idx, options.size),
                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsLanguageCard(onOpenLanguagePicker: () -> Unit) {
    val context = LocalContext.current
    val currentLanguage =
        AppLocaleManager.displayNameForTag(
            AppLocaleManager.getSelectedLocaleTag(context),
            stringResource(R.string.language_system_default),
        )
    Surface(
        onClick = onOpenLanguagePicker,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.settings_language_title),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = currentLanguage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = stringResource(R.string.settings_language_change),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.small)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Suppress("LongParameterList")
@Composable
private fun SettingsDataPrivacyCard(
    passphrase: String,
    onPassphraseChange: (String) -> Unit,
    onExportBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onClearCache: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.settings_data_title), style = MaterialTheme.typography.titleMedium)
            }
            OutlinedTextField(
                value = passphrase,
                onValueChange = onPassphraseChange,
                label = { Text(stringResource(R.string.studio_backup_passphrase_label)) },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = onExportBackup, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text(
                        stringResource(R.string.settings_export_zip),
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(onClick = onRestoreBackup, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        stringResource(R.string.action_restore),
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            SettingsActionRow(
                icon = Icons.Rounded.DeleteSweep,
                label = stringResource(R.string.settings_clear_cache),
                onClick = onClearCache,
            )
            SettingsActionRow(
                icon = Icons.Rounded.Policy,
                label = stringResource(R.string.settings_privacy_policy),
                onClick = onOpenPrivacy,
            )
            SettingsActionRow(
                icon = Icons.Rounded.Description,
                label = stringResource(R.string.settings_terms_of_service),
                onClick = onOpenTerms,
            )
        }
    }
}

@Composable
private fun SettingsAboutCard(
    onRateApp: () -> Unit,
    onShareApp: () -> Unit,
    onSendFeedback: () -> Unit,
    onOpenLicenses: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.settings_about_title), style = MaterialTheme.typography.titleMedium)
            }
            SettingsActionRow(
                icon = Icons.Rounded.StarRate,
                label = stringResource(R.string.settings_rate_app),
                onClick = onRateApp,
            )
            SettingsActionRow(
                icon = Icons.Rounded.Share,
                label = stringResource(R.string.settings_share_app),
                onClick = onShareApp,
            )
            SettingsActionRow(
                icon = Icons.Rounded.Feedback,
                label = stringResource(R.string.settings_send_feedback),
                onClick = onSendFeedback,
            )
            SettingsActionRow(
                icon = Icons.Rounded.Description,
                label = stringResource(R.string.settings_licenses),
                onClick = onOpenLicenses,
            )
            Text(
                text = stringResource(
                    R.string.settings_version_format,
                    BuildConfig.VERSION_NAME,
                    BuildConfig.VERSION_CODE,
                    DistributionInfo.CHANNEL,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun SettingsActionRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun CollapsibleDeveloperPreviewCard(appTier: AppTier, onSelectTier: (AppTier) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(MaterialTheme.shapes.small)
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                ) {
                    Icon(
                        Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.settings_dev_title),
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = stringResource(
                        if (expanded) R.string.action_collapse else R.string.action_expand,
                    ),
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.settings_dev_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        AppTier.entries.forEachIndexed { idx, tier ->
                            SegmentedButton(
                                selected = appTier == tier,
                                onClick = { onSelectTier(tier) },
                                shape = SegmentedButtonDefaults.itemShape(idx, AppTier.entries.size),
                                label = {
                                    Text(
                                        text = stringResource(
                                            if (tier == AppTier.PRO) {
                                                R.string.settings_dev_pro_preview
                                            } else {
                                                R.string.settings_dev_free_tier
                                            },
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
