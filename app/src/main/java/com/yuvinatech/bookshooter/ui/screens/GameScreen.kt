package com.yuvinatech.bookshooter.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import com.yuvinatech.bookshooter.ui.theme.HandwritingFont
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yuvinatech.bookshooter.audio.SoundFxManager
import com.yuvinatech.bookshooter.game.CharacterStage
import com.yuvinatech.bookshooter.game.GameEngine
import com.yuvinatech.bookshooter.game.GameState
import com.yuvinatech.bookshooter.game.ODD_SLOTS
import com.yuvinatech.bookshooter.game.PlayerState
import com.yuvinatech.bookshooter.game.ShotEvent
import com.yuvinatech.bookshooter.game.TurnOutcomeType
import com.yuvinatech.bookshooter.online.OnlineRoomClient
import com.yuvinatech.bookshooter.online.OnlineSession
import com.yuvinatech.bookshooter.ui.components.DoodleCharacterCanvas
import com.yuvinatech.bookshooter.ui.components.FlippingBookDock
import com.yuvinatech.bookshooter.ui.components.NotebookPaperBackground
import com.yuvinatech.bookshooter.ui.theme.NotebookColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun GameScreen(
    matchId: Int,
    initialState: GameState,
    onlineSession: OnlineSession?,
    soundFx: SoundFxManager,
    onStateChanged: (GameState) -> Unit,
    onBackHome: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleSound: () -> Unit,
    onRestartMatch: () -> Unit
) {
    var gameState by remember(matchId) {
        mutableStateOf(initialState)
    }
    // Keep local sound/haptics settings synchronized live from parent
    LaunchedEffect(initialState.settings) {
        gameState = gameState.copy(
            settings = gameState.settings.copy(
                soundEnabled = initialState.settings.soundEnabled,
                hapticsEnabled = initialState.settings.hapticsEnabled,
                soundTheme = initialState.settings.soundTheme
            )
        )
    }

    val scope = rememberCoroutineScope()
    var isFlipping by remember { mutableStateOf(false) }
    var displayPage by remember(matchId) { mutableStateOf(initialState.lastPageOpened) }
    var lastEventHandled by remember(matchId) { mutableStateOf(initialState.eventCounter) }
    var selectedShooterSlot by remember(matchId) { mutableStateOf<Int?>(null) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var isOnlineConnected by remember(matchId) { mutableStateOf(true) }

    val isOnline = onlineSession != null
    val isWaitingForOpponent = isOnline && gameState.currentPlayerIndex != onlineSession!!.myPlayerIndex

    // Shot tracer animation state
    var activeShot by remember { mutableStateOf<ShotEvent?>(null) }
    val shotProgress = remember { Animatable(0f) }
    val shakeOffset = remember { Animatable(0f) }

    fun playShotFx(shot: ShotEvent) {
        soundFx.playGunshot()
        activeShot = shot
        scope.launch {
            shotProgress.snapTo(0f)
            shotProgress.animateTo(1f, animationSpec = tween(durationMillis = 360, easing = LinearEasing))
            activeShot = null
        }
        scope.launch {
            val offsets = listOf(14f, -12f, 9f, -6f, 0f)
            for (dx in offsets) {
                shakeOffset.animateTo(dx, animationSpec = tween(42))
            }
        }
    }

    fun playOutcomeFx(state: GameState) {
        when (state.lastTurn.outcome) {
            TurnOutcomeType.EVEN_NO_GAME,
            TurnOutcomeType.SLOT_ELIMINATED_SKIP -> soundFx.playNoGame()
            TurnOutcomeType.DEVELOPED -> soundFx.playPenDraw()
            TurnOutcomeType.GUN_ARMED -> soundFx.playGunLoaded()
            TurnOutcomeType.AUTO_SHOT_ELIMINATE,
            TurnOutcomeType.MANUAL_SHOT_ELIMINATE -> {
                state.pendingShot?.let { playShotFx(it) }
            }
            TurnOutcomeType.VICTORY -> {
                state.pendingShot?.let { playShotFx(it) }
                scope.launch {
                    delay(320)
                    soundFx.playVictory()
                }
            }
            else -> {}
        }
    }

    // Online live polling loop (syncs opponent moves automatically)
    LaunchedEffect(onlineSession?.roomCode, matchId) {
        val session = onlineSession ?: return@LaunchedEffect
        while (true) {
            delay(900)
            if (!isFlipping) {
                val res = OnlineRoomClient.fetchRoom(session.serverUrl, session.roomCode, gameState.settings)
                res.onSuccess { snap ->
                    isOnlineConnected = true
                    val remote = snap.state
                    if (remote.eventCounter != lastEventHandled || remote.turnNumber != gameState.turnNumber || remote.players != gameState.players) {
                        val isNewEvent = remote.eventCounter > lastEventHandled
                        lastEventHandled = remote.eventCounter
                        displayPage = remote.lastPageOpened
                        gameState = remote
                        onStateChanged(remote)
                        if (isNewEvent) {
                            playOutcomeFx(remote)
                        }
                    }
                }.onFailure {
                    isOnlineConnected = false
                }
            }
        }
    }

    fun applyFlipTurn() {
        if (isFlipping || gameState.isGameOver || isWaitingForOpponent) return
        selectedShooterSlot = null
        isFlipping = true
        soundFx.playPageFlip()

        scope.launch {
            if (onlineSession != null) {
                val startMs = System.currentTimeMillis()
                val serverCall = OnlineRoomClient.sendAction(
                    session = onlineSession,
                    type = "flip",
                    settings = gameState.settings
                )
                // Ensure a full ~1 second 3D page-flip suspense before revealing the page!
                val remaining = (1000L - (System.currentTimeMillis() - startMs)).coerceAtLeast(0L)
                var elapsed = 0L
                while (elapsed < remaining) {
                    displayPage = GameEngine.randomPage(gameState.settings.maxBookPages)
                    if (elapsed in 420L..500L) soundFx.playPageFlip()
                    val step = 80L
                    delay(step)
                    elapsed += step
                }
                serverCall.onSuccess { snap ->
                    val next = snap.state
                    lastEventHandled = next.eventCounter
                    displayPage = next.lastPageOpened
                    gameState = next
                    onStateChanged(next)
                    playOutcomeFx(next)
                }.onFailure { err ->
                    gameState = gameState.copy(
                        lastTurn = gameState.lastTurn.copy(
                            message = err.message ?: "Connection issue. Try again."
                        )
                    )
                }
                isFlipping = false
                return@launch
            }

            // Local / AI robust 1-second (1000ms) page-flip suspense before reveal!
            val riffleSteps = 12
            val stepDelay = 1000L / riffleSteps
            for (i in 0 until riffleSteps) {
                displayPage = GameEngine.randomPage(gameState.settings.maxBookPages)
                if (i == riffleSteps / 2) soundFx.playPageFlip()
                delay(stepDelay)
            }
            val finalPage = GameEngine.randomPage(gameState.settings.maxBookPages)
            displayPage = finalPage

            val next = GameEngine.applyBookFlip(gameState, finalPage)
            gameState = next
            onStateChanged(next)
            playOutcomeFx(next)
            isFlipping = false
        }
    }

    fun applyAttackTurn(shooterSlot: Int, targetSlot: Int) {
        if (isFlipping || gameState.isGameOver || isWaitingForOpponent) return
        selectedShooterSlot = null
        if (onlineSession != null) {
            isFlipping = true
            scope.launch {
                val res = OnlineRoomClient.sendAction(
                    session = onlineSession,
                    type = "attack",
                    shooterSlot = shooterSlot,
                    targetSlot = targetSlot,
                    settings = gameState.settings
                )
                res.onSuccess { snap ->
                    val next = snap.state
                    lastEventHandled = next.eventCounter
                    displayPage = next.lastPageOpened
                    gameState = next
                    onStateChanged(next)
                    playOutcomeFx(next)
                }.onFailure { err ->
                    gameState = gameState.copy(
                        lastTurn = gameState.lastTurn.copy(
                            message = err.message ?: "Attack failed. Check connection."
                        )
                    )
                }
                isFlipping = false
            }
            return
        }

        val next = GameEngine.applyManualAttack(gameState, shooterSlot, targetSlot)
        if (next == gameState) return
        gameState = next
        onStateChanged(next)
        playOutcomeFx(next)
    }

    fun onGunSelected(shooterSlot: Int) {
        if (isFlipping || gameState.isGameOver || isWaitingForOpponent) return
        val targets = GameEngine.getValidTargetSlots(gameState, gameState.currentPlayerIndex)
        if (targets.isEmpty()) return
        if (targets.size == 1) {
            applyAttackTurn(shooterSlot, targets.first())
        } else {
            selectedShooterSlot = if (selectedShooterSlot == shooterSlot) null else shooterSlot
        }
    }

    fun triggerRestart() {
        selectedShooterSlot = null
        if (onlineSession != null) {
            scope.launch {
                val res = OnlineRoomClient.sendAction(
                    session = onlineSession,
                    type = "restart",
                    settings = gameState.settings
                )
                res.onSuccess { snap ->
                    lastEventHandled = snap.state.eventCounter
                    displayPage = null
                    isFlipping = false
                    activeShot = null
                    gameState = snap.state
                    onStateChanged(snap.state)
                }
            }
        } else {
            displayPage = null
            isFlipping = false
            activeShot = null
            onRestartMatch()
        }
    }

    // Automatic AI turn when playing Solo vs Bot
    LaunchedEffect(gameState.currentPlayerIndex, gameState.isGameOver, isFlipping) {
        if (!isOnline && !gameState.isGameOver && !isFlipping && gameState.currentPlayer.isAi) {
            delay(650)
            val aiShot = GameEngine.pickAiAttack(gameState)
            if (aiShot != null) {
                applyAttackTurn(aiShot.first, aiShot.second)
            } else {
                applyFlipTurn()
            }
        }
    }

    val p1 = gameState.players[0]
    val p2 = gameState.players[1]
    val readySlots = if (isWaitingForOpponent) emptyList() else GameEngine.getReadyAttackSlots(gameState, gameState.currentPlayerIndex)
    val validTargets = if (selectedShooterSlot != null && !isWaitingForOpponent) {
        GameEngine.getValidTargetSlots(gameState, gameState.currentPlayerIndex)
    } else emptyList()
    val activeColor = if (gameState.currentPlayerIndex == 0) NotebookColors.Player1Ink else NotebookColors.Player2Ink

    NotebookPaperBackground(showMarginLine = false) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .graphicsLayer { translationX = shakeOffset.value }
        ) {
            // Compact Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBackHome, modifier = Modifier.size(38.dp)) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = NotebookColors.InkCharcoal
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = activeColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.2.dp, activeColor)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(activeColor)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${gameState.currentPlayer.name}'s Turn",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = activeColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleSound, modifier = Modifier.size(36.dp)) {
                        Icon(
                            if (gameState.settings.soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = "Sound",
                            tint = NotebookColors.InkCharcoal,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Box {
                        IconButton(onClick = { showOverflowMenu = true }, modifier = Modifier.size(36.dp)) {
                            Icon(
                                Icons.Rounded.MoreVert,
                                contentDescription = "More options",
                                tint = NotebookColors.InkCharcoal,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Rules", fontFamily = HandwritingFont, fontWeight = FontWeight.Bold) },
                                leadingIcon = {
                                    Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null)
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    onOpenRules()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Settings & Sounds", fontFamily = HandwritingFont, fontWeight = FontWeight.Bold) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Settings, contentDescription = null)
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    onOpenSettings()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Restart Match", fontFamily = HandwritingFont, fontWeight = FontWeight.Bold) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Replay, contentDescription = null)
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    triggerRestart()
                                }
                            )
                        }
                    }
                }
            }

            // Room code badge with live connection dot when playing online
            if (onlineSession != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 2.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isOnlineConnected) NotebookColors.Player2Ink else NotebookColors.HighlighterAmber)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isOnlineConnected) {
                            "ROOM: ${onlineSession.roomCode} • YOU: ${if (onlineSession.myPlayerIndex == 0) p1.name else p2.name}"
                        } else {
                            "ROOM: ${onlineSession.roomCode} • Reconnecting..."
                        },
                        fontSize = 10.sp,
                        fontFamily = HandwritingFont,
                        fontWeight = FontWeight.Bold,
                        color = if (isOnlineConnected) NotebookColors.InkMuted else NotebookColors.HighlighterAmber
                    )
                }
            }

            // Two-Column Player Header Strip with Live Kill Scoreboard!
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerColumnHeader(
                    player = p1,
                    inkColor = NotebookColors.Player1Ink,
                    isActive = gameState.currentPlayerIndex == 0 && !gameState.isGameOver,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    modifier = Modifier.padding(horizontal = 6.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = NotebookColors.HighlighterYellow.copy(alpha = 0.72f),
                    border = BorderStroke(1.2.dp, NotebookColors.InkCharcoal.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "KILLS",
                            fontFamily = HandwritingFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.sp,
                            color = NotebookColors.InkMuted
                        )
                        Text(
                            text = "${p1.eliminations}–${p2.eliminations}",
                            fontFamily = HandwritingFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            color = NotebookColors.RedPen
                        )
                    }
                }
                PlayerColumnHeader(
                    player = p2,
                    inkColor = NotebookColors.Player2Ink,
                    isActive = gameState.currentPlayerIndex == 1 && !gameState.isGameOver,
                    modifier = Modifier.weight(1f)
                )
            }

            // Floating target-selection cancel pill when aiming a loaded gun
            if (selectedShooterSlot != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = NotebookColors.RedPenSoft,
                        border = BorderStroke(1.2.dp, NotebookColors.RedPen)
                    ) {
                        Row(
                            modifier = Modifier
                                .clickable { selectedShooterSlot = null }
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Cancel targeting",
                                tint = NotebookColors.RedPen,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Aiming Gun #$selectedShooterSlot — Tap enemy or Cancel",
                                fontFamily = HandwritingFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = NotebookColors.RedPen
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // 5 Horizontal Duel Rows: 1, 3, 5, 7, 9 (with full-arena diagonal bullet tracer!)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ODD_SLOTS.forEach { slot ->
                        val isHighlighted = gameState.highlightedSlot == slot
                        val p1CanFire = GameEngine.canAttackWithSlot(gameState, 0, slot) && !p1.isAi && !isFlipping && (!isOnline || onlineSession?.myPlayerIndex == 0)
                        val p2CanFire = GameEngine.canAttackWithSlot(gameState, 1, slot) && !p2.isAi && !isFlipping && (!isOnline || onlineSession?.myPlayerIndex == 1)
                        val p1IsTarget = gameState.currentPlayerIndex == 1 && slot in validTargets
                        val p2IsTarget = gameState.currentPlayerIndex == 0 && slot in validTargets
                        val p1Threat = p2.slots.values.any { it.isArmed } && p1.stageOf(slot).isAlive && !p1.stageOf(slot).isEmpty
                        val p2Threat = p1.slots.values.any { it.isArmed } && p2.stageOf(slot).isAlive && !p2.stageOf(slot).isEmpty

                        DuelSlotRow(
                            slotNumber = slot,
                            p1Stage = p1.stageOf(slot),
                            p2Stage = p2.stageOf(slot),
                            isHighlighted = isHighlighted,
                            p1CanFire = p1CanFire,
                            p2CanFire = p2CanFire,
                            p1IsSelectedGun = gameState.currentPlayerIndex == 0 && selectedShooterSlot == slot,
                            p2IsSelectedGun = gameState.currentPlayerIndex == 1 && selectedShooterSlot == slot,
                            p1IsTarget = p1IsTarget,
                            p2IsTarget = p2IsTarget,
                            p1UnderThreat = p1Threat,
                            p2UnderThreat = p2Threat,
                            p1IsFiring = activeShot?.let { it.shooterIndex == 0 && it.shooterSlot == slot } == true,
                            p2IsFiring = activeShot?.let { it.shooterIndex == 1 && it.shooterSlot == slot } == true,
                            onP1Click = {
                                if (p1IsTarget && selectedShooterSlot != null) {
                                    applyAttackTurn(selectedShooterSlot!!, slot)
                                } else if (p1CanFire) {
                                    onGunSelected(slot)
                                }
                            },
                            onP2Click = {
                                if (p2IsTarget && selectedShooterSlot != null) {
                                    applyAttackTurn(selectedShooterSlot!!, slot)
                                } else if (p2CanFire) {
                                    onGunSelected(slot)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )
                    }
                }

                // Full-Arena Diagonal Bullet Tracer Beam!
                val shot = activeShot
                if (shot != null) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val sRow = ODD_SLOTS.indexOf(shot.shooterSlot).coerceAtLeast(0)
                        val tRow = ODD_SLOTS.indexOf(shot.targetSlot).coerceAtLeast(0)
                        val rowH = size.height / ODD_SLOTS.size.toFloat()

                        val startX = if (shot.shooterIndex == 0) size.width * 0.34f else size.width * 0.66f
                        val endX = if (shot.shooterIndex == 0) size.width * 0.78f else size.width * 0.22f
                        val startY = sRow * rowH + rowH * 0.44f
                        val endY = tRow * rowH + rowH * 0.44f

                        val p = shotProgress.value
                        val tailP = (p - 0.22f).coerceAtLeast(0f)
                        val headX = startX + (endX - startX) * p
                        val headY = startY + (endY - startY) * p
                        val tailX = startX + (endX - startX) * tailP
                        val tailY = startY + (endY - startY) * tailP

                        drawLine(
                            color = NotebookColors.HighlighterAmber,
                            start = Offset(tailX, tailY),
                            end = Offset(headX, headY),
                            strokeWidth = 10f,
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = NotebookColors.RedPen,
                            radius = 12f,
                            center = Offset(headX, headY)
                        )
                        if (p > 0.75f) {
                            val boom = (p - 0.75f) * 4f
                            drawCircle(
                                color = NotebookColors.RedPen.copy(alpha = (1f - boom).coerceIn(0f, 1f)),
                                radius = 16f + boom * 36f,
                                center = Offset(endX, endY)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Bottom Flipping Book Dock
            FlippingBookDock(
                displayPage = displayPage,
                isFlipping = isFlipping,
                isAiTurn = (gameState.currentPlayer.isAi || isWaitingForOpponent) && !gameState.isGameOver,
                activePlayerName = if (isWaitingForOpponent) "Waiting: ${gameState.currentPlayer.name}" else gameState.currentPlayer.name,
                activePlayerColor = activeColor,
                readyAttackSlots = readySlots,
                lastResultMessage = if (selectedShooterSlot != null) {
                    "Gun #$selectedShooterSlot armed! Tap ANY highlighted enemy slot to shoot!"
                } else {
                    gameState.lastTurn.message
                },
                onFlipClick = { applyFlipTurn() },
                onAttackSlot = { slot -> onGunSelected(slot) }
            )
        }

        // Victory overlay dialog
        if (gameState.isGameOver) {
            VictoryDialog(
                state = gameState,
                onPlayAgain = { triggerRestart() },
                onGoHome = onBackHome
            )
        }
    }
}

@Composable
private fun PlayerColumnHeader(
    player: PlayerState,
    inkColor: Color,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = if (isActive) inkColor.copy(alpha = 0.12f) else NotebookColors.PaperCard.copy(alpha = 0.78f),
        border = BorderStroke(
            width = if (isActive) 2.dp else 1.dp,
            color = if (isActive) inkColor else NotebookColors.RuleLineBlue
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = player.name,
                fontWeight = FontWeight.Black,
                fontSize = 13.sp,
                color = inkColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            // 5 slot dots (solid = active, yellow = completed/won kill, faded red = eliminated)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                ODD_SLOTS.forEach { slot ->
                    val st = player.stageOf(slot)
                    val dotColor = when {
                        st.isCompleted -> NotebookColors.HighlighterAmber
                        st.isEliminated -> NotebookColors.RedPen.copy(alpha = 0.25f)
                        else -> inkColor
                    }
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }
        }
    }
}

