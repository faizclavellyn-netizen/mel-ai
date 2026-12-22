package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AgentSkillDoc
import com.example.data.BroadcastCategory
import com.example.data.DmMessageDoc
import com.example.data.DmThreadDoc
import com.example.data.FollowDoc
import com.example.data.MelChatRepository
import com.example.data.MelChatTab
import com.example.data.OwnerBroadcastDoc
import com.example.data.ProfileMediaStore
import com.example.data.PublicProfileDoc
import com.example.data.SocialNotificationDoc
import com.example.data.dmParticipantsFor
import com.example.data.dmThreadIdFor
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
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
    val isSendingMedia: Boolean = false,
    val showNoteDialog: Boolean = false,
    val showShareSkillDialog: Boolean = false,
    val showBroadcastComposerDialog: Boolean = false,
    val isPublishingBroadcast: Boolean = false,
    val inspectingProfile: PublicProfileDoc? = null,
    val dismissedBroadcastIds: Set<String> = emptySet(),
    val reportTarget: PublicProfileDoc? = null,
    val blockTarget: PublicProfileDoc? = null,
    val toastMessage: String? = null
)

private data class MyActorInfo(
    val displayName: String = "Pengguna Mel",
    val username: String = "",
    val photoUrl: String? = null,
    val avatarData: String = "",
    val bannerData: String = "",
    val isDev: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class MelChatSocialViewModel(
    private val repository: MelChatRepository,
    val currentUserId: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(MelChatSocialUiState())
    val uiState: StateFlow<MelChatSocialUiState> = _uiState.asStateFlow()

    private val _activeThreadId = MutableStateFlow<String?>(null)
    private val _inspectingUid = MutableStateFlow<String?>(null)
    private val recordedProfileViewUids = mutableSetOf<String>()
    private var lastSyncedSignature = ""
    private var myActorInfo = MyActorInfo()
    private var hasSyncedProfileOnce = false
    private var isAppInForeground = true
    private var lastTypingSentAtMs = 0L
    private var lastMarkedReadSeq = 0L
    private var lastMarkedReadThreadId = ""
    private var typingStopJob: Job? = null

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

    val notifications: StateFlow<List<SocialNotificationDoc>> =
        repository.observeMyNotifications(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val ownerBroadcasts: StateFlow<List<OwnerBroadcastDoc>> =
        repository.observeOwnerBroadcasts()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val inspectingFollowersCount: StateFlow<Int> = _inspectingUid
        .flatMapLatest { uid ->
            if (uid.isNullOrBlank()) flowOf(emptyList())
            else repository.observeMyFollowers(uid)
        }
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    val inspectingFollowingCount: StateFlow<Int> = _inspectingUid
        .flatMapLatest { uid ->
            if (uid.isNullOrBlank()) flowOf(emptyList())
            else repository.observeMyFollowing(uid)
        }
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    val activeMessages: StateFlow<List<DmMessageDoc>> = _activeThreadId
        .flatMapLatest { threadId ->
            if (threadId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeDmMessages(threadId, currentUserId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeThread: StateFlow<DmThreadDoc?> = combine(dmThreads, _activeThreadId) { list, id ->
        if (id.isNullOrBlank()) null else list.firstOrNull { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    fun syncMyProfile(
        displayName: String,
        username: String,
        bio: String,
        photoUrl: String?,
        avatarData: String? = null,
        bannerData: String? = null,
        isDev: Boolean
    ) {
        val resolvedAvatar = avatarData ?: myActorInfo.avatarData
        val resolvedBanner = bannerData ?: myActorInfo.bannerData
        myActorInfo = MyActorInfo(
            displayName = displayName.ifBlank { "Pengguna Mel" },
            username = username,
            photoUrl = photoUrl,
            avatarData = resolvedAvatar,
            bannerData = resolvedBanner,
            isDev = isDev
        )
        val signature = "$displayName|$username|$bio|$photoUrl|${resolvedAvatar.hashCode()}:${resolvedAvatar.length}|${resolvedBanner.hashCode()}:${resolvedBanner.length}|$isDev"
        if (signature == lastSyncedSignature) return
        lastSyncedSignature = signature
        viewModelScope.launch {
            repository.syncMyPublicProfile(
                userId = currentUserId,
                displayName = displayName,
                username = username,
                bio = bio,
                photoUrl = photoUrl,
                avatarData = avatarData,
                bannerData = bannerData,
                isDev = isDev
            ).onSuccess {
                hasSyncedProfileOnce = true
                if (isAppInForeground) {
                    repository.updateMyPresence(currentUserId, isOnline = true)
                }
            }.onFailure { lastSyncedSignature = "" }
        }
    }

    fun setAppInForeground(inForeground: Boolean) {
        isAppInForeground = inForeground
        if (!inForeground) {
            clearTypingNow()
        }
        if (hasSyncedProfileOnce) {
            viewModelScope.launch {
                repository.updateMyPresence(currentUserId, isOnline = inForeground)
            }
        }
    }

    fun heartbeatPresence() {
        if (!isAppInForeground || !hasSyncedProfileOnce) return
        viewModelScope.launch {
            repository.updateMyPresence(currentUserId, isOnline = true)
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
        val peerUid = _uiState.value.activePeerUid ?: return
        val threadId = _activeThreadId.value ?: return
        if (activeThread.value == null || peerUid in blockedIds.value) return
        val participants = dmParticipantsFor(currentUserId, peerUid)

        if (text.isBlank()) {
            clearTypingNow()
            return
        }

        val now = System.currentTimeMillis()
        if (now - lastTypingSentAtMs >= 2_500L) {
            lastTypingSentAtMs = now
            viewModelScope.launch {
                repository.updateTypingStatus(threadId, currentUserId, participants, isTyping = true)
            }
        }
        typingStopJob?.cancel()
        typingStopJob = viewModelScope.launch {
            delay(4_500L)
            lastTypingSentAtMs = 0L
            repository.updateTypingStatus(threadId, currentUserId, participants, isTyping = false)
        }
    }

    private fun clearTypingNow() {
        typingStopJob?.cancel()
        typingStopJob = null
        val peerUid = _uiState.value.activePeerUid ?: return
        val threadId = _activeThreadId.value ?: return
        if (activeThread.value == null) return
        if (lastTypingSentAtMs == 0L) return
        lastTypingSentAtMs = 0L
        val participants = dmParticipantsFor(currentUserId, peerUid)
        viewModelScope.launch {
            repository.updateTypingStatus(threadId, currentUserId, participants, isTyping = false)
        }
    }

    fun markActiveThreadReadIfNeeded(latestSeq: Long) {
        if (!isAppInForeground || latestSeq <= 0L) return
        val threadId = _activeThreadId.value ?: return
        val peerUid = _uiState.value.activePeerUid ?: return
        val thread = activeThread.value ?: return
        val myStoredReadSeq = if (thread.isSlotA(currentUserId)) thread.readSeqA else thread.readSeqB
        if (myStoredReadSeq >= latestSeq) return
        if (lastMarkedReadThreadId == threadId && lastMarkedReadSeq >= latestSeq) return
        lastMarkedReadThreadId = threadId
        lastMarkedReadSeq = latestSeq
        val participants = dmParticipantsFor(currentUserId, peerUid)
        viewModelScope.launch {
            repository.markThreadRead(threadId, currentUserId, participants, latestSeq)
        }
    }

    fun openProfile(profile: PublicProfileDoc) {
        if (profile.userId.isBlank() || profile.userId == currentUserId) return
        _inspectingUid.value = profile.userId
        _uiState.update { it.copy(inspectingProfile = profile) }
        // Catat notifikasi cek profil sekali per sesi agar tidak spam
        if (recordedProfileViewUids.add(profile.userId)) {
            viewModelScope.launch {
                repository.sendSocialNotification(
                    recipientUid = profile.userId,
                    actorUid = currentUserId,
                    actorName = myActorInfo.displayName,
                    actorUsername = myActorInfo.username,
                    actorPhotoUrl = myActorInfo.photoUrl,
                    actorAvatarData = myActorInfo.avatarData,
                    actorIsDev = myActorInfo.isDev,
                    type = "profile_view",
                    message = "melihat profil Anda"
                )
            }
        }
    }

    fun closeProfile() {
        _inspectingUid.value = null
        _uiState.update { it.copy(inspectingProfile = null) }
    }

    fun openChatWith(peerUid: String) {
        if (peerUid.isBlank() || peerUid == currentUserId) return
        clearTypingNow()
        val threadId = dmThreadIdFor(currentUserId, peerUid)
        _activeThreadId.value = threadId
        _inspectingUid.value = null
        lastMarkedReadThreadId = ""
        lastMarkedReadSeq = 0L
        _uiState.update {
            it.copy(
                activePeerUid = peerUid,
                inspectingProfile = null,
                draftMessage = ""
            )
        }
    }

    fun closeActiveChat() {
        clearTypingNow()
        _activeThreadId.value = null
        lastMarkedReadThreadId = ""
        lastMarkedReadSeq = 0L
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
                if (!alreadyFollowing) {
                    repository.sendSocialNotification(
                        recipientUid = targetUid,
                        actorUid = currentUserId,
                        actorName = myActorInfo.displayName,
                        actorUsername = myActorInfo.username,
                        actorPhotoUrl = myActorInfo.photoUrl,
                        actorAvatarData = myActorInfo.avatarData,
                        actorIsDev = myActorInfo.isDev,
                        type = "follow",
                        message = "mulai mengikuti Anda"
                    )
                }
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
        typingStopJob?.cancel()
        typingStopJob = null
        lastTypingSentAtMs = 0L
        _uiState.update { it.copy(draftMessage = "", isSending = true) }
        viewModelScope.launch {
            repository.sendDmText(currentUserId, peerUid, text)
                .onSuccess {
                    val snippet = text.replace("\n", " ").take(90)
                    repository.sendSocialNotification(
                        recipientUid = peerUid,
                        actorUid = currentUserId,
                        actorName = myActorInfo.displayName,
                        actorUsername = myActorInfo.username,
                        actorPhotoUrl = myActorInfo.photoUrl,
                        actorAvatarData = myActorInfo.avatarData,
                        actorIsDev = myActorInfo.isDev,
                        type = "dm",
                        message = "mengirim pesan: \"$snippet\""
                    )
                }
                .onFailure { err ->
                    _uiState.update { it.copy(draftMessage = text) }
                    showToast(err.message ?: "Gagal mengirim pesan")
                }
            _uiState.update { it.copy(isSending = false) }
        }
    }

    fun sendMediaMessage(context: Context, uri: Uri, caption: String = "") {
        val peerUid = _uiState.value.activePeerUid ?: return
        if (peerUid in blockedIds.value) {
            showToast("Buka blokir pengguna terlebih dahulu untuk mengirim media")
            return
        }
        if (_uiState.value.isSendingMedia) return
        _uiState.update { it.copy(isSendingMedia = true) }
        viewModelScope.launch {
            val prepared = ProfileMediaStore.prepareDmMedia(context, uri)
            prepared.onSuccess { media ->
                repository.sendDmMedia(currentUserId, peerUid, media, caption)
                    .onSuccess {
                        val isVideo = media.messageType == "video"
                        showToast(if (isVideo) "Video terkirim" else "Foto terkirim")
                        repository.sendSocialNotification(
                            recipientUid = peerUid,
                            actorUid = currentUserId,
                            actorName = myActorInfo.displayName,
                            actorUsername = myActorInfo.username,
                            actorPhotoUrl = myActorInfo.photoUrl,
                            actorAvatarData = myActorInfo.avatarData,
                            actorIsDev = myActorInfo.isDev,
                            type = "dm",
                            message = if (isVideo) "mengirim video" else "mengirim foto"
                        )
                    }
                    .onFailure { err ->
                        showToast(err.message ?: "Gagal mengirim media")
                    }
            }.onFailure { err ->
                showToast(err.message ?: "Gagal memproses foto/video")
            }
            _uiState.update { it.copy(isSendingMedia = false) }
        }
    }

    fun shareSkill(skill: AgentSkillDoc) {
        val peerUid = _uiState.value.activePeerUid ?: return
        if (peerUid in blockedIds.value) return
        _uiState.update { it.copy(showShareSkillDialog = false, isSending = true) }
        viewModelScope.launch {
            repository.sendSharedSkill(currentUserId, peerUid, skill)
                .onSuccess {
                    showToast("Keahlian @${skill.slug} dikirim")
                    repository.sendSocialNotification(
                        recipientUid = peerUid,
                        actorUid = currentUserId,
                        actorName = myActorInfo.displayName,
                        actorUsername = myActorInfo.username,
                        actorPhotoUrl = myActorInfo.photoUrl,
                        actorAvatarData = myActorInfo.avatarData,
                        actorIsDev = myActorInfo.isDev,
                        type = "dm",
                        message = "membagikan keahlian @${skill.slug}"
                    )
                }
                .onFailure { err -> showToast(err.message ?: "Gagal membagikan keahlian") }
            _uiState.update { it.copy(isSending = false) }
        }
    }

    fun deleteNotification(notifId: String) {
        viewModelScope.launch {
            repository.deleteNotification(currentUserId, notifId)
                .onSuccess { showToast("Notifikasi dihapus") }
                .onFailure { err -> showToast(err.message ?: "Gagal menghapus notifikasi") }
        }
    }

    fun openBroadcastComposer() {
        _uiState.update { it.copy(showBroadcastComposerDialog = true) }
    }

    fun closeBroadcastComposer() {
        _uiState.update { it.copy(showBroadcastComposerDialog = false) }
    }

    fun publishOwnerBroadcast(
        category: BroadcastCategory,
        title: String,
        message: String
    ) {
        if (_uiState.value.isPublishingBroadcast) return
        _uiState.update { it.copy(isPublishingBroadcast = true) }
        viewModelScope.launch {
            repository.createOwnerBroadcast(
                authorName = myActorInfo.displayName,
                authorUsername = myActorInfo.username,
                authorPhotoUrl = myActorInfo.photoUrl,
                authorAvatarData = myActorInfo.avatarData,
                category = category,
                title = title,
                message = message
            ).onSuccess {
                _uiState.update {
                    it.copy(
                        showBroadcastComposerDialog = false,
                        isPublishingBroadcast = false
                    )
                }
                showToast("Notifikasi owner dipublikasikan")
            }.onFailure { err ->
                _uiState.update { it.copy(isPublishingBroadcast = false) }
                showToast(err.message ?: "Gagal mengirim notifikasi owner")
            }
        }
    }

    fun deleteOwnerBroadcast(broadcastId: String) {
        viewModelScope.launch {
            repository.deleteOwnerBroadcast(broadcastId)
                .onSuccess { showToast("Pengumuman owner dihapus") }
                .onFailure { err -> showToast(err.message ?: "Gagal menghapus pengumuman") }
        }
    }

    fun dismissPopupBroadcast(broadcastId: String) {
        _uiState.update {
            it.copy(dismissedBroadcastIds = it.dismissedBroadcastIds + broadcastId)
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
                avatarData = myActorInfo.avatarData,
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
                    if (_uiState.value.inspectingProfile?.userId == targetUid) {
                        closeProfile()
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
