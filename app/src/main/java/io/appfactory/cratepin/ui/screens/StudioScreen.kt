package io.appfactory.cratepin.ui.screens

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import io.appfactory.cratepin.BuildConfig
import io.appfactory.cratepin.data.preferences.ThemePreference
import io.appfactory.cratepin.platform.AccountState
import io.appfactory.cratepin.platform.AppTier
import io.appfactory.cratepin.platform.CratePinShareHelper
import io.appfactory.cratepin.platform.DistributionInfo
import io.appfactory.cratepin.platform.TenantConfig
import io.appfactory.cratepin.ui.CratePinUiState
import io.appfactory.cratepin.ui.CratePinViewModel
import io.appfactory.cratepin.ui.components.TactileSpecChip

@Composable
fun StudioScreen(state: CratePinUiState, viewModel: CratePinViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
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
        item { StudioHeader() }
        if (state.studioState.statusMessage.isNotBlank()) {
            item { StudioStatusBanner(state.studioState.statusMessage) }
        }
        item { LabelSheetDesignerCard(state = state, viewModel = viewModel) }
        item { InsuranceManifestCard(state = state, viewModel = viewModel) }
        item {
            EncryptedBackupCard(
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
                onRestoreBackup = { restoreLauncher.launch(arrayOf("application/zip", "application/json", "*/*")) },
            )
        }
        item { TierPreviewSwitcherCard(appTier = state.appTier, onSelectTier = viewModel::setAppTier) }
        item {
            AppearanceSettingsCard(
                theme = state.preferences.theme,
                dynamicColor = state.preferences.dynamicColor,
                onSelectTheme = viewModel::setThemePreference,
                onToggleDynamicColor = viewModel::setDynamicColor,
            )
        }
        item {
            AccountAndTenantSyncCard(
                state = state,
                onSignIn = { viewModel.signInAccount(context as? Activity) },
                onSignOut = viewModel::signOutAccount,
                onSyncNow = viewModel::syncToTenantCloud,
            )
        }
        item { NativeSuperpowersInfoCard() }
    }
}

@Composable
private fun StudioHeader() {
    Column {
        Text("Labels, Reports & Vault Studio", style = MaterialTheme.typography.headlineMedium)
        Text(
            text = "PDF label sheets, insurance packets, encrypted ZIP backups & settings",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun StudioStatusBanner(message: String) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(text = message, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(14.dp))
    }
}

@Composable
private fun EncryptedBackupCard(
    passphrase: String,
    onPassphraseChange: (String) -> Unit,
    onExportBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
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
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Encrypted Local ZIP / JSON Backup", style = MaterialTheme.typography.titleMedium)
                }
                TactileSpecChip(text = "FREE")
            }
            Text(
                text = "Enter a passphrase for AES-256-GCM encryption (PBKDF2-HMAC-SHA256) with embedded photos, " +
                    "or leave blank for plain JSON inside ZIP.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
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
                    Text("Export Backup")
                }
                OutlinedButton(onClick = onRestoreBackup, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Restore")
                }
            }
        }
    }
}

@Composable
private fun TierPreviewSwitcherCard(appTier: AppTier, onSelectTier: (AppTier) -> Unit) {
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
                Text("Free <-> Pro Preview Switcher", style = MaterialTheme.typography.titleMedium)
                TactileSpecChip(text = "BILLING=${BuildConfig.BILLING_ENABLED}")
            }
            Text(
                text = "Test both Free (unlimited bins, photo pinning, QR stickers, AES-256 backup) and Pro " +
                    "(AI Bin Vision Tagger, Serial OCR, Multi-Up Label Sheets, Insurance PDF) before Play Billing.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                AppTier.entries.forEachIndexed { idx, tier ->
                    SegmentedButton(
                        selected = appTier == tier,
                        onClick = { onSelectTier(tier) },
                        shape = SegmentedButtonDefaults.itemShape(idx, AppTier.entries.size),
                        label = { Text(if (tier == AppTier.PRO) "PRO Preview" else "FREE Tier") },
                    )
                }
            }
        }
    }
}

@Composable
private fun AppearanceSettingsCard(
    theme: ThemePreference,
    dynamicColor: Boolean,
    onSelectTheme: (ThemePreference) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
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
                Text("Blueprint Appearance", style = MaterialTheme.typography.titleMedium)
            }
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ThemePreference.entries.forEachIndexed { idx, pref ->
                    SegmentedButton(
                        selected = theme == pref,
                        onClick = { onSelectTheme(pref) },
                        shape = SegmentedButtonDefaults.itemShape(idx, ThemePreference.entries.size),
                        label = {
                            Text(
                                when (pref) {
                                    ThemePreference.SYSTEM -> "System"
                                    ThemePreference.LIGHT -> "Vellum"
                                    ThemePreference.DARK -> "Navy"
                                },
                            )
                        },
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(MaterialTheme.shapes.small)
                    .toggleable(
                        value = dynamicColor,
                        role = Role.Switch,
                        onValueChange = onToggleDynamicColor,
                    )
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text("Material You Dynamic Color", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "Defaults OFF to preserve Blueprint Cyan & Label-Tape Amber",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = dynamicColor, onCheckedChange = null)
            }
        }
    }
}

@Composable
private fun AccountAndTenantSyncCard(
    state: CratePinUiState,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onSyncNow: () -> Unit,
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
                ) {
                    Icon(Icons.Rounded.CloudSync, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Account & Tenant Sync", style = MaterialTheme.typography.titleMedium)
                }
                TactileSpecChip(text = DistributionInfo.CHANNEL)
            }
            val boundaryNote =
                "Tenant Boundary: tenants/${TenantConfig.APP_TENANT_ID}/users/{uid} · Zero analytics or trackers."
            Text(
                text = boundaryNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            when (val acct = state.accountState) {
                AccountState.SignedOut -> {
                    val btnLabel =
                        if (DistributionInfo.IS_FOSS) "Enable Local Profile (FOSS)" else "Sign In with Google"
                    Button(onClick = onSignIn, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(btnLabel)
                    }
                }
                is AccountState.SignedIn -> {
                    Text(text = "${acct.displayName} · ${acct.provider}", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val syncText = if (state.isCloudSyncSupported) "Sync Tenant Metadata" else "Verify Local Vault"
                        Button(onClick = onSyncNow, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text(syncText)
                        }
                        OutlinedButton(onClick = onSignOut, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Sign Out")
                        }
                    }
                }
            }
            if (state.preferences.lastSyncSummary.isNotBlank()) {
                Text(
                    text = state.preferences.lastSyncSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun NativeSuperpowersInfoCard() {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Widgets, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Android Home Widget & Shortcuts", style = MaterialTheme.typography.titleSmall)
            }
            Text(
                text = "• Add 'Quick Box & Breaker Lookup' Glance widget to your home screen for tripped circuit " +
                    "alerts & 1-tap QR scanning.\n" +
                    "• Long-press the CratePin app icon for 'Scan Bin QR', 'Breaker Map', and 'New Bin' shortcuts.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
