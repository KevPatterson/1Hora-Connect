package com.onehora.connect

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onehora.connect.bluetooth.Aut212BluetoothMonitor

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(typography = Typography()) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Aut212Home()
                }
            }
        }
    }
}

@Composable
private fun Aut212Home() {
    val context = LocalContext.current
    val monitor = remember { Aut212BluetoothMonitor(context.applicationContext) }
    val status by monitor.status.collectAsStateWithLifecycle()
    val permissionInitiallyGranted = hasBluetoothConnectPermission()
    var hasPermission by remember { mutableStateOf(permissionInitiallyGranted) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
    }

    LaunchedEffect(hasPermission) {
        if (hasPermission) monitor.start() else monitor.stop()
    }

    DisposableEffect(monitor) {
        onDispose { monitor.stop() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text(
            text = "1Hora Connect",
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Acompañante Bluetooth para 1HORA-AUT212",
            style = MaterialTheme.typography.bodyLarge
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (status.isConnected) "Conectado" else "Sin conexión",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = status.deviceName ?: "1HORA-AUT212",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = status.message,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Batería del auricular conectado",
                    style = MaterialTheme.typography.labelLarge
                )

                val batteryPercent = status.batteryPercent
                if (batteryPercent != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Nivel recibido por HFP")
                        Text(
                            text = "$batteryPercent%",
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp
                        )
                    }
                    LinearProgressIndicator(
                        progress = batteryPercent / 100f,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Indicador original: " +
                            (status.rawBatteryIndicator?.toString() ?: "—") + "/9",
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    Text(
                        text = "— %",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Aún no se ha recibido un evento de batería. " +
                            "La app no inventa ni reutiliza una lectura anterior.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        if (!hasPermission) {
            Button(
                onClick = {
                    permissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Conceder permiso Bluetooth")
            }
        }

        Text(
            text = "Conecta o desconecta los auriculares desde los ajustes Bluetooth del teléfono. " +
                "La lectura se actualiza cuando Android entrega un nuevo evento HFP. " +
                "Por ahora, la monitorización permanece activa mientras esta pantalla está abierta.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun hasBluetoothConnectPermission(): Boolean {
    val context = LocalContext.current
    return Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.BLUETOOTH_CONNECT
        ) == PackageManager.PERMISSION_GRANTED
}
