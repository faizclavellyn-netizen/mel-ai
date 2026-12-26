package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppCheckDiagnostics
import com.example.core.CotStepItem
import com.example.core.CotStepKind
import com.example.core.CotStepParser
import com.example.data.AgentConnectorId
import com.example.data.AgentConnectorPrefs
import com.example.data.AgentSkillDoc
import com.example.data.AppMode
import com.example.data.BlobMood
import com.example.data.CREDIT_RESET_INTERVAL_MS
import com.example.data.ChatMessageDoc
import com.example.data.ConversationDoc
import com.example.data.DEFAULT_SANDBOX_HTML
import com.example.data.FavoriteMessageItem
import com.example.data.MAX_MEL_CREDITS
import com.example.data.MelAiService
import com.example.data.MelFirestoreRepository
import com.example.data.MelModelMode
import com.example.data.MelWorkspaceStore
import com.example.data.PendingAttachment
import com.example.data.PresetAgentSkill
import com.example.data.SandboxState
import com.example.data.SandboxTab
import com.example.data.TerminalEntry
import com.example.data.TerminalLineKind
import com.example.data.ToolsTab
import com.example.data.UserProfile
import com.example.data.applyMentionReplacement
import com.example.data.buildAgentSkillsPrompt
import com.example.data.defaultTerminalLogs
import com.example.data.defaultUsernameFrom
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val VM_TAG = "MelViewModel"

sealed interface StreamState {
    data object Idle : StreamState
    data class Thinking(
        val conversationId: String,
        val steps: List<String>,
        val activeStepIndex: Int,
        val expanded: Boolean,
        val assistantSeq: Long = 0L
    ) : StreamState

    data class Streaming(
        val conversationId: String,
        val partialText: String,
        val steps: List<String>,
        val durationText: String,
        val cotExpanded: Boolean,
        val assistantSeq: Long = 0L
    ) : StreamState
}

data class MelUiState(
    val inputText: String = "",
    val appMode: AppMode = AppMode.CHAT,
    val modelMode: MelModelMode = MelModelMode.MEL_4_QUANTUM,
    val activeConversationId: String? = null,
    val searchQuery: String = "",
    val darkMode: Boolean = false,
    val blobMood: BlobMood = BlobMood.IDLE,
    val attachments: List<PendingAttachment> = emptyList(),
    val streamState: StreamState = StreamState.Idle,
    val sandbox: SandboxState = SandboxState(),
    val toastMessage: String? = null,
    val errorBanner: String? = null,
    val editingMessageId: String? = null,
    val expandedCotMessageIds: Set<String> = emptySet(),
    val isRecordingVoice: Boolean = false,
    val voiceLevel: Float = 0f,
    val voiceStatusLabel: String = "Mendengarkan…",
    val voicePartialText: String = "",
    val isProcessingAttachment: Boolean = false,
    val attachmentStatusLabel: String = "",
    val showToolsSheet: Boolean = false,
    val toolsInitialTab: ToolsTab = ToolsTab.EXPLORE,
    val showCreateSkillDialog: Boolean = false,
    val editingSkill: AgentSkillDoc? = null,
    val connectors: Map<AgentConnectorId, Boolean> = AgentConnectorId.defaultMap(),
    val conversationFolders: Map<String, String> = emptyMap(),
    val favoriteMessages: List<FavoriteMessageItem> = emptyList(),
    val activeFolderFilter: String = "Semua",
    val conversationSummaries: Map<String, String> = emptyMap()
)

