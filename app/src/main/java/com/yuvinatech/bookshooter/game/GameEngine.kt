package com.yuvinatech.bookshooter.game

import kotlin.random.Random

object GameEngine {

    fun createNewGame(
        player1Name: String,
        player2Name: String,
        mode: GameMode,
        settings: GameSettings
    ): GameState {
        val p1 = PlayerState(
            id = 0,
            name = player1Name.trim().ifBlank { "Player 1" },
            isAi = false
        )
        val p2 = PlayerState(
            id = 1,
            name = player2Name.trim().ifBlank { if (mode == GameMode.VS_AI) "Notebook Bot" else "Player 2" },
            isAi = (mode == GameMode.VS_AI)
        )
        return GameState(
            players = listOf(p1, p2),
            currentPlayerIndex = 0,
            mode = mode,
            settings = settings,
            lastTurn = LastTurnSummary(
                actorName = p1.name,
                pageNumber = null,
                lastDigit = null,
                outcome = TurnOutcomeType.GAME_START,
                message = "${p1.name}, open the book! Odd digit develops, even = No Game."
            )
        )
    }

    fun randomPage(maxPages: Int, random: Random = Random.Default): Int {
        val safeMax = maxPages.coerceAtLeast(10)
        return random.nextInt(1, safeMax + 1)
    }

    /**
     * Returns all odd slot numbers where [playerIndex] currently has a 3/3 loaded gun
     * and the opponent has at least one valid target anywhere on their column.
     */
    fun getReadyAttackSlots(state: GameState, playerIndex: Int = state.currentPlayerIndex): List<Int> {
        if (state.isGameOver) return emptyList()
        val shooter = state.players[playerIndex]
        val targets = getValidTargetSlots(state, playerIndex)
        if (targets.isEmpty()) return emptyList()
        return ODD_SLOTS.filter { slot -> shooter.stageOf(slot).isArmed }
    }

    /**
     * Returns all valid opponent slot numbers that [shooterIndex] can shoot under [state.settings.attackRule].
     */
    fun getValidTargetSlots(state: GameState, shooterIndex: Int = state.currentPlayerIndex): List<Int> {
        if (state.isGameOver) return emptyList()
        val target = state.players[1 - shooterIndex]
        return ODD_SLOTS.filter { slot -> isValidTarget(target.stageOf(slot), state.settings.attackRule) }
    }

    fun canAttackWithSlot(state: GameState, shooterIndex: Int, shooterSlot: Int): Boolean {
        if (state.isGameOver || shooterIndex != state.currentPlayerIndex) return false
        val shooter = state.players[shooterIndex]
        return shooter.stageOf(shooterSlot).isArmed && getValidTargetSlots(state, shooterIndex).isNotEmpty()
    }

    fun canAttackTarget(state: GameState, shooterIndex: Int, shooterSlot: Int, targetSlot: Int): Boolean {
        if (state.isGameOver || shooterIndex != state.currentPlayerIndex) return false
        val shooter = state.players[shooterIndex]
        val target = state.players[1 - shooterIndex]
        return shooter.stageOf(shooterSlot).isArmed && isValidTarget(target.stageOf(targetSlot), state.settings.attackRule)
    }

    // Backwards-compatible alias for straight-across checks
    fun canAttackSlot(state: GameState, shooterIndex: Int, slot: Int): Boolean =
        canAttackWithSlot(state, shooterIndex, slot)

    private fun isValidTarget(targetStage: CharacterStage, rule: AttackRule): Boolean {
        if (targetStage.isDisabled) return false
        return when (rule) {
            AttackRule.DEVELOPED_ONLY -> !targetStage.isEmpty
            AttackRule.ANY_OPEN_SLOT -> true
        }
    }

