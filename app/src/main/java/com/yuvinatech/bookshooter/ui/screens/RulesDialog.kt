package com.yuvinatech.bookshooter.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.yuvinatech.bookshooter.ui.theme.HandwritingFont
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.yuvinatech.bookshooter.game.CharacterStage
import com.yuvinatech.bookshooter.ui.components.DoodleCharacterCanvas
import com.yuvinatech.bookshooter.ui.theme.NotebookColors

@Composable
fun RulesDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 600.dp),
            shape = RoundedCornerShape(22.dp),
            color = NotebookColors.PaperCard,
            border = BorderStroke(2.2.dp, NotebookColors.InkCharcoal.copy(alpha = 0.8f)),
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = NotebookColors.HighlighterYellow,
                    border = BorderStroke(1.2.dp, NotebookColors.InkCharcoal.copy(alpha = 0.25f))
                ) {
                    Text(
                        text = "HOW TO PLAY",
                        fontFamily = HandwritingFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 22.sp,
                        color = NotebookColors.Player1Ink,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "Classic '90s Book, Paper & Pen Rules",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = NotebookColors.InkMuted
                )

                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RuleCard(
                        number = "1",
                        title = "2 Players & Odd Numbers",
                        body = "Each player gets a column with only odd numbers: 1, 3, 5, 7, 9."
                    )
                    RuleCard(
                        number = "2",
                        title = "Flip the Book (Last Digit)",
                        body = "Open a random page and look ONLY at the last digit:\n• Page 13 → +3 (develops slot 3)\n• Page 12 → 2 is even → No Game! Turn passes."
                    )

                    // Visual mini strip of the 7 character stages
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = NotebookColors.PaperCream,
                        border = BorderStroke(1.dp, NotebookColors.RuleLineBlue)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "3. Character Development (One Part at a Time)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = NotebookColors.InkCharcoal
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                listOf(
                                    CharacterStage.HEAD,
                                    CharacterStage.BODY,
                                    CharacterStage.RIGHT_HAND,
                                    CharacterStage.RIGHT_LEG,
                                    CharacterStage.BULLET_3
                                ).forEach { st ->
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Box(modifier = Modifier.size(44.dp)) {
                                            DoodleCharacterCanvas(
                                                stage = st,
                                                inkColor = NotebookColors.Player1Ink,
                                                faceRight = true,
                                                isReadyToFire = (st == CharacterStage.BULLET_3)
                                            )
                                        }
                                        Text(
                                            text = if (st == CharacterStage.BULLET_3) "3 Bullets" else st.shortLabel,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = NotebookColors.InkMuted
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Head → Body → Left Hand → Right Hand → Left Leg → Right Leg → Face → Gun → 3 Bullets!",
                                fontSize = 11.sp,
                                color = NotebookColors.InkMuted
                            )
                        }
                    }

                    RuleCard(
                        number = "4",
                        title = "Attacking Rules",
                        body = "Once your gun has 3 bullets loaded, tap your glowing gun and shoot ANY active enemy! The enemy is ELIMINATED (RED X), and your shooter is marked DONE ✓ (disabled, NOT out — counts as your kill!)."
                    )
                    RuleCard(
                        number = "5",
                        title = "Elimination Rules",
                        body = "An eliminated number is crossed out in RED X permanently. That player can never draw on that number again. Play continues on remaining numbers."
                    )
                    RuleCard(
                        number = "6",
                        title = "Winning Condition",
                        body = "Eliminate ALL 5 of your opponent's positions (1, 3, 5, 7, 9) to win the match!"
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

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
                    Text("GOT IT!", fontWeight = FontWeight.Black, fontSize = 16.sp, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun RuleCard(
    number: String,
    title: String,
    body: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = NotebookColors.PaperCream,
        border = BorderStroke(1.dp, NotebookColors.RuleLineBlue)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(NotebookColors.HighlighterYellow),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = number,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    color = NotebookColors.InkCharcoal
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = NotebookColors.InkCharcoal
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = body,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = NotebookColors.InkMuted
                )
            }
        }
    }
}
