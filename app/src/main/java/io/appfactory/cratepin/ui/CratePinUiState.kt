package io.appfactory.cratepin.ui

import android.net.Uri
import androidx.annotation.StringRes
import io.appfactory.cratepin.R
import io.appfactory.cratepin.data.preferences.UserPreferences
import io.appfactory.cratepin.domain.export.LabelSheetTemplate
import io.appfactory.cratepin.domain.model.BreakerPanel
import io.appfactory.cratepin.domain.model.CircuitBreaker
import io.appfactory.cratepin.domain.model.InventoryItem
import io.appfactory.cratepin.domain.model.RoomZone
import io.appfactory.cratepin.domain.model.StorageBin
import io.appfactory.cratepin.domain.model.UnifiedSearchResult
import io.appfactory.cratepin.domain.model.VaultSummaryStats
import io.appfactory.cratepin.domain.vision.BinVisionAnalysis
import io.appfactory.cratepin.domain.vision.NameplateExtraction
import io.appfactory.cratepin.platform.AccountState
import io.appfactory.cratepin.platform.AppTier
import io.appfactory.cratepin.platform.AuthMethod
import io.appfactory.cratepin.platform.BillingCatalogState
import io.appfactory.cratepin.platform.BillingPlanOption
import io.appfactory.cratepin.platform.EntitlementSource

enum class CratePinTab(val label: String) {
    VAULT("Vault"),
    BREAKERS("Breakers"),
    SCAN("Scan"),
    STUDIO("Studio"),
    ;

    @get:StringRes
    val labelRes: Int
        get() = when (this) {
            VAULT -> R.string.nav_vault
            BREAKERS -> R.string.nav_breakers
            SCAN -> R.string.nav_scan
            STUDIO -> R.string.nav_studio
        }
}

enum class AppSubRoute {
    NONE,
    SETTINGS,
    AUTH,
    SUBSCRIPTION,
}

enum class AuthScreenMode {
    SIGN_IN,
    CREATE_ACCOUNT,
}

enum class DeleteAccountStep {
    NONE,
    CONFIRM_WARNING,
    CONFIRM_FINAL,
    REAUTH_REQUIRED,
}

enum class BillingPlanCycle(val title: String, val price: String, val periodNote: String, val badge: String?) {
    MONTHLY("Monthly", "$2.99", "per month · cancel anytime", null),
    YEARLY("Yearly", "$19.99", "per year · $1.67/mo", "SAVE 44%"),
    LIFETIME("Lifetime", "$39.99", "one-time purchase · forever", "BEST VALUE"),
    ;

    @get:StringRes
    val titleRes: Int
        get() = when (this) {
            MONTHLY -> R.string.plan_monthly_title
            YEARLY -> R.string.plan_yearly_title
            LIFETIME -> R.string.plan_lifetime_title
        }

    @get:StringRes
    val periodNoteRes: Int
        get() = when (this) {
            MONTHLY -> R.string.plan_monthly_period
            YEARLY -> R.string.plan_yearly_period
            LIFETIME -> R.string.plan_lifetime_period
        }

    @get:StringRes
    val badgeRes: Int?
        get() = when (this) {
            MONTHLY -> null
            YEARLY -> R.string.plan_yearly_badge
            LIFETIME -> R.string.plan_lifetime_badge
        }

    fun toBillingPlanOption(): BillingPlanOption = when (this) {
        MONTHLY -> BillingPlanOption.MONTHLY
        YEARLY -> BillingPlanOption.YEARLY
        LIFETIME -> BillingPlanOption.LIFETIME
    }
}

data class AuthUiState(
    val mode: AuthScreenMode = AuthScreenMode.SIGN_IN,
    val isBusy: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
)

data class DeleteAccountUiState(
    val step: DeleteAccountStep = DeleteAccountStep.NONE,
    val isBusy: Boolean = false,
    val reauthMethod: AuthMethod = AuthMethod.EMAIL_PASSWORD,
    val errorMessage: String? = null,
)

enum class BinFlagFilter(val label: String) {
    ALL("All"),
    FRAGILE("Fragile"),
    SEASONAL("Seasonal"),
    PINNED("Widget Pinned"),
    ;

    @get:StringRes
    val labelRes: Int
        get() = when (this) {
            ALL -> R.string.filter_all
            FRAGILE -> R.string.filter_fragile
            SEASONAL -> R.string.filter_seasonal
            PINNED -> R.string.filter_pinned
        }
}

enum class BreakerViewMode(val label: String) {
    PHOTO_MAP("Photo Pin Map"),
    LOAD_CENTER("Panel Diagram"),
    LIST("Circuit List"),
    ;

    @get:StringRes
    val labelRes: Int
        get() = when (this) {
            PHOTO_MAP -> R.string.breaker_mode_photo_map
            LOAD_CENTER -> R.string.breaker_mode_load_center
            LIST -> R.string.breaker_mode_list
        }
}

