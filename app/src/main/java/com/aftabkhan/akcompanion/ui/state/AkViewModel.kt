package com.aftabkhan.akcompanion.ui.state

import android.speech.SpeechRecognizer
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aftabkhan.akcompanion.AkApplication
import com.aftabkhan.akcompanion.core.ai.AiGenerationResult
import com.aftabkhan.akcompanion.core.ai.AiResponseParser
import com.aftabkhan.akcompanion.core.ai.AkPersonaEngine
import com.aftabkhan.akcompanion.core.ai.AllRateLimitedException
import com.aftabkhan.akcompanion.core.ai.CommandParser
import com.aftabkhan.akcompanion.core.ai.GeminiClient
import com.aftabkhan.akcompanion.core.ai.ParsedCommand
import com.aftabkhan.akcompanion.core.ai.ThirdPartyApiClient
import com.aftabkhan.akcompanion.core.data.local.ChatSessionEntity
import com.aftabkhan.akcompanion.core.data.local.MemoryEntity
import com.aftabkhan.akcompanion.core.data.local.RoutineEntity
import com.aftabkhan.akcompanion.core.data.local.TaskNoteEntity
import com.aftabkhan.akcompanion.core.data.prefs.AkSettingsState
import com.aftabkhan.akcompanion.core.data.repository.ChatSessionRepository
import com.aftabkhan.akcompanion.core.model.ActionFeedback
import com.aftabkhan.akcompanion.core.model.AiAction
import com.aftabkhan.akcompanion.core.model.AiProviderType
import com.aftabkhan.akcompanion.core.model.AkRoute
import com.aftabkhan.akcompanion.core.model.AkScreen
import com.aftabkhan.akcompanion.core.model.AvatarType
import com.aftabkhan.akcompanion.core.model.ChatMessage
import com.aftabkhan.akcompanion.core.model.CompanionMode
import com.aftabkhan.akcompanion.core.model.ContactEntry
import com.aftabkhan.akcompanion.core.model.DeviceTelemetry
import com.aftabkhan.akcompanion.core.model.DeviceVoiceInfo
import com.aftabkhan.akcompanion.core.model.VoiceEngineMode
import com.aftabkhan.akcompanion.core.system.OverlayAction
import com.aftabkhan.akcompanion.core.system.RuakRuntimeBus
import com.aftabkhan.akcompanion.core.voice.GeminiStudioTtsPlayer
import com.aftabkhan.akcompanion.core.voice.RuakWakeWordEngine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import com.aftabkhan.akcompanion.core.model.EnvironmentTheme
import com.aftabkhan.akcompanion.core.model.GeminiKeyEntry
import com.aftabkhan.akcompanion.core.model.LaunchableApp
import com.aftabkhan.akcompanion.core.model.MemoryCategories
import com.aftabkhan.akcompanion.core.model.StudioTab
import com.aftabkhan.akcompanion.core.model.ThirdPartyPreset
import com.aftabkhan.akcompanion.core.model.ThirdPartyProfile
import com.aftabkhan.akcompanion.core.model.VoiceConfig
import com.aftabkhan.akcompanion.core.model.VoiceState
import com.aftabkhan.akcompanion.core.system.PermissionsSnapshot
import com.aftabkhan.akcompanion.core.system.RuakForegroundService
import com.aftabkhan.akcompanion.core.system.RuakOverlayService
import com.aftabkhan.akcompanion.core.system.SystemAccessHelper
import com.aftabkhan.akcompanion.core.tasks.FocusTimerController
import com.aftabkhan.akcompanion.core.tasks.FocusTimerState
import com.aftabkhan.akcompanion.core.tasks.RuakActionExecutor
import com.aftabkhan.akcompanion.core.voice.SpeechController
import com.aftabkhan.akcompanion.core.voice.TtsController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class AkUiState(
    val screen: AkScreen = AkScreen.BOOT,
    val activeRoute: AkRoute = AkRoute.HOME_HUD,
    val studioTab: StudioTab = StudioTab.AVATARS,
    val settings: AkSettingsState = AkSettingsState(),
    val voiceState: VoiceState = VoiceState.IDLE,
    val audioLevel: Float = 0f,
    val hasGeminiKey: Boolean = false,
    val hasActiveAiKey: Boolean = false,
    val geminiKeyEntries: List<GeminiKeyEntry> = emptyList(),
    val thirdPartyProfilesWithKeys: List<ThirdPartyProfile> = emptyList(),
    val aiConnectionStatus: String = "KEY_REQUIRED", // KEY_REQUIRED | CONNECTED | ERROR | SAVED
    val aiConnectionDetail: String = "",
    val isTestingAi: Boolean = false,
    val isFetchingModels: Boolean = false,
    val lastActionFeedback: ActionFeedback? = null,
    val vaultUnlocked: Boolean = false,
    val openChatRequestId: Int = 0,
    val chatMessages: List<ChatMessage> = emptyList(),
    val chatSessions: List<ChatSessionEntity> = emptyList(),
    val memories: List<MemoryEntity> = emptyList(),
    val quickTasks: List<TaskNoteEntity> = emptyList(),
    val routines: List<RoutineEntity> = emptyList(),
    val contacts: List<ContactEntry> = emptyList(),
    val telemetry: DeviceTelemetry = DeviceTelemetry(),
    val permissions: PermissionsSnapshot = PermissionsSnapshot(),
    val installedApps: List<LaunchableApp> = emptyList(),
    val torchEnabled: Boolean = false,
    val isWakeWordReady: Boolean = false,
    val lastVoiceOutputLabel: String = "",
    val availableDeviceVoices: List<DeviceVoiceInfo> = emptyList(),
    val timerState: FocusTimerState = FocusTimerState(),
    val toastMessage: String? = null
)

class AkViewModel(private val app: AkApplication) : ViewModel() {

    private val gemini = GeminiClient()
    private val thirdParty = ThirdPartyApiClient()
    private val speech = SpeechController(app)
    private val tts = TtsController(app)
    private val studioTts = GeminiStudioTtsPlayer()
    private val focusTimer = FocusTimerController(viewModelScope)

    private var activeSessionId: String = "ses_${UUID.randomUUID()}"
    private var activeSessionCreatedAt: Long = System.currentTimeMillis()
    private var autoTalkLoopJob: Job? = null
    private var voiceTurnToken: Int = 0
    private var consecutiveSilentRetries: Int = 0

