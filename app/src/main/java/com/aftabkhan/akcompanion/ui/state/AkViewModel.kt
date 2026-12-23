package com.aftabkhan.akcompanion.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aftabkhan.akcompanion.AkApplication
import com.aftabkhan.akcompanion.core.ai.AkPersonaEngine
import com.aftabkhan.akcompanion.core.ai.CommandParser
import com.aftabkhan.akcompanion.core.ai.GeminiClient
import com.aftabkhan.akcompanion.core.ai.ParsedCommand
import com.aftabkhan.akcompanion.core.data.local.MemoryEntity
import com.aftabkhan.akcompanion.core.data.local.TaskNoteEntity
import com.aftabkhan.akcompanion.core.data.prefs.AkSettingsState
import com.aftabkhan.akcompanion.core.model.AkRoute
import com.aftabkhan.akcompanion.core.model.AkScreen
import com.aftabkhan.akcompanion.core.model.AvatarType
import com.aftabkhan.akcompanion.core.model.ChatMessage
import com.aftabkhan.akcompanion.core.model.CompanionMode
import com.aftabkhan.akcompanion.core.model.DeviceTelemetry
import com.aftabkhan.akcompanion.core.model.EnvironmentTheme
import com.aftabkhan.akcompanion.core.model.LaunchableApp
import com.aftabkhan.akcompanion.core.model.VoiceConfig
import com.aftabkhan.akcompanion.core.model.VoiceState
import com.aftabkhan.akcompanion.core.tasks.FocusTimerController
import com.aftabkhan.akcompanion.core.tasks.FocusTimerState
import com.aftabkhan.akcompanion.core.voice.SpeechController
import com.aftabkhan.akcompanion.core.voice.TtsController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class AkUiState(
    val screen: AkScreen = AkScreen.BOOT,
    val activeRoute: AkRoute = AkRoute.HOME_HUD,
    val settings: AkSettingsState = AkSettingsState(),
    val voiceState: VoiceState = VoiceState.IDLE,
    val audioLevel: Float = 0f,
    val hasGeminiKey: Boolean = false,
    // Strictly empty until user actually speaks or sends a message
    val chatMessages: List<ChatMessage> = emptyList(),
    val memories: List<MemoryEntity> = emptyList(),
    val quickTasks: List<TaskNoteEntity> = emptyList(),
    val telemetry: DeviceTelemetry = DeviceTelemetry(),
    val installedApps: List<LaunchableApp> = emptyList(),
    val torchEnabled: Boolean = false,
    val timerState: FocusTimerState = FocusTimerState(),
    val commandLog: List<String> = emptyList(),
    val toastMessage: String? = null
)

class AkViewModel(private val app: AkApplication) : ViewModel() {

    private val gemini = GeminiClient()
    private val speech = SpeechController(app)
    private val tts = TtsController(app)
    private val focusTimer = FocusTimerController(viewModelScope)

