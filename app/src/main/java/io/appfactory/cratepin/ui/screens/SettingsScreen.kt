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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.cratepin.BuildConfig
import io.appfactory.cratepin.data.preferences.ThemePreference
import io.appfactory.cratepin.platform.AccountState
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
    var backupPassphrase by rememberSaveable { mutableStateOf("") }

    val restoreLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) viewModel.restoreBackupFromUri(uri, backupPassphrase)
        }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { SettingsTopBar(onBack = viewModel::closeSubRoute) }
        item {
            SettingsAccountCard(
                state = state,
                onOpenAuth = { viewModel.openAuth() },
                onSyncNow = viewModel::syncToTenantCloud,
                onRequestLogout = { showLogoutConfirm = true },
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
        item {
            SettingsDataPrivacyCard(
                passphrase = backupPassphrase,
                onPassphraseChange = { backupPassphrase = it },
                onExportBackup = {
                    viewModel.exportEncryptedBackup(backupPassphrase) { zipFile ->
                        CratePinShareHelper.shareFile(
                            context,
                            zipFile,
                            "application/zip",
                            "Export CratePin Encrypted Vault",
                        )
                    }
                },
                onRestoreBackup = {
                    restoreLauncher.launch(arrayOf("application/zip", "application/json", "*/*"))
                },
                onClearCache = { showClearCacheConfirm = true },
                onOpenPrivacy = { showPrivacy = true },
                onOpenTerms = { showTerms = true },
            )
        }
        item {
            SettingsAboutCard(
                onRateApp = { openStoreListing(context) },
                onShareApp = { shareCratePinApp(context) },
                onSendFeedback = { openFeedbackChannel(context) },
                onOpenLicenses = { showLicenses = true },
            )
        }
        item { CollapsibleDeveloperPreviewCard(appTier = state.appTier, onSelectTier = viewModel::setAppTier) }
    }

    SettingsModalDialogs(
        state = state,
        activity = activity,
        showLogoutConfirm = showLogoutConfirm,
        showClearCacheConfirm = showClearCacheConfirm,
        showPrivacy = showPrivacy,
        showTerms = showTerms,
        showLicenses = showLicenses,
        onDismissLogout = { showLogoutConfirm = false },
        onDismissClearCache = { showClearCacheConfirm = false },
        onDismissPrivacy = { showPrivacy = false },
        onDismissTerms = { showTerms = false },
        onDismissLicenses = { showLicenses = false },
        viewModel = viewModel,
    )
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
    onDismissLogout: () -> Unit,
    onDismissClearCache: () -> Unit,
    onDismissPrivacy: () -> Unit,
    onDismissTerms: () -> Unit,
    onDismissLicenses: () -> Unit,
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
        LegalSectionDialog("CratePin Privacy Policy", CratePinLegalCopy.PRIVACY_POLICY_SECTIONS, onDismissPrivacy)
    }
    if (showTerms) {
        LegalSectionDialog("CratePin Terms of Service", CratePinLegalCopy.TERMS_OF_SERVICE_SECTIONS, onDismissTerms)
    }
    if (showLicenses) {
        LegalSectionDialog("Open-Source Licenses", CratePinLegalCopy.OPEN_SOURCE_LICENSES, onDismissLicenses)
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
    val shareText =
        "Organize your storage bins, QR labels, and circuit breaker panel offline with CratePin: " +
            "https://github.com/maansinghsidhu/crate-pin"
    CratePinShareHelper.sharePlainText(
        context = context,
        subject = "CratePin — Offline Home Vault",
        text = shareText,
        chooserTitle = "Share CratePin",
    )
}