    /**
     * Applies one book-flip turn using the provided [pageNumber].
     * Only the last digit of [pageNumber] counts:
     * - Even (0, 2, 4, 6, 8): No Game, turn passes.
     * - Odd (1, 3, 5, 7, 9): Develops slot, or auto-fires if armed with valid target.
     */
    fun applyBookFlip(state: GameState, pageNumber: Int): GameState {
        if (state.isGameOver) return state

        val actorIdx = state.currentPlayerIndex
        val oppIdx = 1 - actorIdx
        val actor = state.players[actorIdx]
        val opponent = state.players[oppIdx]
        val lastDigit = pageNumber % 10
        val nextCounter = state.eventCounter + 1

        // Even digit -> No Game
        if (lastDigit % 2 == 0) {
            val updatedActor = actor.copy(
                pagesFlipped = actor.pagesFlipped + 1,
                evenRolls = actor.evenRolls + 1
            )
            val players = state.players.toMutableList().apply { this[actorIdx] = updatedActor }
            return state.copy(
                players = players,
                currentPlayerIndex = oppIdx,
                turnNumber = state.turnNumber + 1,
                lastPageOpened = pageNumber,
                lastDigit = lastDigit,
                highlightedSlot = null,
                pendingShot = null,
                eventCounter = nextCounter,
                lastTurn = LastTurnSummary(
                    actorName = actor.name,
                    pageNumber = pageNumber,
                    lastDigit = lastDigit,
                    outcome = TurnOutcomeType.EVEN_NO_GAME,
                    message = "Page $pageNumber → $lastDigit is even! No Game."
                )
            )
        }

        val currentStage = actor.stageOf(lastDigit)

        // Slot already eliminated or completed -> cannot draw here
        if (currentStage.isDisabled) {
            val updatedActor = actor.copy(pagesFlipped = actor.pagesFlipped + 1)
            val players = state.players.toMutableList().apply { this[actorIdx] = updatedActor }
            val reason = if (currentStage.isCompleted) {
                "Page $pageNumber → #$lastDigit already completed (DONE)! No turn."
            } else {
                "Page $pageNumber → #$lastDigit is already eliminated! No turn."
            }
            return state.copy(
                players = players,
                currentPlayerIndex = oppIdx,
                turnNumber = state.turnNumber + 1,
                lastPageOpened = pageNumber,
                lastDigit = lastDigit,
                highlightedSlot = lastDigit,
                pendingShot = null,
                eventCounter = nextCounter,
                lastTurn = LastTurnSummary(
                    actorName = actor.name,
                    pageNumber = pageNumber,
                    lastDigit = lastDigit,
                    outcome = TurnOutcomeType.SLOT_ELIMINATED_SKIP,
                    slotAffected = lastDigit,
                    message = reason
                )
            )
        }

        // Slot already has 3 bullets loaded!
        if (currentStage.isArmed) {
            val validTargets = getValidTargetSlots(state, actorIdx)
            if (validTargets.isNotEmpty()) {
                // Prefer straight across; otherwise target opponent's most developed valid slot
                val chosenTarget = if (lastDigit in validTargets) {
                    lastDigit
                } else {
                    validTargets.maxByOrNull { opponent.stageOf(it).order } ?: validTargets.first()
                }
                return executeEliminationShot(
                    state = state,
                    shooterIdx = actorIdx,
                    shooterSlot = lastDigit,
                    targetSlot = chosenTarget,
                    pageNumber = pageNumber,
                    isAuto = true
                )
            } else {
                val updatedActor = actor.copy(pagesFlipped = actor.pagesFlipped + 1)
                val players = state.players.toMutableList().apply { this[actorIdx] = updatedActor }
                val holdReason = "Gun #$lastDigit full (3/3)! Waiting for opponent to draw a character."
                return state.copy(
                    players = players,
                    currentPlayerIndex = oppIdx,
                    turnNumber = state.turnNumber + 1,
                    lastPageOpened = pageNumber,
                    lastDigit = lastDigit,
                    highlightedSlot = lastDigit,
                    pendingShot = null,
                    eventCounter = nextCounter,
                    lastTurn = LastTurnSummary(
                        actorName = actor.name,
                        pageNumber = pageNumber,
                        lastDigit = lastDigit,
                        outcome = TurnOutcomeType.AMMO_FULL_HOLD,
                        slotAffected = lastDigit,
                        message = "Page $pageNumber → $holdReason"
                    )
                )
            }
        }

        // Normal progression: Head -> Body -> Left Hand -> Right Hand -> Left Leg -> Right Leg -> Face -> Gun -> Bullet 1..3
        val newStage = currentStage.nextStage()
        val updatedSlots = actor.slots.toMutableMap().apply { this[lastDigit] = newStage }
        val updatedActor = actor.copy(
            slots = updatedSlots,
            pagesFlipped = actor.pagesFlipped + 1
        )
        val players = state.players.toMutableList().apply { this[actorIdx] = updatedActor }

        val outcome = if (newStage.isArmed) TurnOutcomeType.GUN_ARMED else TurnOutcomeType.DEVELOPED
        val msg = when (newStage) {
            CharacterStage.HEAD -> "Page $pageNumber → +$lastDigit! Head drawn!"
            CharacterStage.BODY -> "Page $pageNumber → +$lastDigit! Body drawn!"
            CharacterStage.LEFT_HAND -> "Page $pageNumber → +$lastDigit! Left hand drawn!"
            CharacterStage.RIGHT_HAND -> "Page $pageNumber → +$lastDigit! Right hand drawn!"
            CharacterStage.LEFT_LEG -> "Page $pageNumber → +$lastDigit! Left leg drawn!"
            CharacterStage.RIGHT_LEG -> "Page $pageNumber → +$lastDigit! Right leg drawn!"
            CharacterStage.FACE -> "Page $pageNumber → +$lastDigit! Face drawn!"
            CharacterStage.GUN -> "Page $pageNumber → +$lastDigit! Gun drawn!"
            CharacterStage.BULLET_1 -> "Page $pageNumber → +$lastDigit! Bullet 1/3 loaded!"
            CharacterStage.BULLET_2 -> "Page $pageNumber → +$lastDigit! Bullet 2/3 loaded!"
            CharacterStage.BULLET_3 -> "Page $pageNumber → +$lastDigit! 3/3 LOADED — Ready to FIRE!"
            else -> "Page $pageNumber → +$lastDigit!"
        }

        return state.copy(
            players = players,
            currentPlayerIndex = oppIdx,
            turnNumber = state.turnNumber + 1,
            lastPageOpened = pageNumber,
            lastDigit = lastDigit,
            highlightedSlot = lastDigit,
            pendingShot = null,
            eventCounter = nextCounter,
            lastTurn = LastTurnSummary(
                actorName = actor.name,
                pageNumber = pageNumber,
                lastDigit = lastDigit,
                outcome = outcome,
                slotAffected = lastDigit,
                message = msg
            )
        )
    }

