package com.aftabkhan.akcompanion

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aftabkhan.akcompanion.core.model.AkRoute
import com.aftabkhan.akcompanion.core.model.AkScreen
import com.aftabkhan.akcompanion.core.model.VoiceState
import com.aftabkhan.akcompanion.core.system.RuakForegroundService
import com.aftabkhan.akcompanion.core.system.RuakRuntimeBus
import com.aftabkhan.akcompanion.ui.components.AnimatedBackgroundCanvas
import com.aftabkhan.akcompanion.ui.components.BottomDock
import com.aftabkhan.akcompanion.ui.components.RuakDrawerSheet
import com.aftabkhan.akcompanion.ui.screens.AiEngineScreen
import com.aftabkhan.akcompanion.ui.screens.ArchitectDossierScreen
import com.aftabkhan.akcompanion.ui.screens.BackgroundOverlayScreen
import com.aftabkhan.akcompanion.ui.screens.BootScreen
import com.aftabkhan.akcompanion.ui.screens.CommandCoreScreen
import com.aftabkhan.akcompanion.ui.screens.ConversationHistoryScreen
import com.aftabkhan.akcompanion.ui.screens.HomeScreen
import com.aftabkhan.akcompanion.ui.screens.MemoryVaultScreen
import com.aftabkhan.akcompanion.ui.screens.PermissionsScreen
import com.aftabkhan.akcompanion.ui.screens.PreferencesScreen
import com.aftabkhan.akcompanion.ui.screens.StudioScreen
import com.aftabkhan.akcompanion.ui.state.AkViewModel
import com.aftabkhan.akcompanion.ui.theme.AkShapes
import com.aftabkhan.akcompanion.ui.theme.AkTheme
import com.aftabkhan.akcompanion.ui.theme.akPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    private var pendingMicAction: (() -> Unit)? = null
    private var activeVm: AkViewModel? = null

    private val audioPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        activeVm?.refreshPermissions()
        if (granted) pendingMicAction?.invoke()
        pendingMicAction = null
    }

    private val exportBackupLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val vm = activeVm ?: return@registerForActivityResult
        if (uri == null) return@registerForActivityResult
        lifecycleScope.launch(Dispatchers.IO) {
            runCatching {
                val json = vm.exportBackupJson()
                contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
            }.onSuccess {
                vm.showToast("Backup exported")
            }.onFailure {
                vm.showToast("Export failed")
            }
        }
    }

    private val importBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        val vm = activeVm ?: return@registerForActivityResult
        if (uri == null) return@registerForActivityResult
        lifecycleScope.launch(Dispatchers.IO) {
            runCatching {
                val raw = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                vm.importBackupJson(raw)
            }.onFailure {
                vm.showToast("Could not read backup file")
            }
        }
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

            LaunchedEffect(Unit) {
                handleWakeIntent(intent, vm)
            }

            LaunchedEffect(uiState.settings.lockScreenMode, uiState.settings.wakeWordEnabled) {
                val showLocked = uiState.settings.lockScreenMode || uiState.settings.wakeWordEnabled
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                        setShowWhenLocked(showLocked)
                        setTurnScreenOn(showLocked)
                    } else {
                        @Suppress("DEPRECATION")
                        if (showLocked) {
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
            }

            LaunchedEffect(uiState.settings.keepScreenAwake, uiState.screen) {
                runCatching {
                    val keepOn = uiState.settings.keepScreenAwake && uiState.screen == AkScreen.HOME
                    if (keepOn) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            AkTheme(theme = uiState.settings.theme) {
                RuakRootShell(
                    vm = vm,
                    onRequestVoiceInput = {
                        val hasPerm = runCatching {
                            ContextCompat.checkSelfPermission(
                                this,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                        }.getOrDefault(false)
                        if (hasPerm) {
                            vm.triggerVoiceInput()
                        } else {
                            pendingMicAction = { vm.triggerVoiceInput() }
                            runCatching { audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                        }
                    },
                    onUnlockVault = { authenticateVault(vm) },
                    onExportBackup = { runCatching { exportBackupLauncher.launch("ruak-backup.json") } },
                    onImportBackup = { runCatching { importBackupLauncher.launch(arrayOf("application/json", "text/plain")) } },
                    onExitApp = { finish() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        activeVm?.let { handleWakeIntent(intent, it) }
    }

    override fun onResume() {
        super.onResume()
        RuakRuntimeBus.setAppInForeground(true)
    }

    override fun onPause() {
        RuakRuntimeBus.setAppInForeground(false)
        super.onPause()
    }

    private fun handleWakeIntent(intent: Intent?, vm: AkViewModel) {
        if (intent?.getBooleanExtra(RuakForegroundService.EXTRA_WAKE_TRIGGERED, false) == true) {
            val cmd = intent.getStringExtra(RuakForegroundService.EXTRA_WAKE_COMMAND)
            intent.removeExtra(RuakForegroundService.EXTRA_WAKE_TRIGGERED)
            intent.removeExtra(RuakForegroundService.EXTRA_WAKE_COMMAND)
            vm.handleWakeTrigger(cmd)
        }
    }

    private fun authenticateVault(vm: AkViewModel) {
        runCatching {
            val manager = BiometricManager.from(this)
            val authenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
            val status = manager.canAuthenticate(authenticators)
            if (status != BiometricManager.BIOMETRIC_SUCCESS) {
                vm.setVaultUnlocked(true)
                vm.showToast("No device lock enrolled — Vault opened")
                return
            }
            val executor = ContextCompat.getMainExecutor(this)
            val prompt = BiometricPrompt(
                this,
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        vm.setVaultUnlocked(true)
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        vm.showToast(errString.toString())
                    }
                }
            )
            val info = BiometricPrompt.PromptInfo.Builder()
                .setTitle("Unlock Memory Vault")
                .setSubtitle("Verify your identity to access saved memories")
                .setAllowedAuthenticators(authenticators)
                .build()
            prompt.authenticate(info)
        }.onFailure {
            vm.setVaultUnlocked(true)
            vm.showToast("Authentication unavailable — Vault opened")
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
    onUnlockVault: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onExitApp: () -> Unit
) {
    val state by vm.uiState.collectAsState()
    val palette = akPalette()
    val snackbarHost = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var lastBackPressMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHost.showSnackbar(msg)
            vm.consumeToast()
        }
    }

    if (state.screen == AkScreen.BOOT) {
        BackHandler {
            val now = System.currentTimeMillis()
            if (now - lastBackPressMs < 2000L) onExitApp()
            else {
                lastBackPressMs = now
                vm.showToast("Press back again to exit RUAK")
            }
        }
        BootScreen(onEnter = { vm.navigate(AkScreen.HOME) })
        return
    }

    // Hierarchical Back Button Handler:
    // ModalBottomSheet/AlertDialog dismiss natively first -> Close Drawer -> Pop sub-route -> Return Home -> 2s Double-Back Exit
    BackHandler {
        when {
            drawerState.isOpen -> {
                scope.launch { drawerState.close() }
            }
            state.activeRoute == AkRoute.NOTES_CHECKLISTS || state.activeRoute == AkRoute.ROUTINES -> {
                vm.navigateRoute(AkRoute.TASK_TOOLS)
            }
            state.activeRoute != AkRoute.HOME_HUD -> {
                vm.navigateRoute(AkRoute.HOME_HUD)
            }
            else -> {
                val now = System.currentTimeMillis()
                if (now - lastBackPressMs < 2000L) {
                    onExitApp()
                } else {
                    lastBackPressMs = now
                    vm.showToast("Press back again to exit RUAK")
                }
            }
        }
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
                        currentRoute = state.activeRoute,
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
                                onCoreTap = {
                                    if (state.voiceState == VoiceState.SPEAKING) {
                                        vm.interruptAndListen()
                                    }
                                },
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
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onUnlockVault = onUnlockVault,
                                onAddMemory = vm::addMemory,
                                onUpdateMemory = vm::updateMemory,
                                onDeleteMemory = vm::deleteMemory,
                                onTogglePin = vm::togglePinMemory
                            )
                            AkRoute.CONVERSATION_HISTORY -> ConversationHistoryScreen(
                                state = state,
                                onBackHome = { vm.navigateRoute(AkRoute.HOME_HUD) },
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onContinueSession = vm::continueChatSession,
                                onDeleteSession = vm::deleteChatSession,
                                onShowToast = vm::showToast
                            )
                            AkRoute.AI_ENGINE_SETUP -> AiEngineScreen(
                                state = state,
                                onBackHome = { vm.navigateRoute(AkRoute.HOME_HUD) },
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onSelectActiveProvider = vm::setActiveAiProvider,
                                onToggleAutoFallbackTp = vm::toggleAutoFallbackToThirdParty,
                                onToggleSmartFallback429 = vm::toggleSmartFallback429,
                                onAddGeminiKey = vm::addGeminiKey,
                                onRemoveGeminiKey = vm::removeGeminiKey,
                                onPromoteGeminiKey = vm::promoteGeminiKey,
                                onClearAllGeminiKeys = vm::clearAllGeminiKeys,
                                onSaveGeminiModel = vm::saveGeminiModel,
                                onRefreshGeminiModels = vm::refreshGeminiModels,
                                onTestGeminiConnection = vm::testGeminiConnection,
                                onSaveThirdPartyProfile = vm::saveThirdPartyProfile,
                                onSelectThirdPartyProfile = vm::selectThirdPartyProfile,
                                onDeleteThirdPartyProfile = vm::deleteThirdPartyProfile,
                                onFetchThirdPartyModels = vm::fetchThirdPartyModels,
                                onTestThirdPartyConnection = vm::testThirdPartyConnection
                            )
                            AkRoute.PERMISSIONS -> PermissionsScreen(
                                state = state,
                                onBackHome = { vm.navigateRoute(AkRoute.HOME_HUD) },
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onRefreshPermissions = vm::refreshPermissions,
                                onShowToast = vm::showToast
                            )
                            AkRoute.BACKGROUND_OVERLAY -> BackgroundOverlayScreen(
                                state = state,
                                onBackHome = { vm.navigateRoute(AkRoute.HOME_HUD) },
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onToggleBgService = vm::toggleBackgroundService,
                                onToggleWakeWord = vm::toggleWakeWord,
                                onToggleLockScreen = vm::toggleLockScreenMode,
                                onToggleOverlay = { vm.toggleFloatingOverlay() },
                                onToggleAutoBoot = vm::toggleAutoStartOnBoot,
                                onToggleKeepAwake = vm::toggleKeepScreenAwake
                            )
                            AkRoute.PREFERENCES -> PreferencesScreen(
                                state = state,
                                onBackHome = { vm.navigateRoute(AkRoute.HOME_HUD) },
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onReplayIntro = vm::replayIntro,
                                onToggleShowTranscript = vm::toggleShowLiveTranscript,
                                onToggleHaptics = vm::toggleHapticFeedback,
                                onToggleBiometricLock = vm::toggleBiometricVaultLock,
                                onToggleLowPower = vm::toggleLowPowerMode,
                                onExportJson = onExportBackup,
                                onImportJson = onImportBackup,
                                onClearHistory = vm::clearConversationHistory
                            )
                            AkRoute.DEVELOPER_DOSSIER -> ArchitectDossierScreen(
                                onBackHome = { vm.navigateRoute(AkRoute.HOME_HUD) },
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onShowToast = vm::showToast
                            )
                        }
                    }
                }
            }
        }
    }
}
