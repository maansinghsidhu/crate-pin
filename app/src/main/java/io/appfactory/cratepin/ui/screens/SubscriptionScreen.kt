package io.appfactory.cratepin.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.cratepin.R
import io.appfactory.cratepin.platform.AppTier
import io.appfactory.cratepin.platform.CratePinShareHelper
import io.appfactory.cratepin.platform.DistributionInfo
import io.appfactory.cratepin.ui.BillingPlanCycle
import io.appfactory.cratepin.ui.CratePinUiState
import io.appfactory.cratepin.ui.CratePinViewModel
import io.appfactory.cratepin.ui.components.EmbossedLabelTapeBadge
import io.appfactory.cratepin.ui.components.TactileSpecChip
import io.appfactory.cratepin.ui.theme.LocalCratePinColors
import io.appfactory.cratepin.ui.theme.MonoCodeStyle

@Composable
fun SubscriptionScreen(state: CratePinUiState, viewModel: CratePinViewModel, modifier: Modifier = Modifier) {
    BackHandler(onBack = viewModel::closeSubRoute)
    val context = LocalContext.current
    var showPrivacy by rememberSaveable { mutableStateOf(false) }
    var showTerms by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { SubscriptionTopBar(onBack = viewModel::closeSubRoute) }
        item { CurrentPlanStatusCard(appTier = state.appTier) }
        item { TierComparisonCard() }
        item {
            PricingPreviewSection(
                selectedCycle = state.selectedPlanCycle,
                onSelectCycle = viewModel::selectBillingPlanCycle,
            )
        }
        item {
            SubscriptionActionsCard(
                appTier = state.appTier,
                selectedCycle = state.selectedPlanCycle,
                onUpgrade = viewModel::upgradeToProPreview,
                onSwitchToFree = { viewModel.setAppTier(AppTier.FREE) },
                onRestore = viewModel::restorePurchases,
                onManagePlaySub = {
                    val opened =
                        if (!DistributionInfo.IS_FOSS) {
                            CratePinShareHelper.openExternalUrl(
                                context,
                                "https://play.google.com/store/account/subscriptions",
                            )
                        } else {
                            false
                        }
                    if (!opened) {
                        viewModel.restorePurchases()
                    }
                },
                onOpenPrivacy = { showPrivacy = true },
                onOpenTerms = { showTerms = true },
            )
        }
    }

    if (showPrivacy) {
        LegalSectionDialog(
            title = stringResource(R.string.legal_privacy_dialog_title),
            sections = CratePinLegalCopy.privacyPolicySections(),
            onDismiss = { showPrivacy = false },
        )
    }
    if (showTerms) {
        LegalSectionDialog(
            title = stringResource(R.string.legal_terms_dialog_title),
            sections = CratePinLegalCopy.termsOfServiceSections(),
            onDismiss = { showTerms = false },
        )
    }
}

@Composable
private fun SubscriptionTopBar(onBack: () -> Unit) {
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
                text = stringResource(R.string.sub_title),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.sub_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CurrentPlanStatusCard(appTier: AppTier) {
    val extended = LocalCratePinColors.current
    val isPro = appTier == AppTier.PRO
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.4.dp,
            color = if (isPro) extended.circuitEmerald else MaterialTheme.colorScheme.primary,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        imageVector = if (isPro) Icons.Rounded.WorkspacePremium else Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = if (isPro) extended.circuitEmerald else MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(
                            if (isPro) R.string.sub_status_pro_title else R.string.sub_status_free_title,
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                EmbossedLabelTapeBadge(
                    codeText = stringResource(if (isPro) R.string.tier_pro else R.string.tier_free),
                )
            }
            Text(
                text = stringResource(if (isPro) R.string.sub_status_pro_desc else R.string.sub_status_free_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TierComparisonCard() {
    val extended = LocalCratePinColors.current
    val freeFeatures = listOf(
        stringResource(R.string.sub_free_feat_1),
        stringResource(R.string.sub_free_feat_2),
        stringResource(R.string.sub_free_feat_3),
        stringResource(R.string.sub_free_feat_4),
        stringResource(R.string.sub_free_feat_5),
    )
    val proFeatures = listOf(
        stringResource(R.string.sub_pro_feat_1),
        stringResource(R.string.sub_pro_feat_2),
        stringResource(R.string.sub_pro_feat_3),
        stringResource(R.string.sub_pro_feat_4),
    )
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.sub_compare_title), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(R.string.sub_free_forever),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            freeFeatures.forEach { feature ->
                FeatureRow(text = feature, tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.size(2.dp))
            Text(
                text = stringResource(R.string.sub_pro_toolkit_header),
                style = MaterialTheme.typography.labelMedium,
                color = extended.circuitEmerald,
            )
            proFeatures.forEach { feature ->
                FeatureRow(text = feature, tint = extended.circuitEmerald)
            }
        }
    }
}

@Composable
private fun FeatureRow(text: String, tint: androidx.compose.ui.graphics.Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Text(text = text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun PricingPreviewSection(selectedCycle: BillingPlanCycle, onSelectCycle: (BillingPlanCycle) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.sub_choose_plan), style = MaterialTheme.typography.titleMedium)
        BillingPlanCycle.entries.forEach { cycle ->
            val selected = cycle == selectedCycle
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                } else {
                    MaterialTheme.colorScheme.surface
                },
                border = BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectCycle(cycle) },
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                stringResource(cycle.titleRes),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            cycle.badgeRes?.let { TactileSpecChip(text = stringResource(it)) }
                        }
                        Text(
                            text = stringResource(cycle.periodNoteRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = cycle.price,
                        style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun SubscriptionActionsCard(
    appTier: AppTier,
    selectedCycle: BillingPlanCycle,
    onUpgrade: () -> Unit,
    onSwitchToFree: () -> Unit,
    onRestore: () -> Unit,
    onManagePlaySub: () -> Unit,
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
            if (appTier != AppTier.PRO) {
                Button(
                    onClick = onUpgrade,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    val cycleTitle = stringResource(selectedCycle.titleRes)
                    Text(
                        text = stringResource(R.string.sub_activate_pro, cycleTitle, selectedCycle.price),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                OutlinedButton(
                    onClick = onSwitchToFree,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text(
                        stringResource(R.string.sub_switch_free),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onRestore,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_restore), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (!DistributionInfo.IS_FOSS) {
                    OutlinedButton(
                        onClick = onManagePlaySub,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.sub_manage), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                TextButton(onClick = onOpenTerms) { Text(stringResource(R.string.settings_terms_of_service)) }
                TextButton(onClick = onOpenPrivacy) { Text(stringResource(R.string.settings_privacy_policy)) }
            }
        }
    }
}
