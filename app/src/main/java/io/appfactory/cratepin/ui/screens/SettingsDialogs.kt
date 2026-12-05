package io.appfactory.cratepin.ui.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import io.appfactory.cratepin.R
import io.appfactory.cratepin.platform.AppLocaleManager
import io.appfactory.cratepin.platform.AuthMethod
import io.appfactory.cratepin.platform.CratePinShareHelper
import io.appfactory.cratepin.platform.DistributionInfo
import io.appfactory.cratepin.ui.DeleteAccountStep
import io.appfactory.cratepin.ui.DeleteAccountUiState

@Composable
fun LanguagePickerDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val currentTag = AppLocaleManager.getSelectedLocaleTag(context)
    val options =
        listOf(AppLocaleManager.SYSTEM_DEFAULT_TAG to stringResource(R.string.language_system_default)) +
            AppLocaleManager.supportedLocales.map { it.languageTag to it.nativeName }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_language_dialog_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                for ((tag, label) in options) {
                    val selected = currentTag.equals(tag, ignoreCase = true)
                    Row(
                        modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(
                                selected = selected,
                                role = Role.RadioButton,
                                onClick = {
                                    onDismiss()
                                    CratePinShareHelper.findActivity(context)?.let { activity ->
                                        AppLocaleManager.setApplicationLocale(activity, tag)
                                    }
                                },
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Spacer(Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
fun LogoutConfirmDialog(onDismiss: () -> Unit, onConfirmLogout: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_logout_title)) },
        text = {
            Text(
                text = stringResource(R.string.dialog_logout_body),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(onClick = onConfirmLogout) { Text(stringResource(R.string.settings_account_log_out)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
fun ClearCacheConfirmDialog(onDismiss: () -> Unit, onConfirmClear: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_clear_cache_title)) },
        text = {
            Text(
                text = stringResource(R.string.dialog_clear_cache_body),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(onClick = onConfirmClear) { Text(stringResource(R.string.dialog_clear_cache_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
fun DeleteAccountFlowDialogs(
    state: DeleteAccountUiState,
    activity: Activity?,
    onAdvanceConfirm: () -> Unit,
    onConfirmFinalDelete: () -> Unit,
    onReauthAndRetry: (Activity?, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val deletionPortalUrl = stringResource(R.string.legal_account_deletion_url)
    when (state.step) {
        DeleteAccountStep.NONE -> Unit
        DeleteAccountStep.CONFIRM_WARNING -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text(stringResource(R.string.dialog_delete_account_1_title)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.dialog_delete_account_1_body),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        if (!DistributionInfo.IS_FOSS) {
                            AccountDeletionPortalLinkButton(
                                onClick = { openExternalLegalUrl(context, deletionPortalUrl) },
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = onAdvanceConfirm,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    ) {
                        Text(stringResource(R.string.action_continue))
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.dialog_delete_account_keep)) }
                },
            )
        }
        DeleteAccountStep.CONFIRM_FINAL -> {
            DeleteAccountFinalDialog(
                state = state,
                onConfirmFinalDelete = onConfirmFinalDelete,
                onDismiss = onDismiss,
            )
        }
        DeleteAccountStep.REAUTH_REQUIRED -> {
            ReauthForDeleteDialog(
                method = state.reauthMethod,
                isBusy = state.isBusy,
                errorMessage = state.errorMessage,
                onVerifyGoogle = { onReauthAndRetry(activity, "") },
                onVerifyPassword = { password -> onReauthAndRetry(activity, password) },
                onDismiss = onDismiss,
            )
        }
    }
}

@Composable
private fun DeleteAccountFinalDialog(
    state: DeleteAccountUiState,
    onConfirmFinalDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val deletionPortalUrl = stringResource(R.string.legal_account_deletion_url)
    AlertDialog(
        onDismissRequest = { if (!state.isBusy) onDismiss() },
        title = { Text(stringResource(R.string.dialog_delete_account_2_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.dialog_delete_account_2_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (!DistributionInfo.IS_FOSS) {
                    AccountDeletionPortalLinkButton(
                        onClick = { openExternalLegalUrl(context, deletionPortalUrl) },
                    )
                }
                if (!state.errorMessage.isNullOrBlank()) {
                    Text(
                        text = state.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmFinalDelete,
                enabled = !state.isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            ) {
                val labelRes = if (state.isBusy) {
                    R.string.dialog_delete_account_deleting
                } else {
                    R.string.dialog_delete_account_forever
                }
                Text(stringResource(labelRes))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !state.isBusy) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun ReauthForDeleteDialog(
    method: AuthMethod,
    isBusy: Boolean,
    errorMessage: String?,
    onVerifyGoogle: () -> Unit,
    onVerifyPassword: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var password by rememberSaveable { mutableStateOf("") }
    val methodLabel = stringResource(method.labelRes)
    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text(stringResource(R.string.dialog_reauth_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.dialog_reauth_body, methodLabel),
                    style = MaterialTheme.typography.bodySmall,
                )
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (method == AuthMethod.EMAIL_PASSWORD) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(stringResource(R.string.dialog_reauth_password_label)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (method == AuthMethod.GOOGLE) onVerifyGoogle() else onVerifyPassword(password)
                },
                enabled = !isBusy && (method == AuthMethod.GOOGLE || password.isNotBlank()),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(
                    text = stringResource(
                        if (method == AuthMethod.GOOGLE) {
                            R.string.dialog_reauth_google_btn
                        } else {
                            R.string.dialog_reauth_verify_delete_btn
                        },
                    ),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
private fun AccountDeletionPortalLinkButton(onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null)
        Spacer(Modifier.width(6.dp))
        Text(stringResource(R.string.legal_account_deletion_portal_label))
    }
}

internal fun openExternalLegalUrl(context: Context, url: String) {
    runCatching {
        val intent =
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        context.startActivity(intent)
    }
}

@Composable
fun LegalSectionDialog(
    title: String,
    sections: List<Pair<String, String>>,
    onDismiss: () -> Unit,
    links: List<Pair<String, String>> = emptyList(),
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                sections.forEach { (heading, body) ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = heading,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = body,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                links.forEach { (label, url) ->
                    OutlinedButton(
                        onClick = { openExternalLegalUrl(context, url) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(label)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
        },
    )
}
