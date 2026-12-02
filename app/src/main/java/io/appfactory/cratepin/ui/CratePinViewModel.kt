package io.appfactory.cratepin.ui

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import io.appfactory.cratepin.AppContainer
import io.appfactory.cratepin.BuildConfig
import io.appfactory.cratepin.MainActivity
import io.appfactory.cratepin.data.preferences.ThemePreference
import io.appfactory.cratepin.data.sample.SampleHomeBlueprint
import io.appfactory.cratepin.domain.backup.EncryptedVaultCodec
import io.appfactory.cratepin.domain.export.LabelSheetTemplate
import io.appfactory.cratepin.domain.model.BreakerPanel
import io.appfactory.cratepin.domain.model.CircuitBreaker
import io.appfactory.cratepin.domain.model.InventoryItem
import io.appfactory.cratepin.domain.model.RoomZone
import io.appfactory.cratepin.domain.model.StorageBin
import io.appfactory.cratepin.domain.model.UnifiedSearchResult
import io.appfactory.cratepin.domain.model.ZoneType
import io.appfactory.cratepin.domain.qr.ParsedQrCode
import io.appfactory.cratepin.domain.qr.QrPayloadCodec
import io.appfactory.cratepin.domain.vision.ApplianceNameplateParser
import io.appfactory.cratepin.domain.vision.BinVisionTagger
import io.appfactory.cratepin.domain.vision.VisionTagSuggestion
import io.appfactory.cratepin.platform.AccountState
import io.appfactory.cratepin.platform.AppTier
import io.appfactory.cratepin.platform.AuthMethod
import io.appfactory.cratepin.platform.CloudSyncSnapshotRequest
import io.appfactory.cratepin.platform.CratePinShareHelper
import io.appfactory.cratepin.platform.DeleteAccountResult
import io.appfactory.cratepin.platform.ImageBitmapUtils
import io.appfactory.cratepin.platform.InsurancePacketRequest
import io.appfactory.cratepin.platform.LabelSheetRequest
import io.appfactory.cratepin.platform.PdfExportEngine
import io.appfactory.cratepin.platform.QrBitmapGenerator
import io.appfactory.cratepin.platform.QuickBoxBreakerWidget
import io.appfactory.cratepin.platform.VisionScanOutput
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

