package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.PlayerAvatarColors
import kotlin.math.ceil

enum class ScreenRoute {
    HOME,
    LOBBY,
    GAME,
    WINNER
}

enum class MatchMode {
    OFFLINE_BOTS,
    ONLINE_ROOM
}

enum class RoomStatus {
    LOBBY,
    PLAYING,
    FINISHED;

    companion object {
        fun fromRaw(raw: String?): RoomStatus {
            return entries.firstOrNull { it.name == raw } ?: LOBBY
        }
    }
}

data class ArenaDimensions(
    val width: Float,
    val height: Float,
    val label: String,
    val targetLetters: Int
) {
    companion object {
        fun forPlayerCount(playerCount: Int): ArenaDimensions {
            val clamped = playerCount.coerceIn(2, 16)
            return when {
                clamped <= 4 -> ArenaDimensions(1800f, 1180f, "Cozy", 0)
                clamped <= 8 -> ArenaDimensions(2240f, 1460f, "Medium", 0)
                clamped <= 12 -> ArenaDimensions(2640f, 1720f, "Big", 0)
                else -> ArenaDimensions(2980f, 1960f, "Mega", 0)
            }
        }
    }
}

data class InputState(
    val moveX: Float = 0f,
    val moveY: Float = 0f,
    val pickupTriggered: Boolean = false,
    val hitTriggered: Boolean = false,
    val grabTriggered: Boolean = false
)

data class PlayerEntity(
    val id: String,
    val name: String,
    val colorIndex: Int,
    val isBot: Boolean = false,
    val isHost: Boolean = false,
    val x: Float = 0f,
    val y: Float = 0f,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val facingAngle: Float = 0f,
    val lives: Int = MAX_LIVES,
    val heldLetterId: String? = null,
    val heldChar: Char? = null,
    val heldColorIndex: Int = 0,
    val heldWeaponId: String? = null,
    val heldWeaponType: MeleeWeaponType? = null,
    val grabbedPlayerId: String? = null,
    val grabbedById: String? = null,
    val airborneUntilMs: Long = 0L,
    val lastAttackerId: String? = null,
    val pitFallUntilMs: Long = 0L,
    val trappedInPitId: String? = null,
    val throwLaunchMs: Long = 0L,
    val swingProgress: Float = 0f, // 0 = idle, (0..1] animating swing
    val swingSeq: Long = 0L,
    val swingCooldownMs: Long = 0L,
    val stunnedUntilMs: Long = 0L,
    val invulnerableUntilMs: Long = 0L,
    val squashFactor: Float = 0f, // 0 = normal, >0 squished flat
    val bouncePhase: Float = 0f,
    val runSpeedFactor: Float = 0f, // 0 = idle, 1 = full sprint
    val scaredLevel: Float = 0f, // 0 = calm, 1 = full cartoon panic!
    val lastStepSide: Int = 0, // tracks left/right footstep triggers
    val scaredAlertCooldownMs: Long = 0L,
    val eliminated: Boolean = false,
    val eliminatedAtMs: Long = 0L,
    val reviveAtMs: Long = 0L,
    val kills: Int = 0,
    val bonksDealt: Int = 0,
    val letterHitsMap: Map<Char, Int> = emptyMap(),
    // AI internal memory
    val botDecisionTimerMs: Long = 0L,
    val botWanderAngle: Float = 0f,
    // Remote interpolation targets
    val targetX: Float = x,
    val targetY: Float = y,
    val targetFacing: Float = facingAngle
) {
    val avatarColor: Color
        get() = PlayerAvatarColors[((colorIndex % PlayerAvatarColors.size) + PlayerAvatarColors.size) % PlayerAvatarColors.size]

    val heldQuirk: LetterQuirkType?
        get() = heldChar?.let { LetterCatalog.quirkFor(it) }

    val favoriteLetter: Char?
        get() = letterHitsMap.maxByOrNull { it.value }?.key ?: heldChar

    /** Each kill visibly grows the player's size during the round (capped cleanly for readability). */
    val sizeScale: Float
        get() = 1f + kills.coerceIn(0, MAX_GROWTH_KILLS) * SIZE_PER_KILL

    /** 0 = classic cartoon oval/ball, 1 = extra plump round mega-ball as kills stack up. */
    val roundnessFactor: Float
        get() = (kills.coerceIn(0, 8) / 8f)

    /** Actual collision, shadow, and reach radius scaled with current kill growth. */
    val effectiveRadius: Float
        get() = RADIUS * sizeScale

    companion object {
        const val MAX_LIVES = 6
        const val RADIUS = 32f
        const val MAX_PLAYERS = 16
        const val REVIVE_DELAY_MS = 3_000L
        const val MAX_GROWTH_KILLS = 10
        const val SIZE_PER_KILL = 0.14f
    }
}

