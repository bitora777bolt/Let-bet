package com.example.ui.screens

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.game.GroundWeapon
import com.example.game.MeleeWeaponType
import com.example.ui.theme.ArenaFloorShadow
import com.example.ui.theme.StarYellow
import com.example.ui.theme.ToyInk
import kotlin.math.sin

/**
 * Draws unheld melee weapons lying on the arena ground with a subtle pickup glow when close.
 * Strictly zero text labels or letters on weapons.
 */
fun DrawScope.drawGroundWeapon(
    weapon: GroundWeapon,
    elapsedMs: Long,
    isNearLocal: Boolean
) {
    val gentleFloat = sin(elapsedMs * 0.0045f + weapon.x * 0.02f) * 2.5f

    if (isNearLocal) {
        val pulse = 1f + sin(elapsedMs * 0.012f) * 0.08f
        drawOval(
            color = StarYellow.copy(alpha = 0.45f),
            topLeft = Offset(weapon.x - 46f * pulse, weapon.y - 18f * pulse),
            size = Size(92f * pulse, 36f * pulse)
        )
        drawOval(
            color = ToyInk.copy(alpha = 0.72f),
            topLeft = Offset(weapon.x - 46f * pulse, weapon.y - 18f * pulse),
            size = Size(92f * pulse, 36f * pulse),
            style = Stroke(width = 3f)
        )
    }

    // Ground contact shadow
    drawOval(
        color = ArenaFloorShadow,
        topLeft = Offset(weapon.x - 34f, weapon.y + 8f),
        size = Size(68f, 16f)
    )

    rotate(degrees = weapon.rotationDeg, pivot = Offset(weapon.x, weapon.y + gentleFloat)) {
        drawWeaponGraphic(weapon.type, Offset(weapon.x, weapon.y + gentleFloat), scale = 1.05f)
    }
}

/**
 * Draws a stylized melee weapon centered around [center] pointing rightward (+X).
 * Supports baseball bat, hockey stick, golf stick, broom, pole, and gnarled stick.
 */
