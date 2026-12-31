package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.FriendsBookInterests

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InterestsPickerDialog(
    initialInterests: List<String>,
    initialLanguage: String = "en",
    onDismiss: () -> Unit,
    onSave: (interests: List<String>, language: String) -> Unit
) {
    val selected = remember(initialInterests) {
        mutableStateListOf<String>().apply { addAll(initialInterests) }
    }
    var language by remember(initialLanguage) { mutableStateOf(initialLanguage.ifBlank { "en" }) }
    val colors = MaterialTheme.colorScheme

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Personalize your feed",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Pick topics you enjoy so FriendsBook Reels and Suggested People match your tastes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FriendsBookInterests.catalog.forEach { topic ->
                        val active = topic in selected
                        Surface(
                            shape = CircleShape,
                            color = if (active) colors.primary else colors.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                if (active) colors.primary else colors.outlineVariant.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    if (active) selected.remove(topic)
                                    else if (selected.size < 12) selected.add(topic)
                                }
                                .testTag("interest_chip_${topic.lowercase()}")
                        ) {
                            Text(
                                text = topic,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) colors.onPrimary else colors.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text("Preferred language", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("en" to "English", "hi" to "Hindi", "es" to "Spanish").forEach { (code, label) ->
                        val active = language == code
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) colors.primary.copy(alpha = 0.16f) else colors.surfaceContainerHigh,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { language = code }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) colors.primary else colors.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Skip") }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selected.toList(), language) },
                shape = CircleShape,
                modifier = Modifier.testTag("interests_save_button")
            ) {
                Text("Save (${selected.size})")
            }
        }
    )
}
