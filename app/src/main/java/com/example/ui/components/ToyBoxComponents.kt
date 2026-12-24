package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.ArenaBiome
import com.example.game.LetterQuirkType
import com.example.ui.theme.BrassTrim
import com.example.ui.theme.CarvedStoneBevel
import com.example.ui.theme.CarvedStoneDark
import com.example.ui.theme.CarvedStoneLight
import com.example.ui.theme.CarvedStoneMid
import com.example.ui.theme.CarvedWoodDark
import com.example.ui.theme.CarvedWoodGrain
import com.example.ui.theme.CarvedWoodLight
import com.example.ui.theme.CarvedWoodMid
import com.example.ui.theme.CoralDark
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.CreamCard
import com.example.ui.theme.CreamPaper
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.GrapePop
import com.example.ui.theme.IronRivet
import com.example.ui.theme.PitAbyssDeep
import com.example.ui.theme.PitEmber
import com.example.ui.theme.PitStoneDark
import com.example.ui.theme.PitStoneLight
import com.example.ui.theme.SkySecondary
import com.example.ui.theme.StarYellow
import com.example.ui.theme.TangerinePop
import com.example.ui.theme.TealPop
import com.example.ui.theme.ToyInk
import kotlin.math.sin

/**
 * Stylized carved stone slab card with beveled sunlit top edge, chiseled grain speckles,
 * subtle fracture lines, and corner iron rivets.
 */
@Composable
fun ToyCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = CreamCard,
    lipColor: Color = CarvedStoneDark,
    cornerRadius: Dp = 22.dp,
    borderWidth: Dp = 3.dp,
    lipHeight: Dp = 6.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(modifier = modifier) {
        // Carved stone deep underside shadow lip
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = lipHeight)
                .clip(shape)
                .background(lipColor)
                .border(2.dp, IronRivet, shape)
        )
        Column(
            modifier = Modifier
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            backgroundColor.copy(alpha = 0.96f),
                            lerpColor(backgroundColor, CarvedStoneBevel, 0.24f)
                        )
                    )
                )
                .drawBehind {
                    drawCarvedStoneOverlay(cornerRadius.toPx())
                }
                .border(borderWidth, CarvedWoodDark, shape)
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Tactile carved wood/stone button with visible grain lines, beveled rim highlight,
 * corner pegs, and springy press depression.
 */
@Composable
fun ToyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = CoralPrimary,
    lipColor: Color = CoralDark,
    contentColor: Color = CreamPaper,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    fontSize: TextUnit = 16.sp,
    cornerRadius: Dp = 18.dp,
    minHeight: Dp = 50.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressOffset by animateDpAsState(
        targetValue = if (pressed && enabled) 3.5.dp else 0.dp,
        animationSpec = spring(stiffness = 650f),
        label = "carvedBtnOffset"
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.97f else 1f,
        animationSpec = spring(stiffness = 700f),
        label = "carvedBtnScale"
    )
    val shape = RoundedCornerShape(cornerRadius)
    val topFace = if (enabled) lerpColor(containerColor, Color.White, 0.14f) else containerColor.copy(alpha = 0.42f)
    val botFace = if (enabled) lerpColor(containerColor, CarvedWoodDark, 0.24f) else containerColor.copy(alpha = 0.36f)
    val activeLip = if (enabled) lerpColor(lipColor, CarvedWoodDark, 0.40f) else CarvedStoneDark.copy(alpha = 0.35f)
    val borderCol = if (enabled) CarvedWoodDark else IronRivet.copy(alpha = 0.35f)

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = minHeight + 5.dp)
            .scale(scale)
            .padding(bottom = 5.dp),
        propagateMinConstraints = true
    ) {
        // Thick carved timber/stone lower lip
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = 5.dp)
                .clip(shape)
                .background(activeLip)
                .border(2.5.dp, borderCol, shape)
        )
        Row(
            modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = minHeight)
                .offset(y = pressOffset)
                .clip(shape)
                .background(Brush.verticalGradient(listOf(topFace, botFace)))
                .drawBehind {
                    drawCarvedWoodGrainOverlay(cornerRadius.toPx(), enabled)
                }
                .border(2.5.dp, borderCol, shape)
                .clickable(
                    enabled = enabled,
                    role = Role.Button,
                    interactionSource = interactionSource,
                    indication = ripple(color = CreamPaper.copy(alpha = 0.35f)),
                    onClick = onClick
                )
                .padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Chiseled stone/wood plaque badge with metallic rim accent.
 */
