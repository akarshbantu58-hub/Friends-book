package com.example.ui.components

import android.text.format.DateUtils
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.BuiltInMedia
import com.example.data.MediaCodecUtil
import com.example.ui.theme.CloseFriendsGreen
import com.example.ui.theme.FriendsBookColors
import com.example.ui.theme.FriendsBookMotion
import com.example.ui.theme.LocalFriendsBook
import com.example.ui.theme.ManropeFontFamily
import com.example.ui.theme.StoryAmber
import com.example.ui.theme.StoryCoral
import com.example.ui.theme.StoryMagenta
import com.example.ui.theme.StoryPlum
import com.example.ui.theme.StorySeenDark
import com.example.ui.theme.StorySeenLight
import com.google.firebase.Timestamp
import java.util.Locale

@Composable
fun FriendsBookWordmark(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onBackground,
    fontSize: Float = 24f
) {
    Text(
        text = "FriendsBook",
        fontFamily = ManropeFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = fontSize.sp,
        letterSpacing = (-0.5).sp,
        color = color,
        maxLines = 1,
        modifier = modifier
    )
}

@Composable
fun HairlineDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)
    )
}

@Composable
fun VerifiedBadge(modifier: Modifier = Modifier, size: Dp = 15.dp) {
    Icon(
        imageVector = Icons.Filled.Verified,
        contentDescription = "Verified account",
        tint = FriendsBookColors.Accent,
        modifier = modifier.size(size)
    )
}

@Composable
fun StoryAvatar(
    avatarUrl: String,
    username: String,
    size: Dp,
    hasUnseenStory: Boolean = false,
    isSeen: Boolean = false,
    isCloseFriends: Boolean = false,
    modifier: Modifier = Modifier
) {
    val ringBrush = when {
        isCloseFriends -> Brush.linearGradient(listOf(CloseFriendsGreen, CloseFriendsGreen))
        hasUnseenStory && !isSeen -> Brush.linearGradient(
            listOf(StoryAmber, StoryCoral, StoryMagenta, StoryPlum)
        )
        isSeen -> {
            val muted = if (isDarkSurface()) StorySeenDark else StorySeenLight
            Brush.linearGradient(listOf(muted, muted))
        }
        else -> null
    }

    val ringStroke = if (hasUnseenStory || isSeen || isCloseFriends) 2.5.dp else 0.dp
    val innerGap = if (ringBrush != null) 3.dp else 0.dp

    Box(
        modifier = modifier
            .size(size + (ringStroke + innerGap) * 2)
            .then(
                if (ringBrush != null) {
                    Modifier
                        .border(width = ringStroke, brush = ringBrush, shape = CircleShape)
                        .padding(ringStroke + innerGap)
                } else {
                    Modifier
                }
            )
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        val drawableRes = BuiltInMedia.resolveDrawable(avatarUrl)
        val dataBitmap = remember(avatarUrl) {
            if (MediaCodecUtil.isDataImageUrl(avatarUrl)) MediaCodecUtil.decodeDataUrlToBitmap(avatarUrl) else null
        }
        if (dataBitmap != null) {
            Image(
                bitmap = dataBitmap.asImageBitmap(),
                contentDescription = "$username profile photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (avatarUrl.isNotBlank() && !MediaCodecUtil.isDataImageUrl(avatarUrl)) {
            val previewPainter = if (LocalInspectionMode.current && drawableRes != null) {
                painterResource(drawableRes)
            } else {
                null
            }
            AsyncImage(
                model = drawableRes ?: avatarUrl,
                contentDescription = "$username profile photo",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val initials = username.trim().take(2).uppercase().ifBlank { "FB" }
            Text(
                text = initials,
                style = LocalFriendsBook.current.text.titleMd.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = (size.value * 0.34f).sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Clip
            )
        }
    }
}

@Composable
fun MediaImage(
    mediaKeyOrUrl: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    filterName: String = "Original",
    contentScale: ContentScale = ContentScale.Crop
) {
    val drawableRes = BuiltInMedia.resolveDrawable(mediaKeyOrUrl)
    val dataBitmap = remember(mediaKeyOrUrl) {
        if (MediaCodecUtil.isDataImageUrl(mediaKeyOrUrl)) MediaCodecUtil.decodeDataUrlToBitmap(mediaKeyOrUrl) else null
    }
    val previewPainter = if (LocalInspectionMode.current && drawableRes != null) {
        painterResource(drawableRes)
    } else {
        null
    }
    val colorFilter = PhotoFilters.colorFilterFor(filterName)

    if (dataBitmap != null) {
        Image(
            bitmap = dataBitmap.asImageBitmap(),
            contentDescription = contentDescription,
            colorFilter = colorFilter,
            contentScale = contentScale,
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)
        )
    } else {
        val model: Any = drawableRes ?: mediaKeyOrUrl.ifBlank {
            BuiltInMedia.resolveDrawable(BuiltInMedia.KEY_COASTAL) ?: ""
        }
        AsyncImage(
            model = model,
            contentDescription = contentDescription,
            placeholder = previewPainter,
            error = previewPainter,
            colorFilter = colorFilter,
            contentScale = contentScale,
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)
        )
    }
}

