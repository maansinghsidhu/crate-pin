package io.appfactory.cratepin.ui.screens

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import io.appfactory.cratepin.platform.AuthMethod
import io.appfactory.cratepin.ui.DeleteAccountStep
import io.appfactory.cratepin.ui.DeleteAccountUiState

@Composable
fun LogoutConfirmDialog(onDismiss: () -> Unit, onConfirmLogout: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sign Out of CratePin?") },
        text = {
            Text(
                text = "Your local rooms, storage bins, photos, and circuit breaker panels stay safely on " +
                    "this device. Cloud backup sync will pause until you sign back in.",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(onClick = onConfirmLogout) { Text("Log Out") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun ClearCacheConfirmDialog(onDismiss: () -> Unit, onConfirmClear: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Clear Temporary Cache?") },
        text = {
            Text(
                text = "Removes temporary thumbnails and exported PDF/sticker cache files. Your saved bins, " +
                    "item photos, breaker maps, and ZIP backups will NOT be deleted.",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(onClick = onConfirmClear) { Text("Clear Cache") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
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
    when (state.step) {
        DeleteAccountStep.NONE -> Unit
        DeleteAccountStep.CONFIRM_WARNING -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Delete Cloud Account?") },
                text = {
                    Text(
                        text = "Step 1 of 2: Deleting your account permanently removes your sign-in profile " +
                            "and all synced metadata in CratePin's cloud database. Your local on-device vault " +
                            "will remain offline unless you uninstall the app.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                },
                confirmButton = {
                    Button(
                        onClick = onAdvanceConfirm,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    ) {
                        Text("Continue")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) { Text("Keep Account") }
                },
            )
        }
        DeleteAccountStep.CONFIRM_FINAL -> {
            AlertDialog(
                onDismissRequest = { if (!state.isBusy) onDismiss() },
                title = { Text("Confirm Permanent Deletion") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Step 2 of 2: This action cannot be undone. All cloud rooms, bins, " +
                                "breakers, and stats for your account will be erased permanently.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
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
                        Text(if (state.isBusy) "Deleting..." else "Delete Forever")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss, enabled = !state.isBusy) { Text("Cancel") }
                },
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
private fun ReauthForDeleteDialog(
    method: AuthMethod,
    isBusy: Boolean,
    errorMessage: String?,
    onVerifyGoogle: () -> Unit,
    onVerifyPassword: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var password by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text("Verify Sign-In to Delete") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "For security, confirm your ${method.label} credentials before deleting cloud data " +
                        "and your account.",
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
                        label = { Text("Current Password") },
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
                    text = if (method == AuthMethod.GOOGLE) "Verify with Google" else "Verify & Delete",
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Cancel") }
        },
    )
}

@Composable
fun LegalSectionDialog(title: String, sections: List<Pair<String, String>>, onDismiss: () -> Unit) {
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
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Close") }
        },
    )
}
