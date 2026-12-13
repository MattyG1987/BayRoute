package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.CatalogSeedOption
import com.example.data.WarehouseRepository
import com.example.data.local.WarehouseDatabase
import com.example.data.local.WarehouseItemEntity
import com.example.data.local.WarehouseMapEntity
import com.example.data.model.PositionType
import com.example.data.preferences.CartPreferences
import com.example.data.sync.CatalogSyncCodec
import com.example.data.sync.CatalogSyncMode
import com.example.routing.WarehouseFloorplan
import com.example.security.BluetoothSyncCrypto
import com.example.security.SecurityValidators
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BluetoothSyncSecurityTest {

    private lateinit var context: Context
    private lateinit var db: WarehouseDatabase
    private lateinit var repository: WarehouseRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, WarehouseDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = WarehouseRepository(db.warehouseDao(), CartPreferences(context), context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun securityValidators_enforceMacPinSanitizationAndRedaction() {
        assertTrue(SecurityValidators.isValidBluetoothAddress("AA:BB:CC:DD:EE:FF"))
        assertTrue(SecurityValidators.isValidBluetoothAddress("12:34:56:78:9a:bc"))
        assertFalse(SecurityValidators.isValidBluetoothAddress("not-a-mac"))
        assertFalse(SecurityValidators.isValidBluetoothAddress("AA:BB:CC:DD:EE"))

        assertEquals("482915", SecurityValidators.normalizePairingPin("48-29 15abc999"))
        assertTrue(SecurityValidators.isValidPairingPin("042915"))
        assertFalse(SecurityValidators.isValidPairingPin("12345"))

        assertEquals("Safe Label", SecurityValidators.sanitizeTextField("==@Safe\u0000\tLabel\n"))
        assertEquals("Bearer [REDACTED]", SecurityValidators.redactSensitive("Bearer abc.def.ghi"))
    }

    @Test
    fun bluetoothSyncCrypto_derivesDistinctSessionKeysAndVerifiesHmac() {
        val pin = BluetoothSyncCrypto.generateSixDigitPin()
        assertTrue(SecurityValidators.isValidPairingPin(pin))

        val hostNonce = BluetoothSyncCrypto.generateNonceHex()
        val clientNonce = BluetoothSyncCrypto.generateNonceHex()
        assertTrue(hostNonce.length >= 32)
        assertTrue(clientNonce.length >= 32)

        val key1 = BluetoothSyncCrypto.deriveSessionKey(pin, hostNonce, clientNonce)
        val key2 = BluetoothSyncCrypto.deriveSessionKey("000000", hostNonce, clientNonce)
        val keySame = BluetoothSyncCrypto.deriveSessionKey(pin, hostNonce, clientNonce)

        assertTrue(key1.contentEquals(keySame))
        assertFalse(key1.contentEquals(key2))

        val message = "CLIENT|$hostNonce|$clientNonce|Main Warehouse|WH-01"
        val hmac = BluetoothSyncCrypto.computeHmacHex(key1, message)
        assertTrue(BluetoothSyncCrypto.verifyHmacHex(key1, message, hmac))
        assertFalse(BluetoothSyncCrypto.verifyHmacHex(key2, message, hmac))
        assertFalse(BluetoothSyncCrypto.verifyHmacHex(key1, "$message-tampered", hmac))
    }

    @Test
    fun catalogSyncCodec_stripsBackgroundImagePathSignsAndDetectsTampering() {
        val rawLayout = WarehouseFloorplan.createEmptyLayout(32, 24).copy(
            backgroundImagePath = "/data/user/0/com.example/files/private_floorplan.png",
        )
        val sanitized = CatalogSyncCodec.sanitizeLayoutForTransfer(rawLayout)
        assertNull(sanitized.backgroundImagePath)

        val map = WarehouseMapEntity(
            id = 1L,
            name = "Main Hub",
            storeCode = "WH-01",
            gridWidth = rawLayout.gridWidth,
            gridHeight = rawLayout.gridHeight,
            layoutJson = WarehouseFloorplan.encodeLayout(rawLayout),
            createdAt = 100L,
            updatedAt = 100L,
        )
        val items = listOf(
            WarehouseItemEntity(
                mapId = 1L,
                upc = "012345678905",
                sku = "SKU-1",
                name = "=cmd|' /C calc'!A0",
                brand = "BrandA",
                unitSize = "12 oz",
                department = "Grocery",
                departmentCode = "GRO",
                aisle = "Aisle 1",
                shelfNumber = "Shelf 2",
                bayCode = "A1-02",
                positionType = PositionType.AISLE_SHELF,
                gridX = 5,
                gridY = 6,
                updatedAt = 500L,
            ),
        )

        val payload = CatalogSyncCodec.buildPayload(
            senderDeviceName = "Phone A",
            map = map,
            layout = rawLayout,
            items = items,
            includeFloorplan = true,
            mergeMode = CatalogSyncMode.SMART_MERGE,
        )
        assertFalse(payload.layoutJson.orEmpty().contains("private_floorplan.png"))
        assertFalse(payload.items.first().name.startsWith("="))

        val key = BluetoothSyncCrypto.deriveSessionKey(
            pin = "482915",
            hostNonceHex = BluetoothSyncCrypto.generateNonceHex(),
            clientNonceHex = BluetoothSyncCrypto.generateNonceHex(),
        )
        val envelope = CatalogSyncCodec.signPayload(payload, key)
        val decoded = CatalogSyncCodec.verifyAndDecodePayload(envelope, key)
        assertEquals(1, decoded.items.size)
        assertEquals("012345678905", decoded.items.first().upc)

        // Tampered JSON fails SHA/HMAC check
        val tampered = envelope.copy(payloadJson = envelope.payloadJson.replace("012345678905", "999999999999"))
        assertTrue(runCatching { CatalogSyncCodec.verifyAndDecodePayload(tampered, key) }.isFailure)
    }

    @Test
    fun repository_bluetoothSmartMergeAndOverwriteUpdateCatalogWithoutCloud() = runBlocking {
        val layout = WarehouseFloorplan.createEmptyLayout(24, 20)
        val mapId = repository.createMap(
            name = "Offline Club",
            storeCode = "OFF-1",
            layout = layout,
            catalogSeedOption = CatalogSeedOption.EMPTY,
        )

        val localOld = WarehouseItemEntity(
            mapId = mapId,
            upc = "111111111111",
            sku = "L-1",
            name = "Local Old Name",
            brand = "LocalBrand",
            unitSize = "1 lb",
            department = "Pantry",
            departmentCode = "PAN",
            aisle = "Aisle 1",
            shelfNumber = "Shelf 1",
            bayCode = "A1-01",
            positionType = PositionType.AISLE_SHELF,
            gridX = 3,
            gridY = 4,
            updatedAt = 1000L,
        )
        val localOnly = WarehouseItemEntity(
            mapId = mapId,
            upc = "222222222222",
            sku = "L-2",
            name = "Local Exclusive",
            brand = "LocalBrand",
            unitSize = "2 lb",
            department = "Pantry",
            departmentCode = "PAN",
            aisle = "Aisle 2",
            shelfNumber = "Shelf 2",
            bayCode = "A2-02",
            positionType = PositionType.AISLE_SHELF,
            gridX = 5,
            gridY = 6,
            updatedAt = 1500L,
        )
        repository.saveWarehouseItem(localOld)
        repository.saveWarehouseItem(localOnly)

        val peerMap = repository.getMap(mapId)!!
        val incomingItems = listOf(
            localOld.copy(name = "Remote Newer Name", updatedAt = 2000L),
            WarehouseItemEntity(
                mapId = mapId,
                upc = "333333333333",
                sku = "R-3",
                name = "Remote Added Item",
                brand = "PeerBrand",
                unitSize = "6 pk",
                department = "Drinks",
                departmentCode = "DRK",
                aisle = "Aisle 4",
                shelfNumber = "Shelf 3",
                bayCode = "A4-03",
                positionType = PositionType.AISLE_SHELF,
                gridX = 8,
                gridY = 8,
                updatedAt = 2100L,
            ),
        )
        val incomingPayload = CatalogSyncCodec.buildPayload(
            senderDeviceName = "Coworker Phone",
            map = peerMap,
            layout = layout,
            items = incomingItems,
            includeFloorplan = false,
            mergeMode = CatalogSyncMode.SMART_MERGE,
        )

        val (summary, returnPayload) = repository.applyIncomingBluetoothSync(
            mapId = mapId,
            peerName = "Coworker Phone",
            localDeviceName = "Host Phone",
            payload = incomingPayload,
        )

        assertEquals(3, summary.mergedTotalCount)
        assertNotNull(returnPayload)
        assertEquals(3, returnPayload!!.items.size)

        val storedAfterMerge = repository.observeAllItems(mapId).first()
        assertEquals(3, storedAfterMerge.size)
        assertEquals(
            "Remote Newer Name",
            storedAfterMerge.first { it.upc == "111111111111" }.name,
        )
        val updatedMap = repository.getMap(mapId)!!
        assertNotNull(updatedMap.lastBluetoothSyncAt)
        assertEquals("Coworker Phone", updatedMap.lastSyncedPeerName)

        // Now test PUSH_OVERWRITE removes items absent from incoming payload
        val overwritePayload = CatalogSyncCodec.buildPayload(
            senderDeviceName = "Coworker Phone",
            map = updatedMap,
            layout = layout,
            items = listOf(incomingItems.last()),
            includeFloorplan = false,
            mergeMode = CatalogSyncMode.PUSH_OVERWRITE,
        )
        val (overwriteSummary, overwriteReturn) = repository.applyIncomingBluetoothSync(
            mapId = mapId,
            peerName = "Coworker Phone",
            localDeviceName = "Host Phone",
            payload = overwritePayload,
        )
        assertNull(overwriteReturn)
        assertEquals(1, overwriteSummary.mergedTotalCount)
        val storedAfterOverwrite = repository.observeAllItems(mapId).first()
        assertEquals(listOf("333333333333"), storedAfterOverwrite.map { it.upc })
    }
}
