package com.example.ui.screens

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.game.ArenaBiome
import com.example.game.ArenaPit
import com.example.ui.theme.AlpineSnow
import com.example.ui.theme.CanyonDust
import com.example.ui.theme.CarvedStoneBevel
import com.example.ui.theme.ForestLeafGold
import com.example.ui.theme.ForestLeafGreen
import com.example.ui.theme.PitAbyssDeep
import com.example.ui.theme.PitAbyssRim
import com.example.ui.theme.PitEmber
import com.example.ui.theme.PitStoneBase
import com.example.ui.theme.PitStoneDark
import com.example.ui.theme.PitStoneLight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Renders photorealistic textured arena terrain slabs, sculpted natural perimeter rims,
 * edge foliage/boulders/snowdrifts, and live animated ambient atmosphere per [ArenaBiome].
 */
fun DrawScope.drawRealisticArenaFloor(
    biome: ArenaBiome,
    terrainBitmap: ImageBitmap?,
    width: Float,
    height: Float,
    elapsedMs: Long
) {
    val cornerR = 46f
    val rimWidth = 34f

    // 1. Deep scenic cliff / canopy drop-shadow beneath the playable plateau
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.45f),
        topLeft = Offset(-rimWidth + 14f, -rimWidth + 24f),
        size = Size(width + rimWidth * 2f, height + rimWidth * 2f),
        cornerRadius = CornerRadius(cornerR + 22f, cornerR + 22f)
    )

    // 2. Sculpted outer natural rim (granite ridge, forest boulder/canopy wall, or sandstone ledge)
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(biome.rimInnerColor, biome.rimOuterColor),
            startY = -rimWidth,
            endY = height + rimWidth
        ),
        topLeft = Offset(-rimWidth, -rimWidth),
        size = Size(width + rimWidth * 2f, height + rimWidth * 2f),
        cornerRadius = CornerRadius(cornerR + 18f, cornerR + 18f)
    )
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.55f),
        topLeft = Offset(-rimWidth, -rimWidth),
        size = Size(width + rimWidth * 2f, height + rimWidth * 2f),
        cornerRadius = CornerRadius(cornerR + 18f, cornerR + 18f),
        style = Stroke(width = 6f)
    )

    // 3. Textured top-down terrain clipped strictly to the arena plateau
    val arenaPath = Path().apply {
        addRoundRect(
            androidx.compose.ui.geometry.RoundRect(
                left = 0f,
                top = 0f,
                right = width,
                bottom = height,
                radiusX = cornerR,
                radiusY = cornerR
            )
        )
    }

    clipPath(arenaPath) {
        if (terrainBitmap != null) {
            val srcX = (terrainBitmap.width * biome.cropLeftFrac).roundToInt().coerceIn(0, terrainBitmap.width - 1)
            val srcY = (terrainBitmap.height * biome.cropTopFrac).roundToInt().coerceIn(0, terrainBitmap.height - 1)
            val srcW = (terrainBitmap.width * biome.cropWidthFrac).roundToInt().coerceIn(1, terrainBitmap.width - srcX)
            val srcH = (terrainBitmap.height * biome.cropHeightFrac).roundToInt().coerceIn(1, terrainBitmap.height - srcY)
            drawImage(
                image = terrainBitmap,
                srcOffset = IntOffset(srcX, srcY),
                srcSize = IntSize(srcW, srcH),
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(width.roundToInt(), height.roundToInt()),
                filterQuality = FilterQuality.Medium
            )
        } else if (biome == ArenaBiome.ABYSS_PITS) {
            drawCarvedRuinsFlagstones(width, height)
        } else {
            // Safe gradient fallback for headless unit tests
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(biome.groundBaseTint, biome.rimOuterColor),
                    center = Offset(width / 2f, height / 2f),
                    radius = maxOf(width, height) * 0.72f
                ),
                topLeft = Offset.Zero,
                size = Size(width, height)
            )
        }

        // Subtle atmospheric lighting wash for crisp gameplay readability of bright letters & avatars
        when (biome) {
            ArenaBiome.MOUNTAIN_PEAK -> {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0x28EBF6FF),
                            Color(0x141F3042),
                            Color(0x241B2938)
                        ),
                        start = Offset.Zero,
                        end = Offset(width, height)
                    ),
                    size = Size(width, height)
                )
            }
            ArenaBiome.DENSE_FOREST -> {
                // Soft dappled sunlight patches swaying gently through the canopy
                val swayX = sin(elapsedMs * 0.0005f) * 26f
                val swayY = cos(elapsedMs * 0.0004f) * 18f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x36FFF0B5), Color.Transparent),
                        center = Offset(width * 0.34f + swayX, height * 0.38f + swayY),
                        radius = width * 0.28f
                    ),
                    radius = width * 0.28f,
                    center = Offset(width * 0.34f + swayX, height * 0.38f + swayY)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x2CFFE69E), Color.Transparent),
                        center = Offset(width * 0.70f - swayX * 0.7f, height * 0.62f - swayY),
                        radius = width * 0.25f
                    ),
                    radius = width * 0.25f,
                    center = Offset(width * 0.70f - swayX * 0.7f, height * 0.62f - swayY)
                )
            }
            ArenaBiome.DESERT_CANYON -> {
                // Golden-hour warm sunlight gradient sweeping across the sandstone mesa
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0x26FFE0A3),
                            Color(0x0A000000),
                            Color(0x325E2618)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(width, height)
                    ),
                    size = Size(width, height)
                )
            }
            ArenaBiome.ABYSS_PITS -> {
                // Moody flickering warm torch pools near the four stone corners
                val flicker = 0.85f + sin(elapsedMs * 0.011f) * 0.12f
                val torchSpots = listOf(
                    Offset(width * 0.08f, height * 0.10f),
                    Offset(width * 0.92f, height * 0.10f),
                    Offset(width * 0.08f, height * 0.90f),
                    Offset(width * 0.92f, height * 0.90f)
                )
                torchSpots.forEach { spot ->
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(PitEmber.copy(alpha = 0.28f * flicker), Color.Transparent),
                            center = spot,
                            radius = 230f * flicker
                        ),
                        radius = 230f * flicker,
                        center = spot
                    )
                }
            }
        }

        // Subtle weathered center ring carved into terrain for natural spatial orientation
        val ringColor = when (biome) {
            ArenaBiome.MOUNTAIN_PEAK -> Color(0x4DEAF6FF)
            ArenaBiome.DENSE_FOREST -> Color(0x40E2F0C8)
            ArenaBiome.DESERT_CANYON -> Color(0x44FFF0D4)
            ArenaBiome.ABYSS_PITS -> Color(0x55D9A74A)
        }
        drawCircle(
            color = ringColor,
            radius = minOf(width, height) * 0.16f,
            center = Offset(width / 2f, height / 2f),
            style = Stroke(width = 6f)
        )
        drawCircle(
            color = Color.Black.copy(alpha = 0.20f),
            radius = minOf(width, height) * 0.16f + 5f,
            center = Offset(width / 2f, height / 2f),
            style = Stroke(width = 3f)
        )

        // Subtle inner edge ambient occlusion vignette framing the playable ground
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.28f),
            topLeft = Offset(3f, 3f),
            size = Size(width - 6f, height - 6f),
            cornerRadius = CornerRadius(cornerR - 2f, cornerR - 2f),
            style = Stroke(width = 18f)
        )
    }

    // Crisp dark rim contour separating ground from cliff/canopy border
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.62f),
        topLeft = Offset.Zero,
        size = Size(width, height),
        cornerRadius = CornerRadius(cornerR, cornerR),
        style = Stroke(width = 5f)
    )

    // 4. Sculpted natural edge props (boulders, snowdrifts, pine canopy clusters, sagebrush)
    drawEdgeProps(biome, width, height, elapsedMs)
}

