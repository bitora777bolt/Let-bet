package com.example.data

import android.content.Context
import com.example.R
import com.example.game.ArenaBiome
import com.example.game.ArenaDimensions
import com.example.game.GroundLetter
import com.example.game.PlayerEntity
import com.example.game.RoomStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Online multiplayer repository backed by the provisioned named Firestore database.
 * Uses fail-fast requireUserId(), zero anonymous fallbacks, partial updates,
 * ServerTimestampBehavior.ESTIMATE, and structured error logging.
 */
class FirestoreRoomRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to play online.")
    }

    private fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { chars[Random.nextInt(chars.length)] }.joinToString("")
    }

    private fun sanitizeName(raw: String): String {
        val trimmed = raw.trim().take(16)
        return trimmed.ifBlank { "Player" }
    }

    private fun sanitizeRoomCode(raw: String): String {
        return raw.trim().uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(6)
    }

    suspend fun createRoom(
        displayName: String,
        colorIndex: Int,
        biome: ArenaBiome = ArenaBiome.MOUNTAIN_PEAK
    ): Result<String> {
        var path = "rooms"
        return try {
            val uid = requireUserId()
            val code = generateRoomCode()
            val roomRef = db.collection("rooms").document(code)
            path = roomRef.path
            val arena = ArenaDimensions.forPlayerCount(2)
            val safeName = sanitizeName(displayName)
            val safeColor = colorIndex.coerceIn(0, 15)

            val roomPayload = mapOf(
                "code" to code,
                "hostUid" to uid,
                "status" to RoomStatus.LOBBY.name,
                "arenaBiome" to biome.name,
                "arenaWidth" to arena.width.toDouble(),
                "arenaHeight" to arena.height.toDouble(),
                "maxPlayers" to PlayerEntity.MAX_PLAYERS.toLong(),
                "memberUids" to listOf(uid),
                "botFillEnabled" to false,
                "roundNumber" to 1L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            roomRef.set(roomPayload).await()

            val playerPayload = mapOf(
                "ownerUid" to uid,
                "displayName" to safeName,
                "colorIndex" to safeColor.toLong(),
                "botPlayer" to false,
                "x" to (arena.width / 2.0),
                "y" to (arena.height / 2.0),
                "vx" to 0.0,
                "vy" to 0.0,
                "facingAngle" to 0.0,
                "lives" to PlayerEntity.MAX_LIVES.toLong(),
                "heldColorIndex" to 0L,
                "swingSeq" to 0L,
                "stunnedUntilMs" to 0L,
                "eliminated" to false,
                "eliminatedAtMs" to 0L,
                "reviveAtMs" to 0L,
                "kills" to 0L,
                "bonksDealt" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            roomRef.collection("players").document(uid).set(playerPayload).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinRoom(rawCode: String, displayName: String, colorIndex: Int): Result<String> {
        val code = sanitizeRoomCode(rawCode)
        if (code.length != 6) {
            return Result.failure(IllegalArgumentException("Enter a 6-character room code."))
        }
        val path = "rooms/$code"
        return try {
            val uid = requireUserId()
            val roomRef = db.collection("rooms").document(code)
            val snap = roomRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("Room $code not found."))
            }
            val room = snap.toObject(RoomDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Could not read room $code."))

            val alreadyMember = uid in room.memberUids
            if (!alreadyMember) {
                if (room.parsedStatus != RoomStatus.LOBBY) {
                    return Result.failure(IllegalStateException("Match already in progress in $code."))
                }
                if (room.memberUids.size >= room.maxPlayers.toInt()) {
                    return Result.failure(IllegalStateException("Room $code is full (16/16)."))
                }
                val updatedMembers = (room.memberUids + uid).distinct()
                val scaledArena = ArenaDimensions.forPlayerCount(updatedMembers.size.coerceAtLeast(2))
                roomRef.update(
                    mapOf(
                        "memberUids" to updatedMembers,
                        "arenaWidth" to scaledArena.width.toDouble(),
                        "arenaHeight" to scaledArena.height.toDouble(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val playerRef = roomRef.collection("players").document(uid)
            val playerSnap = playerRef.get().await()
            val safeName = sanitizeName(displayName)
            val safeColor = colorIndex.coerceIn(0, 15)
            if (!playerSnap.exists()) {
                val payload = mapOf(
                    "ownerUid" to uid,
                    "displayName" to safeName,
                    "colorIndex" to safeColor.toLong(),
                    "botPlayer" to false,
                    "x" to (room.arenaWidth / 2.0),
                    "y" to (room.arenaHeight / 2.0),
                    "vx" to 0.0,
                    "vy" to 0.0,
                    "facingAngle" to 0.0,
                    "lives" to PlayerEntity.MAX_LIVES.toLong(),
                    "heldColorIndex" to 0L,
                    "swingSeq" to 0L,
                    "stunnedUntilMs" to 0L,
                    "eliminated" to false,
                    "eliminatedAtMs" to 0L,
                    "reviveAtMs" to 0L,
                    "kills" to 0L,
                    "bonksDealt" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                playerRef.set(payload).await()
            } else {
                playerRef.update(
                    mapOf(
                        "displayName" to safeName,
                        "colorIndex" to safeColor.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveRoom(code: String, isHost: Boolean): Result<Unit> {
        val path = "rooms/$code"
        return try {
            val uid = requireUserId()
            val roomRef = db.collection("rooms").document(code)
            val snap = roomRef.get().await()
            if (!snap.exists()) return Result.success(Unit)
            val room = snap.toObject(RoomDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.success(Unit)
            if (isHost && room.memberUids.size <= 1) {
                roomRef.collection("players").document(uid).delete().await()
                roomRef.delete().await()
            } else if (uid in room.memberUids) {
                val remaining = room.memberUids.filter { it != uid }
                if (remaining.isNotEmpty() && !isHost) {
                    roomRef.collection("players").document(uid).delete().await()
                    roomRef.update(
                        mapOf(
                            "memberUids" to remaining,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOwnLobbyProfile(code: String, name: String, colorIndex: Int): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "rooms/$code/players/$uid"
        return try {
            db.document(path).update(
                mapOf(
                    "displayName" to sanitizeName(name),
                    "colorIndex" to colorIndex.coerceIn(0, 15).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setBotFill(code: String, enabled: Boolean): Result<Unit> {
        val path = "rooms/$code"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "botFillEnabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setArenaBiome(code: String, biome: ArenaBiome): Result<Unit> {
        val path = "rooms/$code"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "arenaBiome" to biome.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun startMatchAsHost(
        code: String,
        players: List<PlayerEntity>,
        nextRound: Long,
        letters: List<GroundLetter>,
        biome: ArenaBiome = ArenaBiome.MOUNTAIN_PEAK
    ): Result<Unit> {
        val path = "rooms/$code"
        return try {
            val uid = requireUserId()
            val roomRef = db.collection("rooms").document(code)
            val arena = ArenaDimensions.forPlayerCount(players.size.coerceAtLeast(2))

            // Reset players around the arena perimeter
            val rx = arena.width * 0.34f
            val ry = arena.height * 0.34f
            val cx = arena.width / 2f
            val cy = arena.height / 2f

            players.forEachIndexed { idx, p ->
                val angle = (2.0 * PI * idx / players.size.coerceAtLeast(1)).toFloat()
                val px = (cx + cos(angle) * rx).toDouble()
                val py = (cy + sin(angle) * ry).toDouble()
                val docRef = roomRef.collection("players").document(p.id)
                if (p.isBot) {
                    val botPayload = mapOf(
                        "ownerUid" to uid,
                        "displayName" to sanitizeName(p.name),
                        "colorIndex" to p.colorIndex.coerceIn(0, 15).toLong(),
                        "botPlayer" to true,
                        "x" to px,
                        "y" to py,
                        "vx" to 0.0,
                        "vy" to 0.0,
                        "facingAngle" to (angle + PI).coerceIn(-9.5, 9.5),
                        "lives" to PlayerEntity.MAX_LIVES.toLong(),
                        "heldColorIndex" to 0L,
                        "swingSeq" to 0L,
                        "stunnedUntilMs" to 0L,
                        "eliminated" to false,
                        "eliminatedAtMs" to 0L,
                        "reviveAtMs" to 0L,
                        "kills" to 0L,
                        "bonksDealt" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    docRef.set(botPayload).await()
                } else {
                    docRef.update(
                        mapOf(
                            "x" to px,
                            "y" to py,
                            "vx" to 0.0,
                            "vy" to 0.0,
                            "facingAngle" to (angle + PI).coerceIn(-9.5, 9.5),
                            "lives" to PlayerEntity.MAX_LIVES.toLong(),
                            "heldLetterId" to null,
                            "heldChar" to null,
                            "heldColorIndex" to 0L,
                            "swingSeq" to 0L,
                            "stunnedUntilMs" to 0L,
                            "eliminated" to false,
                            "eliminatedAtMs" to 0L,
                            "reviveAtMs" to 0L,
                            "kills" to 0L,
                            "bonksDealt" to 0L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            // Clear old letters and spawn fresh ones
            val oldLetters = roomRef.collection("letters").get().await()
            oldLetters.documents.forEach { it.reference.delete().await() }
            letters.forEach { letter ->
                roomRef.collection("letters").document(letter.id).set(
                    mapOf(
                        "char" to letter.char.uppercaseChar().toString(),
                        "colorIndex" to letter.colorIndex.coerceIn(0, 15).toLong(),
                        "x" to letter.x.toDouble().coerceIn(0.0, 3000.0),
                        "y" to letter.y.toDouble().coerceIn(0.0, 2000.0),
                        "rotationDeg" to letter.rotationDeg.toDouble().coerceIn(-360.0, 360.0),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            roomRef.update(
                mapOf(
                    "status" to RoomStatus.PLAYING.name,
                    "arenaBiome" to biome.name,
                    "arenaWidth" to arena.width.toDouble(),
                    "arenaHeight" to arena.height.toDouble(),
                    "winnerId" to null,
                    "roundNumber" to nextRound,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun finishMatchAsHost(code: String, winnerId: String): Result<Unit> {
        val path = "rooms/$code"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "status" to RoomStatus.FINISHED.name,
                    "winnerId" to winnerId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun returnToLobbyAsHost(code: String): Result<Unit> {
        val path = "rooms/$code"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "status" to RoomStatus.LOBBY.name,
                    "winnerId" to null,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun pushPlayerState(code: String, entity: PlayerEntity): Result<Unit> {
        val path = "rooms/$code/players/${entity.id}"
        return try {
            requireUserId()
            val payload = mutableMapOf<String, Any?>(
                "x" to entity.x.toDouble().coerceIn(0.0, 3000.0),
                "y" to entity.y.toDouble().coerceIn(0.0, 2000.0),
                "vx" to entity.vx.toDouble().coerceIn(-2500.0, 2500.0),
                "vy" to entity.vy.toDouble().coerceIn(-2500.0, 2500.0),
                "facingAngle" to entity.facingAngle.toDouble().coerceIn(-10.0, 10.0),
                "lives" to entity.lives.coerceIn(0, 6).toLong(),
                "heldLetterId" to entity.heldLetterId,
                "heldChar" to entity.heldChar?.uppercaseChar()?.toString(),
                "heldColorIndex" to entity.heldColorIndex.coerceIn(0, 15).toLong(),
                "swingSeq" to entity.swingSeq.coerceIn(0L, 1_000_000L),
                "stunnedUntilMs" to entity.stunnedUntilMs.coerceAtLeast(0L),
                "eliminated" to entity.eliminated,
                "eliminatedAtMs" to entity.eliminatedAtMs.coerceAtLeast(0L),
                "reviveAtMs" to entity.reviveAtMs.coerceAtLeast(0L),
                "kills" to entity.kills.coerceIn(0, 500).toLong(),
                "bonksDealt" to entity.bonksDealt.coerceIn(0, 1000).toLong(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun applyRemoteBonk(
        code: String,
        targetId: String,
        attackerUid: String,
        letterChar: Char,
        word: String,
        colorIndex: Int,
        x: Float,
        y: Float,
        newLives: Int,
        knockVx: Float,
        knockVy: Float,
        stunnedUntilMs: Long,
        eliminated: Boolean,
        eliminatedAtMs: Long,
        reviveAtMs: Long = 0L
    ): Result<Unit> {
        val targetPath = "rooms/$code/players/$targetId"
        return try {
            requireUserId()
            db.document(targetPath).update(
                mapOf(
                    "lives" to newLives.coerceIn(0, 6).toLong(),
                    "vx" to knockVx.toDouble().coerceIn(-2500.0, 2500.0),
                    "vy" to knockVy.toDouble().coerceIn(-2500.0, 2500.0),
                    "stunnedUntilMs" to stunnedUntilMs.coerceAtLeast(0L),
                    "eliminated" to eliminated,
                    "eliminatedAtMs" to eliminatedAtMs.coerceAtLeast(0L),
                    "reviveAtMs" to reviveAtMs.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val hitId = "hit_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            db.collection("rooms").document(code).collection("hits").document(hitId).set(
                mapOf(
                    "attackerUid" to attackerUid,
                    "targetId" to targetId,
                    "letterChar" to letterChar.uppercaseChar().toString(),
                    "word" to word.take(16),
                    "colorIndex" to colorIndex.coerceIn(0, 15).toLong(),
                    "x" to x.toDouble().coerceIn(0.0, 3000.0),
                    "y" to y.toDouble().coerceIn(0.0, 2000.0),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, targetPath)
            Result.failure(e)
        }
    }

    suspend fun spawnLetterAsHost(code: String, letter: GroundLetter): Result<Unit> {
        val path = "rooms/$code/letters/${letter.id}"
        return try {
            requireUserId()
            db.document(path).set(
                mapOf(
                    "char" to letter.char.uppercaseChar().toString(),
                    "colorIndex" to letter.colorIndex.coerceIn(0, 15).toLong(),
                    "x" to letter.x.toDouble().coerceIn(0.0, 3000.0),
                    "y" to letter.y.toDouble().coerceIn(0.0, 2000.0),
                    "rotationDeg" to letter.rotationDeg.toDouble().coerceIn(-360.0, 360.0),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLetterOwnership(
        code: String,
        letterId: String,
        heldByUid: String?,
        x: Float,
        y: Float
    ): Result<Unit> {
        val path = "rooms/$code/letters/$letterId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "heldByUid" to heldByUid,
                    "x" to x.toDouble().coerceIn(0.0, 3000.0),
                    "y" to y.toDouble().coerceIn(0.0, 2000.0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeRoom(code: String): Flow<RoomDoc?> = flow {
        val uid = requireUserId()
        val path = "rooms/$code"
        emitAll(
            db.collection("rooms").document(code)
                .snapshots()
                .map { it.toObject(RoomDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logFlowError(error, OperationType.GET, path, uid); throw error }
        )
    }

    fun observePlayers(code: String): Flow<List<PlayerDoc>> = flow {
        val uid = requireUserId()
        val path = "rooms/$code/players"
        emitAll(
            db.collection("rooms").document(code).collection("players")
                .snapshots()
                .map { it.toObjects(PlayerDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid); throw error }
        )
    }

    fun observeLetters(code: String): Flow<List<LetterDoc>> = flow {
        val uid = requireUserId()
        val path = "rooms/$code/letters"
        emitAll(
            db.collection("rooms").document(code).collection("letters")
                .snapshots()
                .map { it.toObjects(LetterDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid); throw error }
        )
    }

    fun observeHits(code: String): Flow<List<HitDoc>> = flow {
        val uid = requireUserId()
        val path = "rooms/$code/hits"
        emitAll(
            db.collection("rooms").document(code).collection("hits")
                .snapshots()
                .map { it.toObjects(HitDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid); throw error }
        )
    }

    private fun logFlowError(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(ex, op, path)
        }
    }
}
