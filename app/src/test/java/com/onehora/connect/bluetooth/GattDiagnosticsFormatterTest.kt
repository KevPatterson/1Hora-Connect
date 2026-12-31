package com.onehora.connect.bluetooth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class GattDiagnosticsFormatterTest {
    @Test
    fun formatsAssignedBluetoothBaseUuidAsShortCode() {
        val uuid = UUID.fromString(GattDiagnosticsFormatter.BATTERY_SERVICE_UUID)
        assertEquals("0x180F", GattDiagnosticsFormatter.uuidLabel(uuid))
    }

    @Test
    fun keepsVendorSpecificUuidVisible() {
        val uuid = UUID.fromString("12345678-1234-5678-9abc-def012345678")
        assertEquals("12345678-1234-5678-9ABC-DEF012345678", GattDiagnosticsFormatter.uuidLabel(uuid))
    }

    @Test
    fun identifiesOnlyTheStandardBatteryServiceAndLevel() {
        val service = UUID.fromString(GattDiagnosticsFormatter.BATTERY_SERVICE_UUID)
        val characteristic = UUID.fromString(GattDiagnosticsFormatter.BATTERY_LEVEL_UUID)

        assertEquals("Battery Service", GattDiagnosticsFormatter.serviceName(service))
        assertEquals("Battery Level", GattDiagnosticsFormatter.characteristicName(characteristic))
    }

    @Test
    fun describesReadableAndNotifiableProperties() {
        val labels = GattDiagnosticsFormatter.propertyLabels(0x02 or 0x10)
        assertTrue(labels.contains("LECTURA"))
        assertTrue(labels.contains("NOTIFY"))
        assertFalse(labels.contains("ESCRITURA"))
    }

    @Test
    fun parsesUnsignedBatteryLevelOnlyWithinStandardRange() {
        assertEquals(100, GattDiagnosticsFormatter.parseBatteryLevel(byteArrayOf(100.toByte())))
        assertEquals(0, GattDiagnosticsFormatter.parseBatteryLevel(byteArrayOf(0)))
        assertNull(GattDiagnosticsFormatter.parseBatteryLevel(byteArrayOf(0xFF.toByte())))
        assertNull(GattDiagnosticsFormatter.parseBatteryLevel(byteArrayOf()))
        assertNull(GattDiagnosticsFormatter.parseBatteryLevel(byteArrayOf(80, 0)))
    }

    @Test
    fun mapsCommonGattStatusesToHonestMessages() {
        val timeout = GattDiagnosticsFormatter.gattStatusMessage(0x93, "La conexión BLE terminó")
        assertTrue(timeout.contains("0x93"))
        assertTrue(timeout.contains("La conexión BLE terminó"))

        val generic = GattDiagnosticsFormatter.gattStatusMessage(0x01, "La conexión BLE terminó")
        assertTrue(generic.contains("0x1"))
    }
}
