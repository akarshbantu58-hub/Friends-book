package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.BlurOff
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.CallEnd
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FlipCameraIos
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.VideocamOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.BuiltInMedia
import com.example.ui.components.LiquidGlassContainer
import com.example.ui.theme.FriendsBookColors
import com.example.ui.theme.FriendsBookRadius
import com.example.ui.theme.FriendsBookSpacing
import com.example.ui.theme.FriendsBookTheme
import com.example.ui.theme.LocalFriendsBook
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay
import java.util.Locale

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

                // Top-Left Call Info Glass Pill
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
                        Text(
                            text = callerHandle,
                            style = fb.text.titleMd,
                            color = FriendsBookColors.DarkOnSurface
                        )
                        Text(
                            text = "$formattedTime · HD",
                            style = fb.text.monoSm,
                            color = FriendsBookColors.DarkOnSurfaceVariant
                        )
                    }
                }

                // Top-Right Switch Layout Button (48.dp minimum touch target)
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

                // Floating PiP Self-View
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

                // Centered Floating Liquid Glass Call Dock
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
                                Text(
                                    text = "End",
                                    style = fb.text.labelLg,
                                    color = FriendsBookColors.DarkOnError
                                )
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
                            Text(
                                text = callerHandle,
                                style = fb.text.titleMd,
                                color = FriendsBookColors.DarkOnSurface
                            )
                        }
                        Text(
                            text = "$formattedTime · HD Encrypted",
                            style = fb.text.monoSm,
                            color = FriendsBookColors.DarkOnSurfaceVariant
                        )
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
