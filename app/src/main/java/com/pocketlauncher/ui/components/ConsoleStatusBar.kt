package com.pocketlauncher.ui.components

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.pocketlauncher.data.LauncherSettings
import java.text.DateFormat
import java.util.Date
import kotlin.math.roundToInt

@Composable
fun ConsoleStatusBar(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val prefs by LauncherSettings.prefs.collectAsState()

    var timeText by remember { mutableStateOf(formatCurrentTime()) }
    var batteryPct by remember { mutableIntStateOf(readBatteryPercent(context)) }
    var isCharging by remember { mutableStateOf(readIsCharging(context)) }
    var batteryTempC by remember { mutableFloatStateOf(readBatteryTempC(context)) }
    var isWifiConnected by remember { mutableStateOf(readWifiConnected(context)) }
    var isBluetoothOn by remember { mutableStateOf(readBluetoothEnabled(context)) }
    var btGamepadBatteryPct by remember { mutableStateOf(readConnectedBluetoothGamepadBattery(context)) }
    var isMediaMuted by remember { mutableStateOf(readIsMediaMuted(context)) }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_TIME_TICK,
                    Intent.ACTION_TIME_CHANGED,
                    Intent.ACTION_TIMEZONE_CHANGED -> {
                        timeText = formatCurrentTime()
                        isBluetoothOn = readBluetoothEnabled(context)
                        btGamepadBatteryPct = readConnectedBluetoothGamepadBattery(context)
                        isMediaMuted = readIsMediaMuted(context)
                    }
                    Intent.ACTION_BATTERY_CHANGED -> {
                        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                        if (level >= 0) {
                            batteryPct = ((level * 100f) / scale).toInt().coerceIn(0, 100)
                        }
                        isCharging = isIntentCharging(intent)
                        val rawTemp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1)
                        if (rawTemp > 0) batteryTempC = rawTemp / 10f
                    }
                    BluetoothAdapter.ACTION_STATE_CHANGED,
                    BluetoothDevice.ACTION_ACL_CONNECTED,
                    BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                        isBluetoothOn = readBluetoothEnabled(context)
                        btGamepadBatteryPct = readConnectedBluetoothGamepadBattery(context)
                    }
                    "android.media.VOLUME_CHANGED_ACTION",
                    AudioManager.RINGER_MODE_CHANGED_ACTION -> {
                        isMediaMuted = readIsMediaMuted(context)
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction("android.media.VOLUME_CHANGED_ACTION")
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
        }
        runCatching {
            ContextCompat.registerReceiver(
                context,
                receiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED
            )
        }

        val cm = context.getSystemService(ConnectivityManager::class.java)
        val networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                isWifiConnected = readWifiConnected(context)
            }

            override fun onLost(network: Network) {
                isWifiConnected = readWifiConnected(context)
            }

            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                isWifiConnected = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
            }
        }
        val callbackRegistered = runCatching {
            cm?.registerDefaultNetworkCallback(networkCallback)
            true
        }.getOrDefault(false)

        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
            if (callbackRegistered) {
                runCatching { cm?.unregisterNetworkCallback(networkCallback) }
            }
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = timeText,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
            modifier = Modifier
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.36f))
                .padding(horizontal = 10.dp, vertical = 3.dp)
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.36f))
                .padding(horizontal = 10.dp, vertical = 3.dp)
        ) {
            if (isMediaMuted) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeOff,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.78f),
                    modifier = Modifier.size(14.dp)
                )
            }
            if (btGamepadBatteryPct != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SportsEsports,
                        contentDescription = null,
                        tint = Color(0xFF90CAF9),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "$btGamepadBatteryPct%",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            } else if (isBluetoothOn) {
                Icon(
                    imageVector = Icons.Rounded.Bluetooth,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
            }
            if (prefs.consoleStatusBarShowTemp && batteryTempC > 0f) {
                val tempTint = when {
                    batteryTempC >= 44f -> Color(0xFFEF5350)
                    batteryTempC >= 40f -> Color(0xFFFFB74D)
                    else -> Color.White.copy(alpha = 0.88f)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Thermostat,
                        contentDescription = null,
                        tint = tempTint,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${batteryTempC.roundToInt()}°C",
                        style = MaterialTheme.typography.labelSmall,
                        color = tempTint
                    )
                }
            }
            Icon(
                imageVector = if (isWifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                contentDescription = null,
                tint = if (isWifiConnected) Color.White else Color.White.copy(alpha = 0.45f),
                modifier = Modifier.size(15.dp)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                BatteryStatusIcon(
                    batteryPct = batteryPct,
                    isCharging = isCharging
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "$batteryPct%",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun BatteryStatusIcon(
    batteryPct: Int,
    isCharging: Boolean
) {
    val tint = when {
        isCharging -> Color(0xFF81C784)
        batteryPct <= 15 -> Color(0xFFEF5350)
        else -> Color.White
    }
    Box(
        modifier = Modifier.size(18.dp),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.BatteryFull,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(17.dp)
        )
        if (isCharging) {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                tint = Color(0xFF0C220E),
                modifier = Modifier
                    .size(11.dp)
                    .offset(y = 0.5.dp)
            )
        }
    }
}

private fun isIntentCharging(intent: Intent?): Boolean {
    if (intent == null) return false
    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
    return status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL ||
        plugged != 0
}

private fun formatCurrentTime(): String {
    return DateFormat.getTimeInstance(DateFormat.SHORT).format(Date())
}

private fun readBatteryPercent(context: Context): Int {
    return runCatching {
        val sticky = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = sticky?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = sticky?.getIntExtra(BatteryManager.EXTRA_SCALE, 100)?.coerceAtLeast(1) ?: 100
        if (level >= 0) {
            return@runCatching ((level * 100f) / scale).toInt().coerceIn(0, 100)
        }
        val bm = context.getSystemService(BatteryManager::class.java)
        bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.coerceIn(0, 100) ?: 100
    }.getOrDefault(100)
}

private fun readBatteryTempC(context: Context): Float {
    return runCatching {
        val sticky = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val raw = sticky?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
        if (raw > 0) raw / 10f else 0f
    }.getOrDefault(0f)
}

private fun readIsCharging(context: Context): Boolean {
    return runCatching {
        val sticky = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        if (isIntentCharging(sticky)) return@runCatching true
        val bm = context.getSystemService(BatteryManager::class.java)
        bm?.isCharging ?: false
    }.getOrDefault(false)
}

private fun readWifiConnected(context: Context): Boolean {
    return runCatching {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }.getOrDefault(false)
}

private fun readBluetoothEnabled(context: Context): Boolean {
    return runCatching {
        val bm = context.getSystemService(BluetoothManager::class.java)
        bm?.adapter?.isEnabled == true
    }.getOrDefault(false)
}

private fun readIsMediaMuted(context: Context): Boolean {
    return runCatching {
        val am = context.getSystemService(AudioManager::class.java) ?: return false
        am.getStreamVolume(AudioManager.STREAM_MUSIC) == 0
    }.getOrDefault(false)
}

/**
 * Best-effort read of a connected Bluetooth controller's battery level (0..100),
 * safely returning null when Bluetooth permission isn't granted or no controller is connected.
 */
@Suppress("MissingPermission")
private fun readConnectedBluetoothGamepadBattery(context: Context): Int? {
    return runCatching {
        val bm = context.getSystemService(BluetoothManager::class.java) ?: return null
        val adapter = bm.adapter ?: return null
        if (!adapter.isEnabled) return null
        val bonded = adapter.bondedDevices ?: return null
        val isConnectedMethod = BluetoothDevice::class.java.getMethod("isConnected")
        val getBatteryMethod = BluetoothDevice::class.java.getMethod("getBatteryLevel")
        for (device in bonded) {
            val connected = (isConnectedMethod.invoke(device) as? Boolean) == true
            if (!connected) continue
            val majorClass = device.bluetoothClass?.majorDeviceClass ?: continue
            if (majorClass != BluetoothClass.Device.Major.PERIPHERAL) continue
            val level = (getBatteryMethod.invoke(device) as? Int) ?: -1
            if (level in 0..100) return@runCatching level
        }
        null
    }.getOrNull()
}
