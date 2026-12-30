package com.lightlauncher.app.ui.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lightlauncher.app.ui.theme.LocalAccent
import com.lightlauncher.app.ui.theme.Radii
import com.lightlauncher.app.ui.theme.TextMuted
import com.lightlauncher.app.util.hasWifiPermissions
import com.lightlauncher.app.util.isLocationEnabled
import com.lightlauncher.app.util.openLocationSettings
import com.lightlauncher.app.util.openWifiSettings
import com.lightlauncher.app.util.requiredWifiPermissions
import kotlin.math.min

private data class WifiStatus(
    val enabled: Boolean,
    val connected: Boolean,
    val ssid: String?,
    val signalBars: Int,
    val band: String?,
    val linkSpeedMbps: Int,
    val permissionGranted: Boolean,
    val locationEnabled: Boolean
)

private fun cleanSsid(raw: String?): String? {
    val value = raw?.trim()?.removeSurrounding("\"")?.trim().orEmpty()
    if (value.isEmpty() || value == "<unknown ssid>" || value.equals("0x", ignoreCase = true)) {
        return null
    }
    return value
}

private fun signalBars(rssi: Int): Int = when {
    rssi >= -55 -> 4
    rssi >= -67 -> 3
    rssi >= -78 -> 2
    rssi >= -90 -> 1
    else -> if (rssi != Int.MIN_VALUE) 1 else 0
}

private fun frequencyBand(freq: Int): String? = when {
    freq <= 0 -> null
    freq >= 5925 -> "6 GHz"
    freq >= 4900 -> "5 GHz"
    freq >= 2400 -> "2.4 GHz"
    else -> null
}

private fun readWifiStatus(context: Context): WifiStatus {
    val appContext = context.applicationContext
    val permissionGranted = hasWifiPermissions(appContext)
    val locationEnabled = isLocationEnabled(appContext)
    val wm = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    if (wm == null) {
        return WifiStatus(false, false, null, 0, null, 0, permissionGranted, locationEnabled)
    }

    val enabled = runCatching { wm.isWifiEnabled }.getOrDefault(false)
    if (!enabled) {
        return WifiStatus(false, false, null, 0, null, 0, permissionGranted, locationEnabled)
    }

    val info = runCatching { wm.connectionInfo }.getOrNull()
    val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    val caps = runCatching { cm?.getNetworkCapabilities(cm?.activeNetwork) }.getOrNull()
    // connectionInfo keeps the last network id after a drop, so ask for live networks.
    // allNetworks also covers Wi-Fi that isn't the default route (e.g. SIM data is).
    @Suppress("DEPRECATION")
    val connected = runCatching {
        cm?.allNetworks?.any {
            cm.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        }
    }.getOrNull() == true
    if (!connected) {
        return WifiStatus(true, false, null, 0, null, 0, permissionGranted, locationEnabled)
    }

    val capSsid = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        runCatching { (caps?.transportInfo as? WifiInfo)?.ssid }.getOrNull()
    } else null
    val rssi = info?.rssi ?: Int.MIN_VALUE
    return WifiStatus(
        enabled = true,
        connected = true,
        ssid = cleanSsid(info?.ssid) ?: cleanSsid(capSsid),
        signalBars = signalBars(rssi),
        band = info?.frequency?.let(::frequencyBand),
        linkSpeedMbps = info?.linkSpeed?.coerceAtLeast(0) ?: 0,
        permissionGranted = permissionGranted,
        locationEnabled = locationEnabled
    )
}

private fun statusTitle(status: WifiStatus): String = when {
    !status.enabled -> "Wi-Fi off"
    !status.connected -> "Not connected"
    else -> status.ssid ?: "Wi-Fi connected"
}

private fun statusDetail(status: WifiStatus): String {
    if (!status.enabled || !status.connected) return "Tap to open Wi-Fi settings"
    return buildList {
        if (status.ssid != null) add("Connected")
        status.band?.let(::add)
        if (status.linkSpeedMbps > 0) add("${status.linkSpeedMbps} Mbps")
    }.joinToString("  ·  ").ifEmpty { "Tap to open Wi-Fi settings" }
}

