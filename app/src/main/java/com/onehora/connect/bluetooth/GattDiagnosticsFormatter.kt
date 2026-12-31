package com.onehora.connect.bluetooth

import java.util.Locale
import java.util.UUID

/**
 * Helpers puros para presentar y validar datos GATT sin asignar capacidades que el hardware
 * no haya demostrado. Solo se interpreta el Battery Service estándar.
 */
object GattDiagnosticsFormatter {
    const val BATTERY_SERVICE_UUID = "0000180f-0000-1000-8000-00805f9b34fb"
    const val BATTERY_LEVEL_UUID = "00002a19-0000-1000-8000-00805f9b34fb"
    const val DEVICE_INFORMATION_SERVICE_UUID = "0000180a-0000-1000-8000-00805f9b34fb"

    private val DEVICE_INFO_CHARACTERISTICS: Set<String> = setOf(
        "00002a29-0000-1000-8000-00805f9b34fb", // Manufacturer Name
        "00002a24-0000-1000-8000-00805f9b34fb", // Model Number
        "00002a25-0000-1000-8000-00805f9b34fb", // Serial Number
        "00002a26-0000-1000-8000-00805f9b34fb", // Firmware Revision
        "00002a27-0000-1000-8000-00805f9b34fb", // Hardware Revision
        "00002a28-0000-1000-8000-00805f9b34fb", // Software Revision
        "00002a50-0000-1000-8000-00805f9b34fb"  // PnP ID
    )

    private const val PROPERTY_BROADCAST = 0x01
    private const val PROPERTY_READ = 0x02
    private const val PROPERTY_WRITE_NO_RESPONSE = 0x04
    private const val PROPERTY_WRITE = 0x08
    private const val PROPERTY_NOTIFY = 0x10
    private const val PROPERTY_INDICATE = 0x20
    private const val PROPERTY_SIGNED_WRITE = 0x40
    private const val PROPERTY_EXTENDED = 0x80

    fun uuidLabel(uuid: UUID): String {
        val value = uuid.toString().lowercase(Locale.ROOT)
        val baseSuffix = "-0000-1000-8000-00805f9b34fb"
        return if (value.startsWith("0000") && value.endsWith(baseSuffix)) {
            "0x${value.substring(4, 8).uppercase(Locale.ROOT)}"
        } else {
            value.uppercase(Locale.ROOT)
        }
    }

    fun serviceName(uuid: UUID): String = when (uuidLabel(uuid)) {
        "0x180F" -> "Battery Service"
        "0x180A" -> "Device Information Service"
        "0x1800" -> "Generic Access"
        "0x1801" -> "Generic Attribute"
        "0x184E" -> "Audio Stream Control Service"
        "0x184F" -> "Broadcast Audio Scan Service"
        else -> "Servicio no clasificado"
    }

    fun characteristicName(uuid: UUID): String = when (uuidLabel(uuid)) {
        "0x2A19" -> "Battery Level"
        "0x2A29" -> "Manufacturer Name"
        "0x2A24" -> "Model Number"
        "0x2A25" -> "Serial Number"
        "0x2A26" -> "Firmware Revision"
        "0x2A27" -> "Hardware Revision"
        "0x2A28" -> "Software Revision"
        "0x2A50" -> "PnP ID"
        else -> "Característica"
    }

    fun isBatteryService(uuid: UUID): Boolean =
        uuid.toString().equals(BATTERY_SERVICE_UUID, ignoreCase = true)

    fun isBatteryLevelCharacteristic(uuid: UUID): Boolean =
        uuid.toString().equals(BATTERY_LEVEL_UUID, ignoreCase = true)

    fun isDeviceInformationService(uuid: UUID): Boolean =
        uuid.toString().equals(DEVICE_INFORMATION_SERVICE_UUID, ignoreCase = true)

    fun isReadableDeviceInformationCharacteristic(uuid: UUID, properties: Int): Boolean {
        val normalized = uuid.toString().lowercase(Locale.ROOT)
        val readable = properties and PROPERTY_READ != 0
        return readable && normalized in DEVICE_INFO_CHARACTERISTICS
    }

