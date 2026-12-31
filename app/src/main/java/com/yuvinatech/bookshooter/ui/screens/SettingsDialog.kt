package com.yuvinatech.bookshooter.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.yuvinatech.bookshooter.ui.theme.HandwritingFont
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.yuvinatech.bookshooter.game.AttackRule
import com.yuvinatech.bookshooter.game.GameSettings
import com.yuvinatech.bookshooter.game.SoundTheme
import com.yuvinatech.bookshooter.ui.theme.NotebookColors

@Composable
fun SettingsDialog(
    settings: GameSettings,
    onUpdateSettings: (GameSettings) -> Unit,
    onPreviewTheme: (SoundTheme) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 630.dp),
            shape = RoundedCornerShape(22.dp),
            color = NotebookColors.PaperCard,
            border = BorderStroke(2.2.dp, NotebookColors.InkCharcoal.copy(alpha = 0.8f)),
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = NotebookColors.HighlighterYellow,
                    border = BorderStroke(1.2.dp, NotebookColors.InkCharcoal.copy(alpha = 0.25f))
                ) {
                    Text(
                        text = "HOUSE RULES & SOUND",
                        fontFamily = HandwritingFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 19.sp,
                        color = NotebookColors.InkCharcoal,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
                    )
                }

                // Sound toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Sound Effects", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Page flip, pen & gunshot SFX", fontSize = 11.sp, color = NotebookColors.InkMuted)
                    }
                    Switch(
                        checked = settings.soundEnabled,
                        onCheckedChange = { onUpdateSettings(settings.copy(soundEnabled = it)) }
                    )
                }

                // Haptics toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Vibration Feedback", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Tactile buzz on flips & shots", fontSize = 11.sp, color = NotebookColors.InkMuted)
                    }
                    Switch(
                        checked = settings.hapticsEnabled,
                        onCheckedChange = { onUpdateSettings(settings.copy(hapticsEnabled = it)) }
                    )
                }

                // Custom Sound Theme picker
                Column {
                    Text("Sound Theme", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    SoundTheme.entries.forEach { theme ->
                        val selected = settings.soundTheme == theme
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clickable {
                                    onUpdateSettings(settings.copy(soundTheme = theme))
                                    onPreviewTheme(theme)
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) NotebookColors.HighlighterYellow.copy(alpha = 0.5f) else NotebookColors.PaperCream,
                            border = BorderStroke(
                                1.dp,
                                if (selected) NotebookColors.HighlighterAmber else NotebookColors.RuleLineBlue
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = {
                                        onUpdateSettings(settings.copy(soundTheme = theme))
                                        onPreviewTheme(theme)
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(theme.displayName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(theme.description, fontSize = 10.sp, color = NotebookColors.InkMuted, lineHeight = 13.sp)
                                }
                                IconButton(
                                    onClick = { onPreviewTheme(theme) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = "Preview ${theme.displayName}",
                                        tint = NotebookColors.Player1Ink,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Attack Rule toggle
                Column {
                    Text("Attack Rule", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    AttackRule.entries.forEach { rule ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clickable { onUpdateSettings(settings.copy(attackRule = rule)) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (settings.attackRule == rule) NotebookColors.Player1Soft else NotebookColors.PaperCream,
                            border = BorderStroke(
                                1.dp,
                                if (settings.attackRule == rule) NotebookColors.Player1Ink else NotebookColors.RuleLineBlue
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = settings.attackRule == rule,
                                    onClick = { onUpdateSettings(settings.copy(attackRule = rule)) }
                                )
                                Column {
                                    Text(rule.label, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(rule.description, fontSize = 11.sp, color = NotebookColors.InkMuted, lineHeight = 14.sp)
                                }
                            }
                        }
                    }
                }

                // Book max pages selector
                Column {
                    Text("Book Page Count", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(100, 200, 300, 500).forEach { count ->
                            FilterChip(
                                selected = settings.maxBookPages == count,
                                onClick = { onUpdateSettings(settings.copy(maxBookPages = count)) },
                                label = { Text("$count", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NotebookColors.HighlighterYellow
                                )
                            )
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(2.dp, NotebookColors.InkCharcoal.copy(alpha = 0.8f)),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NotebookColors.Player1Ink,
                        contentColor = Color.White
                    )
                ) {
                    Text("DONE", fontWeight = FontWeight.Black, fontSize = 16.sp, color = Color.White)
                }
            }
        }
    }
}
