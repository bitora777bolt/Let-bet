package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.PitEmber
import com.example.ui.theme.StarYellow
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure Kotlin 60fps simulation engine for Letter Smash.
 * Scaled-up arenas populated with melee weapons (bats, hockey sticks, golf sticks,
 * brooms, poles, sticks), massive deep pits that trap thrown characters regardless
 * of enlarged size, grab-and-throw mechanics, 3s revives, kill growth, and bot AI.
 * Strictly zero floating letters or text popups on the arena map.
 */
class GameEngine(
    private val random: Random = Random.Default
) {
    sealed interface GameEvent {
        data class PickedUp(val playerId: String, val char: Char, val quirk: LetterQuirkType) : GameEvent
        data class PickedUpWeapon(val playerId: String, val type: MeleeWeaponType) : GameEvent
        data class Swung(val playerId: String, val char: Char, val quirk: LetterQuirkType) : GameEvent
        data class SwungWeapon(val playerId: String, val type: MeleeWeaponType) : GameEvent
        data class Grabbed(val carrierId: String, val victimId: String) : GameEvent
        data class Threw(val carrierId: String, val victimId: String) : GameEvent
        data class FellInPit(val playerId: String, val creditedAttackerId: String?) : GameEvent
        data class Footstep(val playerId: String, val isScared: Boolean, val speedFactor: Float) : GameEvent
        data class Startled(val playerId: String) : GameEvent
        data class HitLanded(
            val attackerId: String,
            val targetId: String,
            val char: Char,
            val quirk: LetterQuirkType,
            val word: String,
            val x: Float,
            val y: Float,
            val knockVx: Float,
            val knockVy: Float,
            val eliminated: Boolean,
            val comboLevel: Int = 1
        ) : GameEvent
        data class WallBounced(val playerId: String) : GameEvent
        data class Revived(val playerId: String) : GameEvent
        data class MatchWon(val winnerId: String) : GameEvent
    }

    private var arena = ArenaDimensions.forPlayerCount(4)
    private var biome = ArenaBiome.ABYSS_PITS
    private val players = mutableListOf<PlayerEntity>()
    private val letters = mutableListOf<GroundLetter>()
    private val weapons = mutableListOf<GroundWeapon>()
    private val pits = mutableListOf<ArenaPit>()
    private val popups = mutableListOf<ComicPopup>()
    private val particles = mutableListOf<CartoonParticle>()
    private var elapsedMs: Long = 0L
    private var spawnWeaponTimerMs: Long = 0L
    private var winnerId: String? = null
    private var matchFinished: Boolean = false
    private var nextWeaponSeq: Int = 1

    private fun targetWeaponCount(): Int = when {
        biome.hasPits && arena.width >= 2500f -> 18
        biome.hasPits && arena.width >= 2100f -> 15
        biome.hasPits -> 12
        arena.width >= 2500f -> 14
        arena.width >= 2100f -> 12
        else -> 10
    }

    fun setupMatch(initialPlayers: List<PlayerEntity>, biome: ArenaBiome = ArenaBiome.MOUNTAIN_PEAK) {
        arena = ArenaDimensions.forPlayerCount(initialPlayers.size)
        this.biome = biome
        players.clear()
        letters.clear()
        weapons.clear()
        pits.clear()
        pits += ArenaPit.generateFor(arena, biome)
        popups.clear()
        particles.clear()
        elapsedMs = 0L
        spawnWeaponTimerMs = 2000L
        winnerId = null
        matchFinished = false
        nextWeaponSeq = 1

        val count = initialPlayers.size.coerceAtLeast(1)
        val cx = arena.width / 2f
        val cy = arena.height / 2f
        val laneRx = arena.width * 0.41f
        val laneRy = arena.height * 0.41f

        initialPlayers.forEachIndexed { idx, p ->
            val angle = (2.0 * PI * idx / count).toFloat()
            val rawX = cx + cos(angle) * laneRx
            val rawY = cy + sin(angle) * laneRy
            val safe = pushOutsidePits(rawX, rawY, PlayerEntity.RADIUS + 34f)
            players += p.copy(
                x = safe.first,
                y = safe.second,
                targetX = safe.first,
                targetY = safe.second,
                vx = 0f,
                vy = 0f,
                facingAngle = angle + PI.toFloat(),
                targetFacing = angle + PI.toFloat(),
                lives = PlayerEntity.MAX_LIVES,
                heldLetterId = null,
                heldChar = null,
                heldWeaponId = null,
                heldWeaponType = null,
                grabbedPlayerId = null,
                grabbedById = null,
                airborneUntilMs = 0L,
                lastAttackerId = null,
                pitFallUntilMs = 0L,
                trappedInPitId = null,
                throwLaunchMs = 0L,
                swingProgress = 0f,
                swingCooldownMs = 0L,
                stunnedUntilMs = 0L,
                invulnerableUntilMs = 0L,
                squashFactor = 0f,
                eliminated = false,
                eliminatedAtMs = 0L,
                reviveAtMs = 0L,
                kills = 0,
                bonksDealt = 0,
                letterHitsMap = emptyMap(),
                botDecisionTimerMs = random.nextLong(100, 450),
                botWanderAngle = random.nextFloat() * (2f * PI.toFloat())
            )
        }

        // Guarantee at least one of every melee weapon type (bat, hockey stick, golf stick, broom, pole, stick)
        val allTypes = MeleeWeaponType.entries
        allTypes.forEach { type ->
            spawnRandomWeapon(forcedType = type)
        }
        val extraCount = (targetWeaponCount() - allTypes.size).coerceAtLeast(0)
        repeat(extraCount) {
            spawnRandomWeapon()
        }
    }

    fun getSnapshot(): GameSnapshot = GameSnapshot(
        arena = arena,
        biome = biome,
        players = players.toList(),
        letters = emptyList(),
        weapons = weapons.toList(),
        pits = pits.toList(),
        popups = emptyList(),
        particles = particles.toList(),
        elapsedMs = elapsedMs,
        winnerId = winnerId,
        matchFinished = matchFinished
    )

    fun step(
        dtSeconds: Float,
        localPlayerId: String,
        localInput: InputState,
        simulateBots: Boolean = true
    ): List<GameEvent> {
        val dt = dtSeconds.coerceIn(0f, 0.05f)
        val dtMs = (dt * 1000f).toLong()
        elapsedMs += dtMs
        val events = mutableListOf<GameEvent>()

        // Respawn melee weapons periodically so the map stays richly stocked
        val wantWeapons = targetWeaponCount()
        spawnWeaponTimerMs -= dtMs
        if (spawnWeaponTimerMs <= 0L) {
            val groundWeapons = weapons.count { it.heldByUid == null }
            if (groundWeapons < wantWeapons) {
                spawnRandomWeapon()
            }
            spawnWeaponTimerMs = 1900L
        }

        for (i in players.indices) {
            val p = players[i]
            if (p.eliminated) {
                // Keep trapped characters strictly inside their pit until revive!
                val trappedPit = p.trappedInPitId?.let { id -> pits.firstOrNull { it.id == id } }
                if (p.reviveAtMs > 0L && elapsedMs >= p.reviveAtMs) {
                    val safe = randomSafeArenaPoint(margin = p.effectiveRadius + 64f, clearance = p.effectiveRadius + 40f)
                    players[i] = p.copy(
                        x = safe.first,
                        y = safe.second,
                        targetX = safe.first,
                        targetY = safe.second,
                        vx = 0f,
                        vy = 0f,
                        lives = PlayerEntity.MAX_LIVES,
                        heldLetterId = null,
                        heldChar = null,
                        heldWeaponId = null,
                        heldWeaponType = null,
                        grabbedPlayerId = null,
                        grabbedById = null,
                        airborneUntilMs = 0L,
                        lastAttackerId = null,
                        pitFallUntilMs = 0L,
                        trappedInPitId = null,
                        throwLaunchMs = 0L,
                        swingProgress = 0f,
                        swingCooldownMs = 0L,
                        stunnedUntilMs = 0L,
                        invulnerableUntilMs = elapsedMs + 1600L,
                        squashFactor = 0.55f,
                        eliminated = false,
                        eliminatedAtMs = 0L,
                        reviveAtMs = 0L,
                        scaredLevel = 0f
                    )
                    spawnParticles(safe.first, safe.second, count = 10, color = StarYellow, stars = true)
                    events += GameEvent.Revived(p.id)
                } else if (trappedPit != null) {
                    val locked = clampInsidePit(p.x, p.y, trappedPit)
                    players[i] = p.copy(
                        x = locked.first,
                        y = locked.second,
                        vx = 0f,
                        vy = 0f,
                        scaredLevel = 1f,
                        squashFactor = (p.squashFactor - dt * 2.5f).coerceAtLeast(0f)
                    )
                } else {
                    players[i] = p.copy(
                        squashFactor = (p.squashFactor - dt * 3f).coerceAtLeast(0f)
                    )
                }
                continue
            }

            // If carried overhead by another player, stay locked above their head & panic!
            val carrierId = p.grabbedById
            if (carrierId != null) {
                val carrier = players.firstOrNull { it.id == carrierId && !it.eliminated && it.grabbedPlayerId == p.id }
                if (carrier != null) {
                    val carriedX = carrier.x
                    val carriedY = carrier.y - carrier.effectiveRadius - 24f
                    players[i] = p.copy(
                        x = carriedX,
                        y = carriedY,
                        vx = 0f,
                        vy = 0f,
                        scaredLevel = 1f,
                        runSpeedFactor = 0f,
                        bouncePhase = (p.bouncePhase + dt * 14f) % (2f * PI.toFloat()),
                        swingProgress = 0f
                    )
                } else {
                    players[i] = p.copy(grabbedById = null)
                }
                continue
            }

            val input = when {
                p.id == localPlayerId -> localInput
                p.isBot && simulateBots -> computeBotInput(p, dtMs)
                else -> InputState()
            }

            val nextCooldown = (p.swingCooldownMs - dtMs).coerceAtLeast(0L)
            val nextSwing = if (p.swingProgress > 0f) {
                val speed = when (p.heldWeaponType) {
                    MeleeWeaponType.STICK -> 5.0f
                    MeleeWeaponType.HOCKEY_STICK, MeleeWeaponType.POLE -> 4.1f
                    MeleeWeaponType.GOLF_STICK -> 4.4f
                    else -> 3.6f
                }
                val progressed = p.swingProgress + dt * speed
                if (progressed >= 1f) 0f else progressed
            } else 0f
            val nextSquash = (p.squashFactor - dt * 3.6f).coerceAtLeast(0f)
            val stunned = elapsedMs < p.stunnedUntilMs
            val airborne = elapsedMs < p.airborneUntilMs

            val moveLen = hypot(input.moveX, input.moveY)
            val normX = if (moveLen > 0.01f) input.moveX / moveLen.coerceAtLeast(1f) else 0f
            val normY = if (moveLen > 0.01f) input.moveY / moveLen.coerceAtLeast(1f) else 0f

            val baseSpeed = 365f
            val carrySlow = if (p.grabbedPlayerId != null) 0.86f else 1f
            val weaponSlow = when (p.heldWeaponType) {
                MeleeWeaponType.BASEBALL_BAT -> 0.98f
                MeleeWeaponType.HOCKEY_STICK -> 1.03f
                MeleeWeaponType.GOLF_STICK -> 1.04f
                MeleeWeaponType.BROOM -> 1.05f
                MeleeWeaponType.POLE -> 1.01f
                MeleeWeaponType.STICK -> 1.09f
                null -> 1f
            }
            val speedMult = carrySlow * weaponSlow
            var vx = p.vx
            var vy = p.vy

            if (!stunned && !airborne) {
                val targetVx = normX * baseSpeed * speedMult
                val targetVy = normY * baseSpeed * speedMult
                val accel = 11f * dt
                vx += (targetVx - vx) * accel.coerceAtMost(1f)
                vy += (targetVy - vy) * accel.coerceAtMost(1f)
            } else {
                val dragRate = if (airborne) 1.15f else 3.0f
                val drag = (1f - dragRate * dt).coerceAtLeast(0f)
                vx *= drag
                vy *= drag
            }

            var nx = p.x + vx * dt
            var ny = p.y + vy * dt
            val pad = p.effectiveRadius + 24f
            var bounced = false
            val wallRestitution = if (stunned || airborne) 0.82f else 0.35f

            if (nx < pad) {
                nx = pad; vx = kotlin.math.abs(vx) * wallRestitution; bounced = true
            } else if (nx > arena.width - pad) {
                nx = arena.width - pad; vx = -kotlin.math.abs(vx) * wallRestitution; bounced = true
            }
            if (ny < pad) {
                ny = pad; vy = kotlin.math.abs(vy) * wallRestitution; bounced = true
            } else if (ny > arena.height - pad) {
                ny = arena.height - pad; vy = -kotlin.math.abs(vy) * wallRestitution; bounced = true
            }
            if (bounced && (stunned || airborne) && hypot(vx, vy) > 120f) {
                events += GameEvent.WallBounced(p.id)
                spawnParticles(nx, ny, count = 4, color = StarYellow, stars = true)
            }

            val nextFacing = if (moveLen > 0.14f && !stunned && !airborne) {
                atan2(normY, normX)
            } else p.facingAngle

            val speedMag = hypot(vx, vy)
            val runSpeedFactor = ((speedMag - 25f) / 310f).coerceIn(0f, 1f)
            val nextBounce = if (speedMag > 36f && !stunned && !airborne) {
                (p.bouncePhase + dt * (speedMag / 26f)) % (2f * PI.toFloat())
            } else 0f

            // Detect nearby threat holding/swinging a weapon or grabbing -> scared cartoon panic!
            var maxDanger = if (airborne) 1f else 0f
            for (other in players) {
                if (other.id == p.id || other.eliminated) continue
                val armed = other.heldWeaponType != null || other.grabbedPlayerId != null
                if (!armed) continue
                val d = hypot(other.x - nx, other.y - ny)
                val dangerRadius = if (other.swingProgress > 0f || other.grabbedPlayerId != null) 250f else 185f
                if (d < dangerRadius) {
                    val raw = ((dangerRadius - d) / dangerRadius).coerceIn(0f, 1f)
                    val boosted = if (other.swingProgress > 0f) (raw + 0.55f).coerceAtMost(1f) else raw * 0.85f
                    if (boosted > maxDanger) maxDanger = boosted
                }
            }
            for (pit in pits) {
                val distEdge = hypot(nx - pit.x, ny - pit.y) - pit.radius
                if (distEdge < 42f && !airborne) {
                    maxDanger = maxOf(maxDanger, 0.75f)
                }
            }
            val nextScared = (p.scaredLevel + (maxDanger - p.scaredLevel) * (dt * 9f).coerceAtMost(1f)).coerceIn(0f, 1f)
            val nextScaredCd = (p.scaredAlertCooldownMs - dtMs).coerceAtLeast(0L)
            if (nextScared > 0.55f && p.scaredLevel <= 0.45f && nextScaredCd <= 0L) {
                events += GameEvent.Startled(p.id)
            }

            val curStepSide = if (sin(nextBounce) >= 0f) 1 else -1
            if (speedMag > 90f && !stunned && !airborne && curStepSide != p.lastStepSide) {
                events += GameEvent.Footstep(p.id, isScared = nextScared > 0.35f, speedFactor = runSpeedFactor)
                if (random.nextFloat() < 0.72f) {
                    spawnDustPuff(
                        x = nx - cos(nextFacing) * 18f,
                        y = ny + p.effectiveRadius * 0.68f,
                        isScared = nextScared > 0.35f
                    )
                }
            }

            players[i] = p.copy(
                x = nx,
                y = ny,
                vx = vx,
                vy = vy,
                facingAngle = nextFacing,
                swingCooldownMs = nextCooldown,
                swingProgress = nextSwing,
                squashFactor = nextSquash,
                bouncePhase = nextBounce,
                runSpeedFactor = runSpeedFactor,
                scaredLevel = nextScared,
                lastStepSide = curStepSide,
                scaredAlertCooldownMs = if (nextScared > 0.55f && p.scaredLevel <= 0.45f && nextScaredCd <= 0L) 1600L else nextScaredCd
            )

            // Guaranteed pit-capture check regardless of enlarged player size!
            // Also checks swept segment so high-speed throws can never skip over a pit.
            if (biome.hasPits) {
                val pastThrowGrace = !airborne || (elapsedMs - p.throwLaunchMs >= 70L)
                if (pastThrowGrace) {
                    val capturedPit = pits.firstOrNull { pit ->
                        segmentDistToPoint(p.x, p.y, nx, ny, pit.x, pit.y) < pit.radius * 0.94f
                    }
                    if (capturedPit != null) {
                        handlePitFall(i, capturedPit, events)
                        continue
                    }
                }
            }

            // Dedicated PU (Grab / Throw) action
            if (input.grabTriggered && !stunned && !airborne) {
                if (players[i].grabbedPlayerId != null) {
                    tryThrow(i, events)
                } else {
                    tryGrab(i, events)
                }
            }

            // Pick Up / Swap melee weapon action
            if (input.pickupTriggered && !stunned && !airborne && players[i].grabbedPlayerId == null) {
                tryPickupOrSwap(i, events)
            }

            // Hit / Swing action (if carrying a rival, throw them!)
            if (input.hitTriggered && !stunned && !airborne) {
                if (players[i].grabbedPlayerId != null) {
                    tryThrow(i, events)
                } else {
                    trySwing(i, events)
                }
            }
        }

        // Soft cartoon player-to-player bump separation (skip carried & pit-trapped players!)
        for (i in 0 until players.size) {
            val ai = players[i]
            if (ai.eliminated || ai.grabbedById != null || ai.trappedInPitId != null) continue
            for (j in i + 1 until players.size) {
                val bj = players[j]
                if (bj.eliminated || bj.grabbedById != null || bj.trappedInPitId != null) continue
                if (ai.grabbedPlayerId == bj.id || bj.grabbedPlayerId == ai.id) continue
                val dx = bj.x - ai.x
                val dy = bj.y - ai.y
                val dist = hypot(dx, dy)
                val minDist = ai.effectiveRadius + bj.effectiveRadius
                if (dist in 0.001f..minDist) {
                    val push = (minDist - dist) * 0.5f
                    val ux = dx / dist
                    val uy = dy / dist
                    val padA = ai.effectiveRadius + 24f
                    val padB = bj.effectiveRadius + 24f
                    players[i] = ai.copy(
                        x = (ai.x - ux * push).coerceIn(padA, arena.width - padA),
                        y = (ai.y - uy * push).coerceIn(padA, arena.height - padA)
                    )
                    players[j] = bj.copy(
                        x = (bj.x + ux * push).coerceIn(padB, arena.width - padB),
                        y = (bj.y + uy * push).coerceIn(padB, arena.height - padB)
                    )
                }
            }
        }

        // Update visual particles (stars, dust puffs, embers)
        popups.clear()
        for (i in particles.indices.reversed()) {
            val pt = particles[i]
            val age = elapsedMs - pt.createdAtMs
            if (age >= pt.lifeMs) {
                particles.removeAt(i)
            } else {
                particles[i] = pt.copy(
                    x = pt.x + pt.vx * dt,
                    y = pt.y + pt.vy * dt,
                    vx = pt.vx * (1f - 2.4f * dt),
                    vy = pt.vy * (1f - 2.4f * dt) + 220f * dt
                )
            }
        }

        // 5-minute match winner limit (most KOs wins!)
        if (!matchFinished && players.size >= 2 && elapsedMs >= GameSnapshot.MATCH_DURATION_MS) {
            matchFinished = true
            val winner = players.sortedWith(
                compareByDescending<PlayerEntity> { it.kills }
                    .thenByDescending { it.bonksDealt }
                    .thenByDescending { it.lives }
                    .thenByDescending { !it.eliminated }
            ).firstOrNull()
            winnerId = winner?.id
            winnerId?.let { events += GameEvent.MatchWon(it) }
        }

        return events
    }

    /**
     * Pulls and locks any fallen/thrown character strictly inside the pit radius
     * so they visibly stay inside the chasm regardless of enlarged body size.
     */
    private fun clampInsidePit(x: Float, y: Float, pit: ArenaPit): Pair<Float, Float> {
        val dx = x - pit.x
        val dy = y - pit.y
        val dist = hypot(dx, dy)
        val maxInside = (pit.radius * 0.56f).coerceAtLeast(24f)
        return if (dist <= maxInside) {
            Pair(x, y)
        } else {
            val a = if (dist > 0.01f) atan2(dy, dx) else 0f
            Pair(pit.x + cos(a) * maxInside, pit.y + sin(a) * maxInside)
        }
    }

    private fun segmentDistToPoint(ax: Float, ay: Float, bx: Float, by: Float, px: Float, py: Float): Float {
        val abx = bx - ax
        val aby = by - ay
        val lenSq = abx * abx + aby * aby
        if (lenSq < 0.0001f) return hypot(px - ax, py - ay)
        val t = (((px - ax) * abx + (py - ay) * aby) / lenSq).coerceIn(0f, 1f)
        val cx = ax + abx * t
        val cy = ay + aby * t
        return hypot(px - cx, py - cy)
    }

    private fun handlePitFall(playerIndex: Int, pit: ArenaPit, events: MutableList<GameEvent>) {
        val victim = players[playerIndex]
        val killerId = victim.lastAttackerId?.takeIf { id -> id != victim.id && players.any { it.id == id } }

        releaseCarriedVictim(victim)
        dropHeldItems(victim, pit)

        // Lock trapped victim cleanly inside the pit regardless of how large they grew!
        val insidePos = clampInsidePit(victim.x, victim.y, pit)

        players[playerIndex] = victim.copy(
            x = insidePos.first,
            y = insidePos.second,
            lives = 0,
            vx = 0f,
            vy = 0f,
            heldLetterId = null,
            heldChar = null,
            heldWeaponId = null,
            heldWeaponType = null,
            grabbedPlayerId = null,
            grabbedById = null,
            airborneUntilMs = 0L,
            eliminated = true,
            eliminatedAtMs = elapsedMs,
            reviveAtMs = elapsedMs + PlayerEntity.REVIVE_DELAY_MS,
            pitFallUntilMs = elapsedMs + PlayerEntity.REVIVE_DELAY_MS,
            trappedInPitId = pit.id,
            squashFactor = 1.0f,
            scaredLevel = 1f
        )

        if (killerId != null) {
            val kIdx = players.indexOfFirst { it.id == killerId }
            if (kIdx >= 0) {
                val killer = players[kIdx]
                players[kIdx] = killer.copy(
                    kills = killer.kills + 1,
                    bonksDealt = killer.bonksDealt + 1,
                    squashFactor = 0.45f
                )
            }
        }

        spawnParticles(insidePos.first, insidePos.second, count = 16, color = PitEmber, stars = false)
        spawnParticles(insidePos.first, insidePos.second, count = 10, color = StarYellow, stars = true)
        events += GameEvent.FellInPit(victim.id, killerId)
    }

    private fun releaseCarriedVictim(carrier: PlayerEntity) {
        val carriedId = carrier.grabbedPlayerId ?: return
        val vIdx = players.indexOfFirst { it.id == carriedId }
        if (vIdx >= 0) {
            val v = players[vIdx]
            val safe = pushOutsidePits(carrier.x, carrier.y, v.effectiveRadius + 24f)
            players[vIdx] = v.copy(
                grabbedById = null,
                x = safe.first,
                y = safe.second
            )
        }
    }

    private fun dropHeldItems(p: PlayerEntity, nearPit: ArenaPit? = null) {
        val dropPt = if (nearPit != null) {
            pushOutsidePits(p.x, p.y, 48f, extraPit = nearPit)
        } else {
            Pair(
                (p.x - cos(p.facingAngle) * 40f).coerceIn(80f, arena.width - 80f),
                (p.y - sin(p.facingAngle) * 40f).coerceIn(80f, arena.height - 80f)
            )
        }
        p.heldWeaponId?.let { prevW ->
            val wIdx = weapons.indexOfFirst { it.id == prevW }
            if (wIdx >= 0) {
                weapons[wIdx] = weapons[wIdx].copy(
                    heldByUid = null,
                    x = dropPt.first,
                    y = dropPt.second,
                    rotationDeg = random.nextFloat() * 360f
                )
            }
        }
    }

    private fun tryGrab(carrierIndex: Int, events: MutableList<GameEvent>) {
        val carrier = players[carrierIndex]
        if (carrier.grabbedPlayerId != null) return
        val grabReachExtra = 72f
        val candidateIndex = players.indices
            .filter { idx ->
                val other = players[idx]
                idx != carrierIndex &&
                    !other.eliminated &&
                    other.grabbedById == null &&
                    other.grabbedPlayerId == null &&
                    other.trappedInPitId == null &&
                    elapsedMs >= other.airborneUntilMs &&
                    hypot(other.x - carrier.x, other.y - carrier.y) <= (carrier.effectiveRadius + other.effectiveRadius + grabReachExtra)
            }
            .minByOrNull { idx -> hypot(players[idx].x - carrier.x, players[idx].y - carrier.y) }
            ?: return

        val victim = players[candidateIndex]
        dropHeldItems(victim)
        players[carrierIndex] = carrier.copy(
            grabbedPlayerId = victim.id,
            swingProgress = 0f
        )
        players[candidateIndex] = victim.copy(
            grabbedById = carrier.id,
            lastAttackerId = carrier.id,
            heldLetterId = null,
            heldChar = null,
            heldWeaponId = null,
            heldWeaponType = null,
            scaredLevel = 1f,
            swingProgress = 0f
        )
        events += GameEvent.Grabbed(carrier.id, victim.id)
    }

    private fun tryThrow(carrierIndex: Int, events: MutableList<GameEvent>) {
        val carrier = players[carrierIndex]
        val victimId = carrier.grabbedPlayerId ?: return
        val victimIndex = players.indexOfFirst { it.id == victimId }
        players[carrierIndex] = carrier.copy(
            grabbedPlayerId = null,
            swingProgress = 0.05f,
            swingCooldownMs = 320L
        )
        if (victimIndex < 0) return

        val victim = players[victimIndex]
        val throwSpeed = 1040f
        val dirX = cos(carrier.facingAngle)
        val dirY = sin(carrier.facingAngle)
        val launchX = (carrier.x + dirX * (carrier.effectiveRadius + victim.effectiveRadius + 16f))
            .coerceIn(victim.effectiveRadius + 28f, arena.width - victim.effectiveRadius - 28f)
        val launchY = (carrier.y + dirY * (carrier.effectiveRadius + victim.effectiveRadius + 16f))
            .coerceIn(victim.effectiveRadius + 28f, arena.height - victim.effectiveRadius - 28f)

        players[victimIndex] = victim.copy(
            x = launchX,
            y = launchY,
            vx = dirX * throwSpeed,
            vy = dirY * throwSpeed,
            grabbedById = null,
            lastAttackerId = carrier.id,
            airborneUntilMs = elapsedMs + 480L,
            throwLaunchMs = elapsedMs,
            stunnedUntilMs = elapsedMs + 820L,
            squashFactor = 0.65f,
            scaredLevel = 1f
        )
        spawnParticles(launchX, launchY, count = 8, color = StarYellow, stars = true)
        events += GameEvent.Threw(carrier.id, victim.id)
    }

    fun applyRemoteHitVisual(
        x: Float,
        y: Float,
        word: String,
        colorIndex: Int
    ) {
        spawnParticles(x, y - 16f, count = 8, color = StarYellow, stars = true)
    }

    fun spawnRandomWeapon(forcedType: MeleeWeaponType? = null): GroundWeapon {
        val pos = randomSafeArenaPoint(margin = 105f, clearance = 48f)
        val type = forcedType ?: MeleeWeaponType.entries[random.nextInt(MeleeWeaponType.entries.size)]
        val w = GroundWeapon(
            id = "wpn_${nextWeaponSeq++}",
            type = type,
            x = pos.first,
            y = pos.second,
            rotationDeg = random.nextFloat() * 360f,
            spawnedAtMs = elapsedMs
        )
        weapons += w
        return w
    }

    private fun randomSafeArenaPoint(margin: Float, clearance: Float): Pair<Float, Float> {
        repeat(36) {
            val x = margin + random.nextFloat() * (arena.width - margin * 2f).coerceAtLeast(100f)
            val y = margin + random.nextFloat() * (arena.height - margin * 2f).coerceAtLeast(100f)
            if (pits.none { hypot(x - it.x, y - it.y) < it.radius + clearance }) {
                return Pair(x, y)
            }
        }
        return pushOutsidePits(arena.width / 2f, arena.height / 2f, clearance)
    }

    private fun pushOutsidePits(x: Float, y: Float, clearance: Float, extraPit: ArenaPit? = null): Pair<Float, Float> {
        var px = x.coerceIn(76f, arena.width - 76f)
        var py = y.coerceIn(76f, arena.height - 76f)
        val checkPits = if (extraPit != null && pits.none { it.id == extraPit.id }) pits + extraPit else pits
        for (pit in checkPits) {
            val dx = px - pit.x
            val dy = py - pit.y
            val dist = hypot(dx, dy)
            val minDist = pit.radius + clearance
            if (dist < minDist) {
                val angle = if (dist > 0.01f) atan2(dy, dx) else random.nextFloat() * (2f * PI.toFloat())
                px = (pit.x + cos(angle) * minDist).coerceIn(76f, arena.width - 76f)
                py = (pit.y + sin(angle) * minDist).coerceIn(76f, arena.height - 76f)
            }
        }
        return Pair(px, py)
    }

    private fun tryPickupOrSwap(playerIndex: Int, events: MutableList<GameEvent>) {
        val p = players[playerIndex]
        val nearestWeapon = weapons
            .filter { it.heldByUid == null }
            .minByOrNull { hypot(it.x - p.x, it.y - p.y) }
            ?: return
        val dist = hypot(nearestWeapon.x - p.x, nearestWeapon.y - p.y)
        if (dist > 118f) return

        dropHeldItems(p)

        val idx = weapons.indexOfFirst { it.id == nearestWeapon.id }
        if (idx >= 0) {
            weapons[idx] = nearestWeapon.copy(heldByUid = p.id)
        }
        players[playerIndex] = p.copy(
            heldLetterId = null,
            heldChar = null,
            heldWeaponId = nearestWeapon.id,
            heldWeaponType = nearestWeapon.type
        )
        spawnParticles(p.x, p.y, count = 6, color = nearestWeapon.type.accentColor, stars = false)
        events += GameEvent.PickedUpWeapon(p.id, nearestWeapon.type)
    }

    private fun trySwing(attackerIndex: Int, events: MutableList<GameEvent>) {
        val attacker = players[attackerIndex]
        if (attacker.swingCooldownMs > 0L) return
        val weapon = attacker.heldWeaponType ?: return

        players[attackerIndex] = attacker.copy(
            swingProgress = 0.02f,
            swingSeq = attacker.swingSeq + 1L,
            swingCooldownMs = weapon.swingCooldownMs
        )
        events += GameEvent.SwungWeapon(attacker.id, weapon)

        for (targetIndex in players.indices) {
            if (targetIndex == attackerIndex) continue
            val target = players[targetIndex]
            if (target.eliminated || elapsedMs < target.invulnerableUntilMs || target.grabbedById != null) continue

            val dx = target.x - attacker.x
            val dy = target.y - attacker.y
            val dist = hypot(dx, dy)
            val hitRange = weapon.reach * (1f + (attacker.sizeScale - 1f) * 0.45f) + target.effectiveRadius
            if (dist > hitRange) continue

            val angleToTarget = atan2(dy, dx)
            val angleDiff = kotlin.math.abs(normalizeAngle(angleToTarget - attacker.facingAngle))
            if (angleDiff > weapon.arcRadians * 0.55f && dist > (attacker.effectiveRadius + target.effectiveRadius) * 0.8f) continue

            val ux = if (dist > 0.001f) dx / dist else cos(attacker.facingAngle)
            val uy = if (dist > 0.001f) dy / dist else sin(attacker.facingAngle)
            val knockVx = ux * weapon.knockbackForce
            val knockVy = uy * weapon.knockbackForce

            if (target.grabbedPlayerId != null) {
                releaseCarriedVictim(target)
            }

            val newLives = (target.lives - 1).coerceAtLeast(0)
            val isElim = newLives == 0

            players[targetIndex] = target.copy(
                lives = newLives,
                vx = knockVx,
                vy = knockVy,
                grabbedPlayerId = null,
                lastAttackerId = attacker.id,
                stunnedUntilMs = elapsedMs + 680L,
                invulnerableUntilMs = elapsedMs + 950L,
                squashFactor = 1.0f,
                heldLetterId = if (isElim) null else target.heldLetterId,
                heldChar = if (isElim) null else target.heldChar,
                heldWeaponId = if (isElim) null else target.heldWeaponId,
                heldWeaponType = if (isElim) null else target.heldWeaponType,
                eliminated = isElim,
                eliminatedAtMs = if (isElim) elapsedMs else 0L,
                reviveAtMs = if (isElim) elapsedMs + PlayerEntity.REVIVE_DELAY_MS else 0L
            )

            if (isElim) {
                dropHeldItems(target)
            }

            val updatedAttacker = players[attackerIndex]
            players[attackerIndex] = updatedAttacker.copy(
                kills = updatedAttacker.kills + if (isElim) 1 else 0,
                bonksDealt = updatedAttacker.bonksDealt + 1,
                squashFactor = if (isElim) 0.45f else updatedAttacker.squashFactor
            )

            spawnParticles(
                target.x,
                target.y - 12f,
                count = if (isElim) 16 else 9,
                color = StarYellow,
                stars = true
            )

            events += GameEvent.HitLanded(
                attackerId = attacker.id,
                targetId = target.id,
                char = ' ',
                quirk = LetterQuirkType.HEAVY_CHONK,
                word = "",
                x = target.x,
                y = target.y,
                knockVx = knockVx,
                knockVy = knockVy,
                eliminated = isElim,
                comboLevel = (updatedAttacker.bonksDealt + 1).coerceIn(1, 6)
            )
        }
    }

    private fun spawnDustPuff(x: Float, y: Float, isScared: Boolean) {
        val puffColor = if (isScared) biome.ambientParticleColor else biome.dustColor
        particles += CartoonParticle(
            x = x + (random.nextFloat() - 0.5f) * 14f,
            y = y + (random.nextFloat() - 0.5f) * 6f,
            vx = (random.nextFloat() - 0.5f) * 45f,
            vy = -30f - random.nextFloat() * 45f,
            size = if (isScared) 8f + random.nextFloat() * 5f else 5f + random.nextFloat() * 4f,
            color = puffColor,
            isStar = false,
            createdAtMs = elapsedMs,
            lifeMs = 280L + random.nextLong(0, 140)
        )
    }

    private fun computeBotInput(bot: PlayerEntity, dtMs: Long): InputState {
        var pickup = false
        var hit = false
        var grab = false
        var moveX = 0f
        var moveY = 0f

        if (bot.grabbedPlayerId != null) {
            val targetPit = pits.minByOrNull { hypot(it.x - bot.x, it.y - bot.y) }
            if (targetPit != null) {
                val dx = targetPit.x - bot.x
                val dy = targetPit.y - bot.y
                val dist = hypot(dx, dy)
                if (dist > 1f) {
                    moveX = dx / dist
                    moveY = dy / dist
                }
                if (dist < targetPit.radius + 260f && random.nextFloat() < 0.25f) {
                    grab = true
                }
            } else {
                moveX = cos(bot.botWanderAngle)
                moveY = sin(bot.botWanderAngle)
                if (random.nextFloat() < 0.08f) grab = true
            }
        } else if (bot.heldWeaponType == null) {
            val nearestWeapon = weapons
                .filter { it.heldByUid == null }
                .minByOrNull { hypot(it.x - bot.x, it.y - bot.y) }
            if (nearestWeapon != null) {
                val dx = nearestWeapon.x - bot.x
                val dy = nearestWeapon.y - bot.y
                val dist = hypot(dx, dy)
                if (dist > 4f) {
                    moveX = dx / dist
                    moveY = dy / dist
                }
                if (dist < 105f) pickup = true
            }
        } else {
            val nearestRival = players
                .filter { it.id != bot.id && !it.eliminated && it.grabbedById == null && it.trappedInPitId == null }
                .minByOrNull { hypot(it.x - bot.x, it.y - bot.y) }
            if (nearestRival != null) {
                val dx = nearestRival.x - bot.x
                val dy = nearestRival.y - bot.y
                val dist = hypot(dx, dy)
                val attackRange = (bot.heldWeaponType.reach) + bot.effectiveRadius * 0.6f
                if (dist > attackRange * 0.72f) {
                    moveX = dx / dist.coerceAtLeast(1f)
                    moveY = dy / dist.coerceAtLeast(1f)
                } else if (dist > 1f) {
                    val angle = atan2(dy, dx)
                    moveX = cos(angle + 0.35f)
                    moveY = sin(angle + 0.35f)
                }
                if (biome.hasPits && dist < bot.effectiveRadius + nearestRival.effectiveRadius + 58f && random.nextFloat() < 0.055f) {
                    grab = true
                } else if (dist < attackRange && bot.swingCooldownMs <= 0L && random.nextFloat() < 0.14f) {
                    hit = true
                }
            } else {
                moveX = cos(bot.botWanderAngle)
                moveY = sin(bot.botWanderAngle)
            }
        }

        // Gently keep bots away from walking blindly into the huge pits
        for (pit in pits) {
            val dx = bot.x - pit.x
            val dy = bot.y - pit.y
            val dist = hypot(dx, dy)
            val avoidR = pit.radius + bot.effectiveRadius + 62f
            if (dist in 0.01f..avoidR) {
                val push = (avoidR - dist) / avoidR
                moveX += (dx / dist) * push * 2.4f
                moveY += (dy / dist) * push * 2.4f
            }
        }

        val nextTimer = bot.botDecisionTimerMs - dtMs
        val idx = players.indexOfFirst { it.id == bot.id }
        if (idx >= 0) {
            if (nextTimer <= 0L) {
                players[idx] = players[idx].copy(
                    botDecisionTimerMs = random.nextLong(350, 900),
                    botWanderAngle = random.nextFloat() * (2f * PI.toFloat())
                )
            } else {
                players[idx] = players[idx].copy(botDecisionTimerMs = nextTimer)
            }
        }

        return InputState(moveX = moveX, moveY = moveY, pickupTriggered = pickup, hitTriggered = hit, grabTriggered = grab)
    }

    private fun spawnParticles(x: Float, y: Float, count: Int, color: Color, stars: Boolean) {
        repeat(count) {
            val angle = random.nextFloat() * (2f * PI.toFloat())
            val speed = 110f + random.nextFloat() * 210f
            particles += CartoonParticle(
                x = x,
                y = y,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed - 90f,
                size = if (stars) 9f + random.nextFloat() * 7f else 6f + random.nextFloat() * 6f,
                color = color,
                isStar = stars,
                createdAtMs = elapsedMs,
                lifeMs = 420L + random.nextLong(0, 220)
            )
        }
    }

    private fun normalizeAngle(rad: Float): Float {
        var a = rad
        while (a > PI) a -= (2.0 * PI).toFloat()
        while (a < -PI) a += (2.0 * PI).toFloat()
        return a
    }
}
