package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Group
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Brush
import com.example.R
import com.example.game.ArenaBiome
import com.example.game.ArenaPit
import com.example.game.PlayerEntity
import com.example.ui.LetterSmashUiState
import com.example.ui.components.ToyBadge
import com.example.ui.theme.ArenaFloorShadow
import com.example.ui.theme.BrassTrim
import com.example.ui.theme.CarvedStoneDark
import com.example.ui.theme.CarvedStoneMid
import com.example.ui.theme.CarvedWoodDark
import com.example.ui.theme.CarvedWoodLight
import com.example.ui.theme.CarvedWoodMid
import com.example.ui.theme.CoralDark
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.CreamPaper
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.PitAbyssDeep
import com.example.ui.theme.PitEmber
import com.example.ui.theme.SkyDark
import com.example.ui.theme.SkySecondary
import com.example.ui.theme.StarYellow
import com.example.ui.theme.ToyInk
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun GameArenaScreen(
    state: LetterSmashUiState,
    onJoystickMove: (Float, Float) -> Unit,
    onKeyMoveChange: (up: Boolean?, down: Boolean?, left: Boolean?, right: Boolean?) -> Unit,
    onPickup: () -> Unit,
    onGrab: () -> Unit,
    onHit: () -> Unit,
    onToggleMute: () -> Unit,
    onLeave: () -> Unit
) {
    BackHandler { onLeave() }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    val context = LocalContext.current

    val localPlayer = state.snapshot.players.firstOrNull { it.id == state.localPlayerId }
    val snap = state.snapshot
    val biome = snap.biome
    val backdropRes = biome.backdropRes
    val terrainBitmap = remember(context, biome) {
        backdropRes?.let { res ->
            runCatching { ImageBitmap.imageResource(context.resources, res) }.getOrNull()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(biome.backdropBaseColor)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { ev ->
                val isDown = ev.type == KeyEventType.KeyDown
                val isUp = ev.type == KeyEventType.KeyUp
                if (!isDown && !isUp) return@onPreviewKeyEvent false
                when (ev.key) {
                    Key.W, Key.DirectionUp -> { onKeyMoveChange(isDown, null, null, null); true }
                    Key.S, Key.DirectionDown -> { onKeyMoveChange(null, isDown, null, null); true }
                    Key.A, Key.DirectionLeft -> { onKeyMoveChange(null, null, isDown, null); true }
                    Key.D, Key.DirectionRight -> { onKeyMoveChange(null, null, null, isDown); true }
                    Key.E -> { if (isDown) onPickup(); true }
                    Key.G, Key.F, Key.P -> { if (isDown) onGrab(); true }
                    Key.Spacebar -> { if (isDown) onHit(); true }
                    else -> false
                }
            }
    ) {
        // FULL-BLEED SCENIC ENVIRONMENT BACKDROP (or deep stone ruins chasm for ABYSS_PITS)
        if (backdropRes != null) {
            Image(
                painter = painterResource(id = backdropRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF282D38), biome.backdropBaseColor, PitAbyssDeep)
                        )
                    )
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(biome.backdropBaseColor.copy(alpha = 0.56f))
        )

        // FULL-BLEED REALISTIC ARENA CANVAS
        Canvas(modifier = Modifier.fillMaxSize()) {
            val viewW = size.width
            val viewH = size.height
            val arenaW = snap.arena.width.coerceAtLeast(600f)
            val arenaH = snap.arena.height.coerceAtLeast(400f)

            // Responsive camera zoom scaled nicely for the larger arena & dominating pits
            val fitScale = minOf(viewW / 1280f, viewH / 760f).coerceIn(0.48f, 1.15f)
            val camTarget = localPlayer?.takeIf { !it.eliminated || it.trappedInPitId != null }
                ?: snap.players.firstOrNull { !it.eliminated }
                ?: localPlayer
            val focusX = camTarget?.x ?: (arenaW / 2f)
            val focusY = camTarget?.y ?: (arenaH / 2f)

            val halfVisibleW = viewW / (2f * fitScale)
            val halfVisibleH = viewH / (2f * fitScale)

            val camX = if (arenaW <= halfVisibleW * 2f) {
                arenaW / 2f
            } else {
                focusX.coerceIn(halfVisibleW - 60f, arenaW - halfVisibleW + 60f)
            }
            val camY = if (arenaH <= halfVisibleH * 2f) {
                arenaH / 2f
            } else {
                focusY.coerceIn(halfVisibleH - 60f, arenaH - halfVisibleH + 60f)
            }

            withTransform({
                translate(left = viewW / 2f, top = viewH / 2f)
                scale(scaleX = fitScale, scaleY = fitScale, pivot = Offset.Zero)
                translate(left = -camX, top = -camY)
            }) {
                val nowMs = snap.elapsedMs
                drawRealisticArenaFloor(biome, terrainBitmap, arenaW, arenaH, nowMs)
                if (snap.pits.isNotEmpty()) {
                    drawArenaPits(snap.pits, nowMs)
                }

                // Draw ground melee weapons (bats, hockey sticks, golf sticks, brooms, poles, sticks)
                snap.weapons.filter { it.heldByUid == null }.forEach { wpn ->
                    val isNearLocal = localPlayer != null && !localPlayer.eliminated &&
                        hypot(wpn.x - localPlayer.x, wpn.y - localPlayer.y) <= 118f
                    drawGroundWeapon(wpn, nowMs, isNearLocal)
                }

                // Render trapped-in-pit characters first (down inside the chasm walls!)
                val maxKills = snap.players.maxOfOrNull { it.kills } ?: 0
                val trappedPlayers = snap.players.filter { it.eliminated && it.trappedInPitId != null }
                trappedPlayers.forEach { p ->
                    val pit = snap.pits.firstOrNull { it.id == p.trappedInPitId }
                    drawCartoonPlayer(
                        player = p,
                        isLocal = p.id == state.localPlayerId,
                        isLeader = false,
                        elapsedMs = nowMs,
                        trappedPitRadius = pit?.radius
                    )
                }

                // Draw active players sorted by Y (carried rivals draw last overhead!)
                val sortedPlayers = snap.players
                    .filter { !it.eliminated }
                    .sortedWith(compareBy<PlayerEntity> { it.grabbedById != null }.thenBy { it.y })
                sortedPlayers.forEach { p ->
                    drawCartoonPlayer(
                        player = p,
                        isLocal = p.id == state.localPlayerId,
                        isLeader = p.kills > 0 && p.kills == maxKills,
                        elapsedMs = nowMs,
                        trappedPitRadius = null
                    )
                }

                // Draw visual impact particles (stars, dust puffs, & embers) — no floating text!
                snap.particles.forEach { pt ->
                    val alpha = (1f - (nowMs - pt.createdAtMs).toFloat() / pt.lifeMs).coerceIn(0f, 1f)
                    if (pt.isStar) {
                        drawSpinningStar(Offset(pt.x, pt.y), pt.size, pt.color.copy(alpha = alpha), nowMs * 0.01f)
                    } else {
                        drawCircle(pt.color.copy(alpha = alpha), radius = pt.size, center = Offset(pt.x, pt.y))
                    }
                }

                // Live drifting environmental weather & ambient atmosphere
                drawAmbientAtmosphere(biome, arenaW, arenaH, nowMs)
            }
        }

        // TOP HUD BAR
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val remSec = ((snap.remainingMs + 999L) / 1000L).coerceAtLeast(0L)
                val mins = remSec / 60L
                val secs = remSec % 60L
                val timerText = String.format("%d:%02d", mins, secs)
                val isUrgent = remSec <= 30L
                ToyBadge(
                    text = timerText,
                    backgroundColor = if (isUrgent) CoralPrimary else StarYellow,
                    textColor = if (isUrgent) CreamPaper else ToyInk
                )
                localPlayer?.let { loc ->
                    val pct = (loc.sizeScale * 100f).roundToInt()
                    ToyBadge(
                        text = if (loc.kills > 0) "${loc.kills} · ${pct}%" else "0",
                        backgroundColor = if (loc.kills > 0) CoralPrimary else CreamPaper,
                        textColor = if (loc.kills > 0) CreamPaper else ToyInk
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Mini-map Radar themed to the active environment (shows deep pits too!)
                MiniMapRadar(
                    biome = biome,
                    arenaWidth = snap.arena.width,
                    arenaHeight = snap.arena.height,
                    pits = snap.pits,
                    players = snap.players,
                    localId = state.localPlayerId
                )

                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(CarvedStoneMid, CarvedStoneDark)))
                        .border(2.5.dp, BrassTrim, CircleShape)
                        .testTag("game_mute_button")
                ) {
                    Icon(
                        imageVector = if (state.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = stringResource(R.string.cd_sound_toggle),
                        tint = CreamPaper
                    )
                }
                IconButton(
                    onClick = onLeave,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(CarvedStoneMid, CarvedStoneDark)))
                        .border(2.5.dp, BrassTrim, CircleShape)
                        .testTag("game_leave_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = stringResource(R.string.cd_leave),
                        tint = CreamPaper
                    )
                }
            }
        }

        // 3-Second Auto-Revive Countdown Banner
        if (localPlayer?.eliminated == true) {
            val reviveRemMs = (localPlayer.reviveAtMs - snap.elapsedMs).coerceAtLeast(0L)
            val reviveSec = ((reviveRemMs + 999L) / 1000L).coerceIn(1L, 3L)
            val keepMsg = if (localPlayer.kills > 0) " · Keeping your size!" else ""
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = 56.dp)
                    .clip(RoundedCornerShape(50))
                    .background(CoralPrimary)
                    .border(2.5.dp, ToyInk, RoundedCornerShape(50))
                    .padding(horizontal = 22.dp, vertical = 9.dp)
            ) {
                Text(
                    text = "Reviving in ${reviveSec}s…$keepMsg",
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = CreamPaper,
                    fontSize = 16.sp
                )
            }
        }

        // BOTTOM CONTROLS: Virtual Joystick (left) + Dedicated PU / Pick Up / Hit Buttons (right)
        if (localPlayer?.eliminated != true) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(start = 22.dp, bottom = 20.dp)
            ) {
                VirtualJoystick(onMove = onJoystickMove)
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(end = 20.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                // Dedicated 'PU' Button (Pick Up / Grab nearby opponent & Throw!)
                val isCarrying = state.isGrabbingRival
                val grabHighlight = isCarrying || state.canGrabNearby
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                if (isCarrying) listOf(PitEmber, Color(0xFFB54E14))
                                else listOf(CarvedWoodLight, CarvedWoodDark)
                            )
                        )
                        .border(
                            width = if (grabHighlight) 4.dp else 3.dp,
                            color = if (grabHighlight) StarYellow else BrassTrim,
                            shape = CircleShape
                        )
                        .clickable(onClick = onGrab)
                        .semantics { contentDescription = if (isCarrying) "Throw opponent" else "PU grab opponent" }
                        .testTag("pu_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isCarrying) "THROW" else "PU",
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isCarrying) 16.sp else 24.sp,
                        color = CreamPaper
                    )
                }

                // PICK UP Button (melee weapons)
                val pickCdDesc = stringResource(R.string.cd_pickup)
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                if (state.canPickupNearby) listOf(SkySecondary, SkyDark)
                                else listOf(CarvedStoneMid, CarvedStoneDark)
                            )
                        )
                        .border(
                            width = if (state.canPickupNearby) 4.dp else 3.dp,
                            color = if (state.canPickupNearby) StarYellow else BrassTrim,
                            shape = CircleShape
                        )
                        .clickable(onClick = onPickup)
                        .semantics { contentDescription = pickCdDesc }
                        .testTag("pickup_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "PICK",
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = CreamPaper
                        )
                        Text(
                            text = "UP",
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = CreamPaper
                        )
                    }
                }

                // HIT Button (swing weapon or throw carried opponent!)
                val hitCdDesc = stringResource(R.string.cd_hit)
                val canHit = (localPlayer?.heldWeaponType != null || isCarrying) &&
                    state.swingCooldownFraction <= 0.05f
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                if (canHit) listOf(CoralPrimary, CoralDark)
                                else listOf(CarvedWoodMid.copy(alpha = 0.85f), CarvedWoodDark.copy(alpha = 0.9f))
                            )
                        )
                        .border(3.5.dp, if (canHit) StarYellow else BrassTrim, CircleShape)
                        .clickable(onClick = onHit)
                        .semantics { contentDescription = hitCdDesc }
                        .testTag("hit_button"),
                    contentAlignment = Alignment.Center
                ) {
                    if (state.swingCooldownFraction > 0.02f) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawArc(
                                color = StarYellow.copy(alpha = 0.55f),
                                startAngle = -90f,
                                sweepAngle = 360f * (1f - state.swingCooldownFraction),
                                useCenter = false,
                                style = Stroke(width = 8f, cap = StrokeCap.Round),
                                topLeft = Offset(6f, 6f),
                                size = Size(size.width - 12f, size.height - 12f)
                            )
                        }
                    }
                    Text(
                        text = if (isCarrying) "THROW" else "HIT!",
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isCarrying) 18.sp else 24.sp,
                        color = CreamPaper
                    )
                }
            }
        }
    }
}

