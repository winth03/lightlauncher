package com.lightlauncher.app.ui.screen

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.lightlauncher.app.ui.theme.CardSurface
import com.lightlauncher.app.ui.theme.TextMuted
import com.lightlauncher.app.util.hasWifiPermissions
import com.lightlauncher.app.util.isLocationEnabled
import com.lightlauncher.app.util.openLocationSettings
import com.lightlauncher.app.util.requiredWifiPermissions

@Composable
fun OnboardingScreen(
    accent: Color,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var currentStep by rememberSaveable { mutableStateOf(0) }
    var mediaGranted by remember { mutableStateOf(false) }
    var wifiPermissionGranted by remember { mutableStateOf(false) }
    var locationEnabled by remember { mutableStateOf(false) }
    val wifiGranted = wifiPermissionGranted && locationEnabled

    val checkPermissions = {
        val enabledListeners = Settings.Secure.getString(
            context.contentResolver, "enabled_notification_listeners"
        )
        mediaGranted = enabledListeners != null && enabledListeners.contains(context.packageName)
        wifiPermissionGranted = hasWifiPermissions(context)
        locationEnabled = isLocationEnabled(context)
    }

    val wifiPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { checkPermissions() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) checkPermissions()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) { checkPermissions() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF05070A))
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(0.4f)
                    .fillMaxHeight()
                    .background(Color(0xFF0D1013))
                    .padding(32.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.Icon(
                        imageVector = Icons.Default.DirectionsCar,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "LIGHTLAUNCHER",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        letterSpacing = 2.sp,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "One home page. Purpose-built widgets. Built for the dashboard.",
                        color = TextMuted,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    StepItem(0, "Introduction", currentStep)
                    StepItem(1, "Media & Radio", currentStep)
                    StepItem(2, "Wi-Fi Access", currentStep)
                    StepItem(3, "Ready to Go", currentStep)
                }

                Text(
                    text = "v0.0.5",
                    color = Color(0xFF3A4149),
                    fontSize = 9.sp,
                    letterSpacing = 1.sp
                )
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(Color(0xFF1A2026))
            )

            Column(
                modifier = Modifier
                    .weight(0.6f)
                    .fillMaxHeight()
                    .padding(48.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    AnimatedContent(
                        targetState = currentStep,
                        transitionSpec = {
                            androidx.compose.animation.EnterTransition.None togetherWith
                                    androidx.compose.animation.ExitTransition.None
                        },
                        label = "step_transition"
                    ) { step ->
                        when (step) {
                            0 -> IntroStep(accent)
                            1 -> MediaStep(accent, mediaGranted, onGrant = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                    )
                                }
                            })
                            2 -> WifiStep(
                                accent = accent,
                                permissionGranted = wifiPermissionGranted,
                                locationEnabled = locationEnabled,
                                onGrant = { wifiPermissionLauncher.launch(requiredWifiPermissions()) },
                                onOpenLocation = { openLocationSettings(context) }
                            )
                            3 -> FinalStep(accent, onSetDefault = {
                                runCatching {
                                    context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
                                }
                            })
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (currentStep > 0) {
                        TextButton(
                            onClick = { currentStep-- },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(44.dp)
                        ) {
                            androidx.compose.material3.Icon(
                                Icons.Default.ArrowBack,
                                null,
                                tint = TextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("BACK", color = TextMuted, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }

                    val isPrimary = when (currentStep) {
                        1 -> mediaGranted
                        2 -> wifiGranted
                        else -> true
                    }
                    val nextButtonLabel = when (currentStep) {
                        0 -> "GET STARTED"
                        1 -> if (mediaGranted) "CONTINUE" else "SKIP FOR NOW"
                        2 -> if (wifiGranted) "CONTINUE" else "SKIP FOR NOW"
                        3 -> "FINISH SETUP"
                        else -> "CONTINUE"
                    }
                    val nextButtonIcon = if (currentStep == 3) Icons.Default.Check else Icons.Default.ArrowForward

                    if (isPrimary) {
                        Button(
                            onClick = {
                                if (currentStep < 3) currentStep++ else onComplete()
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            modifier = Modifier.height(44.dp)
                        ) {
                            Text(
                                nextButtonLabel,
                                color = Color.Black,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                fontSize = 12.sp
                            )
                            Spacer(Modifier.width(8.dp))
                            androidx.compose.material3.Icon(
                                nextButtonIcon,
                                null,
                                tint = Color.Black,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = { currentStep++ },
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            modifier = Modifier.height(44.dp)
                        ) {
                            Text(
                                nextButtonLabel,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                fontSize = 12.sp
                            )
                            Spacer(Modifier.width(8.dp))
                            androidx.compose.material3.Icon(
                                nextButtonIcon,
                                null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepItem(stepIndex: Int, title: String, currentStep: Int) {
    val active = stepIndex == currentStep
    val completed = stepIndex < currentStep
    val tint = when {
        active -> Color.White
        completed -> Color(0xFF44AA44)
        else -> Color(0xFF333333)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(tint.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(tint)
            )
        }
        Text(
            text = title,
            fontSize = 11.sp,
            color = if (active) Color.White else TextMuted,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
            letterSpacing = 0.5.sp
        )
    }
}

@Composable
private fun IntroStep(accent: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = "WELCOME TO LIGHTLAUNCHER",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = accent,
            letterSpacing = 2.sp,
            fontSize = 20.sp
        )
        Text(
            text = "A clean landscape dashboard for your car's screen: one home page, a fixed bottom bar, and a 6×4 grid you can edit directly.",
            color = Color(0xFFAAAAAA),
            fontSize = 13.sp,
            lineHeight = 20.sp
        )

        Spacer(Modifier.height(8.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BulletItem(
                Icons.Default.AccessTime,
                "Six Focused Widgets",
                "Clock, Now Playing, Gate remote, Battery voltage, Wi-Fi and Shortcuts."
            )
            BulletItem(
                Icons.Default.Radio,
                "Media & Radio Mirroring",
                "Control local or streaming players through their media session. Assign a radio app to mirror its frequency and station with seek controls."
            )
            BulletItem(
                Icons.Default.GridView,
                "Edit Your Home Directly",
                "Long-press the home page to enter edit mode: drag and resize widgets, add or remove cards, pick a wallpaper, and add shortcuts to the bottom bar."
            )
            BulletItem(
                Icons.Default.MusicNote,
                "Self-Contained",
                "No vendor head-unit hooks are required. The media, clock and layout features run on-device; the optional Gate widget talks directly to the Tuya cloud."
            )
        }
    }
}

@Composable
private fun MediaStep(accent: Color, isGranted: Boolean, onGrant: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = "MEDIA & RADIO",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = accent,
            letterSpacing = 2.sp,
            fontSize = 20.sp
        )
        Text(
            text = "LightLauncher listens to active media sessions to show track info, album art, and playback controls on the Now Playing card. Notification access also lets it mirror a radio app's station and frequency.",
            color = Color(0xFFAAAAAA),
            fontSize = 13.sp,
            lineHeight = 20.sp
        )

        Spacer(Modifier.height(16.dp))

        PermissionStatusCard(
            granted = isGranted,
            titleGranted = "Notification Access Granted",
            titleDenied = "Notification Access Required",
            subtitleGranted = "Now Playing and radio mirroring are connected.",
            subtitleDenied = "Now Playing and radio mirroring will stay inactive."
        )

        if (!isGranted) {
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onGrant,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                modifier = Modifier.height(44.dp)
            ) {
                androidx.compose.material3.Icon(
                    Icons.Default.VolumeUp, null, tint = Color.Black, modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "ENABLE MEDIA LISTENER",
                    color = Color.Black,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun WifiStep(
    accent: Color,
    permissionGranted: Boolean,
    locationEnabled: Boolean,
    onGrant: () -> Unit,
    onOpenLocation: () -> Unit
) {
    val granted = permissionGranted && locationEnabled
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = "WI-FI ACCESS",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = accent,
            letterSpacing = 2.sp,
            fontSize = 20.sp
        )
        Text(
            text = "The Wi-Fi widget shows the connected network name and signal strength. Android requires location access to read the network name; it is not used to track your location.",
            color = Color(0xFFAAAAAA),
            fontSize = 13.sp,
            lineHeight = 20.sp
        )

        Spacer(Modifier.height(8.dp))

        PermissionStatusCard(
            granted = granted,
            titleGranted = "Location Access Granted",
            titleDenied = "Location Access Needed",
            subtitleGranted = "Wi-Fi network names will appear on the widget.",
            subtitleDenied = if (permissionGranted && !locationEnabled) {
                "Location services are off. Turn them on to show the Wi-Fi SSID."
            } else {
                "Used only to read the connected Wi-Fi network name."
            }
        )

        if (!granted) {
            Spacer(Modifier.height(8.dp))
            if (!permissionGranted) {
                Button(
                    onClick = onGrant,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    modifier = Modifier.height(44.dp)
                ) {
                    androidx.compose.material3.Icon(
                        Icons.Default.Wifi, null, tint = Color.Black, modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "ENABLE LOCATION ACCESS",
                        color = Color.Black,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        fontSize = 12.sp
                    )
                }
            } else {
                Button(
                    onClick = onOpenLocation,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    modifier = Modifier.height(44.dp)
                ) {
                    androidx.compose.material3.Icon(
                        Icons.Default.Wifi, null, tint = Color.Black, modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "TURN ON LOCATION",
                        color = Color.Black,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionStatusCard(
    granted: Boolean,
    titleGranted: String,
    titleDenied: String,
    subtitleGranted: String,
    subtitleDenied: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (granted) Color(0xFF102418) else Color(0xFF241216))
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            androidx.compose.material3.Icon(
                imageVector = if (granted) Icons.Default.CheckCircle else Icons.Default.Cancel,
                contentDescription = null,
                tint = if (granted) Color(0xFF44AA44) else Color(0xFFDD5555),
                modifier = Modifier.size(24.dp)
            )
            Column {
                Text(
                    text = if (granted) titleGranted else titleDenied,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (granted) subtitleGranted else subtitleDenied,
                    color = Color(0xFF999999),
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun FinalStep(accent: Color, onSetDefault: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = "READY FOR THE ROAD",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = accent,
            letterSpacing = 2.sp,
            fontSize = 20.sp
        )
        Text(
            text = "You are all set up. Set LightLauncher as your default home app so it opens automatically when the head unit starts.",
            color = Color(0xFFAAAAAA),
            fontSize = 13.sp,
            lineHeight = 20.sp
        )

        Spacer(Modifier.height(8.dp))

        PermissionStatusCard(
            granted = false,
            titleGranted = "",
            titleDenied = "Set as Default Launcher",
            subtitleGranted = "",
            subtitleDenied = "Required for automatic launch on boot."
        )

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = onSetDefault,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CardSurface),
            modifier = Modifier.height(44.dp)
        ) {
            androidx.compose.material3.Icon(
                Icons.Default.Home, null, tint = Color.White, modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "SET AS DEFAULT",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun BulletItem(icon: ImageVector, title: String, desc: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        androidx.compose.material3.Icon(
            icon,
            null,
            tint = Color.White.copy(alpha = 0.7f),
            modifier = Modifier.size(18.dp).padding(top = 2.dp)
        )
        Column {
            Text(
                title,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
            Text(desc, color = Color(0xFF999999), fontSize = 11.sp, lineHeight = 16.sp)
        }
    }
}