@Composable
fun WifiWidget(
    modifier: Modifier = Modifier,
    isEditing: Boolean = false
) {
    val context = LocalContext.current
    val accent = LocalAccent.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var status by remember { mutableStateOf(readWifiStatus(context)) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        status = readWifiStatus(context)
    }

    DisposableEffect(context, lifecycleOwner) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                status = readWifiStatus(context)
            }
        }
        val filter = IntentFilter().apply {
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            addAction(WifiManager.NETWORK_STATE_CHANGED_ACTION)
            addAction(WifiManager.RSSI_CHANGED_ACTION)
        }
        ContextCompat.registerReceiver(
            context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED
        )
        // Broadcasts can arrive before the network is gone, so also watch the network itself
        val cm = context.applicationContext
            .getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val mainThread = android.os.Handler(android.os.Looper.getMainLooper())
        val networkCallback = object : ConnectivityManager.NetworkCallback() {
            private fun refresh() {
                mainThread.postDelayed({ status = readWifiStatus(context) }, 300)
            }
            override fun onAvailable(network: android.net.Network) = refresh()
            override fun onLost(network: android.net.Network) = refresh()
        }
        runCatching {
            cm?.registerNetworkCallback(
                android.net.NetworkRequest.Builder()
                    .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                    .build(),
                networkCallback
            )
        }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) status = readWifiStatus(context)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
            runCatching { cm?.unregisterNetworkCallback(networkCallback) }
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clickable(enabled = !isEditing) {
                when {
                    status.enabled && status.connected && status.ssid == null &&
                            !status.permissionGranted ->
                        permissionLauncher.launch(requiredWifiPermissions())
                    status.permissionGranted && !status.locationEnabled ->
                        openLocationSettings(context)
                    else -> openWifiSettings(context)
                }
            }
    ) {
        val compact = maxWidth < 150.dp || maxHeight < 100.dp
        if (compact) {
            CompactWifi(status, accent)
        } else {
            val scale = min(maxWidth.value / 240f, maxHeight.value / 110f)
                .coerceIn(0.85f, 1.5f)
            WideWifi(status, accent, scale)
        }
    }
}

@Composable
private fun WideWifi(status: WifiStatus, accent: Color, scale: Float) {
    val connected = status.connected
    val iconColor = if (connected) accent else Color.White.copy(alpha = 0.5f)
    val iconBox = (44f * scale).dp
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = (18f * scale).dp, vertical = (12f * scale).dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy((14f * scale).dp)
    ) {
        Box(
            modifier = Modifier
                .size(iconBox)
                .clip(RoundedCornerShape((15f * scale).dp))
                .background(iconColor.copy(alpha = if (connected) 0.16f else 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (status.enabled) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size((25f * scale).dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = statusTitle(status),
                color = if (status.enabled) Color.White else Color.White.copy(alpha = 0.62f),
                fontSize = (19f * scale).sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height((3f * scale).dp))
            Text(
                text = statusDetail(status),
                color = Color.White.copy(alpha = 0.62f),
                fontSize = (13f * scale).sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (status.connected) {
            SignalBars(
                level = status.signalBars,
                color = accent,
                modifier = Modifier
                    .width((24f * scale).dp)
                    .height((18f * scale).dp)
            )
        }
    }
}

@Composable
private fun CompactWifi(status: WifiStatus, accent: Color) {
    val connected = status.connected
    val iconColor = if (connected) accent else Color.White.copy(alpha = 0.5f)
    val title = when {
        !status.enabled -> "Wi-Fi off"
        !status.connected -> "Not connected"
        else -> status.ssid ?: "Wi-Fi connected"
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = title,
            color = if (status.enabled) Color.White else Color.White.copy(alpha = 0.58f),
            fontSize = 12.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (status.enabled) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(15.dp)
            )
            if (status.connected) {
                SignalBars(
                    level = status.signalBars,
                    color = accent,
                    modifier = Modifier.width(24.dp).height(12.dp)
                )
            }
        }
    }
}

@Composable
private fun SignalBars(level: Int, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val bars = 4
        val gap = size.width * 0.14f
        val barWidth = (size.width - gap * (bars - 1)) / bars
        for (i in 0 until bars) {
            val frac = (i + 1) / bars.toFloat()
            val barHeight = size.height * (0.35f + 0.65f * frac)
            drawRoundRect(
                color = if (i < level) color else color.copy(alpha = 0.22f),
                topLeft = Offset(i * (barWidth + gap), size.height - barHeight),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
fun WifiOptions() {
    val context = LocalContext.current
    val accent = LocalAccent.current
    var granted by remember { mutableStateOf(hasWifiPermissions(context)) }
    var locationEnabled by remember { mutableStateOf(isLocationEnabled(context)) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        granted = hasWifiPermissions(context)
        locationEnabled = isLocationEnabled(context)
    }

    Text(
        text = "Network name",
        style = MaterialTheme.typography.labelLarge,
        color = TextMuted
    )
    Spacer(Modifier.height(6.dp))
    Text(
        text = if (granted) {
            "Location access allowed"
        } else {
            "Allow location access to show the connected network name"
        },
        color = if (granted) Color.White.copy(alpha = 0.92f) else TextMuted,
        fontSize = 14.sp
    )
    if (granted && !locationEnabled) {
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Turn on location services to show the network name.",
            color = TextMuted,
            fontSize = 12.sp
        )
    }
    Spacer(Modifier.height(14.dp))
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!granted) {
            Button(
                onClick = { launcher.launch(requiredWifiPermissions()) },
                shape = RoundedCornerShape(Radii.Small),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent.copy(alpha = 0.18f),
                    contentColor = accent
                ),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    horizontal = 14.dp,
                    vertical = 10.dp
                )
            ) {
                Icon(
                    Icons.Rounded.Wifi,
                    null,
                    tint = accent,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Allow access", fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
        }
        TextButton(onClick = {
            if (granted && !locationEnabled) openLocationSettings(context)
            else openWifiSettings(context)
        }) {
            Text(
                text = if (granted && !locationEnabled) "Location settings" else "Wi-Fi settings",
                color = if (granted) accent else TextMuted,
                fontSize = 13.sp
            )
        }
    }
}