    private val _uiState = MutableStateFlow(
        run {
            val hasGem = app.secureKeyStore.hasGeminiKey()
            AkUiState(
                hasGeminiKey = hasGem,
                hasActiveAiKey = hasGem,
                geminiKeyEntries = app.secureKeyStore.getGeminiKeyEntries(),
                aiConnectionStatus = if (hasGem) "SAVED" else "KEY_REQUIRED",
                aiConnectionDetail = if (hasGem) "Tap Test Connection to verify live access." else "Add a Gemini or 3rd-party API key to enable live replies.",
                telemetry = app.taskExecutor.readTelemetry(),
                permissions = SystemAccessHelper.snapshot(app),
                torchEnabled = app.taskExecutor.isTorchEnabled()
            )
        }
    )
    val uiState: StateFlow<AkUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            app.preferences.settingsFlow.collect { s ->
                _uiState.update { cur ->
                    val profilesWithKeys = enrichProfiles(s.thirdPartyProfiles)
                    val hasActive = computeHasActiveKey(s.activeAiProvider, profilesWithKeys, s.activeThirdPartyProfileId)
                    cur.copy(
                        settings = s,
                        thirdPartyProfilesWithKeys = profilesWithKeys,
                        hasGeminiKey = app.secureKeyStore.hasGeminiKey(),
                        hasActiveAiKey = hasActive,
                        geminiKeyEntries = app.secureKeyStore.getGeminiKeyEntries(
                            activeId = gemini.lastActiveKeyId,
                            cooldownMap = gemini.getCooldownSnapshot(),
                            invalidIds = gemini.getInvalidSnapshot()
                        )
                    )
                }
            }
        }
        viewModelScope.launch {
            app.memoryRepository.observeMemories().collect { list ->
                _uiState.update { it.copy(memories = list) }
            }
        }
        viewModelScope.launch {
            app.taskNoteRepository.observeTasks().collect { list ->
                _uiState.update { it.copy(quickTasks = list) }
            }
        }
        viewModelScope.launch {
            app.routineRepository.observeRoutines().collect { list ->
                _uiState.update { it.copy(routines = list) }
            }
        }
        viewModelScope.launch {
            app.chatSessionRepository.observeSessions().collect { list ->
                _uiState.update { it.copy(chatSessions = list) }
            }
        }
        viewModelScope.launch {
            speech.rmsLevel.collect { rms ->
                _uiState.update { it.copy(audioLevel = rms) }
                RuakRuntimeBus.setOrbAudioLevel(rms)
            }
        }
        viewModelScope.launch {
            tts.availableVoices.collect { list ->
                _uiState.update { it.copy(availableDeviceVoices = list) }
            }
        }
        viewModelScope.launch {
            RuakRuntimeBus.wakeReady.collect { ready ->
                _uiState.update { it.copy(isWakeWordReady = ready) }
            }
        }
        viewModelScope.launch {
            _uiState.map { it.voiceState }.distinctUntilChanged().collect { vs ->
                RuakRuntimeBus.setOrbState(vs)
                RuakRuntimeBus.setWakePausedForAppVoice(vs != VoiceState.IDLE && vs != VoiceState.CALM)
            }
        }
        viewModelScope.launch {
            RuakRuntimeBus.wakeEvents.collect { ev ->
                handleWakeTrigger(ev.commandAfterWake)
            }
        }
        viewModelScope.launch {
            RuakRuntimeBus.overlayActionEvents.collect { act ->
                when (act) {
                    OverlayAction.MIC -> {
                        _uiState.update { it.copy(screen = AkScreen.HOME, activeRoute = AkRoute.HOME_HUD) }
                        interruptAndListen()
                    }
                    OverlayAction.TORCH -> _uiState.update { it.copy(torchEnabled = app.taskExecutor.isTorchEnabled()) }
                    OverlayAction.HIDE_ORB -> viewModelScope.launch { app.preferences.setFloatingOverlayEnabled(false) }
                    else -> Unit
                }
            }
        }
        viewModelScope.launch {
            focusTimer.state.collect { ts ->
                _uiState.update { it.copy(timerState = ts) }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            val apps = app.taskExecutor.getPopularInstalledApps()
            _uiState.update { it.copy(installedApps = apps) }
        }
        viewModelScope.launch {
            while (true) {
                delay(15_000L)
                refreshTelemetry()
                refreshKeyHealthBadges()
            }
        }
    }

    private fun enrichProfiles(raw: List<ThirdPartyProfile>): List<ThirdPartyProfile> =
        raw.map { p ->
            val key = app.secureKeyStore.getThirdPartyKey(p.id)
            p.copy(hasKey = key.isNotBlank(), maskedKey = if (key.isNotBlank()) app.secureKeyStore.maskKey(key) else "")
        }

    private fun computeHasActiveKey(
        provider: AiProviderType,
        profiles: List<ThirdPartyProfile>,
        activeTpId: String
    ): Boolean {
        return when (provider) {
            AiProviderType.GEMINI -> app.secureKeyStore.hasGeminiKey()
            AiProviderType.THIRD_PARTY -> {
                val active = profiles.firstOrNull { it.id == activeTpId } ?: profiles.firstOrNull()
                active != null && active.hasKey && active.baseUrl.isNotBlank() && active.model.isNotBlank()
            }
        }
    }

    private fun refreshKeyHealthBadges() {
        val s = _uiState.value.settings
        val profiles = enrichProfiles(s.thirdPartyProfiles)
        val hasGem = app.secureKeyStore.hasGeminiKey()
        val hasActive = computeHasActiveKey(s.activeAiProvider, profiles, s.activeThirdPartyProfileId)
        _uiState.update {
            it.copy(
                hasGeminiKey = hasGem,
                hasActiveAiKey = hasActive,
                thirdPartyProfilesWithKeys = profiles,
                geminiKeyEntries = app.secureKeyStore.getGeminiKeyEntries(
                    activeId = gemini.lastActiveKeyId,
                    cooldownMap = gemini.getCooldownSnapshot(),
                    invalidIds = gemini.getInvalidSnapshot()
                )
            )
        }
    }

    fun navigate(screen: AkScreen) {
        val route = when (screen) {
            AkScreen.HOME -> AkRoute.HOME_HUD
            AkScreen.STUDIO -> AkRoute.MORPH_LAB
            AkScreen.TASKS -> AkRoute.TASK_TOOLS
            AkScreen.VAULT -> AkRoute.MEMORY_VAULT
            AkScreen.DOSSIER -> AkRoute.DEVELOPER_DOSSIER
            AkScreen.BOOT -> AkRoute.HOME_HUD
        }
        _uiState.update { it.copy(screen = screen, activeRoute = route) }
        refreshTelemetry()
        refreshPermissions()
    }

    fun navigateRoute(route: AkRoute) {
        val targetScreen = when (route) {
            AkRoute.HOME_HUD -> AkScreen.HOME
            AkRoute.MORPH_LAB, AkRoute.ENVIRONMENTS, AkRoute.VOICE_LAB -> AkScreen.STUDIO
            AkRoute.TASK_TOOLS, AkRoute.NOTES_CHECKLISTS, AkRoute.ROUTINES -> AkScreen.TASKS
            AkRoute.MEMORY_VAULT -> AkScreen.VAULT
            AkRoute.DEVELOPER_DOSSIER -> AkScreen.DOSSIER
            else -> _uiState.value.screen
        }
        val tab = when (route) {
            AkRoute.ENVIRONMENTS -> StudioTab.THEMES
            AkRoute.VOICE_LAB -> StudioTab.VOICE
            AkRoute.MORPH_LAB -> StudioTab.AVATARS
            else -> _uiState.value.studioTab
        }
        _uiState.update { it.copy(screen = targetScreen, activeRoute = route, studioTab = tab) }
        refreshTelemetry()
        refreshPermissions()
    }

    fun selectStudioTab(tab: StudioTab) {
        val route = when (tab) {
            StudioTab.AVATARS -> AkRoute.MORPH_LAB
            StudioTab.THEMES -> AkRoute.ENVIRONMENTS
            StudioTab.VOICE -> AkRoute.VOICE_LAB
        }
        _uiState.update { it.copy(studioTab = tab, activeRoute = route) }
    }

    fun replayIntro() {
        _uiState.update { it.copy(screen = AkScreen.BOOT, activeRoute = AkRoute.HOME_HUD) }
    }

    fun refreshTelemetry() {
        _uiState.update { it.copy(telemetry = app.taskExecutor.readTelemetry()) }
    }

    fun refreshPermissions() {
        _uiState.update { it.copy(permissions = SystemAccessHelper.snapshot(app)) }
    }

    fun searchContacts(query: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val hits = app.taskExecutor.searchContacts(query)
            _uiState.update { it.copy(contacts = hits) }
        }
    }

    fun selectMode(mode: CompanionMode) {
        viewModelScope.launch { app.preferences.setMode(mode) }
        showToast("${mode.label.lowercase().replaceFirstChar { it.uppercase() }} mode active")
    }

    fun selectAvatar(avatar: AvatarType) {
        viewModelScope.launch { app.preferences.setAvatar(avatar) }
        showToast("${avatar.displayName} activated")
    }

    fun selectTheme(theme: EnvironmentTheme) {
        viewModelScope.launch { app.preferences.setTheme(theme) }
        showToast("${theme.displayName} applied")
    }

    fun updateBgIntensity(value: Float) {
        viewModelScope.launch { app.preferences.setBgIntensity(value) }
    }

    fun updateVoiceConfig(config: VoiceConfig) {
        viewModelScope.launch { app.preferences.setVoiceConfig(config) }
        tts.refreshDeviceVoices(config.localeTag)
        tts.selectBestVoice(config.localeTag, config.preferredDeviceVoice)
    }

    fun toggleAutoTalk() {
        val next = !_uiState.value.settings.autoTalk
        viewModelScope.launch { app.preferences.setAutoTalk(next) }
        if (!next) {
            autoTalkLoopJob?.cancel()
            speech.stop()
            tts.stop()
            studioTts.stop()
            resetIdleState()
        }
        showToast(if (next) "Hands-Free enabled" else "Hands-Free disabled")
    }

    /* Background & Overlay Toggles */
    fun toggleBackgroundService() {
        val next = !_uiState.value.settings.bgServiceEnabled
        if (next) {
            val ok = RuakForegroundService.start(app, enableWakeWord = _uiState.value.settings.wakeWordEnabled)
            if (ok) {
                viewModelScope.launch { app.preferences.setBgServiceEnabled(true) }
                showToast("Background service started")
            } else {
                viewModelScope.launch { app.preferences.setBgServiceEnabled(false) }
                showToast("Unable to start background service. Check Battery & Notification settings.")
            }
        } else {
            RuakForegroundService.stop(app)
            viewModelScope.launch {
                app.preferences.setBgServiceEnabled(false)
                app.preferences.setWakeWordEnabled(false)
            }
            showToast("Background service stopped")
        }
    }

    fun toggleWakeWord() {
        val next = !_uiState.value.settings.wakeWordEnabled
        if (next) {
            if (!SystemAccessHelper.snapshot(app).microphone) {
                showToast("Grant Microphone permission first")
                return
            }
            val ok = RuakForegroundService.start(app, enableWakeWord = true)
            if (ok) {
                viewModelScope.launch {
                    app.preferences.setBgServiceEnabled(true)
                    app.preferences.setWakeWordEnabled(true)
                }
                showToast("Always-On Wake Word active")
            } else {
                showToast("Unable to start wake word listener. Check Battery & Notification settings.")
            }
        } else {
            viewModelScope.launch { app.preferences.setWakeWordEnabled(false) }
            if (_uiState.value.settings.bgServiceEnabled) {
                RuakForegroundService.start(app, enableWakeWord = false)
            } else {
                RuakForegroundService.stop(app)
            }
            showToast("Wake word paused")
        }
    }

    fun handleWakeTrigger(commandAfterWake: String?) {
        _uiState.update { it.copy(screen = AkScreen.HOME, activeRoute = AkRoute.HOME_HUD) }
        val cmd = commandAfterWake?.trim().orEmpty()
        if (cmd.isNotEmpty()) {
            sendUserMessage(cmd, fromVoice = true)
        } else {
            autoTalkLoopJob?.cancel()
            val token = ++voiceTurnToken
            val (replyText, speakText) = RuakWakeWordEngine.instantWakeReply()
            appendChat(fromUser = false, text = replyText, mode = _uiState.value.settings.mode)
            speakResponse(replyText, speakText, token, listenAfterDone = true)
        }
    }

    fun toggleLockScreenMode() {
        val next = !_uiState.value.settings.lockScreenMode
        viewModelScope.launch { app.preferences.setLockScreenMode(next) }
        showToast(if (next) "Lock-screen mode enabled" else "Lock-screen mode disabled")
    }

    fun toggleFloatingOverlay(): Boolean {
        val next = !_uiState.value.settings.floatingOverlayEnabled
        if (next && !SystemAccessHelper.snapshot(app).overlay) {
            SystemAccessHelper.openOverlaySettings(app) { msg -> showToast(msg) }
            showToast("Allow overlay access first")
            return false
        }
        if (next) {
            val ok = RuakOverlayService.start(app)
            if (ok) {
                viewModelScope.launch { app.preferences.setFloatingOverlayEnabled(true) }
                showToast("Floating Core Orb enabled")
                return true
            } else {
                viewModelScope.launch { app.preferences.setFloatingOverlayEnabled(false) }
                showToast("Unable to display floating overlay on this device")
                return false
            }
        } else {
            RuakOverlayService.stop(app)
            viewModelScope.launch { app.preferences.setFloatingOverlayEnabled(false) }
            showToast("Floating Core Orb disabled")
            return true
        }
    }

    fun toggleAutoStartOnBoot() {
        val next = !_uiState.value.settings.autoStartOnBoot
        viewModelScope.launch { app.preferences.setAutoStartOnBoot(next) }
        showToast(if (next) "Auto-start on boot enabled" else "Auto-start on boot disabled")
    }

    fun toggleKeepScreenAwake() {
        val next = !_uiState.value.settings.keepScreenAwake
        viewModelScope.launch { app.preferences.setKeepScreenAwake(next) }
        showToast(if (next) "Screen will stay awake on Home" else "Default screen timeout restored")
    }

    fun toggleLowPowerMode() {
        val next = !_uiState.value.settings.lowPowerMode
        viewModelScope.launch { app.preferences.setLowPowerMode(next) }
    }

    fun toggleShowLiveTranscript() {
        val next = !_uiState.value.settings.showLiveTranscript
        viewModelScope.launch { app.preferences.setShowLiveTranscript(next) }
    }

    fun toggleHapticFeedback() {
        val next = !_uiState.value.settings.hapticFeedback
        viewModelScope.launch { app.preferences.setHapticFeedback(next) }
    }

    fun toggleBiometricVaultLock() {
        val next = !_uiState.value.settings.biometricVaultLock
        viewModelScope.launch { app.preferences.setBiometricVaultLock(next) }
        _uiState.update { it.copy(vaultUnlocked = !next) }
        showToast(if (next) "Vault biometric lock enabled" else "Vault lock disabled")
    }

    fun setVaultUnlocked(unlocked: Boolean) {
        _uiState.update { it.copy(vaultUnlocked = unlocked) }
    }

    fun toggleSmartFallback429() {
        val next = !_uiState.value.settings.smartFallback429
        viewModelScope.launch { app.preferences.setSmartFallback429(next) }
    }

    fun toggleAutoFallbackToThirdParty() {
        val next = !_uiState.value.settings.autoFallbackToThirdParty
        viewModelScope.launch { app.preferences.setAutoFallbackToThirdParty(next) }
    }

    fun setActiveAiProvider(provider: AiProviderType) {
        viewModelScope.launch { app.preferences.setActiveAiProvider(provider) }
        val profiles = enrichProfiles(_uiState.value.settings.thirdPartyProfiles)
        val hasActive = computeHasActiveKey(provider, profiles, _uiState.value.settings.activeThirdPartyProfileId)
        _uiState.update {
            it.copy(
                hasActiveAiKey = hasActive,
                aiConnectionStatus = if (hasActive) "SAVED" else "KEY_REQUIRED",
                aiConnectionDetail = if (hasActive) "${provider.label} active. Tap Test Connection to verify." else "Add an API key for ${provider.label}."
            )
        }
        showToast("Active engine: ${provider.label}")
    }

    fun lockScreenNow() {
        showToast(SystemAccessHelper.lockScreenNow(app))
    }

    /* ========================================================================
       GEMINI DIRECT (MULTI-KEY + AUTO-DISCOVERY)
       ======================================================================== */
    fun addGeminiKey(apiKey: String, label: String = "") {
        val res = app.secureKeyStore.addOrUpdateGeminiKey(apiKey, label)
        res.onSuccess { added ->
            gemini.clearHealthForKey(added.id)
            refreshKeyHealthBadges()
            _uiState.update {
                it.copy(
                    aiConnectionStatus = "SAVED",
                    aiConnectionDetail = "Saved ${added.label}. Tap Test Connection or Refresh Live Models."
                )
            }
            showToast("${added.label} saved")
        }.onFailure { err ->
            showToast(err.message ?: "Could not save key")
        }
    }

    fun removeGeminiKey(id: String) {
        app.secureKeyStore.removeGeminiKey(id)
        gemini.clearHealthForKey(id)
        refreshKeyHealthBadges()
        val hasGem = app.secureKeyStore.hasGeminiKey()
        if (!hasGem && _uiState.value.settings.activeAiProvider == AiProviderType.GEMINI) {
            _uiState.update {
                it.copy(
                    aiConnectionStatus = "KEY_REQUIRED",
                    aiConnectionDetail = "Add a Gemini API key to enable live replies."
                )
            }
        }
        showToast("Key removed")
    }

    fun promoteGeminiKey(id: String) {
        app.secureKeyStore.promoteGeminiKey(id)
        gemini.clearHealthForKey(id)
        refreshKeyHealthBadges()
        showToast("Primary key updated")
    }

    fun clearAllGeminiKeys() {
        app.secureKeyStore.clearAllGeminiKeys()
        gemini.clearHealthState()
        refreshKeyHealthBadges()
        _uiState.update {
            it.copy(
                aiConnectionStatus = if (_uiState.value.hasActiveAiKey) "SAVED" else "KEY_REQUIRED",
                aiConnectionDetail = "Gemini keys cleared."
            )
        }
        showToast("All Gemini keys cleared")
    }

    fun saveGeminiModel(model: String) {
        val clean = GeminiClient.normalizeModelId(model)
        viewModelScope.launch { app.preferences.setGeminiModel(clean) }
        showToast("Gemini model set to $clean")
    }

    fun refreshGeminiModels(apiKeyOverride: String = "") {
        val key = apiKeyOverride.trim().ifBlank { app.secureKeyStore.getGeminiApiKey() }
        if (key.isBlank()) {
            showToast("Add a Gemini API key first")
            return
        }
        _uiState.update { it.copy(isFetchingModels = true) }
        viewModelScope.launch {
            val res = gemini.discoverModelsWithTts(key)
            res.onSuccess { disc ->
                val list = disc.chatModels
                app.preferences.setCachedGeminiModels(list)
                if (disc.ttsModels.isNotEmpty()) {
                    app.preferences.setCachedTtsModels(disc.ttsModels)
                    app.preferences.setActiveTtsModel(disc.ttsModels.first())
                }
                val current = GeminiClient.normalizeModelId(_uiState.value.settings.geminiModel)
                if (list.isNotEmpty() && (current !in list || GeminiClient.isExcludedOrDeadChatModel(current))) {
                    app.preferences.setGeminiModel(list.first())
                }
                val ttsNote = if (disc.ttsModels.isNotEmpty()) " • ${disc.ttsModels.size} voice model" else ""
                _uiState.update {
                    it.copy(
                        isFetchingModels = false,
                        aiConnectionStatus = "CONNECTED",
                        aiConnectionDetail = "${list.size} live chat models discovered$ttsNote"
                    )
                }
                showToast("${list.size} live Gemini models loaded$ttsNote")
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isFetchingModels = false,
                        aiConnectionStatus = "ERROR",
                        aiConnectionDetail = err.message ?: "Model refresh failed"
                    )
                }
                showToast(err.message ?: "Could not fetch Gemini models")
            }
        }
    }

    fun testGeminiConnection(apiKeyOverride: String, modelOverride: String) {
        val storedKeys = app.secureKeyStore.getGeminiKeys()
        val key = apiKeyOverride.trim().ifBlank { storedKeys.firstOrNull()?.apiKey.orEmpty() }
        val matchingKeyId = storedKeys.firstOrNull { it.apiKey == key }?.id
        val model = GeminiClient.normalizeModelId(modelOverride.ifBlank { _uiState.value.settings.geminiModel })
        _uiState.update { it.copy(isTestingAi = true) }
        viewModelScope.launch {
            val res = gemini.testConnection(key, model, keyId = matchingKeyId)
            if (res.discoveredModels.isNotEmpty()) {
                app.preferences.setCachedGeminiModels(res.discoveredModels)
            }
            if (res.discoveredTtsModels.isNotEmpty()) {
                app.preferences.setCachedTtsModels(res.discoveredTtsModels)
                app.preferences.setActiveTtsModel(res.discoveredTtsModels.first())
            }
            if (res.ok && res.modelUsed != _uiState.value.settings.geminiModel) {
                app.preferences.setGeminiModel(res.modelUsed)
            }
            refreshKeyHealthBadges()
            _uiState.update {
                it.copy(
                    isTestingAi = false,
                    aiConnectionStatus = if (res.ok) "CONNECTED" else "ERROR",
                    aiConnectionDetail = res.message
                )
            }
            showToast(res.message)
        }
    }

    /* ========================================================================
       3RD-PARTY PROVIDERS (GROQ / OPENROUTER / OPENAI / DEEPSEEK / CUSTOM)
       ======================================================================== */
    fun saveThirdPartyProfile(
        existingId: String?,
        label: String,
        preset: ThirdPartyPreset,
        baseUrl: String,
        model: String,
        apiKeyInput: String
    ) {
        val cleanBase = ThirdPartyApiClient.normalizeBaseUrl(baseUrl.ifBlank { preset.defaultBaseUrl })
        if (cleanBase.isBlank()) {
            showToast("Enter a valid Base URL")
            return
        }
        val id = existingId?.takeIf { it.isNotBlank() } ?: "tp_${UUID.randomUUID().toString().take(8)}"
        val cleanLabel = label.trim().ifBlank { preset.displayName }
        val cleanModel = model.trim()
        val profiles = _uiState.value.settings.thirdPartyProfiles.toMutableList()
        val idx = profiles.indexOfFirst { it.id == id }
        val record = ThirdPartyProfile(
            id = id,
            label = cleanLabel,
            preset = preset,
            baseUrl = cleanBase,
            model = cleanModel
        )
        if (idx >= 0) profiles[idx] = record else profiles.add(0, record)
        if (apiKeyInput.isNotBlank()) {
            app.secureKeyStore.setThirdPartyKey(id, apiKeyInput.trim())
        }
        viewModelScope.launch {
            app.preferences.setThirdPartyProfiles(profiles)
            app.preferences.setActiveThirdPartyProfileId(id)
            refreshKeyHealthBadges()
        }
        val hasKey = app.secureKeyStore.hasThirdPartyKey(id)
        _uiState.update {
            it.copy(
                aiConnectionStatus = if (hasKey) "SAVED" else "KEY_REQUIRED",
                aiConnectionDetail = if (hasKey) "$cleanLabel saved. Tap Fetch Live Models or Test Connection." else "Enter API key for $cleanLabel."
            )
        }
        showToast("$cleanLabel profile saved")
    }

    fun selectThirdPartyProfile(id: String) {
        viewModelScope.launch {
            app.preferences.setActiveThirdPartyProfileId(id)
            app.preferences.setCachedThirdPartyModels(emptyList())
        }
        refreshKeyHealthBadges()
    }

    fun deleteThirdPartyProfile(id: String) {
        val next = _uiState.value.settings.thirdPartyProfiles.filterNot { it.id == id }
        app.secureKeyStore.removeThirdPartyKey(id)
        viewModelScope.launch {
            app.preferences.setThirdPartyProfiles(next)
            app.preferences.setActiveThirdPartyProfileId(next.firstOrNull()?.id.orEmpty())
            app.preferences.setCachedThirdPartyModels(emptyList())
        }
        refreshKeyHealthBadges()
        showToast("Provider profile removed")
    }

    private suspend fun updateProfileBaseUrlIfNeeded(profileId: String?, resolvedUrl: String?) {
        if (profileId.isNullOrBlank() || resolvedUrl.isNullOrBlank()) return
        val profiles = _uiState.value.settings.thirdPartyProfiles
        val idx = profiles.indexOfFirst { it.id == profileId }
        if (idx >= 0 && profiles[idx].baseUrl != resolvedUrl) {
            val updated = profiles.toMutableList()
            updated[idx] = updated[idx].copy(baseUrl = resolvedUrl)
            app.preferences.setThirdPartyProfiles(updated)
            refreshKeyHealthBadges()
        }
    }

    fun fetchThirdPartyModels(profileId: String?, baseUrl: String, apiKeyOverride: String) {
        val resolvedKey = apiKeyOverride.trim().ifBlank {
            if (!profileId.isNullOrBlank()) app.secureKeyStore.getThirdPartyKey(profileId) else ""
        }
        val cleanBase = ThirdPartyApiClient.normalizeBaseUrl(baseUrl)
        if (cleanBase.isBlank() || resolvedKey.isBlank()) {
            showToast("Enter Base URL and API key first")
            return
        }
        _uiState.update { it.copy(isFetchingModels = true) }
        viewModelScope.launch {
            val res = thirdParty.fetchModels(cleanBase, resolvedKey)
            res.onSuccess { data ->
                app.preferences.setCachedThirdPartyModels(data.models)
                updateProfileBaseUrlIfNeeded(profileId, data.resolvedBaseUrl)
                val v1Note = if (data.resolvedBaseUrl != cleanBase) " (URL updated to ${data.resolvedBaseUrl})" else ""
                _uiState.update {
                    it.copy(
                        isFetchingModels = false,
                        aiConnectionStatus = "CONNECTED",
                        aiConnectionDetail = "${data.models.size} live models fetched$v1Note"
                    )
                }
                showToast("${data.models.size} live models loaded$v1Note")
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isFetchingModels = false,
                        aiConnectionStatus = "ERROR",
                        aiConnectionDetail = err.message ?: "Model fetch failed"
                    )
                }
                showToast(err.message ?: "Could not fetch models")
            }
        }
    }

    fun testThirdPartyConnection(profileId: String?, baseUrl: String, apiKeyOverride: String, model: String) {
        val resolvedKey = apiKeyOverride.trim().ifBlank {
            if (!profileId.isNullOrBlank()) app.secureKeyStore.getThirdPartyKey(profileId) else ""
        }
        _uiState.update { it.copy(isTestingAi = true) }
        viewModelScope.launch {
            val res = thirdParty.testConnection(baseUrl, resolvedKey, model)
            if (res.discoveredModels.isNotEmpty()) {
                app.preferences.setCachedThirdPartyModels(res.discoveredModels)
            }
            if (res.ok) updateProfileBaseUrlIfNeeded(profileId, res.resolvedBaseUrl)
            _uiState.update {
                it.copy(
                    isTestingAi = false,
                    aiConnectionStatus = if (res.ok) "CONNECTED" else "ERROR",
                    aiConnectionDetail = res.message
                )
            }
            showToast(res.message)
        }
    }

    /* Conversation History */
    fun continueChatSession(session: ChatSessionEntity) {
        val decoded = ChatSessionRepository.decodeMessages(session.messagesJson)
        activeSessionId = session.id
        activeSessionCreatedAt = session.createdAt
        _uiState.update {
            it.copy(
                screen = AkScreen.HOME,
                activeRoute = AkRoute.HOME_HUD,
                chatMessages = decoded,
                openChatRequestId = it.openChatRequestId + 1
            )
        }
    }

    fun deleteChatSession(id: String) {
        viewModelScope.launch {
            app.chatSessionRepository.deleteSession(id)
            if (activeSessionId == id) {
                activeSessionId = "ses_${UUID.randomUUID()}"
                activeSessionCreatedAt = System.currentTimeMillis()
                _uiState.update { it.copy(chatMessages = emptyList(), lastActionFeedback = null) }
            }
            showToast("Session deleted")
        }
    }

    fun clearConversationHistory() {
        viewModelScope.launch {
            app.chatSessionRepository.clearAll()
            activeSessionId = "ses_${UUID.randomUUID()}"
            activeSessionCreatedAt = System.currentTimeMillis()
            _uiState.update { it.copy(chatMessages = emptyList(), lastActionFeedback = null) }
            showToast("Conversation history cleared")
        }
    }

    /* JSON Backup Export & Import */
    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val mems = app.memoryRepository.getAll()
        val tasks = app.taskNoteRepository.observeTasks().first()
        val routines = app.routineRepository.observeRoutines().first()

        val root = JSONObject().apply {
            put("app", "RUAK")
            put("version", "1.0.2")
            put("exportedAt", System.currentTimeMillis())
            put("memories", JSONArray().apply {
                mems.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id)
                        put("category", MemoryCategories.normalize(m.category))
                        put("title", m.title)
                        put("content", m.content)
                        put("isPinned", m.isPinned)
                        put("createdAt", m.createdAt)
                        put("updatedAt", m.updatedAt)
                    })
                }
            })
            put("tasks", JSONArray().apply {
                tasks.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("text", t.text)
                        put("isDone", t.isDone)
                        put("createdAt", t.createdAt)
                    })
                }
            })
            put("routines", JSONArray().apply {
                routines.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("title", r.title)
                        put("timeLabel", r.timeLabel)
                        put("actionHint", r.actionHint)
                        put("isEnabled", r.isEnabled)
                    })
                }
            })
        }
        root.toString(2)
    }

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val count = runCatching {
                val root = JSONObject(rawJson)
                var imported = 0
                val memArr = root.optJSONArray("memories")
                if (memArr != null) {
                    val list = mutableListOf<MemoryEntity>()
                    for (i in 0 until memArr.length()) {
                        val o = memArr.optJSONObject(i) ?: continue
                        val title = o.optString("title").trim()
                        val content = o.optString("content").trim()
                        if (title.isEmpty() || content.isEmpty()) continue
                        list.add(
                            MemoryEntity(
                                id = o.optString("id").ifBlank { "mem_${UUID.randomUUID()}" },
                                category = MemoryCategories.normalize(o.optString("category", "Notes")),
                                title = title,
                                content = content,
                                isPinned = o.optBoolean("isPinned", false),
                                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                            )
                        )
                    }
                    app.memoryRepository.insertAll(list)
                    imported += list.size
                }
                val taskArr = root.optJSONArray("tasks")
                if (taskArr != null) {
                    for (i in 0 until taskArr.length()) {
                        val o = taskArr.optJSONObject(i) ?: continue
                        val txt = o.optString("text").trim()
                        if (txt.isNotEmpty()) {
                            app.taskNoteRepository.addTask(txt)
                            imported++
                        }
                    }
                }
                val rtnArr = root.optJSONArray("routines")
                if (rtnArr != null) {
                    for (i in 0 until rtnArr.length()) {
                        val o = rtnArr.optJSONObject(i) ?: continue
                        val title = o.optString("title").trim()
                        if (title.isNotEmpty()) {
                            app.routineRepository.addRoutine(
                                title,
                                o.optString("timeLabel", "Anytime"),
                                o.optString("actionHint", "Reminder")
                            )
                            imported++
                        }
                    }
                }
                imported
            }
            count.onSuccess { n -> showToast("Imported $n items") }
                .onFailure { showToast("Invalid backup file") }
        }
    }

    fun testVoice() {
        val isHi = _uiState.value.settings.voiceConfig.localeTag.startsWith("hi", true)
        speakResponse(
            displayReply = "Haan Aftab, awaaz bilkul clear aa rahi hai. Bol kya scene hai?",
            spokenText = if (isHi) "हाँ अफ़ताब, आवाज़ बिल्कुल क्लियर आ रही है। बोल, क्या सीन है?" else "Hey Aftab, voice is clear and ready. What's the plan?"
        )
    }

    /* ========================================================================
       HANDS-FREE VOICE LOOP + INSTANT BARGE-IN
       ======================================================================== */
    fun interruptAndListen() {
        autoTalkLoopJob?.cancel()
        voiceTurnToken++
        tts.stop()
        studioTts.stop()
        speech.stop()
        consecutiveSilentRetries = 0
        startListeningInternal(voiceTurnToken)
    }

    fun triggerVoiceInput() {
        val current = _uiState.value.voiceState
        if (current == VoiceState.LISTENING) {
            autoTalkLoopJob?.cancel()
            voiceTurnToken++
            speech.stop()
            resetIdleState()
            return
        }
        // Instant barge-in if speaking
        if (current == VoiceState.SPEAKING) {
            interruptAndListen()
            return
        }
        autoTalkLoopJob?.cancel()
        voiceTurnToken++
        tts.stop()
        studioTts.stop()
        consecutiveSilentRetries = 0
        startListeningInternal(voiceTurnToken)
    }

    private fun startListeningInternal(token: Int) {
        if (token != voiceTurnToken) return
        val vc = _uiState.value.settings.voiceConfig
        _uiState.update { it.copy(voiceState = VoiceState.LISTENING) }
        speech.startListening(
            localeTag = vc.localeTag,
            pauseSensitivity = vc.pauseSensitivity,
            onResult = { transcript ->
                if (token != voiceTurnToken) return@startListening
                consecutiveSilentRetries = 0
                sendUserMessage(transcript, fromVoice = true)
            },
            onError = { code, msg ->
                if (token != voiceTurnToken) return@startListening
                val isSilentError = code == SpeechRecognizer.ERROR_NO_MATCH ||
                    code == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ||
                    code == SpeechRecognizer.ERROR_RECOGNIZER_BUSY
                if (isSilentError && _uiState.value.settings.autoTalk && _uiState.value.screen == AkScreen.HOME && consecutiveSilentRetries < 6) {
                    consecutiveSilentRetries++
                    autoTalkLoopJob = viewModelScope.launch {
                        delay(if (code == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) 650L else 350L)
                        if (token == voiceTurnToken && _uiState.value.settings.autoTalk && _uiState.value.screen == AkScreen.HOME) {
                            startListeningInternal(token)
                        }
                    }
                } else {
                    resetIdleState()
                    if (code != SpeechRecognizer.ERROR_NO_MATCH) showToast(msg)
                }
            }
        )
    }

    fun sendUserMessage(rawText: String, fromVoice: Boolean = false) {
        val text = rawText.trim()
        if (text.isEmpty()) return
        autoTalkLoopJob?.cancel()
        val token = ++voiceTurnToken
        val mode = _uiState.value.settings.mode
        appendChat(fromUser = true, text = text, mode = mode)

        // Instant Offline Fast-Path (<100ms execution even without internet)
        val cmd = CommandParser.parse(text)
        if (cmd != null) {
            viewModelScope.launch {
                val (reply, speakLine, feedback) = executeFastPath(cmd)
                _uiState.update { it.copy(lastActionFeedback = feedback) }
                appendChat(fromUser = false, text = reply, mode = mode)
                if (fromVoice || _uiState.value.settings.autoTalk) {
                    speakResponse(reply, speakLine, token)
                } else {
                    resetIdleState()
                }
            }
            return
        }

        _uiState.update { it.copy(voiceState = VoiceState.THINKING, lastActionFeedback = null) }
        viewModelScope.launch {
            val s = _uiState.value.settings
            val allMems = app.memoryRepository.getAll()
            val pinned = allMems.filter { it.isPinned }
            val recent = allMems.take(10)
            val systemPrompt = AkPersonaEngine.buildSystemPrompt(
                mode = mode,
                pinnedMemories = pinned,
                recentMemories = recent,
                voiceLocaleTag = s.voiceConfig.localeTag
            )
            val historySnapshot = _uiState.value.chatMessages.dropLast(1)
            val temperature = if (mode == CompanionMode.COMMAND) 0.3 else 0.72

            val aiRes = routeAiRequest(s, systemPrompt, historySnapshot, text, temperature)

            aiRes.onSuccess { res ->
                refreshKeyHealthBadges()
                if (res.providerLabel != "offline") {
                    _uiState.update {
                        it.copy(
                            aiConnectionStatus = "CONNECTED",
                            aiConnectionDetail = when {
                                res.autoHealedModel != null -> "Auto-switched to ${res.autoHealedModel}"
                                res.usedFallback -> "Fallback active (${res.providerLabel} • ${res.modelUsed})"
                                else -> "Active (${res.providerLabel} • ${res.modelUsed})"
                            }
                        )
                    }
                }
                val parsed = AiResponseParser.parse(res.rawText)
                val outcome = RuakActionExecutor.execute(app, parsed.action)
                applyActionOutcome(outcome)

                appendChat(fromUser = false, text = parsed.reply, mode = mode)
                if (fromVoice || _uiState.value.settings.autoTalk) {
                    speakResponse(parsed.reply, parsed.speak, token)
                } else {
                    resetIdleState()
                }
            }.onFailure { err ->
                refreshKeyHealthBadges()
                _uiState.update {
                    it.copy(
                        aiConnectionStatus = "ERROR",
                        aiConnectionDetail = err.message ?: "Request failed"
                    )
                }
                val fallbackReply = "Connection error aaya hai, Aftab. API key ya network check kar."
                val fallbackSpeak = "कनेक्शन एरर आया है अफ़ताब। एपीआई की या नेटवर्क चेक कर।"
                appendChat(fromUser = false, text = fallbackReply, mode = mode)
                showToast("Could not reach AI service")
                if (fromVoice || _uiState.value.settings.autoTalk) {
                    speakResponse(fallbackReply, fallbackSpeak, token)
                } else {
                    resetIdleState()
                }
            }
        }
    }

    private suspend fun routeAiRequest(
        s: AkSettingsState,
        systemPrompt: String,
        history: List<ChatMessage>,
        userText: String,
        temperature: Double
    ): Result<AiGenerationResult> {
        val gemKeys = app.secureKeyStore.getGeminiKeys()
        val tpProfiles = enrichProfiles(s.thirdPartyProfiles)
        val activeTp = tpProfiles.firstOrNull { it.id == s.activeThirdPartyProfileId } ?: tpProfiles.firstOrNull { it.hasKey && it.model.isNotBlank() }
        val activeTpKey = activeTp?.let { app.secureKeyStore.getThirdPartyKey(it.id) }.orEmpty()

        val tryThirdParty: suspend () -> Result<AiGenerationResult> = {
            if (activeTp == null || activeTpKey.isBlank() || activeTp.model.isBlank()) {
                Result.failure(IllegalStateException("No 3rd-party provider key/model configured."))
            } else {
                thirdParty.generate(
                    baseUrl = activeTp.baseUrl,
                    apiKey = activeTpKey,
                    model = activeTp.model,
                    providerLabel = activeTp.label,
                    systemPrompt = systemPrompt,
                    history = history,
                    userMessage = userText,
                    temperature = temperature
                )
            }
        }

        val tryGemini: suspend () -> Result<AiGenerationResult> = {
            if (gemKeys.isEmpty()) {
                Result.failure(IllegalStateException("No Gemini API key configured."))
            } else {
                gemini.generateMultiKey(
                    keys = gemKeys,
                    model = s.geminiModel,
                    systemPrompt = systemPrompt,
                    history = history,
                    userMessage = userText,
                    temperature = temperature,
                    smartFallback429 = s.smartFallback429,
                    cachedModels = s.cachedGeminiModels,
                    onModelAutoHealed = { newModel ->
                        viewModelScope.launch { app.preferences.setGeminiModel(newModel) }
                    },
                    onModelPruned = { deadModel ->
                        viewModelScope.launch {
                            val nextList = _uiState.value.settings.cachedGeminiModels.filterNot { it == deadModel }
                            app.preferences.setCachedGeminiModels(nextList)
                        }
                    }
                )
            }
        }

        return when (s.activeAiProvider) {
            AiProviderType.GEMINI -> {
                if (gemKeys.isNotEmpty()) {
                    val res = tryGemini()
                    if (res.isFailure && res.exceptionOrNull() is AllRateLimitedException && s.autoFallbackToThirdParty && activeTp != null && activeTpKey.isNotBlank()) {
                        tryThirdParty().map { it.copy(usedFallback = true) }
                    } else res
                } else {
                    val off = AkPersonaEngine.offlineReply(userText, s.mode)
                    val encoded = JSONObject().apply {
                        put("reply", off.reply)
                        put("speak", off.speak)
                        put("action", JSONObject().put("type", "NONE"))
                    }.toString()
                    Result.success(AiGenerationResult(encoded, "offline", "offline"))
                }
            }
            AiProviderType.THIRD_PARTY -> {
                if (activeTp != null && activeTpKey.isNotBlank() && activeTp.model.isNotBlank()) {
                    tryThirdParty()
                } else if (gemKeys.isNotEmpty()) {
                    tryGemini().map { it.copy(usedFallback = true) }
                } else {
                    val off = AkPersonaEngine.offlineReply(userText, s.mode)
                    val encoded = JSONObject().apply {
                        put("reply", off.reply)
                        put("speak", off.speak)
                        put("action", JSONObject().put("type", "NONE"))
                    }.toString()
                    Result.success(AiGenerationResult(encoded, "offline", "offline"))
                }
            }
        }
    }

    private fun applyActionOutcome(outcome: com.aftabkhan.akcompanion.core.tasks.ActionExecutionOutcome) {
        if (outcome.torchState != null) {
            _uiState.update { it.copy(torchEnabled = outcome.torchState) }
        }
        if (outcome.startTimerSeconds != null) {
            focusTimer.setDuration(outcome.startTimerSeconds)
            focusTimer.start {
                showToast("Timer complete")
                speakResponse("Timer poora ho gaya, Aftab.", "टाइमर पूरा हो गया अफ़ताब।")
            }
        }
        if (outcome.telemetryUpdated) refreshTelemetry()
        if (outcome.feedback != null) {
            _uiState.update { it.copy(lastActionFeedback = outcome.feedback) }
        }
    }

    private suspend fun executeFastPath(cmd: ParsedCommand): Triple<String, String, ActionFeedback?> = when (cmd) {
        is ParsedCommand.LockScreen -> {
            val out = RuakActionExecutor.execute(app, AiAction("LOCK_SCREEN"))
            val ok = out.feedback?.detail?.contains("locked", true) == true
            Triple(
                out.feedback?.detail ?: "Screen locked.",
                if (ok) "स्क्रीन लॉक कर दी।" else "परमिशन में स्क्रीन लॉक एक्सेस ऑन कर दो।",
                out.feedback
            )
        }
        is ParsedCommand.Torch -> {
            val out = RuakActionExecutor.execute(app, AiAction(if (cmd.enabled) "TORCH_ON" else "TORCH_OFF"))
            applyActionOutcome(out)
            val reply = if (cmd.enabled) "Flashlight on kar di." else "Flashlight band kar di."
            val speak = if (cmd.enabled) "टॉर्च ऑन कर दी।" else "टॉर्च बंद कर दी।"
            Triple(reply, speak, out.feedback)
        }
        is ParsedCommand.Timer -> {
            val out = RuakActionExecutor.execute(app, AiAction("SET_TIMER", mapOf("seconds" to cmd.seconds.toString(), "label" to cmd.label)))
            applyActionOutcome(out)
            Triple("Timer set hai: ${cmd.label}.", "${cmd.label} का टाइमर लगा दिया है।", out.feedback)
        }
        is ParsedCommand.Alarm -> {
            val out = RuakActionExecutor.execute(app, AiAction("SET_ALARM", mapOf("hour" to cmd.hour.toString(), "minute" to cmd.minute.toString(), "label" to cmd.label)))
            Triple("Alarm set karne ke liye Clock khol diya.", "अलार्म सेट करने के लिए क्लॉक खोल दिया।", out.feedback)
        }
        is ParsedCommand.OpenApp -> {
            val out = RuakActionExecutor.execute(app, AiAction("OPEN_APP", mapOf("appName" to cmd.appQuery)))
            Triple("Opening ${cmd.appQuery}.", "${cmd.appQuery} खोल रहा हूँ।", out.feedback)
        }
        is ParsedCommand.Call -> {
            val out = RuakActionExecutor.execute(app, AiAction("CALL_CONTACT", mapOf("query" to cmd.target)))
            Triple("Calling ${cmd.target}.", "${cmd.target} को कॉल लगा रहा हूँ।", out.feedback)
        }
        is ParsedCommand.AddTask -> {
            val out = RuakActionExecutor.execute(app, AiAction("CREATE_NOTE", mapOf("content" to cmd.text)))
            Triple("Notes mein add kar diya: \"${cmd.text}\"", "नोट्स में सेव कर दिया।", out.feedback)
        }
        is ParsedCommand.AddMemory -> {
            val out = RuakActionExecutor.execute(app, AiAction("SAVE_MEMORY", mapOf("title" to cmd.content.take(36), "content" to cmd.content, "category" to "Notes")))
            Triple("Vault mein yaad rakh liya.", "मेमोरी वॉल्ट में सेव कर लिया।", out.feedback)
        }
        is ParsedCommand.Search -> {
            val out = RuakActionExecutor.execute(app, AiAction("WEB_SEARCH", mapOf("query" to cmd.query)))
            Triple("Search khol diya: ${cmd.query}.", "${cmd.query} सर्च कर दिया।", out.feedback)
        }
        is ParsedCommand.WhatsApp -> {
            val out = RuakActionExecutor.execute(app, AiAction("SEND_WHATSAPP", mapOf("recipient" to cmd.recipient, "message" to cmd.message)))
            Triple("WhatsApp draft khol diya ${cmd.recipient} ke liye.", "व्हाट्सऐप ड्राफ्ट खोल दिया।", out.feedback)
        }
        is ParsedCommand.Sms -> {
            val out = RuakActionExecutor.execute(app, AiAction("SEND_SMS", mapOf("recipient" to cmd.recipient, "message" to cmd.message)))
            Triple("SMS draft khol diya ${cmd.recipient} ke liye.", "मैसेज ड्राफ्ट खोल दिया।", out.feedback)
        }
        is ParsedCommand.SetVolume -> {
            val params = mutableMapOf("stream" to cmd.stream)
            if (cmd.levelPercent != null) params["levelPercent"] = cmd.levelPercent.toString()
            if (cmd.direction.isNotBlank()) params["direction"] = cmd.direction
            val out = RuakActionExecutor.execute(app, AiAction("SET_VOLUME", params))
            applyActionOutcome(out)
            val detail = out.feedback?.detail ?: "Volume updated"
            Triple("$detail.", "वॉल्यूम सेट कर दिया।", out.feedback)
        }
        is ParsedCommand.OpenSetting -> {
            val out = RuakActionExecutor.execute(app, AiAction("OPEN_SETTING", mapOf("target" to cmd.target)))
            Triple(out.feedback?.detail ?: "Settings opened.", "सेटिंग्स खोल दीं।", out.feedback)
        }
        is ParsedCommand.Telemetry -> {
            val t = app.taskExecutor.readTelemetry()
            _uiState.update { it.copy(telemetry = t) }
            val ch = if (t.isCharging) " charging pe" else ""
            Triple(
                "Battery ${t.batteryPercent}%$ch hai, volume ${t.mediaVolumePercent}%.",
                "बैटरी ${t.batteryPercent} परसेंट$ch है, वॉल्यूम ${t.mediaVolumePercent} परसेंट।",
                ActionFeedback("TELEMETRY", "${t.batteryPercent}% • Vol ${t.mediaVolumePercent}%")
            )
        }
        is ParsedCommand.SwitchTheme -> {
            app.preferences.setTheme(cmd.theme)
            Triple(
                "Theme shift kar diya: ${cmd.theme.displayName}.",
                "${cmd.theme.displayName} थीम लगा दी।",
                ActionFeedback("EXECUTED", cmd.theme.displayName)
            )
        }
    }

    private fun speakResponse(
        displayReply: String,
        spokenText: String? = null,
        token: Int = voiceTurnToken,
        listenAfterDone: Boolean = false
    ) {
        tts.stop()
        studioTts.stop()
        _uiState.update { it.copy(voiceState = VoiceState.SPEAKING) }

        val vc = _uiState.value.settings.voiceConfig
        val gemKeys = app.secureKeyStore.getGeminiKeys()
        val finishTurn: () -> Unit = {
            if (token == voiceTurnToken) {
                RuakRuntimeBus.setOrbAudioLevel(0f)
                resetIdleState()
                val shouldListen = listenAfterDone || (_uiState.value.settings.autoTalk && _uiState.value.screen == AkScreen.HOME)
                if (shouldListen) {
                    autoTalkLoopJob?.cancel()
                    autoTalkLoopJob = viewModelScope.launch {
                        // 350ms echo-decay guard before re-opening microphone
                        delay(350L)
                        if (token == voiceTurnToken && (listenAfterDone || (_uiState.value.settings.autoTalk && _uiState.value.screen == AkScreen.HOME))) {
                            startListeningInternal(token)
                        }
                    }
                }
            }
        }

        if (vc.engineMode == VoiceEngineMode.GEMINI_STUDIO && gemKeys.isNotEmpty()) {
            val rawForStudio = if (vc.localeTag.startsWith("hi", true) && !spokenText.isNullOrBlank()) spokenText else displayReply
            val s = _uiState.value.settings
            viewModelScope.launch {
                val res = gemini.synthesizeSpeech(
                    keys = gemKeys,
                    ttsModel = s.activeTtsModel,
                    cachedTtsModels = s.cachedTtsModels,
                    textToSpeak = rawForStudio,
                    voiceName = vc.studioVoice.voiceName
                )
                if (token != voiceTurnToken) return@launch
                res.onSuccess { audio ->
                    refreshKeyHealthBadges()
                    _uiState.update { it.copy(lastVoiceOutputLabel = "Output • Gemini Studio (${audio.voiceName})") }
                    studioTts.playPcmBase64(
                        base64Data = audio.base64Pcm,
                        mimeType = audio.mimeType,
                        onLevel = { lvl ->
                            _uiState.update { it.copy(audioLevel = lvl) }
                            RuakRuntimeBus.setOrbAudioLevel(lvl)
                        },
                        onComplete = finishTurn
                    )
                }.onFailure {
                    refreshKeyHealthBadges()
                    _uiState.update { it.copy(lastVoiceOutputLabel = "Fallback • Google Neural ${vc.localeTag}") }
                    tts.speak(displayReply, spokenText, vc, finishTurn)
                }
            }
        } else {
            _uiState.update { it.copy(lastVoiceOutputLabel = "Output • Google Neural ${vc.localeTag}") }
            tts.speak(displayReply, spokenText, vc, finishTurn)
        }
    }

    private fun resetIdleState() {
        _uiState.update { it.copy(voiceState = VoiceState.IDLE) }
    }

    private fun appendChat(fromUser: Boolean, text: String, mode: CompanionMode) {
        val ts = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        val msg = ChatMessage(UUID.randomUUID().toString(), fromUser, text, mode, ts)
        val nextMsgs = (_uiState.value.chatMessages + msg).takeLast(60)
        _uiState.update { it.copy(chatMessages = nextMsgs) }
        viewModelScope.launch(Dispatchers.IO) {
            app.chatSessionRepository.saveSession(
                sessionId = activeSessionId,
                mode = mode,
                messages = nextMsgs,
                createdAt = activeSessionCreatedAt
            )
        }
    }

    /* Tasks & Tools */
    fun setTimerDuration(seconds: Int) = focusTimer.setDuration(seconds)

    fun toggleTimer() {
        if (_uiState.value.timerState.isRunning) focusTimer.pause()
        else focusTimer.start {
            showToast("Timer complete")
            speakResponse("Focus session complete.", "फ़ोकस सेशन पूरा हो गया।")
        }
    }

    fun resetTimer() = focusTimer.reset()

    fun setAlarm(hour: Int, minute: Int) = showToast(app.taskExecutor.setAlarm(hour, minute))
    fun setSystemTimer(seconds: Int) = showToast(app.taskExecutor.setSystemTimer(seconds))
    fun callTarget(target: String, direct: Boolean = true) = showToast(app.taskExecutor.callOrDial(target, direct))

    fun toggleTorch() {
        val (enabled, msg) = app.taskExecutor.setTorch(!_uiState.value.torchEnabled)
        _uiState.update { it.copy(torchEnabled = enabled) }
        showToast(msg)
    }

    fun launchApp(nameOrPkg: String) = showToast(app.taskExecutor.launchApp(nameOrPkg))

    fun addQuickTask(text: String) {
        viewModelScope.launch { app.taskNoteRepository.addTask(text) }
    }

    fun updateQuickTask(id: String, text: String) {
        viewModelScope.launch { app.taskNoteRepository.updateTask(id, text) }
    }

    fun toggleQuickTask(id: String) {
        viewModelScope.launch { app.taskNoteRepository.toggleDone(id) }
    }

    fun deleteQuickTask(id: String) {
        viewModelScope.launch { app.taskNoteRepository.deleteTask(id) }
    }

    fun addRoutine(title: String, timeLabel: String, actionHint: String) {
        viewModelScope.launch {
            app.routineRepository.addRoutine(title, timeLabel, actionHint)
            app.taskExecutor.scheduleRoutineNotification(title, timeLabel, actionHint)
            showToast("Routine saved")
        }
    }

    fun toggleRoutine(id: String) {
        viewModelScope.launch { app.routineRepository.toggleEnabled(id) }
    }

    fun deleteRoutine(id: String) {
        viewModelScope.launch {
            app.routineRepository.deleteRoutine(id)
            showToast("Routine deleted")
        }
    }

    fun setMediaVolume(percent: Int) {
        val applied = app.taskExecutor.setMediaVolumePercent(percent)
        _uiState.update { it.copy(telemetry = it.telemetry.copy(mediaVolumePercent = applied)) }
    }

    fun setRingVolume(percent: Int) {
        val applied = app.taskExecutor.setRingVolumePercent(percent)
        _uiState.update { it.copy(telemetry = it.telemetry.copy(ringVolumePercent = applied)) }
    }

    fun openSettingsPanel(kind: String) = showToast(app.taskExecutor.openSettingsPanel(kind))
    fun openWebSearch(query: String) = showToast(app.taskExecutor.openWebSearch(query))
    fun openWhatsAppDraft(phone: String, message: String) = showToast(app.taskExecutor.openWhatsAppDraft(phone, message))
    fun openSmsDraft(phone: String, message: String) = showToast(app.taskExecutor.openSmsDraft(phone, message))

    /* Memory Vault */
    fun addMemory(category: String, title: String, content: String, isPinned: Boolean) {
        viewModelScope.launch {
            app.memoryRepository.addMemory(MemoryCategories.normalize(category), title, content, isPinned)
            showToast("Memory saved")
        }
    }

    fun updateMemory(entity: MemoryEntity, category: String, title: String, content: String, isPinned: Boolean) {
        viewModelScope.launch {
            app.memoryRepository.updateMemory(entity, MemoryCategories.normalize(category), title, content, isPinned)
            showToast("Memory updated")
        }
    }

    fun deleteMemory(id: String) {
        viewModelScope.launch {
            app.memoryRepository.deleteMemory(id)
            showToast("Memory deleted")
        }
    }

    fun togglePinMemory(id: String) {
        viewModelScope.launch { app.memoryRepository.togglePin(id) }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    override fun onCleared() {
        autoTalkLoopJob?.cancel()
        studioTts.release()
        speech.release()
        tts.release()
        super.onCleared()
    }

    class Factory(private val app: AkApplication) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AkViewModel(app) as T
        }
    }
}
