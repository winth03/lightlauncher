package com.lightlauncher.app.model

sealed interface GateLink {
    data object Idle : GateLink
    data object Checking : GateLink
    data object Online : GateLink
    data object ControllerOffline : GateLink
    data object Connected : GateLink
    data class Error(val message: String) : GateLink
}

data class GateUiState(
    val paired: Boolean = false,
    val deviceName: String = "",
    val link: GateLink = GateLink.Idle,
    val lastCheckedMillis: Long = 0L,
    val activeCommand: String? = null,
    val message: String? = null,
    val messageUntil: Long = 0L
)

data class GateDevice(
    val id: String,
    val name: String
)

sealed interface GatePairingStep {
    data object Idle : GatePairingStep
    data object RequestingQr : GatePairingStep
    data class WaitingForScan(val token: String) : GatePairingStep
    data object LoadingDevices : GatePairingStep
    data class ChoosingDevice(val devices: List<GateDevice>) : GatePairingStep
    data class CheckingDevice(val deviceName: String) : GatePairingStep
    data class AssignSwitches(
        val deviceId: String,
        val deviceName: String,
        val action: String,
        val allSwitches: List<String>,
        val picked: Map<String, String>
    ) : GatePairingStep {
        val nextActionIndex: Int get() = picked.size
        val choices: List<String> get() = allSwitches.filterNot { it in picked.values }
    }
    data object Done : GatePairingStep
    data class Failed(val message: String) : GatePairingStep
}

data class GatePairingState(
    val savedUserCode: String = "",
    val step: GatePairingStep = GatePairingStep.Idle
)
