package com.lightlauncher.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.lightlauncher.app.ui.theme.DangerStrong
import com.lightlauncher.app.ui.theme.Radii
import com.lightlauncher.app.ui.theme.TextMuted

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String = "Confirm",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    LauncherDialog(
        onDismiss = onDismiss,
        minWidth = 340.dp,
        maxWidth = 440.dp
    ) {
        DialogHeading(title)
        Spacer(Modifier.height(10.dp))
        Text(
            text = message,
            color = Color.White.copy(alpha = 0.72f),
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, androidx.compose.ui.Alignment.End)
        ) {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextMuted)
            }
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(Radii.Small),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DangerStrong,
                    contentColor = Color.White
                )
            ) {
                Text(confirmLabel)
            }
        }
    }
}
