package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiCaptionResult
import com.example.data.AiUiState
import com.example.data.AppPreferences
import com.example.data.CallSession
import com.example.data.ChatMessage
import com.example.data.Comment
import com.example.data.Conversation
import com.example.data.Draft
import com.example.data.Follow
import com.example.data.FriendsBookAiRepository
import com.example.data.FriendsBookRepository
import com.example.data.Note
import com.example.data.NotificationItem
import com.example.data.Post
import com.example.data.Report
import com.example.data.SavedPost
import com.example.data.Story
import com.example.data.ThemeMode
import com.example.data.UiState
import com.example.data.UserPrivateSettings
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import com.example.data.deleteFriendsAccount
import com.example.data.reloadFriendsAccount
import com.example.data.resendFriendsVerificationEmail
import com.example.data.sendFriendsPasswordReset
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.util.concurrent.atomic.AtomicBoolean

class FriendsBookViewModel(
    val uid: String,
    initialIsVerifiedAdmin: Boolean,
    private val repository: FriendsBookRepository,
    private val aiRepository: FriendsBookAiRepository,
    private val preferences: AppPreferences,
    private val preferredUsername: String? = null,
    initialStatusMessage: String? = null,
    initialVerificationNotice: String? = null,
    initialVerificationError: String? = null
) : ViewModel() {

    private fun <T> Flow<T>.toUiState(fallbackMessage: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(UiState.Error(rootError.message ?: fallbackMessage))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val currentUserProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeCurrentUserProfile(uid).toUiState("Unable to load profile.")

    val privateSettings: StateFlow<UserPrivateSettings> =
        repository.observePrivateSettings(uid)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UserPrivateSettings(userId = uid))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UserPrivateSettings(userId = uid)
            )

    val publicPosts: StateFlow<UiState<List<Post>>> =
        repository.observePublicPosts(uid).toUiState("Unable to load feed.")

    val myPosts: StateFlow<UiState<List<Post>>> =
        repository.observeUserPosts(uid, uid).toUiState("Unable to load your posts.")

    val savedPosts: StateFlow<List<SavedPost>> =
        repository.observeSavedPosts(uid)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val stories: StateFlow<List<Story>> =
        repository.observeStories(uid)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val publicProfiles: StateFlow<List<UserProfile>> =
        repository.observePublicProfiles(uid)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myFollows: StateFlow<List<Follow>> =
        repository.observeMyFollows(uid)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val incomingFollowRequests: StateFlow<List<Follow>> =
        repository.observeIncomingFollowRequests(uid)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val notes: StateFlow<List<Note>> =
        repository.observeNotes(uid)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val conversations: StateFlow<List<Conversation>> =
        repository.observeConversations(uid)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val incomingCalls: StateFlow<List<CallSession>> =
        repository.observeIncomingCalls(uid)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _activeCallId = MutableStateFlow<String?>(null)
    val activeCallId: StateFlow<String?> = _activeCallId.asStateFlow()

    private val _isCallMinimized = MutableStateFlow(false)
    val isCallMinimized: StateFlow<Boolean> = _isCallMinimized.asStateFlow()

    private val loggedCallIds = mutableSetOf<String>()

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeCall: StateFlow<CallSession?> =
        _activeCallId.flatMapLatest { callId ->
            if (callId.isNullOrBlank()) flowOf(null)
            else repository.observeCall(uid, callId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(null)
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val notifications: StateFlow<List<NotificationItem>> =
        repository.observeNotifications(uid)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val drafts: StateFlow<List<Draft>> =
        repository.observeDrafts(uid)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _isVerifiedAdminState = MutableStateFlow(initialIsVerifiedAdmin)
    val isVerifiedAdminState: StateFlow<Boolean> = _isVerifiedAdminState.asStateFlow()
    val isVerifiedAdmin: Boolean
        get() = _isVerifiedAdminState.value

    private val _adminReports = MutableStateFlow<List<Report>>(emptyList())
    val adminReports: StateFlow<List<Report>> = _adminReports.asStateFlow()
    private val adminReportsStarted = AtomicBoolean(false)

    private fun startAdminReportsIfEligible() {
        if (!_isVerifiedAdminState.value) return
        if (!adminReportsStarted.compareAndSet(false, true)) return
        viewModelScope.launch {
            repository.observeAdminReports(uid)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(emptyList())
                }
                .collect { reports -> _adminReports.value = reports }
        }
    }

    val themeMode: StateFlow<ThemeMode> =
        preferences.themeMode
            .catch { error ->
                if (error is CancellationException) throw error
                emit(ThemeMode.SYSTEM)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ThemeMode.SYSTEM)

    val searchHistory: StateFlow<List<String>> =
        preferences.searchHistory
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _likedPostIds = MutableStateFlow<Set<String>>(emptySet())
    val likedPostIds: StateFlow<Set<String>> = _likedPostIds.asStateFlow()

    private val _seenStoryIds = MutableStateFlow<Set<String>>(emptySet())
    val seenStoryIds: StateFlow<Set<String>> = _seenStoryIds.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(initialStatusMessage)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isEmailVerified = MutableStateFlow(
        runCatching { Firebase.auth.currentUser?.isEmailVerified ?: false }.getOrDefault(false)
    )
    val isEmailVerified: StateFlow<Boolean> = _isEmailVerified.asStateFlow()

    private val _accountEmail = MutableStateFlow(
        runCatching { Firebase.auth.currentUser?.email.orEmpty() }.getOrDefault("")
    )
    val accountEmail: StateFlow<String> = _accountEmail.asStateFlow()

    private val _verificationNotice = MutableStateFlow<String?>(initialVerificationNotice)
    val verificationNotice: StateFlow<String?> = _verificationNotice.asStateFlow()

    private val _verificationError = MutableStateFlow<String?>(initialVerificationError)
    val verificationError: StateFlow<String?> = _verificationError.asStateFlow()

    private val _isVerificationBusy = MutableStateFlow(false)
    val isVerificationBusy: StateFlow<Boolean> = _isVerificationBusy.asStateFlow()

    private val deleteAccountGuard = AtomicBoolean(false)
    private val resetPasswordGuard = AtomicBoolean(false)
    private val verificationGuard = AtomicBoolean(false)

    private val _aiCaptionState = MutableStateFlow<AiUiState<AiCaptionResult>>(AiUiState.Idle)
    val aiCaptionState: StateFlow<AiUiState<AiCaptionResult>> = _aiCaptionState.asStateFlow()

    private val _aiRewriteState = MutableStateFlow<AiUiState<String>>(AiUiState.Idle)
    val aiRewriteState: StateFlow<AiUiState<String>> = _aiRewriteState.asStateFlow()

    private val _aiHashtagsState = MutableStateFlow<AiUiState<List<String>>>(AiUiState.Idle)
    val aiHashtagsState: StateFlow<AiUiState<List<String>>> = _aiHashtagsState.asStateFlow()

    private val _aiRepliesState = MutableStateFlow<AiUiState<List<String>>>(AiUiState.Idle)
    val aiRepliesState: StateFlow<AiUiState<List<String>>> = _aiRepliesState.asStateFlow()

    private val _aiSearchIdeasState = MutableStateFlow<AiUiState<List<String>>>(AiUiState.Idle)
    val aiSearchIdeasState: StateFlow<AiUiState<List<String>>> = _aiSearchIdeasState.asStateFlow()

    init {
        startAdminReportsIfEligible()
        viewModelScope.launch {
            repository.ensureUserProfile(preferredUsername = preferredUsername).onFailure { e ->
                _statusMessage.value = e.localizedMessage ?: "Could not initialize profile."
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun resendVerificationEmail() {
        if (!verificationGuard.compareAndSet(false, true)) return
        _isVerificationBusy.value = true
        _verificationError.value = null
        viewModelScope.launch {
            try {
                resendFriendsVerificationEmail()
                    .onSuccess {
                        val msg = "Verification email sent. Check your Inbox and Spam/Junk folder."
                        _verificationNotice.value = msg
                        _verificationError.value = null
                        _statusMessage.value = msg
                    }
                    .onFailure { e ->
                        val err = e.message ?: "Couldn't send verification email."
                        _verificationError.value = err
                        _statusMessage.value = err
                    }
            } finally {
                _isVerificationBusy.value = false
                verificationGuard.set(false)
            }
        }
    }

    fun refreshVerificationStatus(silentIfUnverified: Boolean = false) {
        if (!verificationGuard.compareAndSet(false, true)) return
        if (!silentIfUnverified) {
            _isVerificationBusy.value = true
        }
        viewModelScope.launch {
            try {
                reloadFriendsAccount()
                    .onSuccess { verified ->
                        val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
                        val email = currentUser?.email.orEmpty()
                        if (email.isNotBlank()) {
                            _accountEmail.value = email
                        }
                        _isEmailVerified.value = verified
                        val nowAdmin = email == com.example.data.AdminConfig.PRIMARY_ADMIN_EMAIL && verified
                        if (nowAdmin && !_isVerifiedAdminState.value) {
                            _isVerifiedAdminState.value = true
                            startAdminReportsIfEligible()
                        }
                        if (verified) {
                            val msg = "Your email address is verified."
                            _verificationNotice.value = msg
                            _verificationError.value = null
                            _statusMessage.value = msg
                        } else if (!silentIfUnverified) {
                            val msg = "Email not verified yet. Open the link in your Inbox or Spam/Junk folder and try again."
                            _verificationNotice.value = msg
                            _verificationError.value = null
                            _statusMessage.value = msg
                        }
                    }
                    .onFailure { e ->
                        if (!silentIfUnverified) {
                            val err = e.message ?: "Couldn't refresh account status."
                            _verificationError.value = err
                            _statusMessage.value = err
                        }
                    }
            } finally {
                _isVerificationBusy.value = false
                verificationGuard.set(false)
            }
        }
    }

    fun sendPasswordResetForCurrentUser() {
        val email = _accountEmail.value
        sendFriendsPasswordReset(
            email = email,
            scope = viewModelScope,
            onSuccess = {
                _statusMessage.value = "Password reset email sent to $email."
            },
            onError = { msg ->
                _statusMessage.value = msg
            },
            inFlightGuard = resetPasswordGuard
        )
    }

    fun deleteAccount(
        password: String,
        onDeleted: () -> Unit,
        onError: (String) -> Unit
    ) {
        val username = (currentUserProfile.value as? UiState.Success)?.data?.username
        deleteFriendsAccount(
            password = password,
            scope = viewModelScope,
            deleteUserData = { targetUid ->
                repository.deleteAccountData(targetUid, username)
            },
            onDeleted = {
                _statusMessage.value = "Your Friends Account has been deleted."
                onDeleted()
            },
            onError = onError,
            inFlightGuard = deleteAccountGuard
        )
    }

    fun activeProfile(): UserProfile {
        val state = currentUserProfile.value
        return (state as? UiState.Success)?.data ?: UserProfile(
            id = uid,
            userId = uid,
            username = "member_${uid.takeLast(4).lowercase()}",
            displayName = "FriendsBook Member"
        )
    }

    fun observeComments(postId: String, visibility: String = "public"): Flow<List<Comment>> =
        repository.observeComments(uid, postId, visibility)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =
        repository.observeMessages(uid, conversationId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }

    fun refreshLikeStatusFor(postIds: List<String>) {
        viewModelScope.launch {
            val found = mutableSetOf<String>()
            postIds.take(25).forEach { id ->
                if (repository.isPostLikedByUser(id, uid)) found.add(id)
            }
            _likedPostIds.value = _likedPostIds.value + found
        }
    }

    fun toggleLike(post: Post) {
        val currentlyLiked = _likedPostIds.value.contains(post.id)
        _likedPostIds.value = if (currentlyLiked) _likedPostIds.value - post.id else _likedPostIds.value + post.id
        viewModelScope.launch {
            repository.toggleLike(post, activeProfile(), currentlyLiked)
                .onFailure { e ->
                    // Revert optimistic toggle
                    _likedPostIds.value = if (currentlyLiked) _likedPostIds.value + post.id else _likedPostIds.value - post.id
                    _statusMessage.value = e.localizedMessage ?: "Couldn't update like."
                }
        }
    }

    fun toggleSave(post: Post, currentlySaved: Boolean) {
        viewModelScope.launch {
            repository.toggleSavePost(post, currentlySaved)
                .onSuccess { saved ->
                    _statusMessage.value = if (saved) "Saved to bookmarks" else "Removed from saved"
                }
                .onFailure { e ->
                    _statusMessage.value = e.localizedMessage ?: "Couldn't update bookmark."
                }
        }
    }

    fun addComment(post: Post, text: String, replyToCommentId: String? = null) {
        viewModelScope.launch {
            repository.addComment(post, activeProfile(), text, replyToCommentId)
                .onFailure { e -> _statusMessage.value = e.localizedMessage ?: "Couldn't post comment." }
        }
    }

    fun publishPost(
        mediaType: String,
        mediaUrls: List<String>,
        caption: String,
        location: String,
        hashtags: List<String>,
        audioTitle: String,
        filterName: String,
        visibility: String,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            repository.createPost(
                profile = activeProfile(),
                mediaType = mediaType,
                mediaUrls = mediaUrls,
                caption = caption,
                location = location,
                hashtags = hashtags,
                audioTitle = audioTitle,
                filterName = filterName,
                visibility = visibility
            ).onSuccess {
                _statusMessage.value = if (mediaType == "reel") "Reel shared!" else "Post shared!"
                onComplete()
            }.onFailure { e ->
                _statusMessage.value = e.localizedMessage ?: "Failed to publish."
            }
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            repository.deletePost(postId)
                .onSuccess { _statusMessage.value = "Post deleted" }
                .onFailure { e -> _statusMessage.value = e.localizedMessage ?: "Couldn't delete post." }
        }
    }

    fun publishStory(
        mediaType: String,
        mediaKey: String,
        caption: String,
        stickerText: String,
        backgroundHex: String,
        highlightTitle: String,
        visibility: String,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            repository.createStory(
                actor = activeProfile(),
                mediaType = mediaType,
                mediaKey = mediaKey,
                caption = caption,
                stickerText = stickerText,
                backgroundHex = backgroundHex,
                highlightTitle = highlightTitle,
                visibility = visibility
            ).onSuccess {
                _statusMessage.value = "Added to your story!"
                onComplete()
            }.onFailure { e ->
                _statusMessage.value = e.localizedMessage ?: "Couldn't publish story."
            }
        }
    }

    fun markStorySeen(storyId: String) {
        _seenStoryIds.value = _seenStoryIds.value + storyId
    }

    fun reactToStory(story: Story, emoji: String) {
        viewModelScope.launch {
            repository.reactToStory(story, activeProfile(), emoji)
                .onSuccess { _statusMessage.value = "Sent $emoji" }
        }
    }

    fun saveDraft(
        mode: String,
        caption: String,
        location: String,
        hashtags: List<String>,
        filterName: String,
        audioTitle: String,
        mediaKey: String
    ) {
        viewModelScope.launch {
            repository.saveDraft(mode, caption, location, hashtags, filterName, audioTitle, mediaKey)
                .onSuccess { _statusMessage.value = "Saved to drafts" }
                .onFailure { e -> _statusMessage.value = e.localizedMessage ?: "Couldn't save draft." }
        }
    }

    fun deleteDraft(draftId: String) {
        viewModelScope.launch {
            repository.deleteDraft(draftId)
        }
    }

    fun toggleFollow(target: UserProfile, currentlyFollowing: Boolean) {
        viewModelScope.launch {
            repository.toggleFollow(target, activeProfile(), currentlyFollowing)
                .onFailure { e -> _statusMessage.value = e.localizedMessage ?: "Couldn't update follow." }
        }
    }

    fun acceptFollowRequest(followId: String) {
        viewModelScope.launch {
            repository.acceptFollowRequest(followId)
                .onSuccess { _statusMessage.value = "Follow request accepted" }
        }
    }

    fun publishNote(text: String) {
        viewModelScope.launch {
            repository.publishNote(activeProfile(), text)
                .onSuccess { _statusMessage.value = "Note shared" }
                .onFailure { e -> _statusMessage.value = e.localizedMessage ?: "Couldn't post note." }
        }
    }

    fun startConversation(other: UserProfile, onOpened: (String) -> Unit) {
        viewModelScope.launch {
            repository.createOrGetConversation(activeProfile(), other)
                .onSuccess { convId -> onOpened(convId) }
                .onFailure { e -> _statusMessage.value = e.localizedMessage ?: "Couldn't start chat." }
        }
    }

    fun sendMessage(
        conversation: Conversation,
        text: String,
        messageType: String = "text",
        replyToText: String? = null,
        mediaKey: String? = null
    ) {
        viewModelScope.launch {
            repository.sendMessage(
                conversation = conversation,
                actor = activeProfile(),
                text = text,
                messageType = messageType,
                replyToText = replyToText,
                mediaKey = mediaKey
            ).onFailure { e ->
                _statusMessage.value = e.localizedMessage ?: "Couldn't send message."
            }
        }
    }

    fun markConversationRead(conversationId: String, messages: List<ChatMessage>) {
        viewModelScope.launch {
            repository.markConversationRead(conversationId, messages)
        }
    }

    fun setTyping(conversationId: String, isTyping: Boolean) {
        viewModelScope.launch {
            repository.setTyping(conversationId, isTyping)
        }
    }

    fun startCall(
        calleeId: String,
        calleeUsername: String,
        conversationId: String?,
        callType: String
    ) {
        viewModelScope.launch {
            repository.createCall(
                caller = activeProfile(),
                calleeId = calleeId,
                calleeUsername = calleeUsername,
                conversationId = conversationId,
                callType = callType
            ).onSuccess { session ->
                _isCallMinimized.value = false
                _activeCallId.value = session.id
            }.onFailure { e ->
                _statusMessage.value = e.localizedMessage ?: "Couldn't start call."
            }
        }
    }

    fun acceptIncomingCall(call: CallSession) {
        _isCallMinimized.value = false
        _activeCallId.value = call.id
        viewModelScope.launch {
            repository.acceptCall(call.id)
                .onFailure { e ->
                    _activeCallId.value = null
                    _statusMessage.value = e.localizedMessage ?: "Couldn't answer call."
                }
        }
    }

    fun declineIncomingCall(call: CallSession) {
        viewModelScope.launch {
            repository.updateCallStatus(call.id, "declined")
            logCallOnce(call, "declined", 0)
            if (_activeCallId.value == call.id) {
                _activeCallId.value = null
                _isCallMinimized.value = false
            }
        }
    }

    fun minimizeActiveCall() {
        if (_activeCallId.value != null) {
            _isCallMinimized.value = true
        }
    }

    fun restoreActiveCall() {
        _isCallMinimized.value = false
    }

    fun markActiveCallMissed() {
        val current = activeCall.value ?: return
        if (current.status != "ringing") return
        viewModelScope.launch {
            repository.updateCallStatus(current.id, "missed")
            logCallOnce(current, "missed", 0)
        }
    }

    fun endActiveCall(elapsedSeconds: Int = 0) {
        val current = activeCall.value
        val callId = _activeCallId.value ?: return
        val nextStatus = when {
            current?.status == "ringing" && current.calleeId == uid -> "declined"
            current?.status == "ringing" && current.callerId == uid -> "missed"
            else -> "ended"
        }
        val computedDuration = if (nextStatus == "ended") {
            if (elapsedSeconds > 0) elapsedSeconds
            else current?.answeredAt?.toDate()?.time?.let { answered ->
                ((System.currentTimeMillis() - answered) / 1000L).toInt().coerceAtLeast(0)
            } ?: 0
        } else 0
        viewModelScope.launch {
            repository.updateCallStatus(callId, nextStatus)
            if (current != null) {
                logCallOnce(current, nextStatus, computedDuration)
            }
        }
        _activeCallId.value = null
        _isCallMinimized.value = false
    }

    fun dismissActiveCallOverlay() {
        _activeCallId.value = null
        _isCallMinimized.value = false
    }

    private suspend fun logCallOnce(call: CallSession, status: String, durationSeconds: Int) {
        if (call.conversationId.isBlank()) return
        synchronized(loggedCallIds) {
            if (!loggedCallIds.add(call.id)) return
        }
        repository.logCallEvent(
            conversationId = call.conversationId,
            memberUids = call.memberUids,
            actor = activeProfile(),
            callType = call.callType,
            status = status,
            durationSeconds = durationSeconds
        )
    }

    fun deleteConversation(conversationId: String) {
        viewModelScope.launch {
            repository.deleteConversation(conversationId)
                .onSuccess { _statusMessage.value = "Conversation deleted" }
                .onFailure { e -> _statusMessage.value = e.localizedMessage ?: "Couldn't delete conversation." }
        }
    }

    fun updateActiveCallMedia(muted: Boolean, cameraOn: Boolean) {
        val current = activeCall.value ?: return
        val isCaller = current.callerId == uid
        viewModelScope.launch {
            repository.updateCallMediaState(current.id, isCaller, muted, cameraOn)
        }
    }

    fun reactToMessage(conversationId: String, messageId: String, emoji: String) {
        viewModelScope.launch {
            repository.reactToMessage(conversationId, messageId, emoji)
        }
    }

    fun unsendMessage(conversationId: String, messageId: String) {
        viewModelScope.launch {
            repository.unsendMessage(conversationId, messageId)
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notificationId)
        }
    }

    fun markAllNotificationsRead(list: List<NotificationItem>) {
        viewModelScope.launch {
            list.filter { !it.read }.forEach { item ->
                repository.markNotificationRead(item.id)
            }
        }
    }

    fun updateProfile(
        username: String,
        displayName: String,
        bio: String,
        website: String,
        privateAccount: Boolean,
        avatarUrl: String? = null,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            repository.updateProfile(username, displayName, bio, website, privateAccount, avatarUrl)
                .onSuccess {
                    _statusMessage.value = "Profile updated"
                    onSuccess()
                }
                .onFailure { e -> _statusMessage.value = e.localizedMessage ?: "Couldn't save profile." }
        }
    }

    fun updatePrivateSettings(updates: Map<String, Any>) {
        viewModelScope.launch {
            repository.updatePrivateSettings(updates)
                .onFailure { e -> _statusMessage.value = e.localizedMessage ?: "Couldn't update settings." }
        }
    }

    fun submitReport(targetType: String, targetId: String, reason: String, details: String) {
        viewModelScope.launch {
            repository.submitReport(targetType, targetId, reason, details)
                .onSuccess { _statusMessage.value = "Report submitted for review" }
                .onFailure { e -> _statusMessage.value = e.localizedMessage ?: "Couldn't submit report." }
        }
    }

    fun updateReportStatus(reportId: String, status: String) {
        viewModelScope.launch {
            repository.updateReportStatus(reportId, status)
                .onSuccess { _statusMessage.value = "Report marked $status" }
                .onFailure { e -> _statusMessage.value = e.localizedMessage ?: "Couldn't update report." }
        }
    }

    fun seedStarterShowcase() {
        viewModelScope.launch {
            repository.seedStarterShowcase(activeProfile())
                .onSuccess { _statusMessage.value = "Showcase posts published to your feed!" }
                .onFailure { e -> _statusMessage.value = e.localizedMessage ?: "Couldn't create starter posts." }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun recordSearchQuery(query: String) {
        viewModelScope.launch { preferences.addSearchQuery(query) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { preferences.clearSearchHistory() }
    }

    // --- FRIENDSBOOK AI (Firebase AI Logic / Gemini) ---

    fun generateCaptionPackage(topic: String, tone: String) {
        if (topic.isBlank()) {
            _aiCaptionState.value = AiUiState.Error("Enter a short idea or photo topic first.")
            return
        }
        viewModelScope.launch {
            _aiCaptionState.value = AiUiState.Loading
            aiRepository.generateCaptionAndHashtags(topic, tone)
                .onSuccess { _aiCaptionState.value = AiUiState.Success(it) }
                .onFailure { e -> _aiCaptionState.value = AiUiState.Error(e.localizedMessage ?: "AI caption generation failed.") }
        }
    }

    fun rewriteCaption(draft: String, style: String) {
        if (draft.isBlank()) {
            _aiRewriteState.value = AiUiState.Error("Write a draft caption first.")
            return
        }
        viewModelScope.launch {
            _aiRewriteState.value = AiUiState.Loading
            aiRepository.rewriteCaptionStreaming(draft, style) { partial ->
                _aiRewriteState.value = AiUiState.Streaming(partial)
            }.onSuccess { finalText ->
                _aiRewriteState.value = AiUiState.Success(finalText)
            }.onFailure { e ->
                _aiRewriteState.value = AiUiState.Error(e.localizedMessage ?: "AI rewrite failed.")
            }
        }
    }

    fun suggestHashtags(caption: String) {
        if (caption.isBlank()) {
            _aiHashtagsState.value = AiUiState.Error("Add a caption to get hashtag ideas.")
            return
        }
        viewModelScope.launch {
            _aiHashtagsState.value = AiUiState.Loading
            aiRepository.suggestHashtags(caption)
                .onSuccess { _aiHashtagsState.value = AiUiState.Success(it) }
                .onFailure { e -> _aiHashtagsState.value = AiUiState.Error(e.localizedMessage ?: "Hashtag suggestions failed.") }
        }
    }

    fun suggestReplies(contextMessage: String) {
        viewModelScope.launch {
            _aiRepliesState.value = AiUiState.Loading
            aiRepository.suggestReplies(contextMessage)
                .onSuccess { _aiRepliesState.value = AiUiState.Success(it) }
                .onFailure { e -> _aiRepliesState.value = AiUiState.Error(e.localizedMessage ?: "Couldn't generate replies.") }
        }
    }

    fun suggestExploreTopics(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            _aiSearchIdeasState.value = AiUiState.Loading
            aiRepository.suggestSearchIdeas(query)
                .onSuccess { _aiSearchIdeasState.value = AiUiState.Success(it) }
                .onFailure { e -> _aiSearchIdeasState.value = AiUiState.Error(e.localizedMessage ?: "AI search ideas failed.") }
        }
    }

    fun resetAiComposerStates() {
        _aiCaptionState.value = AiUiState.Idle
        _aiRewriteState.value = AiUiState.Idle
        _aiHashtagsState.value = AiUiState.Idle
    }
}
