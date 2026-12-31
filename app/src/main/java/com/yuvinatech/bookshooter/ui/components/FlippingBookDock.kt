package com.yuvinatech.bookshooter.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yuvinatech.bookshooter.ui.theme.HandwritingFont
import com.yuvinatech.bookshooter.ui.theme.NotebookColors
import kotlinx.coroutines.delay

/**
 * Vintage school textbook dock with a robust 3D page-turn animation.
 * During the 1-second flip suspense, turning sheets sweep across the spine
 * with perspective rotation, then pop open cleanly to reveal the final page number.
 */
@Composable
fun FlippingBookDock(
    displayPage: Int?,
    isFlipping: Boolean,
    isAiTurn: Boolean,
    activePlayerName: String,
    activePlayerColor: Color,
    readyAttackSlots: List<Int>,
    lastResultMessage: String,
    onFlipClick: () -> Unit,
    onAttackSlot: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current.density

    // Subtle book lift/tilt while riffling pages
    val tilt by animateFloatAsState(
        targetValue = if (isFlipping) -4f else 0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "bookTilt"
    )
    val bookScale by animateFloatAsState(
        targetValue = if (isFlipping) 1.03f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "bookScale"
    )

    // Spring pop when a new page finishes revealing
    var revealPulseTarget by remember { mutableFloatStateOf(1f) }
    LaunchedEffect(displayPage, isFlipping) {
        if (!isFlipping && displayPage != null) {
            revealPulseTarget = 1.22f
            delay(140)
            revealPulseTarget = 1f
        }
    }
    val revealScale by animateFloatAsState(
        targetValue = revealPulseTarget,
        animationSpec = spring(dampingRatio = 0.48f, stiffness = 500f),
        label = "revealScale"
    )

    // Staggered 3D turning page sheets while isFlipping == true
    val flipTransition = rememberInfiniteTransition(label = "pageTurnLoop")
    val sheet1Angle by flipTransition.animateFloat(
        initialValue = 0f,
        targetValue = -180f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 340, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sheet1Angle"
    )
    val sheet2Angle by flipTransition.animateFloat(
        initialValue = -60f,
        targetValue = -240f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 340, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sheet2Angle"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = NotebookColors.PaperCard,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        border = BorderStroke(1.5.dp, NotebookColors.PaperShadow),
        shadowElevation = 10.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Turn outcome ticker
            Text(
                text = if (isFlipping) "Turning pages..." else lastResultMessage,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isFlipping) activePlayerColor else NotebookColors.InkCharcoal,
                textAlign = TextAlign.Center,
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            // Ready-to-fire quick action pills (when a loaded 3/3 gun has a valid target)
            AnimatedVisibility(
                visible = readyAttackSlots.isNotEmpty() && !isAiTurn && !isFlipping,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "READY TO FIRE:",
                        fontSize = 11.sp,
                        fontFamily = HandwritingFont,
                        fontWeight = FontWeight.Bold,
                        color = NotebookColors.RedPen,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    readyAttackSlots.forEach { slot ->
                        Surface(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .clickable { onAttackSlot(slot) },
                            shape = RoundedCornerShape(50),
                            color = NotebookColors.RedPen,
                            shadowElevation = 3.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GpsFixed,
                                    contentDescription = "Fire $slot",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "FIRE #$slot",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 3D Open Textbook visual card
                Box(
                    modifier = Modifier
                        .weight(0.98f)
                        .height(90.dp)
                        .graphicsLayer {
                            rotationZ = tilt
                            scaleX = bookScale
                            scaleY = bookScale
                        }
                        .clip(RoundedCornerShape(12.dp))
                        .background(NotebookColors.BookCover)
                        .padding(4.dp)
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        // Left page stack with spine shadow
                        Box(
                            modifier = Modifier
                                .weight(0.85f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            NotebookColors.BookPageEdge,
                                            NotebookColors.BookPage,
                                            Color(0xFFD9C7A3)
                                        )
                                    )
                                )
                                .padding(horizontal = 6.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                repeat(5) { idx ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(if (idx == 4) 0.55f else 0.9f)
                                            .height(2.5.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(NotebookColors.InkMuted.copy(alpha = 0.24f))
                                    )
                                }
                            }
                        }

                        // Center book spine crease
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .fillMaxHeight()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            NotebookColors.BookSpine,
                                            Color(0xFF6B2810),
                                            NotebookColors.BookSpine
                                        )
                                    )
                                )
                        )

                        // Right page with reveal pop & 3D turning sheet overlay
                        Box(
                            modifier = Modifier
                                .weight(1.38f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xFFE7D9B9),
                                            NotebookColors.BookPage,
                                            NotebookColors.BookPage
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            // Page stack edge accent on right
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .width(4.dp)
                                    .fillMaxHeight()
                                    .background(NotebookColors.BookPageEdge)
                            )

                            if (displayPage == null) {
                                Text(
                                    text = "PG ?",
                                    fontFamily = HandwritingFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 22.sp,
                                    color = NotebookColors.InkMuted
                                )
                            } else {
                                val pageStr = displayPage.toString()
                                val prefix = pageStr.dropLast(1)
                                val lastChar = pageStr.last().toString()
                                val isOdd = (displayPage % 10) % 2 == 1

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .graphicsLayer {
                                            scaleX = if (isFlipping) 0.92f else revealScale
                                            scaleY = if (isFlipping) 0.92f else revealScale
                                        }
                                        .alpha(if (isFlipping) 0.55f else 1f)
                                ) {
                                    Text(
                                        text = if (isFlipping) "RIFFLING..." else "PAGE",
                                        fontSize = 9.sp,
                                        fontFamily = HandwritingFont,
                                        fontWeight = FontWeight.Bold,
                                        color = NotebookColors.InkMuted
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (prefix.isNotEmpty()) {
                                            Text(
                                                text = prefix,
                                                fontFamily = HandwritingFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 26.sp,
                                                color = NotebookColors.InkCharcoal
                                            )
                                        }
                                        // Highlighted last digit!
                                        Box(
                                            modifier = Modifier
                                                .padding(start = 1.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isFlipping) Color.Transparent
                                                    else if (isOdd) NotebookColors.HighlighterYellow
                                                    else NotebookColors.RedPenSoft
                                                )
                                                .padding(horizontal = 6.dp, vertical = 1.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = lastChar,
                                                fontFamily = HandwritingFont,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 27.sp,
                                                color = if (isFlipping) NotebookColors.InkCharcoal
                                                else if (isOdd) NotebookColors.InkCharcoal
                                                else NotebookColors.RedPen
                                            )
                                        }
                                    }
                                    if (!isFlipping) {
                                        Text(
                                            text = if (isOdd) "+${displayPage % 10} ODD" else "NO GAME",
                                            fontSize = 10.sp,
                                            fontFamily = HandwritingFont,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isOdd) NotebookColors.Player2Ink else NotebookColors.RedPen
                                        )
                                    }
                                }
                            }

                            // 3D turning sheet 1 sweeping right-to-left across the spine
                            if (isFlipping) {
                                val normalized1 = sheet1Angle.coerceIn(-180f, 0f)
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            transformOrigin = TransformOrigin(0f, 0.5f)
                                            rotationY = normalized1
                                            cameraDistance = 12f * density
                                        }
                                        .clip(RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(
                                                    Color(0xFFE3D3B2),
                                                    NotebookColors.BookPage,
                                                    Color(0xFFF3E7CB)
                                                )
                                            )
                                        )
                                        .border(
                                            width = 0.8.dp,
                                            color = NotebookColors.InkMuted.copy(alpha = 0.25f),
                                            shape = RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp)
                                        )
                                ) {
                                    // Faint page lines on the flipping sheet
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 8.dp, vertical = 14.dp),
                                        verticalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        repeat(4) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(0.85f)
                                                    .height(2.dp)
                                                    .background(NotebookColors.RuleLineBlue.copy(alpha = 0.5f))
                                            )
                                        }
                                    }
                                }

                                // 3D turning sheet 2 (staggered behind sheet 1 for rich flutter!)
                                val normalized2 = ((sheet2Angle % 180f) - 180f) % 180f
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            transformOrigin = TransformOrigin(0f, 0.5f)
                                            rotationY = normalized2
                                            cameraDistance = 12f * density
                                            alpha = 0.7f
                                        }
                                        .clip(RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                                        .background(NotebookColors.BookPage.copy(alpha = 0.9f))
                                        .border(
                                            width = 0.6.dp,
                                            color = NotebookColors.BookPageEdge,
                                            shape = RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp)
                                        )
                                )
                            }
                        }
                    }
                }

                // Big tactile FLIP BOOK action button with hand-inked border & white text
                Button(
                    onClick = onFlipClick,
                    enabled = !isFlipping && !isAiTurn,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(2.dp, NotebookColors.InkCharcoal.copy(alpha = 0.8f)),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = activePlayerColor,
                        contentColor = Color.White,
                        disabledContainerColor = activePlayerColor.copy(alpha = 0.48f),
                        disabledContentColor = Color.White.copy(alpha = 0.88f)
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
                    modifier = Modifier
                        .weight(1.02f)
                        .height(90.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.AutoStories,
                            contentDescription = "Flip book",
                            tint = Color.White,
                            modifier = Modifier
                                .size(26.dp)
                                .rotate(if (isFlipping) -14f else 0f)
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = when {
                                isAiTurn -> "BOT FLIPPING..."
                                isFlipping -> "FLIPPING..."
                                else -> "FLIP BOOK"
                            },
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            letterSpacing = 0.6.sp,
                            color = Color.White
                        )
                        Text(
                            text = activePlayerName,
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.9f),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