fun DrawScope.drawWeaponGraphic(
    type: MeleeWeaponType,
    center: Offset,
    scale: Float = 1f
) {
    val s = scale
    when (type) {
        MeleeWeaponType.BASEBALL_BAT -> {
            val batPath = Path().apply {
                moveTo(center.x - 32f * s, center.y - 4f * s)
                lineTo(center.x + 28f * s, center.y - 10.5f * s)
                quadraticTo(center.x + 39f * s, center.y, center.x + 28f * s, center.y + 10.5f * s)
                lineTo(center.x - 32f * s, center.y + 4f * s)
                close()
            }
            drawPath(batPath, color = Color(0xFFC78D52))
            drawLine(
                color = Color(0xFFEAC28B).copy(alpha = 0.8f),
                start = Offset(center.x - 6f * s, center.y - 3f * s),
                end = Offset(center.x + 26f * s, center.y - 5.5f * s),
                strokeWidth = 3.5f * s,
                cap = StrokeCap.Round
            )
            drawRoundRect(
                color = Color(0xFF242428),
                topLeft = Offset(center.x - 33f * s, center.y - 5f * s),
                size = Size(22f * s, 10f * s),
                cornerRadius = CornerRadius(3f * s, 3f * s)
            )
            drawCircle(Color(0xFF242428), radius = 6.2f * s, center = Offset(center.x - 34f * s, center.y))
            drawPath(batPath, color = ToyInk, style = Stroke(width = 3f * s))
            drawLine(
                color = Color(0xFFD63B3B),
                start = Offset(center.x - 9f * s, center.y - 6f * s),
                end = Offset(center.x - 9f * s, center.y + 6f * s),
                strokeWidth = 3.2f * s
            )
        }

        MeleeWeaponType.HOCKEY_STICK -> {
            drawLine(
                color = ToyInk,
                start = Offset(center.x - 36f * s, center.y),
                end = Offset(center.x + 20f * s, center.y),
                strokeWidth = 11f * s,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFD9B27A),
                start = Offset(center.x - 35f * s, center.y),
                end = Offset(center.x + 20f * s, center.y),
                strokeWidth = 6.2f * s,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFD63B3B),
                start = Offset(center.x - 35f * s, center.y),
                end = Offset(center.x - 18f * s, center.y),
                strokeWidth = 7.2f * s,
                cap = StrokeCap.Round
            )
            val bladePath = Path().apply {
                moveTo(center.x + 17f * s, center.y - 4f * s)
                lineTo(center.x + 36f * s, center.y - 22f * s)
                quadraticTo(center.x + 42f * s, center.y - 24f * s, center.x + 41f * s, center.y - 16f * s)
                lineTo(center.x + 24f * s, center.y + 5f * s)
                close()
            }
            drawPath(bladePath, color = Color(0xFF282A30))
            drawPath(bladePath, color = ToyInk, style = Stroke(width = 2.8f * s))
            drawLine(
                color = Color(0xFFF5F3EE),
                start = Offset(center.x + 26f * s, center.y - 9f * s),
                end = Offset(center.x + 33f * s, center.y - 3f * s),
                strokeWidth = 3f * s
            )
        }

        MeleeWeaponType.GOLF_STICK -> {
            // Sleek chrome shaft
            drawLine(
                color = ToyInk,
                start = Offset(center.x - 38f * s, center.y),
                end = Offset(center.x + 28f * s, center.y),
                strokeWidth = 8.5f * s,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFC8D4E0),
                start = Offset(center.x - 37f * s, center.y),
                end = Offset(center.x + 28f * s, center.y),
                strokeWidth = 4.2f * s,
                cap = StrokeCap.Round
            )
            // Blue rubber golf grip
            drawLine(
                color = Color(0xFF2B6CB0),
                start = Offset(center.x - 38f * s, center.y),
                end = Offset(center.x - 16f * s, center.y),
                strokeWidth = 7.2f * s,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFF1A202C),
                start = Offset(center.x - 29f * s, center.y - 3.5f * s),
                end = Offset(center.x - 29f * s, center.y + 3.5f * s),
                strokeWidth = 2f * s
            )
            // Angled polished iron club head
            val clubHead = Path().apply {
                moveTo(center.x + 24f * s, center.y - 3f * s)
                lineTo(center.x + 36f * s, center.y - 18f * s)
                quadraticTo(center.x + 44f * s, center.y - 16f * s, center.x + 40f * s, center.y - 5f * s)
                lineTo(center.x + 29f * s, center.y + 5f * s)
                close()
            }
            drawPath(clubHead, color = Color(0xFFA0AEC0))
            drawLine(
                color = Color(0xFFE2E8F0),
                start = Offset(center.x + 29f * s, center.y - 5f * s),
                end = Offset(center.x + 38f * s, center.y - 13f * s),
                strokeWidth = 2.6f * s,
                cap = StrokeCap.Round
            )
            drawPath(clubHead, color = ToyInk, style = Stroke(width = 2.6f * s))
        }

        MeleeWeaponType.BROOM -> {
            drawLine(
                color = ToyInk,
                start = Offset(center.x - 38f * s, center.y),
                end = Offset(center.x + 16f * s, center.y),
                strokeWidth = 10f * s,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFF9E6A39),
                start = Offset(center.x - 37f * s, center.y),
                end = Offset(center.x + 15f * s, center.y),
                strokeWidth = 5.5f * s,
                cap = StrokeCap.Round
            )
            val bristlePath = Path().apply {
                moveTo(center.x + 12f * s, center.y - 5.5f * s)
                lineTo(center.x + 38f * s, center.y - 17f * s)
                lineTo(center.x + 41f * s, center.y + 17f * s)
                lineTo(center.x + 12f * s, center.y + 5.5f * s)
                close()
            }
            drawPath(bristlePath, color = Color(0xFFE8C15A))
            for (k in -2..2) {
                drawLine(
                    color = Color(0xFFB38626),
                    start = Offset(center.x + 15f * s, center.y + k * 2f * s),
                    end = Offset(center.x + 38f * s, center.y + k * 6f * s),
                    strokeWidth = 1.8f * s
                )
            }
            drawPath(bristlePath, color = ToyInk, style = Stroke(width = 2.8f * s))
            drawRoundRect(
                color = Color(0xFFD63B3B),
                topLeft = Offset(center.x + 10f * s, center.y - 7.5f * s),
                size = Size(8f * s, 15f * s),
                cornerRadius = CornerRadius(3f * s, 3f * s)
            )
            drawRoundRect(
                color = ToyInk,
                topLeft = Offset(center.x + 10f * s, center.y - 7.5f * s),
                size = Size(8f * s, 15f * s),
                cornerRadius = CornerRadius(3f * s, 3f * s),
                style = Stroke(width = 2f * s)
            )
        }

        MeleeWeaponType.POLE -> {
            // Extra-long reinforced bo-staff pole with iron end-caps & grip wraps
            drawLine(
                color = ToyInk,
                start = Offset(center.x - 48f * s, center.y),
                end = Offset(center.x + 48f * s, center.y),
                strokeWidth = 12f * s,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFF7D5C3E),
                start = Offset(center.x - 46f * s, center.y),
                end = Offset(center.x + 46f * s, center.y),
                strokeWidth = 7f * s,
                cap = StrokeCap.Round
            )
            // Wood sheen
            drawLine(
                color = Color(0xFFB8926A).copy(alpha = 0.72f),
                start = Offset(center.x - 38f * s, center.y - 1.5f * s),
                end = Offset(center.x + 38f * s, center.y - 1.5f * s),
                strokeWidth = 2.2f * s,
                cap = StrokeCap.Round
            )
            // Iron end caps
            drawRoundRect(
                color = Color(0xFF4A5568),
                topLeft = Offset(center.x - 50f * s, center.y - 6.5f * s),
                size = Size(12f * s, 13f * s),
                cornerRadius = CornerRadius(3f * s, 3f * s)
            )
            drawRoundRect(
                color = Color(0xFF4A5568),
                topLeft = Offset(center.x + 38f * s, center.y - 6.5f * s),
                size = Size(12f * s, 13f * s),
                cornerRadius = CornerRadius(3f * s, 3f * s)
            )
            drawRoundRect(
                color = ToyInk,
                topLeft = Offset(center.x - 50f * s, center.y - 6.5f * s),
                size = Size(12f * s, 13f * s),
                cornerRadius = CornerRadius(3f * s, 3f * s),
                style = Stroke(width = 2.2f * s)
            )
            drawRoundRect(
                color = ToyInk,
                topLeft = Offset(center.x + 38f * s, center.y - 6.5f * s),
                size = Size(12f * s, 13f * s),
                cornerRadius = CornerRadius(3f * s, 3f * s),
                style = Stroke(width = 2.2f * s)
            )
            // Center leather grip bands
            for (gx in listOf(-10f, 0f, 10f)) {
                drawLine(
                    color = Color(0xFF2D231E),
                    start = Offset(center.x + gx * s, center.y - 5.5f * s),
                    end = Offset(center.x + gx * s, center.y + 5.5f * s),
                    strokeWidth = 3.2f * s
                )
            }
        }

        MeleeWeaponType.STICK -> {
            val branchPath = Path().apply {
                moveTo(center.x - 32f * s, center.y + 4f * s)
                lineTo(center.x - 10f * s, center.y - 2f * s)
                lineTo(center.x + 12f * s, center.y + 3f * s)
                lineTo(center.x + 34f * s, center.y - 5f * s)
            }
            drawPath(branchPath, color = ToyInk, style = Stroke(width = 11f * s, cap = StrokeCap.Round))
            drawPath(branchPath, color = Color(0xFF7A4E2A), style = Stroke(width = 6.2f * s, cap = StrokeCap.Round))
            drawLine(
                color = ToyInk,
                start = Offset(center.x + 10f * s, center.y + 2f * s),
                end = Offset(center.x + 22f * s, center.y - 14f * s),
                strokeWidth = 6.5f * s,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFF7A4E2A),
                start = Offset(center.x + 10f * s, center.y + 2f * s),
                end = Offset(center.x + 22f * s, center.y - 14f * s),
                strokeWidth = 3.5f * s,
                cap = StrokeCap.Round
            )
            drawOval(
                color = Color(0xFF56A84E),
                topLeft = Offset(center.x + 18f * s, center.y - 22f * s),
                size = Size(13f * s, 8f * s)
            )
            drawOval(
                color = ToyInk,
                topLeft = Offset(center.x + 18f * s, center.y - 22f * s),
                size = Size(13f * s, 8f * s),
                style = Stroke(width = 1.8f * s)
            )
        }
    }
}
