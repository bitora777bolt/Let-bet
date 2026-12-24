package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.ArenaBiome
import com.example.game.PlayerEntity
import com.example.ui.LetterSmashUiState
import com.example.ui.components.EnvironmentSelectorRow
import com.example.ui.components.ToyBadge
import com.example.ui.components.ToyButton
import com.example.ui.components.ToyCard
import com.example.ui.theme.ArenaMint
import com.example.ui.theme.CoralDark
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.CreamCard
import com.example.ui.theme.CreamPaper
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.PlayerAvatarColors
import com.example.ui.theme.SkyDark
import com.example.ui.theme.SkySecondary
import com.example.ui.theme.StarYellow
import com.example.ui.theme.SunnyCloud
import com.example.ui.theme.ToyInk
import com.example.ui.theme.ToyInkSoft

@Composable
fun LobbyScreen(
    state: LetterSmashUiState,
    onColorSelect: (Int) -> Unit,
    onBiomeSelect: (ArenaBiome) -> Unit,
    onToggleBotFill: (Boolean) -> Unit,
    onStartMatch: () -> Unit,
    onLeaveLobby: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    BackHandler { onLeaveLobby() }

    val seats = List(PlayerEntity.MAX_PLAYERS) { idx ->
        state.lobbyPlayers.getOrNull(idx)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val backdropRes = state.selectedBiome.backdropRes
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
                            colors = listOf(androidx.compose.ui.graphics.Color(0xFF282D38), state.selectedBiome.backdropBaseColor, androidx.compose.ui.graphics.Color(0xFF090B0E))
                        )
                    )
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(state.selectedBiome.backdropBaseColor.copy(alpha = 0.65f))
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // LEFT: Room Code & Host Controls
            ToyCard(
                modifier = Modifier
                    .width(290.dp)
                    .fillMaxHeight(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onLeaveLobby,
                        modifier = Modifier.testTag("lobby_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_leave),
                            tint = ToyInk
                        )
                    }
                    Text(
                        text = "Party Lobby",
                        style = MaterialTheme.typography.headlineMedium,
                        color = ToyInk
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "SHARE ROOM CODE",
                    style = MaterialTheme.typography.labelMedium,
                    color = ToyInkSoft
                )
                Spacer(modifier = Modifier.height(4.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(StarYellow)
                        .border(3.dp, ToyInk, RoundedCornerShape(18.dp))
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = state.roomCode.ifBlank { "------" },
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 36.sp,
                        letterSpacing = 4.sp,
                        color = ToyInk,
                        modifier = Modifier.testTag("lobby_room_code")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ToyButton(
                        text = "COPY",
                        onClick = {
                            val clip = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clip.setPrimaryClip(ClipData.newPlainText("Room Code", state.roomCode))
                            onShowToast("Copied code ${state.roomCode}!")
                        },
                        icon = Icons.Default.ContentCopy,
                        containerColor = CreamPaper,
                        lipColor = ToyInk,
                        contentColor = ToyInk,
                        fontSize = 13.sp,
                        minHeight = 44.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("copy_code_button")
                    )
                    ToyButton(
                        text = "SHARE",
                        onClick = {
                            val shareText = "Come smash giant letters with me in Letter Smash! Room code: ${state.roomCode}\nLink: lettersmash://join/${state.roomCode}"
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(intent, "Invite friends"))
                        },
                        icon = Icons.Default.Share,
                        containerColor = SkySecondary,
                        lipColor = SkyDark,
                        fontSize = 13.sp,
                        minHeight = 44.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_room_button")
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Your Character Color",
                    style = MaterialTheme.typography.labelMedium,
                    color = ToyInkSoft
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    PlayerAvatarColors.take(7).forEachIndexed { idx, color ->
                        val selected = state.avatarColorIndex == idx
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(if (selected) 28.dp else 22.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(if (selected) 3.dp else 1.5.dp, ToyInk, CircleShape)
                                .clickable { onColorSelect(idx) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = if (state.isHost) "Choose Environment" else "Environment: ${state.selectedBiome.displayName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = ToyInkSoft
                )
                Spacer(modifier = Modifier.height(5.dp))
                EnvironmentSelectorRow(
                    selectedBiome = state.selectedBiome,
                    onSelect = onBiomeSelect,
                    enabled = state.isHost,
                    cardHeight = 52.dp,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.weight(1f))

                if (state.isHost) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Fill with Bots", style = MaterialTheme.typography.titleMedium, color = ToyInk)
                            Text("Auto-adds cartoon rivals", style = MaterialTheme.typography.labelSmall, color = ToyInkSoft)
                        }
                        Switch(
                            checked = state.botFillEnabled,
                            onCheckedChange = onToggleBotFill,
                            colors = SwitchDefaults.colors(checkedThumbColor = CreamPaper, checkedTrackColor = ArenaMint),
                            modifier = Modifier.testTag("bot_fill_switch")
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    ToyButton(
                        text = "START SMASH!",
                        onClick = onStartMatch,
                        icon = Icons.Default.PlayArrow,
                        containerColor = CoralPrimary,
                        lipColor = CoralDark,
                        fontSize = 18.sp,
                        enabled = !state.isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("start_match_button")
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(SunnyCloud)
                            .border(2.dp, ToyInk, RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Waiting for host to start…",
                            style = MaterialTheme.typography.titleMedium,
                            color = ToyInk
                        )
                    }
                }
            }

            // RIGHT: 16-Seat Dynamic Roster Grid
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Players (${state.lobbyPlayers.size}/16)",
                        style = MaterialTheme.typography.headlineLarge,
                        color = CreamPaper
                    )
                    ToyBadge(
                        text = "${state.selectedBiome.shortLabel} · ${state.arenaSize.label} (${state.arenaSize.width.toInt()}×${state.arenaSize.height.toInt()})",
                        backgroundColor = state.selectedBiome.accentColor,
                        textColor = CreamPaper
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 118.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(seats.indices.toList()) { idx ->
                        val p = seats[idx]
                        if (p != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(CreamCard)
                                    .border(2.5.dp, ToyInk, RoundedCornerShape(18.dp))
                                    .padding(10.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(p.avatarColor)
                                            .border(2.5.dp, ToyInk, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = p.name.firstOrNull()?.uppercase() ?: "?",
                                            fontFamily = FredokaFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 20.sp,
                                            color = CreamPaper
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        if (p.isHost) {
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = "Host",
                                                tint = StarYellow,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                        }
                                        Text(
                                            text = p.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = ToyInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = when {
                                            p.isHost -> "Host"
                                            p.isBot -> "Bot"
                                            p.id == state.localPlayerId -> "You"
                                            else -> "Ready"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ToyInkSoft
                                    )
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .height(94.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(CreamPaper.copy(alpha = 0.55f))
                                    .border(2.dp, ToyInk.copy(alpha = 0.22f), RoundedCornerShape(18.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Seat ${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ToyInkSoft.copy(alpha = 0.55f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
