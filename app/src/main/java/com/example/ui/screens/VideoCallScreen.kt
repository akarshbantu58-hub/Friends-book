package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.view.Surface as AndroidSurface
import android.view.TextureView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.BlurOff
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CallEnd
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FlipCameraIos
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.data.BuiltInMedia
import com.example.data.CallSession
import com.example.ui.components.LiquidGlassContainer
import com.example.ui.components.StoryAvatar
import com.example.ui.theme.FriendsBookColors
import com.example.ui.theme.FriendsBookRadius
import com.example.ui.theme.FriendsBookSpacing
import com.example.ui.theme.FriendsBookTheme
import com.example.ui.theme.LocalFriendsBook
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs

/**
 * Global Apple Liquid Glass incoming call overlay shown above any tab
 * whenever another signed-in user starts a real Firestore-signaled call.
 */
@Composable
fun IncomingCallOverlay(
    call: CallSession,
    callerAvatarUrl: String,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    val isVideo = call.callType == "video"
    val pulse = rememberInfiniteTransition(label = "incoming_call_pulse")
    val scale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "incoming_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        LiquidGlassContainer(
            shape = RoundedCornerShape(28.dp),
            forceDark = true,
            darkAlpha = 0.90f,
            darkBorderAlpha = 0.45f,
            shadowElevation = 20.dp,
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .testTag("incoming_call_overlay")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .scale(scale)
                            .clip(CircleShape)
                            .background(FriendsBookColors.Accent.copy(alpha = 0.25f))
                    )
                    StoryAvatar(
                        avatarUrl = callerAvatarUrl,
                        username = call.callerUsername,
                        size = 46.dp
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = call.callerUsername,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1
                    )
                    Text(
                        text = if (isVideo) "Incoming video call…" else "Incoming voice call…",
                        style = MaterialTheme.typography.bodySmall,
                        color = FriendsBookColors.Accent
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFDC2626),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onDecline)
                        .testTag("decline_call_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.CallEnd,
                            contentDescription = "Decline call",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF16A34A),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onAccept)
                        .testTag("accept_call_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isVideo) Icons.Outlined.Videocam else Icons.Outlined.Call,
                            contentDescription = "Accept call",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Real-time Firestore-signaled Voice & Video Call screen with:
 * - Real runtime CAMERA + RECORD_AUDIO permission request
 * - Real live front/back Camera2 TextureView preview
 * - Real live microphone level monitoring via AudioRecord
 * - Real speakerphone audio routing via AudioManager
 * - Live remote mute/camera/status synced through Firestore calls/{callId}
 */
@Composable
fun LiveCallScreen(
    call: CallSession,
    myUid: String,
    partnerAvatarUrl: String,
    onToggleMedia: (muted: Boolean, cameraOn: Boolean) -> Unit,
    onMinimize: () -> Unit = {},
    onCallTimeoutMissed: () -> Unit = {},
    onEndCall: (elapsedSeconds: Int) -> Unit,
    onAutoDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isCaller = call.callerId == myUid
    val isVideoCall = call.callType == "video"
    val partnerName = if (isCaller) call.calleeUsername else call.callerUsername
    val partnerMuted = if (isCaller) call.calleeMuted else call.callerMuted
    val partnerCameraOn = if (isCaller) call.calleeCameraOn else call.callerCameraOn

    var isMuted by remember(call.id) { mutableStateOf(false) }
    var isCameraOn by remember(call.id) { mutableStateOf(isVideoCall) }
    var isFrontCamera by remember(call.id) { mutableStateOf(true) }
    var isSpeakerOn by remember(call.id) { mutableStateOf(isVideoCall) }
    var elapsedSeconds by remember(call.id) { mutableIntStateOf(0) }

    val requiredPermissions = remember(isVideoCall) {
        if (isVideoCall) arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
        else arrayOf(Manifest.permission.RECORD_AUDIO)
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasCameraPermission = grants[Manifest.permission.CAMERA]
            ?: (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
        hasMicPermission = grants[Manifest.permission.RECORD_AUDIO]
            ?: (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }

    LaunchedEffect(call.id) {
        val missing = requiredPermissions.filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    // Real AudioManager speaker routing for voice/video calls
    DisposableEffect(context) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val previousMode = audioManager?.mode ?: AudioManager.MODE_NORMAL
        runCatching {
            audioManager?.mode = AudioManager.MODE_IN_COMMUNICATION
            applySpeakerRouting(audioManager, isSpeakerOn)
        }
        onDispose {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    audioManager?.clearCommunicationDevice()
                } else {
                    @Suppress("DEPRECATION")
                    audioManager?.isSpeakerphoneOn = false
                }
                audioManager?.mode = previousMode
            }
        }
    }

    LaunchedEffect(isSpeakerOn) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        runCatching { applySpeakerRouting(audioManager, isSpeakerOn) }
    }

    // Synced call timer + 35s auto-missed timeout for unanswered outgoing calls
    LaunchedEffect(call.status, call.answeredAt) {
        if (call.status == "ringing" && isCaller) {
            delay(35_000L)
            onCallTimeoutMissed()
        } else if (call.status == "accepted") {
            val baseMillis = call.answeredAt?.toDate()?.time ?: System.currentTimeMillis()
            while (isActive) {
                elapsedSeconds = ((System.currentTimeMillis() - baseMillis) / 1000L).toInt().coerceAtLeast(0)
                delay(1_000L)
            }
        } else if (call.status in listOf("declined", "ended", "missed")) {
            delay(1_200L)
            onAutoDismiss()
        }
    }

    // Real live microphone amplitude level (safe no-op on emulators without audio input)
    val micLevel = rememberLiveMicAmplitude(
        enabled = hasMicPermission && !isMuted && call.status == "accepted"
    )

    val formattedTime = remember(elapsedSeconds) {
        String.format(Locale.US, "%02d:%02d", elapsedSeconds / 60, elapsedSeconds % 60)
    }

    val statusText = when (call.status) {
        "ringing" -> if (isCaller) "Ringing $partnerName…" else "Connecting…"
        "accepted" -> "$formattedTime · Live"
        "declined" -> "Call declined"
        "missed" -> "No answer"
        "ended" -> "Call ended"
        else -> "Connecting…"
    }

    FriendsBookTheme(darkTheme = true) {
        val fb = LocalFriendsBook.current
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF141110),
                            Color(0xFF231812),
                            Color(0xFF0E0B0A)
                        )
                    )
                )
        ) {
            // Fullscreen main view: live local Camera2 preview when video call & camera enabled, else partner avatar stage
            if (isVideoCall && isCameraOn && hasCameraPermission) {
                CameraPreviewTextureView(
                    isFrontCamera = isFrontCamera,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.55f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.72f)
                                )
                            )
                        )
                )
            } else {
                // Voice call or camera-off stage with pulsing live mic ring
                val pulseScale = 1f + (micLevel * 0.25f)
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(136.dp)
                                .scale(pulseScale)
                                .clip(CircleShape)
                                .background(FriendsBookColors.Accent.copy(alpha = 0.18f + micLevel * 0.24f))
                        )
                        StoryAvatar(
                            avatarUrl = partnerAvatarUrl,
                            username = partnerName,
                            size = 112.dp
                        )
                    }
                    Text(
                        text = partnerName,
                        style = fb.text.headlineLg,
                        color = Color.White
                    )
                    Text(
                        text = statusText,
                        style = fb.text.titleMd,
                        color = FriendsBookColors.Accent
                    )
                    if (!hasMicPermission || (isVideoCall && !hasCameraPermission)) {
                        Button(
                            onClick = { permissionLauncher.launch(requiredPermissions) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = FriendsBookColors.Accent)
                        ) {
                            Text("Enable camera & mic", color = Color.Black)
                        }
                    }
                }
            }

            // Top status bar overlay
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                LiquidGlassContainer(
                    shape = RoundedCornerShape(20.dp),
                    forceDark = true,
                    darkAlpha = 0.76f,
                    shadowElevation = 10.dp
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (call.status == "accepted") Color(0xFF22C55E) else FriendsBookColors.Accent)
                            )
                            Text(
                                text = partnerName,
                                style = fb.text.titleMd,
                                color = Color.White
                            )
                        }
                        Text(
                            text = statusText,
                            style = fb.text.monoSm,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (partnerMuted) {
                                Text("Partner muted", style = fb.text.labelSm, color = Color(0xFFFCA5A5))
                            }
                            if (isVideoCall && !partnerCameraOn) {
                                Text("Partner cam off", style = fb.text.labelSm, color = Color.White.copy(alpha = 0.7f))
                            }
                        }
                    }
                }

                // Top-right minimize-to-chat button + optional remote participant badge
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiquidGlassContainer(
                        shape = CircleShape,
                        forceDark = true,
                        darkAlpha = 0.78f,
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onMinimize)
                            .testTag("call_minimize_chat_button")
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                contentDescription = "Minimize call and open chat",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (isVideoCall && isCameraOn && hasCameraPermission) {
                        LiquidGlassContainer(
                            shape = RoundedCornerShape(18.dp),
                            forceDark = true,
                            darkAlpha = 0.72f,
                            shadowElevation = 12.dp
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                StoryAvatar(
                                    avatarUrl = partnerAvatarUrl,
                                    username = partnerName,
                                    size = 48.dp
                                )
                                Text(
                                    text = partnerName,
                                    style = fb.text.labelSm,
                                    color = Color.White,
                                    maxLines = 1
                                )
                                Text(
                                    text = if (call.status == "accepted") "Signaling live" else "Ringing",
                                    style = fb.text.labelSm,
                                    color = FriendsBookColors.Accent
                                )
                            }
                        }
                    }
                }
            }

            // Bottom subtle honesty pill + Apple Liquid Glass call dock
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isVideoCall) "Live call signaling + local camera & mic active" else "Live call signaling + local mic & speaker active",
                    style = fb.text.labelSm,
                    color = Color.White.copy(alpha = 0.70f),
                    textAlign = TextAlign.Center
                )
                LiquidGlassContainer(
                    shape = CircleShape,
                    forceDark = true,
                    darkAlpha = 0.84f,
                    darkBorderAlpha = 0.45f,
                    shadowElevation = 24.dp,
                    modifier = Modifier
                        .widthIn(max = 380.dp)
                        .fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CallControlCircleButton(
                            icon = if (isSpeakerOn) Icons.AutoMirrored.Outlined.VolumeUp else Icons.AutoMirrored.Outlined.VolumeOff,
                            contentDescription = "Toggle speaker",
                            activeHighlight = isSpeakerOn,
                            onClick = { isSpeakerOn = !isSpeakerOn }
                        )
                        CallControlCircleButton(
                            icon = if (isMuted) Icons.Outlined.MicOff else Icons.Outlined.Mic,
                            contentDescription = "Mute microphone",
                            activeHighlight = isMuted,
                            onClick = {
                                isMuted = !isMuted
                                onToggleMedia(isMuted, isCameraOn)
                            }
                        )
                        if (isVideoCall) {
                            CallControlCircleButton(
                                icon = if (isCameraOn) Icons.Outlined.Videocam else Icons.Outlined.VideocamOff,
                                contentDescription = "Toggle camera",
                                activeHighlight = !isCameraOn,
                                onClick = {
                                    isCameraOn = !isCameraOn
                                    onToggleMedia(isMuted, isCameraOn)
                                }
                            )
                            CallControlCircleButton(
                                icon = Icons.Outlined.FlipCameraIos,
                                contentDescription = "Flip camera",
                                activeHighlight = false,
                                onClick = { isFrontCamera = !isFrontCamera }
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(width = 58.dp, height = 48.dp)
                                .shadow(10.dp, CircleShape)
                                .clip(CircleShape)
                                .background(Color(0xFFDC2626))
                                .clickable(role = Role.Button) { onEndCall(elapsedSeconds) }
                                .testTag("call_end_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CallEnd,
                                contentDescription = "End call",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Floating pill shown at the top of any screen when the user minimizes an active call
 * to keep chatting in real time.
 */
@Composable
fun MinimizedCallBanner(
    call: CallSession,
    myUid: String,
    partnerAvatarUrl: String,
    onRestore: () -> Unit,
    onEndCall: (elapsedSeconds: Int) -> Unit,
    onAutoDismiss: () -> Unit
) {
    val isCaller = call.callerId == myUid
    val partnerName = if (isCaller) call.calleeUsername else call.callerUsername
    var elapsedSeconds by remember(call.id) { mutableIntStateOf(0) }

    LaunchedEffect(call.status, call.answeredAt) {
        if (call.status == "accepted") {
            val baseMillis = call.answeredAt?.toDate()?.time ?: System.currentTimeMillis()
            while (isActive) {
                elapsedSeconds = ((System.currentTimeMillis() - baseMillis) / 1000L).toInt().coerceAtLeast(0)
                delay(1_000L)
            }
        } else if (call.status in listOf("declined", "ended", "missed")) {
            delay(800L)
            onAutoDismiss()
        }
    }

    val timerText = remember(elapsedSeconds, call.status) {
        if (call.status == "accepted") {
            String.format(Locale.US, "%02d:%02d", elapsedSeconds / 60, elapsedSeconds % 60)
        } else {
            "Ringing…"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        LiquidGlassContainer(
            shape = CircleShape,
            forceDark = true,
            darkAlpha = 0.90f,
            shadowElevation = 14.dp,
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .clip(CircleShape)
                .clickable(onClick = onRestore)
                .testTag("minimized_call_banner")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (call.status == "accepted") Color(0xFF22C55E) else FriendsBookColors.Accent)
                )
                StoryAvatar(avatarUrl = partnerAvatarUrl, username = partnerName, size = 30.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$partnerName · $timerText",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        maxLines = 1
                    )
                    Text(
                        text = "Tap to return to call",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFDC2626),
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable { onEndCall(elapsedSeconds) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.CallEnd,
                            contentDescription = "End call",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun applySpeakerRouting(audioManager: AudioManager?, speakerOn: Boolean) {
    if (audioManager == null) return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val targetType = if (speakerOn) AudioDeviceInfo.TYPE_BUILTIN_SPEAKER else AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
        val device = audioManager.availableCommunicationDevices.firstOrNull { it.type == targetType }
        if (device != null) audioManager.setCommunicationDevice(device)
    } else {
        @Suppress("DEPRECATION")
        audioManager.isSpeakerphoneOn = speakerOn
    }
}

@SuppressLint("MissingPermission")
@Composable
private fun rememberLiveMicAmplitude(enabled: Boolean): Float {
    var amplitude by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(enabled) {
        if (!enabled) {
            amplitude = 0f
            return@LaunchedEffect
        }
        withContext(Dispatchers.IO) {
            val sampleRate = 16000
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) return@withContext
            val recorder = runCatching {
                AudioRecord(
                    MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf
                )
            }.getOrNull() ?: return@withContext
            val buffer = ShortArray(minBuf)
            try {
                if (recorder.state == AudioRecord.STATE_INITIALIZED) {
                    recorder.startRecording()
                    while (isActive) {
                        val read = recorder.read(buffer, 0, buffer.size)
                        if (read > 0) {
                            var peak = 0
                            for (i in 0 until read) {
                                val v = abs(buffer[i].toInt())
                                if (v > peak) peak = v
                            }
                            val normalized = (peak / 14000f).coerceIn(0f, 1f)
                            withContext(Dispatchers.Main) { amplitude = normalized }
                        }
                        delay(80L)
                    }
                }
            } catch (_: Exception) {
                // Safe fallback when emulator has no virtual mic
            } finally {
                runCatching { recorder.stop() }
                runCatching { recorder.release() }
            }
        }
    }
    return amplitude
}

@SuppressLint("MissingPermission")
@Composable
private fun CameraPreviewTextureView(
    isFrontCamera: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var textureRef by remember { mutableStateOf<TextureView?>(null) }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            TextureView(ctx).also { textureRef = it }
        },
        update = { tv -> textureRef = tv }
    )

    DisposableEffect(textureRef, isFrontCamera) {
        val tv = textureRef ?: return@DisposableEffect onDispose {}
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            ?: return@DisposableEffect onDispose {}

        val thread = HandlerThread("FriendsBookCameraThread").apply { start() }
        val handler = Handler(thread.looper)
        var cameraDevice: CameraDevice? = null
        var captureSession: CameraCaptureSession? = null

        fun closeCamera() {
            runCatching { captureSession?.close() }
            runCatching { cameraDevice?.close() }
            captureSession = null
            cameraDevice = null
        }

        fun openCamera(surfaceTexture: SurfaceTexture) {
            try {
                val targetFacing = if (isFrontCamera) {
                    CameraCharacteristics.LENS_FACING_FRONT
                } else {
                    CameraCharacteristics.LENS_FACING_BACK
                }
                val cameraId = manager.cameraIdList.firstOrNull { id ->
                    manager.getCameraCharacteristics(id)
                        .get(CameraCharacteristics.LENS_FACING) == targetFacing
                } ?: manager.cameraIdList.firstOrNull() ?: return

                manager.openCamera(
                    cameraId,
                    object : CameraDevice.StateCallback() {
                        override fun onOpened(device: CameraDevice) {
                            cameraDevice = device
                            try {
                                surfaceTexture.setDefaultBufferSize(1280, 720)
                                val previewSurface = AndroidSurface(surfaceTexture)
                                val req = device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                                    addTarget(previewSurface)
                                    set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
                                }
                                @Suppress("DEPRECATION")
                                device.createCaptureSession(
                                    listOf(previewSurface),
                                    object : CameraCaptureSession.StateCallback() {
                                        override fun onConfigured(session: CameraCaptureSession) {
                                            captureSession = session
                                            runCatching {
                                                session.setRepeatingRequest(req.build(), null, handler)
                                            }
                                        }

                                        override fun onConfigureFailed(session: CameraCaptureSession) = Unit
                                    },
                                    handler
                                )
                            } catch (_: Exception) {
                                closeCamera()
                            }
                        }

                        override fun onDisconnected(device: CameraDevice) = closeCamera()
                        override fun onError(device: CameraDevice, error: Int) = closeCamera()
                    },
                    handler
                )
            } catch (_: Exception) {
                closeCamera()
            }
        }

        val listener = object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                openCamera(surface)
            }

            override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) = Unit
            override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                closeCamera()
                return true
            }

            override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
        }
        tv.surfaceTextureListener = listener
        if (tv.isAvailable) {
            tv.surfaceTexture?.let(::openCamera)
        }

        onDispose {
            closeCamera()
            thread.quitSafely()
        }
    }
}

