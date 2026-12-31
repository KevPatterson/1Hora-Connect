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

data class GattInspectionState(
    val phase: GattInspectionPhase = GattInspectionPhase.IDLE,
    val message: String = "Todavía no se han examinado los servicios BLE/GATT.",
    val services: List<GattServiceSnapshot> = emptyList(),
    val batteryReadings: List<GattBatteryReading> = emptyList(),
    val completedAtMillis: Long? = null
) {
    val isRunning: Boolean
        get() = phase == GattInspectionPhase.CONNECTING ||
            phase == GattInspectionPhase.DISCOVERING ||
            phase == GattInspectionPhase.READING_BATTERY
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

    private data class BatteryCandidate(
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

            val candidates = discovered.flatMapIndexed { serviceIndex, service ->
                if (service.uuid.toString().equals(
                        GattDiagnosticsFormatter.BATTERY_SERVICE_UUID,
                        ignoreCase = true
                    )
                ) {
                    service.characteristics.mapNotNull { characteristic ->
                        val isBatteryLevel = characteristic.uuid.toString().equals(
                            GattDiagnosticsFormatter.BATTERY_LEVEL_UUID,
                            ignoreCase = true
                        )
                        val readable = characteristic.properties and
                            BluetoothGattCharacteristic.PROPERTY_READ != 0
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

            synchronized(lock) {
                if (generation != runId) return
                batteryCandidates = candidates
                batteryReadIndex = 0
                mutableState.value = mutableState.value.copy(
                    phase = if (candidates.isEmpty()) {
                        GattInspectionPhase.COMPLETE
                    } else {
                        GattInspectionPhase.READING_BATTERY
                    },
                    message = when {
                        discovered.isEmpty() -> "La conexión BLE se abrió, pero no se anunciaron servicios GATT."
                        candidates.isEmpty() -> "Se encontraron ${discovered.size} servicios. No hay una característica Battery Level estándar de solo lectura."
                        else -> "Se encontraron ${discovered.size} servicios. Leyendo únicamente Battery Level estándar…"
                    },
                    services = snapshots,
                    completedAtMillis = if (candidates.isEmpty()) System.currentTimeMillis() else null
                )
                if (candidates.isEmpty()) finishLocked(runId)
            }
            if (candidates.isNotEmpty()) readNextBatteryCandidate(runId, gatt)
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
            synchronized(lock) { finishLocked(runId) }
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
                    detail = "Android no pudo iniciar la lectura estándar."
                )
                batteryReadIndex++
            }
            readNextBatteryCandidate(runId, gatt)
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
        val candidate = synchronized(lock) {
            batteryCandidates.getOrNull(batteryReadIndex)
        } ?: return

        if (characteristic.uuid != candidate.characteristicUuid ||
            characteristic.service.uuid != candidate.serviceUuid ||
            characteristic.service.instanceId != candidate.instanceId
        ) return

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
                    "El valor recibido no cumple el formato estándar Battery Level (0–100)."
                else ->
                    "Battery Level estándar leído. El componente físico no está identificado."
            }
            batteryResults += GattBatteryReading(candidate.serviceNumber, percent, detail)
            batteryReadIndex++
        }
        readNextBatteryCandidate(runId, gatt)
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
        val readable = readings.count { it.percent != null }
        val message = when {
            mutableState.value.services.isEmpty() ->
                "La conexión GATT no expuso servicios en esta sesión."
            readings.isEmpty() ->
                "Inspección completada. No se encontró una lectura estándar de batería."
            readable > 0 ->
                "Inspección completada. Se leyó Battery Level; no se atribuye a izquierda, derecha o estuche."
            else ->
                "Se encontró Battery Service, pero Android no pudo leer Battery Level."
        }
        mutableState.value = mutableState.value.copy(
            phase = GattInspectionPhase.COMPLETE,
            message = message,
            batteryReadings = readings,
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