@Composable
private fun VirtualJoystick(
    onMove: (Float, Float) -> Unit
) {
    val maxRadiusPx = 110f
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val desc = stringResource(R.string.cd_joystick)

    Box(
        modifier = Modifier
            .size(116.dp)
            .clip(CircleShape)
            .background(Brush.radialGradient(listOf(CarvedStoneMid.copy(alpha = 0.55f), CarvedStoneDark.copy(alpha = 0.78f))))
            .border(3.dp, BrassTrim.copy(alpha = 0.9f), CircleShape)
            .semantics { contentDescription = desc }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val raw = knobOffset + dragAmount
                        val dist = hypot(raw.x, raw.y)
                        val clamped = if (dist > maxRadiusPx) {
                            Offset(raw.x / dist * maxRadiusPx, raw.y / dist * maxRadiusPx)
                        } else raw
                        knobOffset = clamped
                        onMove(clamped.x / maxRadiusPx, clamped.y / maxRadiusPx)
                    }
                )
            }
            .testTag("virtual_joystick"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(knobOffset.x.roundToInt(), knobOffset.y.roundToInt()) }
                .size(52.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(CarvedWoodLight, CarvedWoodDark)))
                .border(3.dp, StarYellow, CircleShape)
        )
    }
}

@Composable
private fun MiniMapRadar(
    biome: ArenaBiome,
    arenaWidth: Float,
    arenaHeight: Float,
    pits: List<ArenaPit>,
    players: List<PlayerEntity>,
    localId: String
) {
    Box(
        modifier = Modifier
            .size(width = 86.dp, height = 54.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(biome.miniMapBgColor)
            .border(2.5.dp, BrassTrim.copy(alpha = 0.9f), RoundedCornerShape(10.dp))
            .padding(4.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val sx = size.width / arenaWidth.coerceAtLeast(1f)
            val sy = size.height / arenaHeight.coerceAtLeast(1f)
            pits.forEach { pit ->
                drawCircle(
                    color = PitAbyssDeep,
                    radius = (pit.radius * minOf(sx, sy)).coerceAtLeast(4f),
                    center = Offset(pit.x * sx, pit.y * sy)
                )
                drawCircle(
                    color = PitEmber.copy(alpha = 0.6f),
                    radius = (pit.radius * minOf(sx, sy)).coerceAtLeast(4f),
                    center = Offset(pit.x * sx, pit.y * sy),
                    style = Stroke(width = 1.2f)
                )
            }
            players.filter { !it.eliminated }.forEach { p ->
                val center = Offset(p.x * sx, p.y * sy)
                val baseR = if (p.id == localId) 5f else 3.5f
                val r = (baseR * (1f + (p.sizeScale - 1f) * 0.55f)).coerceAtMost(9.5f)
                drawCircle(ToyInk, radius = r + 1.5f, center = center)
                drawCircle(if (p.id == localId) StarYellow else p.avatarColor, radius = r, center = center)
            }
        }
    }
}

private fun DrawScope.drawCartoonPlayer(
    player: PlayerEntity,
    isLocal: Boolean,
    isLeader: Boolean,
    elapsedMs: Long,
    trappedPitRadius: Float?
) {
    val isTrappedInPit = trappedPitRadius != null
    val isStunned = elapsedMs < player.stunnedUntilMs && !isTrappedInPit
    val isInvuln = elapsedMs < player.invulnerableUntilMs && !isTrappedInPit
    val isScared = (player.scaredLevel > 0.25f || player.grabbedById != null || isTrappedInPit) && !isStunned
    val isSwinging = player.swingProgress > 0f && !isStunned && !isTrappedInPit
    val runAmt = if (isTrappedInPit) 0f else player.runSpeedFactor.coerceIn(0f, 1f)
    val blinkSkip = isInvuln && ((elapsedMs / 90L) % 2L == 0L)
    val bodyAlpha = if (isTrappedInPit) 0.78f else if (blinkSkip) 0.55f else 1f

    // Size and extra plump roundness grow with every kill — when trapped inside a pit,
    // smoothly fit inside the pit walls so even a max-sized giant clearly stays inside!
    val pitFitCap = if (trappedPitRadius != null) {
        ((trappedPitRadius * 0.62f) / PlayerEntity.RADIUS).coerceIn(0.42f, 0.72f)
    } else Float.MAX_VALUE
    val scaleFactor = if (isTrappedInPit) {
        minOf(player.sizeScale * 0.52f, pitFitCap)
    } else {
        player.sizeScale
    }
    val roundness = player.roundnessFactor
    val r = PlayerEntity.RADIUS * scaleFactor
    val baseR = PlayerEntity.RADIUS
    val stride = sin(player.bouncePhase)
    val strideCos = cos(player.bouncePhase)

    // Exaggerated cartoon hop & shiver!
    val runHop = kotlin.math.abs(stride) * (10.5f * runAmt + if (isScared) 5f else 0f) * (1f + (player.sizeScale - 1f) * 0.25f)
    val shiverX = if (isScared) sin(elapsedMs * 0.055f) * 4.5f * player.scaredLevel else 0f
    val wobbleY = if (player.grabbedById != null) sin(elapsedMs * 0.03f) * 3f else -runHop

    // Elastic squash-and-stretch + extra plump beach-ball roundness from kills!
    val squish = player.squashFactor.coerceIn(0f, 1f) * (1f - roundness * 0.28f)
    val hopStretch = if (!isStunned && runAmt > 0.1f) kotlin.math.abs(stride) * 0.18f * runAmt * (1f - roundness * 0.35f) else 0f
    val plumpX = 1f + roundness * 0.10f
    val plumpY = 1f + roundness * 0.06f
    val scaleX = (1f + squish * 0.44f - hopStretch * 0.65f + (1f - kotlin.math.abs(stride)) * 0.09f * runAmt) * scaleFactor * plumpX
    val scaleY = (1f - squish * 0.36f + hopStretch - (1f - kotlin.math.abs(stride)) * 0.06f * runAmt) * scaleFactor * plumpY

    // Lean playfully forward into run direction (or wobble back when scared!)
    val runDirX = (player.vx / 300f).coerceIn(-1f, 1f)
    val leanDeg = when {
        isStunned -> sin(elapsedMs * 0.03f) * 18f
        isScared -> runDirX * 14f + sin(elapsedMs * 0.045f) * 8f
        else -> runDirX * 16f * runAmt + sin(player.bouncePhase * 0.5f) * 4f * runAmt
    }

    // Soft ground shadow grows with player size and shrinks slightly on upward hop
    val shadowScale = (1f - runHop / (50f * scaleFactor)).coerceIn(0.68f, 1.05f)
    drawOval(
        color = ArenaFloorShadow,
        topLeft = Offset(player.x - r * 1.04f * shadowScale, player.y + r * 0.54f),
        size = Size(r * 2.08f * shadowScale, r * 0.58f * shadowScale)
    )

    // Local player bright focus ring scaled to grown body
    if (isLocal) {
        drawCircle(
            color = CreamPaper.copy(alpha = 0.80f),
            radius = r + 11f,
            center = Offset(player.x, player.y + 4f),
            style = Stroke(width = 4f)
        )
    }

    // Subtle golden aura ring around the kill leader!
    if (isLeader) {
        val pulse = 1f + sin(elapsedMs * 0.008f) * 0.06f
        drawCircle(
            color = StarYellow.copy(alpha = 0.50f),
            radius = (r + 16f) * pulse,
            center = Offset(player.x, player.y + 2f),
            style = Stroke(width = 4.5f)
        )
    }

    // Subtle throw-aim arrow when carrying a rival overhead!
    if (player.grabbedPlayerId != null) {
        val dirX = cos(player.facingAngle)
        val dirY = sin(player.facingAngle)
        val start = Offset(player.x + dirX * (r + 12f), player.y + dirY * (r + 12f))
        val end = Offset(player.x + dirX * (r + 98f), player.y + dirY * (r + 98f))
        drawLine(PitEmber.copy(alpha = 0.85f), start = start, end = end, strokeWidth = 6f, cap = StrokeCap.Round)
        val leftA = player.facingAngle + 2.5f
        val rightA = player.facingAngle - 2.5f
        drawLine(PitEmber, end, Offset(end.x + cos(leftA) * 18f, end.y + sin(leftA) * 18f), strokeWidth = 6f, cap = StrokeCap.Round)
        drawLine(PitEmber, end, Offset(end.x + cos(rightA) * 18f, end.y + sin(rightA) * 18f), strokeWidth = 6f, cap = StrokeCap.Round)
    }

    // Held melee weapon (bat, hockey stick, broom, stick) & swing swoosh
    player.heldWeaponType?.let { wpn ->
        val swingAngle = if (player.swingProgress > 0f) {
            (player.swingProgress - 0.5f) * wpn.arcRadians * 1.45f
        } else {
            0.55f + stride * 0.14f * runAmt
        }
        val armAngle = player.facingAngle + swingAngle
        val reachScale = 1f + (scaleFactor - 1f) * 0.45f
        val effectiveReach = wpn.reach * reachScale
        val reachDist = if (player.swingProgress > 0f) effectiveReach * 0.68f else r + 32f
        val wx = player.x + cos(armAngle) * reachDist
        val wy = player.y + sin(armAngle) * reachDist + wobbleY

        if (player.swingProgress > 0f) {
            val startDeg = Math.toDegrees((player.facingAngle - wpn.arcRadians * 0.65f).toDouble()).toFloat()
            val sweepDeg = Math.toDegrees((wpn.arcRadians * 1.1f).toDouble()).toFloat()
            drawArc(
                color = wpn.accentColor.copy(alpha = 0.65f * (1f - player.swingProgress)),
                startAngle = startDeg,
                sweepAngle = sweepDeg,
                useCenter = false,
                style = Stroke(width = 26f, cap = StrokeCap.Round),
                topLeft = Offset(player.x - effectiveReach, player.y - effectiveReach),
                size = Size(effectiveReach * 2f, effectiveReach * 2f)
            )
        }
        rotate(degrees = Math.toDegrees(armAngle.toDouble()).toFloat(), pivot = Offset(wx, wy)) {
            drawWeaponGraphic(wpn, Offset(wx, wy), scale = 1.05f * (1f + (scaleFactor - 1f) * 0.2f))
        }
    }

    // Round cartoon character body scaling & plumping up with every kill!
    withTransform({
        translate(left = player.x + shiverX, top = player.y + wobbleY)
        rotate(degrees = leanDeg, pivot = Offset.Zero)
        scale(scaleX = scaleX, scaleY = scaleY, pivot = Offset.Zero)
    }) {
        // Wildly pumping cartoon feet (tuck slightly rounder as body puffs up!)
        val footSwingAmp = (11f * runAmt + if (isScared) 6f else 0f)
        val leftFootX = -13f - strideCos * 5f * runAmt
        val rightFootX = 13f + strideCos * 5f * runAmt
        val leftFootY = baseR * (0.84f - roundness * 0.08f) + stride * footSwingAmp
        val rightFootY = baseR * (0.84f - roundness * 0.08f) - stride * footSwingAmp
        drawOval(ToyInk, topLeft = Offset(leftFootX - 11f, leftFootY - 7f), size = Size(22f, 15f))
        drawOval(ToyInk, topLeft = Offset(rightFootX - 11f, rightFootY - 7f), size = Size(22f, 15f))

        // Stubby cartoon arms (wave high overhead when scared, pump when running!)
        if (isScared) {
            val wave = sin(elapsedMs * 0.042f) * 14f
            drawLine(ToyInk, Offset(-baseR + 4f, -4f), Offset(-baseR - 14f, -baseR + 6f + wave), strokeWidth = 8.5f, cap = StrokeCap.Round)
            drawLine(ToyInk, Offset(baseR - 4f, -4f), Offset(baseR + 14f, -baseR + 6f - wave), strokeWidth = 8.5f, cap = StrokeCap.Round)
            drawCircle(CreamPaper, radius = 6.5f, center = Offset(-baseR - 14f, -baseR + 6f + wave))
            drawCircle(ToyInk, radius = 6.5f, center = Offset(-baseR - 14f, -baseR + 6f + wave), style = Stroke(width = 2.4f))
            drawCircle(CreamPaper, radius = 6.5f, center = Offset(baseR + 14f, -baseR + 6f - wave))
            drawCircle(ToyInk, radius = 6.5f, center = Offset(baseR + 14f, -baseR + 6f - wave), style = Stroke(width = 2.4f))
        } else {
            val armPump = stride * 12f * runAmt
            drawLine(ToyInk, Offset(-baseR + 3f, 4f), Offset(-baseR - 10f, 10f - armPump), strokeWidth = 8f, cap = StrokeCap.Round)
            drawLine(ToyInk, Offset(baseR - 3f, 4f), Offset(baseR + 10f, 10f + armPump), strokeWidth = 8f, cap = StrokeCap.Round)
        }

        // Main chunky round body
        drawCircle(player.avatarColor.copy(alpha = bodyAlpha), radius = baseR, center = Offset.Zero)
        // Soft plump belly highlight grows brighter as player gets rounder
        if (roundness > 0.05f) {
            drawOval(
                color = Color.White.copy(alpha = 0.14f + roundness * 0.14f),
                topLeft = Offset(-baseR * 0.62f, -baseR * 0.25f),
                size = Size(baseR * 1.24f, baseR * 1.05f)
            )
        }
        drawCircle(ToyInk, radius = baseR, center = Offset.Zero, style = Stroke(width = 4.6f / scaleFactor.coerceAtLeast(1f) + 0.8f))

        // Glossy cartoon dome highlight expands with plumpness
        drawOval(
            color = Color.White.copy(alpha = 0.36f + roundness * 0.14f),
            topLeft = Offset(-baseR * 0.56f, -baseR * 0.68f),
            size = Size(baseR * (0.58f + roundness * 0.18f), baseR * (0.30f + roundness * 0.08f))
        )

        // Funny expressive face tracking facingAngle
        val lookX = cos(player.facingAngle) * 7f
        val lookY = sin(player.facingAngle) * 4f
        when {
            isStunned || squish > 0.25f -> {
                drawLine(ToyInk, Offset(lookX - 16f, lookY - 9f), Offset(lookX - 6f, lookY - 3f), strokeWidth = 4.5f, cap = StrokeCap.Round)
                drawLine(ToyInk, Offset(lookX - 16f, lookY + 3f), Offset(lookX - 6f, lookY - 3f), strokeWidth = 4.5f, cap = StrokeCap.Round)
                drawLine(ToyInk, Offset(lookX + 16f, lookY - 9f), Offset(lookX + 6f, lookY - 3f), strokeWidth = 4.5f, cap = StrokeCap.Round)
                drawLine(ToyInk, Offset(lookX + 16f, lookY + 3f), Offset(lookX + 6f, lookY - 3f), strokeWidth = 4.5f, cap = StrokeCap.Round)
                drawOval(ToyInk, topLeft = Offset(lookX - 9f, lookY + 6f), size = Size(18f, 12f))
                drawOval(Color(0xFFFF6EB4), topLeft = Offset(lookX - 4f, lookY + 12f), size = Size(11f, 11f))
                drawOval(ToyInk, topLeft = Offset(lookX - 4f, lookY + 12f), size = Size(11f, 11f), style = Stroke(width = 2.2f))
            }
            isScared -> {
                val jitter = sin(elapsedMs * 0.08f) * 1.8f
                drawLine(ToyInk, Offset(lookX - 18f, lookY - 19f), Offset(lookX - 7f, lookY - 23f), strokeWidth = 3.5f, cap = StrokeCap.Round)
                drawLine(ToyInk, Offset(lookX + 18f, lookY - 19f), Offset(lookX + 7f, lookY - 23f), strokeWidth = 3.5f, cap = StrokeCap.Round)
                drawCircle(CreamPaper, radius = 11.5f, center = Offset(lookX - 11f, lookY - 5f))
                drawCircle(CreamPaper, radius = 11.5f, center = Offset(lookX + 11f, lookY - 5f))
                drawCircle(ToyInk, radius = 11.5f, center = Offset(lookX - 11f, lookY - 5f), style = Stroke(width = 2.8f))
                drawCircle(ToyInk, radius = 11.5f, center = Offset(lookX + 11f, lookY - 5f), style = Stroke(width = 2.8f))
                drawCircle(ToyInk, radius = 2.6f, center = Offset(lookX - 11f + jitter, lookY - 5f - jitter * 0.5f))
                drawCircle(ToyInk, radius = 2.6f, center = Offset(lookX + 11f + jitter, lookY - 5f + jitter * 0.5f))
                drawOval(ToyInk, topLeft = Offset(lookX - 9f, lookY + 6f), size = Size(18f, 16f))
                drawOval(Color(0xFFFF8787), topLeft = Offset(lookX - 5f, lookY + 13f), size = Size(10f, 7f))
            }
            isSwinging -> {
                drawLine(ToyInk, Offset(lookX - 18f, lookY - 17f), Offset(lookX - 5f, lookY - 12f), strokeWidth = 4f, cap = StrokeCap.Round)
                drawLine(ToyInk, Offset(lookX + 18f, lookY - 17f), Offset(lookX + 5f, lookY - 12f), strokeWidth = 4f, cap = StrokeCap.Round)
                drawCircle(CreamPaper, radius = 9f, center = Offset(lookX - 10f, lookY - 4f))
                drawCircle(CreamPaper, radius = 9f, center = Offset(lookX + 10f, lookY - 4f))
                drawCircle(ToyInk, radius = 9f, center = Offset(lookX - 10f, lookY - 4f), style = Stroke(width = 2.6f))
                drawCircle(ToyInk, radius = 9f, center = Offset(lookX + 10f, lookY - 4f), style = Stroke(width = 2.6f))
                drawCircle(ToyInk, radius = 4.4f, center = Offset(lookX * 1.25f - 10f, lookY - 4f))
                drawCircle(ToyInk, radius = 4.4f, center = Offset(lookX * 1.25f + 10f, lookY - 4f))
                drawRoundRect(
                    color = CreamPaper,
                    topLeft = Offset(lookX - 11f, lookY + 7f),
                    size = Size(22f, 10f),
                    cornerRadius = CornerRadius(5f, 5f)
                )
                drawRoundRect(
                    color = ToyInk,
                    topLeft = Offset(lookX - 11f, lookY + 7f),
                    size = Size(22f, 10f),
                    cornerRadius = CornerRadius(5f, 5f),
                    style = Stroke(width = 2.8f)
                )
                drawLine(ToyInk, Offset(lookX - 4f, lookY + 7f), Offset(lookX - 4f, lookY + 17f), strokeWidth = 2f)
                drawLine(ToyInk, Offset(lookX + 4f, lookY + 7f), Offset(lookX + 4f, lookY + 17f), strokeWidth = 2f)
            }
            else -> {
                drawCircle(CreamPaper, radius = 9.5f, center = Offset(lookX - 10f, lookY - 4f))
                drawCircle(CreamPaper, radius = 8.2f, center = Offset(lookX + 10f, lookY - 4.5f))
                drawCircle(ToyInk, radius = 9.5f, center = Offset(lookX - 10f, lookY - 4f), style = Stroke(width = 2.6f))
                drawCircle(ToyInk, radius = 8.2f, center = Offset(lookX + 10f, lookY - 4.5f), style = Stroke(width = 2.6f))
                drawCircle(ToyInk, radius = 4.2f, center = Offset(lookX * 1.25f - 10f, lookY * 1.2f - 4f))
                drawCircle(ToyInk, radius = 3.8f, center = Offset(lookX * 1.25f + 10f, lookY * 1.2f - 4.5f))
                drawCircle(Color.White, radius = 1.8f, center = Offset(lookX - 12f, lookY - 7f))
                drawCircle(Color.White, radius = 1.6f, center = Offset(lookX + 8.5f, lookY - 7f))
                // Chubbier rosy cheeks expand as roundness grows!
                val cheekR = 5.5f + roundness * 3.2f
                drawCircle(Color(0xFFFF8F8F).copy(alpha = 0.76f), radius = cheekR, center = Offset(lookX - 17f, lookY + 7f))
                drawCircle(Color(0xFFFF8F8F).copy(alpha = 0.76f), radius = cheekR, center = Offset(lookX + 17f, lookY + 7f))
                if (runAmt > 0.45f) {
                    drawArc(
                        color = ToyInk,
                        startAngle = 0f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(lookX - 10f, lookY + 4f),
                        size = Size(20f, 13f)
                    )
                    drawArc(
                        color = Color(0xFFFF8787),
                        startAngle = 20f,
                        sweepAngle = 140f,
                        useCenter = true,
                        topLeft = Offset(lookX - 6f, lookY + 9f),
                        size = Size(12f, 7f)
                    )
                } else {
                    drawArc(
                        color = ToyInk,
                        startAngle = 15f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(lookX - 9f, lookY + 3f),
                        size = Size(18f, 12f),
                        style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                    )
                }
            }
        }
    }

    // Little golden crown hovering above the roundest KO leader!
    if (isLeader) {
        val crownY = player.y - r * plumpY - 14f + sin(elapsedMs * 0.008f) * 3f
        val crownPath = Path().apply {
            moveTo(player.x - 14f, crownY + 8f)
            lineTo(player.x - 16f, crownY - 6f)
            lineTo(player.x - 6f, crownY + 1f)
            lineTo(player.x, crownY - 10f)
            lineTo(player.x + 6f, crownY + 1f)
            lineTo(player.x + 16f, crownY - 6f)
            lineTo(player.x + 14f, crownY + 8f)
            close()
        }
        drawPath(crownPath, color = StarYellow)
        drawPath(crownPath, color = ToyInk, style = Stroke(width = 2.6f))
    }

    // Animated blue cartoon sweat drops popping off head when scared!
    if (isScared) {
        val dropPhase = (elapsedMs % 480L) / 480f
        val dY = -r * 0.55f - dropPhase * 18f
        val dAlpha = (1f - dropPhase).coerceIn(0f, 1f)
        drawCircle(Color(0xFF4DABF7).copy(alpha = dAlpha), radius = 5f, center = Offset(player.x - r - 12f - dropPhase * 8f, player.y + dY))
        drawCircle(Color(0xFF4DABF7).copy(alpha = dAlpha), radius = 4.5f, center = Offset(player.x + r + 12f + dropPhase * 8f, player.y + dY + 6f))
    }

    // Orbiting spinning golden stars while dizzy from a head bonk!
    if (isStunned) {
        for (i in 0 until 3) {
            val orbitAngle = (elapsedMs * 0.009f) + (i * 2f * PI.toFloat() / 3f)
            val sx = player.x + cos(orbitAngle) * (r + 6f)
            val sy = player.y - r * plumpY - 10f + sin(orbitAngle) * 11f
            drawSpinningStar(Offset(sx, sy), 9.5f, StarYellow, elapsedMs * 0.012f + i)
        }
    }

    // Zero floating text/nameplates above characters — only clean visual life pips when active!
    if (!isTrappedInPit) {
        val hudY = player.y - r * plumpY - (if (isLeader) 34f else 26f)
        val pipSize = 8f
        val pipGap = 3.5f
        val totalBarW = PlayerEntity.MAX_LIVES * pipSize + (PlayerEntity.MAX_LIVES - 1) * pipGap
        val startX = player.x - totalBarW / 2f

        drawRoundRect(
            color = CreamPaper.copy(alpha = 0.90f),
            topLeft = Offset(startX - 6f, hudY - 4f),
            size = Size(totalBarW + 12f, pipSize + 8f),
            cornerRadius = CornerRadius(10f, 10f)
        )
        drawRoundRect(
            color = ToyInk,
            topLeft = Offset(startX - 6f, hudY - 4f),
            size = Size(totalBarW + 12f, pipSize + 8f),
            cornerRadius = CornerRadius(10f, 10f),
            style = Stroke(width = 2f)
        )
        for (lifeIdx in 0 until PlayerEntity.MAX_LIVES) {
            val filled = lifeIdx < player.lives
            val lx = startX + lifeIdx * (pipSize + pipGap)
            drawCircle(
                color = if (filled) CoralPrimary else Color(0xFFD9D0C7),
                radius = pipSize / 2f,
                center = Offset(lx + pipSize / 2f, hudY + pipSize / 2f)
            )
        }
    }
}

private fun DrawScope.drawSpinningStar(center: Offset, outerR: Float, color: Color, rotationRad: Float) {
    val path = Path()
    val innerR = outerR * 0.45f
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerR else innerR
        val angle = rotationRad + (i * PI.toFloat() / 5f)
        val px = center.x + cos(angle) * r
        val py = center.y + sin(angle) * r
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    drawPath(path, color = color)
    drawPath(path, color = ToyInk, style = Stroke(width = 2f))
}
