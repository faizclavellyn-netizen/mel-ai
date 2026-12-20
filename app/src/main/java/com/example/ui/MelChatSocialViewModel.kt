package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AgentSkillDoc
import com.example.data.DmMessageDoc
import com.example.data.DmThreadDoc
import com.example.data.FollowDoc
import com.example.data.MelChatRepository
import com.example.data.MelChatTab
import com.example.data.PublicProfileDoc
import com.example.data.dmThreadIdFor
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MelChatSocialUiState(
    val selectedTab: MelChatTab = MelChatTab.INBOX,
    val searchQuery: String = "",
    val activePeerUid: String? = null,
    val draftMessage: String = "",
    val isSending: Boolean = false,
    val showNoteDialog: Boolean = false,
    val showShareSkillDialog: Boolean = false,
    val reportTarget: PublicProfileDoc? = null,
    val blockTarget: PublicProfileDoc? = null,
    val toastMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class MelChatSocialViewModel(
    private val repository: MelChatRepository,
    val currentUserId: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(MelChatSocialUiState())
    val uiState: StateFlow<MelChatSocialUiState> = _uiState.asStateFlow()

    private val _activeThreadId = MutableStateFlow<String?>(null)
    private var lastSyncedSignature = ""

    val publicProfiles: StateFlow<List<PublicProfileDoc>> = repository.observePublicProfiles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val followingDocs: StateFlow<List<FollowDoc>> = repository.observeMyFollowing(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val followerDocs: StateFlow<List<FollowDoc>> = repository.observeMyFollowers(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val followingIds: StateFlow<Set<String>> = followingDocs
        .map { list -> list.map { it.targetId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val followerIds: StateFlow<Set<String>> = followerDocs
        .map { list -> list.map { it.followerId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val blockedIds: StateFlow<Set<String>> = repository.observeBlockedUsers(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val dmThreads: StateFlow<List<DmThreadDoc>> = repository.observeDmThreads(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeMessages: StateFlow<List<DmMessageDoc>> = _activeThreadId
        .flatMapLatest { threadId ->
            if (threadId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeDmMessages(threadId, currentUserId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun syncMyProfile(
        displayName: String,
        username: String,
        bio: String,
        photoUrl: String?,
        isDev: Boolean
    ) {
        val signature = "$displayName|$username|$bio|$photoUrl|$isDev"
        if (signature == lastSyncedSignature) return
        lastSyncedSignature = signature
        viewModelScope.launch {
            repository.syncMyPublicProfile(
                userId = currentUserId,
                displayName = displayName,
                username = username,
                bio = bio,
                photoUrl = photoUrl,
                isDev = isDev
            ).onFailure { lastSyncedSignature = "" }
        }
    }

    fun selectTab(tab: MelChatTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun onSearchChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onDraftChange(text: String) {
        _uiState.update { it.copy(draftMessage = text) }
    }

    fun openChatWith(peerUid: String) {
        if (peerUid.isBlank() || peerUid == currentUserId) return
        val threadId = dmThreadIdFor(currentUserId, peerUid)
        _activeThreadId.value = threadId
        _uiState.update { it.copy(activePeerUid = peerUid, draftMessage = "") }
    }

    fun closeActiveChat() {
        _activeThreadId.value = null
        _uiState.update { it.copy(activePeerUid = null, draftMessage = "", showShareSkillDialog = false) }
    }

    fun toggleFollow(targetUid: String) {
        if (targetUid.isBlank() || targetUid == currentUserId) return
        val alreadyFollowing = targetUid in followingIds.value
        viewModelScope.launch {
            val result = if (alreadyFollowing) {
                repository.unfollowUser(currentUserId, targetUid)
            } else {
                repository.followUser(currentUserId, targetUid)
            }
            result.onSuccess {
                showToast(if (alreadyFollowing) "Berhenti mengikuti" else "Berhasil mengikuti")
            }.onFailure { err ->
                showToast(err.message ?: "Gagal memperbarui status ikuti")
            }
        }
    }

    fun sendMessage() {
        val peerUid = _uiState.value.activePeerUid ?: return
        if (peerUid in blockedIds.value) {
            showToast("Buka blokir pengguna terlebih dahulu untuk mengirim pesan")
            return
        }
        val text = _uiState.value.draftMessage.trim()
        if (text.isEmpty() || _uiState.value.isSending) return
        _uiState.update { it.copy(draftMessage = "", isSending = true) }
        viewModelScope.launch {
            repository.sendDmText(currentUserId, peerUid, text)
                .onFailure { err ->
                    _uiState.update { it.copy(draftMessage = text) }
                    showToast(err.message ?: "Gagal mengirim pesan")
                }
            _uiState.update { it.copy(isSending = false) }
        }
    }

    fun shareSkill(skill: AgentSkillDoc) {
        val peerUid = _uiState.value.activePeerUid ?: return
        if (peerUid in blockedIds.value) return
        _uiState.update { it.copy(showShareSkillDialog = false, isSending = true) }
        viewModelScope.launch {
            repository.sendSharedSkill(currentUserId, peerUid, skill)
                .onSuccess { showToast("Keahlian @${skill.slug} dikirim") }
                .onFailure { err -> showToast(err.message ?: "Gagal membagikan keahlian") }
            _uiState.update { it.copy(isSending = false) }
        }
    }

    fun openNoteDialog() {
        _uiState.update { it.copy(showNoteDialog = true) }
    }

    fun closeNoteDialog() {
        _uiState.update { it.copy(showNoteDialog = false) }
    }

    fun saveMyNote(
        noteText: String,
        displayName: String,
        username: String,
        bio: String,
        photoUrl: String?,
        isDev: Boolean
    ) {
        _uiState.update { it.copy(showNoteDialog = false) }
        viewModelScope.launch {
            repository.updateMyNote(
                userId = currentUserId,
                noteText = noteText,
                displayName = displayName,
                username = username,
                bio = bio,
                photoUrl = photoUrl,
                isDev = isDev
            ).onSuccess {
                showToast(if (noteText.isBlank()) "Catatan dihapus" else "Catatan diperbarui")
            }.onFailure { err ->
                showToast(err.message ?: "Gagal menyimpan catatan")
            }
        }
    }

    fun openShareSkillDialog() {
        _uiState.update { it.copy(showShareSkillDialog = true) }
    }

    fun closeShareSkillDialog() {
        _uiState.update { it.copy(showShareSkillDialog = false) }
    }

    fun openBlockDialog(profile: PublicProfileDoc) {
        _uiState.update { it.copy(blockTarget = profile) }
    }

    fun closeBlockDialog() {
        _uiState.update { it.copy(blockTarget = null) }
    }

    fun confirmBlock(targetUid: String) {
        _uiState.update { it.copy(blockTarget = null) }
        viewModelScope.launch {
            repository.blockUser(currentUserId, targetUid)
                .onSuccess {
                    if (_uiState.value.activePeerUid == targetUid) {
                        closeActiveChat()
                    }
                    showToast("Pengguna diblokir")
                }
                .onFailure { err -> showToast(err.message ?: "Gagal memblokir pengguna") }
        }
    }

    fun unblockUser(targetUid: String) {
        viewModelScope.launch {
            repository.unblockUser(currentUserId, targetUid)
                .onSuccess { showToast("Blokir dibuka") }
                .onFailure { err -> showToast(err.message ?: "Gagal membuka blokir") }
        }
    }

    fun openReportDialog(profile: PublicProfileDoc) {
        _uiState.update { it.copy(reportTarget = profile) }
    }

    fun closeReportDialog() {
        _uiState.update { it.copy(reportTarget = null) }
    }

    fun submitReport(targetUid: String, reason: String) {
        val threadId = _activeThreadId.value
        _uiState.update { it.copy(reportTarget = null) }
        viewModelScope.launch {
            repository.reportUser(currentUserId, targetUid, reason, threadId)
                .onSuccess { showToast("Laporan dikirim untuk ditinjau") }
                .onFailure { err -> showToast(err.message ?: "Gagal mengirim laporan") }
        }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
        viewModelScope.launch {
            delay(2300L)
            _uiState.update { state ->
                if (state.toastMessage == message) state.copy(toastMessage = null) else state
            }
        }
    }
}