    /**
     * Fires a loaded (3/3) gun on [shooterSlot] at ANY valid opponent [targetSlot],
     * spending 1 bullet and permanently eliminating that slot on the opponent's side.
     */
    fun applyManualAttack(state: GameState, shooterSlot: Int, targetSlot: Int = shooterSlot): GameState {
        if (!canAttackTarget(state, state.currentPlayerIndex, shooterSlot, targetSlot)) return state
        return executeEliminationShot(
            state = state,
            shooterIdx = state.currentPlayerIndex,
            shooterSlot = shooterSlot,
            targetSlot = targetSlot,
            pageNumber = null,
            isAuto = false
        )
    }

    private fun executeEliminationShot(
        state: GameState,
        shooterIdx: Int,
        shooterSlot: Int,
        targetSlot: Int,
        pageNumber: Int?,
        isAuto: Boolean
    ): GameState {
        val oppIdx = 1 - shooterIdx
        val shooter = state.players[shooterIdx]
        val opponent = state.players[oppIdx]
        val nextCounter = state.eventCounter + 1

        // Shooter is disabled (COMPLETED / NOT eliminated!), target is OUT (ELIMINATED)!
        val shooterSlots = shooter.slots.toMutableMap().apply {
            this[shooterSlot] = CharacterStage.COMPLETED
        }
        val updatedShooter = shooter.copy(
            slots = shooterSlots,
            pagesFlipped = if (pageNumber != null) shooter.pagesFlipped + 1 else shooter.pagesFlipped,
            shotsFired = shooter.shotsFired + 1,
            eliminations = shooter.eliminations + 1
        )

        // Eliminate opponent's chosen target slot permanently
        val oppSlots = opponent.slots.toMutableMap().apply {
            this[targetSlot] = CharacterStage.ELIMINATED
        }
        val updatedOpponent = opponent.copy(slots = oppSlots)

        val players = listOf(
            if (shooterIdx == 0) updatedShooter else updatedOpponent,
            if (shooterIdx == 1) updatedShooter else updatedOpponent
        )

        // Game ends when either player has no active slots remaining to play!
        val isMatchOver = updatedShooter.activeCount == 0 || updatedOpponent.activeCount == 0
        val winnerIdx = if (isMatchOver) {
            when {
                updatedShooter.eliminations != updatedOpponent.eliminations ->
                    if (updatedShooter.eliminations > updatedOpponent.eliminations) shooterIdx else oppIdx
                updatedShooter.aliveCount != updatedOpponent.aliveCount ->
                    if (updatedShooter.aliveCount > updatedOpponent.aliveCount) shooterIdx else oppIdx
                else -> shooterIdx
            }
        } else null

        val shotEvent = ShotEvent(
            id = nextCounter,
            shooterIndex = shooterIdx,
            targetIndex = oppIdx,
            shooterSlot = shooterSlot,
            targetSlot = targetSlot
        )

        val winner = winnerIdx?.let { players[it] }
        val loser = winnerIdx?.let { players[1 - it] }
        val msg = when {
            isMatchOver && winner != null && loser != null ->
                "MATCH OVER! ${winner.name} WINS (${winner.eliminations}–${loser.eliminations} kills)!"
            isAuto && pageNumber != null ->
                "Page $pageNumber → Auto-FIRE #$shooterSlot! Opponent #$targetSlot OUT, your #$shooterSlot DONE!"
            shooterSlot == targetSlot ->
                "BANG! #$shooterSlot KO'd opponent's #$targetSlot! Your #$shooterSlot is DONE."
            else ->
                "BANG! #$shooterSlot KO'd opponent's #$targetSlot! Your #$shooterSlot is DONE."
        }

        val outcome = when {
            isMatchOver -> TurnOutcomeType.VICTORY
            isAuto -> TurnOutcomeType.AUTO_SHOT_ELIMINATE
            else -> TurnOutcomeType.MANUAL_SHOT_ELIMINATE
        }

        return state.copy(
            players = players,
            currentPlayerIndex = if (isMatchOver && winnerIdx != null) winnerIdx else oppIdx,
            turnNumber = if (isMatchOver) state.turnNumber else state.turnNumber + 1,
            lastPageOpened = pageNumber ?: state.lastPageOpened,
            lastDigit = if (pageNumber != null) shooterSlot else state.lastDigit,
            highlightedSlot = targetSlot,
            winnerIndex = winnerIdx,
            pendingShot = shotEvent,
            eventCounter = nextCounter,
            lastTurn = LastTurnSummary(
                actorName = shooter.name,
                pageNumber = pageNumber,
                lastDigit = if (pageNumber != null) shooterSlot else null,
                outcome = outcome,
                slotAffected = targetSlot,
                message = msg
            )
        )
    }

    /**
     * Picks the best (shooterSlot, targetSlot) pair for AI if any loaded gun can shoot.
     * Prioritizes eliminating the opponent's highest-developed slot anywhere on their column!
     */
    fun pickAiAttack(state: GameState): Pair<Int, Int>? {
        val readyGuns = getReadyAttackSlots(state, state.currentPlayerIndex)
        if (readyGuns.isEmpty()) return null
        val targets = getValidTargetSlots(state, state.currentPlayerIndex)
        if (targets.isEmpty()) return null
        val opponent = state.opponentPlayer
        val bestTarget = targets.maxByOrNull { slot -> opponent.stageOf(slot).order } ?: targets.first()
        val chosenGun = if (bestTarget in readyGuns) bestTarget else readyGuns.first()
        return chosenGun to bestTarget
    }
}
