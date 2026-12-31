package com.yuvinatech.bookshooter.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

    @Test
    fun `even page results in no game and passes turn`() {
        val initial = GameEngine.createNewGame("A", "B", GameMode.PASS_AND_PLAY, GameSettings())
        val after = GameEngine.applyBookFlip(initial, 12)

        assertEquals(1, after.currentPlayerIndex)
        assertEquals(TurnOutcomeType.EVEN_NO_GAME, after.lastTurn.outcome)
        assertEquals(2, after.lastDigit)
        assertEquals(1, after.players[0].evenRolls)
        assertTrue(ODD_SLOTS.all { after.players[0].stageOf(it) == CharacterStage.EMPTY })
    }

    @Test
    fun `odd page 13 extracts last digit 3 and progresses through all 11 stages`() {
        var state = GameEngine.createNewGame("A", "B", GameMode.PASS_AND_PLAY, GameSettings())
        val expectedStages = listOf(
            CharacterStage.HEAD,
            CharacterStage.BODY,
            CharacterStage.LEFT_HAND,
            CharacterStage.RIGHT_HAND,
            CharacterStage.LEFT_LEG,
            CharacterStage.RIGHT_LEG,
            CharacterStage.FACE,
            CharacterStage.GUN,
            CharacterStage.BULLET_1,
            CharacterStage.BULLET_2,
            CharacterStage.BULLET_3
        )

        expectedStages.forEachIndexed { idx, expected ->
            // P1 flips 13 (+3)
            state = GameEngine.applyBookFlip(state, 13 + idx * 10)
            assertEquals(expected, state.players[0].stageOf(3))
            // P2 flips even page (no game) to return turn to P1
            state = GameEngine.applyBookFlip(state, 20)
        }

        assertTrue(state.players[0].stageOf(3).isArmed)
        assertEquals(3, state.players[0].stageOf(3).bulletsLoaded)
    }

    @Test
    fun `classic rule allows attack only when opponent started drawing on matching slot`() {
        var state = GameEngine.createNewGame(
            "A",
            "B",
            GameMode.PASS_AND_PLAY,
            GameSettings(attackRule = AttackRule.DEVELOPED_ONLY)
        )

        // Arm P1 slot 5 (11 flips) while P2 flips even
        repeat(11) {
            state = GameEngine.applyBookFlip(state, 25)
            state = GameEngine.applyBookFlip(state, 40)
        }
        assertTrue(state.players[0].stageOf(5).isArmed)
        assertFalse(GameEngine.canAttackSlot(state, 0, 5))

        // Flip 25 again -> holds ammo since P2 slot 5 is still empty
        state = GameEngine.applyBookFlip(state, 25)
        assertEquals(TurnOutcomeType.AMMO_FULL_HOLD, state.lastTurn.outcome)

        // Now P2 draws Head on slot 5
        state = GameEngine.applyBookFlip(state, 15)
        assertEquals(CharacterStage.HEAD, state.players[1].stageOf(5))

        // Now P1 CAN fire slot 5 -> target is ELIMINATED, shooter is COMPLETED (disabled, NOT out!)
        assertTrue(GameEngine.canAttackSlot(state, 0, 5))
        state = GameEngine.applyManualAttack(state, 5)
        assertEquals(CharacterStage.ELIMINATED, state.players[1].stageOf(5))
        assertEquals(CharacterStage.COMPLETED, state.players[0].stageOf(5))
        assertTrue(state.players[0].stageOf(5).isDisabled)
        assertFalse(state.players[0].stageOf(5).isEliminated)
        assertNotNull(state.pendingShot)
        assertEquals(1, state.players[0].eliminations)
    }

    @Test
    fun `eliminated slot cannot be developed again`() {
        var state = GameEngine.createNewGame("A", "B", GameMode.PASS_AND_PLAY, GameSettings())
        val p1 = state.players[0].copy(
            slots = ODD_SLOTS.associateWith { if (it == 7) CharacterStage.ELIMINATED else CharacterStage.EMPTY }
        )
        state = state.copy(players = listOf(p1, state.players[1]))

        val after = GameEngine.applyBookFlip(state, 47)
        assertEquals(TurnOutcomeType.SLOT_ELIMINATED_SKIP, after.lastTurn.outcome)
        assertEquals(CharacterStage.ELIMINATED, after.players[0].stageOf(7))
        assertEquals(1, after.currentPlayerIndex)
    }

    @Test
    fun `eliminating fifth opponent slot triggers victory`() {
        val p1Slots = ODD_SLOTS.associateWith { if (it == 9) CharacterStage.BULLET_3 else CharacterStage.HEAD }
        val p2Slots = ODD_SLOTS.associateWith { if (it == 9) CharacterStage.HEAD else CharacterStage.ELIMINATED }

        val state = GameEngine.createNewGame("Hero", "Rival", GameMode.PASS_AND_PLAY, GameSettings()).copy(
            players = listOf(
                PlayerState(0, "Hero", slots = p1Slots, eliminations = 4),
                PlayerState(1, "Rival", slots = p2Slots)
            )
        )

        val winState = GameEngine.applyManualAttack(state, 9)
        assertTrue(winState.isGameOver)
        assertEquals(0, winState.winnerIndex)
        assertEquals("Hero", winState.winner?.name)
        assertEquals(TurnOutcomeType.VICTORY, winState.lastTurn.outcome)
        assertEquals(5, winState.players[0].eliminations)
        assertEquals(0, winState.players[1].aliveCount)
    }

    @Test
    fun `player with 4 kills still wins even if opponent eliminates their last slot`() {
        // Exact user bug report scenario:
        // P1 killed 4 opponents (slots 1, 3, 5, 7 are COMPLETED / disabled, NOT eliminated)
        // P2 has 1 active slot (9) armed with 3 bullets and shoots P1's last active slot (9)
        // Result MUST be P1 wins (4-1 kills), NOT P2!
        val p1Slots = mapOf(
            1 to CharacterStage.COMPLETED,
            3 to CharacterStage.COMPLETED,
            5 to CharacterStage.COMPLETED,
            7 to CharacterStage.COMPLETED,
            9 to CharacterStage.HEAD
        )
        val p2Slots = mapOf(
            1 to CharacterStage.ELIMINATED,
            3 to CharacterStage.ELIMINATED,
            5 to CharacterStage.ELIMINATED,
            7 to CharacterStage.ELIMINATED,
            9 to CharacterStage.BULLET_3
        )

        val state = GameEngine.createNewGame("Me", "Opponent", GameMode.PASS_AND_PLAY, GameSettings()).copy(
            players = listOf(
                PlayerState(0, "Me", slots = p1Slots, eliminations = 4),
                PlayerState(1, "Opponent", slots = p2Slots, eliminations = 0)
            ),
            currentPlayerIndex = 1
        )

        val after = GameEngine.applyManualAttack(state, shooterSlot = 9, targetSlot = 9)
        assertTrue(after.isGameOver)
        assertEquals(0, after.winnerIndex)
        assertEquals("Me", after.winner?.name)
        assertEquals(4, after.players[0].eliminations)
        assertEquals(1, after.players[1].eliminations)
        assertEquals(CharacterStage.ELIMINATED, after.players[0].stageOf(9))
        assertEquals(CharacterStage.COMPLETED, after.players[1].stageOf(9))
    }

    @Test
    fun `armed gun can shoot any valid enemy slot on opposite side`() {
        val p1Slots = mapOf(
            1 to CharacterStage.ELIMINATED,
            3 to CharacterStage.BULLET_2,
            5 to CharacterStage.BULLET_3,
            7 to CharacterStage.BULLET_2,
            9 to CharacterStage.ELIMINATED
        )
        val p2Slots = mapOf(
            1 to CharacterStage.BULLET_3,
            3 to CharacterStage.ELIMINATED,
            5 to CharacterStage.ELIMINATED,
            7 to CharacterStage.ELIMINATED,
            9 to CharacterStage.BULLET_3
        )

        val state = GameEngine.createNewGame("Player 1", "Player 2", GameMode.PASS_AND_PLAY, GameSettings()).copy(
            players = listOf(
                PlayerState(0, "Player 1", slots = p1Slots),
                PlayerState(1, "Player 2", slots = p2Slots)
            ),
            currentPlayerIndex = 0
        )

        // P1 slot 5 (loaded 3/3) can shoot P2 slot 1 diagonally -> target OUT, shooter COMPLETED!
        assertTrue(GameEngine.canAttackTarget(state, 0, shooterSlot = 5, targetSlot = 1))
        val after = GameEngine.applyManualAttack(state, shooterSlot = 5, targetSlot = 1)
        assertEquals(CharacterStage.ELIMINATED, after.players[1].stageOf(1))
        assertEquals(CharacterStage.COMPLETED, after.players[0].stageOf(5))
        assertEquals(5, after.pendingShot?.shooterSlot)
        assertEquals(1, after.pendingShot?.targetSlot)
        assertFalse(after.isGameOver)
    }

    @Test
    fun `fast rule allows attacking empty opponent slot`() {
        val p1Slots = ODD_SLOTS.associateWith { if (it == 1) CharacterStage.BULLET_3 else CharacterStage.EMPTY }
        val state = GameEngine.createNewGame(
            "A",
            "B",
            GameMode.PASS_AND_PLAY,
            GameSettings(attackRule = AttackRule.ANY_OPEN_SLOT)
        ).copy(
            players = listOf(
                PlayerState(0, "A", slots = p1Slots),
                PlayerState(1, "B")
            )
        )

        assertTrue(GameEngine.canAttackSlot(state, 0, 1))
        val after = GameEngine.applyManualAttack(state, 1)
        assertEquals(CharacterStage.ELIMINATED, after.players[1].stageOf(1))
        assertNull(after.winnerIndex)
    }
}
