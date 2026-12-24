package com.example.data

import androidx.annotation.Keep
import com.example.game.ArenaBiome
import com.example.game.GroundLetter
import com.example.game.PlayerEntity
import com.example.game.RoomStatus
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class RoomDoc(
    @DocumentId val id: String = "",
    val code: String = "",
    val hostUid: String = "",
    val status: String = RoomStatus.LOBBY.name,
    val arenaBiome: String = ArenaBiome.MOUNTAIN_PEAK.name,
    val arenaWidth: Double = 1160.0,
    val arenaHeight: Double = 760.0,
    val maxPlayers: Long = 16L,
    val memberUids: List<String> = emptyList(),
    val botFillEnabled: Boolean = false,
    val winnerId: String? = null,
    val roundNumber: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: RoomStatus
        get() = RoomStatus.fromRaw(status)

    val parsedBiome: ArenaBiome
        get() = ArenaBiome.fromRaw(arenaBiome)
}

@Keep
@IgnoreExtraProperties
data class PlayerDoc(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val displayName: String = "Player",
    val colorIndex: Long = 0L,
    val botPlayer: Boolean = false,
    val x: Double = 200.0,
    val y: Double = 200.0,
    val vx: Double = 0.0,
    val vy: Double = 0.0,
    val facingAngle: Double = 0.0,
    val lives: Long = PlayerEntity.MAX_LIVES.toLong(),
    val heldLetterId: String? = null,
    val heldChar: String? = null,
    val heldColorIndex: Long = 0L,
    val swingSeq: Long = 0L,
    val stunnedUntilMs: Long = 0L,
    val eliminated: Boolean = false,
    val eliminatedAtMs: Long = 0L,
    val reviveAtMs: Long = 0L,
    val kills: Long = 0L,
    val bonksDealt: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(hostUid: String): PlayerEntity = PlayerEntity(
        id = id,
        name = displayName,
        colorIndex = colorIndex.toInt().coerceIn(0, 15),
        isBot = botPlayer,
        isHost = ownerUid == hostUid && !botPlayer,
        x = x.toFloat(),
        y = y.toFloat(),
        targetX = x.toFloat(),
        targetY = y.toFloat(),
        vx = vx.toFloat(),
        vy = vy.toFloat(),
        facingAngle = facingAngle.toFloat(),
        targetFacing = facingAngle.toFloat(),
        lives = lives.toInt().coerceIn(0, PlayerEntity.MAX_LIVES),
        heldLetterId = heldLetterId,
        heldChar = heldChar?.firstOrNull(),
        heldColorIndex = heldColorIndex.toInt().coerceIn(0, 15),
        swingSeq = swingSeq,
        stunnedUntilMs = stunnedUntilMs,
        eliminated = eliminated,
        eliminatedAtMs = eliminatedAtMs,
        reviveAtMs = reviveAtMs,
        kills = kills.toInt().coerceAtLeast(0),
        bonksDealt = bonksDealt.toInt()
    )
}

@Keep
@IgnoreExtraProperties
data class LetterDoc(
    @DocumentId val id: String = "",
    val char: String = "A",
    val colorIndex: Long = 0L,
    val x: Double = 200.0,
    val y: Double = 200.0,
    val rotationDeg: Double = 0.0,
    val heldByUid: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toGroundLetter(): GroundLetter = GroundLetter(
        id = id,
        char = char.firstOrNull()?.uppercaseChar() ?: 'A',
        colorIndex = colorIndex.toInt().coerceIn(0, 15),
        x = x.toFloat(),
        y = y.toFloat(),
        rotationDeg = rotationDeg.toFloat(),
        heldByUid = heldByUid
    )
}

@Keep
@IgnoreExtraProperties
data class HitDoc(
    @DocumentId val id: String = "",
    val attackerUid: String = "",
    val targetId: String = "",
    val letterChar: String = "A",
    val word: String = "BONK!",
    val colorIndex: Long = 0L,
    val x: Double = 0.0,
    val y: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null
)
