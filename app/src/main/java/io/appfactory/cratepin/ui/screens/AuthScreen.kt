package io.appfactory.cratepin.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.cratepin.R
import io.appfactory.cratepin.platform.CratePinShareHelper
import io.appfactory.cratepin.ui.AuthScreenMode
import io.appfactory.cratepin.ui.CratePinUiState
import io.appfactory.cratepin.ui.CratePinViewModel
import io.appfactory.cratepin.ui.components.EmbossedLabelTapeBadge
import io.appfactory.cratepin.ui.theme.LocalCratePinColors

@Composable
fun AuthScreen(state: CratePinUiState, viewModel: CratePinViewModel, modifier: Modifier = Modifier) {
    BackHandler(onBack = viewModel::closeSubRoute)
    val context = LocalContext.current
    val activity = CratePinShareHelper.findActivity(context)
    val authState = state.authUiState
    var displayName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var showResetDialog by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { AuthTopBar(onBack = viewModel::closeSubRoute) }
        item { BlueprintAuthHeroCard(supportsCloud = state.supportsCloudAccounts) }
        if (!state.supportsCloudAccounts) {
            item { FossOfflineAuthCard(onContinueOffline = viewModel::closeSubRoute) }
        } else {
            item {
                AuthActionCard(
                    state = state,
                    mode = authState.mode,
                    displayName = displayName,
                    email = email,
                    password = password,
                    showPassword = showPassword,
                    onDisplayNameChange = { displayName = it },
                    onEmailChange = { email = it },
                    onPasswordChange = { password = it },
                    onTogglePassword = { showPassword = !showPassword },
                    onSelectMode = viewModel::setAuthMode,
                    onGoogleSignIn = { viewModel.signInWithGoogle(activity) },
                    onSubmitEmail = {
                        if (authState.mode == AuthScreenMode.SIGN_IN) {
                            viewModel.signInWithEmail(email, password)
                        } else {
                            viewModel.createAccountWithEmail(displayName, email, password)
                        }
                    },
                    onForgotPassword = { showResetDialog = true },
                )
            }
            item {
                OutlinedButton(
                    onClick = viewModel::closeSubRoute,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text(
                        stringResource(R.string.auth_continue_offline_full),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }

    if (showResetDialog) {
        ForgotPasswordDialog(
            initialEmail = email,
            onDismiss = { showResetDialog = false },
            onSend = { targetEmail ->
                showResetDialog = false
                viewModel.sendPasswordReset(targetEmail)
            },
        )
    }
}

@Composable
private fun AuthTopBar(onBack: () -> Unit) {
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
                text = stringResource(R.string.auth_title),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.auth_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BlueprintAuthHeroCard(supportsCloud: Boolean) {
    val extended = LocalCratePinColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                EmbossedLabelTapeBadge(
                    codeText = stringResource(
                        if (supportsCloud) R.string.auth_badge_cloud else R.string.auth_badge_offline,
                    ),
                )
                Icon(
                    imageVector = Icons.Rounded.CloudDone,
                    contentDescription = null,
                    tint = extended.circuitEmerald,
                )
            }
            BlueprintCrateHeroArtwork(modifier = Modifier.fillMaxWidth().height(112.dp))
            Text(
                text = stringResource(R.string.auth_hero_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.auth_hero_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BlueprintCrateHeroArtwork(modifier: Modifier = Modifier) {
    val extended = LocalCratePinColors.current
    val gridColor = extended.gridHairline
    val cyan = extended.blueprintCyan
    val amber = extended.labelTapeAmber
    val emerald = extended.circuitEmerald
    val outline = MaterialTheme.colorScheme.outlineVariant

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val step = 18.dp.toPx()
        var gx = 0f
        while (gx <= w) {
            drawLine(gridColor.copy(alpha = 0.55f), Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
            gx += step
        }
        var gy = 0f
        while (gy <= h) {
            drawLine(gridColor.copy(alpha = 0.55f), Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
            gy += step
        }
        val boxW = 112.dp.toPx().coerceAtMost(w * 0.45f)
        val boxH = 68.dp.toPx()
        val left = (w - boxW) / 2f
        val top = (h - boxH) / 2f + 4.dp.toPx()
        drawRoundRect(
            color = cyan.copy(alpha = 0.14f),
            topLeft = Offset(left, top),
            size = Size(boxW, boxH),
            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
        )
        drawRoundRect(
            color = cyan,
            topLeft = Offset(left, top),
            size = Size(boxW, boxH),
            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
            style = Stroke(width = 2.dp.toPx()),
        )
        drawLine(
            color = cyan,
            start = Offset(left, top + 18.dp.toPx()),
            end = Offset(left + boxW, top + 18.dp.toPx()),
            strokeWidth = 1.6.dp.toPx(),
        )
        drawRoundRect(
            color = amber,
            topLeft = Offset(left + 12.dp.toPx(), top + 28.dp.toPx()),
            size = Size(44.dp.toPx(), 16.dp.toPx()),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
        )
        val pinCenter = Offset(left + boxW - 22.dp.toPx(), top + 40.dp.toPx())
        drawCircle(color = emerald.copy(alpha = 0.24f), radius = 15.dp.toPx(), center = pinCenter)
        drawCircle(color = emerald, radius = 7.dp.toPx(), center = pinCenter)
        val tickPath = Path().apply {
            moveTo(left - 14.dp.toPx(), top)
            lineTo(left - 6.dp.toPx(), top)
            moveTo(left - 14.dp.toPx(), top + boxH)
            lineTo(left - 6.dp.toPx(), top + boxH)
            moveTo(left - 10.dp.toPx(), top)
            lineTo(left - 10.dp.toPx(), top + boxH)
        }
        drawPath(path = tickPath, color = outline, style = Stroke(width = 1.4.dp.toPx()))
    }
}

@Composable
private fun FossOfflineAuthCard(onContinueOffline: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.auth_foss_title), style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text = stringResource(R.string.auth_foss_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onContinueOffline,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.auth_continue_offline))
            }
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun AuthActionCard(
    state: CratePinUiState,
    mode: AuthScreenMode,
    displayName: String,
    email: String,
    password: String,
    showPassword: Boolean,
    onDisplayNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePassword: () -> Unit,
    onSelectMode: (AuthScreenMode) -> Unit,
    onGoogleSignIn: () -> Unit,
    onSubmitEmail: () -> Unit,
    onForgotPassword: () -> Unit,
) {
    val authState = state.authUiState
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = onGoogleSignIn,
                enabled = !authState.isBusy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                if (authState.isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    stringResource(R.string.auth_continue_google),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            AuthEmailDivider()
            AuthModeSelector(mode = mode, onSelectMode = onSelectMode)
            AuthStatusBanners(errorMessage = authState.errorMessage, infoMessage = authState.infoMessage)

            AuthCredentialsFields(
                mode = mode,
                displayName = displayName,
                email = email,
                password = password,
                showPassword = showPassword,
                isBusy = authState.isBusy,
                onDisplayNameChange = onDisplayNameChange,
                onEmailChange = onEmailChange,
                onPasswordChange = onPasswordChange,
                onTogglePassword = onTogglePassword,
                onSubmitEmail = onSubmitEmail,
                onForgotPassword = onForgotPassword,
            )

            Button(
                onClick = onSubmitEmail,
                enabled = !authState.isBusy && email.isNotBlank() && password.isNotBlank(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                val submitRes = if (mode == AuthScreenMode.SIGN_IN) {
                    R.string.auth_submit_sign_in
                } else {
                    R.string.auth_mode_create_account
                }
                Text(text = stringResource(submitRes), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun AuthEmailDivider() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        HorizontalDivider(modifier = Modifier.weight(1f))
        Text(
            text = stringResource(R.string.auth_or_email),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider(modifier = Modifier.weight(1f))
    }
}

@Suppress("LongParameterList")
@Composable
private fun AuthCredentialsFields(
    mode: AuthScreenMode,
    displayName: String,
    email: String,
    password: String,
    showPassword: Boolean,
    isBusy: Boolean,
    onDisplayNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePassword: () -> Unit,
    onSubmitEmail: () -> Unit,
    onForgotPassword: () -> Unit,
) {
    if (mode == AuthScreenMode.CREATE_ACCOUNT) {
        OutlinedTextField(
            value = displayName,
            onValueChange = onDisplayNameChange,
            label = { Text(stringResource(R.string.auth_display_name_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
    }
    OutlinedTextField(
        value = email,
        onValueChange = onEmailChange,
        label = { Text(stringResource(R.string.auth_email_label)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = password,
        onValueChange = onPasswordChange,
        label = { Text(stringResource(R.string.auth_password_label)) },
        singleLine = true,
        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { if (!isBusy) onSubmitEmail() }),
        trailingIcon = {
            IconButton(onClick = onTogglePassword) {
                Icon(
                    imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = stringResource(
                        if (showPassword) R.string.auth_cd_hide_password else R.string.auth_cd_show_password,
                    ),
                )
            }
        },
        supportingText = if (mode == AuthScreenMode.CREATE_ACCOUNT) {
            { Text(stringResource(R.string.auth_password_hint)) }
        } else {
            null
        },
        modifier = Modifier.fillMaxWidth(),
    )
    if (mode == AuthScreenMode.SIGN_IN) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onForgotPassword, enabled = !isBusy) {
                Text(stringResource(R.string.auth_forgot_password))
            }
        }
    }
}

@Composable
private fun AuthModeSelector(mode: AuthScreenMode, onSelectMode: (AuthScreenMode) -> Unit) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        AuthScreenMode.entries.forEachIndexed { idx, entry ->
            SegmentedButton(
                selected = mode == entry,
                onClick = { onSelectMode(entry) },
                shape = SegmentedButtonDefaults.itemShape(idx, AuthScreenMode.entries.size),
                label = {
                    Text(
                        text = stringResource(
                            if (entry == AuthScreenMode.SIGN_IN) {
                                R.string.auth_mode_sign_in
                            } else {
                                R.string.auth_mode_create_account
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

@Composable
private fun AuthStatusBanners(errorMessage: String?, infoMessage: String?) {
    if (!errorMessage.isNullOrBlank()) {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.padding(12.dp),
            )
        }
    }
    if (!infoMessage.isNullOrBlank()) {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = infoMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(12.dp),
            )
        }
    }
}

@Composable
private fun ForgotPasswordDialog(initialEmail: String, onDismiss: () -> Unit, onSend: (String) -> Unit) {
    var resetEmail by rememberSaveable { mutableStateOf(initialEmail) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.auth_reset_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.auth_reset_body),
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = resetEmail,
                    onValueChange = { resetEmail = it },
                    label = { Text(stringResource(R.string.auth_email_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSend(resetEmail) },
                enabled = resetEmail.contains('@'),
            ) {
                Text(stringResource(R.string.auth_reset_send))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
