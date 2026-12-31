package com.onehora.connect.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

enum class GattInspectionPhase {
    IDLE,
    CONNECTING,
    DISCOVERING,
    READING_BATTERY,
    READING_DEVICE_INFO,
    COMPLETE,
    ERROR,
    CANCELLED
}

data class GattCharacteristicSnapshot(
    val uuid: String,
    val name: String,
    val properties: List<String>
)

data class GattServiceSnapshot(
    val uuid: String,
    val name: String,
    val characteristics: List<GattCharacteristicSnapshot>
)

data class GattBatteryReading(
    val serviceNumber: Int,
    val percent: Int?,
    val detail: String
)

data class GattDeviceInfoReading(
    val serviceNumber: Int,
    val name: String,
    val uuid: String,
    val value: String?,
    val detail: String
)

data class GattInspectionState(
    val phase: GattInspectionPhase = GattInspectionPhase.IDLE,
    val message: String = "Todavía no se han examinado los servicios BLE/GATT.",
    val services: List<GattServiceSnapshot> = emptyList(),
    val batteryReadings: List<GattBatteryReading> = emptyList(),
    val deviceInfoReadings: List<GattDeviceInfoReading> = emptyList(),
    val completedAtMillis: Long? = null
) {
    val isRunning: Boolean
        get() = phase == GattInspectionPhase.CONNECTING ||
            phase == GattInspectionPhase.DISCOVERING ||
            phase == GattInspectionPhase.READING_BATTERY ||
            phase == GattInspectionPhase.READING_DEVICE_INFO
}

/**
 * Inspector BLE/GATT de solo lectura.
 *
 * Utiliza el BluetoothDevice ya identificado por la conexión HFP del AUT212. No realiza
 * escaneo BLE, no solicita ubicación, no escribe características, no habilita notificaciones
 * GATT y no persiste direcciones ni identificadores del dispositivo.
 *
 * Solo intenta leer la característica estándar Battery Level (0x2A19) dentro de
 * Battery Service (0x180F). El resultado se presenta como no asignado a un componente:
 * nunca se etiqueta como izquierdo, derecho o estuche y no se mezcla con la lectura HFP.
 */