    private val _uiState = MutableStateFlow(
        AkUiState(
            hasGeminiKey = app.secureKeyStore.hasGeminiKey(),
            telemetry = app.taskExecutor.readTelemetry(),
            torchEnabled = app.taskExecutor.isTorchEnabled()
        )
    )
    val uiState: StateFlow<AkUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            app.preferences.settingsFlow.collect { s ->
                _uiState.update { cur ->
                    cur.copy(settings = s)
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
                delay(20_000L)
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
        if (screen == AkScreen.HOME || screen == AkScreen.TASKS) refreshTelemetry()
    }

    fun navigateRoute(route: AkRoute) {
        val targetScreen = when (route) {
            AkRoute.HOME_HUD -> AkScreen.HOME
            AkRoute.MORPH_LAB, AkRoute.ENVIRONMENTS, AkRoute.VOICE_LAB -> AkScreen.STUDIO
            AkRoute.TASK_TOOLS, AkRoute.NOTES_CHECKLISTS -> AkScreen.TASKS
            AkRoute.MEMORY_VAULT -> AkScreen.VAULT
            AkRoute.DEVELOPER_DOSSIER -> AkScreen.DOSSIER
            else -> _uiState.value.screen
        }
        _uiState.update { it.copy(screen = targetScreen, activeRoute = route) }
        refreshTelemetry()
    }

    fun replayIntro() {
        _uiState.update { it.copy(screen = AkScreen.BOOT, activeRoute = AkRoute.HOME_HUD) }
    }

    fun refreshTelemetry() {
        _uiState.update { it.copy(telemetry = app.taskExecutor.readTelemetry()) }
    }

    fun selectMode(mode: CompanionMode) {
        viewModelScope.launch { app.preferences.setMode(mode) }
        showToast("${mode.label.lowercase().replaceFirstChar { it.uppercase() }} mode active")
    }

    fun selectAvatar(avatar: AvatarType) {
        viewModelScope.launch { app.preferences.setAvatar(avatar) }
        showToast("Avatar set to ${avatar.displayName}")
    }

    fun selectTheme(theme: EnvironmentTheme) {
        viewModelScope.launch { app.preferences.setTheme(theme) }
        showToast("Theme set to ${theme.displayName}")
    }

    fun updateBgIntensity(value: Float) {
        viewModelScope.launch { app.preferences.setBgIntensity(value) }
    }

    fun toggleLowPowerMode() {
        val next = !_uiState.value.settings.lowPowerMode
        viewModelScope.launch { app.preferences.setLowPowerMode(next) }
        showToast(if (next) "Low motion enabled" else "Full motion enabled")
    }

    fun updateVoiceConfig(config: VoiceConfig) {
        viewModelScope.launch { app.preferences.setVoiceConfig(config) }
    }

    fun toggleAutoTalk() {
        val next = !_uiState.value.settings.autoTalk
        viewModelScope.launch { app.preferences.setAutoTalk(next) }
        showToast(if (next) "Hands-Free enabled" else "Hands-Free disabled")
    }

    fun saveGeminiConfig(apiKey: String, model: String) {
        if (apiKey.isNotBlank()) app.secureKeyStore.setGeminiApiKey(apiKey)
        viewModelScope.launch { app.preferences.setGeminiModel(model) }
        val saved = app.secureKeyStore.hasGeminiKey()
        _uiState.update { it.copy(hasGeminiKey = saved) }
        showToast(if (saved) "API key saved" else "Key required for cloud AI")
    }

    fun clearGeminiKey() {
        app.secureKeyStore.setGeminiApiKey("")
        _uiState.update { it.copy(hasGeminiKey = false) }
        showToast("API key removed")
    }

    fun clearConversationHistory() {
        _uiState.update { it.copy(chatMessages = emptyList()) }
        showToast("History cleared")
    }

    fun testVoice() {
        speakResponse("Voice calibrated. Tone aur speed set hain.")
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
                if (_uiState.value.settings.autoTalk) speakResponse(reply)
                else resetIdleState()
            }
            return
        }

