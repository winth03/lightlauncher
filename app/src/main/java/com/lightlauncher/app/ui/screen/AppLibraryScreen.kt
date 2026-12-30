package com.lightlauncher.app.ui.screen

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.lightlauncher.app.model.AppInfo
import com.lightlauncher.app.ui.components.matteSurface
import com.lightlauncher.app.ui.components.pressScale
import com.lightlauncher.app.ui.theme.LocalAccent
import com.lightlauncher.app.ui.theme.MattePaneTint
import com.lightlauncher.app.ui.theme.ScreenTitleStyle
import com.lightlauncher.app.ui.theme.Spacing
import com.lightlauncher.app.ui.theme.TextMuted

private enum class AppFilter { USER, SYSTEM, ALL }

private val TileShape = RoundedCornerShape(20.dp)
private val PillShape = RoundedCornerShape(50)
private val PaneShape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)

@Composable
fun AppLibraryScreen(
    apps: List<AppInfo>,
    isLoading: Boolean,
    pickerShortcut: Boolean,
    pickerRadio: Boolean,
    onAppClick: (AppInfo) -> Unit,
    onShortcutSelect: (AppInfo) -> Unit,
    onRadioSelect: (AppInfo) -> Unit,
    onCancelPicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccent.current
    val anyPickerMode = pickerShortcut || pickerRadio
    var query by remember { mutableStateOf("") }
    var appFilter by remember { mutableStateOf(AppFilter.ALL) }
    var searchFocused by remember { mutableStateOf(false) }

    val filtered = remember(apps, query, appFilter, anyPickerMode) {
        val byName = if (query.isBlank()) apps
        else apps.filter { it.appName.contains(query, ignoreCase = true) }
        if (anyPickerMode) byName
        else when (appFilter) {
            AppFilter.USER -> byName.filter { !it.isSystemApp }
            AppFilter.SYSTEM -> byName.filter { it.isSystemApp }
            AppFilter.ALL -> byName
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .matteSurface(shape = PaneShape, tint = MattePaneTint)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.Xxl, vertical = Spacing.Xl),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.Lg)
        ) {
            Text(
                text = when {
                    pickerRadio -> "Choose radio app"
                    pickerShortcut -> "Add shortcut"
                    else -> "Apps"
                },
                style = ScreenTitleStyle,
                color = Color.White
            )
            if (!anyPickerMode) {
                Row(
                    modifier = Modifier
                        .clip(PillShape)
                        .background(Color.Black.copy(alpha = 0.26f))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    AppFilter.entries.forEach { filter ->
                        val selected = appFilter == filter
                        val interactionSource = remember(filter) { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .pressScale(interactionSource, pressedScale = 0.95f)
                                .clip(PillShape)
                                .background(if (selected) accent else Color.Transparent)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = LocalIndication.current,
                                    onClick = { appFilter = filter }
                                )
                                .padding(horizontal = 18.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = when (filter) {
                                    AppFilter.USER -> "Installed"
                                    AppFilter.SYSTEM -> "System"
                                    AppFilter.ALL -> "All"
                                },
                                color = if (selected) Color.Black else TextMuted,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.weight(1f))

            val searchBg by animateColorAsState(
                targetValue = if (searchFocused) accent.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.28f),
                label = "searchBg"
            )
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier
                    .width(270.dp)
                    .height(44.dp)
                    .clip(PillShape)
                    .background(searchBg)
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Rounded.Search,
                        null,
                        tint = if (searchFocused) accent else TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                        cursorBrush = SolidColor(accent),
                        modifier = Modifier
                            .weight(1f)
                            .onFocusChanged { searchFocused = it.isFocused },
                        decorationBox = { inner ->
                            Box {
                                if (query.isEmpty()) {
                                    Text("Search apps", color = TextMuted, fontSize = 14.sp)
                                }
                                inner()
                            }
                        }
                    )
                }
            }
            if (anyPickerMode) {
                val cancelInteraction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .pressScale(cancelInteraction, pressedScale = 0.95f)
                        .clip(PillShape)
                        .background(Color.White.copy(alpha = 0.09f))
                        .clickable(
                            interactionSource = cancelInteraction,
                            indication = LocalIndication.current,
                            onClick = onCancelPicker
                        )
                        .padding(horizontal = 16.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        "Cancel",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    color = accent,
                    modifier = Modifier.size(28.dp),
                    strokeWidth = 2.5.dp
                )
            }
            return@Column
        }

        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "No apps found",
                    color = TextMuted,
                    fontSize = 14.sp
                )
            }
            return@Column
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 132.dp),
            contentPadding = PaddingValues(horizontal = Spacing.Xl, vertical = Spacing.Sm),
            horizontalArrangement = Arrangement.spacedBy(Spacing.Sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.Md),
            modifier = Modifier.fillMaxSize()
        ) {
            items(filtered, key = { it.packageName }) { app ->
                AppTile(
                    app = app,
                    onClick = {
                        when {
                            pickerRadio -> onRadioSelect(app)
                            pickerShortcut -> onShortcutSelect(app)
                            else -> onAppClick(app)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun AppTile(
    app: AppInfo,
    onClick: () -> Unit
) {
    val accent = LocalAccent.current
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
        modifier = Modifier
            .pressScale(interactionSource, pressedScale = 0.92f)
            .clip(TileShape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .padding(vertical = 10.dp, horizontal = 8.dp)
    ) {
        val bmp = remember(app.packageName, app.icon) {
            try {
                app.icon.toBitmap(144, 144)
            } catch (_: Exception) {
                null
            }
        }
        if (bmp != null) {
            Image(
                painter = BitmapPainter(bmp.asImageBitmap()),
                contentDescription = app.appName,
                modifier = Modifier.size(56.dp)
            )
        } else {
            Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = app.appName.take(1).uppercase(),
                    color = accent,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = app.appName,
            color = Color.White.copy(alpha = 0.92f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            fontSize = 13.sp,
            lineHeight = 17.sp
        )
    }
}