    fun propertyLabels(properties: Int): List<String> = buildList {
        if (properties and PROPERTY_READ != 0) add("LECTURA")
        if (properties and PROPERTY_WRITE != 0) add("ESCRITURA")
        if (properties and PROPERTY_WRITE_NO_RESPONSE != 0) add("ESCRITURA SIN RESPUESTA")
        if (properties and PROPERTY_NOTIFY != 0) add("NOTIFY")
        if (properties and PROPERTY_INDICATE != 0) add("INDICATE")
        if (properties and PROPERTY_BROADCAST != 0) add("BROADCAST")
        if (properties and PROPERTY_SIGNED_WRITE != 0) add("ESCRITURA FIRMADA")
        if (properties and PROPERTY_EXTENDED != 0) add("PROPIEDADES EXTENDIDAS")
        if (isEmpty()) add("SIN PROPIEDADES")
    }

    /** Battery Level es un entero unsigned de 8 bits en el rango estándar 0–100. */
    /** Battery Level es un entero unsigned de 8 bits en el rango estándar 0-100. */
    fun parseBatteryLevel(value: ByteArray): Int? {
        if (value.size != 1) return null
        val raw = value[0].toInt() and 0xFF
        return raw.takeIf { it in 0..100 }
    }

    /**
     * Interpreta valores estándar de Device Information (strings UTF-8). Para PnP ID (0x2A50)
     * devuelve un resumen legible sin exponer identificadores únicos.
     */
    fun parseDeviceInformationValue(uuid: UUID, value: ByteArray): String? {
        if (value.isEmpty()) return null
        val normalized = uuid.toString().lowercase(Locale.ROOT)
        return if (normalized == "00002a50-0000-1000-8000-00805f9b34fb") {
            parsePnpId(value)
        } else {
            parseUtf8String(value)
        }
    }

    private fun parseUtf8String(value: ByteArray): String? {
        val raw = runCatching { String(value, Charsets.UTF_8) }.getOrNull() ?: return null
        val cleaned = raw.trim('\u0000', ' ', '\t', '\r', '\n')
            .replace(Regex("[\\p{C}&&[^\n\t]]"), "")
            .trim()
        if (cleaned.isBlank()) return null
        return cleaned.take(MAX_DEVICE_INFO_LENGTH)
    }

    private fun parsePnpId(value: ByteArray): String? {
        // PnP ID: Vendor ID Source (1) + Vendor ID (2 LE) + Product ID (2 LE) + Product Version (2 LE)
        if (value.size < 7) return null
        val source = value[0].toInt() and 0xFF
        val vendor = ((value[2].toInt() and 0xFF) shl 8) or (value[1].toInt() and 0xFF)
        val product = ((value[4].toInt() and 0xFF) shl 8) or (value[3].toInt() and 0xFF)
        val version = ((value[6].toInt() and 0xFF) shl 8) or (value[5].toInt() and 0xFF)
        val sourceLabel = when (source) {
            1 -> "Bluetooth SIG"
            2 -> "USB IF"
            else -> "fuente $source"
        }
        return "$sourceLabel; vendor 0x${vendor.toString(16).uppercase(Locale.ROOT)}; product 0x${product.toString(16).uppercase(Locale.ROOT)}; ver 0x${version.toString(16).uppercase(Locale.ROOT)}"
    }

    private const val MAX_DEVICE_INFO_LENGTH = 64

    /**
     * Traduce códigos de estado GATT comunes a un mensaje honesto. No infiere la causa raíz;
     * solo describe el resultado observado.
     */
    fun gattStatusMessage(status: Int, context: String): String {
        val hex = "0x${status.toString(16).uppercase(Locale.ROOT)}"
        val detail = when (status) {
            0x08 -> "tiempo de espera agotado"
            0x13 -> "dispositivo terminado por el host remoto"
            0x16 -> "conexión terminada por el host local"
            0x22 -> "desconectado por el host local"
            0x85 -> "error GATT (0x85), frecuente cuando el dispositivo no acepta GATT BLE"
            0x93 -> "tiempo de espera o conexión GATT no disponible (0x93)"
            else -> "código $hex"
        }
        return "$context: $detail."
    }
}
