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

import com.example.data.CreatorAnalyticsSummary
import com.example.data.FriendsBookValidators
import com.example.data.LoginSession
import com.example.data.ModerationLog
import com.example.data.SavedCollection
import com.example.data.VerificationRequest
import com.example.data.addMemberToGroup
import com.example.data.archiveStory
import com.example.data.buildUserDataExportJson
import com.example.data.changeFriendsPassword
import com.example.data.createGroupConversation
import com.example.data.createSavedCollection
import com.example.data.createStoryRich
import com.example.data.deleteFollowEdge
import com.example.data.deleteFriendsAccount
import com.example.data.deleteLoginSession
import com.example.data.deleteSavedCollection
import com.example.data.deleteStory
import com.example.data.editMessageText
import com.example.data.editPost
import com.example.data.forwardMessageToConversation
import com.example.data.incrementShareCount
import com.example.data.observeLoginSessions
import com.example.data.observeModerationLogs
import com.example.data.observeMyFollowers
import com.example.data.observeMyStories
import com.example.data.observeSavedCollections
import com.example.data.observeVerificationRequests
import com.example.data.pinMessage
import com.example.data.recordLoginSession
import com.example.data.recordStoryView
import com.example.data.reloadFriendsAccount
import com.example.data.removeMemberFromGroup
import com.example.data.renameSavedCollection
import com.example.data.resendFriendsVerificationEmail
import com.example.data.reviewVerificationRequest
import com.example.data.sendFriendsPasswordReset
import com.example.data.sendSharedContentMessage
import com.example.data.setUserSuspended
import com.example.data.submitVerificationRequest
import com.example.data.toggleCloseFriend
import com.example.data.toggleCommentLike
import com.example.data.togglePinPost
import com.example.data.togglePostInCollection
import com.example.data.updateAccountTypeAndCategory
import com.example.data.updateGroupDetails
import com.example.data.updateOnlinePresence
import com.example.data.voteStoryPoll
import android.content.Context
import android.net.Uri
import com.example.data.AudioTrack
import com.example.data.FriendsBookMessagingService
import com.example.data.ProfileVisit
import com.example.data.RecommendationEngine
import com.example.data.ReelInteraction
import com.example.data.ReelUploadManager
import com.example.data.ReelUploadState
import com.example.data.SuggestedUserResult
import com.example.data.backfillMySearchMetadata
import com.example.data.createReelPost
import com.example.data.fetchDiscoverCreators
import com.example.data.logProfileVisit
import com.example.data.logReelInteraction
import com.example.data.observeAudioTracks
import com.example.data.observeCreatorReelInteractions
import com.example.data.observeMyProfileVisits
import com.example.data.observeMyReelInteractions
import com.example.data.observeTaggedPosts
import com.example.data.saveUserInterestsAndOnboarding
import com.example.data.searchUsersByPrefix
import com.example.data.toggleFollowTransactional
import com.example.data.updateDiscoveryPrivacySettings
import com.example.data.upsertAudioTrack
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import kotlinx.coroutines.flow.combine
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
    private val _verificationRequests = MutableStateFlow<List<VerificationRequest>>(emptyList())
    val verificationRequests: StateFlow<List<VerificationRequest>> = _verificationRequests.asStateFlow()
    private val _moderationLogs = MutableStateFlow<List<ModerationLog>>(emptyList())
    val moderationLogs: StateFlow<List<ModerationLog>> = _moderationLogs.asStateFlow()
    private val adminReportsStarted = AtomicBoolean(false)

    val savedCollections: StateFlow<List<SavedCollection>> =
        repository.observeSavedCollections(uid)
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val loginSessions: StateFlow<List<LoginSession>> =
        repository.observeLoginSessions(uid)
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myFollowers: StateFlow<List<Follow>> =
        repository.observeMyFollowers(uid)
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myAllStories: StateFlow<List<Story>> =
        repository.observeMyStories(uid)
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myReelInteractions: StateFlow<List<ReelInteraction>> =
        repository.observeMyReelInteractions(uid)
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val creatorReelInteractions: StateFlow<List<ReelInteraction>> =
        repository.observeCreatorReelInteractions(uid)
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myProfileVisits: StateFlow<List<ProfileVisit>> =
        repository.observeMyProfileVisits(uid)
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val audioTracks: StateFlow<List<AudioTrack>> =
        repository.observeAudioTracks(uid)
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // --- Discovery, Prefix Search & Reels Upload ---
    val sessionSeed: Long = System.currentTimeMillis()
    private val reelUploadManager = ReelUploadManager()
    val reelUploadState: StateFlow<ReelUploadState> = reelUploadManager.state

    private val _reelFeedTab = MutableStateFlow("For You")
    val reelFeedTab: StateFlow<String> = _reelFeedTab.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchUserResults = MutableStateFlow<List<UserProfile>>(emptyList())
    val searchUserResults: StateFlow<List<UserProfile>> = _searchUserResults.asStateFlow()

    private val _isSearchingUsers = MutableStateFlow(false)
    val isSearchingUsers: StateFlow<Boolean> = _isSearchingUsers.asStateFlow()

    private val _searchHasMore = MutableStateFlow(false)
    val searchHasMore: StateFlow<Boolean> = _searchHasMore.asStateFlow()
    private var lastSearchSnapshot: DocumentSnapshot? = null

    private val _discoverNewCreators = MutableStateFlow<List<UserProfile>>(emptyList())
    val discoverNewCreators: StateFlow<List<UserProfile>> = _discoverNewCreators.asStateFlow()

    private val _discoverPopularCreators = MutableStateFlow<List<UserProfile>>(emptyList())
    val discoverPopularCreators: StateFlow<List<UserProfile>> = _discoverPopularCreators.asStateFlow()

    val suggestedUsers: StateFlow<List<SuggestedUserResult>> = combine(
        currentUserProfile,
        privateSettings,
        publicProfiles,
        myFollows,
        myFollowers,
        myReelInteractions
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val meState = arr[0] as UiState<UserProfile?>
        val settings = arr[1] as UserPrivateSettings
        @Suppress("UNCHECKED_CAST")
        val profiles = arr[2] as List<UserProfile>
        @Suppress("UNCHECKED_CAST")
        val follows = arr[3] as List<Follow>
        @Suppress("UNCHECKED_CAST")
        val followers = arr[4] as List<Follow>
        @Suppress("UNCHECKED_CAST")
        val interactions = arr[5] as List<ReelInteraction>
        val me = (meState as? UiState.Success)?.data ?: UserProfile(id = uid, userId = uid)
        val followingIds = follows.map { it.followingId }.toSet()
        val followerIds = followers.map { it.followerId }.toSet()
        val engagedIds = interactions
            .filter { it.eventType in setOf("like", "save", "share", "completion", "profile_visit", "follow_after_view") }
            .map { it.creatorId }.toSet()
        val combinedCandidates = (profiles + _discoverNewCreators.value + _discoverPopularCreators.value)
            .distinctBy { it.userId.ifBlank { it.id } }
        val followingInterests = combinedCandidates
            .filter { it.userId in followingIds }
            .flatMap { it.interests }
            .groupingBy { it.lowercase() }
            .eachCount()
        RecommendationEngine.computeSuggestedUsers(
            currentUser = me,
            privateSettings = settings,
            candidates = combinedCandidates,
            myFollowingIds = followingIds,
            myFollowerIds = followerIds,
            engagedCreatorIds = engagedIds,
            followingInterestsCount = followingInterests
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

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
        viewModelScope.launch {
            repository.observeVerificationRequests(uid)
                .catch { error ->
                    if (error is CancellationException) throw error
                    emit(emptyList())
                }
                .collect { list -> _verificationRequests.value = list }
        }
        viewModelScope.launch {
            repository.observeModerationLogs(uid)
                .catch { error ->
                    if (error is CancellationException) throw error
                    emit(emptyList())
                }
                .collect { logs -> _moderationLogs.value = logs }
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

    private val changePasswordGuard = AtomicBoolean(false)

    init {
        startAdminReportsIfEligible()
        viewModelScope.launch {
            val initResult = repository.ensureUserProfile(preferredUsername = preferredUsername)
            initResult.onSuccess { profile ->
                repository.backfillMySearchMetadata(profile)
            }.onFailure { e ->
                _statusMessage.value = e.localizedMessage ?: "Could not initialize profile."
            }
            repository.recordLoginSession("session_start")
            repository.updateOnlinePresence(visible = true)
            FriendsBookMessagingService.registerFcmTokenIfSignedIn(repository.db)
            refreshDiscoverCreators()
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
                .onSuccess { liked ->
                    if (liked && post.mediaType == "reel") {
                        repository.logReelInteraction(post, "like")
                    }
                }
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
                    if (saved && post.mediaType == "reel") {
                        repository.logReelInteraction(post, "save")
                    }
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
            repository.toggleFollowTransactional(target, activeProfile(), currentlyFollowing)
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

    // --- FRIENDSBOOK 2.0 ACTIONS ---

    fun changePassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        changeFriendsPassword(
            currentPassword = currentPassword,
            newPassword = newPassword,
            confirmPassword = confirmPassword,
            scope = viewModelScope,
            onSuccess = {
                _statusMessage.value = "Password updated"
                onSuccess()
            },
            onError = onError,
            inFlightGuard = changePasswordGuard
        )
    }

    fun deleteLoginSession(sessionId: String) {
        viewModelScope.launch { repository.deleteLoginSession(sessionId) }
    }

    fun updateAccountTypeAndCategory(accountType: String, category: String) {
        viewModelScope.launch {
            repository.updateAccountTypeAndCategory(accountType, category)
                .onSuccess { _statusMessage.value = "Account settings updated" }
                .onFailure { e -> _statusMessage.value = e.localizedMessage ?: "Couldn't update account type." }
        }
    }

    fun submitVerificationRequest(category: String, note: String) {
        viewModelScope.launch {
            repository.submitVerificationRequest(activeProfile(), category, note)
                .onSuccess { _statusMessage.value = "Verification request submitted" }
                .onFailure { e -> _statusMessage.value = e.localizedMessage ?: "Couldn't submit request." }
        }
    }

    fun reviewVerificationRequest(request: VerificationRequest, approve: Boolean) {
        viewModelScope.launch {
            repository.reviewVerificationRequest(request, approve)
                .onSuccess { _statusMessage.value = if (approve) "User verified" else "Request rejected" }
                .onFailure { e -> _statusMessage.value = e.localizedMessage ?: "Couldn't review request." }
        }
    }

    fun setUserSuspended(targetUid: String, suspended: Boolean, reason: String) {
        viewModelScope.launch {
            repository.setUserSuspended(targetUid, suspended, reason)
                .onSuccess { _statusMessage.value = if (suspended) "Account suspended" else "Account restored" }
                .onFailure { e -> _statusMessage.value = e.localizedMessage ?: "Couldn't update account status." }
        }
    }

    fun editPost(postId: String, caption: String, location: String, hashtags: List<String>, collaborator: String = "") {
        viewModelScope.launch {
            repository.editPost(postId, caption, location, hashtags, collaborator)
                .onSuccess { _statusMessage.value = "Post updated" }
                .onFailure { e -> _statusMessage.value = e.localizedMessage ?: "Couldn't edit post." }
        }
    }

    fun togglePinPost(postId: String, pinned: Boolean) {
        viewModelScope.launch {
            repository.togglePinPost(postId, pinned)
                .onSuccess { _statusMessage.value = if (pinned) "Post pinned" else "Post unpinned" }
        }
    }

    fun incrementShareCount(postId: String) {
        viewModelScope.launch { repository.incrementShareCount(postId) }
    }

    fun toggleCommentLike(postId: String, comment: Comment) {
        viewModelScope.launch {
            repository.toggleCommentLike(postId, comment, uid in comment.likedBy)
        }
    }

    fun hidePost(postId: String) {
        val next = (privateSettings.value.hiddenPostIds + postId).distinct()
        updatePrivateSettings(mapOf("hiddenPostIds" to next))
        _statusMessage.value = "Post hidden from your feed"
    }

    fun markNotInterested(postId: String) {
        val next = (privateSettings.value.notInterestedPostIds + postId).distinct()
        updatePrivateSettings(mapOf("notInterestedPostIds" to next))
        _statusMessage.value = "We'll show fewer posts like this"
    }

    fun toggleSaveAudio(audioTitle: String) {
        if (audioTitle.isBlank()) return
        val current = privateSettings.value.savedAudioTitles
        val next = if (audioTitle in current) current - audioTitle else current + audioTitle
        updatePrivateSettings(mapOf("savedAudioTitles" to next))
        _statusMessage.value = if (audioTitle in current) "Audio removed from saved" else "Audio saved"
    }

    fun recordReelViewed(reelId: String) {
        val current = privateSettings.value.recentlyViewedReelIds
        if (current.firstOrNull() == reelId) return
        val next = (listOf(reelId) + current.filterNot { it == reelId }).take(50)
        updatePrivateSettings(mapOf("recentlyViewedReelIds" to next))
    }

    fun toggleBlockUser(targetUid: String) {
        val current = privateSettings.value.blockedUserIds
        val next = if (targetUid in current) current - targetUid else current + targetUid
        updatePrivateSettings(mapOf("blockedUserIds" to next))
        _statusMessage.value = if (targetUid in current) "User unblocked" else "User blocked"
    }

    fun toggleRestrictUser(targetUid: String) {
        val current = privateSettings.value.restrictedUserIds
        val next = if (targetUid in current) current - targetUid else current + targetUid
        updatePrivateSettings(mapOf("restrictedUserIds" to next))
        _statusMessage.value = if (targetUid in current) "User unrestricted" else "User restricted"
    }

    fun toggleMuteUser(targetUid: String) {
        val current = privateSettings.value.mutedUserIds
        val next = if (targetUid in current) current - targetUid else current + targetUid
        updatePrivateSettings(mapOf("mutedUserIds" to next))
        _statusMessage.value = if (targetUid in current) "User unmuted" else "User muted"
    }

    fun toggleCloseFriend(targetUid: String) {
        val current = activeProfile().closeFriendsIds
        viewModelScope.launch {
            repository.toggleCloseFriend(targetUid, targetUid !in current)
                .onSuccess {
                    _statusMessage.value = if (targetUid in current) "Removed from Close Friends" else "Added to Close Friends"
                }
        }
    }

    fun createSavedCollection(name: String) {
        viewModelScope.launch {
            repository.createSavedCollection(name)
                .onSuccess { _statusMessage.value = "Collection created" }
                .onFailure { e -> _statusMessage.value = e.localizedMessage ?: "Couldn't create collection." }
        }
    }

    fun renameSavedCollection(collectionId: String, name: String) {
        viewModelScope.launch {
            repository.renameSavedCollection(collectionId, name)
                .onSuccess { _statusMessage.value = "Collection renamed" }
        }
    }

    fun deleteSavedCollection(collectionId: String) {
        viewModelScope.launch {
            repository.deleteSavedCollection(collectionId)
                .onSuccess { _statusMessage.value = "Collection deleted" }
        }
    }

    fun togglePostInCollection(collectionId: String, postId: String, add: Boolean) {
        viewModelScope.launch {
            repository.togglePostInCollection(collectionId, postId, add)
                .onSuccess { _statusMessage.value = if (add) "Added to collection" else "Removed from collection" }
        }
    }

    fun removeFollowEdge(followId: String) {
        viewModelScope.launch {
            repository.deleteFollowEdge(followId)
                .onSuccess { _statusMessage.value = "Connection removed" }
        }
    }

    fun publishStoryRich(
        mediaType: String,
        mediaKey: String,
        caption: String,
        stickerText: String,
        backgroundHex: String,
        highlightTitle: String,
        visibility: String,
        pollQuestion: String = "",
        pollOptionA: String = "",
        pollOptionB: String = "",
        questionPrompt: String = "",
        mentionUsername: String = "",
        linkUrl: String = "",
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            repository.createStoryRich(
                actor = activeProfile(),
                mediaType = mediaType,
                mediaKey = mediaKey,
                caption = caption,
                stickerText = stickerText,
                backgroundHex = backgroundHex,
                highlightTitle = highlightTitle,
                visibility = visibility,
                pollQuestion = pollQuestion,
                pollOptionA = pollOptionA,
                pollOptionB = pollOptionB,
                questionPrompt = questionPrompt,
                mentionUsername = mentionUsername,
                linkUrl = linkUrl
            ).onSuccess {
                _statusMessage.value = "Added to your story!"
                onComplete()
            }.onFailure { e ->
                _statusMessage.value = e.localizedMessage ?: "Couldn't publish story."
            }
        }
    }

    fun recordStoryView(story: Story) {
        markStorySeen(story.id)
        viewModelScope.launch { repository.recordStoryView(story) }
    }

    fun voteStoryPoll(storyId: String, voteA: Boolean) {
        viewModelScope.launch { repository.voteStoryPoll(storyId, voteA) }
    }

    fun archiveStory(storyId: String, archived: Boolean) {
        viewModelScope.launch {
            repository.archiveStory(storyId, archived)
                .onSuccess { _statusMessage.value = if (archived) "Story archived" else "Story restored" }
        }
    }

    fun deleteStory(storyId: String) {
        viewModelScope.launch {
            repository.deleteStory(storyId)
                .onSuccess { _statusMessage.value = "Story deleted" }
        }
    }

    fun createGroupChat(title: String, description: String, members: List<UserProfile>, onOpened: (String) -> Unit) {
        viewModelScope.launch {
            repository.createGroupConversation(activeProfile(), title, description, members)
                .onSuccess { id ->
                    _statusMessage.value = "Group created"
                    onOpened(id)
                }
                .onFailure { e -> _statusMessage.value = e.localizedMessage ?: "Couldn't create group." }
        }
    }

    fun updateGroupDetails(conversationId: String, title: String, description: String) {
        viewModelScope.launch {
            repository.updateGroupDetails(conversationId, title, description)
                .onSuccess { _statusMessage.value = "Group updated" }
        }
    }

    fun addMemberToGroup(conversation: Conversation, member: UserProfile) {
        viewModelScope.launch {
            repository.addMemberToGroup(conversation, member)
                .onSuccess { _statusMessage.value = "@${member.username} added" }
        }
    }

    fun removeMemberFromGroup(conversation: Conversation, memberUid: String) {
        viewModelScope.launch {
            repository.removeMemberFromGroup(conversation, memberUid)
                .onSuccess { _statusMessage.value = "Member removed" }
        }
    }

    fun editMessage(conversationId: String, messageId: String, newText: String) {
        viewModelScope.launch {
            repository.editMessageText(conversationId, messageId, newText)
                .onSuccess { _statusMessage.value = "Message edited" }
        }
    }

    fun pinMessage(conversationId: String, message: ChatMessage?) {
        viewModelScope.launch {
            repository.pinMessage(conversationId, message)
                .onSuccess { _statusMessage.value = if (message != null) "Message pinned" else "Message unpinned" }
        }
    }

    fun forwardMessage(target: Conversation, source: ChatMessage) {
        viewModelScope.launch {
            repository.forwardMessageToConversation(target, activeProfile(), source)
                .onSuccess { _statusMessage.value = "Message forwarded" }
        }
    }

    fun sharePostToChat(conversation: Conversation, post: Post) {
        viewModelScope.launch {
            repository.sendSharedContentMessage(
                conversation = conversation,
                actor = activeProfile(),
                messageType = if (post.mediaType == "reel") "reel_share" else "post_share",
                targetId = post.id,
                label = "Shared @${post.authorUsername}'s ${post.mediaType}: ${post.caption.take(80)}",
                mediaKey = post.mediaUrls.firstOrNull().orEmpty()
            ).onSuccess {
                repository.incrementShareCount(post.id)
                _statusMessage.value = "Sent in chat"
            }
        }
    }

    fun toggleConversationFlag(conversationId: String, flagField: String) {
        val current = when (flagField) {
            "archivedConversationIds" -> privateSettings.value.archivedConversationIds
            "mutedConversationIds" -> privateSettings.value.mutedConversationIds
            else -> privateSettings.value.pinnedConversationIds
        }
        val next = if (conversationId in current) current - conversationId else current + conversationId
        updatePrivateSettings(mapOf(flagField to next))
    }

    fun exportMyDataJson(): String = buildUserDataExportJson(
        profile = (currentUserProfile.value as? UiState.Success)?.data,
        settings = privateSettings.value,
        myPosts = (myPosts.value as? UiState.Success)?.data ?: emptyList(),
        savedPosts = savedPosts.value,
        collections = savedCollections.value,
        follows = myFollows.value,
        notifications = notifications.value
    )

    // --- FRIENDSBOOK 2.0: REAL DISCOVERY, REELS UPLOAD, ANALYTICS & PRIVACY ---

    fun setReelFeedTab(tab: String) {
        _reelFeedTab.value = tab
    }

    fun observeTaggedPosts(username: String): Flow<List<Post>> =
        repository.observeTaggedPosts(uid, username)
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList())
            }

    fun searchUsers(rawQuery: String) {
        _searchQuery.value = rawQuery
        val clean = RecommendationEngine.normalizeSearchToken(rawQuery)
        if (clean.isEmpty()) {
            lastSearchSnapshot = null
            _searchHasMore.value = false
            _searchUserResults.value = emptyList()
            _isSearchingUsers.value = false
            return
        }
        viewModelScope.launch {
            _isSearchingUsers.value = true
            lastSearchSnapshot = null
            repository.searchUsersByPrefix(clean, pageSize = 20L, lastSnapshot = null)
                .onSuccess { page ->
                    val blocked = privateSettings.value.blockedUserIds.toSet()
                    _searchUserResults.value = page.users.filter { it.userId !in blocked }
                    lastSearchSnapshot = page.lastSnapshot
                    _searchHasMore.value = page.hasMore
                }
                .onFailure {
                    _searchUserResults.value = emptyList()
                    _searchHasMore.value = false
                }
            _isSearchingUsers.value = false
        }
    }

    fun loadMoreSearchUsers() {
        val last = lastSearchSnapshot ?: return
        val q = _searchQuery.value
        if (_isSearchingUsers.value || !_searchHasMore.value) return
        viewModelScope.launch {
            _isSearchingUsers.value = true
            repository.searchUsersByPrefix(q, pageSize = 20L, lastSnapshot = last)
                .onSuccess { page ->
                    val blocked = privateSettings.value.blockedUserIds.toSet()
                    val merged = (_searchUserResults.value + page.users.filter { it.userId !in blocked })
                        .distinctBy { it.userId.ifBlank { it.id } }
                    _searchUserResults.value = merged
                    lastSearchSnapshot = page.lastSnapshot
                    _searchHasMore.value = page.hasMore
                }
            _isSearchingUsers.value = false
        }
    }

    fun refreshDiscoverCreators() {
        viewModelScope.launch {
            val newOnes = repository.fetchDiscoverCreators("new", limitCount = 20L)
            val popularOnes = repository.fetchDiscoverCreators("popular", limitCount = 20L)
            _discoverNewCreators.value = newOnes
            _discoverPopularCreators.value = popularOnes
        }
    }

    fun recordReelInteraction(
        reel: Post,
        eventType: String,
        watchDurationMs: Long = 0L,
        completionRatio: Double = 0.0
    ) {
        viewModelScope.launch {
            repository.logReelInteraction(reel, eventType, watchDurationMs, completionRatio)
        }
    }

    fun logProfileVisit(targetUserId: String, source: String) {
        viewModelScope.launch {
            repository.logProfileVisit(targetUserId, source)
        }
    }

    fun markNotInterestedUser(targetUid: String) {
        if (targetUid.isBlank() || targetUid == uid) return
        val next = (privateSettings.value.notInterestedUserIds + targetUid).distinct()
        updatePrivateSettings(mapOf("notInterestedUserIds" to next))
        _statusMessage.value = "We'll suggest fewer profiles like this"
    }

    fun saveInterestsAndOnboarding(interests: List<String>, language: String) {
        viewModelScope.launch {
            repository.saveUserInterestsAndOnboarding(interests, language, onboardingCompleted = true)
                .onSuccess {
                    _statusMessage.value = "Interests saved"
                    refreshDiscoverCreators()
                }
                .onFailure { e ->
                    _statusMessage.value = e.localizedMessage ?: "Couldn't save interests."
                }
        }
    }

    fun updateDiscoveryPrivacy(
        discoverable: Boolean? = null,
        recommendationOptOut: Boolean? = null,
        isMinorSafeMode: Boolean? = null
    ) {
        viewModelScope.launch {
            repository.updateDiscoveryPrivacySettings(discoverable, recommendationOptOut, isMinorSafeMode)
                .onFailure { e -> _statusMessage.value = e.localizedMessage ?: "Couldn't update privacy preference." }
        }
    }

    fun uploadAndPublishReel(
        context: Context,
        videoUri: Uri,
        trimStartMs: Long,
        trimEndMs: Long,
        coverTimeMs: Long,
        caption: String,
        location: String,
        hashtags: List<String>,
        audioTitle: String,
        category: String,
        visibility: String,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            val uploadResult = reelUploadManager.uploadReel(
                context = context.applicationContext,
                uid = uid,
                videoUri = videoUri,
                trimStartMs = trimStartMs,
                trimEndMs = trimEndMs,
                coverTimeMs = coverTimeMs
            )
            uploadResult.onSuccess { uploaded ->
                val actor = activeProfile()
                val audioId = if (audioTitle.isNotBlank()) repository.upsertAudioTrack(actor, audioTitle) else ""
                repository.createReelPost(
                    profile = actor,
                    postId = uploaded.reelId,
                    videoUrl = uploaded.videoUrl,
                    thumbnailUrl = uploaded.thumbnailUrl,
                    storagePath = uploaded.storagePath,
                    durationMs = uploaded.durationMs,
                    width = uploaded.width,
                    height = uploaded.height,
                    trimStartMs = trimStartMs,
                    trimEndMs = trimEndMs,
                    caption = caption,
                    location = location,
                    hashtags = hashtags,
                    audioTitle = audioTitle,
                    audioId = audioId,
                    category = category,
                    visibility = visibility
                ).onSuccess {
                    _statusMessage.value = "Reel published!"
                    onComplete()
                }.onFailure { e ->
                    _statusMessage.value = e.localizedMessage ?: "Uploaded video, but failed to publish Reel."
                }
            }.onFailure { e ->
                _statusMessage.value = e.localizedMessage ?: "Reel upload failed."
            }
        }
    }

    fun cancelReelUpload() {
        reelUploadManager.cancel()
    }

    fun resetReelUploadState() {
        reelUploadManager.reset()
    }
}
