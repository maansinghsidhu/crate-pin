package io.appfactory.cratepin.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.cratepin.R
import io.appfactory.cratepin.domain.model.InventoryItem
import io.appfactory.cratepin.domain.model.RoomZone
import io.appfactory.cratepin.domain.model.StorageBin
import io.appfactory.cratepin.domain.model.UnifiedSearchResult
import io.appfactory.cratepin.domain.model.ValueFormatter
import io.appfactory.cratepin.domain.model.ZoneType
import io.appfactory.cratepin.ui.BinDraft
import io.appfactory.cratepin.ui.BinFlagFilter
import io.appfactory.cratepin.ui.BinFlags
import io.appfactory.cratepin.ui.CratePinTab
import io.appfactory.cratepin.ui.CratePinUiState
import io.appfactory.cratepin.ui.CratePinViewModel
import io.appfactory.cratepin.ui.components.EmbossedLabelTapeBadge
import io.appfactory.cratepin.ui.components.TactileSpecChip
import io.appfactory.cratepin.ui.theme.LocalCratePinColors
import io.appfactory.cratepin.ui.theme.MonoCodeStyle
import io.appfactory.cratepin.ui.theme.MonoMetricLarge

@Composable
fun VaultScreen(state: CratePinUiState, viewModel: CratePinViewModel, modifier: Modifier = Modifier) {
    var showCreateRoom by rememberSaveable { mutableStateOf(false) }
    var showCreateBin by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.pendingNewBinTrigger) {
        if (state.pendingNewBinTrigger) {
            viewModel.consumePendingNewBinTrigger()
            if (state.rooms.isEmpty()) showCreateRoom = true else showCreateBin = true
        }
    }

    val activeBin = state.bins.firstOrNull { it.id == state.activeBinId }
    val resolvedActiveBin =
        activeBin ?: state.activeBinId?.takeIf { !state.isDataLoaded }?.let { pendingId ->
            StorageBin(
                id = pendingId,
                roomId = "",
                label = "",
                codeTag = "",
                createdAtMs = 0L,
                updatedAtMs = 0L,
            )
        }
    LaunchedEffect(state.isDataLoaded, state.activeBinId, activeBin) {
        if (state.isDataLoaded && state.activeBinId != null && activeBin == null) {
            viewModel.openBinDetail(null)
        }
    }
    if (resolvedActiveBin != null) {
        BinDetailScreen(
            bin = resolvedActiveBin,
            room = state.rooms.firstOrNull { it.id == resolvedActiveBin.roomId },
            rooms = state.rooms,
            items = state.items.filter { it.binId == resolvedActiveBin.id },
            viewModel = viewModel,
            onBack = { viewModel.openBinDetail(null) },
            isDataLoaded = state.isDataLoaded,
        )
        return
    }

    VaultMainList(
        state = state,
        viewModel = viewModel,
        onRequestNewRoom = { showCreateRoom = true },
        onRequestNewBin = {
            if (state.rooms.isEmpty()) showCreateRoom = true else showCreateBin = true
        },
        modifier = modifier,
    )

    if (showCreateRoom) {
        CreateRoomDialog(
            onDismiss = { showCreateRoom = false },
            onSave = viewModel::saveRoom,
        )
    }

    if (showCreateBin) {
        BinEditorDialog(
            existingBin = null,
            rooms = state.rooms,
            initialRoomId = state.selectedRoomIdFilter,
            onDismiss = { showCreateBin = false },
            onSave = { roomId, label, tag, shelf, cat, fragile, seasonal, pinned, notes ->
                viewModel.saveBin(
                    existingBin = null,
                    draft = BinDraft(roomId, label, tag, shelf, cat, notes),
                    flags = BinFlags(fragile, seasonal, pinned),
                )
            },
        )
    }
}

@Composable
private fun VaultMainList(
    state: CratePinUiState,
    viewModel: CratePinViewModel,
    onRequestNewRoom: () -> Unit,
    onRequestNewBin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val filteredBins = remember(state.bins, state.selectedRoomIdFilter, state.binFlagFilter) {
        filterBins(state.bins, state.selectedRoomIdFilter, state.binFlagFilter)
    }
    val roomsById = remember(state.rooms) { state.rooms.associateBy { it.id } }
    val itemsByBin = remember(state.items) { state.items.groupBy { it.binId } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            VaultHeaderBanner(
                onNewRoom = onRequestNewRoom,
                onNewBin = onRequestNewBin,
                onQuickScan = { viewModel.selectTab(CratePinTab.SCAN) },
                onOpenSettings = viewModel::openSettings,
            )
        }
        item { VaultTelemetryRibbon(state = state) }
        item { VaultSearchField(query = state.searchQuery, onQueryChange = viewModel::updateSearchQuery) }

        when {
            state.searchQuery.isNotBlank() -> searchResultsSection(state = state, viewModel = viewModel)
            state.rooms.isEmpty() && state.bins.isEmpty() -> {
                item {
                    VaultEmptyBlueprintCard(
                        onCreateFirstRoom = onRequestNewRoom,
                        onLoadDemoBlueprint = viewModel::loadDemoBlueprint,
                    )
                }
            }
            else -> {
                binsBrowseSection(
                    args =
                    VaultBrowseArgs(
                        state = state,
                        filteredBins = filteredBins,
                        roomsById = roomsById,
                        itemsByBin = itemsByBin,
                        viewModel = viewModel,
                        onCreateBin = onRequestNewBin,
                    ),
                )
            }
        }
    }
}

