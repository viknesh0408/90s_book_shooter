package com.yuvinatech.bookshooter.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yuvinatech.bookshooter.game.CharacterStage
import com.yuvinatech.bookshooter.game.GameMode
import com.yuvinatech.bookshooter.ui.components.DoodleCharacterCanvas
import com.yuvinatech.bookshooter.ui.components.NotebookPaperBackground
import com.yuvinatech.bookshooter.ui.theme.HandwritingFont
import com.yuvinatech.bookshooter.ui.theme.NotebookColors

@Composable
fun HomeScreen(
    selectedMode: GameMode,
    player1Name: String,
    player2Name: String,
    onModeChange: (GameMode) -> Unit,
    onPlayer1NameChange: (String) -> Unit,
    onPlayer2NameChange: (String) -> Unit,
    onStartGame: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val oppPreviewName = when (selectedMode) {
        GameMode.VS_AI -> "Notebook Bot"
        GameMode.ONLINE -> "Friend"
        GameMode.PASS_AND_PLAY -> player2Name.ifBlank { "Player 2" }
    }
    val p1PreviewName = player1Name.ifBlank { "Player 1" }

    NotebookPaperBackground(showMarginLine = true) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 36.dp, end = 18.dp, top = 12.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Utility Bar (Edition stamp + Rules / Settings pills)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = NotebookColors.HighlighterYellow,
                    border = BorderStroke(1.2.dp, NotebookColors.InkCharcoal.copy(alpha = 0.25f))
                ) {
                    Text(
                        text = "'90s EDITION",
                        fontFamily = HandwritingFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp,
                        letterSpacing = 0.6.sp,
                        color = NotebookColors.InkCharcoal,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TopPillIconButton(
                        icon = Icons.AutoMirrored.Rounded.HelpOutline,
                        label = "Rules",
                        onClick = onOpenRules
                    )
                    TopPillIconButton(
                        icon = Icons.Rounded.Settings,
                        label = "Settings",
                        onClick = onOpenSettings
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Hero Title Block
            Text(
                text = "BOOK SHOOTER",
                fontFamily = HandwritingFont,
                fontWeight = FontWeight.Black,
                fontSize = 42.sp,
                lineHeight = 44.sp,
                color = NotebookColors.Player1Ink,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Paper, Pen & Textbook Duel",
                fontFamily = HandwritingFont,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = NotebookColors.RedPen,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Hero Animated VS Face-Off Card (with offset ink shadow)
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .padding(start = 4.dp, top = 4.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(NotebookColors.InkCharcoal.copy(alpha = 0.14f))
                )
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .padding(end = 3.dp, bottom = 3.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = NotebookColors.PaperCard,
                    border = BorderStroke(2.dp, NotebookColors.InkCharcoal.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(modifier = Modifier.size(90.dp)) {
                                DoodleCharacterCanvas(
                                    stage = CharacterStage.BULLET_3,
                                    inkColor = NotebookColors.Player1Ink,
                                    faceRight = true,
                                    isReadyToFire = true
                                )
                            }
                            Text(
                                text = p1PreviewName,
                                fontFamily = HandwritingFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp,
                                color = NotebookColors.Player1Ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = NotebookColors.RedPenSoft,
                                border = BorderStroke(1.5.dp, NotebookColors.RedPen)
                            ) {
                                Text(
                                    text = "VS",
                                    fontFamily = HandwritingFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 20.sp,
                                    color = NotebookColors.RedPen,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "1 • 3 • 5 • 7 • 9",
                                fontFamily = HandwritingFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = NotebookColors.InkMuted
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(modifier = Modifier.size(90.dp)) {
                                DoodleCharacterCanvas(
                                    stage = CharacterStage.GUN,
                                    inkColor = NotebookColors.Player2Ink,
                                    faceRight = false,
                                    isReadyToFire = false
                                )
                            }
                            Text(
                                text = oppPreviewName,
                                fontFamily = HandwritingFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp,
                                color = NotebookColors.Player2Ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Mode Selection Cards (3 bold, unmistakable choices)
            Text(
                text = "CHOOSE GAME MODE",
                fontFamily = HandwritingFont,
                fontWeight = FontWeight.Black,
                fontSize = 13.sp,
                letterSpacing = 0.6.sp,
                color = NotebookColors.InkMuted,
                modifier = Modifier.align(Alignment.Start)
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModeOptionCard(
                    title = "2P Local",
                    subtitle = "Pass & Play",
                    icon = Icons.Rounded.Group,
                    selected = selectedMode == GameMode.PASS_AND_PLAY,
                    accentColor = NotebookColors.Player1Ink,
                    softColor = NotebookColors.Player1Soft,
                    onClick = { onModeChange(GameMode.PASS_AND_PLAY) },
                    modifier = Modifier.weight(1f)
                )
                ModeOptionCard(
                    title = "vs Bot",
                    subtitle = "Smart AI",
                    icon = Icons.Rounded.SmartToy,
                    selected = selectedMode == GameMode.VS_AI,
                    accentColor = NotebookColors.Player2Ink,
                    softColor = NotebookColors.Player2Soft,
                    onClick = { onModeChange(GameMode.VS_AI) },
                    modifier = Modifier.weight(1f)
                )
                ModeOptionCard(
                    title = "Online",
                    subtitle = "Room Code",
                    icon = Icons.Rounded.Wifi,
                    selected = selectedMode == GameMode.ONLINE,
                    accentColor = NotebookColors.BookCoverLight,
                    softColor = NotebookColors.HighlighterYellow,
                    onClick = { onModeChange(GameMode.ONLINE) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Grouped Player Setup Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = NotebookColors.PaperCard,
                border = BorderStroke(1.5.dp, NotebookColors.RuleLineBlue)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = NotebookColors.InkMuted,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "PLAYERS (AUTO-SAVED)",
                            fontFamily = HandwritingFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            color = NotebookColors.InkMuted
                        )
                    }

                    OutlinedTextField(
                        value = player1Name,
                        onValueChange = { if (it.length <= 14) onPlayer1NameChange(it) },
                        label = { Text(if (selectedMode == GameMode.ONLINE) "Your Name (Blue Pen)" else "Player 1 (Blue Pen)") },
                        singleLine = true,
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(NotebookColors.Player1Ink)
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NotebookColors.Player1Ink,
                            unfocusedBorderColor = NotebookColors.RuleLineBlue,
                            focusedLabelColor = NotebookColors.Player1Ink,
                            focusedContainerColor = NotebookColors.PaperCream.copy(alpha = 0.55f),
                            unfocusedContainerColor = NotebookColors.PaperCream.copy(alpha = 0.55f)
                        )
                    )

                    if (selectedMode == GameMode.PASS_AND_PLAY) {
                        OutlinedTextField(
                            value = player2Name,
                            onValueChange = { if (it.length <= 14) onPlayer2NameChange(it) },
                            label = { Text("Player 2 (Green Pen)") },
                            singleLine = true,
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(NotebookColors.Player2Ink)
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NotebookColors.Player2Ink,
                                unfocusedBorderColor = NotebookColors.RuleLineBlue,
                                focusedLabelColor = NotebookColors.Player2Ink,
                                focusedContainerColor = NotebookColors.PaperCream.copy(alpha = 0.55f),
                                unfocusedContainerColor = NotebookColors.PaperCream.copy(alpha = 0.55f)
                            )
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(NotebookColors.PaperCream)
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(NotebookColors.Player2Ink)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (selectedMode == GameMode.VS_AI) {
                                    "Opponent: Notebook Bot (AI)"
                                } else {
                                    "Opponent: Join via 6-letter Room Code"
                                },
                                fontFamily = HandwritingFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = NotebookColors.InkMuted
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Primary High-Contrast Start Button (Bright WHITE text + hand-inked border!)
            val ctaColor = when (selectedMode) {
                GameMode.PASS_AND_PLAY -> NotebookColors.Player1Ink
                GameMode.VS_AI -> NotebookColors.Player2Ink
                GameMode.ONLINE -> NotebookColors.BookCoverLight
            }
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .padding(start = 4.dp, top = 4.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(NotebookColors.InkCharcoal.copy(alpha = 0.28f))
                )
                Button(
                    onClick = onStartGame,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .padding(end = 3.dp, bottom = 3.dp),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(2.dp, NotebookColors.InkCharcoal.copy(alpha = 0.85f)),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ctaColor,
                        contentColor = Color.White
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                ) {
                    Icon(
                        imageVector = if (selectedMode == GameMode.ONLINE) Icons.Rounded.Wifi else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (selectedMode == GameMode.ONLINE) "OPEN ONLINE LOBBY" else "START MATCH",
                        fontFamily = HandwritingFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 20.sp,
                        letterSpacing = 0.8.sp,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Neat Quick-Rule Footer Pill
            Surface(
                shape = RoundedCornerShape(50),
                color = NotebookColors.PaperCard.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, NotebookColors.RuleLineBlue)
            ) {
                Text(
                    text = "Page 13 → +3 Draw   •   Page 12 → Even, No Game",
                    fontSize = 12.sp,
                    fontFamily = HandwritingFont,
                    fontWeight = FontWeight.Bold,
                    color = NotebookColors.InkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun TopPillIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.clickable { onClick() },
        shape = RoundedCornerShape(50),
        color = NotebookColors.PaperCard,
        border = BorderStroke(1.2.dp, NotebookColors.InkCharcoal.copy(alpha = 0.35f)),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = NotebookColors.InkCharcoal,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                fontFamily = HandwritingFont,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = NotebookColors.InkCharcoal
            )
        }
    }
}

@Composable
private fun ModeOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    accentColor: Color,
    softColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(92.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = if (selected) softColor else NotebookColors.PaperCard,
        border = BorderStroke(
            width = if (selected) 2.2.dp else 1.2.dp,
            color = if (selected) accentColor else NotebookColors.RuleLineBlue
        ),
        shadowElevation = if (selected) 3.dp else 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 8.dp)
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Selected",
                    tint = accentColor,
                    modifier = Modifier
                        .size(16.dp)
                        .align(Alignment.TopEnd)
                )
            }
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (selected) accentColor else NotebookColors.InkMuted,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = title,
                    fontFamily = HandwritingFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp,
                    color = if (selected) accentColor else NotebookColors.InkCharcoal,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    fontFamily = HandwritingFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = NotebookColors.InkMuted,
                    maxLines = 1
                )
            }
        }
    }
}
