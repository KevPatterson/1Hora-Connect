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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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

/**
 * Observes an already-connected AUT212 through Android's public Bluetooth HFP APIs.
 * No BLE scan, hidden Bluetooth API, raw HCI access, or undocumented headset command is used.
 * Battery events are received while this monitor is running (the current app screen is open).
 */
@SuppressLint("MissingPermission")
class Aut212BluetoothMonitor(context: Context) {
    private val appContext = context.applicationContext
    private val bluetoothManager =
        appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val adapter: BluetoothAdapter?
        get() = bluetoothManager?.adapter

    private val mutableStatus = MutableStateFlow(Aut212Status())
    val status: StateFlow<Aut212Status> = mutableStatus.asStateFlow()

    private var started = false
    private var connectionReceiverRegistered = false
    private var vendorReceiverRegistered = false
    private var headsetProxy: BluetoothHeadset? = null
    private var connectedAddress: String? = null

    private val profileListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
            if (profile != BluetoothProfile.HEADSET) return
            val headset = proxy as? BluetoothHeadset ?: return
            headsetProxy = headset

            val connectedDevice = runCatching {
                headset.connectedDevices.firstOrNull(::isAut212)
            }.getOrNull()
            if (connectedDevice != null) markConnected(connectedDevice)
        }

        override fun onServiceDisconnected(profile: Int) {
            if (profile != BluetoothProfile.HEADSET) return
            headsetProxy = null
            connectedAddress = null
            mutableStatus.value = Aut212Status(
                message = "Se perdió la conexión con el perfil HFP."
            )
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
                BluetoothProfile.STATE_CONNECTED -> markConnected(device)
                BluetoothProfile.STATE_DISCONNECTED -> markDisconnected(device)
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

            // AOSP exposes the HFP arguments as an Object[] in the intent extras.
            val rawArgs = intent.extras?.get(
                BluetoothHeadset.EXTRA_VENDOR_SPECIFIC_HEADSET_EVENT_ARGS
            )
            val reading = IphoneAccevBatteryParser.parse(rawArgs) ?: return

            connectedAddress = device.address
            mutableStatus.update {
                it.copy(
                    isConnected = true,
                    deviceName = safeDeviceName(device) ?: TARGET_DEVICE_NAME,
                    batteryPercent = reading.percent,
                    rawBatteryIndicator = reading.indicatorValue,
                    batteryUpdatedAtMillis = System.currentTimeMillis(),
                    message = "Batería recibida mediante HFP."
                )
            }
        }
    }

    fun start() {
        if (started) return

        if (!hasConnectPermission()) {
            mutableStatus.value = Aut212Status(
                message = "Falta el permiso Dispositivos cercanos / Bluetooth."
            )
            return
        }

        val bluetoothAdapter = adapter
        if (bluetoothAdapter == null || !runCatching { bluetoothAdapter.isEnabled }.getOrDefault(false)) {
            mutableStatus.value = Aut212Status(
                message = "Activa Bluetooth y conecta los AUT212 desde los ajustes del teléfono."
            )
            return
        }

        try {
            registerReceivers()
            started = true
            val requested = bluetoothAdapter.getProfileProxy(
                appContext,
                profileListener,
                BluetoothProfile.HEADSET
            )
            if (!requested) {
                stop()
                mutableStatus.value = Aut212Status(
                    message = "Android no permitió abrir el perfil Bluetooth HFP."
                )
            }
        } catch (error: SecurityException) {
            unregisterReceivers()
            mutableStatus.value = Aut212Status(
                message = "Android denegó el acceso al perfil Bluetooth: " +
                    (error.message ?: "permiso no disponible") + "."
            )
        } catch (error: RuntimeException) {
            unregisterReceivers()
            mutableStatus.value = Aut212Status(
                message = "No se pudo iniciar la monitorización Bluetooth: " +
                    (error.message ?: "error del sistema") + "."
            )
        }
    }

    fun stop() {
        if (!started && !connectionReceiverRegistered && !vendorReceiverRegistered) return
        started = false
        unregisterReceivers()

        headsetProxy?.let { proxy ->
            runCatching { adapter?.closeProfileProxy(BluetoothProfile.HEADSET, proxy) }
        }
        headsetProxy = null
        connectedAddress = null
        mutableStatus.value = Aut212Status(
            message = "Monitorización pausada. Se solicitará una lectura nueva al reanudar."
        )
    }

    private fun registerReceivers() {
        val connectionFilter = IntentFilter(BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED)
        registerProtectedReceiver(connectionReceiver, connectionFilter)
        connectionReceiverRegistered = true

        /*
         * +IPHONEACCEV is an Apple-defined HFP command. Android tags that vendor event
         * with Apple's company-id category (76), although the AUT212 chipset vendor
         * identified in the HCI capture is Bluetrum.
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
        if (connectionReceiverRegistered) {
            runCatching { appContext.unregisterReceiver(connectionReceiver) }
            connectionReceiverRegistered = false
        }
        if (vendorReceiverRegistered) {
            runCatching { appContext.unregisterReceiver(vendorEventReceiver) }
            vendorReceiverRegistered = false
        }
    }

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
        if (connectedAddress != null && connectedAddress != device.address) return
        connectedAddress = null
        mutableStatus.value = Aut212Status(message = "AUT212 desconectado.")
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
    }
}
