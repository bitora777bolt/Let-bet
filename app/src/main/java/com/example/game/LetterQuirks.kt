package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.QuirkBouncerColor
import com.example.ui.theme.QuirkHeavyColor
import com.example.ui.theme.QuirkSpinnerColor
import com.example.ui.theme.QuirkZippyColor

enum class LetterQuirkType(
    val displayLabel: String,
    val badgeColor: Color,
    val speedMultiplier: Float,
    val swingReach: Float,
    val swingArcRadians: Float,
    val swingCooldownMs: Long,
    val knockbackForce: Float,
    val bounceMultiplier: Float,
    val blockSizeScale: Float,
    val audioBaseHz: Float,
    val comicWords: List<String>
) {
    HEAVY_CHONK(
        displayLabel = "Heavy",
        badgeColor = QuirkHeavyColor,
        speedMultiplier = 0.87f,
        swingReach = 104f,
        swingArcRadians = 1.95f,
        swingCooldownMs = 640L,
        knockbackForce = 680f,
        bounceMultiplier = 1.1f,
        blockSizeScale = 1.24f,
        audioBaseHz = 140f,
        comicWords = listOf("WHAM!", "THUNK!", "KLONK!", "KA-BONK!")
    ),
    ZIPPY_STICK(
        displayLabel = "Zippy",
        badgeColor = QuirkZippyColor,
        speedMultiplier = 1.16f,
        swingReach = 86f,
        swingArcRadians = 1.35f,
        swingCooldownMs = 310L,
        knockbackForce = 420f,
        bounceMultiplier = 1.0f,
        blockSizeScale = 0.94f,
        audioBaseHz = 440f,
        comicWords = listOf("BOP!", "SNAP!", "ZING!", "TINK!")
    ),
    SUPER_BOUNCER(
        displayLabel = "Bouncy",
        badgeColor = QuirkBouncerColor,
        speedMultiplier = 1.02f,
        swingReach = 92f,
        swingArcRadians = 1.75f,
        swingCooldownMs = 460L,
        knockbackForce = 610f,
        bounceMultiplier = 1.85f,
        blockSizeScale = 1.1f,
        audioBaseHz = 270f,
        comicWords = listOf("BOING!", "SPROING!", "DOING!", "BLOOP!")
    ),
    WILD_SPINNER(
        displayLabel = "Spinner",
        badgeColor = QuirkSpinnerColor,
        speedMultiplier = 1.0f,
        swingReach = 96f,
        swingArcRadians = 2.45f,
        swingCooldownMs = 490L,
        knockbackForce = 510f,
        bounceMultiplier = 1.25f,
        blockSizeScale = 1.05f,
        audioBaseHz = 330f,
        comicWords = listOf("BONK!", "POW!", "WHOOSH!", "DOINK!")
    )
}

object LetterCatalog {
    val alphabet: List<Char> = ('A'..'Z').toList()

    private val heavyLetters = setOf('W', 'M', 'B', 'G', 'H', 'Q')
    private val zippyLetters = setOf('I', 'J', 'L', 'T', 'F', 'P')
    private val bouncyLetters = setOf('O', 'C', 'D', 'S', 'U')

    fun quirkFor(letter: Char): LetterQuirkType {
        return when (letter.uppercaseChar()) {
            in heavyLetters -> LetterQuirkType.HEAVY_CHONK
            in zippyLetters -> LetterQuirkType.ZIPPY_STICK
            in bouncyLetters -> LetterQuirkType.SUPER_BOUNCER
            else -> LetterQuirkType.WILD_SPINNER
        }
    }

    fun quirkForName(raw: String?): LetterQuirkType {
        return LetterQuirkType.entries.firstOrNull { it.name == raw } ?: LetterQuirkType.WILD_SPINNER
    }

    fun randomLetter(): Char = alphabet.random()

    fun randomComicWord(letter: Char): String = quirkFor(letter).comicWords.random()

    // Toy block vibrant colors indexed cleanly for ground letters
    val blockColors = listOf(
        Color(0xFFFF5C5C), // Coral Red
        Color(0xFF3B9EFF), // Sky Blue
        Color(0xFFFFD43B), // Star Yellow
        Color(0xFF8E5CFF), // Grape Pop
        Color(0xFFFF922B), // Tangerine
        Color(0xFF20C997), // Mint Teal
        Color(0xFFFF6EB4), // Bubblegum
        Color(0xFF51CF66)  // Grassy Lime
    )

    fun colorForIndex(index: Int): Color {
        return blockColors[((index % blockColors.size) + blockColors.size) % blockColors.size]
    }
}