@Composable
private fun DuelSlotRow(
    slotNumber: Int,
    p1Stage: CharacterStage,
    p2Stage: CharacterStage,
    isHighlighted: Boolean,
    p1CanFire: Boolean,
    p2CanFire: Boolean,
    p1IsSelectedGun: Boolean,
    p2IsSelectedGun: Boolean,
    p1IsTarget: Boolean,
    p2IsTarget: Boolean,
    p1UnderThreat: Boolean,
    p2UnderThreat: Boolean,
    p1IsFiring: Boolean,
    p2IsFiring: Boolean,
    onP1Click: () -> Unit,
    onP2Click: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        shape = RoundedCornerShape(14.dp),
        color = if (isHighlighted) {
            NotebookColors.HighlighterYellow.copy(alpha = 0.35f)
        } else {
            NotebookColors.PaperCard.copy(alpha = 0.72f)
        },
        border = BorderStroke(
            width = if (isHighlighted) 1.8.dp else 1.dp,
            color = if (isHighlighted) NotebookColors.HighlighterAmber else NotebookColors.RuleLineBlue.copy(alpha = 0.85f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Player 1 Slot Cell
            CharacterSlotCell(
                stage = p1Stage,
                inkColor = NotebookColors.Player1Ink,
                faceRight = true,
                canFire = p1CanFire,
                isSelectedGun = p1IsSelectedGun,
                isTargetable = p1IsTarget,
                isUnderThreat = p1UnderThreat,
                isFiring = p1IsFiring,
                onClick = onP1Click,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )

            // Center Odd Number Margin Badge
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        if (isHighlighted) NotebookColors.HighlighterYellow
                        else NotebookColors.PaperCream
                    )
                    .padding(2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$slotNumber",
                    fontFamily = HandwritingFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                    color = NotebookColors.RedPen
                )
            }

            // Player 2 Slot Cell (mirrored so guns face Player 1!)
            CharacterSlotCell(
                stage = p2Stage,
                inkColor = NotebookColors.Player2Ink,
                faceRight = false,
                canFire = p2CanFire,
                isSelectedGun = p2IsSelectedGun,
                isTargetable = p2IsTarget,
                isUnderThreat = p2UnderThreat,
                isFiring = p2IsFiring,
                onClick = onP2Click,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun CharacterSlotCell(
    stage: CharacterStage,
    inkColor: Color,
    faceRight: Boolean,
    canFire: Boolean,
    isSelectedGun: Boolean,
    isTargetable: Boolean,
    isUnderThreat: Boolean,
    isFiring: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clickable = canFire || isTargetable
    Surface(
        modifier = modifier
            .then(if (clickable) Modifier.clickable { onClick() } else Modifier),
        shape = RoundedCornerShape(10.dp),
        color = when {
            isTargetable -> NotebookColors.RedPenSoft.copy(alpha = 0.7f)
            isSelectedGun -> NotebookColors.HighlighterYellow.copy(alpha = 0.65f)
            else -> Color.Transparent
        },
        border = when {
            isTargetable -> BorderStroke(2.dp, NotebookColors.RedPen)
            isSelectedGun -> BorderStroke(2.dp, NotebookColors.HighlighterAmber)
            else -> null
        }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            DoodleCharacterCanvas(
                stage = stage,
                inkColor = inkColor,
                faceRight = faceRight,
                isReadyToFire = canFire || isSelectedGun,
                isUnderThreat = isUnderThreat,
                isFiring = isFiring,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 12.dp)
            )

            // Stage tag chip along the bottom edge
            val badgeColor = when {
                isTargetable -> NotebookColors.RedPen
                isSelectedGun -> NotebookColors.InkCharcoal
                stage.isEliminated -> NotebookColors.RedPen
                stage.isCompleted -> inkColor
                canFire -> NotebookColors.RedPen
                stage.isArmed -> NotebookColors.HighlighterAmber
                stage.isEmpty -> NotebookColors.InkMuted.copy(alpha = 0.55f)
                else -> inkColor.copy(alpha = 0.85f)
            }
            val badgeText = when {
                isTargetable -> "TARGET!"
                isSelectedGun -> "PICK ENEMY"
                stage.isEliminated -> "OUT"
                stage.isCompleted -> "DONE ✓"
                canFire -> "TAP FIRE!"
                stage.isArmed -> "3/3 READY"
                else -> stage.shortLabel
            }
            Text(
                text = badgeText,
                fontSize = 9.sp,
                fontFamily = HandwritingFont,
                fontWeight = FontWeight.ExtraBold,
                color = badgeColor,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp)
            )
        }
    }
}
