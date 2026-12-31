package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.data.BuiltInMedia
import com.example.data.MediaCodecUtil
import com.example.data.ThemeMode
import com.example.data.UiState
import com.example.data.signOutFromFriendsBook
import kotlinx.coroutines.launch
import com.example.ui.components.AdaptiveDiagonalBackground
import com.example.ui.components.DeveloperCreditBadge
import com.example.ui.components.LiquidGlassContainer
import com.example.ui.components.StoryAvatar
import com.example.ui.components.rememberBlurEnabled
import com.example.ui.theme.FriendsBookColors
import com.example.ui.theme.FriendsBookMotion
import com.example.ui.theme.FriendsBookRadius
import com.example.ui.theme.FriendsBookSpacing
import com.example.ui.theme.LocalFriendsBook
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.FriendsBookViewModel
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun SettingsScreen(
    viewModel: FriendsBookViewModel,
    initialSection: String = "menu",
    onBack: () -> Unit,
    onSignedOut: () -> Unit,
    onOpenCreatorDashboard: () -> Unit = {},
    onOpenCollections: () -> Unit = {},
    onOpenActivity: () -> Unit = {},
    onOpenAdminDashboard: () -> Unit = {},
    onOpenLegal: (String) -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val fb = LocalFriendsBook.current
    val hazeState = remember { HazeState() }
    val blurActive = rememberBlurEnabled()

    val profileState by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    val privateSettings by viewModel.privateSettings.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val adminReports by viewModel.adminReports.collectAsStateWithLifecycle()
    val publicProfiles by viewModel.publicProfiles.collectAsStateWithLifecycle()
    val publicPostsState by viewModel.publicPosts.collectAsStateWithLifecycle()
    val accountEmail by viewModel.accountEmail.collectAsStateWithLifecycle()
    val isEmailVerified by viewModel.isEmailVerified.collectAsStateWithLifecycle()
    val isVerifiedAdmin by viewModel.isVerifiedAdminState.collectAsStateWithLifecycle()
    val verificationNotice by viewModel.verificationNotice.collectAsStateWithLifecycle()
    val verificationError by viewModel.verificationError.collectAsStateWithLifecycle()
    val isVerificationBusy by viewModel.isVerificationBusy.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val publicPosts = (publicPostsState as? UiState.Success)?.data ?: emptyList()

    var section by remember(initialSection) { mutableStateOf(initialSection) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var deletePassword by remember { mutableStateOf("") }
    var deleteError by remember { mutableStateOf<String?>(null) }
    var deleteInProgress by remember { mutableStateOf(false) }
    var showInterestsDialog by remember { mutableStateOf(false) }
    val signOutInFlight = remember { AtomicBoolean(false) }

    BackHandler {
        if (section != "menu" && initialSection == "menu") section = "menu" else onBack()
    }

    AdaptiveDiagonalBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = hazeState)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = FriendsBookSpacing.GutterLg, vertical = FriendsBookSpacing.GutterMd),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 672.dp)
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterLg)
            ) {
                // Contextual Liquid Glass Pill Header
                LiquidGlassContainer(
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                    hazeState = hazeState,
                    blurRadius = 24.dp,
                    lightAlpha = 0.75f,
                    darkAlpha = 0.75f,
                    lightBorderAlpha = 0.50f,
                    darkBorderAlpha = 0.40f,
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = FriendsBookSpacing.GutterMd,
                                vertical = FriendsBookSpacing.GutterSm
                            ),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterSm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val backBg = if (fb.isDark) {
                                FriendsBookColors.DarkSurfaceContainerHighest.copy(alpha = 0.80f)
                            } else {
                                FriendsBookColors.LightSurfaceContainerLow.copy(alpha = 0.80f)
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(backBg)
                                    .border(1.dp, colors.outlineVariant.copy(alpha = 0.40f), CircleShape)
                                    .clickable(role = Role.Button) {
                                        if (section != "menu" && initialSection == "menu") section = "menu" else onBack()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                    contentDescription = "Back",
                                    tint = colors.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = when (section) {
                                    "edit_profile" -> "Edit Profile"
                                    "privacy" -> "Privacy & Safety"
                                    "admin" -> "Admin Dashboard"
                                    else -> "Settings"
                                },
                                style = fb.text.headlineMd,
                                color = colors.onSurface
                            )
                        }
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            style = fb.text.monoSm,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(end = FriendsBookSpacing.GutterSm)
                        )
                    }
                }

                when (section) {
                    "edit_profile" -> {
                        val context = LocalContext.current
                        var username by remember(profile) { mutableStateOf(profile?.username ?: "") }
                        var displayName by remember(profile) { mutableStateOf(profile?.displayName ?: "") }
                        var bio by remember(profile) { mutableStateOf(profile?.bio ?: "") }
                        var website by remember(profile) { mutableStateOf(profile?.website ?: "") }
                        var editedAvatarUrl by remember(profile) { mutableStateOf(profile?.avatarUrl ?: "") }
                        var isPrivate by remember(profile) { mutableStateOf(profile?.privateAccount ?: false) }
                        var showPhotoOptions by remember { mutableStateOf(false) }
                        var isProcessingPhoto by remember { mutableStateOf(false) }
                        var photoFeedback by remember { mutableStateOf<String?>(null) }

                        var hasCameraPermission by remember {
                            mutableStateOf(
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                            )
                        }

                        val galleryLauncher = rememberLauncherForActivityResult(
                            contract = ActivityResultContracts.PickVisualMedia()
                        ) { uri ->
                            if (uri != null) {
                                isProcessingPhoto = true
                                photoFeedback = null
                                scope.launch {
                                    MediaCodecUtil.encodeUriToDataUrl(
                                        context = context,
                                        uri = uri,
                                        maxDimension = 360,
                                        maxRawBytes = 65_000
                                    ).onSuccess { dataUrl ->
                                        editedAvatarUrl = dataUrl
                                        photoFeedback = "Photo ready — tap Save changes to apply."
                                    }.onFailure { err ->
                                        photoFeedback = err.localizedMessage ?: "Couldn't use that photo."
                                    }
                                    isProcessingPhoto = false
                                }
                            }
                        }

                        val cameraCaptureLauncher = rememberLauncherForActivityResult(
                            contract = ActivityResultContracts.TakePicturePreview()
                        ) { bitmap ->
                            if (bitmap != null) {
                                isProcessingPhoto = true
                                photoFeedback = null
                                scope.launch {
                                    MediaCodecUtil.encodeBitmapToDataUrl(
                                        bitmap = bitmap,
                                        maxDimension = 360,
                                        maxRawBytes = 65_000
                                    ).onSuccess { dataUrl ->
                                        editedAvatarUrl = dataUrl
                                        photoFeedback = "Photo captured — tap Save changes to apply."
                                    }.onFailure { err ->
                                        photoFeedback = err.localizedMessage ?: "Couldn't save captured photo."
                                    }
                                    isProcessingPhoto = false
                                }
                            }
                        }

                        val cameraPermissionLauncher = rememberLauncherForActivityResult(
                            contract = ActivityResultContracts.RequestPermission()
                        ) { granted ->
                            hasCameraPermission = granted
                            if (granted) {
                                cameraCaptureLauncher.launch(null)
                            } else {
                                photoFeedback = "Camera permission denied. You can still choose a photo from your gallery."
                            }
                        }

                        val studioPresets = remember {
                            listOf(
                                BuiltInMedia.KEY_COASTAL,
                                BuiltInMedia.KEY_STUDIO,
                                BuiltInMedia.KEY_AUTH_HERO,
                                BuiltInMedia.KEY_REEL_CITY
                            )
                        }

                        LiquidGlassContainer(
                            modifier = Modifier.fillMaxWidth(),
                            shape = FriendsBookRadius.Lg,
                            hazeState = hazeState,
                            blurRadius = 24.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(FriendsBookSpacing.GutterLg),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                // Centered Instagram-style Avatar Editor
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { showPhotoOptions = true }
                                            .testTag("edit_profile_avatar_button")
                                    ) {
                                        StoryAvatar(
                                            avatarUrl = editedAvatarUrl,
                                            username = username.ifBlank { "FB" },
                                            size = 96.dp
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .align(Alignment.BottomEnd)
                                                .clip(CircleShape)
                                                .background(colors.primary)
                                                .border(2.dp, colors.background, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isProcessingPhoto) {
                                                CircularProgressIndicator(
                                                    color = colors.onPrimary,
                                                    strokeWidth = 2.dp,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Outlined.PhotoCamera,
                                                    contentDescription = "Change photo",
                                                    tint = colors.onPrimary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(onClick = { showPhotoOptions = true }) {
                                            Text("Change photo", color = colors.primary, fontWeight = FontWeight.SemiBold)
                                        }
                                        if (editedAvatarUrl.isNotBlank()) {
                                            TextButton(onClick = {
                                                editedAvatarUrl = ""
                                                photoFeedback = "Photo removed — tap Save changes to apply."
                                            }) {
                                                Text("Remove", color = colors.error)
                                            }
                                        }
                                    }

                                    if (photoFeedback != null) {
                                        Text(
                                            text = photoFeedback.orEmpty(),
                                            style = fb.text.labelSm,
                                            color = colors.primary
                                        )
                                    }
                                }

                                // Quick Studio Avatar Presets
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Quick studio avatars", style = fb.text.labelSm, color = colors.onSurfaceVariant)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        items(studioPresets, key = { it }) { presetKey ->
                                            val isSelected = editedAvatarUrl == presetKey
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .border(
                                                        width = if (isSelected) 2.5.dp else 1.dp,
                                                        color = if (isSelected) colors.primary else colors.outlineVariant,
                                                        shape = CircleShape
                                                    )
                                                    .clickable {
                                                        editedAvatarUrl = presetKey
                                                        photoFeedback = "Preset selected — tap Save changes to apply."
                                                    }
                                                    .padding(2.dp)
                                            ) {
                                                StoryAvatar(
                                                    avatarUrl = presetKey,
                                                    username = "Preset",
                                                    size = 48.dp
                                                )
                                            }
                                        }
                                    }
                                }

                                // Profile Picture & Permissions Card
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = colors.surfaceContainerHigh.copy(alpha = 0.72f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Shield,
                                                contentDescription = null,
                                                tint = colors.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text("Profile picture & permissions", style = fb.text.titleMd)
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.PhotoLibrary,
                                                contentDescription = null,
                                                tint = SuccessGreen,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "Gallery uses Android Photo Picker — no full storage access needed.",
                                                style = fb.text.bodySm,
                                                color = colors.onSurfaceVariant,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (hasCameraPermission) Icons.Outlined.CheckCircle else Icons.Outlined.PhotoCamera,
                                                contentDescription = null,
                                                tint = if (hasCameraPermission) SuccessGreen else WarningAmber,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = if (hasCameraPermission) "Camera permission granted" else "Camera permission not granted",
                                                style = fb.text.bodySm,
                                                color = colors.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                            TextButton(
                                                onClick = {
                                                    if (hasCameraPermission) {
                                                        runCatching {
                                                            context.startActivity(
                                                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                                    data = Uri.fromParts("package", context.packageName, null)
                                                                }
                                                            )
                                                        }
                                                    } else {
                                                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                                    }
                                                }
                                            ) {
                                                Text(
                                                    text = if (hasCameraPermission) "Manage" else "Allow",
                                                    color = colors.primary
                                                )
                                            }
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = username,
                                    onValueChange = { username = it },
                                    label = { Text("Username") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = displayName,
                                    onValueChange = { displayName = it },
                                    label = { Text("Display name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = bio,
                                    onValueChange = { if (it.length <= 160) bio = it },
                                    label = { Text("Bio") },
                                    supportingText = { Text("${bio.length}/160") },
                                    maxLines = 3,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = website,
                                    onValueChange = { if (it.length <= 120) website = it },
                                    label = { Text("Website") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Private account", style = fb.text.bodyMd)
                                        Text(
                                            "Only approved followers can see your posts",
                                            style = fb.text.bodySm,
                                            color = colors.onSurfaceVariant
                                        )
                                    }
                                    Switch(checked = isPrivate, onCheckedChange = { isPrivate = it })
                                }
                                Button(
                                    enabled = !isProcessingPhoto,
                                    onClick = {
                                        viewModel.updateProfile(
                                            username = username,
                                            displayName = displayName,
                                            bio = bio,
                                            website = website,
                                            privateAccount = isPrivate,
                                            avatarUrl = editedAvatarUrl
                                        ) {
                                            if (initialSection == "edit_profile") onBack() else section = "menu"
                                        }
                                    },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.primary,
                                        contentColor = colors.onPrimary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("edit_profile_save_button")
                                ) {
                                    Text("Save changes", style = fb.text.labelLg)
                                }
                            }
                        }

                        if (showPhotoOptions) {
                            AlertDialog(
                                onDismissRequest = { showPhotoOptions = false },
                                title = { Text("Profile picture") },
                                text = {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    showPhotoOptions = false
                                                    galleryLauncher.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                }
                                                .padding(vertical = 12.dp, horizontal = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, tint = colors.primary)
                                            Column {
                                                Text("Choose from Gallery", style = fb.text.bodyMd)
                                                Text(
                                                    "No extra storage permission required",
                                                    style = fb.text.labelSm,
                                                    color = colors.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    showPhotoOptions = false
                                                    if (hasCameraPermission) {
                                                        cameraCaptureLauncher.launch(null)
                                                    } else {
                                                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                                    }
                                                }
                                                .padding(vertical = 12.dp, horizontal = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Icon(Icons.Outlined.PhotoCamera, contentDescription = null, tint = colors.primary)
                                            Column {
                                                Text("Take a Photo", style = fb.text.bodyMd)
                                                Text(
                                                    if (hasCameraPermission) "Camera ready" else "Will ask for camera permission",
                                                    style = fb.text.labelSm,
                                                    color = colors.onSurfaceVariant
                                                )
                                            }
                                        }
                                        if (editedAvatarUrl.isNotBlank()) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        showPhotoOptions = false
                                                        editedAvatarUrl = ""
                                                        photoFeedback = "Photo removed — tap Save changes to apply."
                                                    }
                                                    .padding(vertical = 12.dp, horizontal = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = colors.error)
                                                Text("Remove current photo", style = fb.text.bodyMd, color = colors.error)
                                            }
                                        }
                                    }
                                },
                                confirmButton = {
                                    TextButton(onClick = { showPhotoOptions = false }) { Text("Cancel") }
                                }
                            )
                        }
                    }

                    "privacy" -> {
                        var hiddenWordInput by remember { mutableStateOf("") }
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            item {
                                LiquidGlassContainer(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = FriendsBookRadius.Lg,
                                    hazeState = hazeState
                                ) {
                                    Column(
                                        modifier = Modifier.padding(FriendsBookSpacing.GutterLg),
                                        verticalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        Text("Comment controls", style = fb.text.titleMd)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            listOf("everyone", "following", "off").forEach { opt ->
                                                val selected = privateSettings.commentControl == opt
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (selected) colors.primary else colors.surfaceContainerHigh,
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .clickable {
                                                            viewModel.updatePrivateSettings(mapOf("commentControl" to opt))
                                                        }
                                                ) {
                                                    Text(
                                                        opt.replaceFirstChar { it.uppercase() },
                                                        color = if (selected) colors.onPrimary else colors.onSurface,
                                                        style = fb.text.labelSm,
                                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Text("Message & call permissions", style = fb.text.titleMd)
                                        Text(
                                            text = "People you follow land in Primary. Unfollowed accounts go to Message Requests.",
                                            style = fb.text.bodySm,
                                            color = colors.onSurfaceVariant
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            listOf("everyone", "following", "off").forEach { opt ->
                                                val selected = privateSettings.messagePermission == opt
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (selected) colors.primary else colors.surfaceContainerHigh,
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .clickable {
                                                            viewModel.updatePrivateSettings(mapOf("messagePermission" to opt))
                                                        }
                                                ) {
                                                    Text(
                                                        opt.replaceFirstChar { it.uppercase() },
                                                        color = if (selected) colors.onPrimary else colors.onSurface,
                                                        style = fb.text.labelSm,
                                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Text("Notification preferences", style = fb.text.titleMd)
                                        ToggleRow("Likes", privateSettings.pushLikes) {
                                            viewModel.updatePrivateSettings(mapOf("pushLikes" to it))
                                        }
                                        ToggleRow("Comments & replies", privateSettings.pushComments) {
                                            viewModel.updatePrivateSettings(mapOf("pushComments" to it))
                                        }
                                        ToggleRow("Follows & requests", privateSettings.pushFollows) {
                                            viewModel.updatePrivateSettings(mapOf("pushFollows" to it))
                                        }
                                        ToggleRow("Direct messages", privateSettings.pushMessages) {
                                            viewModel.updatePrivateSettings(mapOf("pushMessages" to it))
                                        }

                                        HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant.copy(alpha = 0.30f))
                                        Text("Activity & discoverability", style = fb.text.titleMd)
                                        ToggleRow("Read receipts (Seen)", privateSettings.showReadReceipts) {
                                            viewModel.updatePrivateSettings(mapOf("showReadReceipts" to it))
                                        }
                                        ToggleRow("Show online status", privateSettings.showOnlineStatus) {
                                            viewModel.updatePrivateSettings(mapOf("showOnlineStatus" to it))
                                        }
                                        ToggleRow("Allow account in search", privateSettings.searchable) {
                                            viewModel.updatePrivateSettings(mapOf("searchable" to it))
                                        }
                                        ToggleRow("Discoverable in suggestions", profile?.discoverable ?: true) {
                                            viewModel.updateDiscoveryPrivacy(discoverable = it)
                                        }
                                        ToggleRow("Opt out of personalized ranking", privateSettings.recommendationOptOut) {
                                            viewModel.updateDiscoveryPrivacy(recommendationOptOut = it)
                                        }
                                        ToggleRow("Minor-safe discovery mode", privateSettings.isMinorSafeMode) {
                                            viewModel.updateDiscoveryPrivacy(isMinorSafeMode = it)
                                        }

                                        val interestCount = (profile?.interests ?: emptyList()).size
                                        Surface(
                                            shape = FriendsBookRadius.Md,
                                            color = colors.surfaceContainerHigh.copy(alpha = 0.7f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(FriendsBookRadius.Md)
                                                .clickable { showInterestsDialog = true }
                                                .testTag("settings_interests_button")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text("Interests & personalization", style = fb.text.bodyMd, color = colors.onSurface)
                                                    Text(
                                                        text = if (interestCount > 0) "$interestCount selected" else "Pick topics for Reels & Suggested People",
                                                        style = fb.text.bodySm,
                                                        color = colors.onSurfaceVariant
                                                    )
                                                }
                                                Icon(
                                                    imageVector = Icons.Outlined.ChevronRight,
                                                    contentDescription = "Edit interests",
                                                    tint = colors.onSurfaceVariant
                                                )
                                            }
                                        }

                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            val permContext = LocalContext.current
                                            var notifGranted by remember {
                                                mutableStateOf(
                                                    ContextCompat.checkSelfPermission(
                                                        permContext,
                                                        Manifest.permission.POST_NOTIFICATIONS
                                                    ) == PackageManager.PERMISSION_GRANTED
                                                )
                                            }
                                            val notifLauncher = rememberLauncherForActivityResult(
                                                ActivityResultContracts.RequestPermission()
                                            ) { granted ->
                                                notifGranted = granted
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text("Device push notifications", style = fb.text.bodyMd, color = colors.onSurface)
                                                    Text(
                                                        text = if (notifGranted) "Allowed on this device" else "Tap Allow to receive native alerts",
                                                        style = fb.text.bodySm,
                                                        color = colors.onSurfaceVariant
                                                    )
                                                }
                                                if (!notifGranted) {
                                                    TextButton(
                                                        onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                                        modifier = Modifier.testTag("settings_enable_notifications_button")
                                                    ) {
                                                        Text("Allow")
                                                    }
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Outlined.CheckCircle,
                                                        contentDescription = "Notifications allowed",
                                                        tint = SuccessGreen,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Text("Mention permissions", style = fb.text.titleMd)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            listOf("everyone", "following", "off").forEach { opt ->
                                                val selected = privateSettings.mentionPermission == opt
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (selected) colors.primary else colors.surfaceContainerHigh,
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .clickable {
                                                            viewModel.updatePrivateSettings(mapOf("mentionPermission" to opt))
                                                        }
                                                ) {
                                                    Text(
                                                        opt.replaceFirstChar { it.uppercase() },
                                                        color = if (selected) colors.onPrimary else colors.onSurface,
                                                        style = fb.text.labelSm,
                                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Text("Tag permissions", style = fb.text.titleMd)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            listOf("everyone", "following", "off").forEach { opt ->
                                                val selected = privateSettings.tagPermission == opt
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (selected) colors.primary else colors.surfaceContainerHigh,
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .clickable {
                                                            viewModel.updatePrivateSettings(mapOf("tagPermission" to opt))
                                                        }
                                                ) {
                                                    Text(
                                                        opt.replaceFirstChar { it.uppercase() },
                                                        color = if (selected) colors.onPrimary else colors.onSurface,
                                                        style = fb.text.labelSm,
                                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Text("Default story audience", style = fb.text.titleMd)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            listOf("public" to "Public", "followers" to "Followers", "close_friends" to "Close Friends").forEach { (key, label) ->
                                                val selected = privateSettings.storyAudience == key
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (selected) colors.primary else colors.surfaceContainerHigh,
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .clickable {
                                                            viewModel.updatePrivateSettings(mapOf("storyAudience" to key))
                                                        }
                                                ) {
                                                    Text(
                                                        label,
                                                        color = if (selected) colors.onPrimary else colors.onSurface,
                                                        style = fb.text.labelSm,
                                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                                    )
                                                }
                                            }
                                        }

                                        HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant.copy(alpha = 0.30f))
                                        Text("Close Friends (${profile?.closeFriendsIds?.size ?: 0})", style = fb.text.titleMd)
                                        val closeFriends = profile?.closeFriendsIds.orEmpty()
                                        if (closeFriends.isEmpty()) {
                                            Text("No close friends added yet. Tap any creator profile to add them.", style = fb.text.bodySm, color = colors.onSurfaceVariant)
                                        } else {
                                            closeFriends.forEach { uid ->
                                                val uname = publicProfiles.firstOrNull { it.userId == uid }?.username ?: uid.take(8)
                                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                                    Text("@$uname", style = fb.text.bodyMd, modifier = Modifier.weight(1f))
                                                    TextButton(onClick = { viewModel.toggleCloseFriend(uid) }) {
                                                        Text("Remove", color = colors.error)
                                                    }
                                                }
                                            }
                                        }

                                        Text("Blocked users (${privateSettings.blockedUserIds.size})", style = fb.text.titleMd)
                                        if (privateSettings.blockedUserIds.isEmpty()) {
                                            Text("You haven't blocked anyone.", style = fb.text.bodySm, color = colors.onSurfaceVariant)
                                        } else {
                                            privateSettings.blockedUserIds.forEach { uid ->
                                                val uname = publicProfiles.firstOrNull { it.userId == uid }?.username ?: uid.take(8)
                                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                                    Text("@$uname", style = fb.text.bodyMd, modifier = Modifier.weight(1f))
                                                    TextButton(onClick = { viewModel.toggleBlockUser(uid) }) {
                                                        Text("Unblock", color = colors.primary)
                                                    }
                                                }
                                            }
                                        }

                                        Text("Muted users (${privateSettings.mutedUserIds.size})", style = fb.text.titleMd)
                                        if (privateSettings.mutedUserIds.isEmpty()) {
                                            Text("No muted accounts.", style = fb.text.bodySm, color = colors.onSurfaceVariant)
                                        } else {
                                            privateSettings.mutedUserIds.forEach { uid ->
                                                val uname = publicProfiles.firstOrNull { it.userId == uid }?.username ?: uid.take(8)
                                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                                    Text("@$uname", style = fb.text.bodyMd, modifier = Modifier.weight(1f))
                                                    TextButton(onClick = { viewModel.toggleMuteUser(uid) }) {
                                                        Text("Unmute", color = colors.primary)
                                                    }
                                                }
                                            }
                                        }

                                        Text("Restricted users (${privateSettings.restrictedUserIds.size})", style = fb.text.titleMd)
                                        if (privateSettings.restrictedUserIds.isEmpty()) {
                                            Text("No restricted accounts.", style = fb.text.bodySm, color = colors.onSurfaceVariant)
                                        } else {
                                            privateSettings.restrictedUserIds.forEach { uid ->
                                                val uname = publicProfiles.firstOrNull { it.userId == uid }?.username ?: uid.take(8)
                                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                                    Text("@$uname", style = fb.text.bodyMd, modifier = Modifier.weight(1f))
                                                    TextButton(onClick = { viewModel.toggleRestrictUser(uid) }) {
                                                        Text("Unrestrict", color = colors.primary)
                                                    }
                                                }
                                            }
                                        }

                                        HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant.copy(alpha = 0.30f))
                                        Text("Hidden words", style = fb.text.titleMd)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = hiddenWordInput,
                                                onValueChange = { hiddenWordInput = it },
                                                placeholder = { Text("Add word to filter") },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                            TextButton(
                                                enabled = hiddenWordInput.isNotBlank(),
                                                onClick = {
                                                    val next = (privateSettings.hiddenWords + hiddenWordInput.trim().lowercase()).distinct()
                                                    viewModel.updatePrivateSettings(mapOf("hiddenWords" to next))
                                                    hiddenWordInput = ""
                                                }
                                            ) {
                                                Text("Add", color = colors.primary)
                                            }
                                        }
                                        if (privateSettings.hiddenWords.isNotEmpty()) {
                                            Text(
                                                "Filtered: ${privateSettings.hiddenWords.joinToString(", ")}",
                                                style = fb.text.bodySm,
                                                color = colors.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "admin" -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AdminStatCard("Users", publicProfiles.size.toString(), Modifier.weight(1f))
                                    AdminStatCard("Posts", publicPosts.size.toString(), Modifier.weight(1f))
                                    AdminStatCard("Reports", adminReports.count { it.status == "pending" }.toString(), Modifier.weight(1f))
                                }
                            }
                            item {
                                Text("Moderation Reports", style = fb.text.titleMd)
                            }
                            if (adminReports.isEmpty()) {
                                item {
                                    Text(
                                        "No reports queued right now.",
                                        style = fb.text.bodyMd,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                            } else {
                                items(adminReports, key = { it.id }) { report ->
                                    LiquidGlassContainer(
                                        shape = FriendsBookRadius.Md,
                                        hazeState = hazeState,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = "${report.targetType.uppercase()} • ${report.reason}",
                                                    style = fb.text.titleMd,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = report.status.uppercase(),
                                                    style = fb.text.labelSm,
                                                    color = if (report.status == "resolved") SuccessGreen else colors.error
                                                )
                                            }
                                            if (report.details.isNotBlank()) {
                                                Text(report.details, style = fb.text.bodySm)
                                            }
                                            if (report.status != "resolved") {
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    TextButton(onClick = { viewModel.updateReportStatus(report.id, "reviewed") }) {
                                                        Text("Mark reviewed")
                                                    }
                                                    TextButton(onClick = { viewModel.updateReportStatus(report.id, "resolved") }) {
                                                        Text("Resolve", color = SuccessGreen)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterLg)
                        ) {
                            // Account Identity + Verification Card
                            LiquidGlassContainer(
                                modifier = Modifier.fillMaxWidth(),
                                shape = FriendsBookRadius.Lg,
                                hazeState = hazeState,
                                blurRadius = 24.dp,
                                lightAlpha = 0.80f,
                                darkAlpha = 0.75f,
                                lightBorderAlpha = 0.45f,
                                darkBorderAlpha = 0.35f,
                                shadowElevation = 2.dp
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(FriendsBookSpacing.GutterLg),
                                    verticalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterMd)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            horizontalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterMd),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            StoryAvatar(
                                                avatarUrl = profile?.avatarUrl.orEmpty(),
                                                username = profile?.username ?: "FB",
                                                size = 52.dp,
                                                modifier = Modifier.border(2.dp, FriendsBookColors.Accent, CircleShape)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = profile?.displayName ?: "FriendsBook Member",
                                                    style = fb.text.titleMd,
                                                    color = colors.onSurface
                                                )
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = if (isEmailVerified) Icons.Outlined.MarkEmailRead else Icons.Outlined.MarkEmailUnread,
                                                        contentDescription = if (isEmailVerified) "Verified email" else "Unverified email",
                                                        tint = if (isEmailVerified) SuccessGreen else WarningAmber,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Text(
                                                        text = buildString {
                                                            if (accountEmail.isNotBlank()) append(accountEmail)
                                                            if (isNotEmpty()) append(" · ")
                                                            append(if (isEmailVerified) "Verified" else "Unverified")
                                                        },
                                                        style = fb.text.bodySm,
                                                        color = colors.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                        Surface(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable(role = Role.Button) { section = "edit_profile" },
                                            shape = CircleShape,
                                            color = if (fb.isDark) colors.surfaceContainerHighest else colors.surfaceContainerLow,
                                            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.40f))
                                        ) {
                                            Text(
                                                text = "Manage",
                                                style = fb.text.labelLg,
                                                color = colors.onSurface,
                                                modifier = Modifier.padding(
                                                    horizontal = FriendsBookSpacing.GutterLg,
                                                    vertical = FriendsBookSpacing.GutterSm
                                                )
                                            )
                                        }
                                    }

                                    val activeBannerText = when {
                                        !verificationError.isNullOrBlank() -> verificationError
                                        !verificationNotice.isNullOrBlank() -> verificationNotice
                                        !isEmailVerified -> "Check your Inbox and Spam/Junk folder for the verification link, then tap I verified."
                                        else -> null
                                    }
                                    if (!activeBannerText.isNullOrBlank()) {
                                        val isError = !verificationError.isNullOrBlank()
                                        val containerColor = when {
                                            isError -> colors.errorContainer
                                            isEmailVerified -> SuccessGreen.copy(alpha = 0.14f)
                                            else -> WarningAmber.copy(alpha = 0.14f)
                                        }
                                        val textColor = when {
                                            isError -> colors.onErrorContainer
                                            isEmailVerified -> SuccessGreen
                                            else -> colors.onSurface
                                        }
                                        Surface(
                                            shape = FriendsBookRadius.Default,
                                            color = containerColor,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("settings_verification_message")
                                        ) {
                                            Text(
                                                text = activeBannerText,
                                                style = fb.text.bodySm,
                                                color = textColor,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                            )
                                        }
                                    }

                                    if (!isEmailVerified) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                enabled = !isVerificationBusy,
                                                onClick = { viewModel.resendVerificationEmail() },
                                                shape = CircleShape,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("settings_resend_verification_button")
                                            ) {
                                                if (isVerificationBusy) {
                                                    CircularProgressIndicator(
                                                        strokeWidth = 2.dp,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(Modifier.width(8.dp))
                                                }
                                                Text("Resend email", maxLines = 1)
                                            }
                                            OutlinedButton(
                                                enabled = !isVerificationBusy,
                                                onClick = { viewModel.refreshVerificationStatus() },
                                                shape = CircleShape,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("settings_refresh_verification_button")
                                            ) {
                                                Text("I verified", maxLines = 1)
                                            }
                                        }
                                    }
                                    TextButton(
                                        onClick = { viewModel.sendPasswordResetForCurrentUser() },
                                        modifier = Modifier.testTag("settings_password_reset_button")
                                    ) {
                                        Text("Send password reset email", color = colors.primary)
                                    }
                                }
                            }

                            // Appearance & Liquid Glass Card
                            LiquidGlassContainer(
                                modifier = Modifier.fillMaxWidth(),
                                shape = FriendsBookRadius.Lg,
                                hazeState = hazeState,
                                blurRadius = 24.dp,
                                lightAlpha = 0.80f,
                                darkAlpha = 0.75f,
                                lightBorderAlpha = 0.45f,
                                darkBorderAlpha = 0.35f,
                                shadowElevation = 2.dp
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(FriendsBookSpacing.GutterLg),
                                    verticalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterMd)
                                ) {
                                    Text(
                                        text = "Appearance & Liquid Glass",
                                        style = fb.text.titleMd,
                                        color = colors.onSurface
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = FriendsBookSpacing.GutterXs),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Dark Mode",
                                                style = fb.text.labelLg,
                                                color = colors.onSurface
                                            )
                                            Text(
                                                text = "Switch between warm ivory and obsidian glass",
                                                style = fb.text.bodySm,
                                                color = colors.onSurfaceVariant
                                            )
                                        }
                                        LiquidGlassThemeSwitch(
                                            checked = themeMode == ThemeMode.DARK || (themeMode == ThemeMode.SYSTEM && fb.isDark),
                                            onCheckedChange = { dark ->
                                                viewModel.setThemeMode(if (dark) ThemeMode.DARK else ThemeMode.LIGHT)
                                            }
                                        )
                                    }
                                    HorizontalDivider(
                                        thickness = 1.dp,
                                        color = colors.outlineVariant.copy(alpha = 0.30f)
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = FriendsBookSpacing.GutterXs),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Blur & Glass Effects",
                                                style = fb.text.labelLg,
                                                color = colors.onSurface
                                            )
                                            Text(
                                                text = "Auto-fallback enabled for 4 GB RAM devices",
                                                style = fb.text.bodySm,
                                                color = colors.onSurfaceVariant
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(
                                                    colors.primary.copy(alpha = if (fb.isDark) 0.15f else 0.12f)
                                                )
                                                .padding(
                                                    horizontal = FriendsBookSpacing.GutterMd,
                                                    vertical = FriendsBookSpacing.GutterXs
                                                )
                                        ) {
                                            Text(
                                                text = if (blurActive) "Active" else "Fallback",
                                                style = fb.text.labelSm,
                                                color = colors.primary
                                            )
                                        }
                                    }
                                }
                            }

                            // Privacy & Notifications Card
                            LiquidGlassContainer(
                                modifier = Modifier.fillMaxWidth(),
                                shape = FriendsBookRadius.Lg,
                                hazeState = hazeState,
                                blurRadius = 24.dp,
                                lightAlpha = 0.80f,
                                darkAlpha = 0.75f,
                                lightBorderAlpha = 0.45f,
                                darkBorderAlpha = 0.35f,
                                shadowElevation = 2.dp
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(FriendsBookSpacing.GutterLg),
                                    verticalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterMd)
                                ) {
                                    Text(
                                        text = "Privacy, Creator & Support",
                                        style = fb.text.titleMd,
                                        color = colors.onSurface
                                    )
                                    val menuContext = LocalContext.current
                                    SettingsNavigationRow("Creator & Insights Dashboard") { onOpenCreatorDashboard() }
                                    HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant.copy(alpha = 0.30f))
                                    SettingsNavigationRow("Saved Collections") { onOpenCollections() }
                                    HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant.copy(alpha = 0.30f))
                                    SettingsNavigationRow("Account Activity & Password") { onOpenActivity() }
                                    HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant.copy(alpha = 0.30f))
                                    SettingsNavigationRow("Privacy, Notifications & Safety") { section = "privacy" }
                                    HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant.copy(alpha = 0.30f))
                                    SettingsNavigationRow("Export My Data (JSON)") {
                                        val exportJson = viewModel.exportMyDataJson()
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "application/json"
                                            putExtra(Intent.EXTRA_SUBJECT, "FriendsBook Data Export")
                                            putExtra(Intent.EXTRA_TEXT, exportJson)
                                        }
                                        menuContext.startActivity(Intent.createChooser(intent, "Export FriendsBook Data"))
                                    }
                                    HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant.copy(alpha = 0.30f))
                                    SettingsNavigationRow("Report a problem or abuse") { showReportDialog = true }
                                    if (isVerifiedAdmin) {
                                        HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant.copy(alpha = 0.30f))
                                        SettingsNavigationRow("Admin Dashboard") { onOpenAdminDashboard() }
                                    }
                                }
                            }

                            // Help & Legal Card
                            LiquidGlassContainer(
                                modifier = Modifier.fillMaxWidth(),
                                shape = FriendsBookRadius.Lg,
                                hazeState = hazeState,
                                blurRadius = 24.dp,
                                lightAlpha = 0.80f,
                                darkAlpha = 0.75f,
                                lightBorderAlpha = 0.45f,
                                darkBorderAlpha = 0.35f,
                                shadowElevation = 2.dp
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(FriendsBookSpacing.GutterLg),
                                    verticalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterMd)
                                ) {
                                    Text(
                                        text = "Help & Legal",
                                        style = fb.text.titleMd,
                                        color = colors.onSurface
                                    )
                                    SettingsNavigationRow("Help Center") { onOpenLegal("help") }
                                    HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant.copy(alpha = 0.30f))
                                    SettingsNavigationRow("Community Guidelines") { onOpenLegal("guidelines") }
                                    HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant.copy(alpha = 0.30f))
                                    SettingsNavigationRow("Terms of Service") { onOpenLegal("terms") }
                                    HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant.copy(alpha = 0.30f))
                                    SettingsNavigationRow("Privacy Policy") { onOpenLegal("privacy_policy") }
                                }
                            }

                            // Destructive Sign Out Pill + Delete Friends Account
                            Column(
                                verticalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterSm)
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .clip(CircleShape)
                                        .clickable(role = Role.Button) {
                                            signOutFromFriendsBook(
                                                scope = scope,
                                                onSignOutComplete = onSignedOut,
                                                inFlightGuard = signOutInFlight
                                            )
                                        }
                                        .testTag("settings_logout_button"),
                                    shape = CircleShape,
                                    color = colors.errorContainer,
                                    shadowElevation = 2.dp
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Sign Out",
                                            style = fb.text.labelLg,
                                            color = colors.onErrorContainer
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .clip(CircleShape)
                                        .clickable(role = Role.Button) {
                                            deletePassword = ""
                                            deleteError = null
                                            showDeleteDialog = true
                                        }
                                        .testTag("settings_delete_account_button"),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = null,
                                        tint = colors.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Delete Friends Account",
                                        style = fb.text.labelLg,
                                        color = colors.error
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp, bottom = 20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                DeveloperCreditBadge(hazeState = hazeState)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showReportDialog) {
        ReportContentDialog(
            targetLabel = "FriendsBook issue",
            onDismiss = { showReportDialog = false },
            onSubmit = { reason, details ->
                viewModel.submitReport("user", viewModel.uid, reason, details)
                showReportDialog = false
            }
        )
    }

    if (showInterestsDialog) {
        InterestsPickerDialog(
            initialInterests = profile?.interests.orEmpty(),
            initialLanguage = profile?.language ?: "en",
            onDismiss = { showInterestsDialog = false },
            onSave = { interests, lang ->
                showInterestsDialog = false
                viewModel.saveInterestsAndOnboarding(interests, lang)
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { if (!deleteInProgress) showDeleteDialog = false },
            title = { Text("Delete Friends Account?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "This permanently removes your Friends Account, reserved username, and private settings. Enter your password to confirm.",
                        style = fb.text.bodySm
                    )
                    OutlinedTextField(
                        value = deletePassword,
                        onValueChange = {
                            deletePassword = it
                            deleteError = null
                        },
                        label = { Text("Current password") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        enabled = !deleteInProgress,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_account_password_field")
                    )
                    if (!deleteError.isNullOrBlank()) {
                        Text(
                            text = deleteError.orEmpty(),
                            style = fb.text.bodySm,
                            color = colors.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !deleteInProgress,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.error,
                        contentColor = colors.onError
                    ),
                    onClick = {
                        deleteError = null
                        deleteInProgress = true
                        viewModel.deleteAccount(
                            password = deletePassword,
                            onDeleted = {
                                deleteInProgress = false
                                showDeleteDialog = false
                                onSignedOut()
                            },
                            onError = { msg ->
                                deleteInProgress = false
                                deleteError = msg
                            }
                        )
                    },
                    modifier = Modifier.testTag("delete_account_confirm_button")
                ) {
                    if (deleteInProgress) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Text("Delete")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !deleteInProgress,
                    onClick = { showDeleteDialog = false }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun LiquidGlassThemeSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) FriendsBookColors.DarkPrimary else FriendsBookColors.LightSurfaceContainerHighest,
        animationSpec = tween(FriendsBookMotion.StateChangeMs, easing = FriendsBookMotion.StateChangeEasing),
        label = "switchTrack"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) FriendsBookColors.DarkOnPrimary else FriendsBookColors.LightSurfaceContainerLowest,
        animationSpec = tween(FriendsBookMotion.StateChangeMs, easing = FriendsBookMotion.StateChangeEasing),
        label = "switchThumb"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = tween(FriendsBookMotion.StateChangeMs, easing = FriendsBookMotion.StateChangeEasing),
        label = "switchOffset"
    )
    Box(
        modifier = Modifier
            .size(width = 48.dp, height = 28.dp)
            .clip(CircleShape)
            .background(trackColor)
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(4.dp)
            .semantics { contentDescription = "Toggle dark mode" }
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(20.dp)
                .shadow(2.dp, CircleShape)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}

@Composable
private fun SettingsNavigationRow(
    title: String,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val fb = LocalFriendsBook.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = fb.text.bodyMd,
            color = colors.onSurface
        )
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val fb = LocalFriendsBook.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = fb.text.bodyMd, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun AdminStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    val fb = LocalFriendsBook.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = fb.text.headlineMd)
            Text(label, style = fb.text.labelSm, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
