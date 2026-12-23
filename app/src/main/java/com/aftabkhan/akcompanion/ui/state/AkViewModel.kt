package com.aftabkhan.akcompanion.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aftabkhan.akcompanion.AkApplication
import com.aftabkhan.akcompanion.core.ai.AkPersonaEngine
import com.aftabkhan.akcompanion.core.ai.CommandParser
import com.aftabkhan.akcompanion.core.ai.GeminiClient
import com.aftabkhan.akcompanion.core.ai.ParsedCommand
import com.aftabkhan.akcompanion.core.data.local.ChatSessionEntity
import com.aftabkhan.akcompanion.core.data.local.MemoryEntity
import com.aftabkhan.akcompanion.core.data.local.RoutineEntity
import com.aftabkhan.akcompanion.core.data.local.TaskNoteEntity
import com.aftabkhan.akcompanion.core.data.prefs.AkSettingsState
import com.aftabkhan.akcompanion.core.data.repository.ChatSessionRepository
import com.aftabkhan.akcompanion.core.model.AkRoute
import com.aftabkhan.akcompanion.core.model.AkScreen
import com.aftabkhan.akcompanion.core.model.AvatarType
import com.aftabkhan.akcompanion.core.model.ChatMessage
import com.aftabkhan.akcompanion.core.model.CompanionMode
import com.aftabkhan.akcompanion.core.model.ContactEntry
import com.aftabkhan.akcompanion.core.model.DeviceTelemetry
import com.aftabkhan.akcompanion.core.model.EnvironmentTheme
import com.aftabkhan.akcompanion.core.model.LaunchableApp
import com.aftabkhan.akcompanion.core.model.MemoryCategories
import com.aftabkhan.akcompanion.core.model.StudioTab
import com.aftabkhan.akcompanion.core.model.VoiceConfig
import com.aftabkhan.akcompanion.core.model.VoiceState
import com.aftabkhan.akcompanion.core.system.PermissionsSnapshot
import com.aftabkhan.akcompanion.core.system.RuakForegroundService
import com.aftabkhan.akcompanion.core.system.RuakOverlayService
import com.aftabkhan.akcompanion.core.system.SystemAccessHelper
import com.aftabkhan.akcompanion.core.tasks.FocusTimerController
import com.aftabkhan.akcompanion.core.tasks.FocusTimerState
import com.aftabkhan.akcompanion.core.voice.SpeechController
import com.aftabkhan.akcompanion.core.voice.TtsController
import kotlinx.coroutines.Dispatchers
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
    val aiConnectionStatus: String = "KEY_REQUIRED", // KEY_REQUIRED | CONNECTED | ERROR | SAVED
    val aiConnectionDetail: String = "",
    val isTestingAi: Boolean = false,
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
    val timerState: FocusTimerState = FocusTimerState(),
    val toastMessage: String? = null
)

class AkViewModel(private val app: AkApplication) : ViewModel() {

    private val gemini = GeminiClient()
    private val speech = SpeechController(app)
    private val tts = TtsController(app)
    private val focusTimer = FocusTimerController(viewModelScope)

    private var activeSessionId: String = "ses_${UUID.randomUUID()}"
    private var activeSessionCreatedAt: Long = System.currentTimeMillis()