enum class ScanStudioMode(val label: String, val isPro: Boolean) {
    QR_SCANNER("QR Sticker", false),
    AI_BIN_TAGGER("AI Bin Tagger", true),
    NAMEPLATE_OCR("Serial OCR", true),
    ;

    @get:StringRes
    val labelRes: Int
        get() = when (this) {
            QR_SCANNER -> R.string.scan_mode_qr
            AI_BIN_TAGGER -> R.string.scan_mode_ai_bin
            NAMEPLATE_OCR -> R.string.scan_mode_nameplate
        }
}

data class ScanAnalysisState(
    val isScanning: Boolean = false,
    val torchEnabled: Boolean = false,
    val lastEngineName: String = "",
    val detectedQrPayload: String? = null,
    val matchedBinId: String? = null,
    val matchedBreakerId: String? = null,
    val rawOcrText: String = "",
    val binVisionAnalysis: BinVisionAnalysis? = null,
    val nameplateExtraction: NameplateExtraction? = null,
    val statusBanner: String = "",
)

data class StudioExportState(
    val selectedTemplate: LabelSheetTemplate = LabelSheetTemplate.AVERY_5163,
    val startSlotOffset: Int = 0,
    val includeItemSummaryOnLabels: Boolean = true,
    val selectedLabelBinIds: Set<String> = emptySet(),
    val packetTitle: String? = null,
    val includePhotoIndexInPacket: Boolean = true,
    val includeBreakersInPacket: Boolean = true,
    val isBusy: Boolean = false,
    val lastGeneratedFilePath: String? = null,
    val statusMessage: String = "",
)

data class CratePinUiState(
    val activeTab: CratePinTab = CratePinTab.VAULT,
    val subRoute: AppSubRoute = AppSubRoute.NONE,
    val rooms: List<RoomZone> = emptyList(),
    val bins: List<StorageBin> = emptyList(),
    val items: List<InventoryItem> = emptyList(),
    val panels: List<BreakerPanel> = emptyList(),
    val breakers: List<CircuitBreaker> = emptyList(),
    val stats: VaultSummaryStats = VaultSummaryStats(),
    val searchQuery: String = "",
    val searchResults: List<UnifiedSearchResult> = emptyList(),
    val selectedRoomIdFilter: String? = null,
    val binFlagFilter: BinFlagFilter = BinFlagFilter.ALL,
    val activeBinId: String? = null,
    val activePanelId: String? = null,
    val breakerViewMode: BreakerViewMode = BreakerViewMode.PHOTO_MAP,
    val scanMode: ScanStudioMode = ScanStudioMode.QR_SCANNER,
    val scanState: ScanAnalysisState = ScanAnalysisState(),
    val studioState: StudioExportState = StudioExportState(),
    val preferences: UserPreferences = UserPreferences(),
    val appTier: AppTier = AppTier.FREE,
    val entitlementSource: EntitlementSource = EntitlementSource.DEFAULT_FREE,
    val billingCatalog: BillingCatalogState = BillingCatalogState(),
    val isBillingLive: Boolean = false,
    val accountState: AccountState = AccountState.SignedOut,
    val supportsCloudAccounts: Boolean = false,
    val isFirebaseConfigured: Boolean = false,
    val isCloudSyncSupported: Boolean = false,
    val authUiState: AuthUiState = AuthUiState(),
    val deleteAccountState: DeleteAccountUiState = DeleteAccountUiState(),
    val selectedPlanCycle: BillingPlanCycle = BillingPlanCycle.YEARLY,
    val snackbarMessage: String? = null,
    val pendingNewBinTrigger: Boolean = false,
    val sharedPhotoUri: Uri? = null,
    val isDataLoaded: Boolean = false,
)

data class BinDraft(
    val roomId: String,
    val label: String,
    val codeTag: String = "",
    val shelfPosition: String = "",
    val category: String = "General",
    val notes: String = "",
)

data class BinFlags(
    val isFragile: Boolean = false,
    val isSeasonal: Boolean = false,
    val isPinnedToWidget: Boolean = false,
)

data class ItemDraft(
    val binId: String,
    val name: String,
    val category: String = "General",
    val quantity: Int = 1,
    val valueCents: Long = 0L,
    val notes: String = "",
)

data class ItemHardwareMeta(
    val brand: String = "",
    val modelNumber: String = "",
    val serialNumber: String = "",
    val tagsCsv: String = "",
    val pinX: Float? = null,
    val pinY: Float? = null,
)

data class BreakerDraft(
    val slotNumber: Int,
    val label: String,
    val amperage: Int = 20,
    val voltage: Int = 120,
    val poleCount: Int = 1,
    val notes: String = "",
)

data class BreakerConfig(
    val type: io.appfactory.cratepin.domain.model.BreakerType =
        io.appfactory.cratepin.domain.model.BreakerType.STANDARD,
    val status: io.appfactory.cratepin.domain.model.BreakerStatus =
        io.appfactory.cratepin.domain.model.BreakerStatus.ON,
    val roomId: String? = null,
    val isCritical: Boolean = false,
    val pinX: Float? = null,
    val pinY: Float? = null,
)
