package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CatalogSeedOption
import com.example.data.WarehouseRepository
import com.example.data.WarehouseXmlBundle
import com.example.data.local.CartReturnWithItem
import com.example.data.local.DEFAULT_WAREHOUSE_MAP_ID
import com.example.data.local.WarehouseDatabase
import com.example.data.local.WarehouseItemEntity
import com.example.data.local.WarehouseMapEntity
import com.example.data.model.FloorDepartmentDefinition
import com.example.data.model.FloorStartLocation
import com.example.data.model.GridPoint
import com.example.data.model.PositionType
import com.example.data.preferences.CartPreferences
import com.example.data.preferences.CartUserSettings
import com.example.data.sync.BluetoothCatalogSyncManager
import com.example.data.sync.BluetoothSyncUiState
import com.example.data.sync.CatalogSyncMode
import com.example.routing.CartRoutePlan
import com.example.routing.FloorplanDetectionResult
import com.example.routing.ResolvedStartOption
import com.example.routing.SingleItemRoute
import com.example.routing.StartOptionSource
import com.example.routing.WarehouseFloorLayout
import com.example.routing.WarehouseFloorplan
import com.example.routing.WarehousePathfinder
import java.util.UUID
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ScanResultState {
    data object Ready : ScanResultState
    data class Matched(
        val item: WarehouseItemEntity,
        val addedToCart: Boolean,
        val quantityInCart: Int,
        val scannedAt: Long = System.currentTimeMillis(),
    ) : ScanResultState

    data class UnknownUpc(
        val upc: String,
        val scannedAt: Long = System.currentTimeMillis(),
    ) : ScanResultState
}

sealed interface UiEvent {
    data class ShowMessage(val message: String, val undoEntryId: Long? = null) : UiEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class WarehouseViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: WarehouseRepository
    private val bluetoothSyncManager: BluetoothCatalogSyncManager

    val isDebugSeedAvailable: Boolean

    init {
        val db = WarehouseDatabase.getInstance(application)
        val prefs = CartPreferences(application)
        repository = WarehouseRepository(db.warehouseDao(), prefs, application)
        bluetoothSyncManager = BluetoothCatalogSyncManager(application, viewModelScope)
        isDebugSeedAvailable = repository.isDebugSeedAvailable()
        viewModelScope.launch {
            repository.ensureSeeded()
        }
        bluetoothSyncManager.refreshStatus()
    }

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedDepartment = MutableStateFlow<String?>(null)
    val selectedDepartment: StateFlow<String?> = _selectedDepartment.asStateFlow()

    private val _onlyEndcaps = MutableStateFlow(false)
    val onlyEndcaps: StateFlow<Boolean> = _onlyEndcaps.asStateFlow()

    private val _onlyPerishable = MutableStateFlow(false)
    val onlyPerishable: StateFlow<Boolean> = _onlyPerishable.asStateFlow()

    private val _scanResult = MutableStateFlow<ScanResultState>(ScanResultState.Ready)
    val scanResult: StateFlow<ScanResultState> = _scanResult.asStateFlow()

    private val _focusedMapItem = MutableStateFlow<WarehouseItemEntity?>(null)
    val focusedMapItem: StateFlow<WarehouseItemEntity?> = _focusedMapItem.asStateFlow()

    private val _selectedStopNumber = MutableStateFlow<Int?>(null)
    val selectedStopNumber: StateFlow<Int?> = _selectedStopNumber.asStateFlow()

    private val _selectedFloorPoint = MutableStateFlow<GridPoint?>(null)
    val selectedFloorPoint: StateFlow<GridPoint?> = _selectedFloorPoint.asStateFlow()

    private val _selectedFloorZoneId = MutableStateFlow<String?>(null)
    val selectedFloorZoneId: StateFlow<String?> = _selectedFloorZoneId.asStateFlow()

