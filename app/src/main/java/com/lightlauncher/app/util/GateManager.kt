package com.lightlauncher.app.util

import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import com.lightlauncher.app.data.gate.ApiError
import com.lightlauncher.app.data.gate.TuyaClient
import com.lightlauncher.app.model.GateDevice
import com.lightlauncher.app.model.GateLink
import com.lightlauncher.app.model.GatePairingState
import com.lightlauncher.app.model.GatePairingStep
import com.lightlauncher.app.model.GateUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.UnknownHostException
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

private const val PING_INTERVAL_MS = 30_000L
private const val MESSAGE_COMMAND_MS = 12_000L
private const val MESSAGE_SUCCESS_MS = 4_000L
private const val MESSAGE_FAILURE_MS = 6_000L
private val ACTIONS = listOf("open", "stop", "close")
private val SWITCH_REGEX = Regex("switch_\\d+")

internal fun describeGateError(e: Throwable): String = when (e) {
    is InterruptedIOException -> "Server not responding"
    is UnknownHostException, is ConnectException -> "No internet connection"
    is ApiError -> "Tuya error: ${e.message}"
    else -> e.message ?: "Network error"
}

/** Picks the data point that accepts open/stop/close, preferring "control". */
fun pickGateDp(functions: List<Pair<String, String>>): String? =
    functions.filter { (_, values) ->
        ACTIONS.all { values.contains("\"$it\"") }
    }.sortedBy { (code, _) -> code != "control" }.firstOrNull()?.first

fun gateSwitchCodes(codes: List<String>): List<String> =
    codes.filter { it.matches(SWITCH_REGEX) }

private sealed interface DeviceAnalysis {
    data class Direct(val dp: String) : DeviceAnalysis
    data class Switches(val switches: List<String>) : DeviceAnalysis
    data class Unsupported(val details: String) : DeviceAnalysis
}

/**
 * Owns the Tuya session for the Gate widget. Blocking network work runs on a
 * cached pool so STOP never queues behind an in-flight OPEN.
 */
