package com.lightlauncher.app.ui.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlin.math.abs
import kotlinx.coroutines.delay

/** Car battery voltage as reported by the NWD (K4811) head unit. */
@Composable
fun BatteryWidget(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var volts by remember { mutableStateOf<Float?>(null) }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                // The unit sends volts x 10; 0 means no reading
                val raw = runCatching { intent?.getIntExtra("extra_voltage_value", 0) }.getOrNull() ?: 0
                if (raw != 0) volts = abs(raw) / 10f
            }
        }
        ContextCompat.registerReceiver(
            context, receiver, IntentFilter("com.nwd.action.ACTION_CAN_BATTERY_VOLTAGE"),
            ContextCompat.RECEIVER_EXPORTED
        )
        onDispose { context.unregisterReceiver(receiver) }
    }
    LaunchedEffect(context) {
        while (true) {
            context.sendBroadcast(Intent("com.nwd.action.ACTION_QUERY_CAN_BATTERY_VOLTAGE"))
            delay(10_000)
        }
    }

    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val size = minOf(maxWidth.value / 4.5f, maxHeight.value / 2.2f)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                volts?.let { "%.1f V".format(it) } ?: "-- V",
                color = Color.White, fontSize = size.sp
            )
            Text("Battery", color = Color.White.copy(alpha = 0.6f), fontSize = 14.sp)
        }
    }
}