@Composable
fun ToyBadge(
    text: String,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    textColor: Color = ToyInk,
    icon: ImageVector? = null
) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        lerpColor(backgroundColor, Color.White, 0.14f),
                        lerpColor(backgroundColor, CarvedStoneDark, 0.18f)
                    )
                )
            )
            .border(2.dp, CarvedWoodDark, shape)
            .drawBehind {
                // Carved top chisel highlight
                drawLine(
                    color = Color.White.copy(alpha = 0.32f),
                    start = Offset(6f, 2.5f),
                    end = Offset(size.width - 6f, 2.5f),
                    strokeWidth = 2.2f,
                    cap = StrokeCap.Round
                )
            }
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Small carved wooden key token.
 */
@Composable
fun ToyKeycap(
    label: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(7.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(CarvedWoodLight, CarvedWoodMid)
                )
            )
            .border(1.8.dp, CarvedWoodDark, shape)
            .padding(horizontal = 7.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = FredokaFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = CreamPaper
        )
    }
}

@Composable
fun ToyTitleBanner(modifier: Modifier = Modifier) {
    val word1 = listOf(
        'L' to CoralPrimary,
        'E' to StarYellow,
        'T' to SkySecondary,
        'T' to GrapePop,
        'E' to TangerinePop,
        'R' to TealPop
    )
    val word2 = listOf(
        'S' to StarYellow,
        'M' to CoralPrimary,
        'A' to SkySecondary,
        'S' to TealPop,
        'H' to GrapePop
    )
    val tilts = listOf(-6f, 4f, -3f, 5f, -5f, 3f)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            word1.forEachIndexed { idx, (ch, col) ->
                TitleBlockLetter(
                    ch = ch,
                    color = col,
                    rotation = tilts[idx % tilts.size],
                    size = 46.dp,
                    fontSize = 28.sp
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(start = 18.dp)
        ) {
            word2.forEachIndexed { idx, (ch, col) ->
                TitleBlockLetter(
                    ch = ch,
                    color = col,
                    rotation = -tilts[(idx + 2) % tilts.size],
                    size = 54.dp,
                    fontSize = 34.sp
                )
            }
        }
    }
}

@Composable
private fun TitleBlockLetter(
    ch: Char,
    color: Color,
    rotation: Float,
    size: Dp,
    fontSize: TextUnit
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .size(size)
            .rotate(rotation)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = 4.dp)
                .clip(shape)
                .background(CarvedWoodDark)
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            lerpColor(color, CarvedWoodLight, 0.22f),
                            lerpColor(color, CarvedWoodDark, 0.25f)
                        )
                    )
                )
                .drawBehind {
                    drawLine(
                        color = Color.White.copy(alpha = 0.28f),
                        start = Offset(4f, 4f),
                        end = Offset(this.size.width - 4f, 4f),
                        strokeWidth = 2.5f
                    )
                }
                .border(3.dp, CarvedWoodDark, shape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = ch.toString(),
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize,
                color = if (color == StarYellow) ToyInk else CreamPaper
            )
        }
    }
}

@Composable
fun QuirkLegendRow(modifier: Modifier = Modifier) {
    val samples = listOf(
        Triple("W", "Heavy", LetterQuirkType.HEAVY_CHONK.badgeColor),
        Triple("I", "Zippy", LetterQuirkType.ZIPPY_STICK.badgeColor),
        Triple("O", "Bouncy", LetterQuirkType.SUPER_BOUNCER.badgeColor),
        Triple("X", "Spin", LetterQuirkType.WILD_SPINNER.badgeColor)
    )
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        samples.forEach { (letter, label, color) ->
            ToyBadge(
                text = "$letter · $label",
                backgroundColor = color,
                textColor = if (color == StarYellow) ToyInk else CreamPaper
            )
        }
    }
}

