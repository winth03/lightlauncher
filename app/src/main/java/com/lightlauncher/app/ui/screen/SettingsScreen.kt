package com.lightlauncher.app.ui.screen

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lightlauncher.app.BuildConfig
import com.lightlauncher.app.data.AppSettings
import com.lightlauncher.app.service.MediaListenerService
import com.lightlauncher.app.ui.components.ConfirmDialog
import com.lightlauncher.app.ui.components.matteSurface
import com.lightlauncher.app.ui.components.pressScale
import com.lightlauncher.app.ui.theme.Danger
import com.lightlauncher.app.ui.theme.LocalAccent
import com.lightlauncher.app.ui.theme.MatteCardTint
import com.lightlauncher.app.ui.theme.MattePaneTint
import com.lightlauncher.app.ui.theme.Radii
import com.lightlauncher.app.ui.theme.ScreenTitleStyle
import com.lightlauncher.app.ui.theme.SectionLabelStyle
import com.lightlauncher.app.ui.theme.Spacing
import com.lightlauncher.app.ui.theme.TextFaint
import com.lightlauncher.app.ui.theme.TextMuted
import com.lightlauncher.app.ui.theme.TextPrimary
import com.lightlauncher.app.ui.theme.WarningAmber
import com.lightlauncher.app.util.hasWifiPermissions
import com.lightlauncher.app.util.isLocationEnabled
import com.lightlauncher.app.util.openLocationSettings
import com.lightlauncher.app.util.openWifiSettings
import com.lightlauncher.app.util.requiredWifiPermissions
import java.util.Calendar

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onUpdate: (AppSettings.() -> AppSettings) -> Unit,
    onReset: () -> Unit,
    onEditLayout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accent = LocalAccent.current
    var showResetDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .matteSurface(
                shape = RoundedCornerShape(bottomStart = Radii.Container, bottomEnd = Radii.Container),
                tint = MattePaneTint
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.Xxl, vertical = Spacing.Xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.Sm)
        ) {
            Text(
                text = "Settings",
                style = ScreenTitleStyle,
                color = Color.White
            )

            Spacer(Modifier.height(2.dp))

            PermissionsSection()

            SettingsSection("Home") {
                SettingsButton(
                    label = "Edit home layout",
                    sublabel = "Move, resize, add or remove widgets and change the wallpaper",
                    icon = Icons.Rounded.Edit,
                    tint = accent,
                    onClick = onEditLayout
                )
            }

            SettingsSection("Updates") {
                SettingsButton(
                    label = "Check for updates",
                    sublabel = "View releases on GitHub",
                    icon = Icons.Rounded.SystemUpdate,
                    tint = accent,
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://github.com/dw2lam/lightlauncher/releases")
                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                )
            }

            SettingsSection("Maintenance") {
                Spacer(Modifier.height(2.dp))
                Button(
                    onClick = { showResetDialog = true },
                    shape = RoundedCornerShape(Radii.Item),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Danger.copy(alpha = 0.14f),
                        contentColor = Danger
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(
                        Icons.Rounded.RestartAlt,
                        null,
                        tint = Danger,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Reset to defaults",
                        color = Danger,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(2.dp))
            }

            Spacer(Modifier.height(Spacing.Xxl))

            Text(
                text = "v${BuildConfig.VERSION_NAME}  •  Made by David Lam  •  ${Calendar.getInstance().get(Calendar.YEAR)}",
                color = TextFaint,
                fontSize = 12.sp,
                letterSpacing = 0.2.sp,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 16.dp)
            )
        }
    }

    if (showResetDialog) {
        ConfirmDialog(
            title = "Reset settings",
            message = "Reset all settings to default? This cannot be undone.",
            confirmLabel = "Reset",
            onConfirm = { onReset(); showResetDialog = false },
            onDismiss = { showResetDialog = false }
        )
    }
}

