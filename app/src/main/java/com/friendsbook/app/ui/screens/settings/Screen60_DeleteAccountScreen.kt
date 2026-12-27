package com.friendsbook.app.ui.screens.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.friendsbook.app.ui.components.LiquidGlassButton
import com.friendsbook.app.ui.components.LiquidGlassCard
import com.friendsbook.app.ui.components.LiquidGlassTopBar
import com.friendsbook.app.ui.theme.LocalLiquidGlassColors

/**
 * Screen 60: DeleteAccountScreen
 * Route: delete_account
 * Supports both Mobile (Compact) and Tablet (Medium/Expanded) Liquid Glass layouts.
 * Bind your existing ViewModel StateFlow and Firebase repository callbacks here.
 */
@Composable
fun DeleteAccountScreen(
    isTablet: Boolean,
    onBack: () -> Unit = {},
    onPrimaryAction: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val g = LocalLiquidGlassColors.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
    ) {
        LiquidGlassTopBar(
            title = "Delete Account",
            onBack = if ("60" == "01" || "60" == "09") null else onBack
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = if (isTablet) Alignment.TopCenter else Alignment.TopStart
        ) {
            if (isTablet) {
                // Tablet Adaptive Two-Pane Liquid Glass Layout
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1040.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    LiquidGlassCard(
                        modifier = Modifier.weight(0.95f),
                        shape = RoundedCornerShape(30.dp),
                        contentPadding = PaddingValues(22.dp)
                    ) {
                        Text("Delete Account", color = g.onGlassPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text("Permanent account deletion with reason picker, password re-auth, and confirmation.", color = g.onGlassSecondary, fontSize = 15.sp, lineHeight = 22.sp)
                        Spacer(Modifier.height(20.dp))
                        LiquidGlassButton(
                            text = if ("60" == "60") "Confirm Delete Account" else "Continue",
                            isPrimary = "60" != "60",
                            isDestructive = "60" == "60",
                            onClick = onPrimaryAction,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    LiquidGlassCard(
                        modifier = Modifier.weight(1.05f),
                        shape = RoundedCornerShape(30.dp),
                        contentPadding = PaddingValues(22.dp)
                    ) {
                        Text("Tablet Detail Panel", color = g.onGlassPrimary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Connect live Firestore state, Media3 player, or secondary actions here for wide-screen devices.",
                            color = g.onGlassSecondary,
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        )
                    }
                }
            } else {
                // Mobile Compact Liquid Glass Layout
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(28.dp),
                        contentPadding = PaddingValues(20.dp)
                    ) {
                        Text("Delete Account", color = g.onGlassPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text("Permanent account deletion with reason picker, password re-auth, and confirmation.", color = g.onGlassSecondary, fontSize = 14.sp, lineHeight = 20.sp)
                        Spacer(Modifier.height(18.dp))
                        LiquidGlassButton(
                            text = if ("60" == "60") "Confirm Delete Account" else "Continue",
                            isPrimary = "60" != "60",
                            isDestructive = "60" == "60",
                            onClick = onPrimaryAction,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