@OptIn(ExperimentalCoroutinesApi::class)
class MelViewModel(
    private val repository: MelFirestoreRepository,
    private val aiService: MelAiService,
    val currentUserId: String,
    val userDisplayName: String,
    val userEmail: String,
    val isDevAccount: Boolean = false
) : ViewModel() {

    private val _uiState = MutableStateFlow(MelUiState())
    val uiState: StateFlow<MelUiState> = _uiState.asStateFlow()

    private val _activeConvId = MutableStateFlow<String?>(null)
    private var generationJob: Job? = null
    private var cotTimerJob: Job? = null
    private var happyResetJob: Job? = null
    private var toastClearJob: Job? = null
    private var profileSyncedOnce = false

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w(VM_TAG, "Failed observing user profile", fsError ?: error)
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = null
        )

    val conversations: StateFlow<List<ConversationDoc>> = repository.observeConversations(currentUserId)
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w(VM_TAG, "Failed observing conversations", root)
            _uiState.update { it.copy(errorBanner = root.message ?: "Gagal memuat riwayat percakapan.") }
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val messages: StateFlow<List<ChatMessageDoc>> = _activeConvId
        .flatMapLatest { convId ->
            if (convId.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                repository.observeMessages(currentUserId, convId)
                    .map { it }
                    .catch { error ->
                        val fsError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsError == null && error is CancellationException) throw error
                        val root = fsError ?: error
                        Log.w(VM_TAG, "Failed observing messages", root)
                        _uiState.update { it.copy(errorBanner = root.message ?: "Gagal memuat pesan.") }
                        emit(emptyList())
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val skills: StateFlow<List<AgentSkillDoc>> = repository.observeSkills(currentUserId)
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w(VM_TAG, "Failed observing skills", fsError ?: error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    private var connectorsLoaded = false
    private var workspaceLoaded = false
    private var appContextRef: Context? = null

    fun loadConnectors(context: Context) {
        appContextRef = context.applicationContext
        if (connectorsLoaded) return
        connectorsLoaded = true
        val loaded = AgentConnectorPrefs.loadAll(context, currentUserId)
        _uiState.update { it.copy(connectors = loaded) }
    }

    fun loadWorkspaceMemory(context: Context) {
        appContextRef = context.applicationContext
        if (workspaceLoaded) return
        workspaceLoaded = true
        val snap = MelWorkspaceStore.load(context, currentUserId)
        _uiState.update {
            it.copy(
                conversationFolders = snap.folders,
                favoriteMessages = snap.favorites,
                conversationSummaries = snap.summaries
            )
        }
    }

    fun setFolderFilter(folder: String) {
        _uiState.update { it.copy(activeFolderFilter = folder) }
    }

    fun setConversationFolder(context: Context, convId: String, folder: String?) {
        val next = _uiState.value.conversationFolders.toMutableMap()
        if (folder.isNullOrBlank()) {
            next.remove(convId)
        } else {
            next[convId] = folder
        }
        MelWorkspaceStore.saveFolders(context, currentUserId, next)
        _uiState.update { it.copy(conversationFolders = next) }
        showToast(if (folder.isNullOrBlank()) "Dipindahkan ke Semua" else "Dimasukkan ke folder $folder")
    }

    fun toggleFavoriteMessage(context: Context, message: ChatMessageDoc) {
        val convId = _activeConvId.value ?: return
        val current = _uiState.value.favoriteMessages.toMutableList()
        val existingIdx = current.indexOfFirst { it.messageId == message.id }
        val added: Boolean
        if (existingIdx >= 0) {
            current.removeAt(existingIdx)
            added = false
        } else {
            val convTitle = conversations.value.firstOrNull { it.id == convId }?.title ?: "Percakapan"
            val snippet = message.text.replace(Regex("\\s+"), " ").trim().take(220)
            current.add(
                0,
                FavoriteMessageItem(
                    messageId = message.id,
                    convId = convId,
                    convTitle = convTitle,
                    snippet = snippet,
                    savedAtMs = System.currentTimeMillis()
                )
            )
            added = true
        }
        val trimmed = current.take(80)
        MelWorkspaceStore.saveFavorites(context, currentUserId, trimmed)
        _uiState.update { it.copy(favoriteMessages = trimmed) }
        showToast(if (added) "Disimpan ke Favorit" else "Dihapus dari Favorit")
    }

    fun removeFavoriteMessage(context: Context, messageId: String) {
        val next = _uiState.value.favoriteMessages.filterNot { it.messageId == messageId }
        MelWorkspaceStore.saveFavorites(context, currentUserId, next)
        _uiState.update { it.copy(favoriteMessages = next) }
        showToast("Dihapus dari Favorit")
    }

    fun isConnectorEnabled(id: AgentConnectorId): Boolean =
        _uiState.value.connectors[id] ?: id.defaultEnabled

    fun toggleConnector(context: Context, id: AgentConnectorId, enabled: Boolean) {
        AgentConnectorPrefs.setEnabled(context, currentUserId, id, enabled)
        _uiState.update { state ->
            state.copy(connectors = state.connectors + (id to enabled))
        }
        showToast(if (enabled) "${id.title} diaktifkan" else "${id.title} dinonaktifkan")
    }

    fun openToolsSheet(tab: ToolsTab = ToolsTab.EXPLORE) {
        if (_uiState.value.appMode != AppMode.AGENT) return
        _uiState.update { it.copy(showToolsSheet = true, toolsInitialTab = tab) }
    }

    fun closeToolsSheet() {
        _uiState.update { it.copy(showToolsSheet = false) }
    }

    fun openCreateSkillDialog(editing: AgentSkillDoc? = null) {
        _uiState.update { it.copy(showCreateSkillDialog = true, editingSkill = editing) }
    }

    fun closeCreateSkillDialog() {
        _uiState.update { it.copy(showCreateSkillDialog = false, editingSkill = null) }
    }

    fun installPresetSkill(preset: PresetAgentSkill) {
        viewModelScope.launch {
            repository.saveSkill(
                userId = currentUserId,
                slug = preset.slug,
                title = preset.title,
                description = preset.description,
                instructions = preset.instructions,
                category = preset.category,
                enabled = true,
                isPreset = true
            )
                .onSuccess { showToast("@${preset.slug} dipasang ke Keahlian") }
                .onFailure { err -> showToast(err.message ?: "Gagal memasang keahlian") }
        }
    }

    fun installSharedSkill(
        slug: String,
        title: String,
        description: String,
        instructions: String
    ) {
        viewModelScope.launch {
            repository.saveSkill(
                userId = currentUserId,
                slug = slug,
                title = title,
                description = description,
                instructions = instructions,
                category = "MelChat",
                enabled = true,
                isPreset = false
            )
                .onSuccess { showToast("@$slug dipasang ke Tools") }
                .onFailure { err -> showToast(err.message ?: "Gagal memasang keahlian") }
        }
    }

    fun saveCustomSkill(
        slug: String,
        title: String,
        description: String,
        instructions: String,
        category: String
    ) {
        val editing = _uiState.value.editingSkill
        viewModelScope.launch {
            repository.saveSkill(
                userId = currentUserId,
                slug = editing?.slug ?: slug,
                title = title,
                description = description,
                instructions = instructions,
                category = category,
                enabled = editing?.enabled ?: true,
                isPreset = editing?.isPreset ?: false
            )
                .onSuccess {
                    closeCreateSkillDialog()
                    showToast(if (editing == null) "Keahlian @$slug dibuat" else "Keahlian diperbarui")
                }
                .onFailure { err -> showToast(err.message ?: "Gagal menyimpan keahlian") }
        }
    }

    fun toggleSkill(skill: AgentSkillDoc, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleSkillEnabled(currentUserId, skill.slug, enabled)
                .onSuccess {
                    showToast(if (enabled) "@${skill.slug} diaktifkan" else "@${skill.slug} dinonaktifkan")
                }
                .onFailure { showToast("Gagal memperbarui status keahlian") }
        }
    }

    fun deleteSkill(skill: AgentSkillDoc) {
        viewModelScope.launch {
            repository.deleteSkill(currentUserId, skill.slug)
                .onSuccess { showToast("@${skill.slug} dihapus") }
                .onFailure { showToast("Gagal menghapus keahlian") }
        }
    }

    fun insertSkillMention(mention: String) {
        _uiState.update { state ->
            val current = state.inputText
            val updated = if (current.contains(Regex("(^|\\s)@[a-zA-Z0-9-]*$"))) {
                applyMentionReplacement(current, mention)
            } else if (current.isBlank()) {
                "$mention "
            } else {
                "$current $mention "
            }
            state.copy(inputText = updated, showToolsSheet = false)
        }
    }

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, userDisplayName, userEmail)
                .onFailure { err ->
                    _uiState.update { it.copy(errorBanner = "Gagal menyiapkan profil akun: ${err.localizedMessage}") }
                }
        }
        viewModelScope.launch {
            userProfile.collect { profile ->
                if (profile != null) {
                    if (!profileSyncedOnce) {
                        profileSyncedOnce = true
                        _uiState.update {
                            it.copy(
                                darkMode = profile.darkMode,
                                modelMode = MelModelMode.fromWire(profile.preferredModel)
                            )
                        }
                    }
                    maybeResetCreditsSilently(profile)
                }
            }
        }
    }

    private var creditResetInFlight = false

    private fun maybeResetCreditsSilently(profile: UserProfile) {
        if (isDevAccount || creditResetInFlight) return
        val now = System.currentTimeMillis()
        val lastReset = profile.lastCreditResetAt.takeIf { it > 0L }
            ?: (profile.createdAt?.toDate()?.time ?: now)
        if (now - lastReset >= CREDIT_RESET_INTERVAL_MS && profile.credits < MAX_MEL_CREDITS) {
            creditResetInFlight = true
            viewModelScope.launch {
                repository.updateCreditsWithResetTime(currentUserId, MAX_MEL_CREDITS, now)
                creditResetInFlight = false
            }
        } else if (profile.lastCreditResetAt == 0L) {
            creditResetInFlight = true
            viewModelScope.launch {
                repository.updateCreditsWithResetTime(currentUserId, profile.credits, lastReset)
                creditResetInFlight = false
            }
        }
    }

    fun onInputChange(text: String) {
        _uiState.update { it.copy(inputText = text) }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setVoiceRecording(recording: Boolean, statusLabel: String = "Mendengarkan…") {
        _uiState.update {
            it.copy(
                isRecordingVoice = recording,
                voiceStatusLabel = if (recording) statusLabel else "",
                voiceLevel = if (recording) it.voiceLevel else 0f,
                voicePartialText = if (recording) it.voicePartialText else ""
            )
        }
    }

    fun setProcessingAttachment(processing: Boolean, label: String = "") {
        _uiState.update {
            it.copy(
                isProcessingAttachment = processing,
                attachmentStatusLabel = if (processing) label else ""
            )
        }
    }

    fun updateVoiceLevel(level: Float) {
        _uiState.update { it.copy(voiceLevel = level.coerceIn(0f, 1f)) }
    }

    fun updateVoiceStatus(label: String) {
        _uiState.update { it.copy(voiceStatusLabel = label) }
    }

    fun updateVoicePartial(partial: String) {
        _uiState.update { it.copy(voicePartialText = partial.trim()) }
    }

    fun appendVoiceTranscript(transcript: String) {
        val clean = transcript.trim()
        if (clean.isEmpty()) return
        _uiState.update { state ->
            val updated = if (state.inputText.isBlank()) clean else "${state.inputText} $clean"
            state.copy(inputText = updated, voicePartialText = "", voiceLevel = 0f)
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorBanner = null) }
    }

    fun showToast(message: String) {
        toastClearJob?.cancel()
        _uiState.update { it.copy(toastMessage = message) }
        toastClearJob = viewModelScope.launch {
            delay(2300L)
            _uiState.update { it.copy(toastMessage = null) }
        }
    }

    fun triggerHappyBlob(message: String? = "Halo, aku Mel!") {
        if (_uiState.value.streamState !is StreamState.Idle) return
        happyResetJob?.cancel()
        _uiState.update { it.copy(blobMood = BlobMood.HAPPY) }
        if (!message.isNullOrBlank()) showToast(message)
        happyResetJob = viewModelScope.launch {
            delay(2400L)
            if (_uiState.value.streamState is StreamState.Idle) {
                _uiState.update { it.copy(blobMood = BlobMood.IDLE) }
            }
        }
    }

    fun setAppMode(mode: AppMode) {
        if (_uiState.value.appMode == mode) return
        _uiState.update {
            it.copy(
                appMode = mode,
                modelMode = if (mode == AppMode.AGENT) MelModelMode.MEL_4_QUANTUM else it.modelMode,
                blobMood = if (mode == AppMode.AGENT) BlobMood.THINKING else BlobMood.IDLE,
                showToolsSheet = if (mode == AppMode.CHAT) false else it.showToolsSheet,
                sandbox = if (mode == AppMode.CHAT) it.sandbox.copy(visible = false) else it.sandbox
            )
        }
        if (mode == AppMode.AGENT) {
            showToast("Mode Agent aktif · Mel 4.0 Quantum")
            viewModelScope.launch {
                delay(850L)
                if (_uiState.value.streamState is StreamState.Idle) {
                    _uiState.update { it.copy(blobMood = BlobMood.IDLE) }
                }
            }
        } else {
            showToast("Kembali ke Percakapan")
        }
    }

    fun setModelMode(modelMode: MelModelMode) {
        if (_uiState.value.appMode == AppMode.AGENT) {
            _uiState.update { it.copy(modelMode = MelModelMode.MEL_4_QUANTUM) }
            return
        }
        _uiState.update { it.copy(modelMode = modelMode) }
        showToast("Model dipilih: ${modelMode.displayName}")
        viewModelScope.launch {
            repository.updatePreferredModel(currentUserId, modelMode)
        }
    }

    fun toggleTheme() {
        val next = !_uiState.value.darkMode
        _uiState.update { it.copy(darkMode = next) }
        viewModelScope.launch {
            repository.updateDarkMode(currentUserId, next)
        }
    }

    fun completeOnboarding(
        displayName: String,
        birthDay: Int,
        birthMonth: Int,
        birthYear: Int,
        updatesOptIn: Boolean
    ) {
        val cleanName = displayName.trim().ifBlank { userDisplayName }
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            repository.completeOnboarding(
                userId = currentUserId,
                displayName = cleanName,
                birthDay = birthDay,
                birthMonth = birthMonth,
                birthYear = birthYear,
                updatesOptIn = updatesOptIn,
                termsAcceptedAt = now
            )
                .onSuccess { showToast("Selamat datang, $cleanName!") }
                .onFailure { showToast("Gagal menyimpan pengaturan profil") }
        }
    }

    fun updateProfileDetails(
        displayName: String,
        username: String,
        bio: String,
        birthDay: Int,
        birthMonth: Int,
        birthYear: Int
    ) {
        val cleanName = displayName.trim().ifBlank { userDisplayName }
        val cleanUsername = username.trim().lowercase()
            .removePrefix("@")
            .replace(Regex("[^a-z0-9._]"), "")
            .ifBlank { defaultUsernameFrom(cleanName, userEmail) }
        val cleanBio = bio.trim().take(200)
        viewModelScope.launch {
            repository.updateProfileDetails(
                userId = currentUserId,
                displayName = cleanName,
                username = cleanUsername,
                bio = cleanBio,
                birthDay = birthDay,
                birthMonth = birthMonth,
                birthYear = birthYear
            )
                .onSuccess { showToast("Profil berhasil disimpan") }
                .onFailure { err ->
                    showToast(err.message?.takeIf { it.isNotBlank() } ?: "Gagal menyimpan perubahan profil")
                }
        }
    }

    fun addAttachment(attachment: PendingAttachment) {
        _uiState.update { state ->
            if (state.attachments.size >= 5) {
                state
            } else {
                state.copy(attachments = state.attachments + attachment)
            }
        }
    }

    fun removeAttachment(attachmentId: String) {
        _uiState.update { state ->
            state.copy(attachments = state.attachments.filterNot { it.id == attachmentId })
        }
    }

    fun startNewChat() {
        stopGeneration()
        _activeConvId.value = null
        _uiState.update {
            it.copy(
                activeConversationId = null,
                inputText = "",
                attachments = emptyList(),
                editingMessageId = null,
                errorBanner = null,
                blobMood = BlobMood.IDLE
            )
        }
    }

    fun selectConversation(convId: String) {
        stopGeneration()
        _activeConvId.value = convId
        _uiState.update {
            it.copy(
                activeConversationId = convId,
                editingMessageId = null,
                errorBanner = null,
                blobMood = BlobMood.IDLE
            )
        }
    }

    fun renameConversation(convId: String, newTitle: String) {
        viewModelScope.launch {
            repository.renameConversation(currentUserId, convId, newTitle)
                .onSuccess { showToast("Judul diperbarui") }
                .onFailure { showToast("Gagal mengubah judul") }
        }
    }

    fun togglePinConversation(convId: String, pinned: Boolean) {
        viewModelScope.launch {
            repository.togglePinConversation(currentUserId, convId, pinned)
                .onSuccess { showToast(if (pinned) "Percakapan disematkan" else "Sematan dilepas") }
        }
    }

    fun deleteConversation(convId: String) {
        viewModelScope.launch {
            if (_activeConvId.value == convId) {
                stopGeneration()
                _activeConvId.value = null
                _uiState.update { it.copy(activeConversationId = null) }
            }
            repository.deleteConversationWithMessages(currentUserId, convId)
                .onSuccess { showToast("Percakapan dihapus") }
                .onFailure { showToast("Gagal menghapus percakapan") }
        }
    }

    fun toggleCotForMessage(messageId: String) {
        _uiState.update { state ->
            val next = if (messageId in state.expandedCotMessageIds) {
                state.expandedCotMessageIds - messageId
            } else {
                state.expandedCotMessageIds + messageId
            }
            state.copy(expandedCotMessageIds = next)
        }
    }

    fun toggleStreamingCotExpanded() {
        _uiState.update { state ->
            when (val st = state.streamState) {
                is StreamState.Thinking -> state.copy(streamState = st.copy(expanded = !st.expanded))
                is StreamState.Streaming -> state.copy(streamState = st.copy(cotExpanded = !st.cotExpanded))
                StreamState.Idle -> state
            }
        }
    }

    fun startEditingMessage(messageId: String?) {
        _uiState.update { it.copy(editingMessageId = messageId) }
    }

    fun toggleFeedback(message: ChatMessageDoc, targetValue: Int) {
        val convId = _activeConvId.value ?: return
        val next = if (message.liked == targetValue) 0 else targetValue
        viewModelScope.launch {
            repository.updateMessageFeedback(currentUserId, convId, message.id, next)
                .onSuccess {
                    if (next == 1) triggerHappyBlob("Terima kasih atas masukannya")
                }
        }
    }

    fun sendOrStop(forcedPrompt: String? = null) {
        if (_uiState.value.streamState !is StreamState.Idle) {
            stopGeneration()
            return
        }

        val state = _uiState.value
        val prompt = (forcedPrompt ?: state.inputText).trim()
        val pendingAttachments = state.attachments.toList()
        if (prompt.isEmpty() && pendingAttachments.isEmpty()) return

        val profileSnap = userProfile.value
        val nowMs = System.currentTimeMillis()
        val lastReset = profileSnap?.lastCreditResetAt?.takeIf { it > 0L }
            ?: (profileSnap?.createdAt?.toDate()?.time ?: nowMs)
        val eligibleSilentReset = profileSnap != null &&
            (nowMs - lastReset >= CREDIT_RESET_INTERVAL_MS) &&
            profileSnap.credits < MAX_MEL_CREDITS

        val currentCredits = if (eligibleSilentReset) {
            viewModelScope.launch {
                repository.updateCreditsWithResetTime(currentUserId, MAX_MEL_CREDITS, nowMs)
            }
            MAX_MEL_CREDITS
        } else {
            profileSnap?.credits ?: MAX_MEL_CREDITS
        }
        val cost = state.modelMode.creditCost

        val effectivePrompt = prompt.ifBlank { "Mohon periksa lampiran ini." }
        val priorHistory = messages.value.toList()
        val mode = state.appMode
        val modelMode = state.modelMode

        _uiState.update {
            it.copy(
                inputText = "",
                attachments = emptyList(),
                errorBanner = null,
                editingMessageId = null
            )
        }

        generationJob = viewModelScope.launch {
            val isNewConv = _activeConvId.value.isNullOrBlank()
            val convId = if (isNewConv) {
                val initialTitle = effectivePrompt.take(44)
                val created = repository.createConversation(
                    userId = currentUserId,
                    title = initialTitle,
                    mode = mode,
                    modelMode = modelMode,
                    preview = effectivePrompt.take(160)
                )
                created.getOrElse { err ->
                    _uiState.update {
                        it.copy(
                            inputText = prompt,
                            errorBanner = "Gagal membuat percakapan: ${err.localizedMessage}"
                        )
                    }
                    return@launch
                }
            } else {
                _activeConvId.value!!
            }

            if (isNewConv) {
                _activeConvId.value = convId
                _uiState.update { it.copy(activeConversationId = convId) }
                launch {
                    val autoTitle = aiService.generateConversationTitle(effectivePrompt)
                    repository.renameConversation(currentUserId, convId, autoTitle)
                }
            }

            val seqUser = System.currentTimeMillis()
            val userSave = repository.addMessage(
                userId = currentUserId,
                convId = convId,
                role = "user",
                text = effectivePrompt,
                modelName = modelMode.displayName,
                seq = seqUser,
                attachmentLabels = pendingAttachments.map { it.name }
            )
            if (userSave.isFailure) {
                _uiState.update { it.copy(errorBanner = "Gagal menyimpan pesan pengguna.") }
                return@launch
            }

            // If credits are depleted (non-dev only), Mel AI replies briefly without mentioning any reset schedule.
            if (!isDevAccount && currentCredits < cost) {
                val depletedReply = "Maaf, saldo kredit Mel Coin kamu saat ini sudah habis. Silakan coba lagi nanti ya."
                repository.addMessage(
                    userId = currentUserId,
                    convId = convId,
                    role = "assistant",
                    text = depletedReply,
                    modelName = modelMode.displayName,
                    seq = seqUser + 1L
                )
                repository.updateConversationMeta(
                    userId = currentUserId,
                    convId = convId,
                    preview = depletedReply.take(160),
                    mode = mode,
                    modelMode = modelMode
                )
                _uiState.update { it.copy(streamState = StreamState.Idle, blobMood = BlobMood.IDLE) }
                return@launch
            }

            // Deduct credits in background (bypassed for verified Dev account)
            if (!isDevAccount) {
                repository.updateCredits(currentUserId, (currentCredits - cost).coerceAtLeast(0L))
            }

            val terminalConnectorOn = isConnectorEnabled(AgentConnectorId.TERMINAL)
            val shouldAutoOpenTerminal = terminalConnectorOn && (mode == AppMode.AGENT || isCodingPrompt(effectivePrompt))
            if (shouldAutoOpenTerminal) {
                _uiState.update { current ->
                    current.copy(
                        sandbox = current.sandbox.copy(
                            visible = true,
                            isRunning = true,
                            activeTab = SandboxTab.TERMINAL
                        )
                    )
                }
                appendTerminalLog(
                    "$ mel-agent exec --model ${modelMode.wireValue} \"${effectivePrompt.take(48)}\"",
                    TerminalLineKind.CMD
                )
                appendTerminalLog("→ Menyiapkan workspace dan menganalisis kebutuhan kode…", TerminalLineKind.MUTED)
            }

            runAiStreaming(
                convId = convId,
                mode = mode,
                modelMode = modelMode,
                priorHistory = priorHistory,
                userPrompt = effectivePrompt,
                attachments = pendingAttachments,
                assistantSeq = seqUser + 1L,
                isCodingTask = shouldAutoOpenTerminal
            )
        }
    }

    fun editAndResendMessage(message: ChatMessageDoc, updatedText: String) {
        val convId = _activeConvId.value ?: return
        val clean = updatedText.trim()
        if (clean.isEmpty() || _uiState.value.streamState !is StreamState.Idle) return

        val priorHistory = messages.value.takeWhile { it.seq < message.seq }
        val mode = _uiState.value.appMode
        val modelMode = _uiState.value.modelMode

        _uiState.update { it.copy(editingMessageId = null, errorBanner = null) }

        generationJob = viewModelScope.launch {
            repository.updateMessageText(currentUserId, convId, message.id, clean)
            repository.deleteMessagesAfterSeq(currentUserId, convId, message.seq)
            runAiStreaming(
                convId = convId,
                mode = mode,
                modelMode = modelMode,
                priorHistory = priorHistory,
                userPrompt = clean,
                attachments = emptyList(),
                assistantSeq = message.seq + 1L
            )
        }
    }

    fun regenerateLastReply() {
        val convId = _activeConvId.value ?: return
        if (_uiState.value.streamState !is StreamState.Idle) return
        val currentMessages = messages.value
        val lastAssistant = currentMessages.lastOrNull() ?: return
        if (lastAssistant.role != "assistant") return
        val prevUser = currentMessages.dropLast(1).lastOrNull { it.role == "user" } ?: return
        val priorHistory = currentMessages.takeWhile { it.seq < prevUser.seq }
        val mode = _uiState.value.appMode
        val modelMode = _uiState.value.modelMode

        generationJob = viewModelScope.launch {
            repository.deleteMessage(currentUserId, convId, lastAssistant.id)
            runAiStreaming(
                convId = convId,
                mode = mode,
                modelMode = modelMode,
                priorHistory = priorHistory,
                userPrompt = prevUser.text,
                attachments = emptyList(),
                assistantSeq = System.currentTimeMillis()
            )
        }
    }

    private suspend fun runAiStreaming(
        convId: String,
        mode: AppMode,
        modelMode: MelModelMode,
        priorHistory: List<ChatMessageDoc>,
        userPrompt: String,
        attachments: List<PendingAttachment>,
        assistantSeq: Long,
        isCodingTask: Boolean = mode == AppMode.AGENT || isCodingPrompt(userPrompt)
    ) {
        val effectiveModelMode = if (mode == AppMode.AGENT) MelModelMode.MEL_4_QUANTUM else modelMode
        val useCot = effectiveModelMode == MelModelMode.MEL_4_QUANTUM || mode == AppMode.AGENT
        var resolvedSteps: List<String> = if (useCot) {
            buildReasoningSteps(userPrompt, mode, attachments).map { it.toPersistedLine() }
        } else {
            emptyList()
        }
        val startMs = System.currentTimeMillis()

        _uiState.update {
            it.copy(
                blobMood = BlobMood.THINKING,
                streamState = StreamState.Thinking(
                    conversationId = convId,
                    steps = resolvedSteps,
                    activeStepIndex = 0,
                    expanded = useCot,
                    assistantSeq = assistantSeq
                )
            )
        }

        cotTimerJob?.cancel()
        if (resolvedSteps.size > 1) {
            cotTimerJob = viewModelScope.launch {
                for (idx in 1 until resolvedSteps.size) {
                    delay(700L)
                    _uiState.update { state ->
                        val st = state.streamState
                        if (st is StreamState.Thinking && st.conversationId == convId) {
                            state.copy(streamState = st.copy(activeStepIndex = idx.coerceAtMost(st.steps.lastIndex.coerceAtLeast(0))))
                        } else state
                    }
                }
            }
        }

        val memorySummary = _uiState.value.conversationSummaries[convId].orEmpty()
        val extraAgentInstructions = buildString {
            if (memorySummary.isNotBlank()) {
                append("Ringkasan konteks obrolan sebelumnya (wajib diingat):\n")
                append(memorySummary)
            }
            if (mode == AppMode.AGENT) {
                val agentExtra = buildAgentSkillsPrompt(
                    prompt = userPrompt,
                    skills = skills.value,
                    connectors = _uiState.value.connectors
                )
                if (agentExtra.isNotBlank()) {
                    if (isNotEmpty()) append("\n\n")
                    append(agentExtra)
                }
            }
        }

        if (priorHistory.size > 18) {
            val earlierChunk = priorHistory.dropLast(12)
            viewModelScope.launch {
                val summary = aiService.summarizeConversationContext(earlierChunk)
                if (!summary.isNullOrBlank()) {
                    val nextMap = _uiState.value.conversationSummaries + (convId to summary)
                    appContextRef?.let { ctx ->
                        MelWorkspaceStore.saveSummaries(ctx, currentUserId, nextMap)
                    }
                    _uiState.update { it.copy(conversationSummaries = nextMap) }
                }
            }
        }

        var durationText = ""
        var switchedToStreaming = false
        try {
            val rawReply = aiService.streamReply(
                appMode = mode,
                modelMode = effectiveModelMode,
                priorHistory = priorHistory,
                userPrompt = userPrompt,
                attachments = attachments,
                extraSystemInstructions = extraAgentInstructions,
                includeCotPlan = useCot,
                onFirstChunk = {
                    if (!useCot) {
                        switchedToStreaming = true
                        cotTimerJob?.cancel()
                        val elapsedSec = ((System.currentTimeMillis() - startMs).coerceAtLeast(100L)) / 1000.0
                        durationText = String.format(Locale.forLanguageTag("id-ID"), "%.1f dtk", elapsedSec)
                        _uiState.update {
                            it.copy(
                                blobMood = BlobMood.SPEAKING,
                                streamState = StreamState.Streaming(
                                    conversationId = convId,
                                    partialText = "",
                                    steps = emptyList(),
                                    durationText = durationText,
                                    cotExpanded = false,
                                    assistantSeq = assistantSeq
                                )
                            )
                        }
                    }
                },
                onTextUpdate = { accumulated ->
                    if (!useCot) {
                        _uiState.update { state ->
                            val st = state.streamState
                            if (st is StreamState.Streaming && st.conversationId == convId) {
                                state.copy(streamState = st.copy(partialText = accumulated))
                            } else state
                        }
                    } else {
                        val parsed = CotStepParser.extractFromStreamingBuffer(accumulated)
                        if (parsed.steps.isNotEmpty()) {
                            resolvedSteps = parsed.steps.map { it.toPersistedLine() }
                        }
                        if (parsed.isWaitingForStepsClose || parsed.cleanText.isBlank()) {
                            cotTimerJob?.cancel()
                            _uiState.update { state ->
                                val st = state.streamState
                                if (st is StreamState.Thinking && st.conversationId == convId) {
                                    state.copy(
                                        streamState = st.copy(
                                            steps = resolvedSteps,
                                            activeStepIndex = resolvedSteps.lastIndex.coerceAtLeast(0),
                                            expanded = true
                                        )
                                    )
                                } else state
                            }
                        } else {
                            if (!switchedToStreaming) {
                                switchedToStreaming = true
                                cotTimerJob?.cancel()
                                val elapsedSec = ((System.currentTimeMillis() - startMs).coerceAtLeast(100L)) / 1000.0
                                durationText = String.format(Locale.forLanguageTag("id-ID"), "%.1f dtk", elapsedSec)
                                _uiState.update {
                                    it.copy(
                                        blobMood = BlobMood.SPEAKING,
                                        streamState = StreamState.Streaming(
                                            conversationId = convId,
                                            partialText = parsed.cleanText,
                                            steps = resolvedSteps,
                                            durationText = durationText,
                                            cotExpanded = false,
                                            assistantSeq = assistantSeq
                                        )
                                    )
                                }
                            } else {
                                _uiState.update { state ->
                                    val st = state.streamState
                                    if (st is StreamState.Streaming && st.conversationId == convId) {
                                        state.copy(
                                            streamState = st.copy(
                                                partialText = parsed.cleanText,
                                                steps = resolvedSteps
                                            )
                                        )
                                    } else state
                                }
                            }
                        }
                    }
                }
            )

            cotTimerJob?.cancel()
            val finalParsed = if (useCot) CotStepParser.extractFromStreamingBuffer(rawReply) else null
            val reply = (finalParsed?.cleanText ?: rawReply).trim()
            if (finalParsed != null && finalParsed.steps.isNotEmpty()) {
                resolvedSteps = finalParsed.steps.map { it.toPersistedLine() }
            }

            if (reply.isBlank()) {
                _uiState.update {
                    it.copy(
                        streamState = StreamState.Idle,
                        blobMood = BlobMood.IDLE,
                        errorBanner = "Model mengembalikan jawaban kosong. Silakan coba lagi."
                    )
                }
                return
            }

            if (durationText.isEmpty()) {
                val elapsedSec = ((System.currentTimeMillis() - startMs).coerceAtLeast(100L)) / 1000.0
                durationText = String.format(Locale.forLanguageTag("id-ID"), "%.1f dtk", elapsedSec)
            }

            repository.addMessage(
                userId = currentUserId,
                convId = convId,
                role = "assistant",
                text = reply,
                modelName = effectiveModelMode.displayName,
                seq = assistantSeq,
                cotSummary = if (resolvedSteps.isNotEmpty()) resolvedSteps.joinToString("\n") else null,
                cotDurationText = if (resolvedSteps.isNotEmpty()) durationText else null
            )

            // Clear streaming state immediately so the persisted Firestore snapshot never overlaps it.
            _uiState.update {
                it.copy(
                    streamState = StreamState.Idle,
                    blobMood = BlobMood.IDLE
                )
            }

            repository.updateConversationMeta(
                userId = currentUserId,
                convId = convId,
                preview = reply.replace("\n", " ").take(180),
                mode = mode,
                modelMode = effectiveModelMode
            )

            if (isCodingTask) {
                val extracted = extractFirstCodeBlock(reply)
                if (extracted != null) {
                    val (lang, code) = extracted
                    val fileName = fileNameForLanguage(lang)
                    val lines = code.lines().size
                    val bytes = code.toByteArray(Charsets.UTF_8).size
                    appendTerminalLog("$ mel-agent write $fileName ($lines baris, $bytes byte)", TerminalLineKind.CMD)
                    if (lang == "html") {
                        val hasStyle = code.contains("<style", ignoreCase = true)
                        val hasScript = code.contains("<script", ignoreCase = true)
                        appendTerminalLog(
                            "✓ Verifikasi markup selesai (CSS: ${if (hasStyle) "aktif" else "inline"}, JS: ${if (hasScript) "aktif" else "tidak ada"})",
                            TerminalLineKind.OK
                        )
                    } else {
                        appendTerminalLog("✓ File $fileName disimpan ke workspace", TerminalLineKind.OK)
                    }
                    _uiState.update { state ->
                        state.copy(
                            sandbox = state.sandbox.copy(
                                isRunning = false,
                                language = lang,
                                fileName = fileName,
                                code = code
                            )
                        )
                    }
                } else {
                    appendTerminalLog("✓ Eksekusi selesai dalam $durationText", TerminalLineKind.OK)
                    _uiState.update { state ->
                        state.copy(sandbox = state.sandbox.copy(isRunning = false))
                    }
                }
            }

            _uiState.update {
                it.copy(
                    streamState = StreamState.Idle,
                    blobMood = BlobMood.IDLE
                )
            }
        } catch (e: TimeoutCancellationException) {
            cotTimerJob?.cancel()
            Log.e(VM_TAG, "AI generation timed out", e)
            if (isCodingTask) appendTerminalLog("× Eksekusi melebihi batas waktu", TerminalLineKind.MUTED)
            _uiState.update {
                it.copy(
                    streamState = StreamState.Idle,
                    blobMood = BlobMood.IDLE,
                    sandbox = it.sandbox.copy(isRunning = false),
                    errorBanner = "Permintaan melebihi batas waktu. Silakan coba kembali."
                )
            }
        } catch (e: CancellationException) {
            cotTimerJob?.cancel()
            val st = _uiState.value.streamState
            if (st is StreamState.Streaming && st.partialText.isNotBlank()) {
                // Save partial answer if stopped by user
                viewModelScope.launch {
                    repository.addMessage(
                        userId = currentUserId,
                        convId = convId,
                        role = "assistant",
                        text = st.partialText,
                        modelName = modelMode.displayName,
                        seq = assistantSeq,
                        cotSummary = if (resolvedSteps.isNotEmpty()) resolvedSteps.joinToString("\n") else null,
                        cotDurationText = durationText.ifBlank { null }
                    )
                }
            }
            if (isCodingTask) appendTerminalLog("• Proses dihentikan oleh pengguna", TerminalLineKind.MUTED)
            _uiState.update {
                it.copy(
                    streamState = StreamState.Idle,
                    blobMood = BlobMood.IDLE,
                    sandbox = it.sandbox.copy(isRunning = false)
                )
            }
            throw e
        } catch (e: Exception) {
            cotTimerJob?.cancel()
            Log.e(VM_TAG, "AI generation failed", e)
            val rawMessage = e.localizedMessage.orEmpty()
            val friendlyMessage = if (rawMessage.contains("app check", ignoreCase = true) ||
                rawMessage.contains("attestation", ignoreCase = true)
            ) {
                val diag = if (AppCheckDiagnostics.firstError == null && AppCheckDiagnostics.lastTokenLength == null) {
                    try {
                        val token = FirebaseAppCheck.getInstance().getAppCheckToken(false).await().token
                        AppCheckDiagnostics.lastTokenLength = token.length
                        "${AppCheckDiagnostics.summary()} (token ok, ditolak server)"
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (tokenErr: Exception) {
                        val formatted = AppCheckDiagnostics.formatThrowable(tokenErr)
                        AppCheckDiagnostics.firstError = formatted
                        AppCheckDiagnostics.summary()
                    }
                } else {
                    AppCheckDiagnostics.summary()
                }
                "$rawMessage\n[$diag]"
            } else {
                rawMessage.ifBlank { "Gagal menghubungi layanan AI." }
            }
            if (isCodingTask) appendTerminalLog("× Gagal: $friendlyMessage", TerminalLineKind.MUTED)
            _uiState.update {
                it.copy(
                    streamState = StreamState.Idle,
                    blobMood = BlobMood.IDLE,
                    sandbox = it.sandbox.copy(isRunning = false),
                    errorBanner = friendlyMessage
                )
            }
        }
    }

    fun stopGeneration() {
        cotTimerJob?.cancel()
        generationJob?.cancel()
        generationJob = null
        _uiState.update {
            it.copy(
                streamState = StreamState.Idle,
                blobMood = BlobMood.IDLE
            )
        }
    }

    // --- Mel Sandbox Workspace Actions ---
    fun toggleSandbox() {
        _uiState.update { state ->
            state.copy(sandbox = state.sandbox.copy(visible = !state.sandbox.visible))
        }
    }

    fun closeSandbox() {
        _uiState.update { state ->
            state.copy(sandbox = state.sandbox.copy(visible = false, isFullscreen = false))
        }
    }

    fun toggleSandboxFullscreen() {
        _uiState.update { state ->
            state.copy(sandbox = state.sandbox.copy(isFullscreen = !state.sandbox.isFullscreen))
        }
    }

    fun clearTerminalLogs() {
        _uiState.update { state ->
            state.copy(sandbox = state.sandbox.copy(terminalLogs = emptyList()))
        }
    }

    fun selectSandboxTab(tab: SandboxTab) {
        _uiState.update { state ->
            state.copy(sandbox = state.sandbox.copy(activeTab = tab))
        }
    }

    fun openCodeInSandbox(
        language: String,
        code: String,
        initialTab: SandboxTab = SandboxTab.PREVIEW,
        fullscreen: Boolean = false
    ) {
        if (initialTab == SandboxTab.PREVIEW && !isConnectorEnabled(AgentConnectorId.RUNTIME_PREVIEW)) {
            showToast("Aktifkan Mel Runtime WebView di Tools > Konektor terlebih dahulu")
            return
        }
        val cleanLang = language.lowercase().ifBlank { "html" }
        val fileName = fileNameForLanguage(cleanLang)
        val lines = code.lines().size
        appendTerminalLog("$ mel-runtime run $fileName ($lines baris)", TerminalLineKind.CMD)
        appendTerminalLog("✓ Workspace diperbarui (${initialTab.name.lowercase()})", TerminalLineKind.OK)
        _uiState.update { state ->
            state.copy(
                sandbox = state.sandbox.copy(
                    visible = true,
                    isFullscreen = fullscreen,
                    activeTab = initialTab,
                    language = cleanLang,
                    fileName = fileName,
                    code = code
                )
            )
        }
    }

    fun logConsoleMessage(level: String, message: String) {
        val trimmed = message.trim()
        if (trimmed.isEmpty()) return
        val kind = when (level.uppercase()) {
            "ERROR", "WARNING" -> TerminalLineKind.MUTED
            else -> TerminalLineKind.NORMAL
        }
        appendTerminalLog("[console.${level.lowercase()}] $trimmed", kind)
    }

    fun runSandboxCommand(rawCmd: String) {
        val cmd = rawCmd.trim()
        if (cmd.isEmpty()) return
        appendTerminalLog("$ $cmd", TerminalLineKind.CMD)
        val sandbox = _uiState.value.sandbox
        when (cmd.lowercase()) {
            "help" -> appendTerminalLog(
                "Perintah: help, ls, status, inspect, preview, whoami, date, clear",
                TerminalLineKind.MUTED
            )
            "ls" -> appendTerminalLog(
                "${sandbox.fileName}   mel-runtime.json   README.md",
                TerminalLineKind.NORMAL
            )
            "status" -> appendTerminalLog(
                "Workspace: mel-runtime (aktif) · Model: ${_uiState.value.modelMode.displayName} · File: ${sandbox.fileName}",
                TerminalLineKind.OK
            )
            "inspect" -> {
                val lines = sandbox.code.lines().size
                val bytes = sandbox.code.toByteArray(Charsets.UTF_8).size
                appendTerminalLog(
                    "File: ${sandbox.fileName} · Bahasa: ${sandbox.language} · $lines baris · $bytes byte",
                    TerminalLineKind.OK
                )
            }
            "preview" -> {
                appendTerminalLog("→ Membuka tab Pratinjau untuk ${sandbox.fileName}", TerminalLineKind.OK)
                selectSandboxTab(SandboxTab.PREVIEW)
            }
            "whoami" -> {
                val handle = userProfile.value?.username?.ifBlank {
                    defaultUsernameFrom(userDisplayName, userEmail)
                } ?: defaultUsernameFrom(userDisplayName, userEmail)
                appendTerminalLog("${userProfile.value?.displayName ?: userDisplayName} (@$handle)", TerminalLineKind.NORMAL)
            }
            "date" -> appendTerminalLog(
                SimpleDateFormat("EEE dd MMM yyyy HH:mm:ss", Locale.forLanguageTag("id-ID")).format(Date()),
                TerminalLineKind.NORMAL
            )
            "clear" -> _uiState.update { state ->
                state.copy(sandbox = state.sandbox.copy(terminalLogs = emptyList()))
            }
            else -> appendTerminalLog(
                "Perintah \"$cmd\" tidak dikenali. Ketik \"help\" untuk daftar perintah.",
                TerminalLineKind.MUTED
            )
        }
    }

    private fun appendTerminalLog(text: String, kind: TerminalLineKind) {
        _uiState.update { state ->
            val current = state.sandbox.terminalLogs.ifEmpty { defaultTerminalLogs() }
            state.copy(sandbox = state.sandbox.copy(terminalLogs = (current + TerminalEntry(text, kind)).takeLast(100)))
        }
    }

    private fun buildReasoningSteps(
        prompt: String,
        mode: AppMode,
        attachments: List<PendingAttachment> = emptyList()
    ): List<CotStepItem> {
        val q = prompt.lowercase()
        val hasImages = attachments.any { it.imageBitmap != null }
        val hasDocs = attachments.any { !it.textContent.isNullOrBlank() }
        val steps = mutableListOf<CotStepItem>()

        if (hasImages) {
            steps += CotStepItem(CotStepKind.IMAGE, "Membedah Referensi Visual & Tata Letak Gambar")
        }
        if (hasDocs) {
            steps += CotStepItem(CotStepKind.READ_DOC, "Membaca Dokumen & Lampiran File")
        }

        val isWebUi = listOf("html", "css", "web", "website", "landing page", "dashboard", "ui", "tampilan", "kartu", "form").any { q.contains(it) }
        val isReactNode = listOf("react", "tsx", "jsx", "next", "node", "express", "javascript", "js").any { q.contains(it) }
        val isPythonData = listOf("python", "py", "fastapi", "flask", "pandas", "sql", "json", "api").any { q.contains(it) }
        val isCodeAny = isWebUi || isReactNode || isPythonData || isCodingPrompt(prompt)

        when {
            mode == AppMode.AGENT || isWebUi || isReactNode -> {
                steps += CotStepItem(CotStepKind.FOUNDATION, "Membuat Fondasi Web & Sistem Desain")
                steps += CotStepItem(CotStepKind.STRUCTURE, "Membangun Struktur Komponen Responsif")
                if (hasImages || q.contains("desain") || q.contains("ui") || q.contains("modern")) {
                    steps += CotStepItem(CotStepKind.DESIGN, "Menyelaraskan Palet, Tipografi & Spasi UI/UX")
                }
                val codeLabel = when {
                    q.contains("react") || q.contains("tsx") -> "Menulis Kode React/TSX Satu File Utuh"
                    q.contains("node") -> "Menulis Kode Node.js & Logika Server Utuh"
                    q.contains("python") -> "Menulis Kode Python Utuh"
                    else -> "Menulis Kode HTML, CSS & JavaScript Utuh"
                }
                steps += CotStepItem(CotStepKind.CODE, codeLabel)
                steps += CotStepItem(CotStepKind.SIMPLIFY, "Menyederhanakan Logika & Menghapus Duplikasi")
                steps += CotStepItem(CotStepKind.VERIFY, "Audit Anti-Slop, Edge-Case & Responsif")
                if (mode == AppMode.AGENT) {
                    steps += CotStepItem(CotStepKind.TERMINAL, "Menyiapkan Pratinjau Langsung di Mel Runtime")
                }
            }
            isPythonData -> {
                steps += CotStepItem(CotStepKind.PLAN, "Menganalisis Kebutuhan & Alur Data")
                steps += CotStepItem(CotStepKind.DATA, "Merancang Skema Data & Struktur Modul")
                steps += CotStepItem(CotStepKind.CODE, "Menulis Kode ${if (q.contains("python")) "Python" else "Program"} Utuh")
                steps += CotStepItem(CotStepKind.SIMPLIFY, "Menyederhanakan Kode & Optimasi Keterbacaan")
                steps += CotStepItem(CotStepKind.VERIFY, "Audit Anti-Slop & Penanganan Edge-Case")
            }
            isCodeAny -> {
                steps += CotStepItem(CotStepKind.PLAN, "Memahami Detail Teknis & Masalah")
                steps += CotStepItem(CotStepKind.STRUCTURE, "Merancang Struktur Solusi Bersih")
                steps += CotStepItem(CotStepKind.CODE, "Menulis Kode Bersih Tanpa Komentar")
                steps += CotStepItem(CotStepKind.SIMPLIFY, "Menyederhanakan Logika & Refactor Ringan")
                steps += CotStepItem(CotStepKind.VERIFY, "Memverifikasi Kebenaran & Edge-Case")
            }
            q.contains("jadwal") || q.contains("rencana") || q.contains("produktif") -> {
                steps += CotStepItem(CotStepKind.PLAN, "Memetakan Prioritas & Ritme Fokus")
                steps += CotStepItem(CotStepKind.STRUCTURE, "Menyusun Urutan Waktu yang Realistis")
                steps += CotStepItem(CotStepKind.WRITE, "Merapikan Panduan Praktis Siap Jalan")
            }
            else -> {
                if (steps.isEmpty()) {
                    steps += CotStepItem(CotStepKind.PLAN, "Memahami Inti Pertanyaan Pengguna")
                }
                steps += CotStepItem(CotStepKind.STRUCTURE, "Menyusun Struktur Penjelasan Paling Jelas")
                steps += CotStepItem(CotStepKind.WRITE, "Merangkai Jawaban Alami & Ringkas")
            }
        }
        return steps
    }

    private fun isCodingPrompt(prompt: String): Boolean {
        val q = prompt.lowercase()
        val keywords = listOf(
            "html", "css", "javascript", "js ", "python", "kotlin", "react", "tsx",
            "kode", "coding", "code", "script", "program", "aplikasi", "landing page",
            "kalkulator", "kuis", "game ", "terminal", "debug", "bug ", "fungsi ", "api ",
            "sql", "json", "website", "web app"
        )
        return keywords.any { q.contains(it) }
    }

    fun fileNameForLanguage(lang: String): String = when (lang.lowercase()) {
        "html", "htm" -> "index.html"
        "tsx", "jsx", "react" -> "App.tsx"
        "kotlin", "kt" -> "Main.kt"
        "java" -> "Main.java"
        "python", "py" -> "main.py"
        "javascript", "js" -> "script.js"
        "typescript", "ts" -> "main.ts"
        "css" -> "styles.css"
        "scss", "sass" -> "styles.scss"
        "json" -> "data.json"
        "xml", "svg" -> "layout.xml"
        "sql" -> "query.sql"
        "bash", "sh", "shell" -> "script.sh"
        "yaml", "yml" -> "config.yml"
        "markdown", "md" -> "README.md"
        "dart" -> "main.dart"
        "go" -> "main.go"
        "rust", "rs" -> "main.rs"
        "cpp", "cc" -> "main.cpp"
        "c" -> "main.c"
        else -> "snippet.${lang.lowercase().ifBlank { "txt" }}"
    }

    private fun extractFirstCodeBlock(markdown: String): Pair<String, String>? {
        val htmlRegex = Regex("```html\\s*\\n([\\s\\S]*?)```", RegexOption.IGNORE_CASE)
        htmlRegex.find(markdown)?.groupValues?.getOrNull(1)?.trim()?.let {
            return "html" to it
        }
        val anyRegex = Regex("```([a-zA-Z0-9_+#-]*)\\s*\\n([\\s\\S]*?)```")
        val match = anyRegex.find(markdown) ?: return null
        val lang = match.groupValues.getOrNull(1)?.trim()?.lowercase().orEmpty().ifBlank { "txt" }
        val code = match.groupValues.getOrNull(2)?.trim().orEmpty()
        if (code.isBlank()) return null
        return lang to code
    }

    override fun onCleared() {
        super.onCleared()
        cotTimerJob?.cancel()
        generationJob?.cancel()
        happyResetJob?.cancel()
        toastClearJob?.cancel()
    }
}

fun formatTimeShort(timestampMs: Long): String {
    return SimpleDateFormat("HH:mm", Locale.forLanguageTag("id-ID")).format(Date(timestampMs))
}