private fun filterBins(bins: List<StorageBin>, roomId: String?, flag: BinFlagFilter): List<StorageBin> =
    bins.filter { bin ->
        val matchesRoom = roomId == null || bin.roomId == roomId
        val matchesFlag =
            when (flag) {
                BinFlagFilter.ALL -> true
                BinFlagFilter.FRAGILE -> bin.isFragile
                BinFlagFilter.SEASONAL -> bin.isSeasonal
                BinFlagFilter.PINNED -> bin.isPinnedToWidget
            }
        matchesRoom && matchesFlag
    }

private fun LazyListScope.searchResultsSection(state: CratePinUiState, viewModel: CratePinViewModel) {
    if (state.searchResults.isEmpty()) {
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.vault_search_empty, state.searchQuery),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
    } else {
        items(state.searchResults, key = { it.stableId }) { hit ->
            SearchHitCard(hit = hit, onClick = { navigateToHit(hit, viewModel) })
        }
    }
}

private fun navigateToHit(hit: UnifiedSearchResult, viewModel: CratePinViewModel) {
    when (hit) {
        is UnifiedSearchResult.BinMatch -> viewModel.openBinDetail(hit.bin.id)
        is UnifiedSearchResult.ItemMatch -> hit.bin?.let { viewModel.openBinDetail(it.id) }
        is UnifiedSearchResult.BreakerMatch -> viewModel.selectTab(CratePinTab.BREAKERS)
    }
}

private data class VaultBrowseArgs(
    val state: CratePinUiState,
    val filteredBins: List<StorageBin>,
    val roomsById: Map<String, RoomZone>,
    val itemsByBin: Map<String, List<InventoryItem>>,
    val viewModel: CratePinViewModel,
    val onCreateBin: () -> Unit,
)

private fun LazyListScope.binsBrowseSection(args: VaultBrowseArgs) {
    val state = args.state
    val viewModel = args.viewModel
    val filteredBins = args.filteredBins
    val roomsById = args.roomsById
    val itemsByBin = args.itemsByBin
    item {
        RoomAndFlagFilterBar(
            rooms = state.rooms,
            selectedRoomId = state.selectedRoomIdFilter,
            selectedFlag = state.binFlagFilter,
            onSelectRoom = viewModel::selectRoomFilter,
            onSelectFlag = viewModel::selectBinFlagFilter,
        )
    }
    if (filteredBins.isEmpty()) {
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.vault_no_bins_match), style = MaterialTheme.typography.titleSmall)
                    OutlinedButton(
                        onClick = args.onCreateBin,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text(stringResource(R.string.vault_create_storage_bin_cta)) }
                }
            }
        }
    } else {
        items(filteredBins, key = { it.id }) { bin ->
            StorageBinCard(
                bin = bin,
                room = roomsById[bin.roomId],
                binItems = itemsByBin[bin.id].orEmpty(),
                onOpen = { viewModel.openBinDetail(bin.id) },
            )
        }
    }
}

@Composable
private fun VaultSearchField(query: String, onQueryChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(stringResource(R.string.vault_search_placeholder)) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.vault_cd_search)) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.vault_cd_clear_search))
                }
            }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun VaultHeaderBanner(
    onNewRoom: () -> Unit,
    onNewBin: () -> Unit,
    onQuickScan: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(text = stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = stringResource(R.string.vault_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TactileSpecChip(
                    text = stringResource(R.string.vault_badge_unlimited_free),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                IconButton(onClick = onOpenSettings, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.vault_cd_settings))
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(onClick = onNewBin, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.vault_action_new_bin))
            }
            OutlinedButton(onClick = onNewRoom, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.vault_action_new_room))
            }
            OutlinedButton(onClick = onQuickScan, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.vault_action_scan_qr))
            }
        }
    }
}

@Composable
private fun VaultTelemetryRibbon(state: CratePinUiState) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            MetricCell(label = stringResource(R.string.vault_metric_rooms), value = "${state.stats.totalRooms}")
            MetricCell(label = stringResource(R.string.vault_metric_bins), value = "${state.stats.totalBins}")
            MetricCell(label = stringResource(R.string.vault_metric_items), value = "${state.stats.totalItems}")
            MetricCell(
                label = stringResource(R.string.vault_metric_insured),
                value = ValueFormatter.formatCurrencyCents(state.stats.totalInsuredValueCents),
                modifier = Modifier.weight(1f, fill = false),
            )
        }
    }
}

