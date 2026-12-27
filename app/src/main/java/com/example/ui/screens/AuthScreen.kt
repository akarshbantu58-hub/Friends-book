package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.FriendsAccountRegistrationResult
import com.example.data.FriendsBookRepository
import com.example.data.createFriendsAccount
import com.example.data.sendFriendsPasswordReset
import com.example.data.signInToFriendsAccount
import com.example.ui.components.DeveloperCreditBadge
import com.example.ui.components.FriendsBookWordmark
import com.example.ui.components.LiquidGlassContainer
import com.example.ui.theme.FriendsBookColors
import com.example.ui.theme.StoryAmber
import com.example.ui.theme.StoryCoral
import com.example.ui.theme.StoryMagenta
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Job
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun AuthScreen(
    onAuthSuccess: (FirebaseUser) -> Unit,
    onRegistered: ((FriendsAccountRegistrationResult) -> Unit)? = null,
    onSkipSignIn: (() -> Unit)? = null
) {
    val context = LocalContext.current.applicationContext
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val firestore = remember(context) { FriendsBookRepository.getFirestore(context) }

    var isCreateAccount by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    val authInFlight = remember { AtomicBoolean(false) }
    val resetInFlight = remember { AtomicBoolean(false) }

    val submitAuth: () -> Unit = {
        if (!isLoading) {
            focusManager.clearFocus()
            errorMessage = null
            infoMessage = null
            isLoading = true
            val job: Job? = if (isCreateAccount) {
                createFriendsAccount(
                    email = email,
                    password = password,
                    username = username,
                    scope = scope,
                    onSuccess = { result ->
                        isLoading = false
                        if (onRegistered != null) {
                            onRegistered(result)
                        } else {
                            onAuthSuccess(result.user)
                        }
                    },
                    onError = {
                        isLoading = false
                        errorMessage = it
                    },
                    inFlightGuard = authInFlight,
                    confirmPassword = confirmPassword,
                    firestore = firestore
                )
            } else {
                signInToFriendsAccount(
                    email = email,
                    password = password,
                    scope = scope,
                    onSuccess = { user ->
                        isLoading = false
                        onAuthSuccess(user)
                    },
                    onError = {
                        isLoading = false
                        errorMessage = it
                    },
                    inFlightGuard = authInFlight
                )
            }
            if (job == null && !authInFlight.get()) isLoading = false
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            FriendsBookColors.Accent.copy(alpha = 0.09f),
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.65f)
                        )
                    )
                )
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .align(Alignment.Center)
                    .imePadding()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 20.dp)
                    .padding(bottom = 44.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .size(width = 52.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(StoryAmber, StoryCoral, StoryMagenta)))
                )
                Spacer(Modifier.height(12.dp))
                FriendsBookWordmark(fontSize = 46f)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Moments, shared in warm light.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))

                val heroRes = R.drawable.img_auth_hero_1798127335645
                val previewPainter = if (LocalInspectionMode.current) painterResource(heroRes) else null
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    AsyncImage(
                        model = heroRes,
                        contentDescription = "Friends sharing moments",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.58f))))
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.PhotoCamera, contentDescription = null, tint = FriendsBookColors.Accent, modifier = Modifier.size(16.dp))
                            Text("Moments • Stories • Reels • Direct", style = MaterialTheme.typography.labelMedium, color = Color.White)
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    HighlightPill(Icons.Outlined.PhotoCamera, "Feed & Reels")
                    HighlightPill(Icons.Outlined.AutoAwesome, "AI Captions")
                    HighlightPill(Icons.Outlined.Lock, "Private Controls")
                }

                Spacer(Modifier.height(20.dp))

                LiquidGlassContainer(
                    shape = RoundedCornerShape(28.dp),
                    lightAlpha = 0.86f,
                    darkAlpha = 0.86f,
                    shadowElevation = 10.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (isCreateAccount) "Create your Friends Account" else "Welcome back",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (isCreateAccount) {
                                "Start with your email, password, and a unique username."
                            } else {
                                "Log in with your Friends Account email and password."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 5.dp, bottom = 16.dp)
                        )

                AnimatedVisibility(visible = isCreateAccount) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = username,
                            onValueChange = {
                                username = it.lowercase()
                                errorMessage = null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("friends_username_field"),
                            label = { Text("Choose a username") },
                            placeholder = { Text("yourname") },
                            leadingIcon = { Text("@", fontWeight = FontWeight.SemiBold) },
                            supportingText = { Text("3–30 characters: lowercase letters, numbers, . or _") },
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.None,
                                autoCorrectEnabled = false,
                                keyboardType = KeyboardType.Ascii,
                                imeAction = ImeAction.Next
                            ),
                            shape = RoundedCornerShape(16.dp),
                            singleLine = true,
                            enabled = !isLoading
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        errorMessage = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("friends_email_field"),
                    label = { Text("Email address") },
                    placeholder = { Text("you@example.com") },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    ),
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true,
                    enabled = !isLoading
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        errorMessage = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("friends_password_field"),
                    label = { Text("Password") },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Password,
                        imeAction = if (isCreateAccount) ImeAction.Next else ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { if (!isCreateAccount) submitAuth() }
                    ),
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (passwordVisible) "Hide password" else "Show password"
                            )
                        }
                    },
                    supportingText = if (isCreateAccount) {
                        { Text("At least 6 characters") }
                    } else null,
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true,
                    enabled = !isLoading
                )

                AnimatedVisibility(visible = isCreateAccount) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = {
                                confirmPassword = it
                                errorMessage = null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("friends_confirm_password_field"),
                            label = { Text("Confirm password") },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.None,
                                autoCorrectEnabled = false,
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { submitAuth() }),
                            shape = RoundedCornerShape(16.dp),
                            singleLine = true,
                            enabled = !isLoading
                        )
                    }
                }

                if (!isCreateAccount) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(
                            enabled = !isLoading,
                            onClick = {
                                errorMessage = null
                                infoMessage = null
                                isLoading = true
                                val job = sendFriendsPasswordReset(
                                    email = email,
                                    scope = scope,
                                    onSuccess = {
                                        isLoading = false
                                        infoMessage = "Password reset email sent. Check your inbox."
                                    },
                                    onError = {
                                        isLoading = false
                                        errorMessage = it
                                    },
                                    inFlightGuard = resetInFlight
                                )
                                if (job == null) isLoading = false
                            },
                            modifier = Modifier.testTag("friends_forgot_password_button")
                        ) { Text("Forgot password?") }
                    }
                } else {
                    Text(
                        text = "We'll check username availability and send a verification email to your inbox.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    )
                }

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("friends_auth_error")
                    ) {
                        Text(
                            errorMessage.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                if (!infoMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("friends_auth_info")
                    ) {
                        Text(
                            infoMessage.orEmpty(),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = submitAuth,
                    enabled = !isLoading,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("friends_auth_submit")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(if (isCreateAccount) "Creating account..." else "Logging in...")
                    } else {
                        Text(if (isCreateAccount) "Create Friends Account" else "Log in", fontWeight = FontWeight.SemiBold)
                    }
                }

                TextButton(
                    enabled = !isLoading,
                    onClick = {
                        isCreateAccount = !isCreateAccount
                        confirmPassword = ""
                        errorMessage = null
                        infoMessage = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("friends_auth_switch")
                ) {
                    Text(if (isCreateAccount) "Already have an account? Log in" else "New to Friends? Create an account")
                }

                if (onSkipSignIn != null) {
                    TextButton(
                        onClick = onSkipSignIn,
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("skip_sign_in_button")
                    ) { Text("Continue as Guest", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }

                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Protected by Firebase Authentication. A verification email is sent when you create an account.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                    }
                }
            }

            DeveloperCreditBadge(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
private fun HighlightPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String
) {
    LiquidGlassContainer(
        shape = CircleShape,
        lightAlpha = 0.78f,
        darkAlpha = 0.78f,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
        }
    }
}
