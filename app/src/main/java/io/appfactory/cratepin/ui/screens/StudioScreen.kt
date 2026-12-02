package io.appfactory.cratepin.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.cratepin.platform.AccountState
import io.appfactory.cratepin.platform.AppTier
import io.appfactory.cratepin.platform.CratePinShareHelper
import io.appfactory.cratepin.platform.DistributionInfo
import io.appfactory.cratepin.ui.CratePinUiState
import io.appfactory.cratepin.ui.CratePinViewModel
import io.appfactory.cratepin.ui.components.EmbossedLabelTapeBadge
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
        item { StudioHeader(onOpenSettings = viewModel::openSettings) }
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
        item {
            StudioSettingsHubCard(
                state = state,
                onOpenSettings = viewModel::openSettings,
                onOpenSubscription = viewModel::openSubscription,
                onOpenAuth = { viewModel.openAuth() },
            )
        }
        item { NativeSuperpowersInfoCard() }
    }
}

@Composable
private fun StudioHeader(onOpenSettings: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = "Labels, Reports & Vault Studio",
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "PDF label sheets, insurance packets, encrypted ZIP backups & settings",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onOpenSettings, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Rounded.Settings, contentDescription = "Settings")
        }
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
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "Encrypted Local ZIP / JSON Backup",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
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
                    Text("Export Backup", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(onClick = onRestoreBackup, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Restore", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun StudioSettingsHubCard(
    state: CratePinUiState,
    onOpenSettings: () -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenAuth: () -> Unit,
) {
    val accountLabel =
        when (val acct = state.accountState) {
            AccountState.SignedOut ->
                if (state.supportsCloudAccounts) {
                    "Offline Mode · Optional Cloud Sync available"
                } else {
                    "100% Offline (FOSS)"
                }
            is AccountState.SignedIn -> "Signed in as ${acct.displayName}"
        }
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
                    Icon(Icons.Rounded.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "Settings, Plan & Account",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                EmbossedLabelTapeBadge(codeText = if (state.appTier == AppTier.PRO) "PRO" else "FREE")
            }
            Text(
                text = "$accountLabel · ${DistributionInfo.CHANNEL}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = onOpenSettings, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text("Open Settings", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(onClick = onOpenSubscription, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("CratePin Pro", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (state.supportsCloudAccounts && state.accountState is AccountState.SignedOut) {
                OutlinedButton(
                    onClick = onOpenAuth,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text("Sign In / Create Cloud Account", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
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
