package com.yuvinatech.bookshooter.game

val ODD_SLOTS = listOf(1, 3, 5, 7, 9)

enum class GameMode {
    PASS_AND_PLAY,
    VS_AI,
    ONLINE
}

enum class SoundTheme(
    val displayName: String,
    val description: String
) {
    CLASSIC_NOTEBOOK(
        displayName = "Classic Notebook",
        description = "Crisp page rustle, ballpoint chirp & punchy bang"
    ),
    ARCADE_8BIT(
        displayName = "8-Bit Arcade",
        description = "Retro chiptune blips, coin reload & laser blast"
    ),
    CHALKBOARD(
        displayName = "Classroom Chalk",
        description = "Soft chalk scrape, ruler snap & school bell win"
    ),
    SILENT_LIBRARY(
        displayName = "Library Whisper",
        description = "Ultra-gentle taps & muted chimes for quiet play"
    )
}

enum class AttackRule(val label: String, val description: String) {
    DEVELOPED_ONLY(
        label = "Classic (Developed Only)",
        description = "Can eliminate opponent only after they start drawing on that number."
    ),
    ANY_OPEN_SLOT(
        label = "Fast (Any Open Slot)",
        description = "With 3 bullets loaded, you can eliminate any non-eliminated matching number."
    )
}

enum class CharacterStage(
    val order: Int,
    val shortLabel: String,
    val detailLabel: String
) {
    ELIMINATED(-1, "OUT", "Eliminated"),
    COMPLETED(-2, "DONE", "Completed & Disabled"),
    EMPTY(0, "Empty", "Waiting to draw"),
    HEAD(1, "Head", "Head drawn"),
    BODY(2, "Body", "Body drawn"),
    LEFT_HAND(3, "L.Hand", "Left hand drawn"),
    RIGHT_HAND(4, "R.Hand", "Right hand drawn"),
    LEFT_LEG(5, "L.Leg", "Left leg drawn"),
    RIGHT_LEG(6, "R.Leg", "Right leg drawn"),
    FACE(7, "Face", "Face drawn"),
    GUN(8, "Gun", "Gun drawn"),
    BULLET_1(9, "1/3", "Bullet 1 loaded"),
    BULLET_2(10, "2/3", "Bullet 2 loaded"),
    BULLET_3(11, "3/3", "Loaded! Ready to fire");

    val isEliminated: Boolean get() = this == ELIMINATED
    val isCompleted: Boolean get() = this == COMPLETED
    val isDisabled: Boolean get() = this == ELIMINATED || this == COMPLETED
    val isEmpty: Boolean get() = this == EMPTY
    val isAlive: Boolean get() = this != ELIMINATED
    val isActive: Boolean get() = this != ELIMINATED && this != COMPLETED
    val isArmed: Boolean get() = this == BULLET_3
    val hasGun: Boolean get() = order >= GUN.order || this == COMPLETED

    val bulletsLoaded: Int
        get() = when (this) {
            BULLET_1 -> 1
            BULLET_2 -> 2
            BULLET_3 -> 3
            else -> 0
        }

    fun nextStage(): CharacterStage = when (this) {
        EMPTY -> HEAD
        HEAD -> BODY
        BODY -> LEFT_HAND
        LEFT_HAND -> RIGHT_HAND
        RIGHT_HAND -> LEFT_LEG
        LEFT_LEG -> RIGHT_LEG
        RIGHT_LEG -> FACE
        FACE -> GUN
        GUN -> BULLET_1
        BULLET_1 -> BULLET_2
        BULLET_2 -> BULLET_3
        BULLET_3 -> BULLET_3
        ELIMINATED -> ELIMINATED
        COMPLETED -> COMPLETED
    }
}

data class PlayerState(
    val id: Int, // 0 = Player 1, 1 = Player 2
    val name: String,
    val isAi: Boolean = false,
    val slots: Map<Int, CharacterStage> = ODD_SLOTS.associateWith { CharacterStage.EMPTY },
    val pagesFlipped: Int = 0,
    val evenRolls: Int = 0,
    val shotsFired: Int = 0,
    val eliminations: Int = 0
) {
    val aliveCount: Int get() = slots.values.count { it.isAlive }
    val activeCount: Int get() = slots.values.count { it.isActive }
    val completedCount: Int get() = slots.values.count { it.isCompleted }
    val eliminatedCount: Int get() = slots.values.count { it.isEliminated }
    val isDefeated: Boolean get() = eliminatedCount == ODD_SLOTS.size

    fun stageOf(number: Int): CharacterStage = slots[number] ?: CharacterStage.EMPTY
}

enum class TurnOutcomeType {
    GAME_START,
    EVEN_NO_GAME,
    SLOT_ELIMINATED_SKIP,
    DEVELOPED,
    GUN_ARMED,
    AUTO_SHOT_ELIMINATE,
    MANUAL_SHOT_ELIMINATE,
    AMMO_FULL_HOLD,
    VICTORY
}

data class ShotEvent(
    val id: Long,
    val shooterIndex: Int,
    val targetIndex: Int,
    val shooterSlot: Int,
    val targetSlot: Int
)

data class LastTurnSummary(
    val actorName: String,
    val pageNumber: Int?, // null if manual shot
    val lastDigit: Int?,
    val outcome: TurnOutcomeType,
    val message: String,
    val slotAffected: Int? = null
)

data class GameSettings(
    val attackRule: AttackRule = AttackRule.DEVELOPED_ONLY,
    val maxBookPages: Int = 200,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val soundTheme: SoundTheme = SoundTheme.CLASSIC_NOTEBOOK
)

data class GameState(
    val players: List<PlayerState>,
    val currentPlayerIndex: Int = 0,
    val mode: GameMode = GameMode.PASS_AND_PLAY,
    val settings: GameSettings = GameSettings(),
    val turnNumber: Int = 1,
    val lastPageOpened: Int? = null,
    val lastDigit: Int? = null,
    val highlightedSlot: Int? = null,
    val winnerIndex: Int? = null,
    val lastTurn: LastTurnSummary = LastTurnSummary(
        actorName = "Ready",
        pageNumber = null,
        lastDigit = null,
        outcome = TurnOutcomeType.GAME_START,
        message = "Flip the book to start!"
    ),
    val pendingShot: ShotEvent? = null,
    val eventCounter: Long = 0L
) {
    val currentPlayer: PlayerState get() = players[currentPlayerIndex]
    val opponentPlayer: PlayerState get() = players[1 - currentPlayerIndex]
    val isGameOver: Boolean get() = winnerIndex != null
    val winner: PlayerState? get() = winnerIndex?.let { players[it] }
}
