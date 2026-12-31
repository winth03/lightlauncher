package com.lightlauncher.app.viewmodel

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lightlauncher.app.data.AppSettings
import com.lightlauncher.app.data.GRID_COLS
import com.lightlauncher.app.data.GRID_ROWS
import com.lightlauncher.app.data.HomeWidget
import com.lightlauncher.app.data.SettingsRepository
import com.lightlauncher.app.data.ShortcutConfig
import com.lightlauncher.app.data.WidgetType
import com.lightlauncher.app.data.findWidgetPlacement
import com.lightlauncher.app.data.isPlacementFree
import com.lightlauncher.app.data.newWidgetId
import com.lightlauncher.app.data.normalizedShortcuts
import com.lightlauncher.app.model.AppInfo
import com.lightlauncher.app.model.GateDevice
import com.lightlauncher.app.model.GatePairingState
import com.lightlauncher.app.model.GateUiState
import com.lightlauncher.app.model.NavDestination
import com.lightlauncher.app.model.NowPlayingState
import com.lightlauncher.app.model.RadioState
import com.lightlauncher.app.service.MediaListenerService
import com.lightlauncher.app.util.GateManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val FACTORY_LAUNCHER = "com.android.launcher"

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepo = SettingsRepository(application)
    private val gateManager = GateManager(application)

    // ── Settings ──────────────────────────────────────────────────────────────
    private val _settingsLoaded = MutableStateFlow(false)
    val settingsLoaded: StateFlow<Boolean> = _settingsLoaded

    val settings: StateFlow<AppSettings> = settingsRepo.settingsFlow
        .onEach { value ->
            _settingsLoaded.value = true
            gateManager.setWidgetPresent(value.homeWidgets.any { it.type == WidgetType.GATE })
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    fun updateSettings(block: AppSettings.() -> AppSettings) {
        viewModelScope.launch { settingsRepo.updateSettings { it.block() } }
    }

    fun resetSettings() {
        viewModelScope.launch { settingsRepo.resetToDefaults() }
    }

    // ── Navigation / edit mode ────────────────────────────────────────────────
    private val _nav = MutableStateFlow(NavDestination.HOME)
    val nav: StateFlow<NavDestination> = _nav

    private val _editMode = MutableStateFlow(false)
    val editMode: StateFlow<Boolean> = _editMode

    fun navigate(dest: NavDestination) {
        if (dest == _nav.value && dest != NavDestination.HOME) {
            goHome()
            return
        }
        _shortcutPickerActive.value = false
        _appPickerTarget.value = null
        _nav.value = dest
        if (dest != NavDestination.HOME) {
            _editMode.value = false
        }
    }

    fun goHome() {
        _shortcutPickerActive.value = false
        _appPickerTarget.value = null
        _editMode.value = false
        _nav.value = NavDestination.HOME
    }

    fun enterEditMode() { _editMode.value = true }
    fun exitEditMode() { _editMode.value = false }

    fun openLayoutEditor() {
        _shortcutPickerActive.value = false
        _appPickerTarget.value = null
        _nav.value = NavDestination.HOME
        _editMode.value = true
    }

    // ── Bottom bar shortcuts & pickers ────────────────────────────────────────
    private val _shortcutPickerActive = MutableStateFlow(false)
    val shortcutPickerActive: StateFlow<Boolean> = _shortcutPickerActive

    enum class AppPickerTarget { RADIO }

    private val _appPickerTarget = MutableStateFlow<AppPickerTarget?>(null)
    val appPickerTarget: StateFlow<AppPickerTarget?> = _appPickerTarget

    fun startShortcutPicker() {
        _appPickerTarget.value = null
        _shortcutPickerActive.value = true
        _editMode.value = false
        _nav.value = NavDestination.APP_LIBRARY
    }

    fun startRadioPicker() {
        _shortcutPickerActive.value = false
        _appPickerTarget.value = AppPickerTarget.RADIO
        _editMode.value = false
        _nav.value = NavDestination.APP_LIBRARY
    }

    fun cancelPicker() {
        _shortcutPickerActive.value = false
        _appPickerTarget.value = null
        _nav.value = NavDestination.HOME
    }

    fun addShortcut(app: AppInfo) {
        updateSettings {
            copy(
                shortcuts = normalizedShortcuts(shortcuts) +
                        ShortcutConfig(packageName = app.packageName, label = app.appName)
            )
        }
        _shortcutPickerActive.value = false
        _nav.value = NavDestination.HOME
    }

    fun reorderShortcuts(ordered: List<ShortcutConfig>) {
        updateSettings {
            copy(shortcuts = normalizedShortcuts(ordered))
        }
    }

    fun assignPickerApp(app: AppInfo) {
        when (_appPickerTarget.value) {
            AppPickerTarget.RADIO -> updateSettings { copy(radioPackage = app.packageName) }
            null -> Unit
        }
        _appPickerTarget.value = null
        _nav.value = NavDestination.HOME
    }

    fun clearRadioApp() {
        updateSettings { copy(radioPackage = "") }
    }

    // ── Single-home widgets ───────────────────────────────────────────────────
    fun addWidget(type: WidgetType) {
        updateSettings {
            val placement = findWidgetPlacement(homeWidgets, type) ?: return@updateSettings this
            copy(
                homeWidgets = homeWidgets + HomeWidget(
                    instanceId = newWidgetId(),
                    type = type,
                    gridX = placement.gridX,
                    gridY = placement.gridY,
                    spanX = placement.spanX,
                    spanY = placement.spanY
                )
            )
        }
    }

    fun removeWidget(instanceId: String) {
        updateSettings {
            copy(homeWidgets = homeWidgets.filterNot { it.instanceId == instanceId })
        }
    }

    fun moveWidget(instanceId: String, gridX: Int, gridY: Int) {
        updateSettings {
            val widget = homeWidgets.find { it.instanceId == instanceId }
                ?: return@updateSettings this
            if (!isPlacementFree(
                    widgets = homeWidgets,
                    gridX = gridX,
                    gridY = gridY,
                    spanX = widget.spanX,
                    spanY = widget.spanY,
                    ignoreInstanceId = instanceId
                )
            ) return@updateSettings this
            copy(homeWidgets = homeWidgets.map {
                if (it.instanceId == instanceId) it.copy(gridX = gridX, gridY = gridY) else it
            })
        }
    }

    fun resizeWidget(instanceId: String, spanX: Int, spanY: Int) {
        updateSettings {
            val widget = homeWidgets.find { it.instanceId == instanceId }
                ?: return@updateSettings this
            val newSpanX = spanX.coerceIn(1, GRID_COLS - widget.gridX)
            val newSpanY = spanY.coerceIn(1, GRID_ROWS - widget.gridY)
            if (!isPlacementFree(
                    widgets = homeWidgets,
                    gridX = widget.gridX,
                    gridY = widget.gridY,
                    spanX = newSpanX,
                    spanY = newSpanY,
                    ignoreInstanceId = instanceId
                )
            ) return@updateSettings this
            copy(homeWidgets = homeWidgets.map {
                if (it.instanceId == instanceId) it.copy(spanX = newSpanX, spanY = newSpanY) else it
            })
        }
    }

    // ── Home background ───────────────────────────────────────────────────────
    fun setWallpaperPreset(presetId: String) {
        updateSettings { copy(wallpaperPreset = presetId, wallpaperUri = "") }
    }

    fun setWallpaperImage(uri: String) {
        updateSettings { copy(wallpaperUri = uri) }
    }

    // ── Installed apps ────────────────────────────────────────────────────────
    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps

    private val _appsLoading = MutableStateFlow(false)
    val appsLoading: StateFlow<Boolean> = _appsLoading

    private var reloadRequested = false

    /** Reloads the app list when something is installed, updated or removed. */
    private val packageReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: android.content.Context?, intent: android.content.Intent?) {
            loadInstalledApps()
        }
    }

    private fun factoryTools(pm: android.content.pm.PackageManager): List<AppInfo> = runCatching {
        val query = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setPackage(FACTORY_LAUNCHER)
        pm.queryIntentActivities(query, 0).map {
            AppInfo(
                packageName = FACTORY_LAUNCHER + "/" + it.activityInfo.name,
                appName = it.loadLabel(pm).toString(),
                icon = it.loadIcon(pm),
                isSystemApp = true,
                canUninstall = false
            )
        }
    }.getOrDefault(emptyList())

    fun loadInstalledApps() {
        // A change that arrives mid-load queues one more pass instead of being lost
        if (_appsLoading.value) {
            reloadRequested = true
            return
        }
        _appsLoading.value = true
        viewModelScope.launch {
            val app = getApplication<Application>()
            val pm = app.packageManager
            val ownPackage = app.packageName
            val loaded = withContextIo {
                // Only apps that can actually be opened from a launcher, never ourselves
                pm.getInstalledApplications(0)
                    .filter {
                        it.packageName != ownPackage &&
                                pm.getLaunchIntentForPackage(it.packageName) != null
                    }
                    .mapNotNull { appInfo ->
                        try {
                            val label = pm.getApplicationLabel(appInfo).toString()
                            if (label.isBlank()) return@mapNotNull null
                            val flags = appInfo.flags
                            val isSystemApp =
                                (flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0
                            val isUpdatedSystemApp =
                                (flags and android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                            AppInfo(
                                packageName = appInfo.packageName,
                                appName = label,
                                icon = pm.getApplicationIcon(appInfo),
                                isSystemApp = isSystemApp,
                                // Uninstallable when user-installed, or an updated system app
                                // (which can at least have its updates removed)
                                canUninstall = !isSystemApp || isUpdatedSystemApp
                            )
                        } catch (_: Exception) {
                            null
                        }
                    }
                    .distinctBy { it.packageName }
                    .let { apps ->
                        // The factory launcher holds several tools (screen off, restart...),
                        // each its own drawer icon, so list them one by one as "package/class"
                        val tools = factoryTools(pm)
                        if (tools.isEmpty()) apps
                        else apps.filterNot { it.packageName == FACTORY_LAUNCHER } + tools
                    }
                    .sortedBy { it.appName }
            }
            _apps.value = loaded
            _appsLoading.value = false
            if (reloadRequested) {
                reloadRequested = false
                loadInstalledApps()
            }
        }
    }

    private suspend fun <T> withContextIo(block: () -> T): T =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { block() }

    fun launchApp(packageName: String) {
        if (packageName.isEmpty()) return
        val app = getApplication<Application>()
        val pm = app.packageManager
        if ('/' in packageName) {
            runCatching {
                app.startActivity(
                    Intent(Intent.ACTION_MAIN)
                        .setClassName(packageName.substringBefore('/'), packageName.substringAfter('/'))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
            return
        }
        val intent = pm.getLaunchIntentForPackage(packageName)
            ?: pm.queryIntentActivities(
                Intent(Intent.ACTION_MAIN).setPackage(packageName), 0
            ).firstOrNull()?.activityInfo?.let { ai ->
                Intent(Intent.ACTION_MAIN).apply {
                    setClassName(ai.packageName, ai.name)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
        intent?.let {
            runCatching {
                it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                app.startActivity(it)
            }
        }
    }

    /** Opens the system app details screen for [packageName]. */
    fun openAppInfo(key: String) {
        val packageName = key.substringBefore('/')
        if (packageName.isEmpty()) return
        val app = getApplication<Application>()
        runCatching {
            app.startActivity(
                Intent(
                    android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.parse("package:$packageName")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    /** Launches the system uninstall confirmation for [packageName]. */
    fun uninstallApp(packageName: String) {
        if (packageName.isEmpty()) return
        val app = getApplication<Application>()
        runCatching {
            app.startActivity(
                Intent(
                    Intent.ACTION_DELETE,
                    android.net.Uri.parse("package:$packageName")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    // ── Now Playing ───────────────────────────────────────────────────────────
    val nowPlaying: StateFlow<NowPlayingState?> = MediaListenerService.nowPlaying

    private fun mediaKey(code: Int) {
        val audio = getApplication<Application>()
            .getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager
        audio.dispatchMediaKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, code))
        audio.dispatchMediaKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, code))
    }

    fun playPause() {
        if (nowPlaying.value?.controller == null) {
            mediaKey(android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            return
        }
        nowPlaying.value?.controller?.also { ctrl ->
            val state = ctrl.playbackState?.state
            if (state == android.media.session.PlaybackState.STATE_PLAYING) {
                ctrl.transportControls?.pause()
            } else {
                ctrl.transportControls?.play()
            }
        }
    }

    fun skipNext() {
        nowPlaying.value?.controller?.transportControls?.skipToNext()
            ?: mediaKey(android.view.KeyEvent.KEYCODE_MEDIA_NEXT)
    }
    fun skipPrev() {
        nowPlaying.value?.controller?.transportControls?.skipToPrevious()
            ?: mediaKey(android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS)
    }

    fun refreshMedia() {
        MediaListenerService.pollDirectly(getApplication())
    }

    fun setForeground(isForeground: Boolean) {
        gateManager.setForeground(isForeground)
    }

    val mediaConnected: StateFlow<Boolean> = MediaListenerService.isConnected


    // ── Radio (generic radio app MediaSession only) ───────────────────────────
    private fun looksLikeRadioPackage(pkg: String): Boolean {
        val p = pkg.lowercase()
        return "radio" in p || "fmradio" in p || "tuner" in p || p.endsWith(".fm") || ".fm." in p
    }

    private fun isRadioSessionPackage(pkg: String, assigned: String): Boolean =
        if (assigned.isNotEmpty()) pkg == assigned else looksLikeRadioPackage(pkg)

    // Matches "FM1 90.10", "99.9 MHz", "FM 99.9 WXYZ", "1040 kHz", "99,9" …
    private val sessionFreqPattern =
        Regex("""(?:\b(FM\s?\d?|AM)\b)?\s*(\d{2,4}(?:[.,]\d{1,2})?)\s*(MHz|kHz)?""", RegexOption.IGNORE_CASE)

    private fun parseSessionRadio(np: NowPlayingState, assigned: String): RadioState? {
        val pkg = np.controller?.packageName ?: return null
        if (!isRadioSessionPackage(pkg, assigned)) return null

        val text = listOf(np.title, np.artist)
            .filter { it.isNotBlank() && it != "Unknown" }
            .joinToString("  ")
        val match = sessionFreqPattern.find(text)
        val rawFreq = match?.groupValues?.get(2)?.replace(',', '.')?.takeIf { it.isNotEmpty() }
        val freqVal = rawFreq?.toFloatOrNull()
        val explicitBand = match?.groupValues?.get(1)?.replace(" ", "")?.uppercase().orEmpty()
        val band = when {
            explicitBand.isNotEmpty() -> explicitBand
            freqVal != null && freqVal in 520f..1710f -> "AM"
            else -> "FM"
        }
        val station = (if (match != null) text.replace(match.value, "") else text)
            .trim(' ', '-', '|', '/', '•')
            .takeIf { it.isNotBlank() }
        return RadioState(band = band, freq = rawFreq ?: "—", stationName = station)
    }

    val radio: StateFlow<RadioState?> =
        combine(nowPlaying, settings) { np, current ->
            np?.let { parseSessionRadio(it, current.radioPackage) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private fun radioSessionController() = nowPlaying.value?.controller?.takeIf { controller ->
        controller.packageName?.let {
            isRadioSessionPackage(it, settings.value.radioPackage)
        } == true
    }

    fun radioSeekUp() {
        radioSessionController()?.transportControls?.skipToNext()
    }

    fun radioSeekDown() {
        radioSessionController()?.transportControls?.skipToPrevious()
    }

    fun launchRadioApp() {
        val pkg = settings.value.radioPackage.ifEmpty {
            radioSessionController()?.packageName ?: ""
        }
        if (pkg.isNotEmpty()) {
            launchApp(pkg)
        }
        // Resume playback if the radio session is merely paused.
        radioSessionController()?.transportControls?.play()
    }

    // ── Gate widget ───────────────────────────────────────────────────────────
    val gateState: StateFlow<GateUiState> = gateManager.state
    val gatePairing: StateFlow<GatePairingState> = gateManager.pairing

    fun sendGateCommand(action: String) = gateManager.send(action)
    fun beginGatePairing() = gateManager.beginPairing()
    fun cancelGatePairing() = gateManager.cancelPairing()
    fun requestGateQr(userCode: String) = gateManager.requestQr(userCode)
    fun chooseGateDevice(device: GateDevice) = gateManager.chooseDevice(device)
    fun chooseGateSwitch(switchCode: String) = gateManager.chooseSwitch(switchCode)
    fun unpairGate() = gateManager.unpair()

    override fun onCleared() {
        super.onCleared()
        gateManager.shutdown()
        getApplication<Application>().unregisterReceiver(packageReceiver)
    }

    init {
        val filter = android.content.IntentFilter().apply {
            addAction(android.content.Intent.ACTION_PACKAGE_ADDED)
            addAction(android.content.Intent.ACTION_PACKAGE_REMOVED)
            addAction(android.content.Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        androidx.core.content.ContextCompat.registerReceiver(
            getApplication<Application>(), packageReceiver, filter,
            androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED
        )
        loadInstalledApps()
        viewModelScope.launch {
            while (true) {
                MediaListenerService.pollDirectly(getApplication<Application>())
                kotlinx.coroutines.delay(2_000)
            }
        }
    }
}