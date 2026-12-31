package com.lightlauncher.app

import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lightlauncher.app.model.NavDestination
import com.lightlauncher.app.ui.components.BottomBar
import com.lightlauncher.app.ui.components.LauncherBackground
import com.lightlauncher.app.ui.screen.AppLibraryScreen
import com.lightlauncher.app.ui.screen.HomeScreen
import com.lightlauncher.app.ui.screen.OnboardingScreen
import com.lightlauncher.app.ui.screen.SettingsScreen
import com.lightlauncher.app.ui.theme.LightLauncherTheme
import com.lightlauncher.app.ui.theme.wallpaperAccent
import com.lightlauncher.app.viewmodel.LauncherViewModel

class MainActivity : ComponentActivity() {

    private val vm: LauncherViewModel by viewModels()

    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        hideSystemBars()

        setContent {
            val settingsLoaded by vm.settingsLoaded.collectAsStateWithLifecycle()
            val settings by vm.settings.collectAsStateWithLifecycle()
            val nav by vm.nav.collectAsStateWithLifecycle()
            val apps by vm.apps.collectAsStateWithLifecycle()
            val appsLoading by vm.appsLoading.collectAsStateWithLifecycle()
            val nowPlaying by vm.nowPlaying.collectAsStateWithLifecycle()
            val radio by vm.radio.collectAsStateWithLifecycle()
            val editMode by vm.editMode.collectAsStateWithLifecycle()
            val shortcutPickerActive by vm.shortcutPickerActive.collectAsStateWithLifecycle()
            val appPickerTarget by vm.appPickerTarget.collectAsStateWithLifecycle()
            val gateState by vm.gateState.collectAsStateWithLifecycle()
            val gatePairing by vm.gatePairing.collectAsStateWithLifecycle()
            val mediaConnected by vm.mediaConnected.collectAsStateWithLifecycle()

            if (!settingsLoaded) {
                Box(modifier = Modifier.fillMaxSize().background(Color.Black))
            } else {
                val accent = wallpaperAccent(
                    presetId = settings.wallpaperPreset,
                    hasCustomImage = settings.wallpaperUri.isNotEmpty()
                )
                LightLauncherTheme(accent = accent) {
                    if (!settings.onboardingCompleted) {
                        OnboardingScreen(
                            accent = Color.White,
                            onComplete = {
                                vm.updateSettings { copy(onboardingCompleted = true) }
                            }
                        )
                    } else {
                        LauncherShell(
                            vm = vm,
                            nav = nav,
                            settings = settings,
                            apps = apps,
                            appsLoading = appsLoading,
                            nowPlaying = nowPlaying,
                            radio = radio,
                            editMode = editMode,
                            shortcutPickerActive = shortcutPickerActive,
                            appPickerTarget = appPickerTarget,
                            gateState = gateState,
                            gatePairing = gatePairing,
                            mediaConnected = mediaConnected
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        vm.setForeground(true)
    }

    override fun onResume() {
        super.onResume()
        vm.refreshMedia()
    }

    override fun onStop() {
        super.onStop()
        vm.setForeground(false)
    }
}

@Composable
private fun LauncherShell(
    vm: LauncherViewModel,
    nav: NavDestination,
    settings: com.lightlauncher.app.data.AppSettings,
    apps: List<com.lightlauncher.app.model.AppInfo>,
    appsLoading: Boolean,
    nowPlaying: com.lightlauncher.app.model.NowPlayingState?,
    radio: com.lightlauncher.app.model.RadioState?,
    editMode: Boolean,
    shortcutPickerActive: Boolean,
    appPickerTarget: LauncherViewModel.AppPickerTarget?,
    gateState: com.lightlauncher.app.model.GateUiState,
    gatePairing: com.lightlauncher.app.model.GatePairingState,
    mediaConnected: Boolean
) {
    // Counts dock taps; HomeScreen shows its edit toolbar again on each one
    var revealRequests by remember { mutableStateOf(0) }

    val mainPane: @Composable (Modifier) -> Unit = { paneModifier ->
        AnimatedContent(
            targetState = nav,
            transitionSpec = {
                androidx.compose.animation.EnterTransition.None togetherWith
                        androidx.compose.animation.ExitTransition.None
            },
            modifier = paneModifier,
            label = "pane_transition"
        ) { destination ->
            when (destination) {
                NavDestination.HOME -> HomeScreen(
                    settings = settings,
                    nowPlaying = nowPlaying,
                    radio = radio,
                    editMode = editMode,
                    revealRequests = revealRequests,
                    onEnterEditMode = vm::enterEditMode,
                    onExitEditMode = vm::exitEditMode,
                    onAddWidget = vm::addWidget,
                    onRemoveWidget = vm::removeWidget,
                    onMoveWidget = vm::moveWidget,
                    onResizeWidget = vm::resizeWidget,
                    onUpdateSettings = vm::updateSettings,
                    onSetWallpaperPreset = vm::setWallpaperPreset,
                    onSetWallpaperImage = vm::setWallpaperImage,
                    onAssignRadio = vm::startRadioPicker,
                    onClearRadio = vm::clearRadioApp,
                    onPlayPause = vm::playPause,
                    onNext = vm::skipNext,
                    onPrev = vm::skipPrev,
                    onRadioSeekUp = vm::radioSeekUp,
                    onRadioSeekDown = vm::radioSeekDown,
                    onLaunchRadio = vm::launchRadioApp,
                    onTapNowPlaying = {
                        val pkg = nowPlaying?.controller?.packageName
                        if (!pkg.isNullOrEmpty()) vm.launchApp(pkg)
                    },
                    gateState = gateState,
                    gatePairing = gatePairing,
                    onGateCommand = vm::sendGateCommand,
                    onBeginGatePairing = vm::beginGatePairing,
                    onCancelGatePairing = vm::cancelGatePairing,
                    onRequestGateQr = vm::requestGateQr,
                    onChooseGateDevice = vm::chooseGateDevice,
                    onChooseGateSwitch = vm::chooseGateSwitch,
                    onUnpairGate = vm::unpairGate,
                    mediaConnected = mediaConnected,
                    appInfoByPackage = apps.associateBy { it.packageName },
                    onLaunchShortcut = vm::launchApp,
                    onReorderShortcuts = vm::reorderShortcuts,
                    onAddShortcut = vm::startShortcutPicker,
                )

                NavDestination.APP_LIBRARY -> {
                    val isRadioPicker = appPickerTarget == LauncherViewModel.AppPickerTarget.RADIO
                    AppLibraryScreen(
                        apps = apps,
                        isLoading = appsLoading,
                        pickerShortcut = shortcutPickerActive,
                        pickerRadio = isRadioPicker,
                        onAppClick = { app -> vm.launchApp(app.packageName) },
                        onOpenAppInfo = { app -> vm.openAppInfo(app.packageName) },
                        onUninstallApp = { app -> vm.uninstallApp(app.packageName) },
                        onShortcutSelect = { app -> vm.addShortcut(app) },
                        onRadioSelect = { app -> vm.assignPickerApp(app) },
                        onCancelPicker = { vm.cancelPicker() }
                    )
                }

                NavDestination.SETTINGS -> SettingsScreen(
                    settings = settings,
                    onUpdate = { block -> vm.updateSettings(block) },
                    onReset = { vm.resetSettings() },
                    onEditLayout = { vm.openLayoutEditor() }
                )
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
        ) {
            LauncherBackground(settings = settings)
        }
        Column(modifier = Modifier.fillMaxSize()) {
            mainPane(Modifier.weight(1f).fillMaxWidth())
            // A tap anywhere on the dock also brings back the edit toolbar. It is only
            // observed, so the dock's buttons work as usual.
            Box(
                Modifier.pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        revealRequests++
                    }
                }
            ) {
                BottomBar(
                    currentDest = nav,
                    onNavigate = { dest -> vm.navigate(dest) }
                )
            }
        }
    }
}