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
    fun identifiesDeviceInformationServiceAndStandardCharacteristics() {
        val dis = UUID.fromString(GattDiagnosticsFormatter.DEVICE_INFORMATION_SERVICE_UUID)
        val manufacturer = UUID.fromString("00002a29-0000-1000-8000-00805f9b34fb")

        assertEquals("Device Information Service", GattDiagnosticsFormatter.serviceName(dis))
        assertEquals("Manufacturer Name", GattDiagnosticsFormatter.characteristicName(manufacturer))
        assertTrue(GattDiagnosticsFormatter.isDeviceInformationService(dis))
        assertTrue(GattDiagnosticsFormatter.isReadableDeviceInformationCharacteristic(manufacturer, 0x02))
        assertFalse(GattDiagnosticsFormatter.isReadableDeviceInformationCharacteristic(manufacturer, 0x10))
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
    fun parsesDeviceInformationUtf8Strings() {
        val model = UUID.fromString("00002a24-0000-1000-8000-00805f9b34fb")
        assertEquals("AUT212", GattDiagnosticsFormatter.parseDeviceInformationValue(model, "AUT212\u0000".toByteArray(Charsets.UTF_8)))
        assertNull(GattDiagnosticsFormatter.parseDeviceInformationValue(model, byteArrayOf()))
    }

    @Test
    fun parsesPnpIdWithoutExposingRawBytes() {
        val pnp = UUID.fromString("00002a50-0000-1000-8000-00805f9b34fb")
        val value = byteArrayOf(0x02, 0x5E, 0x04, 0x01, 0x00, 0x02, 0x00)
        val parsed = GattDiagnosticsFormatter.parseDeviceInformationValue(pnp, value)
        assertTrue(parsed?.contains("USB IF") == true)
        assertTrue(parsed?.contains("0x45E") == true)
    }

    @Test
    fun mapsCommonGattStatusesToHonestMessages() {
        val timeout = GattDiagnosticsFormatter.gattStatusMessage(0x93, "La conexi?n BLE termin?")
        assertTrue(timeout.contains("0x93"))
        assertTrue(timeout.contains("La conexi?n BLE termin?"))

        val generic = GattDiagnosticsFormatter.gattStatusMessage(0x01, "La conexi?n BLE termin?")
        assertTrue(generic.contains("0x1"))
    }
}
