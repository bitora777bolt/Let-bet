package com.example.game

import androidx.compose.ui.graphics.Color

enum class MeleeWeaponType(
    val displayName: String,
    val reach: Float,
    val knockbackForce: Float,
    val swingCooldownMs: Long,
    val arcRadians: Float,
    val primaryColor: Color,
    val accentColor: Color,
    val comicWords: List<String>,
    val audioBaseHz: Float
) {
    BASEBALL_BAT(
        displayName = "Bat",
        reach = 116f,
        knockbackForce = 780f,
        swingCooldownMs = 580L,
        arcRadians = 1.65f,
        primaryColor = Color(0xFFC78D52),
        accentColor = Color(0xFF242428),
        comicWords = emptyList(),
        audioBaseHz = 210f
    ),
    HOCKEY_STICK(
        displayName = "Hockey Stick",
        reach = 132f,
        knockbackForce = 680f,
        swingCooldownMs = 450L,
        arcRadians = 2.05f,
        primaryColor = Color(0xFFD9B27A),
        accentColor = Color(0xFFD63B3B),
        comicWords = emptyList(),
        audioBaseHz = 360f
    ),
    GOLF_STICK(
        displayName = "Golf Stick",
        reach = 138f,
        knockbackForce = 860f,
        swingCooldownMs = 540L,
        arcRadians = 1.85f,
        primaryColor = Color(0xFFB8C4CF),
        accentColor = Color(0xFF2B6CB0),
        comicWords = emptyList(),
        audioBaseHz = 490f
    ),
    BROOM(
        displayName = "Broom",
        reach = 128f,
        knockbackForce = 720f,
        swingCooldownMs = 500L,
        arcRadians = 2.30f,
        primaryColor = Color(0xFF9E6A39),
        accentColor = Color(0xFFE8C15A),
        comicWords = emptyList(),
        audioBaseHz = 290f
    ),
    POLE(
        displayName = "Pole",
        reach = 156f,
        knockbackForce = 760f,
        swingCooldownMs = 480L,
        arcRadians = 2.15f,
        primaryColor = Color(0xFF6B533D),
        accentColor = Color(0xFF4A5568),
        comicWords = emptyList(),
        audioBaseHz = 260f
    ),
    STICK(
        displayName = "Stick",
        reach = 104f,
        knockbackForce = 560f,
        swingCooldownMs = 300L,
        arcRadians = 1.50f,
        primaryColor = Color(0xFF7A4E2A),
        accentColor = Color(0xFF567D3E),
        comicWords = emptyList(),
        audioBaseHz = 440f
    );

    companion object {
        fun random(): MeleeWeaponType = entries.random()
    }
}

data class GroundWeapon(
    val id: String,
    val type: MeleeWeaponType,
    val x: Float,
    val y: Float,
    val rotationDeg: Float = 0f,
    val heldByUid: String? = null,
    val spawnedAtMs: Long = 0L
)

data class ArenaPit(
    val id: String,
    val x: Float,
    val y: Float,
    val radius: Float
) {
    companion object {
        /**
         * Generates four massive deep chasms that dominate the scaled-up arena
         * while leaving playable carved stone bridges along the edges and center cross.
         */
        fun generateFor(arena: ArenaDimensions, biome: ArenaBiome): List<ArenaPit> {
            if (!biome.hasPits) return emptyList()
            val w = arena.width
            val h = arena.height
            val baseR = minOf(w, h) * 0.195f
            return listOf(
                ArenaPit("pit_tl", w * 0.26f, h * 0.27f, baseR),
                ArenaPit("pit_tr", w * 0.74f, h * 0.27f, baseR),
                ArenaPit("pit_bl", w * 0.26f, h * 0.73f, baseR),
                ArenaPit("pit_br", w * 0.74f, h * 0.73f, baseR)
            )
        }
    }
}
