package com.pocketlauncher.ui.components

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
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
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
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
import java.text.DateFormat
import java.util.Date

@Composable
fun ConsoleStatusBar(modifier: Modifier = Modifier) {
    val context = LocalContext.current

    var timeText by remember { mutableStateOf(formatCurrentTime()) }
    var batteryPct by remember { mutableIntStateOf(readBatteryPercent(context)) }
    var isCharging by remember { mutableStateOf(readIsCharging(context)) }
    var isWifiConnected by remember { mutableStateOf(readWifiConnected(context)) }
    var isBluetoothOn by remember { mutableStateOf(readBluetoothEnabled(context)) }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_TIME_TICK,
                    Intent.ACTION_TIME_CHANGED,
                    Intent.ACTION_TIMEZONE_CHANGED -> {
                        timeText = formatCurrentTime()
                        isWifiConnected = readWifiConnected(context)
                        isBluetoothOn = readBluetoothEnabled(context)
                    }
                    Intent.ACTION_BATTERY_CHANGED -> {
                        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                        if (level >= 0) {
                            batteryPct = ((level * 100f) / scale).toInt().coerceIn(0, 100)
                        }
                        isCharging = isIntentCharging(intent)
                    }
                    BluetoothAdapter.ACTION_STATE_CHANGED -> {
                        isBluetoothOn = readBluetoothEnabled(context)
                    }
                    ConnectivityManager.CONNECTIVITY_ACTION -> {
                        isWifiConnected = readWifiConnected(context)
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
            @Suppress("DEPRECATION")
            addAction(ConnectivityManager.CONNECTIVITY_ACTION)
        }
        runCatching {
            ContextCompat.registerReceiver(
                context,
                receiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED
            )
        }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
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
            if (isBluetoothOn) {
                Icon(
                    imageVector = Icons.Rounded.Bluetooth,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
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
