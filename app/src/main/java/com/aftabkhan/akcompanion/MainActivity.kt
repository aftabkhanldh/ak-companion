package com.aftabkhan.akcompanion

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aftabkhan.akcompanion.core.model.AkRoute
import com.aftabkhan.akcompanion.core.model.AkScreen
import com.aftabkhan.akcompanion.ui.components.AnimatedBackgroundCanvas
import com.aftabkhan.akcompanion.ui.components.BottomDock
import com.aftabkhan.akcompanion.ui.components.RuakDrawerSheet
import com.aftabkhan.akcompanion.ui.screens.ArchitectDossierScreen
import com.aftabkhan.akcompanion.ui.screens.BackgroundOverlayScreen
import com.aftabkhan.akcompanion.ui.screens.BootScreen
import com.aftabkhan.akcompanion.ui.screens.CommandCoreScreen
import com.aftabkhan.akcompanion.ui.screens.HomeScreen
import com.aftabkhan.akcompanion.ui.screens.MemoryVaultScreen
import com.aftabkhan.akcompanion.ui.screens.ModuleRouteScreen
import com.aftabkhan.akcompanion.ui.screens.PermissionsScreen
import com.aftabkhan.akcompanion.ui.screens.StudioScreen
import com.aftabkhan.akcompanion.ui.state.AkViewModel
import com.aftabkhan.akcompanion.ui.theme.AkShapes
import com.aftabkhan.akcompanion.ui.theme.AkTheme
import com.aftabkhan.akcompanion.ui.theme.akPalette
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var pendingMicAction: (() -> Unit)? = null
    private var activeVm: AkViewModel? = null

    private val audioPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        activeVm?.refreshPermissions()
        if (granted) pendingMicAction?.invoke()
        pendingMicAction = null
    }

    private val generalPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        activeVm?.refreshPermissions()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        setContent {
            val vm: AkViewModel = viewModel(factory = AkViewModel.Factory(application as AkApplication))
            activeVm = vm
            val uiState by vm.uiState.collectAsState()

            // Dynamically apply Lock-Screen Mode & Keep Screen Awake flags
            LaunchedEffect(uiState.settings.lockScreenMode) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    setShowWhenLocked(uiState.settings.lockScreenMode)
                    setTurnScreenOn(uiState.settings.lockScreenMode)
                } else {
                    @Suppress("DEPRECATION")
                    if (uiState.settings.lockScreenMode) {
                        window.addFlags(
                            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                        )
                    } else {
                        window.clearFlags(
                            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                        )
                    }
                }
            }

            LaunchedEffect(uiState.settings.keepScreenAwake, uiState.screen) {
                val keepOn = uiState.settings.keepScreenAwake && uiState.screen == AkScreen.HOME
                if (keepOn) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }

            AkTheme(theme = uiState.settings.theme) {
                RuakRootShell(
                    vm = vm,
                    onRequestVoiceInput = {
                        val hasPerm = ContextCompat.checkSelfPermission(
                            this,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPerm) {
                            vm.triggerVoiceInput()
                        } else {
                            pendingMicAction = { vm.triggerVoiceInput() }
                            audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    onRequestPermission = { perm ->
                        generalPermLauncher.launch(perm)
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        activeVm?.refreshPermissions()
        activeVm?.refreshTelemetry()
    }
}

@Composable
private fun RuakRootShell(
    vm: AkViewModel,
    onRequestVoiceInput: () -> Unit,
    onRequestPermission: (String) -> Unit
) {
    val state by vm.uiState.collectAsState()
    val palette = akPalette()
    val snackbarHost = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHost.showSnackbar(msg)
            vm.consumeToast()
        }
    }

    if (state.screen == AkScreen.BOOT) {
        BootScreen(onEnter = { vm.navigate(AkScreen.HOME) })
        return
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            RuakDrawerSheet(
                currentRoute = state.activeRoute,
                onSelectRoute = { route ->
                    vm.navigateRoute(route)
                    scope.launch { drawerState.close() }
                },
                onReplayIntro = {
                    scope.launch { drawerState.close() }
                    vm.replayIntro()
                }
            )
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.voidBg)
        ) {
            AnimatedBackgroundCanvas(
                theme = state.settings.theme,
                intensity = state.settings.bgIntensity,
                lowPowerMode = state.settings.lowPowerMode,
                modifier = Modifier.fillMaxSize()
            )

            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                bottomBar = {
                    BottomDock(
                        current = state.screen,
                        isMenuOpen = drawerState.isOpen,
                        onSelectScreen = vm::navigate,
                        onOpenMenu = { scope.launch { drawerState.open() } }
                    )
                },
                snackbarHost = {
                    SnackbarHost(snackbarHost) { data ->
                        Snackbar(
                            snackbarData = data,
                            shape = AkShapes.Control,
                            containerColor = palette.chipFill,
                            contentColor = palette.textPrimary
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .imePadding()
                ) {
                    Crossfade(
                        targetState = state.activeRoute,
                        animationSpec = tween(220),
                        label = "ruak_route_crossfade"
                    ) { route ->
                        when (route) {
                            AkRoute.HOME_HUD -> HomeScreen(
                                state = state,
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onOpenApiSetup = { vm.navigateRoute(AkRoute.AI_ENGINE_SETUP) },
                                onModeSelect = vm::selectMode,
                                onToggleAutoTalk = vm::toggleAutoTalk,
                                onNavigate = vm::navigate,
                                onMicClick = onRequestVoiceInput,
                                onSendMessage = vm::sendUserMessage
                            )
                            AkRoute.MORPH_LAB, AkRoute.ENVIRONMENTS, AkRoute.VOICE_LAB -> StudioScreen(
                                state = state,
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onSelectTab = vm::selectStudioTab,
                                onSelectAvatar = vm::selectAvatar,
                                onSelectTheme = vm::selectTheme,
                                onIntensityChange = vm::updateBgIntensity,
                                onVoiceConfigChange = vm::updateVoiceConfig,
                                onTestVoice = vm::testVoice
                            )
                            AkRoute.TASK_TOOLS, AkRoute.NOTES_CHECKLISTS, AkRoute.ROUTINES -> CommandCoreScreen(
                                state = state,
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onNavigateRoute = vm::navigateRoute,
                                onPresetTimer = vm::setTimerDuration,
                                onToggleTimer = vm::toggleTimer,
                                onResetTimer = vm::resetTimer,
                                onSetAlarm = vm::setAlarm,
                                onSetSystemTimer = vm::setSystemTimer,
                                onSearchContacts = vm::searchContacts,
                                onCallTarget = vm::callTarget,
                                onToggleTorch = vm::toggleTorch,
                                onLaunchApp = vm::launchApp,
                                onAddTask = vm::addQuickTask,
                                onUpdateTask = vm::updateQuickTask,
                                onToggleTask = vm::toggleQuickTask,
                                onDeleteTask = vm::deleteQuickTask,
                                onAddRoutine = vm::addRoutine,
                                onToggleRoutine = vm::toggleRoutine,
                                onDeleteRoutine = vm::deleteRoutine,
                                onMediaVolumeChange = vm::setMediaVolume,
                                onRingVolumeChange = vm::setRingVolume,
                                onLockScreenNow = vm::lockScreenNow,
                                onOpenSettingsPanel = vm::openSettingsPanel,
                                onWebSearch = vm::openWebSearch,
                                onWhatsAppDraft = vm::openWhatsAppDraft,
                                onSmsDraft = vm::openSmsDraft
                            )
                            AkRoute.MEMORY_VAULT -> MemoryVaultScreen(
                                state = state,
                                onAddMemory = vm::addMemory,
                                onUpdateMemory = vm::updateMemory,
                                onDeleteMemory = vm::deleteMemory,
                                onTogglePin = vm::togglePinMemory
                            )
                            AkRoute.PERMISSIONS -> PermissionsScreen(
                                state = state,
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onRequestPermission = onRequestPermission
                            )
                            AkRoute.BACKGROUND_OVERLAY -> BackgroundOverlayScreen(
                                state = state,
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onToggleBgService = vm::toggleBackgroundService,
                                onToggleLockScreen = vm::toggleLockScreenMode,
                                onToggleOverlay = { vm.toggleFloatingOverlay() },
                                onToggleAutoBoot = vm::toggleAutoStartOnBoot,
                                onToggleKeepAwake = vm::toggleKeepScreenAwake
                            )
                            AkRoute.DEVELOPER_DOSSIER -> ArchitectDossierScreen()
                            AkRoute.AI_ENGINE_SETUP,
                            AkRoute.CONVERSATION_HISTORY,
                            AkRoute.PREFERENCES -> ModuleRouteScreen(
                                route = route,
                                state = state,
                                onBackHome = { vm.navigate(AkScreen.HOME) },
                                onSaveGeminiConfig = vm::saveGeminiConfig,
                                onClearGeminiKey = vm::clearGeminiKey,
                                onClearHistory = vm::clearConversationHistory,
                                onToggleAutoTalk = vm::toggleAutoTalk,
                                onToggleLowPower = vm::toggleLowPowerMode,
                                onReplayIntro = vm::replayIntro
                            )
                        }
                    }
                }
            }
        }
    }
}
