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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.OpenInNew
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
            title = "CratePin Privacy Policy",
            sections = CratePinLegalCopy.PRIVACY_POLICY_SECTIONS,
            onDismiss = { showPrivacy = false },
        )
    }
    if (showTerms) {
        LegalSectionDialog(
            title = "CratePin Terms of Service",
            sections = CratePinLegalCopy.TERMS_OF_SERVICE_SECTIONS,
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
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "CratePin Plan & Pro Toolkit",
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "Unlimited core vault forever · Optional Pro toolkit",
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
                        text = if (isPro) "CratePin Pro Active" else "CratePin Free Plan",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                EmbossedLabelTapeBadge(codeText = if (isPro) "PRO" else "FREE")
            }
            Text(
                text = if (isPro) {
                    "All on-device AI tagging, Nameplate Serial OCR, multi-up Avery/Thermal PDFs, " +
                        "and Insurance Valuation Packets are unlocked."
                } else {
                    "You have unlimited rooms, bins, items, photo pins, breaker maps, QR codes, and " +
                        "AES-256 backups. Upgrade anytime for on-device AI & PDF exports."
                },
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
        "Unlimited rooms, bins, items & panels",
        "Interactive 1x–4x photo pinning canvas",
        "Dual-column electrical breaker schematic",
        "Offline QR label generator & scanner",
        "AES-256-GCM encrypted ZIP backups",
    )
    val proFeatures = listOf(
        "On-device AI Bin Vision Tagger",
        "Appliance & Tool Nameplate Serial OCR",
        "Avery (5160/5163/5164) & 4x6 Thermal QR PDFs",
        "Home Insurance Replacement-Value PDF Dossier",
    )
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Free vs. CratePin Pro", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "FREE FOREVER",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            freeFeatures.forEach { feature ->
                FeatureRow(text = feature, tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.size(2.dp))
            Text(
                text = "PRO TOOLKIT (ON-DEVICE AI & PRINT PDF)",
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
        Text("Choose Your Plan", style = MaterialTheme.typography.titleMedium)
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
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(cycle.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            cycle.badge?.let { TactileSpecChip(text = it) }
                        }
                        Text(
                            text = cycle.periodNote,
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
                    Text(
                        text = "Activate Pro (${selectedCycle.title} · ${selectedCycle.price})",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                OutlinedButton(
                    onClick = onSwitchToFree,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text("Switch Back to Free Plan", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onRestore,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Restore", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (!DistributionInfo.IS_FOSS) {
                    OutlinedButton(
                        onClick = onManagePlaySub,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Manage", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                TextButton(onClick = onOpenTerms) { Text("Terms of Service") }
                TextButton(onClick = onOpenPrivacy) { Text("Privacy Policy") }
            }
        }
    }
}