private fun DrawScope.drawEdgeProps(
    biome: ArenaBiome,
    width: Float,
    height: Float,
    elapsedMs: Long
) {
    val rng = Random(404 + biome.ordinal * 97)
    val perimeterPositions = mutableListOf<Offset>()
    val step = 135f
    var x = 60f
    while (x <= width - 60f) {
        perimeterPositions += Offset(x, -16f)
        perimeterPositions += Offset(x, height + 16f)
        x += step
    }
    var y = 60f
    while (y <= height - 60f) {
        perimeterPositions += Offset(-16f, y)
        perimeterPositions += Offset(width + 16f, y)
        y += step
    }

    perimeterPositions.forEachIndexed { idx, base ->
        val jx = (rng.nextFloat() - 0.5f) * 28f
        val jy = (rng.nextFloat() - 0.5f) * 22f
        val pos = Offset(base.x + jx, base.y + jy)
        val r = 22f + rng.nextFloat() * 16f
        when (biome) {
            ArenaBiome.MOUNTAIN_PEAK -> {
                // Craggy snow-dusted granite boulders
                drawOval(
                    color = Color.Black.copy(alpha = 0.35f),
                    topLeft = Offset(pos.x - r, pos.y - r * 0.65f + 6f),
                    size = Size(r * 2f, r * 1.45f)
                )
                drawOval(
                    color = Color(0xFF536373),
                    topLeft = Offset(pos.x - r, pos.y - r * 0.72f),
                    size = Size(r * 2f, r * 1.44f)
                )
                // Snow cap highlight
                drawOval(
                    color = AlpineSnow.copy(alpha = 0.88f),
                    topLeft = Offset(pos.x - r * 0.78f, pos.y - r * 0.72f),
                    size = Size(r * 1.35f, r * 0.74f)
                )
                drawOval(
                    color = Color(0xFF263340),
                    topLeft = Offset(pos.x - r, pos.y - r * 0.72f),
                    size = Size(r * 2f, r * 1.44f),
                    style = Stroke(width = 2.5f)
                )
            }
            ArenaBiome.DENSE_FOREST -> {
                // Layered pine & oak tree canopy boughs swaying gently in breeze
                val sway = sin(elapsedMs * 0.0014f + idx * 0.8f) * 3f
                val p = Offset(pos.x + sway, pos.y)
                drawCircle(Color.Black.copy(alpha = 0.32f), radius = r * 1.15f, center = Offset(p.x + 5f, p.y + 7f))
                val deepGreen = if (idx % 2 == 0) Color(0xFF1F4228) else Color(0xFF2B542E)
                val litGreen = if (idx % 3 == 0) Color(0xFF5C9140) else Color(0xFF3E783A)
                drawCircle(deepGreen, radius = r * 1.12f, center = p)
                drawCircle(litGreen, radius = r * 0.76f, center = Offset(p.x - r * 0.2f, p.y - r * 0.22f))
                drawCircle(Color(0xFF7CB056).copy(alpha = 0.65f), radius = r * 0.36f, center = Offset(p.x - r * 0.32f, p.y - r * 0.35f))
            }
            ArenaBiome.DESERT_CANYON -> {
                // Layered sandstone outcrop rocks & occasional desert sagebrush
                drawOval(
                    color = Color(0xFF3E1911).copy(alpha = 0.45f),
                    topLeft = Offset(pos.x - r * 1.05f, pos.y - r * 0.55f + 7f),
                    size = Size(r * 2.1f, r * 1.3f)
                )
                drawOval(
                    color = Color(0xFF9E4B2E),
                    topLeft = Offset(pos.x - r, pos.y - r * 0.65f),
                    size = Size(r * 2f, r * 1.3f)
                )
                drawOval(
                    color = Color(0xFFE2945B),
                    topLeft = Offset(pos.x - r * 0.75f, pos.y - r * 0.62f),
                    size = Size(r * 1.35f, r * 0.68f)
                )
                if (idx % 3 == 0) {
                    drawCircle(Color(0xFF6B7847), radius = r * 0.42f, center = Offset(pos.x + r * 0.6f, pos.y + 4f))
                    drawCircle(Color(0xFF8B9962), radius = r * 0.26f, center = Offset(pos.x + r * 0.55f, pos.y))
                }
            }
            ArenaBiome.ABYSS_PITS -> {
                // Carved ruin battlements & glowing iron braziers around the perimeter
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.5f),
                    topLeft = Offset(pos.x - r * 0.85f + 4f, pos.y - r * 0.65f + 6f),
                    size = Size(r * 1.7f, r * 1.3f),
                    cornerRadius = CornerRadius(8f, 8f)
                )
                drawRoundRect(
                    color = PitStoneBase,
                    topLeft = Offset(pos.x - r * 0.85f, pos.y - r * 0.65f),
                    size = Size(r * 1.7f, r * 1.3f),
                    cornerRadius = CornerRadius(8f, 8f)
                )
                drawRoundRect(
                    color = CarvedStoneBevel.copy(alpha = 0.55f),
                    topLeft = Offset(pos.x - r * 0.72f, pos.y - r * 0.54f),
                    size = Size(r * 1.44f, r * 0.4f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawRoundRect(
                    color = Color(0xFF1C1E24),
                    topLeft = Offset(pos.x - r * 0.85f, pos.y - r * 0.65f),
                    size = Size(r * 1.7f, r * 1.3f),
                    cornerRadius = CornerRadius(8f, 8f),
                    style = Stroke(width = 3f)
                )
                if (idx % 4 == 0) {
                    val pulse = 0.85f + sin(elapsedMs * 0.015f + idx) * 0.2f
                    drawCircle(Color(0xFF23252B), radius = 12f, center = pos)
                    drawCircle(PitEmber.copy(alpha = 0.9f), radius = 7.5f * pulse, center = pos)
                    drawCircle(Color(0xFFFFE066), radius = 4f * pulse, center = pos)
                }
            }
        }
    }
}

