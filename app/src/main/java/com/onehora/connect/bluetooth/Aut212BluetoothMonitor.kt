package com.onehora.connect.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import com.onehora.connect.battery.IphoneAccevBatteryParser
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class Aut212Status(
    val isConnected: Boolean = false,
    val deviceName: String? = null,
    val batteryPercent: Int? = null,
    val rawBatteryIndicator: Int? = null,
    val batteryUpdatedAtMillis: Long? = null,
    val message: String = "Conecta los AUT212 desde los ajustes Bluetooth de Android."
)

/** Eventos puntuales para el recolector de proceso; no dependen de que la UI esté visible. */
sealed interface Aut212Event {
    data class BatteryReading(
        val percent: Int,
        val rawIndicator: Int,
        val timestampMillis: Long
    ) : Aut212Event

    data object DeviceDisconnected : Aut212Event
}

/**
 * Observa un AUT212 ya emparejado y conectado mediante APIs públicas de Bluetooth HFP.
 * Es un singleton de proceso con conteo de clientes (actividad y foreground service) para
 * no duplicar receptores, proxies ni collectors. No escanea BLE, no lee HCI y no envía comandos.
 */
@SuppressLint("MissingPermission")
class Aut212BluetoothMonitor private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val bluetoothManager =
        appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val adapter: BluetoothAdapter?
        get() = bluetoothManager?.adapter

    private val mutableStatus = MutableStateFlow(Aut212Status())
    val status: StateFlow<Aut212Status> = mutableStatus.asStateFlow()

    private val mutableEvents = MutableSharedFlow<Aut212Event>(
        extraBufferCapacity = 32,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val events: SharedFlow<Aut212Event> = mutableEvents.asSharedFlow()

    private var started = false
    private var activeClients = 0
    private var connectionReceiverRegistered = false
    private var vendorReceiverRegistered = false
    private var adapterReceiverRegistered = false
    private var headsetProxy: BluetoothHeadset? = null
    private var connectedAddress: String? = null
    // Referencia efímera al dispositivo ya identificado por HFP; nunca se persiste ni se expone como MAC.
    private var diagnosticsDevice: BluetoothDevice? = null

    private val profileListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
            if (profile != BluetoothProfile.HEADSET) return
            synchronized(this@Aut212BluetoothMonitor) {
                if (!started) {
                    runCatching { adapter?.closeProfileProxy(BluetoothProfile.HEADSET, proxy) }
                    return
                }
                val headset = proxy as? BluetoothHeadset ?: return
                headsetProxy = headset
                val connectedDevice = runCatching {
                    headset.connectedDevices.firstOrNull(::isAut212)
                }.getOrNull()
                if (connectedDevice != null) markConnected(connectedDevice)
            }
        }

        override fun onServiceDisconnected(profile: Int) {
            if (profile != BluetoothProfile.HEADSET) return
            synchronized(this@Aut212BluetoothMonitor) {
                if (!started || headsetProxy == null) return
                val wasConnected = connectedAddress != null
                headsetProxy = null
                connectedAddress = null
                diagnosticsDevice = null
                mutableStatus.value = Aut212Status(message = "Se perdió la conexión con el perfil HFP.")
                if (wasConnected) mutableEvents.tryEmit(Aut212Event.DeviceDisconnected)
            }
        }
    }

    private val adapterReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != BluetoothAdapter.ACTION_STATE_CHANGED) return
            when (intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)) {
                BluetoothAdapter.STATE_ON -> synchronized(this@Aut212BluetoothMonitor) {
                    if (started) connectProfile()
                }
                BluetoothAdapter.STATE_TURNING_OFF,
                BluetoothAdapter.STATE_OFF -> handleAdapterOff()
            }
        }
    }

    private val connectionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED) return
            val device = intent.bluetoothDeviceExtra() ?: return
            if (!isAut212(device)) return

            when (intent.getIntExtra(
                BluetoothProfile.EXTRA_STATE,
                BluetoothProfile.STATE_DISCONNECTED
            )) {
                BluetoothProfile.STATE_CONNECTED -> synchronized(this@Aut212BluetoothMonitor) {
                    if (started) markConnected(device)
                }
                BluetoothProfile.STATE_DISCONNECTED -> synchronized(this@Aut212BluetoothMonitor) {
                    if (started) markDisconnected(device)
                }
            }
        }
    }

    private val vendorEventReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != BluetoothHeadset.ACTION_VENDOR_SPECIFIC_HEADSET_EVENT) return

            val command = intent.getStringExtra(
                BluetoothHeadset.EXTRA_VENDOR_SPECIFIC_HEADSET_EVENT_CMD
            )
            if (command != IphoneAccevBatteryParser.COMMAND) return

            val commandType = intent.getIntExtra(
                BluetoothHeadset.EXTRA_VENDOR_SPECIFIC_HEADSET_EVENT_CMD_TYPE,
                -1
            )
            if (commandType != BluetoothHeadset.AT_CMD_TYPE_SET) return

            val device = intent.bluetoothDeviceExtra() ?: return
            if (!isAut212(device)) return

            // AOSP expone los argumentos HFP como Object[] en los extras del intent.
            // El captador genérico está obsoleto desde API 33, pero no existe uno tipado para Object[].
            @Suppress("DEPRECATION")
            val rawArgs = intent.extras?.get(
                BluetoothHeadset.EXTRA_VENDOR_SPECIFIC_HEADSET_EVENT_ARGS
            )
            val reading = IphoneAccevBatteryParser.parse(rawArgs) ?: return
            val timestamp = System.currentTimeMillis()

            synchronized(this@Aut212BluetoothMonitor) {
                if (!started) return
                connectedAddress = device.address
                diagnosticsDevice = device
                mutableStatus.update {
                    it.copy(
                        isConnected = true,
                        deviceName = safeDeviceName(device) ?: TARGET_DEVICE_NAME,
                        batteryPercent = reading.percent,
                        rawBatteryIndicator = reading.indicatorValue,
                        batteryUpdatedAtMillis = timestamp,
                        message = "Batería recibida mediante HFP."
                    )
                }
                mutableEvents.tryEmit(
                    Aut212Event.BatteryReading(
                        percent = reading.percent,
                        rawIndicator = reading.indicatorValue,
                        timestampMillis = timestamp
                    )
                )
            }
        }
    }

    /**
     * Registra un cliente más. Devuelve true si el cliente quedó contabilizado y debe
     * llamar a [stop] exactamente una vez; false si no se pudo iniciar.
     */
    @Synchronized
    fun start(): Boolean {
        if (started) {
            activeClients++
            return true
        }
        if (!hasConnectPermission()) {
            mutableStatus.value = Aut212Status(
                message = "Falta el permiso Dispositivos cercanos / Bluetooth."
            )
            return false
        }
        val bluetoothAdapter = adapter
        if (bluetoothAdapter == null) {
            mutableStatus.value = Aut212Status(
                message = "Este dispositivo no tiene Bluetooth disponible."
            )
            return false
        }
        return try {
            registerReceivers()
            started = true
            activeClients = 1
            mutableStatus.value = Aut212Status()
            if (runCatching { bluetoothAdapter.isEnabled }.getOrDefault(false)) {
                connectProfile()
            } else {
                mutableStatus.value = Aut212Status(
                    message = "Activa Bluetooth y conecta los AUT212 desde los ajustes del teléfono."
                )
            }
            true
        } catch (error: SecurityException) {
            unregisterReceivers()
            started = false
            activeClients = 0
            mutableStatus.value = Aut212Status(
                message = "Android denegó el acceso al perfil Bluetooth: " +
                    (error.message ?: "permiso no disponible") + "."
            )
            false
        } catch (error: RuntimeException) {
            unregisterReceivers()
            started = false
            activeClients = 0
            mutableStatus.value = Aut212Status(
                message = "No se pudo iniciar la monitorización Bluetooth: " +
                    (error.message ?: "error del sistema") + "."
            )
            false
        }
    }

    @Synchronized
    fun stop() {
        if (activeClients > 0) activeClients--
        if (activeClients > 0) return
        if (!started && !anyReceiverRegistered()) return
        internalStop()
    }

    @Synchronized
    fun isActive(): Boolean = started && activeClients > 0

    /**
     * Devuelve la referencia en memoria del AUT212 ya identificado por HFP para una
     * inspección BLE/GATT solicitada explícitamente. No devuelve ni persiste su dirección.
     */
    @Synchronized
    fun connectedDeviceForDiagnostics(): BluetoothDevice? =
        if (started && connectedAddress != null) diagnosticsDevice else null

    private fun internalStop() {
        started = false
        activeClients = 0
        unregisterReceivers()
        val proxy = headsetProxy
        headsetProxy = null
        if (proxy != null) {
            runCatching { adapter?.closeProfileProxy(BluetoothProfile.HEADSET, proxy) }
        }
        connectedAddress = null
        diagnosticsDevice = null
        mutableStatus.value = Aut212Status(
            message = "Monitorización pausada. Se solicitará una lectura nueva al reanudar."
        )
    }

    private fun connectProfile() {
        val bluetoothAdapter = adapter ?: return
        if (!runCatching { bluetoothAdapter.isEnabled }.getOrDefault(false)) return
        if (headsetProxy != null) return
        val requested = runCatching {
            bluetoothAdapter.getProfileProxy(appContext, profileListener, BluetoothProfile.HEADSET)
        }.getOrDefault(false)
        if (!requested) {
            mutableStatus.update {
                it.copy(message = "Android no permitió abrir el perfil Bluetooth HFP.")
            }
        }
    }

    private fun handleAdapterOff() {
        synchronized(this@Aut212BluetoothMonitor) {
            if (!started) return
            val wasConnected = connectedAddress != null
            val proxy = headsetProxy
            headsetProxy = null
            if (proxy != null) {
                runCatching { adapter?.closeProfileProxy(BluetoothProfile.HEADSET, proxy) }
            }
            connectedAddress = null
            diagnosticsDevice = null
            mutableStatus.value = Aut212Status(
                message = "Bluetooth desactivado. Actívalo para reanudar la lectura HFP."
            )
            if (wasConnected) mutableEvents.tryEmit(Aut212Event.DeviceDisconnected)
        }
    }

    private fun registerReceivers() {
        val adapterFilter = IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED)
        registerProtectedReceiver(adapterReceiver, adapterFilter)
        adapterReceiverRegistered = true

        val connectionFilter = IntentFilter(BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED)
        registerProtectedReceiver(connectionReceiver, connectionFilter)
        connectionReceiverRegistered = true

        /*
         * +IPHONEACCEV es un comando HFP definido por Apple. Android etiqueta el evento
         * con la categoría del company-id de Apple (76), aunque el chipset observado sea Bluetrum.
         */
        val appleCompanyId = 76
        val vendorFilter = IntentFilter(
            BluetoothHeadset.ACTION_VENDOR_SPECIFIC_HEADSET_EVENT
        ).apply {
            addCategory(
                "${BluetoothHeadset.VENDOR_SPECIFIC_HEADSET_EVENT_COMPANY_ID_CATEGORY}.$appleCompanyId"
            )
        }
        registerProtectedReceiver(vendorEventReceiver, vendorFilter)
        vendorReceiverRegistered = true
    }

    private fun unregisterReceivers() {
        if (adapterReceiverRegistered) {
            runCatching { appContext.unregisterReceiver(adapterReceiver) }
            adapterReceiverRegistered = false
        }
        if (connectionReceiverRegistered) {
            runCatching { appContext.unregisterReceiver(connectionReceiver) }
            connectionReceiverRegistered = false
        }
        if (vendorReceiverRegistered) {
            runCatching { appContext.unregisterReceiver(vendorEventReceiver) }
            vendorReceiverRegistered = false
        }
    }

    private fun anyReceiverRegistered(): Boolean =
        adapterReceiverRegistered || connectionReceiverRegistered || vendorReceiverRegistered

    // En Android 13+ se indica el flag de exportación; en versiones anteriores no existe.
    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    private fun registerProtectedReceiver(receiver: BroadcastReceiver, filter: IntentFilter) {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                appContext.registerReceiver(
                    receiver,
                    filter,
                    Manifest.permission.BLUETOOTH_CONNECT,
                    null,
                    Context.RECEIVER_EXPORTED
                )
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                appContext.registerReceiver(
                    receiver,
                    filter,
                    Manifest.permission.BLUETOOTH_CONNECT,
                    null
                )
            }
            else -> {
                @Suppress("DEPRECATION")
                appContext.registerReceiver(receiver, filter)
            }
        }
    }

    private fun hasConnectPermission(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            appContext.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED
    }

    private fun isAut212(device: BluetoothDevice): Boolean =
        safeDeviceName(device).equals(TARGET_DEVICE_NAME, ignoreCase = true)

    private fun safeDeviceName(device: BluetoothDevice): String? =
        runCatching { device.name }.getOrNull()

    private fun markConnected(device: BluetoothDevice) {
        connectedAddress = device.address
        diagnosticsDevice = device
        mutableStatus.update {
            it.copy(
                isConnected = true,
                deviceName = safeDeviceName(device) ?: TARGET_DEVICE_NAME,
                message = if (it.batteryPercent == null) {
                    "AUT212 conectado. Esperando el siguiente informe de batería HFP."
                } else {
                    "AUT212 conectado. Última lectura de batería disponible."
                }
            )
        }
    }

    private fun markDisconnected(device: BluetoothDevice) {
        val matches = connectedAddress == null || connectedAddress == device.address
        if (!matches) return
        val wasConnected = connectedAddress == device.address
        connectedAddress = null
        diagnosticsDevice = null
        mutableStatus.value = Aut212Status(message = "AUT212 desconectado.")
        if (wasConnected) mutableEvents.tryEmit(Aut212Event.DeviceDisconnected)
    }

    private fun Intent.bluetoothDeviceExtra(): BluetoothDevice? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
    }

    companion object {
        const val TARGET_DEVICE_NAME = "1HORA-AUT212"

        @Volatile
        private var instance: Aut212BluetoothMonitor? = null

        fun shared(context: Context): Aut212BluetoothMonitor =
            instance ?: synchronized(this) {
                instance ?: Aut212BluetoothMonitor(context.applicationContext).also { instance = it }
            }
    }
}
