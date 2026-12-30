package com.lightlauncher.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.lightlauncher.app.ui.theme.MatteDialogTint
import com.lightlauncher.app.ui.theme.Radii
import com.lightlauncher.app.ui.theme.Spacing

/** Shared matte dialog container: one radius, tint and padding for every sheet. */
@Composable
fun LauncherDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    minWidth: Dp = 340.dp,
    maxWidth: Dp = 460.dp,
    scrollable: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = modifier
                .widthIn(min = minWidth, max = maxWidth)
                .matteFill(
                    shape = RoundedCornerShape(Radii.Dialog),
                    tint = MatteDialogTint,
                    shadowElevation = 24.dp
                )
                .then(
                    if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier
                )
                .padding(Spacing.Xxl),
            content = content
        )
    }
}

/** Sentence-case dialog title. */
@Composable
fun DialogHeading(text: String) {
    Text(
        text = text,
        color = Color.White,
        style = MaterialTheme.typography.titleLarge
    )
}