    private val _uiState = MutableStateFlow(
        run {
            val hasKey = app.secureKeyStore.hasGeminiKey()
            AkUiState(
                hasGeminiKey = hasKey,
                aiConnectionStatus = if (hasKey) "SAVED" else "KEY_REQUIRED",
                aiConnectionDetail = if (hasKey) "Tap Test Connection to verify live access." else "Add your Gemini API key to enable cloud replies.",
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
                _uiState.update { it.copy(settings = s) }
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
            }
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
    }

    fun toggleAutoTalk() {
        val next = !_uiState.value.settings.autoTalk
        viewModelScope.launch { app.preferences.setAutoTalk(next) }
        showToast(if (next) "Hands-Free enabled" else "Hands-Free disabled")
    }

    /* Background & Overlay Toggles */
    fun toggleBackgroundService() {
        val next = !_uiState.value.settings.bgServiceEnabled
        if (next) {
            val ok = RuakForegroundService.start(app)
            if (ok) {
                viewModelScope.launch { app.preferences.setBgServiceEnabled(true) }
                showToast("Background service started")
            } else {
                viewModelScope.launch { app.preferences.setBgServiceEnabled(false) }
                showToast("Unable to start background service. Check Battery & Notification settings.")
            }
        } else {
            RuakForegroundService.stop(app)
            viewModelScope.launch { app.preferences.setBgServiceEnabled(false) }
            showToast("Background service stopped")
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
        if (!next) _uiState.update { it.copy(vaultUnlocked = true) }
        else _uiState.update { it.copy(vaultUnlocked = false) }
        showToast(if (next) "Vault biometric lock enabled" else "Vault lock disabled")
    }

    fun setVaultUnlocked(unlocked: Boolean) {
        _uiState.update { it.copy(vaultUnlocked = unlocked) }
    }

    fun toggleSmartFallback429() {
        val next = !_uiState.value.settings.smartFallback429
        viewModelScope.launch { app.preferences.setSmartFallback429(next) }
    }

    fun lockScreenNow() {
        showToast(SystemAccessHelper.lockScreenNow(app))
    }

    /* AI Engine */
    fun saveGeminiConfig(apiKey: String, model: String) {
        if (apiKey.isNotBlank()) app.secureKeyStore.setGeminiApiKey(apiKey)
        val cleanModel = model.trim().ifBlank { "gemini-2.5-flash" }
        viewModelScope.launch { app.preferences.setGeminiModel(cleanModel) }
        val saved = app.secureKeyStore.hasGeminiKey()
        _uiState.update {
            it.copy(
                hasGeminiKey = saved,
                aiConnectionStatus = if (saved) "SAVED" else "KEY_REQUIRED",
                aiConnectionDetail = if (saved) "Model set to $cleanModel. Test Connection to verify." else "Key required for cloud AI."
            )
        }
        showToast(if (saved) "AI configuration saved" else "Key required for cloud AI")
    }

    fun testAiConnection(apiKeyOverride: String, modelOverride: String) {
        val keyToTest = apiKeyOverride.trim().ifBlank { app.secureKeyStore.getGeminiApiKey() }
        val modelToTest = modelOverride.trim().ifBlank { _uiState.value.settings.geminiModel }
        _uiState.update { it.copy(isTestingAi = true) }
        viewModelScope.launch {
            val res = gemini.testConnection(keyToTest, modelToTest)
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

    fun clearGeminiKey() {
        app.secureKeyStore.setGeminiApiKey("")
        _uiState.update {
            it.copy(
                hasGeminiKey = false,
                aiConnectionStatus = "KEY_REQUIRED",
                aiConnectionDetail = "Add your Gemini API key to enable cloud replies."
            )
        }
        showToast("API key removed")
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
                _uiState.update { it.copy(chatMessages = emptyList()) }
            }
            showToast("Session deleted")
        }
    }

    fun clearConversationHistory() {
        viewModelScope.launch {
            app.chatSessionRepository.clearAll()
            activeSessionId = "ses_${UUID.randomUUID()}"
            activeSessionCreatedAt = System.currentTimeMillis()
            _uiState.update { it.copy(chatMessages = emptyList()) }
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
            put("version", "1.0")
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
        speakResponse("RUAK voice calibrated. Tone aur speed set hain.")
    }

    fun triggerVoiceInput() {
        if (_uiState.value.voiceState == VoiceState.LISTENING) {
            speech.stop()
            resetIdleState()
            return
        }
        tts.stop()
        _uiState.update { it.copy(voiceState = VoiceState.LISTENING) }
        speech.startListening(
            localeTag = _uiState.value.settings.voiceConfig.localeTag,
            onResult = { transcript -> sendUserMessage(transcript) },
            onError = { msg ->
                resetIdleState()
                showToast(msg)
            }
        )
    }

    fun sendUserMessage(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty()) return
        val mode = _uiState.value.settings.mode
        appendChat(fromUser = true, text = text, mode = mode)

        val cmd = CommandParser.parse(text)
        if (cmd != null) {
            viewModelScope.launch {
                val reply = executeCommand(cmd)
                appendChat(fromUser = false, text = reply, mode = mode)
                if (_uiState.value.settings.autoTalk) speakResponse(reply) else resetIdleState()
            }
            return
        }

        _uiState.update { it.copy(voiceState = VoiceState.THINKING) }
        viewModelScope.launch {
            val apiKey = app.secureKeyStore.getGeminiApiKey()
            val model = _uiState.value.settings.geminiModel
            val smartFallback = _uiState.value.settings.smartFallback429
            val replyResult = if (apiKey.isNotBlank()) {
                val contextMemories = app.memoryRepository.getRelevantContext(text, 8)
                gemini.generate(
                    apiKey = apiKey,
                    model = model,
                    systemPrompt = AkPersonaEngine.buildSystemPrompt(mode, contextMemories),
                    history = _uiState.value.chatMessages.dropLast(1),
                    userMessage = text,
                    temperature = if (mode == CompanionMode.COMMAND) 0.35 else 0.72,
                    smartFallback429 = smartFallback
                )
            } else {
                Result.success(
                    com.aftabkhan.akcompanion.core.ai.GeminiGenerationResult(
                        AkPersonaEngine.offlineReply(text, mode),
                        "offline"
                    )
                )
            }

            replyResult.onSuccess { res ->
                if (apiKey.isNotBlank()) {
                    _uiState.update {
                        it.copy(
                            aiConnectionStatus = "CONNECTED",
                            aiConnectionDetail = if (res.usedFallback) {
                                "Active via fallback (${res.modelUsed})"
                            } else {
                                "Active (${res.modelUsed})"
                            }
                        )
                    }
                }
                appendChat(fromUser = false, text = res.text, mode = mode)
                if (_uiState.value.settings.autoTalk) speakResponse(res.text) else resetIdleState()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        aiConnectionStatus = "ERROR",
                        aiConnectionDetail = err.message ?: "Request failed"
                    )
                }
                appendChat(fromUser = false, text = "Connection error aaya hai. Key ya network check karo.", mode = mode)
                showToast("Could not reach AI service")
                resetIdleState()
            }
        }
    }