// --- Existing preview/catalog composables kept intact for LiquidGlassScreensHost ---

@Composable
fun AdaptiveVideoCallScreen(
    isTablet: Boolean,
    callerHandle: String,
    remoteVideoModel: Any? = null,
    selfPreviewModel: Any? = null,
    onSwitchLayout: () -> Unit = {},
    onOpenChat: () -> Unit = {},
    onFlipCamera: () -> Unit = {},
    onEndCall: () -> Unit = {}
) {
    val resolvedRemote: Any = remoteVideoModel
        ?: BuiltInMedia.resolveDrawable(BuiltInMedia.KEY_AUTH_HERO)
        ?: ""
    val resolvedSelf: Any = selfPreviewModel
        ?: BuiltInMedia.resolveDrawable(BuiltInMedia.KEY_COASTAL)
        ?: ""
    if (isTablet) {
        VideoCallTabletScreen(
            callerHandle = callerHandle,
            remoteVideoModel = resolvedRemote,
            selfPreviewModel = resolvedSelf,
            onSwitchLayout = onSwitchLayout,
            onOpenChat = onOpenChat,
            onEndCall = onEndCall
        )
    } else {
        VideoCallMobileScreen(
            callerHandle = callerHandle,
            remoteVideoModel = resolvedRemote,
            selfPreviewModel = resolvedSelf,
            onFlipCamera = onFlipCamera,
            onEndCall = onEndCall
        )
    }
}