@Composable
fun DoubleTapHeartOverlay(visible: Boolean, modifier: Modifier = Modifier) {
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.4f,
        animationSpec = tween(
            durationMillis = FriendsBookMotion.LikeBurstMs,
            easing = FriendsBookMotion.LikeBurstEasing
        ),
        label = "doubleTapHeartScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (visible) 0.94f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "doubleTapHeartAlpha"
    )
    if (alpha > 0.01f) {
        Icon(
            imageVector = Icons.Filled.Favorite,
            contentDescription = null,
            tint = FriendsBookColors.Accent,
            modifier = modifier
                .size(96.dp)
                .scale(scale)
                .alpha(alpha)
        )
    }
}

object PhotoFilters {
    val all = listOf("Original", "Clarendon", "Warm", "Mono", "Fade", "Noir")

    fun colorFilterFor(name: String): ColorFilter? = when (name) {
        "Clarendon" -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.28f) })
        "Warm" -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    1.12f, 0f, 0f, 0f, 10f,
                    0f, 1.02f, 0f, 0f, 4f,
                    0f, 0f, 0.88f, 0f, -6f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        "Mono" -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
        "Fade" -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    0.92f, 0f, 0f, 0f, 18f,
                    0f, 0.92f, 0f, 0f, 18f,
                    0f, 0f, 0.95f, 0f, 22f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        "Noir" -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    1.2f, 0.05f, 0.05f, 0f, -15f,
                    0.05f, 1.2f, 0.05f, 0f, -15f,
                    0.05f, 0.05f, 1.2f, 0f, -15f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        else -> null
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val fb = LocalFriendsBook.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.size(68.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = fb.text.headlineMd,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = fb.text.bodyMd,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onAction,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.height(48.dp)
            ) {
                Text(actionLabel, style = fb.text.labelLg)
            }
        }
        if (secondaryActionLabel != null && onSecondaryAction != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = secondaryActionLabel,
                style = fb.text.labelLg,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onSecondaryAction)
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            )
        }
    }
}

fun formatRelativeTime(timestamp: Timestamp?): String {
    val millis = timestamp?.toDate()?.time ?: return "Just now"
    val now = System.currentTimeMillis()
    if (now - millis < 60_000L) return "Just now"
    return DateUtils.getRelativeTimeSpanString(
        millis,
        now,
        DateUtils.MINUTE_IN_MILLIS,
        DateUtils.FORMAT_ABBREV_RELATIVE
    ).toString()
}

fun formatCompactCount(count: Long): String = when {
    count >= 1_000_000L -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
    count >= 1_000L -> String.format(Locale.US, "%.1fK", count / 1_000.0)
    else -> count.toString()
}
