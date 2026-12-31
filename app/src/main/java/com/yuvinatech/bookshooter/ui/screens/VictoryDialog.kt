package com.yuvinatech.bookshooter.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yuvinatech.bookshooter.game.GameState
import com.yuvinatech.bookshooter.ui.theme.HandwritingFont
import com.yuvinatech.bookshooter.ui.theme.NotebookColors
import kotlin.math.sin

@Composable
fun VictoryDialog(
    state: GameState,
    onPlayAgain: () -> Unit,
    onGoHome: () -> Unit
) {
    val winner = state.winner ?: return
    val p1 = state.players[0]
    val p2 = state.players[1]
    val loser = state.players[1 - winner.id]
    val winnerColor = if (winner.id == 0) NotebookColors.Player1Ink else NotebookColors.Player2Ink
    val reasonText = "Kills: ${winner.name} ${winner.eliminations} – ${loser.eliminations} ${loser.name}"

    val confettiTransition = rememberInfiniteTransition(label = "victoryConfetti")
    val fallProgress by confettiTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "confettiFall"
    )

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = NotebookColors.PaperCard,
            border = BorderStroke(3.dp, winnerColor)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                // Falling ink confetti doodles behind the card content
                Canvas(
                    modifier = Modifier
                        .matchParentSize()
                ) {
                    val palette = listOf(
                        NotebookColors.Player1Ink,
                        NotebookColors.Player2Ink,
                        NotebookColors.RedPen,
                        NotebookColors.HighlighterAmber,
                        NotebookColors.HighlighterYellow
                    )
                    for (i in 0 until 20) {
                        val seedX = ((i * 53) % 94 + 3) / 100f
                        val speedOffset = (i % 5) * 0.19f
                        val t = (fallProgress + speedOffset) % 1f
                        val x = size.width * seedX + sin(t * 6.28f + i) * 14f
                        val y = size.height * t
                        val c = palette[i % palette.size].copy(alpha = 0.35f)
                        if (i % 2 == 0) {
                            drawCircle(color = c, radius = 5f + (i % 3) * 2f, center = Offset(x, y))
                        } else {
                            drawRect(
                                color = c,
                                topLeft = Offset(x - 5f, y - 3f),
                                size = Size(10f, 6f)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(NotebookColors.HighlighterYellow),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = "Winner",
                            tint = winnerColor,
                            modifier = Modifier.size(44.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "WINNER!",
                        fontFamily = HandwritingFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 26.sp,
                        color = winnerColor
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Highlighted winner name badge (school highlighter marker style)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = NotebookColors.HighlighterYellow,
                        border = BorderStroke(2.dp, winnerColor),
                        shadowElevation = 2.dp
                    ) {
                        Text(
                            text = winner.name.uppercase(),
                            fontFamily = HandwritingFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 26.sp,
                            letterSpacing = 1.sp,
                            color = winnerColor,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = reasonText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = NotebookColors.InkMuted,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Side-by-side P1 vs P2 breakdown table
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = NotebookColors.PaperCream.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, NotebookColors.RuleLineBlue)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp, horizontal = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = p1.name,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 12.sp,
                                    color = NotebookColors.Player1Ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "STAT",
                                    fontFamily = HandwritingFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = NotebookColors.InkMuted,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(0.9f)
                                )
                                Text(
                                    text = p2.name,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 12.sp,
                                    color = NotebookColors.Player2Ink,
                                    textAlign = TextAlign.End,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            HorizontalDivider(color = NotebookColors.RuleLineBlue)
                            CompareStatRow("${p1.eliminations}", "KILLS", "${p2.eliminations}")
                            CompareStatRow("${p1.completedCount}", "DONE ✓", "${p2.completedCount}")
                            CompareStatRow("${p1.pagesFlipped}", "FLIPS", "${p2.pagesFlipped}")
                            CompareStatRow("${p1.evenRolls}", "NO GAME", "${p2.evenRolls}")
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = onPlayAgain,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, NotebookColors.InkCharcoal.copy(alpha = 0.25f)),
                        colors = ButtonDefaults.buttonColors(containerColor = winnerColor)
                    ) {
                        Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("  PLAY AGAIN", fontWeight = FontWeight.Black, fontSize = 15.sp)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = onGoHome,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, NotebookColors.InkMuted)
                    ) {
                        Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("  BACK TO HOME", fontWeight = FontWeight.Bold, color = NotebookColors.InkCharcoal)
                    }
                }
            }
        }
    }
}

@Composable
private fun CompareStatRow(left: String, label: String, right: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = left,
            fontFamily = HandwritingFont,
            fontWeight = FontWeight.Black,
            fontSize = 15.sp,
            color = NotebookColors.Player1Ink,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = label,
            fontFamily = HandwritingFont,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = NotebookColors.InkMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(0.9f)
        )
        Text(
            text = right,
            fontFamily = HandwritingFont,
            fontWeight = FontWeight.Black,
            fontSize = 15.sp,
            color = NotebookColors.Player2Ink,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}