@Composable
fun VideoCallTabletScreen(
    callerHandle: String,
    remoteVideoModel: Any = BuiltInMedia.resolveDrawable(BuiltInMedia.KEY_AUTH_HERO) ?: "",
    selfPreviewModel: Any = BuiltInMedia.resolveDrawable(BuiltInMedia.KEY_COASTAL) ?: "",
    initialElapsedSeconds: Int = 0,
    onSwitchLayout: () -> Unit = {},
    onOpenChat: () -> Unit = {},
    onEndCall: () -> Unit = {}
) {
    FriendsBookTheme(darkTheme = true) {
        val fb = LocalFriendsBook.current
        val hazeState = remember { HazeState() }
        var elapsedSeconds by remember { mutableIntStateOf(initialElapsedSeconds) }
        var isSpeakerOn by remember { mutableStateOf(true) }
        var isMuted by remember { mutableStateOf(false) }
        var isCameraOn by remember { mutableStateOf(true) }
        var isBlurOn by remember { mutableStateOf(true) }

        LaunchedEffect(Unit) {
            while (true) {
                delay(1_000L)
                elapsedSeconds++
            }
        }
        val formattedTime = remember(elapsedSeconds) {
            String.format(Locale.US, "%02d:%02d", elapsedSeconds / 60, elapsedSeconds % 60)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(FriendsBookColors.DarkSurfaceContainerLowest)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(FriendsBookSpacing.GutterXl),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 896.dp)
                    .fillMaxSize()
                    .shadow(24.dp, FriendsBookRadius.Xl, clip = false)
                    .clip(FriendsBookRadius.Xl)
                    .background(FriendsBookColors.DarkSurfaceContainer)
                    .border(
                        BorderStroke(1.dp, FriendsBookColors.DarkOutlineVariant.copy(alpha = 0.40f)),
                        FriendsBookRadius.Xl
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .hazeSource(state = hazeState)
                ) {
                    AsyncImage(
                        model = remoteVideoModel,
                        contentDescription = "$callerHandle on video call",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        FriendsBookColors.DarkSurfaceContainerLowest.copy(alpha = 0.70f),
                                        Color.Transparent,
                                        FriendsBookColors.DarkSurfaceContainerLowest.copy(alpha = 0.80f)
                                    )
                                )
                            )
                    )
                }

                LiquidGlassContainer(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 20.dp, start = 20.dp),
                    shape = CircleShape,
                    hazeState = hazeState,
                    blurRadius = 32.dp,
                    darkAlpha = 0.80f,
                    darkBorderAlpha = 0.40f,
                    shadowElevation = 12.dp,
                    forceDark = true
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = FriendsBookSpacing.GutterLg,
                            vertical = FriendsBookSpacing.GutterSm
                        ),
                        horizontalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterMd),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(FriendsBookColors.Accent)
                        )
                        Text(text = callerHandle, style = fb.text.titleMd, color = FriendsBookColors.DarkOnSurface)
                        Text(text = "$formattedTime · HD", style = fb.text.monoSm, color = FriendsBookColors.DarkOnSurfaceVariant)
                    }
                }

                LiquidGlassContainer(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 20.dp, end = 20.dp)
                        .size(48.dp)
                        .clickable(role = Role.Button, onClick = onSwitchLayout),
                    shape = CircleShape,
                    hazeState = hazeState,
                    blurRadius = 32.dp,
                    darkAlpha = 0.80f,
                    darkBorderAlpha = 0.40f,
                    shadowElevation = 12.dp,
                    forceDark = true
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PictureInPictureAlt,
                        contentDescription = "Switch layout",
                        tint = FriendsBookColors.DarkOnSurface,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(18.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(bottom = 96.dp, end = 20.dp)
                        .size(width = 144.dp, height = 192.dp)
                        .shadow(24.dp, FriendsBookRadius.Lg, clip = false)
                        .clip(FriendsBookRadius.Lg)
                        .background(FriendsBookColors.DarkSurfaceContainerHigh)
                        .border(
                            BorderStroke(1.dp, FriendsBookColors.DarkOutlineVariant.copy(alpha = 0.60f)),
                            FriendsBookRadius.Lg
                        )
                ) {
                    if (isCameraOn) {
                        AsyncImage(
                            model = selfPreviewModel,
                            contentDescription = "Your camera preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.VideocamOff,
                            contentDescription = "Camera off",
                            tint = FriendsBookColors.DarkOnSurfaceVariant,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(28.dp)
                        )
                    }
                }

                LiquidGlassContainer(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 20.dp),
                    shape = CircleShape,
                    hazeState = hazeState,
                    blurRadius = 32.dp,
                    darkAlpha = 0.80f,
                    darkBorderAlpha = 0.45f,
                    shadowElevation = 24.dp,
                    forceDark = true
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = FriendsBookSpacing.GutterLg,
                            vertical = FriendsBookSpacing.GutterMd
                        ),
                        horizontalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterMd),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CallControlCircleButton(
                            icon = if (isSpeakerOn) Icons.AutoMirrored.Outlined.VolumeUp else Icons.AutoMirrored.Outlined.VolumeOff,
                            contentDescription = "Toggle speaker",
                            activeHighlight = !isSpeakerOn,
                            onClick = { isSpeakerOn = !isSpeakerOn }
                        )
                        CallControlCircleButton(
                            icon = if (isMuted) Icons.Outlined.MicOff else Icons.Outlined.Mic,
                            contentDescription = "Mute microphone",
                            activeHighlight = isMuted,
                            onClick = { isMuted = !isMuted }
                        )
                        CallControlCircleButton(
                            icon = if (isCameraOn) Icons.Outlined.Videocam else Icons.Outlined.VideocamOff,
                            contentDescription = "Toggle camera",
                            activeHighlight = !isCameraOn,
                            onClick = { isCameraOn = !isCameraOn }
                        )
                        CallControlCircleButton(
                            icon = if (isBlurOn) Icons.Outlined.BlurOn else Icons.Outlined.BlurOff,
                            contentDescription = "Background blur effects",
                            activeHighlight = isBlurOn,
                            onClick = { isBlurOn = !isBlurOn }
                        )
                        CallControlCircleButton(
                            icon = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = "Open in-call chat",
                            activeHighlight = false,
                            onClick = onOpenChat
                        )
                        Surface(
                            modifier = Modifier
                                .height(48.dp)
                                .shadow(10.dp, CircleShape)
                                .clip(CircleShape)
                                .clickable(role = Role.Button, onClick = onEndCall)
                                .testTag("call_end_button"),
                            shape = CircleShape,
                            color = FriendsBookColors.DarkError
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = FriendsBookSpacing.GutterXl),
                                horizontalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterXs),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CallEnd,
                                    contentDescription = "End call",
                                    tint = FriendsBookColors.DarkOnError,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(text = "End", style = fb.text.labelLg, color = FriendsBookColors.DarkOnError)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VideoCallMobileScreen(
    callerHandle: String,
    remoteVideoModel: Any = BuiltInMedia.resolveDrawable(BuiltInMedia.KEY_AUTH_HERO) ?: "",
    selfPreviewModel: Any = BuiltInMedia.resolveDrawable(BuiltInMedia.KEY_COASTAL) ?: "",
    initialElapsedSeconds: Int = 0,
    onFlipCamera: () -> Unit = {},
    onEndCall: () -> Unit = {}
) {
    FriendsBookTheme(darkTheme = true) {
        val fb = LocalFriendsBook.current
        val hazeState = remember { HazeState() }
        var elapsedSeconds by remember { mutableIntStateOf(initialElapsedSeconds) }
        var isSpeakerOn by remember { mutableStateOf(true) }
        var isMuted by remember { mutableStateOf(false) }
        var isCameraOn by remember { mutableStateOf(true) }

        LaunchedEffect(Unit) {
            while (true) {
                delay(1_000L)
                elapsedSeconds++
            }
        }
        val formattedTime = remember(elapsedSeconds) {
            String.format(Locale.US, "%02d:%02d", elapsedSeconds / 60, elapsedSeconds % 60)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(FriendsBookColors.DarkSurfaceContainerLowest)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = hazeState)
            ) {
                AsyncImage(
                    model = remoteVideoModel,
                    contentDescription = "$callerHandle on video call",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    FriendsBookColors.DarkSurfaceContainerLowest.copy(alpha = 0.75f),
                                    Color.Transparent,
                                    FriendsBookColors.DarkSurfaceContainerLowest.copy(alpha = 0.85f)
                                )
                            )
                        )
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(FriendsBookSpacing.PageMargin),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                LiquidGlassContainer(
                    shape = FriendsBookRadius.Lg,
                    hazeState = hazeState,
                    blurRadius = 32.dp,
                    darkAlpha = 0.75f,
                    darkBorderAlpha = 0.40f,
                    shadowElevation = 12.dp,
                    forceDark = true
                ) {
                    Column(
                        modifier = Modifier.padding(
                            horizontal = FriendsBookSpacing.GutterLg,
                            vertical = FriendsBookSpacing.GutterSm
                        ),
                        verticalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterXs)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(FriendsBookSpacing.GutterXs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(FriendsBookColors.Accent)
                            )
                            Text(text = callerHandle, style = fb.text.titleMd, color = FriendsBookColors.DarkOnSurface)
                        }
                        Text(text = "$formattedTime · HD Encrypted", style = fb.text.monoSm, color = FriendsBookColors.DarkOnSurfaceVariant)
                    }
                }

                Box(
                    modifier = Modifier
                        .size(width = 96.dp, height = 144.dp)
                        .shadow(24.dp, FriendsBookRadius.Md, clip = false)
                        .clip(FriendsBookRadius.Md)
                        .background(FriendsBookColors.DarkSurfaceContainer)
                        .border(
                            BorderStroke(1.dp, FriendsBookColors.DarkOutlineVariant.copy(alpha = 0.60f)),
                            FriendsBookRadius.Md
                        )
                ) {
                    if (isCameraOn) {
                        AsyncImage(
                            model = selfPreviewModel,
                            contentDescription = "Your camera preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.VideocamOff,
                            contentDescription = "Camera off",
                            tint = FriendsBookColors.DarkOnSurfaceVariant,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(24.dp)
                        )
                    }
                }
            }

            LiquidGlassContainer(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp, start = 16.dp, end = 16.dp)
                    .widthIn(max = 358.dp)
                    .fillMaxWidth(),
                shape = CircleShape,
                hazeState = hazeState,
                blurRadius = 32.dp,
                darkAlpha = 0.80f,
                darkBorderAlpha = 0.45f,
                shadowElevation = 24.dp,
                forceDark = true
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(FriendsBookSpacing.GutterMd),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CallControlCircleButton(
                        icon = if (isSpeakerOn) Icons.AutoMirrored.Outlined.VolumeUp else Icons.AutoMirrored.Outlined.VolumeOff,
                        contentDescription = "Toggle speaker",
                        activeHighlight = !isSpeakerOn,
                        onClick = { isSpeakerOn = !isSpeakerOn }
                    )
                    CallControlCircleButton(
                        icon = if (isMuted) Icons.Outlined.MicOff else Icons.Outlined.Mic,
                        contentDescription = "Mute microphone",
                        activeHighlight = isMuted,
                        onClick = { isMuted = !isMuted }
                    )
                    CallControlCircleButton(
                        icon = if (isCameraOn) Icons.Outlined.Videocam else Icons.Outlined.VideocamOff,
                        contentDescription = "Toggle camera",
                        activeHighlight = !isCameraOn,
                        onClick = { isCameraOn = !isCameraOn }
                    )
                    CallControlCircleButton(
                        icon = Icons.Outlined.FlipCameraIos,
                        contentDescription = "Flip camera",
                        activeHighlight = false,
                        onClick = onFlipCamera
                    )
                    Box(
                        modifier = Modifier
                            .size(width = 56.dp, height = 48.dp)
                            .shadow(10.dp, CircleShape)
                            .clip(CircleShape)
                            .background(FriendsBookColors.DarkError)
                            .clickable(role = Role.Button, onClick = onEndCall)
                            .testTag("call_end_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CallEnd,
                            contentDescription = "End call",
                            tint = FriendsBookColors.DarkOnError,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun CallControlCircleButton(
    icon: ImageVector,
    contentDescription: String,
    activeHighlight: Boolean,
    onClick: () -> Unit
) {
    val containerColor = if (activeHighlight) {
        FriendsBookColors.DarkPrimary.copy(alpha = 0.22f)
    } else {
        FriendsBookColors.DarkSurfaceContainerHighest.copy(alpha = 0.80f)
    }
    val iconTint = if (activeHighlight) {
        FriendsBookColors.DarkPrimary
    } else {
        FriendsBookColors.DarkOnSurface
    }
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(containerColor)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
    }
}
