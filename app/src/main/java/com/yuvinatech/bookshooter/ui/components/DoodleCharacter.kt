package com.yuvinatech.bookshooter.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.yuvinatech.bookshooter.game.CharacterStage
import com.yuvinatech.bookshooter.ui.theme.NotebookColors
import kotlin.math.PI
import kotlin.math.sin

/**
 * Draws the progressive hand-inked character doodle with flipbook animations:
 * - Idle breathing bob + periodic eye blinking
 * - Expressive face reactions: confident, fierce (armed), nervous (under threat), shout (firing), X_X (out)
 * - Gun recoil kickback, aim sway, and yellow/red muzzle flash burst
 */
@Composable
fun DoodleCharacterCanvas(
    stage: CharacterStage,
    inkColor: Color,
    faceRight: Boolean,
    isReadyToFire: Boolean,
    isUnderThreat: Boolean = false,
    isFiring: Boolean = false,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "doodleLife")

    val pulse by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.16f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    // Gentle idle breathing / sway phase
    val idlePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isUnderThreat) 900 else 2300, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "idlePhase"
    )

    // Periodic eye blink (0..1, blinks briefly near 0.94..1.0)
    val blinkCycle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "blinkCycle"
    )

    // Gun recoil kickback + muzzle flash
    val recoil by animateFloatAsState(
        targetValue = if (isFiring) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 900f),
        label = "gunRecoil"
    )

    // Pop scale when drawing a new stage or firing
    val stagePop by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 500f),
        label = "stagePop"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val strokeBase = (h * 0.042f).coerceIn(2.2f, 4.6f)
        val drawInk = if (stage.isDisabled) inkColor.copy(alpha = 0.28f) else inkColor

        // Compute subtle animation offsets
        val isAliveDrawn = !stage.isEmpty && !stage.isDisabled
        val breathY = if (isAliveDrawn) sin(idlePhase) * (h * 0.022f) else 0f
        val threatJitterX = if (isAliveDrawn && isUnderThreat) sin(idlePhase * 6f) * (w * 0.008f) else 0f
        val aimBobY = if (isAliveDrawn && stage.hasGun) sin(idlePhase + 0.8f) * (h * 0.015f) else 0f
        val isBlinking = isAliveDrawn && !isFiring && !isUnderThreat && blinkCycle > 0.93f

        withTransform({
            if (!faceRight) {
                scale(scaleX = -1f, scaleY = 1f, pivot = Offset(w / 2f, h / 2f))
            }
            if (isAliveDrawn) {
                translate(left = threatJitterX, top = breathY)
                scale(scaleX = stagePop, scaleY = stagePop, pivot = Offset(w * 0.35f, h * 0.5f))
            }
        }) {
            val headCenterX = w * 0.30f
            val headCenterY = h * 0.28f
            val headRadius = (h * 0.16f).coerceAtMost(w * 0.14f)

            if (stage.isEmpty) {
                drawCircle(
                    color = inkColor.copy(alpha = 0.18f),
                    radius = headRadius * 0.9f,
                    center = Offset(headCenterX + w * 0.16f, h * 0.50f),
                    style = Stroke(
                        width = strokeBase * 0.55f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    )
                )
                return@withTransform
            }

            // Highlighter glow when armed and ready to fire!
            if (isReadyToFire && stage.isArmed) {
                drawOval(
                    color = NotebookColors.HighlighterYellow.copy(alpha = 0.85f),
                    topLeft = Offset(w * 0.06f, h * 0.08f),
                    size = Size(w * 0.88f, h * 0.84f)
                )
            }

            val showBody = stage.order >= CharacterStage.BODY.order || stage.isDisabled
            val showLeftHand = stage.order >= CharacterStage.LEFT_HAND.order || stage.isDisabled
            val showRightHand = stage.order >= CharacterStage.RIGHT_HAND.order || stage.isDisabled
            val showLeftLeg = stage.order >= CharacterStage.LEFT_LEG.order || stage.isDisabled
            val showRightLeg = stage.order >= CharacterStage.RIGHT_LEG.order || stage.isDisabled
            val showFace = stage.order >= CharacterStage.FACE.order || stage.isDisabled
            val showGun = stage.hasGun || stage.isDisabled
            val bullets = if (stage.isDisabled) 0 else stage.bulletsLoaded

            val penStroke = Stroke(
                width = strokeBase,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )

            // 1. HEAD (hand-drawn double loop ink circle)
            drawCircle(
                color = drawInk,
                radius = headRadius,
                center = Offset(headCenterX, headCenterY),
                style = penStroke
            )
            drawCircle(
                color = drawInk.copy(alpha = if (stage.isEliminated) 0.15f else 0.4f),
                radius = headRadius * 1.03f,
                center = Offset(headCenterX + 0.8f, headCenterY - 0.6f),
                style = Stroke(width = strokeBase * 0.45f)
            )

            // Nervous sweat drop when opponent has a loaded gun aimed at this slot!
            if (isAliveDrawn && isUnderThreat) {
                val dropY = headCenterY - headRadius * 0.35f + ((idlePhase / (2f * PI.toFloat())) * headRadius * 0.6f)
                val dropX = headCenterX - headRadius * 1.15f
                val dropPath = Path().apply {
                    moveTo(dropX, dropY - headRadius * 0.22f)
                    quadraticTo(dropX + headRadius * 0.2f, dropY + headRadius * 0.08f, dropX, dropY + headRadius * 0.2f)
                    quadraticTo(dropX - headRadius * 0.2f, dropY + headRadius * 0.08f, dropX, dropY - headRadius * 0.22f)
                    close()
                }
                drawPath(dropPath, color = Color(0xFF38BDF8))
            }

            // Shared body anchor points
            val neckY = headCenterY + headRadius
            val hipY = h * 0.69f - breathY * 0.6f
            val shoulderY = neckY + (hipY - neckY) * 0.25f

            // 2. BODY (torso line only)
            if (showBody) {
                drawLine(
                    color = drawInk,
                    start = Offset(headCenterX, neckY),
                    end = Offset(headCenterX - 1f, hipY),
                    strokeWidth = strokeBase,
                    cap = StrokeCap.Round
                )
            }

            // 3. LEFT HAND (back arm with subtle sway)
            if (showLeftHand) {
                val sway = if (isAliveDrawn) sin(idlePhase + 1.2f) * headRadius * 0.14f else 0f
                drawLine(
                    color = drawInk,
                    start = Offset(headCenterX, shoulderY),
                    end = Offset(headCenterX - headRadius * 1.05f + sway, shoulderY + headRadius * 0.85f),
                    strokeWidth = strokeBase * 0.9f,
                    cap = StrokeCap.Round
                )
            }

            // Recoil offset shared by front arm & gun
            val gunKickX = recoil * -(w * 0.055f)
            val gunKickY = recoil * -(h * 0.03f) + aimBobY

            // 4. RIGHT HAND (front arm extending forward toward opponent)
            if (showRightHand) {
                val frontArmEndX = if (showGun) w * 0.49f + gunKickX else headCenterX + headRadius * 1.35f
                val frontArmEndY = if (showGun) shoulderY - h * 0.01f + gunKickY else shoulderY + headRadius * 0.45f + aimBobY * 0.5f
                drawLine(
                    color = drawInk,
                    start = Offset(headCenterX, shoulderY),
                    end = Offset(frontArmEndX, frontArmEndY),
                    strokeWidth = strokeBase,
                    cap = StrokeCap.Round
                )
            }

            // 5. LEFT LEG (back leg planted steady)
            if (showLeftLeg) {
                drawLine(
                    color = drawInk,
                    start = Offset(headCenterX - 1f, hipY),
                    end = Offset(headCenterX - headRadius * 1.05f, h * 0.89f - breathY),
                    strokeWidth = strokeBase,
                    cap = StrokeCap.Round
                )
            }

            // 6. RIGHT LEG (front leg planted steady)
            if (showRightLeg) {
                drawLine(
                    color = drawInk,
                    start = Offset(headCenterX - 1f, hipY),
                    end = Offset(headCenterX + headRadius * 0.95f, h * 0.89f - breathY),
                    strokeWidth = strokeBase,
                    cap = StrokeCap.Round
                )
            }

            // 7. FACE REACTIONS (blinking, fierce, nervous, firing shout, dizzy X_X when out)
            if (showFace) {
                val eyeY = headCenterY - headRadius * 0.16f
                val leftEyeX = headCenterX - headRadius * 0.25f
                val rightEyeX = headCenterX + headRadius * 0.36f
                val eyeR = (headRadius * 0.14f).coerceAtLeast(1.8f)

                when {
                    stage.isEliminated -> {
                        // Dizzy X X eyes
                        val xr = eyeR * 1.1f
                        listOf(leftEyeX, rightEyeX).forEach { ex ->
                            drawLine(drawInk, Offset(ex - xr, eyeY - xr), Offset(ex + xr, eyeY + xr), strokeBase * 0.55f, StrokeCap.Round)
                            drawLine(drawInk, Offset(ex + xr, eyeY - xr), Offset(ex - xr, eyeY + xr), strokeBase * 0.55f, StrokeCap.Round)
                        }
                        // Surprised O mouth
                        drawCircle(
                            color = drawInk,
                            radius = headRadius * 0.18f,
                            center = Offset(headCenterX + headRadius * 0.08f, headCenterY + headRadius * 0.36f),
                            style = Stroke(width = strokeBase * 0.5f)
                        )
                    }
                    isBlinking -> {
                        // Closed blink lines
                        drawLine(drawInk, Offset(leftEyeX - eyeR, eyeY), Offset(leftEyeX + eyeR, eyeY), strokeBase * 0.55f, StrokeCap.Round)
                        drawLine(drawInk, Offset(rightEyeX - eyeR, eyeY), Offset(rightEyeX + eyeR, eyeY), strokeBase * 0.55f, StrokeCap.Round)
                        // Relaxed smirk
                        val smirk = Path().apply {
                            moveTo(headCenterX - headRadius * 0.22f, headCenterY + headRadius * 0.36f)
                            quadraticTo(
                                headCenterX + headRadius * 0.15f,
                                headCenterY + headRadius * 0.52f,
                                headCenterX + headRadius * 0.42f,
                                headCenterY + headRadius * 0.26f
                            )
                        }
                        drawPath(smirk, drawInk, style = Stroke(width = strokeBase * 0.55f, cap = StrokeCap.Round))
                    }
                    isFiring -> {
                        // Intense wide firing eyes & angled brows
                        drawCircle(drawInk, radius = eyeR * 1.25f, center = Offset(leftEyeX, eyeY))
                        drawCircle(drawInk, radius = eyeR * 1.25f, center = Offset(rightEyeX, eyeY))
                        drawLine(drawInk, Offset(leftEyeX - eyeR * 1.2f, eyeY - headRadius * 0.36f), Offset(leftEyeX + eyeR, eyeY - headRadius * 0.18f), strokeBase * 0.65f, StrokeCap.Round)
                        drawLine(drawInk, Offset(rightEyeX - eyeR, eyeY - headRadius * 0.18f), Offset(rightEyeX + eyeR * 1.2f, eyeY - headRadius * 0.36f), strokeBase * 0.65f, StrokeCap.Round)
                        // Battle shout mouth
                        drawOval(
                            color = drawInk,
                            topLeft = Offset(headCenterX - headRadius * 0.16f, headCenterY + headRadius * 0.22f),
                            size = Size(headRadius * 0.48f, headRadius * 0.32f),
                            style = Stroke(width = strokeBase * 0.55f)
                        )
                    }
                    isUnderThreat -> {
                        // Worried wide eyes & raised brows
                        drawCircle(drawInk, radius = eyeR * 1.1f, center = Offset(leftEyeX, eyeY))
                        drawCircle(drawInk, radius = eyeR * 1.1f, center = Offset(rightEyeX, eyeY))
                        drawLine(drawInk, Offset(leftEyeX - eyeR, eyeY - headRadius * 0.22f), Offset(leftEyeX + eyeR, eyeY - headRadius * 0.38f), strokeBase * 0.52f, StrokeCap.Round)
                        drawLine(drawInk, Offset(rightEyeX - eyeR, eyeY - headRadius * 0.38f), Offset(rightEyeX + eyeR, eyeY - headRadius * 0.22f), strokeBase * 0.52f, StrokeCap.Round)
                        // Nervous wavy frown
                        val frown = Path().apply {
                            moveTo(headCenterX - headRadius * 0.24f, headCenterY + headRadius * 0.42f)
                            quadraticTo(
                                headCenterX + headRadius * 0.08f,
                                headCenterY + headRadius * 0.22f,
                                headCenterX + headRadius * 0.38f,
                                headCenterY + headRadius * 0.42f
                            )
                        }
                        drawPath(frown, drawInk, style = Stroke(width = strokeBase * 0.52f, cap = StrokeCap.Round))
                    }
                    else -> {
                        // Confident idle / armed smirk
                        drawCircle(drawInk, radius = eyeR, center = Offset(leftEyeX, eyeY))
                        drawCircle(drawInk, radius = eyeR, center = Offset(rightEyeX, eyeY))
                        val browTilt = if (stage.isArmed) 0.12f else 0.0f
                        drawLine(drawInk, Offset(leftEyeX - headRadius * 0.18f, eyeY - headRadius * (0.28f + browTilt)), Offset(leftEyeX + headRadius * 0.18f, eyeY - headRadius * 0.18f), strokeBase * 0.55f, StrokeCap.Round)
                        drawLine(drawInk, Offset(rightEyeX - headRadius * 0.18f, eyeY - headRadius * 0.20f), Offset(rightEyeX + headRadius * 0.18f, eyeY - headRadius * (0.32f + browTilt)), strokeBase * 0.55f, StrokeCap.Round)
                        val smirk = Path().apply {
                            moveTo(headCenterX - headRadius * 0.26f, headCenterY + headRadius * 0.36f)
                            quadraticTo(
                                headCenterX + headRadius * 0.15f,
                                headCenterY + headRadius * (if (stage.isArmed) 0.60f else 0.52f),
                                headCenterX + headRadius * 0.46f,
                                headCenterY + headRadius * 0.22f
                            )
                        }
                        drawPath(smirk, drawInk, style = Stroke(width = strokeBase * 0.55f, cap = StrokeCap.Round))
                    }
                }
            }

            // 8. GUN (with aim bob, recoil kickback & muzzle flash burst!)
            if (showGun) {
                val gunLeft = w * 0.46f + gunKickX
                val gunTop = h * 0.41f + gunKickY
                val barrelEnd = w * 0.68f + gunKickX
                val barrelBottom = h * 0.50f + gunKickY
                val gripBottom = h * 0.61f + gunKickY

                withTransform({
                    if (recoil > 0.01f) {
                        rotate(degrees = -12f * recoil, pivot = Offset(gunLeft, gunTop + 4f))
                    }
                }) {
                    val gunPath = Path().apply {
                        moveTo(gunLeft, gunTop)
                        lineTo(barrelEnd, gunTop)
                        lineTo(barrelEnd, barrelBottom)
                        lineTo(gunLeft + w * 0.08f, barrelBottom)
                        lineTo(gunLeft + w * 0.06f, gripBottom)
                        lineTo(gunLeft, gripBottom)
                        close()
                    }
                    drawPath(
                        path = gunPath,
                        color = if (stage.isEliminated) drawInk.copy(alpha = 0.12f) else inkColor.copy(alpha = 0.14f)
                    )
                    drawPath(
                        path = gunPath,
                        color = drawInk,
                        style = Stroke(
                            width = strokeBase * 0.9f,
                            join = StrokeJoin.Round,
                            cap = StrokeCap.Round
                        )
                    )

                    // Muzzle flash star burst while firing!
                    if (isFiring && !stage.isEliminated) {
                        val flashX = barrelEnd + w * 0.04f
                        val flashY = (gunTop + barrelBottom) / 2f
                        drawCircle(
                            color = NotebookColors.HighlighterYellow,
                            radius = h * 0.11f,
                            center = Offset(flashX, flashY)
                        )
                        drawCircle(
                            color = NotebookColors.RedPen,
                            radius = h * 0.065f,
                            center = Offset(flashX + 2f, flashY)
                        )
                        drawLine(NotebookColors.HighlighterAmber, Offset(flashX, flashY - h * 0.14f), Offset(flashX, flashY + h * 0.14f), strokeBase, StrokeCap.Round)
                        drawLine(NotebookColors.HighlighterAmber, Offset(flashX - w * 0.02f, flashY), Offset(flashX + w * 0.12f, flashY), strokeBase, StrokeCap.Round)
                    }
                }

                // 9, 10, 11. BULLETS (1, 2, 3 bold red pen bullets floating from muzzle!)
                val bulletStartX = barrelEnd + w * 0.055f
                val bulletGap = w * 0.085f
                val bulletY = (gunTop + barrelBottom) / 2f
                val baseBulletR = (h * 0.055f).coerceIn(3f, 6.2f)

                for (i in 0 until 3) {
                    val bx = bulletStartX + i * bulletGap
                    val isLoaded = i < bullets
                    if (isLoaded) {
                        val hover = if (isAliveDrawn) sin(idlePhase * 1.5f + i * 0.9f) * 2.2f else 0f
                        val r = if (isReadyToFire) baseBulletR * pulse else baseBulletR
                        drawOval(
                            color = NotebookColors.RedPen,
                            topLeft = Offset(bx - r * 1.25f, bulletY + hover - r * 0.85f),
                            size = Size(r * 2.5f, r * 1.7f)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.7f),
                            radius = r * 0.28f,
                            center = Offset(bx - r * 0.25f, bulletY + hover - r * 0.25f)
                        )
                    } else if (!stage.isEliminated) {
                        drawCircle(
                            color = inkColor.copy(alpha = 0.22f),
                            radius = baseBulletR * 0.7f,
                            center = Offset(bx, bulletY),
                            style = Stroke(width = strokeBase * 0.4f)
                        )
                    }
                }
            }
        }

        // COMPLETED badge: crisp ink checkmark (disabled/retired winner — NOT eliminated!)
        if (stage.isCompleted) {
            val cx = w * 0.50f
            val cy = h * 0.48f
            val checkR = (h * 0.24f).coerceAtMost(w * 0.22f)
            drawCircle(
                color = NotebookColors.HighlighterYellow.copy(alpha = 0.78f),
                radius = checkR,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = inkColor,
                radius = checkR,
                center = Offset(cx, cy),
                style = Stroke(width = strokeBase * 0.85f)
            )
            val checkPath = Path().apply {
                moveTo(cx - checkR * 0.45f, cy + checkR * 0.05f)
                lineTo(cx - checkR * 0.12f, cy + checkR * 0.40f)
                lineTo(cx + checkR * 0.50f, cy - checkR * 0.35f)
            }
            drawPath(
                path = checkPath,
                color = inkColor,
                style = Stroke(
                    width = strokeBase * 1.15f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }

        // ELIMINATED big red pen X slash (never mirrored!)
        if (stage.isEliminated) {
            val padX = w * 0.14f
            val padY = h * 0.14f
            val xStroke = (strokeBase * 1.9f).coerceIn(4f, 8.5f)
            drawLine(
                color = NotebookColors.RedPen,
                start = Offset(padX, padY),
                end = Offset(w - padX, h - padY),
                strokeWidth = xStroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = NotebookColors.RedPen,
                start = Offset(w - padX, padY),
                end = Offset(padX, h - padY),
                strokeWidth = xStroke,
                cap = StrokeCap.Round
            )
        }
    }
}