    private suspend fun executeCommand(cmd: ParsedCommand): String = when (cmd) {
        is ParsedCommand.LockScreen -> {
            SystemAccessHelper.lockScreenNow(app)
        }
        is ParsedCommand.Torch -> {
            val (enabled, _) = app.taskExecutor.setTorch(cmd.enabled)
            _uiState.update { it.copy(torchEnabled = enabled) }
            if (enabled) "Flashlight on kar di." else "Flashlight band kar di."
        }
        is ParsedCommand.Timer -> {
            focusTimer.setDuration(cmd.seconds)
            focusTimer.start {
                showToast("Timer complete")
                speakResponse("Timer poora ho gaya.")
            }
            "Timer set hai: ${cmd.label}."
        }
        is ParsedCommand.Alarm -> {
            app.taskExecutor.setAlarm(cmd.hour, cmd.minute)
            "Alarm set karne ke liye Clock khol diya."
        }
        is ParsedCommand.OpenApp -> {
            app.taskExecutor.launchApp(cmd.appQuery)
            "Opening ${cmd.appQuery}."
        }
        is ParsedCommand.Call -> {
            app.taskExecutor.callOrDial(cmd.target, directCall = true)
            "Calling ${cmd.target}."
        }
        is ParsedCommand.AddTask -> {
            app.taskNoteRepository.addTask(cmd.text)
            "Notes mein add kar diya: \"${cmd.text}\""
        }
        is ParsedCommand.AddMemory -> {
            app.memoryRepository.addMemory("Notes", cmd.content.take(36), cmd.content, false)
            "Vault mein save kar diya."
        }
        is ParsedCommand.Search -> {
            app.taskExecutor.openWebSearch(cmd.query)
            "Search khol diya: ${cmd.query}."
        }
        is ParsedCommand.Telemetry -> {
            val t = app.taskExecutor.readTelemetry()
            _uiState.update { it.copy(telemetry = t) }
            "Battery ${t.batteryPercent}%${if (t.isCharging) " charging" else ""} hai, volume ${t.mediaVolumePercent}%."
        }
        is ParsedCommand.SwitchTheme -> {
            app.preferences.setTheme(cmd.theme)
            "Theme shift kar diya: ${cmd.theme.displayName}."
        }
    }

    private fun speakResponse(text: String) {
        _uiState.update { it.copy(voiceState = VoiceState.SPEAKING) }
        tts.speak(text, _uiState.value.settings.voiceConfig) {
            resetIdleState()
            if (_uiState.value.settings.autoTalk && _uiState.value.screen == AkScreen.HOME) {
                viewModelScope.launch { triggerVoiceInput() }
            }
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
            speakResponse("Focus session complete.")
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

    fun showToast(msg: String) = _uiState.update { it.copy(toastMessage = msg) }
    fun consumeToast() = _uiState.update { it.copy(toastMessage = null) }

    override fun onCleared() {
        speech.release()
        tts.release()
        super.onCleared()
    }

    class Factory(private val app: AkApplication) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = AkViewModel(app) as T
    }
}
