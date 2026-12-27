package io.appfactory.cratepin.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.cratepin.BuildConfig
import io.appfactory.cratepin.R
import io.appfactory.cratepin.platform.AppTier
import io.appfactory.cratepin.platform.BillingCatalogState
import io.appfactory.cratepin.platform.BillingPlanOption
import io.appfactory.cratepin.platform.BillingProductOffer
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
    val activity = CratePinShareHelper.findActivity(context)
    var showPrivacy by rememberSaveable { mutableStateOf(false) }
    var showTerms by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("subscription_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { SubscriptionTopBar(onBack = viewModel::closeSubRoute) }
        item { CurrentPlanStatusCard(appTier = state.appTier) }
        item { TierComparisonCard() }
        item {
            PricingPreviewSection(
                selectedCycle = state.selectedPlanCycle,
                catalog = state.billingCatalog,
                onSelectCycle = viewModel::selectBillingPlanCycle,
            )
        }
        item {
            SubscriptionActionsCard(
                appTier = state.appTier,
                isBillingLive = state.isBillingLive,
                selectedCycle = state.selectedPlanCycle,
                catalog = state.billingCatalog,
                onUpgrade = { viewModel.upgradeToProPreview(activity) },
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
        IconButton(
            onClick = onBack,
            modifier = Modifier.size(48.dp).testTag("subscription_back_button"),
        ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.sub_title),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.sub_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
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
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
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
private fun PricingPreviewSection(
    selectedCycle: BillingPlanCycle,
    catalog: BillingCatalogState,
    onSelectCycle: (BillingPlanCycle) -> Unit,
) {
    Column(
        modifier = Modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.sub_choose_plan), style = MaterialTheme.typography.titleMedium)
        BillingPlanCycle.entries.forEach { cycle ->
            val planOption = cycle.toBillingPlanOption()
            BillingPlanCycleCard(
                cycle = cycle,
                planOption = planOption,
                offer = catalog.offers[planOption],
                selected = cycle == selectedCycle,
                onSelect = { onSelectCycle(cycle) },
            )
        }
    }
}

@Composable
private fun BillingPlanCycleCard(
    cycle: BillingPlanCycle,
    planOption: BillingPlanOption,
    offer: BillingProductOffer?,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    val priceText = offer?.formattedPrice ?: cycle.price
    val subtitleText =
        if (offer?.hasIntroOffer == true) {
            stringResource(
                R.string.plan_intro_then_cycle,
                offer.introFormattedPrice.orEmpty(),
                formatOfferCyclePrice(planOption, offer.formattedPrice),
            )
        } else {
            stringResource(cycle.periodNoteRes)
        }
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
            .heightIn(min = 56.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .testTag(planOption.tag),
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
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    cycle.badgeRes?.let { TactileSpecChip(text = stringResource(it)) }
                }
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = priceText,
                style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun SubscriptionActionsCard(
    appTier: AppTier,
    isBillingLive: Boolean,
    selectedCycle: BillingPlanCycle,
    catalog: BillingCatalogState,
    onUpgrade: () -> Unit,
    onSwitchToFree: () -> Unit,
    onRestore: () -> Unit,
    onManagePlaySub: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
) {
    val planOption = selectedCycle.toBillingPlanOption()
    val selectedOffer = catalog.offers[planOption]
    val priceText = selectedOffer?.formattedPrice ?: selectedCycle.price
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SubscriptionUpgradeCta(
                appTier = appTier,
                isBillingLive = isBillingLive,
                selectedCycle = selectedCycle,
                selectedOffer = selectedOffer,
                priceText = priceText,
                onUpgrade = onUpgrade,
                onSwitchToFree = onSwitchToFree,
            )
            PlanDisclosureNotice(
                isPro = appTier == AppTier.PRO,
                isBillingLive = isBillingLive,
                hasPendingPurchase = catalog.hasPendingPurchase,
                selectedPlan = planOption,
                selectedOffer = selectedOffer,
                fallbackPrice = selectedCycle.price,
            )
            SubscriptionRestoreManageRow(onRestore = onRestore, onManagePlaySub = onManagePlaySub)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                TextButton(onClick = onOpenTerms, modifier = Modifier.testTag("sub_terms_button")) {
                    Text(stringResource(R.string.settings_terms_of_service), maxLines = 2, textAlign = TextAlign.Center)
                }
                TextButton(onClick = onOpenPrivacy, modifier = Modifier.testTag("sub_privacy_button")) {
                    Text(stringResource(R.string.settings_privacy_policy), maxLines = 2, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun SubscriptionUpgradeCta(
    appTier: AppTier,
    isBillingLive: Boolean,
    selectedCycle: BillingPlanCycle,
    selectedOffer: BillingProductOffer?,
    priceText: String,
    onUpgrade: () -> Unit,
    onSwitchToFree: () -> Unit,
) {
    if (appTier != AppTier.PRO) {
        if (isBillingLive || DistributionInfo.IS_FOSS || BuildConfig.DEBUG) {
            val cycleTitle = stringResource(selectedCycle.titleRes)
            val ctaLabel =
                if (isBillingLive && selectedOffer?.hasIntroOffer == true) {
                    stringResource(R.string.cta_start_intro_7d, selectedOffer.introFormattedPrice.orEmpty())
                } else {
                    stringResource(R.string.sub_activate_pro, cycleTitle, priceText)
                }
            Button(
                onClick = onUpgrade,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("subscription_upgrade_button"),
            ) {
                Text(
                    text = ctaLabel,
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    } else if (!isBillingLive) {
        OutlinedButton(
            onClick = onSwitchToFree,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("subscription_downgrade_button"),
        ) {
            Text(
                stringResource(R.string.sub_switch_free),
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SubscriptionRestoreManageRow(
    onRestore: () -> Unit,
    onManagePlaySub: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = onRestore,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("restore_purchases_button"),
        ) {
            Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                stringResource(R.string.action_restore),
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!DistributionInfo.IS_FOSS) {
            OutlinedButton(
                onClick = onManagePlaySub,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("manage_subscription_button"),
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    stringResource(R.string.sub_manage),
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun PlanDisclosureNotice(
    isPro: Boolean,
    isBillingLive: Boolean,
    hasPendingPurchase: Boolean,
    selectedPlan: BillingPlanOption,
    selectedOffer: BillingProductOffer?,
    fallbackPrice: String,
) {
    if (hasPendingPurchase) {
        Text(
            text = stringResource(R.string.sub_pending_notice),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().testTag("sub_pending_notice"),
        )
    } else if (isBillingLive && !isPro && selectedOffer?.hasIntroOffer == true) {
        Text(
            text =
            stringResource(
                R.string.sub_disclosure_renewal,
                selectedOffer.introFormattedPrice.orEmpty(),
                formatOfferCyclePrice(selectedPlan, selectedOffer.formattedPrice),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().testTag("sub_renewal_disclosure"),
        )
    } else if (isBillingLive && !isPro && selectedPlan.isSubscription) {
        val displayPrice =
            selectedOffer?.formattedPrice?.let { formatOfferCyclePrice(selectedPlan, it) }
                ?: fallbackPrice
        Text(
            text = stringResource(R.string.sub_disclosure_renewal_standard, displayPrice),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().testTag("sub_renewal_disclosure"),
        )
    }
}

@Composable
private fun formatOfferCyclePrice(
    plan: BillingPlanOption,
    formattedPrice: String,
): String = when (plan) {
    BillingPlanOption.MONTHLY -> formattedPrice + stringResource(R.string.cycle_short_monthly)
    BillingPlanOption.YEARLY -> formattedPrice + stringResource(R.string.cycle_short_yearly)
    BillingPlanOption.LIFETIME -> formattedPrice
}