private fun DrawScope.drawCarvedRuinsFlagstones(width: Float, height: Float) {
    drawRect(color = PitStoneDark, topLeft = Offset.Zero, size = Size(width, height))
    val rng = Random(919)
    val tileW = 92f
    val tileH = 74f
    var row = 0
    var y = 0f
    while (y < height) {
        val offsetX = if (row % 2 == 0) 0f else -tileW * 0.5f
        var x = offsetX
        while (x < width) {
            val shade = rng.nextFloat()
            val baseColor = when {
                shade < 0.25f -> PitStoneLight.copy(alpha = 0.82f)
                shade < 0.65f -> PitStoneBase
                else -> Color(0xFF474C55)
            }
            val pad = 4f
            val tw = tileW - pad * 2f
            val th = tileH - pad * 2f
            // Flagstone slab
            drawRoundRect(
                color = baseColor,
                topLeft = Offset(x + pad, y + pad),
                size = Size(tw, th),
                cornerRadius = CornerRadius(8f, 8f)
            )
            // Top-left carved bevel highlight
            drawLine(
                color = CarvedStoneBevel.copy(alpha = 0.30f),
                start = Offset(x + pad + 6f, y + pad + 3f),
                end = Offset(x + pad + tw - 8f, y + pad + 3f),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
            // Bottom-right carved shadow
            drawLine(
                color = Color.Black.copy(alpha = 0.34f),
                start = Offset(x + pad + 6f, y + pad + th - 3f),
                end = Offset(x + pad + tw - 6f, y + pad + th - 3f),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
            // Occasional weathered crack or moss tuft
            if (rng.nextFloat() < 0.22f) {
                val cx = x + pad + tw * (0.25f + rng.nextFloat() * 0.5f)
                val cy = y + pad + th * (0.25f + rng.nextFloat() * 0.5f)
                drawLine(
                    color = Color.Black.copy(alpha = 0.32f),
                    start = Offset(cx - 10f, cy - 6f),
                    end = Offset(cx + 8f, cy + 9f),
                    strokeWidth = 2f
                )
            }
            if (rng.nextFloat() < 0.14f) {
                drawCircle(
                    color = Color(0xFF3E5938).copy(alpha = 0.5f),
                    radius = 5f + rng.nextFloat() * 4f,
                    center = Offset(x + pad + 6f, y + pad + 6f)
                )
            }
            x += tileW
        }
        y += tileH
        row++
    }
}

/**
 * Renders deep chiseled stone abyss pits with layered depth walls, void darkness,
 * subtle swirling mist rings, and hazard rim accents.
 */
fun DrawScope.drawArenaPits(pits: List<ArenaPit>, elapsedMs: Long) {
    val t = elapsedMs / 1000f
    pits.forEachIndexed { idx, pit ->
        val c = Offset(pit.x, pit.y)
        val r = pit.radius

        // Raised carved hazard warning curb encircling the pit
        drawCircle(color = Color.Black.copy(alpha = 0.55f), radius = r + 15f, center = Offset(c.x, c.y + 4f))
        drawCircle(color = PitAbyssRim, radius = r + 13f, center = c)
        drawCircle(
            color = PitEmber.copy(alpha = 0.38f + 0.18f * sin(t * 2.4f + idx)),
            radius = r + 11f,
            center = c,
            style = Stroke(width = 3.5f)
        )

        // Carved stone segmented lip notches around rim
        for (s in 0 until 12) {
            val a = s * (2f * PI.toFloat() / 12f)
            drawLine(
                color = Color.Black.copy(alpha = 0.45f),
                start = Offset(c.x + cos(a) * r, c.y + sin(a) * r),
                end = Offset(c.x + cos(a) * (r + 13f), c.y + sin(a) * (r + 13f)),
                strokeWidth = 3f
            )
        }

        // Deep descending chasm wall layers creating convincing vertigo depth
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(PitAbyssDeep, Color(0xFF141820), Color(0xFF282D36)),
                center = Offset(c.x, c.y + r * 0.16f),
                radius = r * 1.05f
            ),
            radius = r,
            center = c
        )
        drawCircle(
            color = Color(0xFF1F232B),
            radius = r * 0.84f,
            center = Offset(c.x, c.y + 6f),
            style = Stroke(width = 8f)
        )
        drawCircle(
            color = PitAbyssDeep,
            radius = r * 0.66f,
            center = Offset(c.x, c.y + 12f)
        )

        // Subtle swirling abyssal mist curling upward from the void
        val swirlAngle = (t * 0.8f + idx * 1.3f)
        drawArc(
            color = Color(0x368A9BB5),
            startAngle = Math.toDegrees(swirlAngle.toDouble()).toFloat(),
            sweepAngle = 82f,
            useCenter = false,
            topLeft = Offset(c.x - r * 0.56f, c.y - r * 0.42f),
            size = Size(r * 1.12f, r * 0.9f),
            style = Stroke(width = 5f, cap = StrokeCap.Round)
        )
        drawArc(
            color = Color(0x28A7B8D1),
            startAngle = Math.toDegrees((-swirlAngle * 1.3f + 2f).toDouble()).toFloat(),
            sweepAngle = 64f,
            useCenter = false,
            topLeft = Offset(c.x - r * 0.36f, c.y - r * 0.24f),
            size = Size(r * 0.72f, r * 0.58f),
            style = Stroke(width = 4f, cap = StrokeCap.Round)
        )

        // Crisp dark inner cliff edge outline
        drawCircle(color = Color.Black.copy(alpha = 0.8f), radius = r, center = c, style = Stroke(width = 4f))
    }
}

