package com.example.game

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.theme.AlpineAccent
import com.example.ui.theme.AlpineBackdrop
import com.example.ui.theme.AlpineDust
import com.example.ui.theme.AlpineRimInner
import com.example.ui.theme.AlpineRimOuter
import com.example.ui.theme.AlpineSlate
import com.example.ui.theme.AlpineSnow
import com.example.ui.theme.CanyonAccent
import com.example.ui.theme.CanyonBackdrop
import com.example.ui.theme.CanyonDust
import com.example.ui.theme.CanyonRimInner
import com.example.ui.theme.CanyonRimOuter
import com.example.ui.theme.CanyonSand
import com.example.ui.theme.ForestAccent
import com.example.ui.theme.ForestBackdrop
import com.example.ui.theme.ForestDust
import com.example.ui.theme.ForestLeafGold
import com.example.ui.theme.ForestMoss
import com.example.ui.theme.ForestRimInner
import com.example.ui.theme.ForestRimOuter
import com.example.ui.theme.PitBackdrop
import com.example.ui.theme.PitEmber
import com.example.ui.theme.PitStoneBase
import com.example.ui.theme.PitStoneDark
import com.example.ui.theme.PitStoneLight

enum class ArenaBiome(
    val displayName: String,
    val shortLabel: String,
    val tagline: String,
    @DrawableRes val backdropRes: Int?,
    val backdropBaseColor: Color,
    val rimOuterColor: Color,
    val rimInnerColor: Color,
    val groundBaseTint: Color,
    val accentColor: Color,
    val miniMapBgColor: Color,
    val dustColor: Color,
    val ambientParticleColor: Color,
    val hasPits: Boolean = false,
    // Plateau crop region inside each 16:9 image (normalized 0..1)
    val cropLeftFrac: Float = 0f,
    val cropTopFrac: Float = 0f,
    val cropWidthFrac: Float = 1f,
    val cropHeightFrac: Float = 1f
) {
    MOUNTAIN_PEAK(
        displayName = "Alpine Peak",
        shortLabel = "Peak",
        tagline = "Granite summit & drifting snow",
        backdropRes = R.drawable.img_arena_mountain,
        backdropBaseColor = AlpineBackdrop,
        rimOuterColor = AlpineRimOuter,
        rimInnerColor = AlpineRimInner,
        groundBaseTint = AlpineSlate,
        accentColor = AlpineAccent,
        miniMapBgColor = Color(0xCC3B5063),
        dustColor = AlpineDust,
        ambientParticleColor = AlpineSnow,
        cropLeftFrac = 0.24f,
        cropTopFrac = 0.22f,
        cropWidthFrac = 0.52f,
        cropHeightFrac = 0.56f
    ),
    DENSE_FOREST(
        displayName = "Ancient Forest",
        shortLabel = "Forest",
        tagline = "Mossy clearing & falling leaves",
        backdropRes = R.drawable.img_arena_forest,
        backdropBaseColor = ForestBackdrop,
        rimOuterColor = ForestRimOuter,
        rimInnerColor = ForestRimInner,
        groundBaseTint = ForestMoss,
        accentColor = ForestAccent,
        miniMapBgColor = Color(0xCC294228),
        dustColor = ForestDust,
        ambientParticleColor = ForestLeafGold,
        cropLeftFrac = 0.17f,
        cropTopFrac = 0.12f,
        cropWidthFrac = 0.66f,
        cropHeightFrac = 0.76f
    ),
    DESERT_CANYON(
        displayName = "Red Canyon",
        shortLabel = "Canyon",
        tagline = "Sandstone mesa & desert wind",
        backdropRes = R.drawable.img_arena_canyon,
        backdropBaseColor = CanyonBackdrop,
        rimOuterColor = CanyonRimOuter,
        rimInnerColor = CanyonRimInner,
        groundBaseTint = CanyonSand,
        accentColor = CanyonAccent,
        miniMapBgColor = Color(0xCC6B3A26),
        dustColor = CanyonDust,
        ambientParticleColor = CanyonDust,
        cropLeftFrac = 0.24f,
        cropTopFrac = 0.34f,
        cropWidthFrac = 0.52f,
        cropHeightFrac = 0.52f
    ),
    ABYSS_PITS(
        displayName = "Deep Pit Ruins",
        shortLabel = "Pits",
        tagline = "Bats, brooms, deep chasms & throws",
        backdropRes = null,
        backdropBaseColor = PitBackdrop,
        rimOuterColor = PitStoneDark,
        rimInnerColor = PitStoneLight,
        groundBaseTint = PitStoneBase,
        accentColor = PitEmber,
        miniMapBgColor = Color(0xDD2E323A),
        dustColor = Color(0xFFB3B7BF),
        ambientParticleColor = PitEmber,
        hasPits = true
    );

    companion object {
        fun fromRaw(raw: String?): ArenaBiome {
            return entries.firstOrNull { it.name == raw } ?: MOUNTAIN_PEAK
        }
    }
}
