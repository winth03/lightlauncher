package com.lightlauncher.app.ui.components

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightlauncher.app.model.NavDestination
import com.lightlauncher.app.ui.theme.LocalAccent
import com.lightlauncher.app.ui.theme.MatteDockTint
import com.lightlauncher.app.ui.theme.Radii

/** Apps and launcher settings stay in the launcher; Android settings is set apart. */
@Composable
fun BottomBar(
    currentDest: NavDestination,
    onNavigate: (NavDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accent = LocalAccent.current
    // Compact floating dock: only as wide as its buttons, so the wallpaper shows around it
    Box(
        modifier = modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .matteSurface(
                    shape = RoundedCornerShape(Radii.Container),
                    tint = MatteDockTint,
                    shadowElevation = 18.dp
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BarButton(Icons.Rounded.Apps, "Apps", Color.White,
                highlighted = currentDest == NavDestination.APP_LIBRARY
            ) { onNavigate(NavDestination.APP_LIBRARY) }
            BarButton(
                Icons.Rounded.Tune, "Launcher", accent,
                highlighted = currentDest == NavDestination.SETTINGS
            ) { onNavigate(NavDestination.SETTINGS) }
            Box(Modifier.width(1.dp).height(40.dp).background(Color.White.copy(alpha = 0.16f)))
            BarButton(Icons.Rounded.Settings, "Settings", Color.White) {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
        }
    }
}

@Composable
private fun BarButton(
    icon: ImageVector,
    label: String,
    color: Color,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .size(width = 112.dp, height = 72.dp)
            .clip(RoundedCornerShape(Radii.Item))
            .background(Color.White.copy(alpha = if (highlighted) 0.14f else 0f))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, null, Modifier.size(36.dp), tint = color)
        Spacer(Modifier.height(4.dp))
        Text(label, color = color.copy(alpha = 0.8f), fontSize = 14.sp)
    }
}