@Composable
private fun MetricCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = MonoMetricLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun VaultEmptyBlueprintCard(onCreateFirstRoom: () -> Unit, onLoadDemoBlueprint: () -> Unit) {
    val extended = LocalCratePinColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Inventory2,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp),
                )
                Column {
                    Text(text = stringResource(R.string.vault_empty_title), style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = stringResource(R.string.vault_empty_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = stringResource(R.string.vault_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onCreateFirstRoom, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.vault_empty_create_first))
            }
            OutlinedButton(
                onClick = onLoadDemoBlueprint,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                border = BorderStroke(1.dp, extended.labelTapeAmber),
            ) {
                Icon(
                    Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    stringResource(R.string.vault_empty_load_demo),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun RoomAndFlagFilterBar(
    rooms: List<RoomZone>,
    selectedRoomId: String?,
    selectedFlag: BinFlagFilter,
    onSelectRoom: (String?) -> Unit,
    onSelectFlag: (BinFlagFilter) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = selectedRoomId == null,
                onClick = { onSelectRoom(null) },
                label = { Text(stringResource(R.string.vault_filter_all_rooms)) },
            )
            rooms.forEach { room ->
                FilterChip(
                    selected = selectedRoomId == room.id,
                    onClick = { onSelectRoom(if (selectedRoomId == room.id) null else room.id) },
                    label = { Text(room.name) },
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BinFlagFilter.entries.forEach { flag ->
                FilterChip(
                    selected = selectedFlag == flag,
                    onClick = { onSelectFlag(flag) },
                    label = { Text(stringResource(flag.labelRes)) },
                )
            }
        }
    }
}

@Composable
private fun StorageBinCard(bin: StorageBin, room: RoomZone?, binItems: List<InventoryItem>, onOpen: () -> Unit) {
    val totalCents = binItems.sumOf { it.totalValueCents }
    val pinnedCount = binItems.count { it.hasPin }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onOpen),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BinCardTopRow(bin = bin)
            Text(
                text = bin.label,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = listOfNotNull(
                    room?.name ?: stringResource(ZoneType.OTHER.labelRes),
                    bin.shelfPosition.takeIf { it.isNotBlank() },
                    bin.category.takeIf { it.isNotBlank() },
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            BinCardFooterRow(
                itemCount = binItems.size,
                hasPhoto = !bin.photoPath.isNullOrBlank(),
                pinnedCount = pinnedCount,
                totalCents = totalCents,
            )
        }
    }
}

@Composable
private fun BinCardTopRow(bin: StorageBin) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EmbossedLabelTapeBadge(codeText = bin.codeTag)
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (bin.isFragile) {
                TactileSpecChip(
                    text = stringResource(R.string.vault_badge_fragile),
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
            if (bin.isSeasonal) TactileSpecChip(text = stringResource(R.string.vault_badge_seasonal))
            Icon(
                imageVector = Icons.Rounded.QrCode2,
                contentDescription = stringResource(R.string.vault_cd_qr_ready),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun BinCardFooterRow(itemCount: Int, hasPhoto: Boolean, pinnedCount: Int, totalCents: Long) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TactileSpecChip(text = stringResource(R.string.vault_bin_items_count, itemCount))
            if (hasPhoto) {
                TactileSpecChip(
                    text = stringResource(R.string.vault_bin_pins_count, pinnedCount),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.PhotoCamera,
                    contentDescription = stringResource(R.string.vault_cd_add_tote_photo),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Text(
            text = ValueFormatter.formatCurrencyCents(totalCents),
            style = MonoCodeStyle,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SearchHitCard(hit: UnifiedSearchResult, onClick: () -> Unit) {
    val localizedSubtitle =
        when (hit) {
            is UnifiedSearchResult.BinMatch ->
                stringResource(R.string.vault_search_bin_subtitle, hit.roomName, hit.itemCount)
            is UnifiedSearchResult.ItemMatch ->
                listOfNotNull(
                    hit.bin?.label,
                    hit.roomName.takeIf { it.isNotBlank() },
                    hit.item.modelNumber.takeIf { it.isNotBlank() }?.let {
                        stringResource(R.string.vault_search_item_mod, it)
                    },
                ).joinToString(" · ")
            is UnifiedSearchResult.BreakerMatch -> {
                val base = stringResource(
                    R.string.vault_search_breaker_subtitle,
                    hit.breaker.panelName,
                    hit.breaker.slotNumber,
                )
                if (hit.roomName.isNotBlank()) "$base · ${hit.roomName}" else base
            }
        }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = hit.title, style = MaterialTheme.typography.titleSmall)
                if (localizedSubtitle.isNotBlank()) {
                    Text(
                        text = localizedSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            TactileSpecChip(text = hit.badge)
        }
    }
}