@Composable
fun EnvironmentSelectorRow(
    selectedBiome: ArenaBiome,
    onSelect: (ArenaBiome) -> Unit,
    enabled: Boolean = true,
    cardHeight: Dp = 66.dp,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ArenaBiome.entries.forEach { biome ->
            val selected = biome == selectedBiome
            val shape = RoundedCornerShape(12.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(cardHeight)
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(shape)
                    .border(
                        width = if (selected) 3.dp else 2.dp,
                        color = if (selected) BrassTrim else CarvedWoodDark,
                        shape = shape
                    )
                    .clickable(enabled = enabled, role = Role.RadioButton) { onSelect(biome) }
                    .testTag("biome_card_${biome.name}")
            ) {
                val resId = biome.backdropRes
                if (resId != null) {
                    Image(
                        painter = painterResource(id = resId),
                        contentDescription = biome.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    // Stylized carved stone abyss preview thumbnail for Deep Pit Ruins
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(PitStoneLight, PitStoneDark, PitAbyssDeep)
                                )
                            )
                            .drawBehind {
                                val r = minOf(this.size.width, this.size.height) * 0.23f
                                drawCircle(PitAbyssDeep, radius = r, center = Offset(this.size.width * 0.30f, this.size.height * 0.42f))
                                drawCircle(PitStoneLight, radius = r, center = Offset(this.size.width * 0.30f, this.size.height * 0.42f), style = Stroke(width = 2.5f))
                                drawCircle(PitAbyssDeep, radius = r * 0.9f, center = Offset(this.size.width * 0.72f, this.size.height * 0.45f))
                                drawCircle(PitStoneLight, radius = r * 0.9f, center = Offset(this.size.width * 0.72f, this.size.height * 0.45f), style = Stroke(width = 2.5f))
                                drawCircle(PitEmber.copy(alpha = 0.7f), radius = 4f, center = Offset(this.size.width * 0.50f, this.size.height * 0.24f))
                            }
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.08f),
                                    Color.Black.copy(alpha = if (selected) 0.54f else 0.72f)
                                )
                            )
                        )
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Selected",
                        tint = StarYellow,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(16.dp)
                    )
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = biome.shortLabel,
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = if (selected) StarYellow else CreamPaper,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawCarvedStoneOverlay(cornerPx: Float) {
    // Inner top sunlit bevel ridge
    drawRoundRect(
        color = Color.White.copy(alpha = 0.28f),
        topLeft = Offset(3f, 3f),
        size = Size(size.width - 6f, size.height - 6f),
        cornerRadius = CornerRadius((cornerPx - 3f).coerceAtLeast(4f)),
        style = Stroke(width = 2.5f)
    )
    // Subtle carved masonry seam lines
    val rowStep = 72f
    var y = rowStep
    while (y < size.height - 16f) {
        drawLine(
            color = CarvedStoneDark.copy(alpha = 0.14f),
            start = Offset(10f, y),
            end = Offset(size.width - 10f, y),
            strokeWidth = 1.6f
        )
        y += rowStep
    }
    // Delicate chiseled crack accents on top-right & bottom-left
    val crack = Path().apply {
        moveTo(size.width - 36f, 0f)
        lineTo(size.width - 28f, 14f)
        lineTo(size.width - 18f, 19f)
    }
    drawPath(crack, color = CarvedStoneDark.copy(alpha = 0.20f), style = Stroke(width = 1.6f, cap = StrokeCap.Round))

    // Weathered corner stone/iron rivets
    val inset = 13f
    listOf(
        Offset(inset, inset),
        Offset(size.width - inset, inset),
        Offset(inset, size.height - inset),
        Offset(size.width - inset, size.height - inset)
    ).forEach { pt ->
        drawCircle(IronRivet.copy(alpha = 0.72f), radius = 3.8f, center = pt)
        drawCircle(BrassTrim.copy(alpha = 0.55f), radius = 1.6f, center = Offset(pt.x - 0.8f, pt.y - 0.8f))
    }
}

private fun DrawScope.drawCarvedWoodGrainOverlay(cornerPx: Float, enabled: Boolean) {
    val alpha = if (enabled) 0.18f else 0.08f
    // Flowing organic carved wood grain waves
    var y = 10f
    while (y < size.height - 8f) {
        val wave = Path().apply {
            moveTo(6f, y)
            val seg = 38f
            var x = 6f
            while (x < size.width - 6f) {
                val dy = sin((x + y * 2f) * 0.045f) * 2.4f
                lineTo((x + seg).coerceAtMost(size.width - 6f), y + dy)
                x += seg
            }
        }
        drawPath(wave, color = CarvedWoodGrain.copy(alpha = alpha), style = Stroke(width = 1.5f))
        y += 14f
    }
    // Crisp top chisel highlight lip
    drawLine(
        color = Color.White.copy(alpha = if (enabled) 0.34f else 0.12f),
        start = Offset(cornerPx * 0.6f, 3.5f),
        end = Offset(size.width - cornerPx * 0.6f, 3.5f),
        strokeWidth = 2.6f,
        cap = StrokeCap.Round
    )
    // Brass nail dots on left and right edges when wide enough
    if (size.width > 120f) {
        val cy = size.height / 2f
        drawCircle(IronRivet.copy(alpha = 0.5f), radius = 2.8f, center = Offset(10f, cy))
        drawCircle(IronRivet.copy(alpha = 0.5f), radius = 2.8f, center = Offset(size.width - 10f, cy))
    }
}

private fun lerpColor(a: Color, b: Color, t: Float): Color {
    val f = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * f,
        green = a.green + (b.green - a.green) * f,
        blue = a.blue + (b.blue - a.blue) * f,
        alpha = a.alpha + (b.alpha - a.alpha) * f
    )
}