// Coordinates unidirectional UI state across Vault, Breakers, Scan, Studio, and Platform services.
@Suppress("TooManyFunctions", "LargeClass")
class CratePinViewModel(
    private val appContext: Context,
    private val container: AppContainer,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val repository = container.repository
    private val preferencesRepo = container.preferencesRepository
    private val entitlementRepo = container.entitlementRepository
    private val accountAuthRepo = container.accountAuthRepository
    private val cloudSyncRepo = container.cloudSyncRepository
    private val accountCoordinator =
        AccountSyncCoordinator(appContext, accountAuthRepo, cloudSyncRepo, preferencesRepo)
    private val pendingCameraCapture = AtomicBoolean(false)

    private data class UiLocalControlState(
        val activeTab: CratePinTab = CratePinTab.VAULT,
        val subRoute: AppSubRoute = AppSubRoute.NONE,
        val searchQuery: String = "",
        val selectedRoomIdFilter: String? = null,
        val binFlagFilter: BinFlagFilter = BinFlagFilter.ALL,
        val activeBinId: String? = null,
        val activePanelId: String? = null,
        val breakerViewMode: BreakerViewMode = BreakerViewMode.PHOTO_MAP,
        val scanMode: ScanStudioMode = ScanStudioMode.QR_SCANNER,
        val scanState: ScanAnalysisState = ScanAnalysisState(),
        val studioState: StudioExportState = StudioExportState(),
        val authUiState: AuthUiState = AuthUiState(),
        val deleteAccountState: DeleteAccountUiState = DeleteAccountUiState(),
        val selectedPlanCycle: BillingPlanCycle = BillingPlanCycle.YEARLY,
        val snackbarMessage: String? = null,
        val pendingNewBinTrigger: Boolean = false,
        val sharedPhotoUri: Uri? = null,
    )

    private val localControl = MutableStateFlow(restoreInitialControlState())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val searchResultsFlow: StateFlow<List<UnifiedSearchResult>> =
        combine(
            localControl
                .map { it.searchQuery }
                .distinctUntilChanged(),
            repository.itemsFlow,
            repository.binsFlow,
            repository.breakersFlow,
        ) { query, _, _, _ -> query }
            .flatMapLatest { query ->
                flow {
                    if (query.isBlank()) {
                        emit(emptyList())
                    } else {
                        emit(withContext(Dispatchers.IO) { repository.searchUnified(query) })
                    }
                }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    private val dataSnapshotFlow =
        combine(
            repository.roomsFlow,
            repository.binsFlow,
            repository.itemsFlow,
            repository.panelsFlow,
            repository.breakersFlow,
        ) { rooms, bins, items, panels, breakers ->
            DataSnapshot(rooms, bins, items, panels, breakers)
        }

    private val platformFlow =
        combine(
            preferencesRepo.preferences,
            entitlementRepo.tier,
            entitlementRepo.source,
            accountAuthRepo.accountState,
        ) { prefs, tier, source, account ->
            PlatformSnapshot(prefs, tier, source, account)
        }

    val uiState: StateFlow<CratePinUiState> =
        combine(
            localControl,
            dataSnapshotFlow,
            repository.summaryStatsFlow,
            searchResultsFlow,
            platformFlow,
        ) { ctrl, data, stats, searchHits, platform ->
            val resolvedPanelId = ctrl.activePanelId ?: data.panels.firstOrNull()?.id
            CratePinUiState(
                activeTab = ctrl.activeTab,
                subRoute = ctrl.subRoute,
                rooms = data.rooms,
                bins = data.bins,
                items = data.items,
                panels = data.panels,
                breakers = data.breakers,
                stats = stats,
                searchQuery = ctrl.searchQuery,
                searchResults = searchHits,
                selectedRoomIdFilter = ctrl.selectedRoomIdFilter,
                binFlagFilter = ctrl.binFlagFilter,
                activeBinId = ctrl.activeBinId,
                activePanelId = resolvedPanelId,
                breakerViewMode = ctrl.breakerViewMode,
                scanMode = ctrl.scanMode,
                scanState = ctrl.scanState,
                studioState = ctrl.studioState,
                preferences = platform.prefs,
                appTier = platform.tier,
                entitlementSource = platform.source,
                accountState = platform.account,
                supportsCloudAccounts = accountAuthRepo.supportsCloudAccounts,
                isFirebaseConfigured = accountAuthRepo.isFirebaseConfigured,
                isCloudSyncSupported = cloudSyncRepo.isCloudSyncSupported,
                authUiState = ctrl.authUiState,
                deleteAccountState = ctrl.deleteAccountState,
                selectedPlanCycle = ctrl.selectedPlanCycle,
                snackbarMessage = ctrl.snackbarMessage,
                pendingNewBinTrigger = ctrl.pendingNewBinTrigger,
                sharedPhotoUri = ctrl.sharedPhotoUri,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = CratePinUiState(
                supportsCloudAccounts = accountAuthRepo.supportsCloudAccounts,
                isFirebaseConfigured = accountAuthRepo.isFirebaseConfigured,
                isCloudSyncSupported = cloudSyncRepo.isCloudSyncSupported,
            ),
        )

    fun selectTab(tab: CratePinTab) {
        updatePersistedControl { it.copy(activeTab = tab, subRoute = AppSubRoute.NONE) }
    }

    fun openSettings() {
        updatePersistedControl { it.copy(subRoute = AppSubRoute.SETTINGS) }
    }

    fun openAuth(mode: AuthScreenMode = AuthScreenMode.SIGN_IN) {
        updatePersistedControl {
            it.copy(
                subRoute = AppSubRoute.AUTH,
                authUiState = AuthUiState(mode = mode),
            )
        }
    }

    fun openSubscription() {
        updatePersistedControl { it.copy(subRoute = AppSubRoute.SUBSCRIPTION) }
    }

    fun closeSubRoute() {
        updatePersistedControl {
            it.copy(
                subRoute = AppSubRoute.NONE,
                authUiState = AuthUiState(),
                deleteAccountState = DeleteAccountUiState(),
            )
        }
    }

    fun consumeSnackbar() {
        localControl.update { it.copy(snackbarMessage = null) }
    }

    fun consumePendingNewBinTrigger() {
        localControl.update { it.copy(pendingNewBinTrigger = false) }
    }

    fun consumeSharedPhotoUri() {
        localControl.update { it.copy(sharedPhotoUri = null) }
    }

    fun handleLaunchIntentAction(action: String?, sharedImageUri: Uri?) {
        when (action) {
            MainActivity.ACTION_SCAN_QR -> {
                updatePersistedControl {
                    it.copy(activeTab = CratePinTab.SCAN, scanMode = ScanStudioMode.QR_SCANNER)
                }
            }
            MainActivity.ACTION_BREAKER_MAP -> {
                updatePersistedControl { it.copy(activeTab = CratePinTab.BREAKERS) }
            }
            MainActivity.ACTION_NEW_BIN -> {
                updatePersistedControl { it.copy(activeTab = CratePinTab.VAULT, pendingNewBinTrigger = true) }
            }
            MainActivity.ACTION_SEARCH_LOOKUP -> {
                updatePersistedControl { it.copy(activeTab = CratePinTab.VAULT) }
            }
        }
        if (sharedImageUri != null) {
            val nextMode =
                if (uiState.value.appTier == AppTier.PRO) {
                    ScanStudioMode.AI_BIN_TAGGER
                } else {
                    ScanStudioMode.QR_SCANNER
                }
            updatePersistedControl {
                it.copy(
                    activeTab = CratePinTab.SCAN,
                    scanMode = nextMode,
                    sharedPhotoUri = sharedImageUri,
                )
            }
        }
    }

    fun updateSearchQuery(query: String) {
        updatePersistedControl { it.copy(searchQuery = query) }
    }

    fun selectRoomFilter(roomId: String?) {
        updatePersistedControl { it.copy(selectedRoomIdFilter = roomId) }
    }

    fun selectBinFlagFilter(filter: BinFlagFilter) {
        updatePersistedControl { it.copy(binFlagFilter = filter) }
    }

    fun openBinDetail(binId: String?) {
        updatePersistedControl { it.copy(activeBinId = binId) }
    }

    fun selectPanel(panelId: String) {
        updatePersistedControl { it.copy(activePanelId = panelId) }
    }

    fun setBreakerViewMode(mode: BreakerViewMode) {
        updatePersistedControl { it.copy(breakerViewMode = mode) }
    }

    fun setScanMode(mode: ScanStudioMode) {
        pendingCameraCapture.set(false)
        updatePersistedControl {
            it.copy(scanMode = mode, scanState = it.scanState.copy(isScanning = false))
        }
    }

    fun toggleTorch() {
        localControl.update { it.copy(scanState = it.scanState.copy(torchEnabled = !it.scanState.torchEnabled)) }
    }

    fun loadDemoBlueprint() {
        viewModelScope.launch(Dispatchers.IO) {
            runGuarded(errorFallback = "Failed to load demo blueprint.") {
                SampleHomeBlueprint.seedInto(repository, container.photosDir)
                refreshWidgetSafe()
                showSnackbar("Loaded Demo Home Blueprint (4 rooms, 5 bins, 200A panel).")
            }
        }
    }

    fun saveRoom(name: String, zoneType: ZoneType, floorLabel: String, notes: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val now = System.currentTimeMillis()
        val room =
            RoomZone(
                id = "room-${UUID.randomUUID().toString().take(8)}",
                name = cleanName,
                zoneType = zoneType,
                floorLabel = floorLabel.trim(),
                colorHex = zoneType.defaultColorHex,
                sortOrder = uiState.value.rooms.size + 1,
                notes = notes.trim(),
                createdAtMs = now,
                updatedAtMs = now,
            )
        viewModelScope.launch(Dispatchers.IO) {
            repository.upsertRoom(room)
            showSnackbar("Added room '${room.name}'.")
        }
    }

    fun deleteRoom(roomId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteRoom(roomId)
            refreshWidgetSafe()
            showSnackbar("Room removed.")
        }
    }

    fun saveBin(existingBin: StorageBin?, draft: BinDraft, flags: BinFlags = BinFlags()) {
        val cleanLabel = draft.label.trim()
        if (cleanLabel.isEmpty()) return
        val now = System.currentTimeMillis()
        val id = existingBin?.id ?: "bin-${UUID.randomUUID().toString().take(8)}"
        val roomName = uiState.value.rooms.firstOrNull { it.id == draft.roomId }?.name ?: "GEN"
        val resolvedTag =
            draft.codeTag.trim().ifEmpty {
                existingBin?.codeTag ?: QrPayloadCodec.suggestCodeTag(roomName, uiState.value.bins.size + 1)
            }
        val bin =
            StorageBin(
                id = id,
                roomId = draft.roomId,
                label = cleanLabel,
                codeTag = resolvedTag,
                shelfPosition = draft.shelfPosition.trim(),
                category = draft.category.trim().ifEmpty { "General" },
                qrPayload = existingBin?.qrPayload ?: QrPayloadCodec.encodeBinPayload(id),
                photoPath = existingBin?.photoPath,
                isFragile = flags.isFragile,
                isSeasonal = flags.isSeasonal,
                isPinnedToWidget = flags.isPinnedToWidget,
                notes = draft.notes.trim(),
                createdAtMs = existingBin?.createdAtMs ?: now,
                updatedAtMs = now,
            )
        viewModelScope.launch(Dispatchers.IO) {
            repository.upsertBin(bin)
            refreshWidgetSafe()
            updatePersistedControl { it.copy(activeBinId = bin.id) }
            showSnackbar("Saved bin '${bin.label}' (${bin.codeTag}).")
        }
    }

    fun attachBinPhotoFromUri(bin: StorageBin, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val bitmap = ImageBitmapUtils.decodeOrientedBitmapFromUri(appContext, uri)
            if (bitmap == null) {
                showSnackbar("Could not read selected image.")
                return@launch
            }
            try {
                saveAndAttachBinPhoto(bin.id, bitmap, "Updated photo for '${bin.label}'.")
            } finally {
                if (!bitmap.isRecycled) bitmap.recycle()
            }
        }
    }

    fun attachBinPhotoBitmap(bin: StorageBin, bitmap: Bitmap) {
        viewModelScope.launch(Dispatchers.IO) {
            saveAndAttachBinPhoto(bin.id, bitmap, "Saved photo for '${bin.label}'.")
        }
    }

    private suspend fun saveAndAttachBinPhoto(binId: String, bitmap: Bitmap, successMessage: String) {
        runGuarded(errorFallback = "Could not save bin photo.") {
            val fileName = "bin_${binId}_${System.currentTimeMillis()}.jpg"
            val savedPath = ImageBitmapUtils.saveBitmapToPhotosDir(container.photosDir, fileName, bitmap)
                ?: return@runGuarded
            val latest = repository.findBinById(binId)
            if (latest == null) {
                runCatching { File(savedPath).delete() }
                return@runGuarded
            }
            repository.upsertBin(latest.copy(photoPath = savedPath, updatedAtMs = System.currentTimeMillis()))
            deleteReplacedPhotoIfOwned(latest.photoPath, savedPath)
            showSnackbar(successMessage)
        }
    }

    fun deleteBin(binId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteBin(binId)
            updatePersistedControl {
                if (it.activeBinId == binId) it.copy(activeBinId = null) else it
            }
            refreshWidgetSafe()
            showSnackbar("Deleted storage bin.")
        }
    }

    fun bindCustomQrToBin(binId: String, rawQr: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.bindExternalQrToBin(binId, rawQr)
            localControl.update {
                it.copy(
                    scanState = it.scanState.copy(
                        matchedBinId = binId,
                        statusBanner = "Bound QR sticker to bin.",
                    ),
                )
            }
            showSnackbar("QR sticker linked to bin.")
        }
    }

    fun saveItem(existingItem: InventoryItem?, draft: ItemDraft, meta: ItemHardwareMeta = ItemHardwareMeta()) {
        val cleanName = draft.name.trim()
        if (cleanName.isEmpty()) return
        val now = System.currentTimeMillis()
        val existingCountInBin = uiState.value.items.count { it.binId == draft.binId }
        val item =
            InventoryItem(
                id = existingItem?.id ?: "itm-${UUID.randomUUID().toString().take(8)}",
                binId = draft.binId,
                name = cleanName,
                category = draft.category.trim().ifEmpty { "General" },
                quantity = draft.quantity.coerceIn(1, 9999),
                replacementValueCents = draft.valueCents.coerceAtLeast(0L),
                brand = meta.brand.trim(),
                modelNumber = meta.modelNumber.trim(),
                serialNumber = meta.serialNumber.trim(),
                tagsCsv = meta.tagsCsv.trim(),
                pinX = meta.pinX ?: existingItem?.pinX,
                pinY = meta.pinY ?: existingItem?.pinY,
                pinLabel = existingItem?.pinLabel?.ifBlank { "${existingCountInBin + 1}" }
                    ?: "${existingCountInBin + 1}",
                photoPath = existingItem?.photoPath,
                notes = draft.notes.trim(),
                createdAtMs = existingItem?.createdAtMs ?: now,
                updatedAtMs = now,
            )
        viewModelScope.launch(Dispatchers.IO) {
            repository.upsertItem(item)
            refreshWidgetSafe()
            showSnackbar("Saved '${item.name}'.")
        }
    }

    fun updateItemPin(itemId: String, x: Float?, y: Float?) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateItemPin(itemId, x, y)
        }
    }

    fun deleteItem(itemId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteItem(itemId)
            refreshWidgetSafe()
            showSnackbar("Item deleted.")
        }
    }

    fun savePanel(name: String, locationLabel: String, mainAmperage: Int, notes: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val now = System.currentTimeMillis()
        val panel =
            BreakerPanel(
                id = "pnl-${UUID.randomUUID().toString().take(8)}",
                name = cleanName,
                locationLabel = locationLabel.trim(),
                mainAmperage = mainAmperage.coerceIn(30, 600),
                notes = notes.trim(),
                createdAtMs = now,
                updatedAtMs = now,
            )
        viewModelScope.launch(Dispatchers.IO) {
            repository.upsertPanel(panel)
            updatePersistedControl { it.copy(activePanelId = panel.id) }
            refreshWidgetSafe()
            showSnackbar("Added panel '${panel.name}'.")
        }
    }

    fun attachPanelPhotoFromUri(panel: BreakerPanel, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val bitmap = ImageBitmapUtils.decodeOrientedBitmapFromUri(appContext, uri)
            if (bitmap == null) {
                showSnackbar("Could not load panel photo.")
                return@launch
            }
            try {
                runGuarded(errorFallback = "Could not save panel photo.") {
                    val fileName = "panel_${panel.id}_${System.currentTimeMillis()}.jpg"
                    val path = ImageBitmapUtils.saveBitmapToPhotosDir(container.photosDir, fileName, bitmap)
                        ?: return@runGuarded
                    val latest = repository.findPanelById(panel.id)
                    if (latest == null) {
                        runCatching { File(path).delete() }
                        return@runGuarded
                    }
                    repository.upsertPanel(latest.copy(photoPath = path, updatedAtMs = System.currentTimeMillis()))
                    deleteReplacedPhotoIfOwned(latest.photoPath, path)
                    showSnackbar("Updated photo for '${latest.name}'.")
                }
            } finally {
                if (!bitmap.isRecycled) bitmap.recycle()
            }
        }
    }

    fun saveBreaker(
        existing: CircuitBreaker?,
        panel: BreakerPanel,
        draft: BreakerDraft,
        config: BreakerConfig = BreakerConfig(),
    ) {
        val cleanLabel = draft.label.trim()
        if (cleanLabel.isEmpty()) return
        val now = System.currentTimeMillis()
        val breaker =
            CircuitBreaker(
                id = existing?.id ?: "brk-${UUID.randomUUID().toString().take(8)}",
                panelId = panel.id,
                panelName = panel.name,
                slotNumber = draft.slotNumber.coerceIn(1, 200),
                label = cleanLabel,
                amperage = draft.amperage.coerceIn(5, 400),
                voltage = draft.voltage.coerceIn(12, 600),
                poleCount = draft.poleCount.coerceIn(1, 4),
                breakerType = config.type,
                status = config.status,
                roomId = config.roomId,
                isCritical = config.isCritical,
                pinX = config.pinX ?: existing?.pinX,
                pinY = config.pinY ?: existing?.pinY,
                notes = draft.notes.trim(),
                createdAtMs = existing?.createdAtMs ?: now,
                updatedAtMs = now,
            )
        viewModelScope.launch(Dispatchers.IO) {
            repository.upsertBreaker(breaker)
            refreshWidgetSafe()
            showSnackbar("Saved breaker #${breaker.slotNumber} (${breaker.label}).")
        }
    }

    fun cycleBreakerStatus(breakerId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.cycleBreakerStatus(breakerId)
            refreshWidgetSafe()
        }
    }

    fun updateBreakerPin(breakerId: String, x: Float?, y: Float?) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateBreakerPin(breakerId, x, y)
        }
    }

    fun deleteBreaker(breakerId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteBreaker(breakerId)
            refreshWidgetSafe()
            showSnackbar("Removed circuit breaker.")
        }
    }

    fun triggerCameraCapture() {
        pendingCameraCapture.set(true)
        localControl.update { it.copy(scanState = it.scanState.copy(isScanning = true)) }
    }

    suspend fun processCameraFrame(bitmap: Bitmap) {
        val mode = uiState.value.scanMode
        if (mode == ScanStudioMode.QR_SCANNER) {
            val output = container.visionEngine.analyzeBitmap(bitmap, withText = false, withVisualHints = false)
            val qr = output.qrPayload ?: return
            handleScannedQrPayload(qr, output.engineName)
        } else if (pendingCameraCapture.compareAndSet(true, false)) {
            analyzeBitmapInternal(bitmap)
        }
    }

    fun handleManualOrStickerQr(rawQr: String) {
        viewModelScope.launch(Dispatchers.IO) {
            handleScannedQrPayload(rawQr, "Manual / DIY Sticker")
        }
    }

    private suspend fun handleScannedQrPayload(rawQr: String, engineName: String) {
        val parsed = QrPayloadCodec.parse(rawQr) ?: return
        val matchedBin = repository.findBinByQr(rawQr)
        val matchedBreakerId = (parsed as? ParsedQrCode.CratePinBreaker)?.breakerId
        localControl.update {
            it.copy(
                scanState = it.scanState.copy(
                    lastEngineName = engineName,
                    detectedQrPayload = rawQr,
                    matchedBinId = matchedBin?.id,
                    matchedBreakerId = matchedBreakerId,
                    statusBanner =
                    when {
                        matchedBin != null -> "Matched ${matchedBin.codeTag} · ${matchedBin.label}"
                        matchedBreakerId != null -> "Matched circuit breaker $matchedBreakerId"
                        else -> "Unbound QR sticker detected — bind to any bin or create a new one!"
                    },
                ),
            )
        }
    }

    fun analyzeImageFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            localControl.update { it.copy(scanState = it.scanState.copy(isScanning = true)) }
            val bitmap = ImageBitmapUtils.decodeOrientedBitmapFromUri(appContext, uri)
            if (bitmap == null) {
                localControl.update { it.copy(scanState = it.scanState.copy(isScanning = false)) }
                showSnackbar("Could not decode image.")
                return@launch
            }
            try {
                analyzeBitmapInternal(bitmap)
            } finally {
                if (!bitmap.isRecycled) bitmap.recycle()
            }
        }
    }

    fun analyzeCapturedBitmap(bitmap: Bitmap) {
        viewModelScope.launch(Dispatchers.IO) {
            analyzeBitmapInternal(bitmap)
        }
    }

    private suspend fun analyzeBitmapInternal(bitmap: Bitmap) {
        withContext(Dispatchers.IO) {
            localControl.update { it.copy(scanState = it.scanState.copy(isScanning = true)) }
            runGuarded(
                errorFallback = "Failed to analyze image.",
                onError = { msg ->
                    localControl.update {
                        it.copy(scanState = it.scanState.copy(statusBanner = msg))
                    }
                    showSnackbar(msg)
                },
                onFinally = {
                    localControl.update { it.copy(scanState = it.scanState.copy(isScanning = false)) }
                },
            ) {
                val mode = uiState.value.scanMode
                val output =
                    container.visionEngine.analyzeBitmap(
                        bitmap = bitmap,
                        withText = mode != ScanStudioMode.QR_SCANNER,
                        withVisualHints = mode == ScanStudioMode.AI_BIN_TAGGER,
                    )
                applyVisionOutput(mode, output)
            }
        }
    }

    private suspend fun applyVisionOutput(mode: ScanStudioMode, output: VisionScanOutput) {
        when (mode) {
            ScanStudioMode.QR_SCANNER -> {
                if (output.qrPayload != null) {
                    handleScannedQrPayload(output.qrPayload, output.engineName)
                } else {
                    localControl.update {
                        it.copy(
                            scanState = it.scanState.copy(
                                lastEngineName = output.engineName,
                                statusBanner = "No QR code found in image. Try closer framing.",
                            ),
                        )
                    }
                }
            }
            ScanStudioMode.AI_BIN_TAGGER -> {
                val analysis = BinVisionTagger.analyze(output.rawText, output.visualHints)
                localControl.update {
                    it.copy(
                        scanState = it.scanState.copy(
                            lastEngineName = output.engineName,
                            rawOcrText = output.rawText,
                            binVisionAnalysis = analysis,
                            statusBanner = analysis.summary,
                        ),
                    )
                }
            }
            ScanStudioMode.NAMEPLATE_OCR -> {
                val nameplate = ApplianceNameplateParser.parse(output.rawText)
                val banner =
                    if (nameplate.confidence > 0f) {
                        "Extracted ${nameplate.suggestedItemName}"
                    } else {
                        "No nameplate text detected — paste or test text below."
                    }
                localControl.update {
                    it.copy(
                        scanState = it.scanState.copy(
                            lastEngineName = output.engineName,
                            rawOcrText = output.rawText,
                            nameplateExtraction = nameplate,
                            statusBanner = banner,
                        ),
                    )
                }
            }
        }
    }

    fun runTextAnalysisSample(sampleOcrText: String) {
        val mode = uiState.value.scanMode
        if (mode == ScanStudioMode.NAMEPLATE_OCR) {
            val nameplate = ApplianceNameplateParser.parse(sampleOcrText)
            localControl.update {
                it.copy(
                    scanState = it.scanState.copy(
                        lastEngineName = container.visionEngine.engineDisplayName,
                        rawOcrText = sampleOcrText,
                        nameplateExtraction = nameplate,
                        statusBanner = "Parsed ${nameplate.suggestedItemName}",
                    ),
                )
            }
        } else {
            val analysis = BinVisionTagger.analyze(sampleOcrText)
            localControl.update {
                it.copy(
                    scanState = it.scanState.copy(
                        lastEngineName = container.visionEngine.engineDisplayName,
                        rawOcrText = sampleOcrText,
                        binVisionAnalysis = analysis,
                        statusBanner = analysis.summary,
                    ),
                )
            }
        }
    }

    fun applyVisionSuggestionsToBin(binId: String, suggestions: List<VisionTagSuggestion>) {
        if (suggestions.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val baseIdx = uiState.value.items.count { it.binId == binId }
            suggestions.forEachIndexed { idx, s ->
                repository.upsertItem(
                    InventoryItem(
                        id = "itm-${UUID.randomUUID().toString().take(8)}",
                        binId = binId,
                        name = s.label,
                        category = s.category,
                        quantity = 1,
                        replacementValueCents = s.suggestedValueCents,
                        tagsCsv = "ai-vision,${s.category.lowercase()}",
                        pinX = s.pinX,
                        pinY = s.pinY,
                        pinLabel = "${baseIdx + idx + 1}",
                        createdAtMs = now,
                        updatedAtMs = now,
                    ),
                )
            }
            refreshWidgetSafe()
            updatePersistedControl { it.copy(activeTab = CratePinTab.VAULT, activeBinId = binId) }
            showSnackbar("Added ${suggestions.size} AI-tagged item(s) to bin.")
        }
    }

    fun clearScanResult() {
        pendingCameraCapture.set(false)
        localControl.update { it.copy(scanState = ScanAnalysisState(torchEnabled = it.scanState.torchEnabled)) }
    }

    fun shareBinQrSticker(bin: StorageBin, onReady: (File) -> Unit) {
        val snap = uiState.value
        val roomName = snap.rooms.firstOrNull { it.id == bin.roomId }?.name.orEmpty()
        val items = snap.items.filter { it.binId == bin.id }
        val summary = items.joinToString(", ") { "${it.quantity}x ${it.name}" }.ifBlank { "Empty storage bin" }
        viewModelScope.launch(Dispatchers.IO) {
            var bmp: Bitmap? = null
            runGuarded(
                errorFallback = "Failed to generate QR sticker.",
                onFinally = { if (bmp != null && bmp?.isRecycled == false) bmp?.recycle() },
            ) {
                val rendered = QrBitmapGenerator.renderStickerCardBitmap(bin, roomName, summary)
                bmp = rendered
                val safeName =
                    CratePinShareHelper.sanitizeExportFileName(
                        "sticker-${bin.codeTag}.png",
                        "sticker-bin.png",
                    )
                val file = CratePinShareHelper.writeBitmapExport(appContext, rendered, safeName)
                withContext(Dispatchers.Main) { onReady(file) }
            }
        }
    }

    fun updateLabelSheetTemplate(template: LabelSheetTemplate) {
        localControl.update {
            it.copy(
                studioState = it.studioState.copy(
                    selectedTemplate = template,
                    startSlotOffset = it.studioState.startSlotOffset.coerceIn(0, template.labelsPerPage - 1),
                ),
            )
        }
    }

    fun updateStartSlotOffset(offset: Int) {
        localControl.update {
            val maxOffset = (it.studioState.selectedTemplate.labelsPerPage - 1).coerceAtLeast(0)
            it.copy(studioState = it.studioState.copy(startSlotOffset = offset.coerceIn(0, maxOffset)))
        }
    }

    fun toggleLabelBinSelection(binId: String) {
        localControl.update { ctrl ->
            val current = ctrl.studioState.selectedLabelBinIds
            val next = if (binId in current) current - binId else current + binId
            ctrl.copy(studioState = ctrl.studioState.copy(selectedLabelBinIds = next))
        }
    }

    fun updatePacketConfig(title: String? = null, includePhotos: Boolean? = null, includeBreakers: Boolean? = null) {
        localControl.update { ctrl ->
            ctrl.copy(
                studioState = ctrl.studioState.copy(
                    packetTitle = title ?: ctrl.studioState.packetTitle,
                    includePhotoIndexInPacket = includePhotos ?: ctrl.studioState.includePhotoIndexInPacket,
                    includeBreakersInPacket = includeBreakers ?: ctrl.studioState.includeBreakersInPacket,
                ),
            )
        }
    }

    fun generateLabelSheetPdf(onReady: (File) -> Unit) {
        val snap = uiState.value
        val targetBins =
            if (snap.studioState.selectedLabelBinIds.isEmpty()) {
                snap.bins
            } else {
                snap.bins.filter { it.id in snap.studioState.selectedLabelBinIds }
            }
        if (targetBins.isEmpty()) {
            showSnackbar("Add at least one bin to print labels.")
            return
        }
        launchStudioBusyTask("Failed to generate label sheet PDF.") {
            val file =
                PdfExportEngine.generateLabelSheetPdf(
                    appContext,
                    LabelSheetRequest(
                        template = snap.studioState.selectedTemplate,
                        bins = targetBins,
                        roomsById = snap.rooms.associateBy { it.id },
                        itemsByBin = snap.items.groupBy { it.binId },
                        startSlotOffset = snap.studioState.startSlotOffset,
                        includeItemSummary = snap.studioState.includeItemSummaryOnLabels,
                    ),
                )
            localControl.update {
                it.copy(
                    studioState = it.studioState.copy(
                        lastGeneratedFilePath = file.absolutePath,
                        statusMessage =
                        "Generated ${snap.studioState.selectedTemplate.displayName} PDF " +
                            "(${targetBins.size} labels).",
                    ),
                )
            }
            withContext(Dispatchers.Main) { onReady(file) }
        }
    }

    fun generateInsurancePacketPdf(onReady: (File) -> Unit) {
        val snap = uiState.value
        if (snap.bins.isEmpty() && snap.breakers.isEmpty()) {
            showSnackbar("Add inventory or breakers before generating a PDF packet.")
            return
        }
        launchStudioBusyTask("Failed to generate insurance packet PDF.") {
            val file =
                PdfExportEngine.generateInsurancePacketPdf(
                    appContext,
                    InsurancePacketRequest(
                        title = snap.studioState.packetTitle,
                        rooms = snap.rooms,
                        bins = snap.bins,
                        items = snap.items,
                        panels = snap.panels,
                        breakers = snap.breakers,
                        includePhotoIndex = snap.studioState.includePhotoIndexInPacket,
                        includeBreakerDirectory = snap.studioState.includeBreakersInPacket,
                    ),
                )
            localControl.update {
                it.copy(
                    studioState = it.studioState.copy(
                        lastGeneratedFilePath = file.absolutePath,
                        statusMessage = "Generated '${snap.studioState.packetTitle}' PDF.",
                    ),
                )
            }
            withContext(Dispatchers.Main) { onReady(file) }
        }
    }

    fun exportEncryptedBackup(passphrase: String, onReady: (File) -> Unit) {
        launchStudioBusyTask("Failed to export backup.") {
            val payload = repository.exportBackupPayload()
            val bytes = EncryptedVaultCodec.encodeZip(payload, passphrase)
            val outDir = File(appContext.filesDir, "backups").apply { mkdirs() }
            val file = File(outDir, "cratepin-vault-${System.currentTimeMillis()}.cratepin.zip")
            file.writeBytes(bytes)
            preferencesRepo.recordBackup(System.currentTimeMillis())
            localControl.update {
                it.copy(
                    studioState = it.studioState.copy(
                        lastGeneratedFilePath = file.absolutePath,
                        statusMessage =
                        if (passphrase.isNotBlank()) {
                            "Exported AES-256-GCM encrypted ZIP (${bytes.size / 1024} KB)."
                        } else {
                            "Exported unencrypted ZIP backup (${bytes.size / 1024} KB)."
                        },
                    ),
                )
            }
            withContext(Dispatchers.Main) { onReady(file) }
        }
    }

    fun restoreBackupFromUri(uri: Uri, passphrase: String) {
        launchStudioBusyTask("Failed to restore backup.") {
            val bytes =
                appContext.contentResolver.openInputStream(uri)?.use { stream ->
                    readStreamBounded(stream, MAX_RESTORE_BYTES)
                }
            if (bytes == null || bytes.isEmpty()) {
                showSnackbar("Could not read backup file.")
                return@launchStudioBusyTask
            }
            EncryptedVaultCodec.decode(bytes, passphrase)
                .onSuccess { result ->
                    repository.restoreBackupPayload(result.payload, replaceExisting = true)
                    refreshWidgetSafe()
                    showSnackbar(
                        "Restored ${result.payload.rooms.size} rooms, ${result.payload.bins.size} bins, " +
                            "${result.payload.items.size} items.",
                    )
                }
                .onFailure { err ->
                    showSnackbar(err.message ?: "Failed to decrypt backup.")
                }
        }
    }

    fun setThemePreference(pref: ThemePreference) {
        viewModelScope.launch { preferencesRepo.setTheme(pref) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { preferencesRepo.setDynamicColor(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepo.setHapticsEnabled(enabled) }
    }

    fun setDefaultBreakerVoltage(voltage: Int) {
        viewModelScope.launch { preferencesRepo.setDefaultBreakerVoltage(voltage) }
    }

    fun setDefaultBinCategory(category: String) {
        viewModelScope.launch { preferencesRepo.setDefaultBinCategory(category) }
    }

    fun setAppTier(tier: AppTier) {
        viewModelScope.launch {
            entitlementRepo.setPreviewTier(tier)
            showSnackbar("Switched tier preview to ${tier.name}.")
        }
    }

    fun selectBillingPlanCycle(cycle: BillingPlanCycle) {
        localControl.update { it.copy(selectedPlanCycle = cycle) }
    }

    fun upgradeToProPreview() {
        viewModelScope.launch {
            entitlementRepo.setPreviewTier(AppTier.PRO)
            showSnackbar("CratePin Pro unlocked.")
        }
    }

    fun restorePurchases() {
        viewModelScope.launch {
            entitlementRepo.refreshEntitlements()
            val tier = entitlementRepo.tier.value
            val msg =
                if (tier == AppTier.PRO) {
                    "CratePin Pro entitlement is active."
                } else {
                    "No prior purchase found. You can preview Pro anytime."
                }
            showSnackbar(msg)
        }
    }

    fun setAuthMode(mode: AuthScreenMode) {
        localControl.update {
            it.copy(authUiState = AuthUiState(mode = mode))
        }
    }

    fun clearAuthMessages() {
        localControl.update {
            it.copy(authUiState = it.authUiState.copy(errorMessage = null, infoMessage = null))
        }
    }

    fun signInAccount(activity: Activity?) {
        signInWithGoogle(activity)
    }

    fun signInWithGoogle(activity: Activity?) {
        viewModelScope.launch {
            localControl.update {
                it.copy(authUiState = it.authUiState.copy(isBusy = true, errorMessage = null, infoMessage = null))
            }
            accountCoordinator
                .signInWithGoogle(activity)
                .onSuccess { acct ->
                    updatePersistedControl { ctrl ->
                        val nextRoute = if (ctrl.subRoute == AppSubRoute.AUTH) AppSubRoute.SETTINGS else ctrl.subRoute
                        ctrl.copy(
                            subRoute = nextRoute,
                            authUiState = AuthUiState(),
                            snackbarMessage = "Signed in as ${acct.displayName}.",
                        )
                    }
                }
                .onFailure { err ->
                    val message = err.message ?: "Google Sign-In could not complete."
                    localControl.update {
                        it.copy(
                            authUiState = it.authUiState.copy(isBusy = false, errorMessage = message),
                            snackbarMessage = if (it.subRoute != AppSubRoute.AUTH) message else null,
                        )
                    }
                }
        }
    }

    fun signInWithEmail(email: String, password: String) {
        viewModelScope.launch {
            localControl.update {
                it.copy(authUiState = it.authUiState.copy(isBusy = true, errorMessage = null, infoMessage = null))
            }
            accountCoordinator
                .signInWithEmail(email, password)
                .onSuccess { acct ->
                    updatePersistedControl { ctrl ->
                        val nextRoute = if (ctrl.subRoute == AppSubRoute.AUTH) AppSubRoute.SETTINGS else ctrl.subRoute
                        ctrl.copy(
                            subRoute = nextRoute,
                            authUiState = AuthUiState(),
                            snackbarMessage = "Signed in as ${acct.displayName}.",
                        )
                    }
                }
                .onFailure { err ->
                    localControl.update {
                        it.copy(
                            authUiState = it.authUiState.copy(
                                isBusy = false,
                                errorMessage = err.message ?: "Could not sign in.",
                            ),
                        )
                    }
                }
        }
    }

    fun createAccountWithEmail(displayName: String, email: String, password: String) {
        viewModelScope.launch {
            localControl.update {
                it.copy(authUiState = it.authUiState.copy(isBusy = true, errorMessage = null, infoMessage = null))
            }
            accountCoordinator
                .createAccountWithEmail(displayName, email, password)
                .onSuccess { acct ->
                    updatePersistedControl { ctrl ->
                        val nextRoute = if (ctrl.subRoute == AppSubRoute.AUTH) AppSubRoute.SETTINGS else ctrl.subRoute
                        ctrl.copy(
                            subRoute = nextRoute,
                            authUiState = AuthUiState(),
                            snackbarMessage = "Account created for ${acct.displayName}.",
                        )
                    }
                }
                .onFailure { err ->
                    localControl.update {
                        it.copy(
                            authUiState = it.authUiState.copy(
                                isBusy = false,
                                errorMessage = err.message ?: "Could not create account.",
                            ),
                        )
                    }
                }
        }
    }

    fun sendPasswordReset(email: String) {
        viewModelScope.launch {
            localControl.update {
                it.copy(authUiState = it.authUiState.copy(isBusy = true, errorMessage = null, infoMessage = null))
            }
            accountCoordinator
                .sendPasswordReset(email)
                .onSuccess {
                    localControl.update {
                        it.copy(
                            authUiState = it.authUiState.copy(
                                isBusy = false,
                                infoMessage = "Password reset link sent to ${email.trim()}. Check your inbox.",
                            ),
                        )
                    }
                }
                .onFailure { err ->
                    localControl.update {
                        it.copy(
                            authUiState = it.authUiState.copy(
                                isBusy = false,
                                errorMessage = err.message ?: "Could not send password reset email.",
                            ),
                        )
                    }
                }
        }
    }

    fun signOutAccount() {
        viewModelScope.launch {
            accountCoordinator.signOut()
            showSnackbar("Signed out. Your local vault stays safe on this device.")
        }
    }

    fun requestDeleteAccount() {
        localControl.update {
            it.copy(deleteAccountState = DeleteAccountUiState(step = DeleteAccountStep.CONFIRM_WARNING))
        }
    }

    fun advanceDeleteAccountConfirm() {
        localControl.update {
            it.copy(deleteAccountState = it.deleteAccountState.copy(step = DeleteAccountStep.CONFIRM_FINAL))
        }
    }

    fun dismissDeleteAccount() {
        localControl.update { it.copy(deleteAccountState = DeleteAccountUiState()) }
    }

    fun confirmDeleteAccount() {
        viewModelScope.launch {
            localControl.update {
                it.copy(deleteAccountState = it.deleteAccountState.copy(isBusy = true, errorMessage = null))
            }
            runGuarded(
                errorFallback = "Could not delete account right now.",
                onError = { msg ->
                    localControl.update {
                        it.copy(deleteAccountState = it.deleteAccountState.copy(isBusy = false, errorMessage = msg))
                    }
                },
            ) {
                handleDeleteOutcome(accountCoordinator.executeDeleteAccount())
            }
        }
    }

    fun reauthenticateAndRetryDelete(activity: Activity?, password: String = "") {
        val currentMethod = uiState.value.deleteAccountState.reauthMethod
        viewModelScope.launch {
            localControl.update {
                it.copy(deleteAccountState = it.deleteAccountState.copy(isBusy = true, errorMessage = null))
            }
            runGuarded(
                errorFallback = "Could not verify sign-in.",
                onError = { msg ->
                    localControl.update {
                        it.copy(deleteAccountState = it.deleteAccountState.copy(isBusy = false, errorMessage = msg))
                    }
                },
            ) {
                handleDeleteOutcome(accountCoordinator.reauthenticateAndDelete(currentMethod, activity, password))
            }
        }
    }

    private fun handleDeleteOutcome(result: DeleteAccountResult) {
        when (result) {
            DeleteAccountResult.Deleted -> {
                localControl.update {
                    it.copy(
                        deleteAccountState = DeleteAccountUiState(),
                        snackbarMessage = "Account & cloud backups deleted. Local device vault preserved.",
                    )
                }
            }
            is DeleteAccountResult.RequiresRecentLogin -> {
                localControl.update {
                    it.copy(
                        deleteAccountState = DeleteAccountUiState(
                            step = DeleteAccountStep.REAUTH_REQUIRED,
                            isBusy = false,
                            reauthMethod = result.authMethod,
                            errorMessage = result.message,
                        ),
                    )
                }
            }
            is DeleteAccountResult.Failure -> {
                localControl.update {
                    it.copy(
                        deleteAccountState = it.deleteAccountState.copy(
                            isBusy = false,
                            errorMessage = result.message,
                        ),
                    )
                }
            }
        }
    }

    fun clearAppCache() {
        viewModelScope.launch {
            accountCoordinator
                .clearTemporaryCache()
                .onSuccess { removed ->
                    showSnackbar("Cleared temporary cache ($removed item(s)). Vault photos and data untouched.")
                }
                .onFailure {
                    showSnackbar("Could not clear all cache files.")
                }
        }
    }

    fun syncToTenantCloud() {
        val snap = uiState.value
        viewModelScope.launch {
            val result =
                cloudSyncRepo.syncTenantMetadata(
                    CloudSyncSnapshotRequest(
                        accountState = snap.accountState,
                        rooms = snap.rooms,
                        bins = snap.bins,
                        items = snap.items,
                        breakers = snap.breakers,
                        stats = snap.stats,
                        appVersion = BuildConfig.VERSION_NAME,
                    ),
                )
            result
                .onSuccess { outcome ->
                    preferencesRepo.recordSync(outcome.syncedAtMs, outcome.summary)
                    showSnackbar(outcome.summary)
                }
                .onFailure { err ->
                    showSnackbar(err.message ?: "Tenant sync failed.")
                }
        }
    }

    private fun launchStudioBusyTask(errorFallback: String, block: suspend () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            localControl.update { it.copy(studioState = it.studioState.copy(isBusy = true)) }
            runGuarded(
                errorFallback = errorFallback,
                onFinally = { localControl.update { it.copy(studioState = it.studioState.copy(isBusy = false)) } },
                block = block,
            )
        }
    }

    // Top-level coroutine boundary preventing I/O, PDF, ZIP, or ML/OCR failures from crashing the app.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun runGuarded(
        errorFallback: String,
        onError: (String) -> Unit = ::showSnackbar,
        onFinally: () -> Unit = {},
        block: suspend () -> Unit,
    ) {
        try {
            block()
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Exception) {
            onError(err.message?.takeIf { it.isNotBlank() } ?: errorFallback)
        } catch (_: OutOfMemoryError) {
            onError("Not enough memory to complete operation.")
        } finally {
            onFinally()
        }
    }

    private fun readStreamBounded(stream: InputStream, maxBytes: Long): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0L
        while (true) {
            val read = stream.read(buffer)
            if (read < 0) break
            total += read
            require(total <= maxBytes) { "Backup exceeds 50 MB size limit." }
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun deleteReplacedPhotoIfOwned(oldPath: String?, newPath: String) {
        if (oldPath.isNullOrBlank() || oldPath == newPath) return
        runCatching {
            val photosRoot = container.photosDir.canonicalFile
            val oldFile = File(oldPath).canonicalFile
            val newFile = File(newPath).canonicalFile
            val isInsidePhotosDir = oldFile.toPath().startsWith(photosRoot.toPath()) && oldFile != photosRoot
            if (isInsidePhotosDir && oldFile != newFile && oldFile.exists()) {
                oldFile.delete()
            }
        }
    }

    private inline fun <reified T : Enum<T>> restoreEnum(key: String, default: T): T {
        val raw = savedStateHandle.get<String>(key) ?: return default
        return enumValues<T>().firstOrNull { it.name == raw } ?: default
    }

    private fun restoreInitialControlState(): UiLocalControlState = UiLocalControlState(
        activeTab = restoreEnum(KEY_ACTIVE_TAB, CratePinTab.VAULT),
        subRoute = restoreEnum(KEY_SUB_ROUTE, AppSubRoute.NONE),
        searchQuery = savedStateHandle.get<String>(KEY_SEARCH_QUERY).orEmpty(),
        selectedRoomIdFilter = savedStateHandle.get<String>(KEY_ROOM_FILTER),
        binFlagFilter = restoreEnum(KEY_BIN_FLAG_FILTER, BinFlagFilter.ALL),
        activeBinId = savedStateHandle.get<String>(KEY_ACTIVE_BIN_ID),
        activePanelId = savedStateHandle.get<String>(KEY_ACTIVE_PANEL_ID),
        breakerViewMode = restoreEnum(KEY_BREAKER_VIEW_MODE, BreakerViewMode.PHOTO_MAP),
        scanMode = restoreEnum(KEY_SCAN_MODE, ScanStudioMode.QR_SCANNER),
    )

    private fun persistControlState(state: UiLocalControlState) {
        savedStateHandle[KEY_ACTIVE_TAB] = state.activeTab.name
        savedStateHandle[KEY_SUB_ROUTE] = state.subRoute.name
        savedStateHandle[KEY_SEARCH_QUERY] = state.searchQuery
        savedStateHandle[KEY_ROOM_FILTER] = state.selectedRoomIdFilter
        savedStateHandle[KEY_BIN_FLAG_FILTER] = state.binFlagFilter.name
        savedStateHandle[KEY_ACTIVE_BIN_ID] = state.activeBinId
        savedStateHandle[KEY_ACTIVE_PANEL_ID] = state.activePanelId
        savedStateHandle[KEY_BREAKER_VIEW_MODE] = state.breakerViewMode.name
        savedStateHandle[KEY_SCAN_MODE] = state.scanMode.name
    }

    private fun updatePersistedControl(transform: (UiLocalControlState) -> UiLocalControlState) {
        val next = localControl.updateAndGet { transform(it) }
        persistControlState(next)
    }

    private suspend fun refreshWidgetSafe() {
        runCatching { QuickBoxBreakerWidget().updateAll(appContext) }
    }

    private fun showSnackbar(message: String) {
        localControl.update { it.copy(snackbarMessage = message) }
    }

    private data class DataSnapshot(
        val rooms: List<RoomZone>,
        val bins: List<StorageBin>,
        val items: List<InventoryItem>,
        val panels: List<BreakerPanel>,
        val breakers: List<CircuitBreaker>,
    )

    private data class PlatformSnapshot(
        val prefs: io.appfactory.cratepin.data.preferences.UserPreferences,
        val tier: AppTier,
        val source: io.appfactory.cratepin.platform.EntitlementSource,
        val account: AccountState,
    )

    class Factory(private val context: Context, private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T =
            CratePinViewModel(context.applicationContext, container, extras.createSavedStateHandle()) as T

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            CratePinViewModel(context.applicationContext, container, SavedStateHandle()) as T
    }

    private companion object {
        const val MAX_RESTORE_BYTES = 50L * 1024L * 1024L
        const val KEY_ACTIVE_TAB = "active_tab"
        const val KEY_SUB_ROUTE = "sub_route"
        const val KEY_SEARCH_QUERY = "search_query"
        const val KEY_ROOM_FILTER = "selected_room_id_filter"
        const val KEY_BIN_FLAG_FILTER = "bin_flag_filter"
        const val KEY_ACTIVE_BIN_ID = "active_bin_id"
        const val KEY_ACTIVE_PANEL_ID = "active_panel_id"
        const val KEY_BREAKER_VIEW_MODE = "breaker_view_mode"
        const val KEY_SCAN_MODE = "scan_mode"
    }
}
