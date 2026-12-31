package com.example.ui.screens

import android.media.MediaMetadataRetriever
import android.net.Uri
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.AiUiState
import com.example.data.BuiltInMedia
import com.example.data.FriendsBookInterests
import com.example.data.MediaCodecUtil
import com.example.data.RecommendationEngine
import com.example.data.ReelUploadState
import com.example.ui.components.HairlineDivider
import com.example.ui.components.MediaImage
import com.example.ui.components.PhotoFilters
import com.example.viewmodel.FriendsBookViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(UnstableApi::class)
@Composable
fun CreateScreen(
    initialMode: String = "post",
    viewModel: FriendsBookViewModel,
    onBack: () -> Unit,
    onPublished: () -> Unit
) {
    BackHandler {
        viewModel.resetReelUploadState()
        onBack()
    }

    val drafts by viewModel.drafts.collectAsStateWithLifecycle()
    val aiCaptionState by viewModel.aiCaptionState.collectAsStateWithLifecycle()
    val aiRewriteState by viewModel.aiRewriteState.collectAsStateWithLifecycle()
    val aiHashtagsState by viewModel.aiHashtagsState.collectAsStateWithLifecycle()
    val uploadState by viewModel.reelUploadState.collectAsStateWithLifecycle()

    var mode by remember(initialMode) { mutableStateOf(initialMode.lowercase().ifBlank { "post" }) }
    var selectedMediaKey by remember {
        mutableStateOf(
            if (initialMode == "reel") BuiltInMedia.KEY_REEL_CITY else BuiltInMedia.KEY_COASTAL
        )
    }
    var selectedVideoUri by remember { mutableStateOf<Uri?>(null) }
    var videoDurationMs by remember { mutableLongStateOf(0L) }
    var trimStartMs by remember { mutableLongStateOf(0L) }
    var trimEndMs by remember { mutableLongStateOf(0L) }
    var coverTimeMs by remember { mutableLongStateOf(200L) }
    var selectedCategory by remember { mutableStateOf("Lifestyle") }

    var selectedFilter by remember { mutableStateOf("Original") }
    var caption by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var hashtagsInput by remember { mutableStateOf("") }
    var audioTitle by remember { mutableStateOf("") }
    var stickerText by remember { mutableStateOf("") }
    var highlightTitle by remember { mutableStateOf("") }
    var pollQuestion by remember { mutableStateOf("") }
    var pollOptionA by remember { mutableStateOf("Yes") }
    var pollOptionB by remember { mutableStateOf("No") }
    var questionPrompt by remember { mutableStateOf("") }
    var mentionUsername by remember { mutableStateOf("") }
    var linkUrl by remember { mutableStateOf("") }
    var visibility by remember { mutableStateOf("public") }
    var aiTopic by remember { mutableStateOf("") }
    var showDraftsDialog by remember { mutableStateOf(false) }
    var isEncodingMedia by remember { mutableStateOf(false) }
    var mediaEncodeError by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val isUploadingReel = uploadState is ReelUploadState.Preparing || uploadState is ReelUploadState.Uploading

    // Preview ExoPlayer when a real video URI is chosen for Reel mode
    val previewPlayer = remember(selectedVideoUri, mode) {
        if (mode == "reel" && selectedVideoUri != null) {
            ExoPlayer.Builder(context).build().apply {
                repeatMode = Player.REPEAT_MODE_ONE
                setMediaItem(MediaItem.fromUri(selectedVideoUri!!))
                prepare()
                playWhenReady = true
            }
        } else null
    }
    DisposableEffect(previewPlayer) {
        onDispose {
            previewPlayer?.stop()
            previewPlayer?.release()
        }
    }

    // Zero-permission Android Photo Picker for images
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedVideoUri = null
            isEncodingMedia = true
            mediaEncodeError = null
            scope.launch {
                MediaCodecUtil.encodeUriToDataUrl(context, uri, maxDimension = 720, maxRawBytes = 100_000)
                    .onSuccess { dataUrl ->
                        selectedMediaKey = dataUrl
                    }
                    .onFailure { e ->
                        mediaEncodeError = e.localizedMessage ?: "Couldn't prepare selected photo."
                    }
                isEncodingMedia = false
            }
        }
    }

    // Zero-permission Android Video Picker for real Reels upload
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedVideoUri = uri
            mediaEncodeError = null
            viewModel.resetReelUploadState()
            scope.launch {
                val dur = withContext(Dispatchers.IO) {
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(context, uri)
                        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                    } catch (_: Exception) {
                        0L
                    } finally {
                        runCatching { retriever.release() }
                    }
                }
                videoDurationMs = dur.coerceAtLeast(0L)
                trimStartMs = 0L
                trimEndMs = dur.coerceAtMost(RecommendationEngine.MAX_REEL_DURATION_MS)
                coverTimeMs = (dur / 5L).coerceIn(0L, dur.coerceAtLeast(0L))
            }
        }
    }

    // Apply completed AI caption package
    LaunchedEffect(aiCaptionState) {
        if (aiCaptionState is AiUiState.Success) {
            val result = (aiCaptionState as AiUiState.Success).data
            caption = result.caption
            hashtagsInput = result.hashtags.joinToString(" ") { "#$it" }
        }
    }

    // Stream live AI rewrite directly into caption
    LaunchedEffect(aiRewriteState) {
        when (val st = aiRewriteState) {
            is AiUiState.Streaming -> caption = st.partialText
            is AiUiState.Success -> caption = st.data
            else -> Unit
        }
    }

    // Apply suggested hashtags
    LaunchedEffect(aiHashtagsState) {
        if (aiHashtagsState is AiUiState.Success) {
            val tags = (aiHashtagsState as AiUiState.Success).data
            hashtagsInput = tags.joinToString(" ") { "#${it.removePrefix("#")}" }
        }
    }

    val parsedHashtags = remember(hashtagsInput) {
        hashtagsInput.split(Regex("[\\s,]+"))
            .map { it.trim().removePrefix("#").lowercase() }
            .filter { it.isNotBlank() }
            .distinct()
    }

    fun startShareAction() {
        if (mode == "story") {
            viewModel.publishStoryRich(
                mediaType = "photo",
                mediaKey = selectedMediaKey,
                caption = caption,
                stickerText = stickerText,
                backgroundHex = "#1D1D1F",
                highlightTitle = highlightTitle,
                visibility = if (visibility == "public") "public" else "close_friends",
                pollQuestion = pollQuestion,
                pollOptionA = pollOptionA,
                pollOptionB = pollOptionB,
                questionPrompt = questionPrompt,
                mentionUsername = mentionUsername,
                linkUrl = linkUrl,
                onComplete = {
                    viewModel.resetAiComposerStates()
                    onPublished()
                }
            )
        } else if (mode == "reel" && selectedVideoUri != null) {
            viewModel.uploadAndPublishReel(
                context = context,
                videoUri = selectedVideoUri!!,
                trimStartMs = trimStartMs,
                trimEndMs = trimEndMs,
                coverTimeMs = coverTimeMs,
                caption = caption,
                location = location,
                hashtags = parsedHashtags,
                audioTitle = audioTitle,
                category = selectedCategory,
                visibility = visibility,
                onComplete = {
                    viewModel.resetAiComposerStates()
                    viewModel.resetReelUploadState()
                    onPublished()
                }
            )
        } else {
            viewModel.publishPost(
                mediaType = if (mode == "reel") "reel" else "photo",
                mediaUrls = listOf(selectedMediaKey),
                caption = caption,
                location = location,
                hashtags = parsedHashtags,
                audioTitle = if (mode == "reel") audioTitle else "",
                filterName = selectedFilter,
                visibility = visibility,
                onComplete = {
                    viewModel.resetAiComposerStates()
                    onPublished()
                }
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                viewModel.resetReelUploadState()
                onBack()
            }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back"
                )
            }
            Text(
                text = when (mode) {
                    "story" -> "New story"
                    "reel" -> "New reel"
                    else -> "New post"
                },
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            if (drafts.isNotEmpty()) {
                TextButton(onClick = { showDraftsDialog = true }) {
                    Text("Drafts (${drafts.size})", color = MaterialTheme.colorScheme.onBackground)
                }
            }
            TextButton(
                enabled = !isEncodingMedia && !isUploadingReel,
                onClick = ::startShareAction,
                modifier = Modifier.testTag("publish_content_button")
            ) {
                Text(
                    text = when {
                        isUploadingReel -> "Uploading..."
                        isEncodingMedia -> "Preparing..."
                        else -> "Share"
                    },
                    color = if (isEncodingMedia || isUploadingReel) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }

        HairlineDivider()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 3-mode pill switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("post" to "POST", "story" to "STORY", "reel" to "REEL").forEach { (key, label) ->
                    val selected = mode == key
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clickable {
                                mode = key
                                if (key == "reel" && selectedMediaKey == BuiltInMedia.KEY_COASTAL) {
                                    selectedMediaKey = BuiltInMedia.KEY_REEL_CITY
                                }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }

            // Live upload progress / cancel / retry banner
            when (val up = uploadState) {
                is ReelUploadState.Preparing -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            Text("Preparing video & cover frame...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                is ReelUploadState.Uploading -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(up.statusText, style = MaterialTheme.typography.labelLarge)
                                TextButton(onClick = { viewModel.cancelReelUpload() }) {
                                    Text("Cancel", color = MaterialTheme.colorScheme.error)
                                }
                            }
                            LinearProgressIndicator(
                                progress = { up.progress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                is ReelUploadState.Failed -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(up.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                            if (up.retryable && selectedVideoUri != null) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = ::startShareAction, shape = CircleShape) {
                                        Text("Retry upload")
                                    }
                                    TextButton(onClick = { viewModel.resetReelUploadState() }) {
                                        Text("Dismiss")
                                    }
                                }
                            }
                        }
                    }
                }
                else -> Unit
            }

            // Live media preview (real ExoPlayer for video Reel, else MediaImage)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .aspectRatio(if (mode == "post") 4f / 3.4f else 4f / 5f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black)
            ) {
                if (previewPlayer != null && mode == "reel") {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                useController = true
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            }
                        },
                        update = { it.player = previewPlayer },
                        modifier = Modifier.fillMaxSize()
                    )
                    IconButton(
                        onClick = { selectedVideoUri = null; viewModel.resetReelUploadState() },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = "Remove video", tint = Color.White)
                    }
                } else {
                    MediaImage(
                        mediaKeyOrUrl = selectedMediaKey,
                        contentDescription = "Selected media preview",
                        filterName = selectedFilter,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (mode == "story" && stickerText.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Text(
                            text = stickerText,
                            color = Color.Black,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }

                if (isEncodingMedia) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(28.dp))
                            Text("Optimizing photo for sharing…", color = Color.White, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                // Bottom media picker pills
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (mode == "reel") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                            modifier = Modifier
                                .clickable(enabled = !isUploadingReel) {
                                    videoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                }
                                .testTag("pick_reel_video_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Outlined.VideoLibrary, contentDescription = "Pick video", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                                Text("Pick Video", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier.clickable(enabled = !isEncodingMedia && !isUploadingReel) {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoLibrary,
                                contentDescription = "Pick from gallery",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text("Photo", color = Color.White, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            if (mediaEncodeError != null) {
                Text(
                    text = mediaEncodeError ?: "",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            // Video trim & cover frame controls when a real Reel video is selected
            if (mode == "reel" && selectedVideoUri != null && videoDurationMs > 500L) {
                val maxDur = videoDurationMs.coerceAtMost(RecommendationEngine.MAX_REEL_DURATION_MS).toFloat()
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Trim (${RecommendationEngine.formatDuration(trimStartMs)} – ${RecommendationEngine.formatDuration(trimEndMs)})",
                            style = MaterialTheme.typography.titleSmall
                        )
                        RangeSlider(
                            value = trimStartMs.toFloat().coerceIn(0f, maxDur)..trimEndMs.toFloat().coerceIn(0f, maxDur),
                            onValueChange = { range ->
                                trimStartMs = range.start.toLong()
                                trimEndMs = range.endInclusive.toLong().coerceAtLeast(trimStartMs + 500L)
                            },
                            valueRange = 0f..maxDur
                        )
                        Text(
                            text = "Cover frame at ${RecommendationEngine.formatDuration(coverTimeMs)}",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Slider(
                            value = coverTimeMs.toFloat().coerceIn(0f, videoDurationMs.toFloat()),
                            onValueChange = { coverTimeMs = it.toLong() },
                            valueRange = 0f..videoDurationMs.toFloat()
                        )
                        Text(
                            text = "Uploads directly to Firebase Storage (max 100 MB, 3 min). Requires Storage bucket enabled in Firebase Console.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Built-in studio presets strip
            if (selectedVideoUri == null) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(BuiltInMedia.presetPhotos) { (key, label) ->
                        val selected = selectedMediaKey == key
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { selectedMediaKey = key }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(
                                        width = if (selected) 2.5.dp else 0.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                            ) {
                                MediaImage(
                                    mediaKeyOrUrl = key,
                                    contentDescription = label,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Filter picker strip (photos/stories/poster reels)
            if (selectedVideoUri == null) {
                Column {
                    Text(
                        text = "Filters",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(PhotoFilters.all) { filter ->
                            val selected = selectedFilter == filter
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.clickable { selectedFilter = filter }
                            ) {
                                Text(
                                    text = filter,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Reel Category selector
            if (mode == "reel") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Category",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FriendsBookInterests.catalog.forEach { cat ->
                            val selected = selectedCategory == cat
                            Surface(
                                shape = CircleShape,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { selectedCategory = cat }
                            ) {
                                Text(
                                    text = cat,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // FriendsBook AI Studio Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "FriendsBook AI Studio",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    OutlinedTextField(
                        value = aiTopic,
                        onValueChange = { aiTopic = it },
                        placeholder = { Text("Describe your moment (e.g. rooftop sunset coffee)") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    val aiBusy = aiCaptionState is AiUiState.Loading ||
                        aiRewriteState is AiUiState.Loading ||
                        aiHashtagsState is AiUiState.Loading
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.generateCaptionPackage(aiTopic.ifBlank { caption }, "Minimal & authentic") },
                            enabled = !aiBusy,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            if (aiCaptionState is AiUiState.Loading) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(14.dp)
                                )
                            } else {
                                Text("Generate Caption", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        OutlinedButton(
                            onClick = { viewModel.rewriteCaption(caption, "Poetic & crisp") },
                            enabled = !aiBusy && caption.isNotBlank(),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Rewrite", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = { viewModel.suggestHashtags(caption.ifBlank { aiTopic }) },
                            enabled = !aiBusy,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("#Tags", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    val errorText = (aiCaptionState as? AiUiState.Error)?.message
                        ?: (aiRewriteState as? AiUiState.Error)?.message
                        ?: (aiHashtagsState as? AiUiState.Error)?.message
                    if (errorText != null) {
                        Text(
                            text = errorText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Form fields
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text("Caption (use @username to tag)") },
                    minLines = 2,
                    maxLines = 5,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (mode == "story") {
                    OutlinedTextField(
                        value = stickerText,
                        onValueChange = { stickerText = it },
                        label = { Text("Sticker overlay text") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = highlightTitle,
                        onValueChange = { highlightTitle = it },
                        label = { Text("Save to Highlight (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Interactive Story Stickers", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = pollQuestion,
                        onValueChange = { if (it.length <= 120) pollQuestion = it },
                        label = { Text("Poll question (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (pollQuestion.isNotBlank()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = pollOptionA,
                                onValueChange = { if (it.length <= 40) pollOptionA = it },
                                label = { Text("Option A") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = pollOptionB,
                                onValueChange = { if (it.length <= 40) pollOptionB = it },
                                label = { Text("Option B") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = questionPrompt,
                        onValueChange = { if (it.length <= 120) questionPrompt = it },
                        label = { Text("Question box prompt (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = mentionUsername,
                        onValueChange = { if (it.length <= 40) mentionUsername = it },
                        label = { Text("Mention @username (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = linkUrl,
                        onValueChange = { if (it.length <= 240) linkUrl = it },
                        label = { Text("HTTPS Link sticker (optional)") },
                        supportingText = { Text("Only https:// links are allowed for safety") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedTextField(
                        value = hashtagsInput,
                        onValueChange = { hashtagsInput = it },
                        label = { Text("Hashtags (space separated)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text("Add location") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (mode == "reel") {
                        OutlinedTextField(
                            value = audioTitle,
                            onValueChange = { audioTitle = it },
                            label = { Text("Audio attribution") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Audience visibility selector
                Text(
                    text = if (mode == "story") "Story audience" else "Visibility",
                    style = MaterialTheme.typography.titleSmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val options = if (mode == "story") {
                        listOf("public" to "Everyone", "followers" to "Close friends")
                    } else {
                        listOf("public" to "Public", "followers" to "Followers", "private" to "Only me")
                    }
                    options.forEach { (key, label) ->
                        val selected = visibility == key
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.clickable { visibility = key }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = {
                        viewModel.saveDraft(
                            mode = mode,
                            caption = caption,
                            location = location,
                            hashtags = parsedHashtags,
                            filterName = selectedFilter,
                            audioTitle = audioTitle,
                            mediaKey = selectedMediaKey
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.BookmarkBorder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Save Draft")
                }
            }
        }
    }

    if (showDraftsDialog) {
        AlertDialog(
            onDismissRequest = { showDraftsDialog = false },
            title = { Text("Your Drafts") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    drafts.forEach { draft ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    mode = draft.mode
                                    caption = draft.caption
                                    location = draft.location
                                    hashtagsInput = draft.hashtags.joinToString(" ") { "#$it" }
                                    selectedFilter = draft.filterName.ifBlank { "Original" }
                                    audioTitle = draft.audioTitle
                                    if (draft.mediaKey.isNotBlank()) selectedMediaKey = draft.mediaKey
                                    showDraftsDialog = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = draft.mode.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = draft.caption.ifBlank { "Untitled draft" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteDraft(draft.id) }) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete draft",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDraftsDialog = false }) { Text("Close") }
            }
        )
    }
}