class Aut212GattInspector(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val lock = Any()

    private val mutableState = MutableStateFlow(GattInspectionState())
    val state: StateFlow<GattInspectionState> = mutableState.asStateFlow()

    private var generation = 0
    private var activeGatt: BluetoothGatt? = null
    private var timeoutJob: Job? = null
    private var batteryCandidates: List<BatteryCandidate> = emptyList()
    private var batteryReadIndex = 0
    private val batteryResults = mutableListOf<GattBatteryReading>()
    private var deviceInfoCandidates: List<DeviceInfoCandidate> = emptyList()
    private var deviceInfoReadIndex = 0
    private val deviceInfoResults = mutableListOf<GattDeviceInfoReading>()

    private data class BatteryCandidate(
        val serviceNumber: Int,
        val serviceUuid: UUID,
        val characteristicUuid: UUID,
        val instanceId: Int,
        val characteristic: BluetoothGattCharacteristic
    )

    private data class DeviceInfoCandidate(
        val serviceNumber: Int,
        val serviceUuid: UUID,
        val characteristicUuid: UUID,
        val instanceId: Int,
        val characteristic: BluetoothGattCharacteristic
    )

    /**
     * Inicia una conexión GATT temporal con el AUT212 ya conectado por HFP.
     * Devuelve false si no hay dispositivo o Android no permite iniciar la operación.
     */
    @SuppressLint("MissingPermission")
    fun inspect(device: BluetoothDevice?): Boolean {
        if (device == null) {
            mutableState.value = GattInspectionState(
                phase = GattInspectionPhase.ERROR,
                message = "Conecta primero los AUT212 mediante Bluetooth clásico/HFP."
            )
            return false
        }

        val runId: Int
        synchronized(lock) {
            generation++
            runId = generation
            releaseGattLocked()
            batteryCandidates = emptyList()
            batteryReadIndex = 0
            batteryResults.clear()
            deviceInfoCandidates = emptyList()
            deviceInfoReadIndex = 0
            deviceInfoResults.clear()
            mutableState.value = GattInspectionState(
                phase = GattInspectionPhase.CONNECTING,
                message = "Conectando temporalmente al servicio BLE del AUT212…"
            )
        }

        return try {
            val callback = createCallback(runId)
            @Suppress("DEPRECATION")
            val connection = device.connectGatt(
                appContext,
                false,
                callback,
                BluetoothDevice.TRANSPORT_LE
            )
            if (connection == null) {
                fail(runId, "Android no pudo iniciar la conexión GATT.")
                false
            } else {
                synchronized(lock) {
                    // connectGatt puede entregar un callback muy rápido antes de devolver el handle.
                    // Si la ejecución ya terminó, no conservamos una conexión que ya no tiene dueño.
                    if (generation != runId || !mutableState.value.isRunning) {
                        runCatching { connection.close() }
                        return false
                    }
                    activeGatt = connection
                    timeoutJob = scope.launch {
                        delay(CONNECTION_TIMEOUT_MS)
                        if (isCurrent(runId) && mutableState.value.isRunning) {
                            fail(runId, "No hubo respuesta BLE dentro del tiempo de diagnóstico.")
                        }
                    }
                }
                true
            }
        } catch (_: SecurityException) {
            fail(runId, "Android denegó el permiso Bluetooth necesario para inspeccionar GATT.")
            false
        } catch (error: RuntimeException) {
            fail(runId, "No se pudo iniciar la conexión GATT: ${error.message ?: "error del sistema"}.")
            false
        }
    }

    fun cancel() {
        synchronized(lock) {
            generation++
            releaseGattLocked()
            batteryCandidates = emptyList()
            batteryReadIndex = 0
            batteryResults.clear()
            mutableState.value = GattInspectionState(
                phase = GattInspectionPhase.CANCELLED,
                message = "Inspección cancelada. No se conservaron datos del dispositivo."
            )
        }
    }

    fun close() {
        synchronized(lock) {
            generation++
            releaseGattLocked()
        }
        scope.cancel()
    }

    private fun createCallback(runId: Int) = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (!isCurrent(runId)) return
            if (status != BluetoothGatt.GATT_SUCCESS) {
                fail(runId, GattDiagnosticsFormatter.gattStatusMessage(status, "La conexión BLE terminó"))
                return
            }
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    if (
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        ContextCompat.checkSelfPermission(
                            appContext,
                            Manifest.permission.BLUETOOTH_CONNECT
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        fail(runId, "El permiso Dispositivos cercanos dejó de estar disponible durante el diagnóstico.")
                        return
                    }
                    mutableState.value = mutableState.value.copy(
                        phase = GattInspectionPhase.DISCOVERING,
                        message = "Conectado. Enumerando servicios y características GATT…"
                    )
                    val started = runCatching { gatt.discoverServices() }.getOrDefault(false)
                    if (!started) fail(runId, "Android no pudo iniciar el descubrimiento GATT.")
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    if (mutableState.value.isRunning) {
                        fail(runId, "El dispositivo cerró la conexión BLE durante la inspección.")
                    }
                }
            }
        }

        @SuppressLint("MissingPermission")
        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (!isCurrent(runId) || mutableState.value.phase != GattInspectionPhase.DISCOVERING) return
            if (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                ContextCompat.checkSelfPermission(
                    appContext,
                    Manifest.permission.BLUETOOTH_CONNECT
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                fail(runId, "El permiso Dispositivos cercanos fue revocado antes de enumerar los servicios.")
                return
            }
            if (status != BluetoothGatt.GATT_SUCCESS) {
                fail(runId, GattDiagnosticsFormatter.gattStatusMessage(status, "El descubrimiento GATT terminó"))
                return
            }

            val discovered = runCatching { gatt.services.toList() }.getOrDefault(emptyList())
            val snapshots = discovered.map { service ->
                GattServiceSnapshot(
                    uuid = GattDiagnosticsFormatter.uuidLabel(service.uuid),
                    name = GattDiagnosticsFormatter.serviceName(service.uuid),
                    characteristics = service.characteristics.map { characteristic ->
                        GattCharacteristicSnapshot(
                            uuid = GattDiagnosticsFormatter.uuidLabel(characteristic.uuid),
                            name = GattDiagnosticsFormatter.characteristicName(characteristic.uuid),
                            properties = GattDiagnosticsFormatter.propertyLabels(characteristic.properties)
                        )
                    }
                )
            }

            val battery = discovered.flatMapIndexed { serviceIndex, service ->
                if (GattDiagnosticsFormatter.isBatteryService(service.uuid)) {
                    service.characteristics.mapNotNull { characteristic ->
                        val isBatteryLevel = GattDiagnosticsFormatter.isBatteryLevelCharacteristic(characteristic.uuid)
                        val readable = characteristic.properties and BluetoothGattCharacteristic.PROPERTY_READ != 0
                        if (isBatteryLevel && readable) {
                            BatteryCandidate(
                                serviceNumber = serviceIndex + 1,
                                serviceUuid = service.uuid,
                                characteristicUuid = characteristic.uuid,
                                instanceId = service.instanceId,
                                characteristic = characteristic
                            )
                        } else {
                            null
                        }
                    }
                } else {
                    emptyList()
                }
            }

            val deviceInfo = discovered.flatMapIndexed { serviceIndex, service ->
                if (GattDiagnosticsFormatter.isDeviceInformationService(service.uuid)) {
                    service.characteristics.mapNotNull { characteristic ->
                        if (GattDiagnosticsFormatter.isReadableDeviceInformationCharacteristic(
                                characteristic.uuid,
                                characteristic.properties
                            )
                        ) {
                            DeviceInfoCandidate(
                                serviceNumber = serviceIndex + 1,
                                serviceUuid = service.uuid,
                                characteristicUuid = characteristic.uuid,
                                instanceId = service.instanceId,
                                characteristic = characteristic
                            )
                        } else {
                            null
                        }
                    }
                } else {
                    emptyList()
                }
            }

            synchronized(lock) {
                if (generation != runId) return
                batteryCandidates = battery
                batteryReadIndex = 0
                deviceInfoCandidates = deviceInfo
                deviceInfoReadIndex = 0
                val nextPhase = when {
                    battery.isNotEmpty() -> GattInspectionPhase.READING_BATTERY
                    deviceInfo.isNotEmpty() -> GattInspectionPhase.READING_DEVICE_INFO
                    else -> GattInspectionPhase.COMPLETE
                }
                mutableState.value = mutableState.value.copy(
                    phase = nextPhase,
                    message = when {
                        discovered.isEmpty() -> "La conexi?n BLE se abri?, pero no se anunciaron servicios GATT."
                        battery.isNotEmpty() -> "Se encontraron ${discovered.size} servicios. Leyendo Battery Level est?ndar?"
                        deviceInfo.isNotEmpty() -> "Se encontraron ${discovered.size} servicios. Leyendo informaci?n est?ndar del dispositivo?"
                        else -> "Se encontraron ${discovered.size} servicios. No hay caracter?sticas est?ndar de bater?a o informaci?n de dispositivo legibles."
                    },
                    services = snapshots,
                    completedAtMillis = if (nextPhase == GattInspectionPhase.COMPLETE) System.currentTimeMillis() else null
                )
                if (nextPhase == GattInspectionPhase.COMPLETE) finishLocked(runId)
            }
            when {
                battery.isNotEmpty() -> readNextBatteryCandidate(runId, gatt)
                deviceInfo.isNotEmpty() -> readNextDeviceInfoCandidate(runId, gatt)
                else -> Unit
            }
        }

        @Suppress("DEPRECATION")
        @Deprecated("Android 13+ provides the value in the callback")
        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int
        ) {
            val value = runCatching { characteristic.value?.clone() ?: byteArrayOf() }
                .getOrDefault(byteArrayOf())
            handleCharacteristicRead(runId, gatt, characteristic, value, status)
        }

        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
            status: Int
        ) {
            handleCharacteristicRead(runId, gatt, characteristic, value, status)
        }
    }

    @SuppressLint("MissingPermission")
    private fun readNextBatteryCandidate(runId: Int, gatt: BluetoothGatt) {
        if (!isCurrent(runId)) return
        val candidate = synchronized(lock) {
            batteryCandidates.getOrNull(batteryReadIndex)
        }
        if (candidate == null) {
            startDeviceInfoReads(runId, gatt)
            return
        }

        val started = runCatching { gatt.readCharacteristic(candidate.characteristic) }
            .getOrDefault(false)
        if (!started) {
            synchronized(lock) {
                if (generation != runId) return
                batteryResults += GattBatteryReading(
                    serviceNumber = candidate.serviceNumber,
                    percent = null,
                    detail = "Android no pudo iniciar la lectura est?ndar."
                )
                batteryReadIndex++
            }
            readNextBatteryCandidate(runId, gatt)
        }
    }

    @SuppressLint("MissingPermission")
    private fun startDeviceInfoReads(runId: Int, gatt: BluetoothGatt) {
        if (!isCurrent(runId)) return
        val hasDeviceInfo = synchronized(lock) {
            deviceInfoCandidates.isNotEmpty() && deviceInfoReadIndex < deviceInfoCandidates.size
        }
        if (!hasDeviceInfo) {
            synchronized(lock) { finishLocked(runId) }
            return
        }
        synchronized(lock) {
            if (generation != runId) return
            mutableState.value = mutableState.value.copy(
                phase = GattInspectionPhase.READING_DEVICE_INFO,
                message = "Leyendo informaci?n est?ndar del dispositivo?"
            )
        }
        readNextDeviceInfoCandidate(runId, gatt)
    }

    @SuppressLint("MissingPermission")
    private fun readNextDeviceInfoCandidate(runId: Int, gatt: BluetoothGatt) {
        if (!isCurrent(runId)) return
        val candidate = synchronized(lock) {
            deviceInfoCandidates.getOrNull(deviceInfoReadIndex)
        }
        if (candidate == null) {
            synchronized(lock) { finishLocked(runId) }
            return
        }

        val started = runCatching { gatt.readCharacteristic(candidate.characteristic) }
            .getOrDefault(false)
        if (!started) {
            synchronized(lock) {
                if (generation != runId) return
                deviceInfoResults += GattDeviceInfoReading(
                    serviceNumber = candidate.serviceNumber,
                    name = GattDiagnosticsFormatter.characteristicName(candidate.characteristicUuid),
                    uuid = GattDiagnosticsFormatter.uuidLabel(candidate.characteristicUuid),
                    value = null,
                    detail = "Android no pudo iniciar la lectura est?ndar."
                )
                deviceInfoReadIndex++
            }
            readNextDeviceInfoCandidate(runId, gatt)
        }
    }

    private fun handleCharacteristicRead(
        runId: Int,
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
        value: ByteArray,
        status: Int
    ) {
        if (!isCurrent(runId)) return

        val batteryCandidate = synchronized(lock) { batteryCandidates.getOrNull(batteryReadIndex) }
        if (batteryCandidate != null &&
            characteristic.uuid == batteryCandidate.characteristicUuid &&
            characteristic.service.uuid == batteryCandidate.serviceUuid &&
            characteristic.service.instanceId == batteryCandidate.instanceId
        ) {
            synchronized(lock) {
                if (generation != runId) return
                val percent = if (status == BluetoothGatt.GATT_SUCCESS) {
                    GattDiagnosticsFormatter.parseBatteryLevel(value)
                } else {
                    null
                }
                val detail = when {
                    status != BluetoothGatt.GATT_SUCCESS ->
                        "La lectura GATT fue rechazada (estado 0x${status.toString(16).uppercase()})."
                    percent == null ->
                        "El valor recibido no cumple el formato est?ndar Battery Level (0-100)."
                    else ->
                        "Battery Level est?ndar le?do. El componente f?sico no est? identificado."
                }
                batteryResults += GattBatteryReading(batteryCandidate.serviceNumber, percent, detail)
                batteryReadIndex++
            }
            readNextBatteryCandidate(runId, gatt)
            return
        }

        val deviceCandidate = synchronized(lock) { deviceInfoCandidates.getOrNull(deviceInfoReadIndex) }
        if (deviceCandidate != null &&
            characteristic.uuid == deviceCandidate.characteristicUuid &&
            characteristic.service.uuid == deviceCandidate.serviceUuid &&
            characteristic.service.instanceId == deviceCandidate.instanceId
        ) {
            synchronized(lock) {
                if (generation != runId) return
                val parsed = if (status == BluetoothGatt.GATT_SUCCESS) {
                    GattDiagnosticsFormatter.parseDeviceInformationValue(characteristic.uuid, value)
                } else {
                    null
                }
                val detail = when {
                    status != BluetoothGatt.GATT_SUCCESS ->
                        "La lectura GATT fue rechazada (estado 0x${status.toString(16).uppercase()})."
                    parsed == null ->
                        "La caracter?stica respondi?, pero el valor no tuvo un formato legible."
                    else ->
                        "Valor est?ndar le?do correctamente."
                }
                deviceInfoResults += GattDeviceInfoReading(
                    serviceNumber = deviceCandidate.serviceNumber,
                    name = GattDiagnosticsFormatter.characteristicName(characteristic.uuid),
                    uuid = GattDiagnosticsFormatter.uuidLabel(characteristic.uuid),
                    value = parsed,
                    detail = detail
                )
                deviceInfoReadIndex++
            }
            readNextDeviceInfoCandidate(runId, gatt)
        }
    }

    private fun isCurrent(runId: Int): Boolean = synchronized(lock) {
        generation == runId
    }

    private fun fail(runId: Int, message: String) {
        synchronized(lock) {
            if (generation != runId) return
            timeoutJob?.cancel()
            timeoutJob = null
            mutableState.value = mutableState.value.copy(
                phase = GattInspectionPhase.ERROR,
                message = message,
                batteryReadings = batteryResults.toList(),
                deviceInfoReadings = deviceInfoResults.toList(),
                completedAtMillis = System.currentTimeMillis()
            )
            releaseGattLocked()
        }
    }

    private fun finishLocked(runId: Int) {
        if (generation != runId) return
        timeoutJob?.cancel()
        timeoutJob = null
        val readings = batteryResults.toList()
        val deviceInfo = deviceInfoResults.toList()
        val readableBattery = readings.count { it.percent != null }
        val readableInfo = deviceInfo.count { !it.value.isNullOrBlank() }
        val message = when {
            mutableState.value.services.isEmpty() ->
                "La conexi?n GATT no expuso servicios en esta sesi?n."
            readableBattery > 0 && readableInfo > 0 ->
                "Inspecci?n completada. Se ley? Battery Level y $readableInfo dato(s) est?ndar del dispositivo."
            readableBattery > 0 ->
                "Inspecci?n completada. Se ley? Battery Level; no se atribuye a izquierda, derecha o estuche."
            readings.isNotEmpty() && readableInfo > 0 ->
                "Se encontr? Battery Service sin lectura v?lida, pero se ley? informaci?n est?ndar del dispositivo."
            readings.isNotEmpty() ->
                "Se encontr? Battery Service, pero Android no pudo leer Battery Level."
            readableInfo > 0 ->
                "Inspecci?n completada. No se encontr? Battery Level est?ndar, pero se ley? informaci?n est?ndar del dispositivo."
            deviceInfo.isNotEmpty() ->
                "Se encontr? Device Information, pero Android no pudo leer sus valores est?ndar."
            else ->
                "Inspecci?n completada. No se encontraron caracter?sticas est?ndar de bater?a o informaci?n de dispositivo legibles."
        }
        mutableState.value = mutableState.value.copy(
            phase = GattInspectionPhase.COMPLETE,
            message = message,
            batteryReadings = readings,
            deviceInfoReadings = deviceInfo,
            completedAtMillis = System.currentTimeMillis()
        )
        releaseGattLocked()
    }

    @SuppressLint("MissingPermission")
    private fun releaseGattLocked() {
        timeoutJob?.cancel()
        timeoutJob = null
        val connection = activeGatt
        activeGatt = null
        if (connection != null) {
            val canDisconnect =
                Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                    ContextCompat.checkSelfPermission(
                        appContext,
                        Manifest.permission.BLUETOOTH_CONNECT
                    ) == PackageManager.PERMISSION_GRANTED
            if (canDisconnect) {
                runCatching { connection.disconnect() }
            }
            // close() libera el handle local incluso si Android revocó BLUETOOTH_CONNECT.
            runCatching { connection.close() }
        }
    }

    companion object {
        private const val CONNECTION_TIMEOUT_MS = 25_000L
    }
}