class GateManager(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("gate", Context.MODE_PRIVATE)
    private val tuya = TuyaClient(prefs)
    private val io = Executors.newCachedThreadPool()
    private val main = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow(readInitialState())
    val state: StateFlow<GateUiState> = _state

    private val _pairing = MutableStateFlow(GatePairingState(savedUserCode = savedUserCode()))
    val pairing: StateFlow<GatePairingState> = _pairing

    @Volatile private var command = 0
    private var messageSeq = 0
    @Volatile private var pairingGen = 0
    @Volatile private var foreground = false
    @Volatile private var widgetPresent = false
    private val pinging = AtomicBoolean(false)
    private val pollRunnable = Runnable { pollNow() }

    private fun savedUserCode(): String = prefs.getString("user_code", "").orEmpty()

    private fun readInitialState(): GateUiState {
        val paired = prefs.getString("device_id", "").orEmpty().isNotEmpty()
        return GateUiState(
            paired = paired,
            deviceName = prefs.getString("device_name", "").orEmpty(),
            link = if (paired) GateLink.Checking else GateLink.Idle
        )
    }

    // ── Lifecycle / polling ───────────────────────────────────────────────────

    fun setForeground(value: Boolean) {
        foreground = value
        updatePolling()
    }

    fun setWidgetPresent(value: Boolean) {
        widgetPresent = value
        updatePolling()
    }

    private fun isActive(): Boolean =
        foreground && widgetPresent && tuya.loggedIn &&
            prefs.getString("device_id", "").orEmpty().isNotEmpty()

    @Synchronized
    private fun updatePolling() {
        main.removeCallbacks(pollRunnable)
        if (isActive()) main.post(pollRunnable)
    }

    private fun pollNow() {
        val id = prefs.getString("device_id", "").orEmpty()
        if (id.isEmpty() || !isActive()) return
        if (!pinging.compareAndSet(false, true)) return
        io.execute {
            val result = runCatching { tuya.keepAlive(id) }
            main.post {
                pinging.set(false)
                result.fold(
                    onSuccess = { online ->
                        val link = when (online) {
                            true -> GateLink.Online
                            false -> GateLink.ControllerOffline
                            null -> GateLink.Connected
                        }
                        _state.update {
                            it.copy(
                                paired = true,
                                link = link,
                                lastCheckedMillis = System.currentTimeMillis()
                            )
                        }
                    },
                    onFailure = { e ->
                        _state.update {
                            it.copy(
                                paired = prefs.getString("device_id", "").orEmpty().isNotEmpty(),
                                link = GateLink.Error(describeGateError(e)),
                                lastCheckedMillis = System.currentTimeMillis()
                            )
                        }
                    }
                )
                if (isActive()) main.postDelayed(pollRunnable, PING_INTERVAL_MS)
            }
        }
    }

    // ── Commands ──────────────────────────────────────────────────────────────

    fun send(action: String) {
        if (action !in ACTIONS) return
        val id = prefs.getString("device_id", "").orEmpty()
        if (id.isEmpty() || !tuya.loggedIn) return

        val mine = ++command
        val seq = ++messageSeq
        _state.update {
            it.copy(
                activeCommand = action,
                message = "${action.uppercase()}…",
                messageUntil = System.currentTimeMillis() + MESSAGE_COMMAND_MS
            )
        }
        main.postDelayed({
            if (seq == messageSeq) _state.update { it.copy(message = null, messageUntil = 0L) }
        }, MESSAGE_COMMAND_MS)

        io.execute {
            val relay = prefs.getString("sw_$action", null) // set for multi-switch controllers
            val body = JSONObject().put(
                "commands",
                JSONArray().put(
                    JSONObject()
                        .put("code", relay ?: prefs.getString("dp", "control"))
                        .put("value", if (relay != null) true else action)
                )
            )
            val result = runCatching {
                tuya.call("/v1.1/m/thing/$id/commands", body = body) { mine == command }
            }
            main.post {
                if (mine != command) return@post
                result.fold(
                    onSuccess = {
                        finishCommand(action, seq, "✓ ${action.uppercase()} sent", MESSAGE_SUCCESS_MS)
                    },
                    onFailure = { e ->
                        finishCommand(
                            action, seq,
                            "✗ ${action.uppercase()} failed: ${describeGateError(e)}",
                            MESSAGE_FAILURE_MS
                        )
                    }
                )
            }
        }
    }

    private fun finishCommand(action: String, oldSeq: Int, text: String, durationMs: Long) {
        if (oldSeq != messageSeq) {
            // A newer command (or message) already took over; only clear the matching active state.
            _state.update { if (it.activeCommand == action) it.copy(activeCommand = null) else it }
            return
        }
        val seq = ++messageSeq
        _state.update {
            it.copy(
                activeCommand = null,
                message = text,
                messageUntil = System.currentTimeMillis() + durationMs
            )
        }
        main.postDelayed({
            if (seq == messageSeq) _state.update { it.copy(message = null, messageUntil = 0L) }
        }, durationMs)
    }

    // ── Pairing ───────────────────────────────────────────────────────────────

    fun beginPairing() {
        pairingGen++
        _pairing.value = GatePairingState(savedUserCode = savedUserCode())
    }

    fun cancelPairing() {
        pairingGen++
        _pairing.value = GatePairingState(savedUserCode = savedUserCode())
    }

    fun requestQr(userCode: String) {
        val code = userCode.trim()
        if (code.isEmpty()) return
        val gen = ++pairingGen
        _pairing.value = GatePairingState(
            savedUserCode = savedUserCode(),
            step = GatePairingStep.RequestingQr
        )
        io.execute {
            val result = runCatching { tuya.requestQr(code) }
            main.post {
                if (gen != pairingGen) return@post
                result.fold(
                    onSuccess = { token ->
                        _pairing.update { it.copy(step = GatePairingStep.WaitingForScan(token)) }
                        pollScan(token, code, gen)
                    },
                    onFailure = { e ->
                        _pairing.update {
                            it.copy(step = GatePairingStep.Failed(describeGateError(e)))
                        }
                    }
                )
            }
        }
    }

    private fun pollScan(token: String, userCode: String, gen: Int) {
        io.execute {
            var ok = false
            var tries = 0
            while (!ok && gen == pairingGen && tries++ < 90) {
                runCatching { Thread.sleep(2000) }
                if (gen != pairingGen) break
                ok = runCatching { tuya.pollLogin(token, userCode) }.getOrDefault(false)
            }
            main.post {
                if (gen != pairingGen) return@post
                if (!ok) {
                    _pairing.update {
                        it.copy(step = GatePairingStep.Failed("QR expired. Try again."))
                    }
                    return@post
                }
                // A new login clears the previously selected gate.
                _state.update {
                    it.copy(paired = false, deviceName = "", link = GateLink.Idle, lastCheckedMillis = 0L)
                }
                updatePolling()
                loadDevices(gen)
            }
        }
    }

    private fun loadDevices(gen: Int) {
        _pairing.update { it.copy(step = GatePairingStep.LoadingDevices) }
        io.execute {
            val result = runCatching { fetchDevices() }
            main.post {
                if (gen != pairingGen) return@post
                result.fold(
                    onSuccess = { devices ->
                        if (devices.isEmpty()) {
                            _pairing.update {
                                it.copy(step = GatePairingStep.Failed("No devices found"))
                            }
                        } else {
                            _pairing.update {
                                it.copy(step = GatePairingStep.ChoosingDevice(devices))
                            }
                        }
                    },
                    onFailure = { e ->
                        _pairing.update {
                            it.copy(step = GatePairingStep.Failed(describeGateError(e)))
                        }
                    }
                )
            }
        }
    }

    private fun fetchDevices(): List<GateDevice> {
        val homes = tuya.call("/v1.0/m/life/users/homes") as JSONArray
        return (0 until homes.length()).flatMap { h ->
            val query = JSONObject().put("homeId", homes.getJSONObject(h).get("ownerId").toString())
            val devices = tuya.call("/v1.0/m/life/ha/home/devices", query) as JSONArray
            (0 until devices.length()).map { devices.getJSONObject(it) }
        }.map {
            val id = it.getString("id")
            GateDevice(id, it.optString("name").ifEmpty { id })
        }
    }

    fun chooseDevice(device: GateDevice) {
        val gen = pairingGen
        _pairing.update { it.copy(step = GatePairingStep.CheckingDevice(device.name)) }
        io.execute {
            val result = runCatching { analyzeDevice(device.id) }
            main.post {
                if (gen != pairingGen) return@post
                result.fold(
                    onSuccess = { analysis ->
                        when (analysis) {
                            is DeviceAnalysis.Direct -> {
                                prefs.edit()
                                    .remove("sw_open").remove("sw_stop").remove("sw_close")
                                    .putString("device_id", device.id)
                                    .putString("device_name", device.name)
                                    .putString("dp", analysis.dp)
                                    .apply()
                                onDeviceSaved(device)
                            }
                            is DeviceAnalysis.Switches -> {
                                _pairing.update {
                                    it.copy(
                                        step = GatePairingStep.AssignSwitches(
                                            deviceId = device.id,
                                            deviceName = device.name,
                                            action = ACTIONS.first(),
                                            allSwitches = analysis.switches,
                                            picked = emptyMap()
                                        )
                                    )
                                }
                            }
                            is DeviceAnalysis.Unsupported -> {
                                _pairing.update {
                                    it.copy(step = GatePairingStep.Failed(analysis.details))
                                }
                            }
                        }
                    },
                    onFailure = { e ->
                        _pairing.update {
                            it.copy(step = GatePairingStep.Failed(describeGateError(e)))
                        }
                    }
                )
            }
        }
    }

    private fun analyzeDevice(id: String): DeviceAnalysis {
        val spec = tuya.call("/v1.1/m/life/$id/specifications") as JSONObject
        val functions = spec.getJSONArray("functions")
        val entries = (0 until functions.length()).map { i ->
            val fn = functions.getJSONObject(i)
            fn.optString("code") to fn.optString("values")
        }
        val dp = pickGateDp(entries)
        val switches = gateSwitchCodes(entries.map { it.first })
        return when {
            dp != null -> DeviceAnalysis.Direct(dp)
            switches.size >= 3 -> DeviceAnalysis.Switches(switches)
            else -> DeviceAnalysis.Unsupported(
                "No open/stop/close control. Found:\n" +
                    entries.joinToString("\n") { "${it.first} ${it.second}" }
            )
        }
    }

    fun chooseSwitch(switchCode: String) {
        val step = _pairing.value.step as? GatePairingStep.AssignSwitches ?: return
        if (switchCode !in step.choices) return
        val action = ACTIONS[step.nextActionIndex]
        val picked = step.picked + (action to switchCode)
        if (picked.size == ACTIONS.size) {
            val edit = prefs.edit()
                .remove("dp")
                .putString("device_id", step.deviceId)
                .putString("device_name", step.deviceName)
            ACTIONS.forEach { a -> picked[a]?.let { edit.putString("sw_$a", it) } }
            edit.apply()
            onDeviceSaved(GateDevice(id = step.deviceId, name = step.deviceName))
        } else {
            _pairing.update {
                it.copy(
                    step = step.copy(
                        action = ACTIONS[picked.size],
                        picked = picked
                    )
                )
            }
        }
    }

    private fun onDeviceSaved(device: GateDevice) {
        _state.update {
            it.copy(
                paired = true,
                deviceName = device.name,
                link = GateLink.Checking,
                lastCheckedMillis = 0L,
                activeCommand = null,
                message = null
            )
        }
        _pairing.update { it.copy(step = GatePairingStep.Done) }
        updatePolling()
    }

    fun unpair() {
        pairingGen++
        command++
        messageSeq++
        main.removeCallbacks(pollRunnable)
        prefs.edit().clear().apply()
        _state.value = GateUiState()
        _pairing.value = GatePairingState()
        updatePolling()
    }

    fun shutdown() {
        pairingGen++
        main.removeCallbacksAndMessages(null)
        io.shutdownNow()
    }
}
