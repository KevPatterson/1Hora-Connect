package com.onehora.connect

import android.app.Application
import com.onehora.connect.battery.BatteryRepository
import com.onehora.connect.battery.InterruptionKind
import com.onehora.connect.bluetooth.Aut212BluetoothMonitor
import com.onehora.connect.bluetooth.Aut212Event
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Recolector único de eventos Bluetooth del proceso; evita collectors duplicados en UI y servicio. */
class OneHoraApplication : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        val repository = BatteryRepository.get(this)
        val monitor = Aut212BluetoothMonitor.shared(this)
        appScope.launch {
            monitor.events.collect { event ->
                when (event) {
                    is Aut212Event.BatteryReading ->
                        repository.recordBattery(event.percent, event.timestampMillis)
                    Aut212Event.DeviceDisconnected ->
                        repository.markInterruption(
                            InterruptionKind.DEVICE_DISCONNECTED,
                            System.currentTimeMillis()
                        )
                }
            }
        }
    }
}
