package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.ArenaBiome
import com.example.game.MatchResultSummary
import com.example.ui.components.ToyBadge
import com.example.ui.components.ToyButton
import com.example.ui.components.ToyCard
import com.example.ui.theme.CoralDark
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.CreamCard
import com.example.ui.theme.CreamPaper
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.GrapePop
import com.example.ui.theme.PlayerAvatarColors
import com.example.ui.theme.SkyDark
import com.example.ui.theme.SkySecondary
import com.example.ui.theme.StarYellow
import com.example.ui.theme.SunnyCloud
import com.example.ui.theme.TealPop
import com.example.ui.theme.ToyInk
import com.example.ui.theme.ToyInkSoft
import kotlin.random.Random

@Composable
fun WinnerScreen(
    result: MatchResultSummary,
    biome: ArenaBiome = ArenaBiome.MOUNTAIN_PEAK,
    onPlayAgain: () -> Unit,
    onHome: () -> Unit
) {
    BackHandler { onHome() }

    val infinite = rememberInfiniteTransition(label = "confetti")
    val fallPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "fall"
    )
    val confetti = remember {
        val rng = Random(42)
        List(38) {
            Triple(
                rng.nextFloat(),
                rng.nextFloat(),
                PlayerAvatarColors[it % PlayerAvatarColors.size]
            )
        }
    }

    val winnerColor = PlayerAvatarColors[((result.winnerColorIndex % PlayerAvatarColors.size) + PlayerAvatarColors.size) % PlayerAvatarColors.size]

    Box(modifier = Modifier.fillMaxSize()) {
        val backdropRes = biome.backdropRes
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
                            colors = listOf(androidx.compose.ui.graphics.Color(0xFF282D38), biome.backdropBaseColor, androidx.compose.ui.graphics.Color(0xFF090B0E))
                        )
                    )
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(biome.backdropBaseColor.copy(alpha = 0.56f))
        )
        // Animated confetti shower
        Canvas(modifier = Modifier.fillMaxSize()) {
            confetti.forEachIndexed { idx, (fx, fy, col) ->
                val yNorm = (fy + fallPhase + (idx % 3) * 0.1f) % 1f
                val x = fx * size.width
                val y = yNorm * size.height
                drawCircle(col.copy(alpha = 0.7f), radius = 9f, center = Offset(x, y))
            }
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 26.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(22.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // LEFT: Winner Champion Podium Card
            ToyCard(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                backgroundColor = CreamCard,
                contentPadding = PaddingValues(20.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    ToyBadge(
                        text = "5-MIN ARENA CHAMPION",
                        backgroundColor = StarYellow,
                        icon = Icons.Default.EmojiEvents
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(CircleShape)
                            .background(winnerColor)
                            .border(4.dp, ToyInk, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = result.winnerName.firstOrNull()?.uppercase() ?: "W",
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 44.sp,
                            color = CreamPaper
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "${result.winnerName} Wins!",
                        style = MaterialTheme.typography.displayMedium,
                        color = ToyInk
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Playful match awards row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        AwardChip("KOs", "${result.winnerKills} KOs", CoralPrimary)
                        AwardChip("Most Bonks", "${result.topBonkerName} (${result.topBonks})", SkySecondary)
                        AwardChip("Hot Letter", result.favoriteLetter?.toString() ?: "—", GrapePop)
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ToyButton(
                            text = "PLAY AGAIN",
                            onClick = onPlayAgain,
                            icon = Icons.Default.Replay,
                            containerColor = CoralPrimary,
                            lipColor = CoralDark,
                            fontSize = 17.sp,
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("play_again_button")
                        )
                        ToyButton(
                            text = "HOME",
                            onClick = onHome,
                            icon = Icons.Default.Home,
                            containerColor = SkySecondary,
                            lipColor = SkyDark,
                            fontSize = 16.sp,
                            modifier = Modifier
                                .weight(0.8f)
                                .testTag("winner_home_button")
                        )
                    }
                }
            }

            // RIGHT: Full Match Rankings
            ToyCard(
                modifier = Modifier
                    .weight(0.85f)
                    .fillMaxHeight(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Standings",
                        style = MaterialTheme.typography.headlineLarge,
                        color = ToyInk
                    )
                    ToyBadge(
                        text = "${result.durationSeconds}s",
                        backgroundColor = CreamPaper,
                        icon = Icons.Default.Timer
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(result.playerRankings) { idx, p ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (idx == 0) StarYellow.copy(alpha = 0.5f) else CreamPaper)
                                .border(2.dp, ToyInk, RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "#${idx + 1}",
                                fontFamily = FredokaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = ToyInk,
                                modifier = Modifier.width(34.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(p.avatarColor)
                                    .border(2.dp, ToyInk, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = p.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = ToyInk,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${p.kills} KO · ${p.bonksDealt} bonks",
                                style = MaterialTheme.typography.labelMedium,
                                color = ToyInkSoft
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AwardChip(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = ToyInkSoft)
        Spacer(modifier = Modifier.height(3.dp))
        ToyBadge(text = value, backgroundColor = color, textColor = CreamPaper)
    }
}