    val bluetoothSyncState: StateFlow<BluetoothSyncUiState> = bluetoothSyncManager.state

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    val userSettings: StateFlow<CartUserSettings> = repository.userSettings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CartUserSettings(),
    )

    val allMaps: StateFlow<List<WarehouseMapEntity>> = repository.allMaps.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val mapItemCounts: StateFlow<Map<Long, Int>> = repository.mapItemCounts.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyMap(),
    )

    val activeMapId: StateFlow<Long> = combine(
        userSettings,
        allMaps,
    ) { settings, maps ->
        when {
            maps.isEmpty() -> settings.activeMapId
            maps.any { it.id == settings.activeMapId } -> settings.activeMapId
            else -> maps.first().id
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DEFAULT_WAREHOUSE_MAP_ID,
    )

    val activeMap: StateFlow<WarehouseMapEntity?> = combine(
        activeMapId,
        allMaps,
    ) { mapId, maps ->
        maps.firstOrNull { it.id == mapId } ?: maps.firstOrNull()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null,
    )

    val activeFloorLayout: StateFlow<WarehouseFloorLayout> = activeMap.map { map ->
        if (map == null) WarehouseFloorplan.blankLayout else WarehouseFloorplan.decodeLayout(map.layoutJson)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WarehouseFloorplan.blankLayout,
    )

    val allCatalogItems: StateFlow<List<WarehouseItemEntity>> = activeMapId.flatMapLatest { mapId ->
        repository.observeAllItems(mapId)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val availableDepartments: StateFlow<List<FloorDepartmentDefinition>> = combine(
        activeFloorLayout,
        allCatalogItems,
    ) { layout, items ->
        val byName = LinkedHashMap<String, FloorDepartmentDefinition>()
        layout.departments.forEach { dept ->
            byName[dept.displayName.trim().lowercase()] = dept
        }
        items.forEach { item ->
            val key = item.department.trim().lowercase()
            if (key.isNotEmpty() && key !in byName) {
                byName[key] = FloorDepartmentDefinition(
                    id = key.replace(" ", "_"),
                    displayName = item.department.trim(),
                    shortCode = item.departmentCode.ifBlank {
                        item.department.trim().take(4).uppercase()
                    },
                    defaultAisleHint = item.aisle,
                    isPerishableDefault = item.isPerishable,
                )
            }
        }
        byName.values.toList()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val availableAisles: StateFlow<List<String>> = combine(
        activeFloorLayout,
        allCatalogItems,
    ) { layout, items ->
        val merged = LinkedHashSet<String>()
        merged.addAll(WarehouseFloorplan.availableAislesFor(layout))
        items.forEach { item ->
            val aisle = item.aisle.trim()
            if (aisle.isNotEmpty()) merged.add(aisle)
        }
        merged.toList()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val filteredCatalogItems: StateFlow<List<WarehouseItemEntity>> = combine(
        combine(activeMapId, _searchQuery) { mapId, query -> mapId to query }
            .flatMapLatest { (mapId, query) -> repository.searchItems(mapId, query) },
        _selectedDepartment,
        _onlyEndcaps,
        _onlyPerishable,
    ) { items, dept, endcapsOnly, perishableOnly ->
        items.filter { item ->
            val deptMatch = dept == null || item.department.equals(dept, ignoreCase = true)
            val endcapMatch = !endcapsOnly ||
                item.positionType == PositionType.FRONT_ENDCAP ||
                item.positionType == PositionType.BACK_ENDCAP ||
                item.positionType == PositionType.LEFT_ENDCAP ||
                item.positionType == PositionType.RIGHT_ENDCAP ||
                item.positionType == PositionType.CENTER_ACTION_ALLEY ||
                item.positionType == PositionType.FRONT_END_FENCE
            val perishableMatch = !perishableOnly || item.isPerishable
            deptMatch && endcapMatch && perishableMatch
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val cartItems: StateFlow<List<CartReturnWithItem>> = activeMapId.flatMapLatest { mapId ->
        repository.observeCartItems(mapId)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val availableStartOptions: StateFlow<List<ResolvedStartOption>> = combine(
        activeFloorLayout,
        availableDepartments,
        _selectedFloorPoint,
        _selectedFloorZoneId,
    ) { layout, departments, tappedPoint, tappedZoneId ->
        WarehouseFloorplan.resolveStartOptions(
            layout = layout,
            departments = departments,
            selectedFloorPoint = tappedPoint,
            selectedZoneId = tappedZoneId,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    private val fallbackStartOption = ResolvedStartOption(
        id = "fallback:origin",
        label = "Floorplan Origin",
        detail = "Walkable center",
        point = GridPoint(1, 1),
        source = StartOptionSource.DEFAULT_FALLBACK,
    )

    val activeStartOption: StateFlow<ResolvedStartOption> = combine(
        activeFloorLayout,
        availableDepartments,
        userSettings,
        _selectedFloorPoint,
        _selectedFloorZoneId,
    ) { layout, departments, settings, tappedPoint, tappedZoneId ->
        WarehouseFloorplan.resolveActiveStartOption(
            layout = layout,
            selectedStartId = settings.selectedStartId,
            departments = departments,
            selectedFloorPoint = tappedPoint,
            selectedZoneId = tappedZoneId,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = fallbackStartOption,
    )

    val cartRoutePlan: StateFlow<CartRoutePlan> = combine(
        activeFloorLayout,
        cartItems,
        activeStartOption,
        userSettings,
    ) { layout, items, startOption, settings ->
        WarehousePathfinder.buildOptimalCartRoute(
            layout = layout,
            startOption = startOption,
            cartItems = items,
            coldPriorityFirst = settings.coldPriorityFirst,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CartRoutePlan(
            startOption = fallbackStartOption,
            currentOrigin = GridPoint(1, 1),
            resumedFromItemName = null,
            stops = emptyList(),
            fullPath = emptyList(),
            totalSteps = 0,
            estimatedMinutes = 0,
        ),
    )

    val singleItemRoute: StateFlow<SingleItemRoute?> = combine(
        activeFloorLayout,
        _focusedMapItem,
        activeStartOption,
    ) { layout, item, startOption ->
        item?.let {
            WarehousePathfinder.buildSingleItemRoute(
                layout = layout,
                startOption = startOption,
                item = it,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null,
    )

    fun switchActiveMap(mapId: Long) {
        viewModelScope.launch {
            repository.setActiveMapId(mapId)
            repository.setSelectedStartId("")
            _scanResult.value = ScanResultState.Ready
            _focusedMapItem.value = null
            _selectedStopNumber.value = null
            _selectedFloorPoint.value = null
            _selectedFloorZoneId.value = null
            _searchQuery.value = ""
            _selectedDepartment.value = null
            val target = allMaps.value.firstOrNull { it.id == mapId }
            if (target != null) {
                _events.emit(UiEvent.ShowMessage("Switched to ${target.name}"))
            }
        }
    }

    fun createWarehouseMap(
        name: String,
        storeCode: String,
        gridWidth: Int,
        gridHeight: Int,
        catalogSeedOption: CatalogSeedOption,
        openEditorAfter: Boolean = false,
        onCreated: (Long) -> Unit = {},
    ) {
        viewModelScope.launch {
            val layout = WarehouseFloorplan.createEmptyLayout(gridWidth, gridHeight)
            val newId = repository.createMap(
                name = name,
                storeCode = storeCode,
                layout = layout,
                catalogSeedOption = catalogSeedOption,
                cloneFromMapId = activeMapId.value,
            )
            repository.setActiveMapId(newId)
            _scanResult.value = ScanResultState.Ready
            _focusedMapItem.value = null
            _selectedStopNumber.value = null
            _searchQuery.value = ""
            _selectedDepartment.value = null
            onCreated(newId)
            if (!openEditorAfter) {
                _events.emit(UiEvent.ShowMessage("Created warehouse: ${name.trim()}"))
            }
        }
    }

    fun renameWarehouseMap(mapId: Long, name: String, storeCode: String) {
        viewModelScope.launch {
            repository.updateMapMetadata(mapId, name, storeCode)
            _events.emit(UiEvent.ShowMessage("Updated warehouse info"))
        }
    }

    fun duplicateWarehouseMap(sourceMap: WarehouseMapEntity) {
        viewModelScope.launch {
            val layout = WarehouseFloorplan.decodeLayout(sourceMap.layoutJson)
            val newId = repository.createMap(
                name = "${sourceMap.name} Copy",
                storeCode = "${sourceMap.storeCode}-2",
                layout = layout,
                catalogSeedOption = CatalogSeedOption.CLONE_ACTIVE,
                cloneFromMapId = sourceMap.id,
            )
            repository.setActiveMapId(newId)
            _scanResult.value = ScanResultState.Ready
            _focusedMapItem.value = null
            _selectedStopNumber.value = null
            _selectedDepartment.value = null
            _events.emit(UiEvent.ShowMessage("Duplicated ${sourceMap.name} & catalog"))
        }
    }

    fun deleteWarehouseMap(mapId: Long) {
        viewModelScope.launch {
            val fallbackId = repository.deleteMap(mapId)
            if (fallbackId == null) {
                _events.emit(UiEvent.ShowMessage("At least one warehouse map is required"))
            } else {
                _scanResult.value = ScanResultState.Ready
                _focusedMapItem.value = null
                _selectedStopNumber.value = null
                _selectedDepartment.value = null
                _events.emit(UiEvent.ShowMessage("Warehouse map deleted"))
            }
        }
    }

    fun saveFloorplanLayout(mapId: Long, layout: WarehouseFloorLayout) {
        viewModelScope.launch {
            repository.saveMapLayout(mapId, layout)
            _events.emit(UiEvent.ShowMessage("Floor map saved & routes updated"))
        }
    }

    fun importFloorplanBackground(
        mapId: Long,
        uri: Uri,
        onImported: (String?) -> Unit,
    ) {
        viewModelScope.launch {
            val savedPath = repository.copyFloorplanBackgroundImage(mapId, uri)
            if (savedPath == null) {
                _events.emit(UiEvent.ShowMessage("Could not load selected floorplan image"))
            }
            onImported(savedPath)
        }
    }

    fun analyzeFloorplanBackground(
        imagePath: String,
        gridWidth: Int,
        gridHeight: Int,
        sensitivity: Float,
        onComplete: (FloorplanDetectionResult?) -> Unit,
    ) {
        viewModelScope.launch {
            val result = repository.analyzeFloorplanImage(
                imagePath = imagePath,
                gridWidth = gridWidth,
                gridHeight = gridHeight,
                sensitivity = sensitivity,
            )
            onComplete(result)
        }
    }

    fun updateItemGridPosition(mapId: Long, upc: String, gridX: Int, gridY: Int) {
        viewModelScope.launch {
            repository.updateItemCoordinates(mapId, upc, gridX, gridY)
            if (_focusedMapItem.value?.upc == upc && _focusedMapItem.value?.mapId == mapId) {
                _focusedMapItem.value = _focusedMapItem.value?.copy(gridX = gridX, gridY = gridY)
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectDepartment(departmentName: String?) {
        _selectedDepartment.value = if (_selectedDepartment.value == departmentName) null else departmentName
    }

    fun toggleEndcapsFilter() {
        _onlyEndcaps.value = !_onlyEndcaps.value
    }

    fun togglePerishableFilter() {
        _onlyPerishable.value = !_onlyPerishable.value
    }

    fun onBarcodeDetected(rawCode: String) {
        val cleaned = rawCode.trim()
        if (cleaned.isEmpty()) return
        val currentMapId = activeMapId.value
        viewModelScope.launch {
            val found = repository.lookupBarcode(currentMapId, cleaned)
            if (found != null) {
                val addAutomatically = userSettings.value.continuousScanToCart
                val qty = if (addAutomatically) {
                    repository.addToCart(currentMapId, found.upc, incrementBy = 1)
                } else {
                    cartItems.value.firstOrNull { it.item.upc == found.upc }?.cartEntry?.quantity ?: 0
                }
                _scanResult.value = ScanResultState.Matched(
                    item = found,
                    addedToCart = addAutomatically,
                    quantityInCart = qty,
                )
            } else {
                _scanResult.value = ScanResultState.UnknownUpc(cleaned)
            }
        }
    }

    fun clearScanResult() {
        _scanResult.value = ScanResultState.Ready
    }

    fun addItemToCart(item: WarehouseItemEntity, incrementBy: Int = 1) {
        viewModelScope.launch {
            val qty = repository.addToCart(item.mapId, item.upc, incrementBy)
            val currentScan = _scanResult.value
            if (currentScan is ScanResultState.Matched && currentScan.item.upc == item.upc && currentScan.item.mapId == item.mapId) {
                _scanResult.value = currentScan.copy(addedToCart = true, quantityInCart = qty)
            }
            _events.emit(UiEvent.ShowMessage("${item.name} added to 6-wheel cart (x$qty)"))
        }
    }

    fun toggleCartItemReturned(entryId: Long, itemName: String, currentlyReturned: Boolean) {
        viewModelScope.launch {
            val nextReturned = !currentlyReturned
            repository.setCartItemReturned(entryId, nextReturned)
            if (nextReturned) {
                _events.emit(UiEvent.ShowMessage("Returned: $itemName", undoEntryId = entryId))
            }
        }
    }

    fun undoReturned(entryId: Long) {
        viewModelScope.launch {
            repository.setCartItemReturned(entryId, false)
        }
    }

    fun updateCartQuantity(entryId: Long, quantity: Int) {
        viewModelScope.launch {
            repository.updateCartQuantity(entryId, quantity)
        }
    }

    fun removeCartEntry(entryId: Long) {
        viewModelScope.launch {
            repository.removeCartEntry(entryId)
        }
    }

    fun clearReturnedCartItems() {
        viewModelScope.launch {
            repository.clearReturnedCartItems(activeMapId.value)
            _events.emit(UiEvent.ShowMessage("Cleared returned items from cart"))
        }
    }

    fun clearAllCartItems() {
        viewModelScope.launch {
            repository.clearAllCartItems(activeMapId.value)
            _selectedStopNumber.value = null
            _events.emit(UiEvent.ShowMessage("6-wheel cart cleared"))
        }
    }

    fun focusItemOnMap(item: WarehouseItemEntity) {
        _focusedMapItem.value = item
        _selectedStopNumber.value = null
    }

    fun clearSingleItemRoute() {
        _focusedMapItem.value = null
    }

    fun selectMapStop(stopNumber: Int?) {
        _selectedStopNumber.value = stopNumber
    }

    fun saveWarehouseItem(
        upc: String,
        sku: String,
        name: String,
        brand: String,
        unitSize: String,
        department: String,
        departmentCode: String,
        aisle: String,
        shelfNumber: String,
        bayCode: String,
        positionType: PositionType,
        endcapLabel: String?,
        isPerishable: Boolean,
        isBulky: Boolean,
        isCustom: Boolean,
        addToCartAfterSave: Boolean = false,
        customGridX: Int? = null,
        customGridY: Int? = null,
    ) {
        val currentMapId = activeMapId.value
        val layout = activeFloorLayout.value
        val cleanDept = department.trim().ifEmpty { "General" }
        val cleanCode = departmentCode.trim().ifEmpty {
            cleanDept.take(4).uppercase()
        }
        viewModelScope.launch {
            val coords = if (customGridX != null && customGridY != null) {
                WarehouseFloorplan.nearestWalkable(layout, GridPoint(customGridX, customGridY))
            } else {
                WarehouseFloorplan.suggestCoordinates(layout, aisle, positionType, cleanDept)
            }
            val entity = WarehouseItemEntity(
                mapId = currentMapId,
                upc = upc.trim(),
                sku = sku.trim().ifEmpty { upc.trim().takeLast(7) },
                name = name.trim(),
                brand = brand.trim().ifEmpty { "Warehouse Select" },
                unitSize = unitSize.trim().ifEmpty { "Single Unit" },
                department = cleanDept,
                departmentCode = cleanCode,
                aisle = aisle.trim(),
                shelfNumber = shelfNumber.trim(),
                bayCode = bayCode.trim().ifEmpty { "${aisle.replace(" ", "").take(3).uppercase()}-01" },
                positionType = positionType,
                endcapLabel = endcapLabel?.trim()?.takeIf { it.isNotEmpty() },
                gridX = coords.x,
                gridY = coords.y,
                isPerishable = isPerishable,
                isBulky = isBulky,
                isCustom = isCustom,
                updatedAt = System.currentTimeMillis(),
            )
            repository.saveWarehouseItem(entity)
            if (addToCartAfterSave) {
                val qty = repository.addToCart(currentMapId, entity.upc, 1)
                _scanResult.value = ScanResultState.Matched(
                    item = entity,
                    addedToCart = true,
                    quantityInCart = qty,
                )
            } else {
                val currentScan = _scanResult.value
                if (currentScan is ScanResultState.Matched && currentScan.item.upc == entity.upc && currentScan.item.mapId == currentMapId) {
                    _scanResult.value = currentScan.copy(item = entity)
                }
            }
            if (_focusedMapItem.value?.upc == entity.upc && _focusedMapItem.value?.mapId == currentMapId) {
                _focusedMapItem.value = entity
            }
            _events.emit(UiEvent.ShowMessage("Saved ${entity.name} at ${entity.aisle}"))
        }
    }

    fun setContinuousScanToCart(enabled: Boolean) {
        viewModelScope.launch { repository.setContinuousScanToCart(enabled) }
    }

    fun setColdPriorityFirst(enabled: Boolean) {
        viewModelScope.launch { repository.setColdPriorityFirst(enabled) }
    }

    fun selectStartOption(option: ResolvedStartOption) {
        viewModelScope.launch {
            repository.setSelectedStartId(option.id)
        }
    }

    fun selectFloorPosition(point: GridPoint?, zoneId: String?) {
        _selectedFloorPoint.value = point
        _selectedFloorZoneId.value = zoneId
    }

    fun saveStartLocationToActiveMap(
        label: String,
        point: GridPoint,
        linkedZoneId: String? = null,
        setAsDefault: Boolean = true,
    ) {
        val currentMapId = activeMapId.value
        val layout = activeFloorLayout.value
        val cleanLabel = label.trim().ifEmpty { "Start (${point.x}, ${point.y})" }
        val walkable = WarehouseFloorplan.nearestWalkable(layout, point)
        val newStart = FloorStartLocation(
            id = "start_${UUID.randomUUID().toString().take(8)}",
            label = cleanLabel,
            x = walkable.x,
            y = walkable.y,
            linkedZoneId = linkedZoneId,
        )
        val nextLayout = layout.copy(
            startLocations = layout.startLocations + newStart,
            defaultStartLocationId = if (setAsDefault) newStart.id else layout.defaultStartLocationId,
        )
        viewModelScope.launch {
            repository.saveMapLayout(currentMapId, nextLayout)
            repository.setSelectedStartId("saved:${newStart.id}")
            _events.emit(UiEvent.ShowMessage("Saved start location: $cleanLabel"))
        }
    }

    fun exportMapXmlToUri(
        mapId: Long,
        uri: Uri,
        layoutOverride: WarehouseFloorLayout? = null,
        includeFloorplan: Boolean = true,
        includeCatalog: Boolean = true,
    ) {
        viewModelScope.launch {
            val xml = repository.buildWarehouseXml(
                mapId = mapId,
                layoutOverride = layoutOverride,
                includeFloorplan = includeFloorplan,
                includeCatalog = includeCatalog,
            )
            if (xml == null) {
                _events.emit(UiEvent.ShowMessage("Could not find warehouse map to export"))
                return@launch
            }
            val saved = repository.writeXmlToUri(uri, xml)
            if (saved) {
                _events.emit(UiEvent.ShowMessage("Exported XML file successfully"))
            } else {
                _events.emit(UiEvent.ShowMessage("Failed to write XML file"))
            }
        }
    }

    fun parseXmlFromUri(
        uri: Uri,
        onResult: (WarehouseXmlBundle?, String?) -> Unit,
    ) {
        viewModelScope.launch {
            val res = repository.readXmlFromUri(uri)
            if (res.isSuccess) {
                onResult(res.getOrNull(), null)
            } else {
                val err = res.exceptionOrNull()?.message ?: "Invalid XML format"
                _events.emit(UiEvent.ShowMessage("XML read error: $err"))
                onResult(null, err)
            }
        }
    }

    fun applyImportedXmlBundle(
        bundle: WarehouseXmlBundle,
        createNewMap: Boolean,
        targetMapId: Long?,
        customMapName: String? = null,
        customStoreCode: String? = null,
        applyFloorplan: Boolean = true,
        applyCatalog: Boolean = true,
        onCompleted: (Long?) -> Unit = {},
    ) {
        viewModelScope.launch {
            val resultId = repository.importXmlBundle(
                bundle = bundle,
                createNewMap = createNewMap,
                targetMapId = targetMapId,
                customMapName = customMapName,
                customStoreCode = customStoreCode,
                applyFloorplan = applyFloorplan,
                applyCatalog = applyCatalog,
            )
            if (resultId != null) {
                repository.setActiveMapId(resultId)
                repository.setSelectedStartId("")
                _selectedFloorPoint.value = null
                _selectedFloorZoneId.value = null
                _focusedMapItem.value = null
                _selectedStopNumber.value = null
                val msg = buildString {
                    append(if (createNewMap) "Imported new warehouse" else "Updated warehouse from XML")
                    if (applyFloorplan && bundle.hasFloorplan) append(" • floorplan")
                    if (applyCatalog && bundle.hasCatalog) append(" • ${bundle.items.size} items")
                }
                _events.emit(UiEvent.ShowMessage(msg))
            } else {
                _events.emit(UiEvent.ShowMessage("XML import failed"))
            }
            onCompleted(resultId)
        }
    }

    fun setDarkModeOverride(dark: Boolean?) {
        viewModelScope.launch { repository.setDarkModeOverride(dark) }
    }

    fun setRouteFlowColorHex(hex: String) {
        viewModelScope.launch { repository.setRouteFlowColorHex(hex) }
    }

    fun setControlScale(scale: Float) {
        viewModelScope.launch { repository.setControlScale(scale) }
    }

    fun setMenuScale(scale: Float) {
        viewModelScope.launch { repository.setMenuScale(scale) }
    }

    fun resetUiScaling() {
        viewModelScope.launch {
            repository.resetUiScaling()
            _events.emit(UiEvent.ShowMessage("Reset interface scaling to 100%"))
        }
    }

    fun setRequireBluetoothApproval(enabled: Boolean) {
        viewModelScope.launch { repository.setRequireBluetoothApproval(enabled) }
    }

    fun setIncludeFloorplanInBluetoothSync(enabled: Boolean) {
        viewModelScope.launch { repository.setIncludeFloorplanInBluetoothSync(enabled) }
    }

    fun refreshBluetoothStatus() {
        bluetoothSyncManager.refreshStatus()
    }

    fun startBluetoothDiscovery() {
        bluetoothSyncManager.startDiscovery()
    }

    fun stopBluetoothDiscovery() {
        bluetoothSyncManager.stopDiscovery()
    }

    fun rotateBluetoothPin() {
        bluetoothSyncManager.rotateHostingPin()
    }

    fun approveIncomingBluetoothSync(approved: Boolean) {
        bluetoothSyncManager.approveIncomingSync(approved)
    }

    fun startBluetoothHosting(mapId: Long) {
        val targetMap = allMaps.value.firstOrNull { it.id == mapId } ?: activeMap.value
        val mapName = targetMap?.name ?: "Warehouse"
        val storeCode = targetMap?.storeCode ?: "WH-01"
        val requireApproval = userSettings.value.requireBluetoothApproval

        bluetoothSyncManager.startHosting(
            hostMapName = mapName,
            hostStoreCode = storeCode,
            requireApproval = requireApproval,
        ) { peerName, incomingPayload ->
            val result = repository.applyIncomingBluetoothSync(
                mapId = mapId,
                peerName = peerName,
                localDeviceName = bluetoothSyncState.value.localDeviceName,
                payload = incomingPayload,
            )
            _events.emit(
                UiEvent.ShowMessage(
                    "Bluetooth sync complete with $peerName (${result.first.mergedTotalCount} items)",
                ),
            )
            result
        }
    }

    fun stopBluetoothHosting() {
        bluetoothSyncManager.stopHosting()
    }

    fun syncCatalogOverBluetooth(
        mapId: Long,
        peerAddress: String,
        pairingPin: String,
        mode: CatalogSyncMode,
        includeFloorplan: Boolean,
    ) {
        viewModelScope.launch {
            val map = repository.getMap(mapId)
            val localName = bluetoothSyncState.value.localDeviceName
            val payload = repository.buildBluetoothSyncPayload(
                mapId = mapId,
                senderDeviceName = localName,
                includeFloorplan = includeFloorplan,
                mergeMode = mode,
            )
            if (map == null || payload == null) {
                _events.emit(UiEvent.ShowMessage("Could not load selected floorplan catalog"))
                return@launch
            }
            bluetoothSyncManager.connectAndSyncWithPeer(
                peerAddress = peerAddress,
                pairingPin = pairingPin,
                localMapName = map.name,
                localStoreCode = map.storeCode,
                payload = payload,
            ) { peerName, returnedPayload ->
                repository.applyBluetoothReturnCatalog(mapId, peerName, returnedPayload)
            }.fold(
                onSuccess = { summary ->
                    _events.emit(
                        UiEvent.ShowMessage(
                            "Bluetooth sync with ${summary.peerName}: ${summary.mergedTotalCount} catalog items",
                        ),
                    )
                },
                onFailure = { err ->
                    _events.emit(UiEvent.ShowMessage(err.message ?: "Bluetooth sync failed"))
                },
            )
        }
    }

    override fun onCleared() {
        bluetoothSyncManager.dispose()
        super.onCleared()
    }
}