data class GroundLetter(
    val id: String,
    val char: Char,
    val colorIndex: Int,
    val x: Float,
    val y: Float,
    val rotationDeg: Float = 0f,
    val spawnedAtMs: Long = 0L,
    val heldByUid: String? = null
) {
    val quirk: LetterQuirkType
        get() = LetterCatalog.quirkFor(char)

    val color: Color
        get() = LetterCatalog.colorForIndex(colorIndex)
}

data class ComicPopup(
    val id: String,
    val word: String,
    val x: Float,
    val y: Float,
    val color: Color,
    val createdAtMs: Long,
    val durationMs: Long = 750L
)

data class CartoonParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val size: Float,
    val color: Color,
    val isStar: Boolean,
    val createdAtMs: Long,
    val lifeMs: Long = 520L
)

data class GameSnapshot(
    val arena: ArenaDimensions = ArenaDimensions.forPlayerCount(4),
    val biome: ArenaBiome = ArenaBiome.MOUNTAIN_PEAK,
    val players: List<PlayerEntity> = emptyList(),
    val letters: List<GroundLetter> = emptyList(),
    val weapons: List<GroundWeapon> = emptyList(),
    val pits: List<ArenaPit> = emptyList(),
    val popups: List<ComicPopup> = emptyList(),
    val particles: List<CartoonParticle> = emptyList(),
    val elapsedMs: Long = 0L,
    val timeLimitMs: Long = MATCH_DURATION_MS,
    val winnerId: String? = null,
    val matchFinished: Boolean = false
) {
    val aliveCount: Int
        get() = players.count { !it.eliminated }

    val remainingMs: Long
        get() = (timeLimitMs - elapsedMs).coerceAtLeast(0L)

    companion object {
        const val MATCH_DURATION_MS = 5 * 60 * 1000L
    }
}

data class MatchResultSummary(
    val winnerName: String,
    val winnerColorIndex: Int,
    val winnerIsBot: Boolean,
    val winnerId: String,
    val winnerKills: Int,
    val topBonkerName: String,
    val topBonks: Int,
    val favoriteLetter: Char?,
    val durationSeconds: Int,
    val playerRankings: List<PlayerEntity>
) {
    companion object {
        fun fromSnapshot(snapshot: GameSnapshot): MatchResultSummary {
            val sorted = snapshot.players.sortedWith(
                compareByDescending<PlayerEntity> { it.kills }
                    .thenByDescending { it.bonksDealt }
                    .thenByDescending { it.lives }
                    .thenByDescending { !it.eliminated }
            )
            val winner = sorted.firstOrNull { it.id == snapshot.winnerId } ?: sorted.firstOrNull()
            val topBonker = snapshot.players.maxByOrNull { it.bonksDealt }
            val topLetter = snapshot.players
                .flatMap { it.letterHitsMap.entries }
                .groupBy({ it.key }, { it.value })
                .mapValues { (_, vals) -> vals.sum() }
                .maxByOrNull { it.value }
                ?.key
            return MatchResultSummary(
                winnerName = winner?.name ?: "Nobody",
                winnerColorIndex = winner?.colorIndex ?: 0,
                winnerIsBot = winner?.isBot ?: false,
                winnerId = winner?.id ?: "",
                winnerKills = winner?.kills ?: 0,
                topBonkerName = topBonker?.name ?: "-",
                topBonks = topBonker?.bonksDealt ?: 0,
                favoriteLetter = topLetter,
                durationSeconds = ceil(snapshot.elapsedMs / 1000.0).toInt().coerceAtLeast(1),
                playerRankings = sorted
            )
        }
    }
}

object CartoonRoster {
    val botNames = listOf(
        "Barnaby", "Pip", "Gumbo", "Tizzy", "Mochi", "Zuzu", "Pickles",
        "Waffles", "Doodle", "Sprocket", "Biscuit", "Noodle", "Clover", "Fizz", "Pebble"
    )
}