        _uiState.update { it.copy(voiceState = VoiceState.THINKING) }
        viewModelScope.launch {
            val apiKey = app.secureKeyStore.getGeminiApiKey()
            val model = _uiState.value.settings.geminiModel
            val replyResult = if (apiKey.isNotBlank()) {
                val pinned = app.memoryRepository.getPinnedContext(6)
                gemini.generate(
                    apiKey = apiKey,
                    model = model,
                    systemPrompt = AkPersonaEngine.buildSystemPrompt(mode, pinned),
                    history = _uiState.value.chatMessages,
                    userMessage = text,
                    temperature = if (mode == CompanionMode.COMMAND) 0.35 else 0.72
                )
            } else {
                Result.success(AkPersonaEngine.offlineReply(text, mode))
            }

            replyResult.onSuccess { reply ->
                appendChat(fromUser = false, text = reply, mode = mode)
                if (_uiState.value.settings.autoTalk) speakResponse(reply)
                else resetIdleState()
            }.onFailure {
                val fallback = "Connection error aaya hai. Abhi local reply de raha hoon."
                appendChat(fromUser = false, text = fallback, mode = mode)
                showToast("Could not reach AI service")
                resetIdleState()
            }
        }
    }

    private suspend fun executeCommand(cmd: ParsedCommand): String {
        val (reply, logLine) = when (cmd) {
            is ParsedCommand.Torch -> {
                val (enabled, msg) = app.taskExecutor.setTorch(cmd.enabled)
                _uiState.update { it.copy(torchEnabled = enabled) }
                (if (enabled) "Flashlight on kar di." else "Flashlight band kar di.") to msg
            }
            is ParsedCommand.Timer -> {
                focusTimer.setDuration(cmd.seconds)
                focusTimer.start {
                    showToast("Timer complete")
                    speakResponse("Timer poora ho gaya.")
                }
                "Timer set hai: ${cmd.label}." to "Timer started (${cmd.label})"
            }
            is ParsedCommand.Alarm -> {
                val msg = app.taskExecutor.setAlarm(cmd.hour, cmd.minute)
                "Alarm set karne ke liye Clock khol diya." to msg
            }
            is ParsedCommand.OpenApp -> {
                val msg = app.taskExecutor.launchApp(cmd.appQuery)
                "Opening ${cmd.appQuery}." to msg
            }
            is ParsedCommand.Call -> {
                val msg = app.taskExecutor.dialOrLookup(cmd.target)
                "Dialer khol diya ${cmd.target} ke liye." to msg
            }
            is ParsedCommand.AddTask -> {
                app.taskNoteRepository.addTask(cmd.text)
                "Tasks mein add kar diya: \"${cmd.text}\"" to "Task added: ${cmd.text}"
            }
            is ParsedCommand.AddMemory -> {
                app.memoryRepository.addMemory(
                    category = "Custom Notes",
                    title = cmd.content.take(36),
                    content = cmd.content,
                    isPinned = false
                )
                "Vault mein save kar diya." to "Memory saved"
            }
            is ParsedCommand.Search -> {
                val msg = app.taskExecutor.openWebSearch(cmd.query)
                "Search khol diya: ${cmd.query}." to msg
            }
            is ParsedCommand.Telemetry -> {
                val t = app.taskExecutor.readTelemetry()
                _uiState.update { it.copy(telemetry = t) }
                "Battery ${t.batteryPercent}%${if (t.isCharging) " charging" else ""} hai, volume ${t.mediaVolumePercent}%." to "Status checked"
            }
            is ParsedCommand.SwitchTheme -> {
                app.preferences.setTheme(cmd.theme)
                "Theme shift kar diya: ${cmd.theme.displayName}." to "Theme: ${cmd.theme.displayName}"
            }
        }
        logCommand(logLine)
        return reply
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
        _uiState.update { it.copy(chatMessages = (it.chatMessages + msg).takeLast(60)) }
    }

    private fun logCommand(message: String) {
        val ts = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        _uiState.update { it.copy(commandLog = (listOf("$ts  $message") + it.commandLog).take(20)) }
    }

    fun setTimerDuration(seconds: Int) {
        focusTimer.setDuration(seconds)
        logCommand("Timer set to ${seconds / 60}m")
    }

    fun toggleTimer() {
        if (_uiState.value.timerState.isRunning) {
            focusTimer.pause()
            logCommand("Timer paused")
        } else {
            focusTimer.start {
                showToast("Timer complete")
                speakResponse("Focus session complete.")
            }
            logCommand("Timer started")
        }
    }

    fun resetTimer() {
        focusTimer.reset()
        logCommand("Timer reset")
    }

    fun setAlarm(hour: Int, minute: Int) {
        val msg = app.taskExecutor.setAlarm(hour, minute)
        logCommand(msg)
        showToast(msg)
    }

    fun dialTarget(target: String) {
        val msg = app.taskExecutor.dialOrLookup(target)
        logCommand(msg)
        showToast(msg)
    }

    fun toggleTorch() {
        val (enabled, msg) = app.taskExecutor.setTorch(!_uiState.value.torchEnabled)
        _uiState.update { it.copy(torchEnabled = enabled) }
        logCommand(msg)
        showToast(msg)
    }

    fun launchApp(nameOrPkg: String) {
        val msg = app.taskExecutor.launchApp(nameOrPkg)
        logCommand(msg)
        showToast(msg)
    }

    fun addQuickTask(text: String) {
        viewModelScope.launch {
            app.taskNoteRepository.addTask(text)
            logCommand("Note added")
        }
    }

    fun toggleQuickTask(id: String) {
        viewModelScope.launch { app.taskNoteRepository.toggleDone(id) }
    }

    fun deleteQuickTask(id: String) {
        viewModelScope.launch { app.taskNoteRepository.deleteTask(id) }
    }

    fun setMediaVolume(percent: Int) {
        val applied = app.taskExecutor.setMediaVolumePercent(percent)
        _uiState.update { it.copy(telemetry = it.telemetry.copy(mediaVolumePercent = applied)) }
    }

    fun openSettingsPanel(kind: String) {
        val msg = app.taskExecutor.openSettingsPanel(kind)
        logCommand(msg)
    }

    fun openWebSearch(query: String) {
        val msg = app.taskExecutor.openWebSearch(query)
        logCommand(msg)
    }

    fun openWhatsAppDraft(phone: String, message: String) {
        val msg = app.taskExecutor.openWhatsAppDraft(phone, message)
        logCommand(msg)
    }

    fun openSmsDraft(phone: String, message: String) {
        val msg = app.taskExecutor.openSmsDraft(phone, message)
        logCommand(msg)
    }

    fun addMemory(category: String, title: String, content: String, isPinned: Boolean) {
        viewModelScope.launch {
            app.memoryRepository.addMemory(category, title, content, isPinned)
            showToast("Memory saved")
        }
    }

    fun updateMemory(entity: MemoryEntity, category: String, title: String, content: String, isPinned: Boolean) {
        viewModelScope.launch {
            app.memoryRepository.updateMemory(entity, category, title, content, isPinned)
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

    fun showToast(msg: String) {
        _uiState.update { it.copy(toastMessage = msg) }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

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