private fun openFeedbackChannel(context: android.content.Context) {
    val url = "mailto:support@appfactory.io?subject=CratePin%20Feedback%20(v${BuildConfig.VERSION_NAME})"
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
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "CratePin Settings",
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "Account, plan, appearance, backups & privacy",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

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
                    Icon(Icons.Rounded.CloudSync, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = if (state.supportsCloudAccounts) "Account & Cloud Sync" else "Offline Device Vault",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                TactileSpecChip(text = DistributionInfo.CHANNEL)
            }

            if (!state.supportsCloudAccounts) {
                Text(
                    text = "FOSS builds run 100% offline with zero network permissions, zero trackers, and " +
                        "encrypted local ZIP backups.",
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
    when (val acct = state.accountState) {
        AccountState.SignedOut -> {
            Text(
                text = "Sign in optionally with Google or Email to back up room layouts, bin indexes, " +
                    "and circuit schedules to your private CratePin cloud vault.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onOpenAuth, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign In / Create Account", maxLines = 1, overflow = TextOverflow.Ellipsis)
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
            Text("Sync Now", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(onClick = onRequestLogout, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("Log Out", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    TextButton(
        onClick = onRequestDelete,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Delete Account & Cloud Data", maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                        text = "Subscription & Plan",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                EmbossedLabelTapeBadge(codeText = if (isPro) "PRO" else "FREE")
            }
            Text(
                text = if (isPro) {
                    "CratePin Pro is active: AI Bin Vision Tagger, Nameplate OCR, Multi-Up QR PDFs & " +
                        "Insurance Packets unlocked."
                } else {
                    "Compare Free vs Pro features, unlock AI Bin Tagger & printable Avery QR PDFs, or restore."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = onOpenSubscription,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text("Manage Plan & Compare Tiers", maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                Text("Blueprint Preferences", style = MaterialTheme.typography.titleMedium)
            }
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ThemePreference.entries.forEachIndexed { idx, pref ->
                    SegmentedButton(
                        selected = theme == pref,
                        onClick = { onSelectTheme(pref) },
                        shape = SegmentedButtonDefaults.itemShape(idx, ThemePreference.entries.size),
                        label = {
                            Text(
                                text = when (pref) {
                                    ThemePreference.SYSTEM -> "System"
                                    ThemePreference.LIGHT -> "Vellum"
                                    ThemePreference.DARK -> "Navy"
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }
            SettingsSwitchRow(
                title = "Material You Dynamic Color",
                subtitle = "Defaults OFF to preserve Blueprint Cyan & Label-Tape Amber",
                checked = dynamicColor,
                onCheckedChange = onToggleDynamicColor,
            )
            SettingsSwitchRow(
                title = "Tactile Pin & Breaker Haptics",
                subtitle = "Haptic feedback when dropping pins or toggling breakers",
                checked = hapticsEnabled,
                onCheckedChange = onToggleHaptics,
            )
            Text("Default Breaker Service Voltage", style = MaterialTheme.typography.labelLarge)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val options = listOf(120 to "120V (US)", 230 to "230V (IEC)")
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
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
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
                Text("Data, Backup & Privacy", style = MaterialTheme.typography.titleMedium)
            }
            OutlinedTextField(
                value = passphrase,
                onValueChange = onPassphraseChange,
                label = { Text("Backup Passphrase (Optional)") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = onExportBackup, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text("Export ZIP", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(onClick = onRestoreBackup, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Restore", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            SettingsActionRow(icon = Icons.Rounded.DeleteSweep, label = "Clear Temporary Cache", onClick = onClearCache)
            SettingsActionRow(icon = Icons.Rounded.Policy, label = "Privacy Policy", onClick = onOpenPrivacy)
            SettingsActionRow(icon = Icons.Rounded.Description, label = "Terms of Service", onClick = onOpenTerms)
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
                Text("About & Growth", style = MaterialTheme.typography.titleMedium)
            }
            SettingsActionRow(icon = Icons.Rounded.StarRate, label = "Rate CratePin", onClick = onRateApp)
            SettingsActionRow(icon = Icons.Rounded.Share, label = "Share CratePin", onClick = onShareApp)
            SettingsActionRow(icon = Icons.Rounded.Feedback, label = "Send Feedback", onClick = onSendFeedback)
            SettingsActionRow(
                icon = Icons.Rounded.Description,
                label = "Open-Source Licenses",
                onClick = onOpenLicenses,
            )
            Text(
                text = "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · " +
                    DistributionInfo.CHANNEL,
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
                        text = "Developer & Tier Preview",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Preview Free vs. Pro workflows locally on this device.",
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
                                        text = if (tier == AppTier.PRO) "PRO Preview" else "FREE Tier",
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
