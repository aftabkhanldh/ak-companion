package com.aftabkhan.akcompanion

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aftabkhan.akcompanion.core.model.AkScreen
import com.aftabkhan.akcompanion.ui.components.AnimatedBackgroundCanvas
import com.aftabkhan.akcompanion.ui.components.BottomDock
import com.aftabkhan.akcompanion.ui.screens.ArchitectDossierScreen
import com.aftabkhan.akcompanion.ui.screens.BootScreen
import com.aftabkhan.akcompanion.ui.screens.CommandCoreScreen
import com.aftabkhan.akcompanion.ui.screens.HomeScreen
import com.aftabkhan.akcompanion.ui.screens.MemoryVaultScreen
import com.aftabkhan.akcompanion.ui.screens.StudioScreen
import com.aftabkhan.akcompanion.ui.state.AkViewModel
import com.aftabkhan.akcompanion.ui.theme.AkShapes
import com.aftabkhan.akcompanion.ui.theme.AkTheme
import com.aftabkhan.akcompanion.ui.theme.akPalette

class MainActivity : ComponentActivity() {

    private var pendingMicAction: (() -> Unit)? = null

    private val audioPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) pendingMicAction?.invoke()
        pendingMicAction = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        setContent {
            val vm: AkViewModel = viewModel(factory = AkViewModel.Factory(application as AkApplication))
            val uiState by vm.uiState.collectAsState()

            AkTheme(theme = uiState.settings.theme) {
                AkRootShell(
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
                    }
                )
            }
        }
    }
}

@Composable
private fun AkRootShell(
    vm: AkViewModel,
    onRequestVoiceInput: () -> Unit
) {
    val state by vm.uiState.collectAsState()
    val palette = akPalette()
    val snackbarHost = remember { SnackbarHostState() }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHost.showSnackbar(msg)
            vm.consumeToast()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.voidBg)
    ) {
        // Persistent clean atmospheric background (pauses in background)
        AnimatedBackgroundCanvas(
            theme = state.settings.theme,
            intensity = state.settings.bgIntensity,
            lowPowerMode = state.settings.lowPowerMode,
            modifier = Modifier.fillMaxSize()
        )

        if (state.screen == AkScreen.BOOT) {
            BootScreen(onComplete = { vm.navigate(AkScreen.HOME) })
        } else {
            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                bottomBar = {
                    BottomDock(
                        current = state.screen,
                        onSelect = vm::navigate
                    )
                },
                snackbarHost = {
                    SnackbarHost(snackbarHost) { data ->
                        Snackbar(
                            snackbarData = data,
                            shape = AkShapes.Control,
                            containerColor = palette.elevatedSurface,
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
                        targetState = state.screen,
                        animationSpec = tween(220),
                        label = "ak_screen_crossfade"
                    ) { target ->
                        when (target) {
                            AkScreen.HOME -> HomeScreen(
                                state = state,
                                onModeSelect = vm::selectMode,
                                onToggleAutoTalk = vm::toggleAutoTalk,
                                onMicClick = onRequestVoiceInput,
                                onSendMessage = vm::sendUserMessage
                            )
                            AkScreen.STUDIO -> StudioScreen(
                                state = state,
                                onSelectAvatar = vm::selectAvatar,
                                onSelectTheme = vm::selectTheme,
                                onIntensityChange = vm::updateBgIntensity,
                                onToggleLowPower = vm::toggleLowPowerMode,
                                onVoiceConfigChange = vm::updateVoiceConfig,
                                onTestVoice = vm::testVoice,
                                onSaveGeminiConfig = vm::saveGeminiConfig,
                                onClearGeminiKey = vm::clearGeminiKey
                            )
                            AkScreen.TASKS -> CommandCoreScreen(
                                state = state,
                                onPresetTimer = vm::setTimerDuration,
                                onToggleTimer = vm::toggleTimer,
                                onResetTimer = vm::resetTimer,
                                onSetAlarm = vm::setAlarm,
                                onDial = vm::dialTarget,
                                onToggleTorch = vm::toggleTorch,
                                onLaunchApp = vm::launchApp,
                                onAddTask = vm::addQuickTask,
                                onToggleTask = vm::toggleQuickTask,
                                onDeleteTask = vm::deleteQuickTask,
                                onVolumeChange = vm::setMediaVolume,
                                onOpenSettingsPanel = vm::openSettingsPanel,
                                onWebSearch = vm::openWebSearch,
                                onWhatsAppDraft = vm::openWhatsAppDraft,
                                onSmsDraft = vm::openSmsDraft
                            )
                            AkScreen.VAULT -> MemoryVaultScreen(
                                state = state,
                                onAddMemory = vm::addMemory,
                                onUpdateMemory = vm::updateMemory,
                                onDeleteMemory = vm::deleteMemory,
                                onTogglePin = vm::togglePinMemory
                            )
                            AkScreen.DOSSIER -> ArchitectDossierScreen()
                            AkScreen.BOOT -> Unit
                        }
                    }
                }
            }
        }
    }
}