/**
 * Renders live drifting atmospheric particles (snow flurries, falling forest leaves/pollen,
 * desert dust motes & wind streaks) across the arena world space.
 */
fun DrawScope.drawAmbientAtmosphere(
    biome: ArenaBiome,
    width: Float,
    height: Float,
    elapsedMs: Long
) {
    val t = elapsedMs / 1000f
    when (biome) {
        ArenaBiome.MOUNTAIN_PEAK -> {
            // Drifting alpine snow flurries & crisp wind wisps
            for (i in 0 until 32) {
                val seed = i * 37.3f
                val speed = 58f + (i % 5) * 18f
                val px = ((seed * 41f + t * speed) % (width + 160f)) - 80f
                val py = ((seed * 29f + t * (28f + (i % 4) * 9f) + sin(t * 2f + i) * 18f) % (height + 120f)) - 60f
                val rad = 2.6f + (i % 4) * 1.2f
                drawCircle(
                    color = AlpineSnow.copy(alpha = 0.48f + (i % 3) * 0.14f),
                    radius = rad,
                    center = Offset(px, py)
                )
            }
            for (w in 0 until 4) {
                val wy = height * (0.18f + w * 0.22f) + sin(t * 0.8f + w) * 24f
                val wx = ((t * (140f + w * 28f) + w * 320f) % (width + 420f)) - 210f
                drawLine(
                    color = AlpineSnow.copy(alpha = 0.22f),
                    start = Offset(wx, wy),
                    end = Offset(wx + 120f, wy - 14f),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )
            }
        }
        ArenaBiome.DENSE_FOREST -> {
            // Tumbling golden & emerald leaves + floating woodland pollen motes
            for (i in 0 until 20) {
                val seed = i * 51.7f
                val px = ((seed * 33f + t * (22f + (i % 4) * 7f) + sin(t * 1.6f + i) * 22f) % (width + 140f)) - 70f
                val py = ((seed * 27f + t * (26f + (i % 3) * 8f)) % (height + 120f)) - 60f
                val leafColor = if (i % 2 == 0) ForestLeafGold else ForestLeafGreen
                val spinDeg = (t * (45f + (i % 5) * 14f) + i * 25f) % 360f
                rotate(degrees = spinDeg, pivot = Offset(px, py)) {
                    drawOval(
                        color = leafColor.copy(alpha = 0.72f),
                        topLeft = Offset(px - 7f, py - 3.5f),
                        size = Size(14f, 7f)
                    )
                }
            }
            for (p in 0 until 14) {
                val seed = p * 73.1f
                val px = (seed * 19f + sin(t * 0.7f + p) * 35f) % width
                val py = (seed * 23f + cos(t * 0.55f + p) * 28f) % height
                val alpha = (0.28f + 0.28f * sin(t * 2.2f + p)).coerceIn(0.1f, 0.65f)
                drawCircle(
                    color = Color(0xFFFFEBA8).copy(alpha = alpha),
                    radius = 3.2f,
                    center = Offset((px + width) % width, (py + height) % height)
                )
            }
        }
        ArenaBiome.DESERT_CANYON -> {
            // Warm swirling desert dust motes & sweeping golden wind ribbons
            for (i in 0 until 26) {
                val seed = i * 43.9f
                val px = ((seed * 39f + t * (72f + (i % 5) * 15f)) % (width + 160f)) - 80f
                val py = ((seed * 25f + sin(t * 1.4f + i) * 26f) % height + height) % height
                drawCircle(
                    color = CanyonDust.copy(alpha = 0.34f + (i % 3) * 0.12f),
                    radius = 2.8f + (i % 3) * 1.4f,
                    center = Offset(px, py)
                )
            }
            for (w in 0 until 4) {
                val wy = height * (0.20f + w * 0.20f) + cos(t * 0.9f + w) * 20f
                val wx = ((t * (165f + w * 30f) + w * 280f) % (width + 440f)) - 220f
                drawLine(
                    color = Color(0x45FFD9A6),
                    start = Offset(wx, wy),
                    end = Offset(wx + 150f, wy + sin(t + w) * 10f),
                    strokeWidth = 3.5f,
                    cap = StrokeCap.Round
                )
            }
        }
        ArenaBiome.ABYSS_PITS -> {
            // Rising warm torch embers & cool drifting abyss mist motes
            for (i in 0 until 24) {
                val seed = i * 47.1f
                val rise = (t * (38f + (i % 4) * 14f) + seed * 15f) % (height + 80f)
                val px = (seed * 37f + sin(t * 1.8f + i) * 28f + width) % width
                val py = height + 40f - rise
                val ember = i % 3 != 0
                drawCircle(
                    color = if (ember) PitEmber.copy(alpha = 0.58f) else Color(0x44A8B8CE),
                    radius = if (ember) 2.5f + (i % 3) * 1.2f else 5.5f + (i % 3) * 2f,
                    center = Offset(px, py)
                )
            }
        }
    }
}