@Composable
private fun PermissionsSection() {
    val context = LocalContext.current
    val accent = LocalAccent.current
    val isMediaConnected by MediaListenerService.isConnected.collectAsState()

    var permissionRefresh by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    var diagnostics by remember { mutableStateOf("Tap to check") }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) permissionRefresh++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val isDefaultLauncher = remember(permissionRefresh) {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        context.packageManager.resolveActivity(
            home, PackageManager.MATCH_DEFAULT_ONLY
        )?.activityInfo?.packageName == context.packageName
    }

    val homeRoleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { permissionRefresh++ }

    val wifiPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissionRefresh++ }

    val wifiPermissionGranted = remember(permissionRefresh) { hasWifiPermissions(context) }
    val locationEnabled = remember(permissionRefresh) { isLocationEnabled(context) }

    SettingsSection("Permissions") {
        SettingsButton(
            label = "Set as default launcher",
            sublabel = if (isDefaultLauncher) "Active — LightLauncher is the home app"
            else "Required so the head unit boots into LightLauncher",
            icon = Icons.Rounded.Home,
            tint = if (isDefaultLauncher) accent else WarningAmber,
            onClick = {
                var launched = false
                if (Build.VERSION.SDK_INT >= 29) {
                    val rm = context.getSystemService(android.app.role.RoleManager::class.java)
                    if (rm != null && rm.isRoleAvailable(android.app.role.RoleManager.ROLE_HOME) &&
                        !rm.isRoleHeld(android.app.role.RoleManager.ROLE_HOME)
                    ) {
                        launched = runCatching {
                            homeRoleLauncher.launch(
                                rm.createRequestRoleIntent(android.app.role.RoleManager.ROLE_HOME)
                            )
                        }.isSuccess
                    }
                }
                if (!launched) {
                    launched = runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_HOME_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }.isSuccess
                }
                if (!launched) {
                    runCatching {
                        context.startActivity(
                            Intent("android.settings.MANAGE_DEFAULT_APPS_SETTINGS")
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }
            }
        )
        SettingsButton(
            label = "Notification access",
            sublabel = if (isMediaConnected) "Granted — media mirroring active"
            else "Required for Now Playing, radio mirroring",
            icon = if (isMediaConnected) Icons.Rounded.NotificationsActive
            else Icons.Rounded.NotificationsOff,
            tint = if (isMediaConnected) accent else WarningAmber,
            onClick = {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
        )
        SettingsButton(
            label = "Wi-Fi network name",
            sublabel = when {
                !wifiPermissionGranted -> "Required to show the Wi-Fi network name"
                !locationEnabled -> "Turn on location services to show the Wi-Fi SSID"
                else -> "Granted — Wi-Fi network names available"
            },
            icon = Icons.Rounded.Wifi,
            tint = if (wifiPermissionGranted && locationEnabled) accent else WarningAmber,
            onClick = {
                when {
                    !wifiPermissionGranted ->
                        wifiPermissionLauncher.launch(requiredWifiPermissions())
                    !locationEnabled -> openLocationSettings(context)
                    else -> openWifiSettings(context)
                }
            }
        )
        SettingsButton(
            label = "Open LightLauncher app info",
            sublabel = "If access is greyed out, use the menu to allow restricted settings",
            icon = Icons.Rounded.NotificationsActive,
            tint = accent,
            onClick = {
                runCatching {
                    context.startActivity(
                        android.content.Intent(
                            android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            android.net.Uri.parse("package:" + context.packageName)
                        )
                    )
                }
            }
        )
        SettingsButton(
            label = "Media diagnostics",
            sublabel = diagnostics,
            icon = Icons.Rounded.NotificationsActive,
            tint = accent,
            onClick = {
                diagnostics = MediaListenerService.diagnostics(context)
            }
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column {
        Text(
            text = title,
            style = SectionLabelStyle,
            color = TextMuted,
            modifier = Modifier.padding(start = 4.dp, top = 14.dp, bottom = 8.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .matteSurface(
                    shape = RoundedCornerShape(Radii.Card),
                    tint = MatteCardTint,
                    shadowElevation = 8.dp
                )
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            content = content
        )
    }
}

@Composable
private fun SettingsButton(
    label: String,
    sublabel: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .pressScale(interactionSource, pressedScale = 0.98f)
            .clip(RoundedCornerShape(Radii.Item))
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(tint.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(21.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            if (sublabel.isNotEmpty()) {
                Text(
                    text = sublabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.06f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.ChevronRight,
                null,
                tint = TextMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
