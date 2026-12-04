package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CatalogSeedOption
import com.example.data.WarehouseRepository
import com.example.data.local.CartReturnWithItem
import com.example.data.local.DEFAULT_WAREHOUSE_MAP_ID
import com.example.data.local.WarehouseDatabase
import com.example.data.local.WarehouseItemEntity
import com.example.data.local.WarehouseMapEntity
import com.example.data.model.Department
import com.example.data.model.GridPoint
import com.example.data.model.PositionType
import com.example.data.model.StartZone
import com.example.data.preferences.CartPreferences
import com.example.data.preferences.CartUserSettings
import com.example.routing.CartRoutePlan
import com.example.routing.FloorplanTemplate
import com.example.routing.SingleItemRoute
import com.example.routing.WarehouseFloorLayout
import com.example.routing.WarehouseFloorplan
import com.example.routing.WarehousePathfinder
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

    init {
        val db = WarehouseDatabase.getInstance(application)
        val prefs = CartPreferences(application)
        repository = WarehouseRepository(db.warehouseDao(), prefs)
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedDepartment = MutableStateFlow<Department?>(null)
    val selectedDepartment: StateFlow<Department?> = _selectedDepartment.asStateFlow()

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
        if (map == null) WarehouseFloorplan.defaultLayout else WarehouseFloorplan.decodeLayout(map.layoutJson)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WarehouseFloorplan.defaultLayout,
    )

    val allCatalogItems: StateFlow<List<WarehouseItemEntity>> = activeMapId.flatMapLatest { mapId ->
        repository.observeAllItems(mapId)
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
            val deptMatch = dept == null || item.department == dept
            val endcapMatch = !endcapsOnly ||
                item.positionType == PositionType.FRONT_ENDCAP ||
                item.positionType == PositionType.BACK_ENDCAP ||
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

    val cartRoutePlan: StateFlow<CartRoutePlan> = combine(
        activeFloorLayout,
        cartItems,
        userSettings,
    ) { layout, items, settings ->
        WarehousePathfinder.buildOptimalCartRoute(
            layout = layout,
            startZone = settings.startZone,
            cartItems = items,
            coldPriorityFirst = settings.coldPriorityFirst,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CartRoutePlan(
            startZone = StartZone.FRONT_REGISTERS,
            stops = emptyList(),
            fullPath = emptyList(),
            totalSteps = 0,
            estimatedMinutes = 0,
        ),
    )

    val singleItemRoute: StateFlow<SingleItemRoute?> = combine(
        activeFloorLayout,
        _focusedMapItem,
        userSettings,
    ) { layout, item, settings ->
        item?.let {
            WarehousePathfinder.buildSingleItemRoute(
                layout = layout,
                startZone = settings.startZone,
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
            _scanResult.value = ScanResultState.Ready
            _focusedMapItem.value = null
            _selectedStopNumber.value = null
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
        template: FloorplanTemplate,
        catalogSeedOption: CatalogSeedOption,
        openEditorAfter: Boolean = false,
        onCreated: (Long) -> Unit = {},
    ) {
        viewModelScope.launch {
            val layout = WarehouseFloorplan.createLayoutFromTemplate(template)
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

    fun selectDepartment(department: Department?) {
        _selectedDepartment.value = if (_selectedDepartment.value == department) null else department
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
        department: Department,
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
        viewModelScope.launch {
            val coords = if (customGridX != null && customGridY != null) {
                WarehouseFloorplan.nearestWalkable(layout, GridPoint(customGridX, customGridY))
            } else {
                WarehouseFloorplan.suggestCoordinates(layout, aisle, positionType, department)
            }
            val entity = WarehouseItemEntity(
                mapId = currentMapId,
                upc = upc.trim(),
                sku = sku.trim().ifEmpty { upc.trim().takeLast(7) },
                name = name.trim(),
                brand = brand.trim().ifEmpty { "Warehouse Select" },
                unitSize = unitSize.trim().ifEmpty { "Single Unit" },
                department = department,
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

    fun setStartZone(zone: StartZone) {
        viewModelScope.launch { repository.setStartZone(zone) }
    }

    fun setDarkModeOverride(dark: Boolean?) {
        viewModelScope.launch { repository.setDarkModeOverride(dark) }
    }
}