/**
 * Draws crisp high-contrast player name text with dark stroke halo so names read
 * cleanly over bright alpine snow, dark forest moss, and warm terracotta sandstone.
 */
fun DrawScope.drawReadableNamePlate(
    name: String,
    centerX: Float,
    baselineY: Float,
    fillPaint: android.graphics.Paint,
    strokePaint: android.graphics.Paint
) {
    val prevStrokeW = strokePaint.strokeWidth
    val prevStrokeSize = strokePaint.textSize
    val prevFillSize = fillPaint.textSize
    val prevFillColor = fillPaint.color
    val prevStrokeColor = strokePaint.color

    strokePaint.textSize = 21f
    strokePaint.strokeWidth = 6f
    strokePaint.color = Color(0xEE18141E).toArgbSafe()
    fillPaint.textSize = 21f
    fillPaint.color = Color(0xFFFFFDF7).toArgbSafe()

    drawContext.canvas.nativeCanvas.drawText(name, centerX, baselineY, strokePaint)
    drawContext.canvas.nativeCanvas.drawText(name, centerX, baselineY, fillPaint)

    strokePaint.strokeWidth = prevStrokeW
    strokePaint.textSize = prevStrokeSize
    strokePaint.color = prevStrokeColor
    fillPaint.textSize = prevFillSize
    fillPaint.color = prevFillColor
}

private fun Color.toArgbSafe(): Int = android.graphics.Color.argb(
    (alpha * 255f).roundToInt().coerceIn(0, 255),
    (red * 255f).roundToInt().coerceIn(0, 255),
    (green * 255f).roundToInt().coerceIn(0, 255),
    (blue * 255f).roundToInt().coerceIn(0, 255)
)
