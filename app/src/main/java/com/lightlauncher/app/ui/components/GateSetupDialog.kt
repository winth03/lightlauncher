package com.lightlauncher.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightlauncher.app.data.gate.gateQrBitmap
import com.lightlauncher.app.model.GateDevice
import com.lightlauncher.app.model.GatePairingState
import com.lightlauncher.app.model.GatePairingStep
import com.lightlauncher.app.ui.theme.Danger
import com.lightlauncher.app.ui.theme.LocalAccent
import com.lightlauncher.app.ui.theme.Success

private val TextDim = Color.White.copy(alpha = 0.6f)
private val ErrorRed = Danger

@Composable
fun GateSetupDialog(
    state: GatePairingState,
    onRequestQr: (String) -> Unit,
    onChooseDevice: (GateDevice) -> Unit,
    onChooseSwitch: (String) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    LauncherDialog(
        onDismiss = onDismiss,
        minWidth = 360.dp,
        maxWidth = 560.dp,
        scrollable = true
    ) {
            DialogHeading("Pair gate")
            Spacer(Modifier.height(16.dp))

            when (val step = state.step) {
                GatePairingStep.Idle -> UserCodeStep(
                    initialCode = state.savedUserCode,
                    onRequestQr = onRequestQr
                )

                GatePairingStep.RequestingQr -> BusyRow("Requesting QR…")

                is GatePairingStep.WaitingForScan -> {
                    val qr = remember(step.token) {
                        runCatching { gateQrBitmap("tuyaSmart--qrLogin?token=${step.token}") }.getOrNull()
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (qr != null) {
                            Box(
                                modifier = Modifier
                                    .size(220.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color.White)
                                    .padding(8.dp)
                            ) {
                                Image(
                                    bitmap = qr,
                                    contentDescription = "Tuya login QR code",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(204.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        BusyRow("Scan with Smart Life / Tuya Smart, then confirm")
                    }
                }

                GatePairingStep.LoadingDevices -> BusyRow("Loading devices…")

                is GatePairingStep.ChoosingDevice -> {
                    StepLabel("Select gate")
                    Spacer(Modifier.height(8.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        step.devices.forEach { device ->
                            SelectableRow(
                                label = device.name,
                                onClick = { onChooseDevice(device) }
                            )
                        }
                    }
                }

                is GatePairingStep.CheckingDevice -> BusyRow("Checking ${step.deviceName}…")

                is GatePairingStep.AssignSwitches -> {
                    val action = step.action.lowercase().replaceFirstChar { it.uppercase() }
                    StepLabel("$action switch")
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = step.deviceName,
                        color = TextDim,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (step.picked.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = step.picked.entries.joinToString("   ") {
                                "${it.key.uppercase()} → ${it.value}"
                            },
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 11.sp
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        step.choices.forEach { sw ->
                            SelectableRow(
                                label = sw,
                                onClick = { onChooseSwitch(sw) }
                            )
                        }
                    }
                }

                GatePairingStep.Done -> {
                    Text(
                        text = "Gate paired",
                        color = Success,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                is GatePairingStep.Failed -> {
                    Text(
                        text = step.message,
                        color = ErrorRed,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onRetry,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LocalAccent.current,
                                contentColor = Color.Black
                            )
                        ) {
                            Text("Try again", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = TextDim, fontSize = 14.sp)
                }
            }
    }
}

@Composable
private fun UserCodeStep(
    initialCode: String,
    onRequestQr: (String) -> Unit
) {
    var code by remember(initialCode) { mutableStateOf(initialCode) }
    val accent = LocalAccent.current
    Text(
        text = "Enter your Smart Life / Tuya Smart user code, then scan the QR with the app to allow access.",
        color = TextDim,
        fontSize = 13.sp,
        lineHeight = 19.sp
    )
    Spacer(Modifier.height(14.dp))
    OutlinedTextField(
        value = code,
        onValueChange = { code = it },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        label = { Text("User code") },
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            cursorColor = accent,
            focusedBorderColor = accent.copy(alpha = 0.8f),
            unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
            focusedLabelColor = accent.copy(alpha = 0.9f),
            unfocusedLabelColor = Color.White.copy(alpha = 0.45f)
        ),
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(14.dp))
    Button(
        onClick = { onRequestQr(code) },
        enabled = code.isNotBlank(),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = accent,
            contentColor = Color.Black
        )
    ) {
        Text("Show QR code", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun BusyRow(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(
            color = Color.White.copy(alpha = 0.8f),
            strokeWidth = 2.dp,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(text = text, color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
    }
}

@Composable
private fun StepLabel(text: String) {
    Text(
        text = text,
        color = Color.White.copy(alpha = 0.6f),
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium
    )
}

@Composable
private fun SelectableRow(label: String, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interactionSource, pressedScale = 0.98f)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
