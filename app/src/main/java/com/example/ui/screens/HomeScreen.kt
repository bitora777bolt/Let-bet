package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.onGoogleSignInClicked
import com.example.data.signOutGoogle
import com.example.game.ArenaBiome
import com.example.game.ArenaDimensions
import com.example.ui.LetterSmashUiState
import com.example.ui.components.EnvironmentSelectorRow
import com.example.ui.components.QuirkLegendRow
import com.example.ui.components.ToyBadge
import com.example.ui.components.ToyButton
import com.example.ui.components.ToyCard
import com.example.ui.components.ToyKeycap
import com.example.ui.components.ToyTitleBanner
import com.example.ui.theme.CoralDark
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.CreamPaper
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.GrapeDark
import com.example.ui.theme.GrapePop
import com.example.ui.theme.PlayerAvatarColors
import com.example.ui.theme.SkyDark
import com.example.ui.theme.SkySecondary
import com.example.ui.theme.StarYellow
import com.example.ui.theme.ToyInk
import com.example.ui.theme.ToyInkSoft

@Composable
fun HomeScreen(
    state: LetterSmashUiState,
    onNameChange: (String) -> Unit,
    onColorSelect: (Int) -> Unit,
    onBiomeSelect: (ArenaBiome) -> Unit,
    onOfflineCountChange: (Int) -> Unit,
    onJoinCodeChange: (String) -> Unit,
    onPlayOffline: () -> Unit,
    onCreateRoom: () -> Unit,
    onJoinRoom: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleHelp: (Boolean) -> Unit,
    onDismissSignInPrompt: () -> Unit,
    onAuthSuccessToast: (String) -> Unit,
    onAuthError: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    Box(modifier = Modifier.fillMaxSize()) {
        // Active Realistic Environment Scenic Backdrop (or procedural carved-stone abyss for Deep Pit Ruins)
        val backdropRes = state.selectedBiome.backdropRes
        if (backdropRes != null) {
            Image(
                painter = painterResource(id = backdropRes),
                contentDescription = stringResource(R.string.cd_hero_banner),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF282D38), state.selectedBiome.backdropBaseColor, Color(0xFF090B0E))
                        )
                    )
            )
        }
        // Rich atmospheric gradient scrim keeping foreground UI super crisp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            state.selectedBiome.backdropBaseColor.copy(alpha = 0.72f),
                            state.selectedBiome.backdropBaseColor.copy(alpha = 0.42f),
                            state.selectedBiome.backdropBaseColor.copy(alpha = 0.68f)
                        )
                    )
                )
        )

        // Adaptive Content (side-by-side on landscape tablets/phones, stacked on portrait)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            val isWide = maxWidth >= 600.dp
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // LEFT HERO COLUMN
                    Column(
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.Center
                    ) {
                // Top quick utility strip
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ToyBadge(
                        text = "2–16 PLAYERS",
                        backgroundColor = StarYellow,
                        icon = Icons.Default.Group
                    )
                    ToyBadge(
                        text = "5 MIN · 3s REVIVE",
                        backgroundColor = CreamPaper
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                ToyTitleBanner()
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Grab bats, hockey sticks, golf sticks, brooms & poles, then lift rivals and throw them into massive pits!",
                    style = MaterialTheme.typography.titleMedium,
                    color = CreamPaper,
                    modifier = Modifier.padding(end = 16.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Keyboard & Touch Quick Hints
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ToyKeycap("WASD")
                    Text("Move", style = MaterialTheme.typography.labelMedium, color = CreamPaper)
                    ToyKeycap("E")
                    Text("Pick up", style = MaterialTheme.typography.labelMedium, color = CreamPaper)
                    ToyKeycap("PU / G")
                    Text("Grab/Throw", style = MaterialTheme.typography.labelMedium, color = CreamPaper)
                    ToyKeycap("SPACE")
                    Text("Hit", style = MaterialTheme.typography.labelMedium, color = CreamPaper)
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Realistic Environment Picker
                Text(
                    text = "ARENA: ${state.selectedBiome.displayName.uppercase()} · ${state.selectedBiome.tagline}",
                    style = MaterialTheme.typography.labelMedium,
                    color = StarYellow
                )
                Spacer(modifier = Modifier.height(6.dp))
                EnvironmentSelectorRow(
                    selectedBiome = state.selectedBiome,
                    onSelect = onBiomeSelect,
                    cardHeight = 68.dp,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Quick Bot Arena Size Picker
                Text(
                    text = "Bot Practice Arena (${state.offlinePlayerCount} players · ${ArenaDimensions.forPlayerCount(state.offlinePlayerCount).label})",
                    style = MaterialTheme.typography.labelMedium,
                    color = CreamPaper
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(4, 8, 12, 16).forEach { count ->
                        val selected = state.offlinePlayerCount == count
                        ToyButton(
                            text = "$count",
                            onClick = { onOfflineCountChange(count) },
                            containerColor = if (selected) StarYellow else CreamPaper,
                            lipColor = ToyInk,
                            contentColor = ToyInk,
                            minHeight = 40.dp,
                            fontSize = 14.sp,
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("bot_count_$count")
                        )
                    }
                }
            }

            // RIGHT ACTION CARD
            ToyCard(
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight(),
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ready to Smash?",
                        style = MaterialTheme.typography.headlineMedium,
                        color = ToyInk
                    )
                    Row {
                        IconButton(
                            onClick = onToggleMute,
                            modifier = Modifier.testTag("home_mute_button")
                        ) {
                            Icon(
                                imageVector = if (state.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = stringResource(R.string.cd_sound_toggle),
                                tint = ToyInk
                            )
                        }
                        IconButton(
                            onClick = { onToggleHelp(true) },
                            modifier = Modifier.testTag("home_help_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                contentDescription = stringResource(R.string.cd_help),
                                tint = ToyInk
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Nickname input
                OutlinedTextField(
                    value = state.playerName,
                    onValueChange = onNameChange,
                    label = { Text("Your Cartoon Name", fontWeight = FontWeight.Bold) },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = ToyInk) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ToyInk,
                        unfocusedBorderColor = ToyInkSoft,
                        focusedContainerColor = CreamPaper,
                        unfocusedContainerColor = CreamPaper
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("name_input")
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Compact color swatch picker
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlayerAvatarColors.take(8).forEachIndexed { idx, color ->
                        val selected = state.avatarColorIndex == idx
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(if (selected) 30.dp else 24.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (selected) 3.dp else 1.5.dp,
                                    color = ToyInk,
                                    shape = CircleShape
                                )
                                .clickable { onColorSelect(idx) }
                                .testTag("color_swatch_$idx")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Primary instant Bot Practice CTA
                ToyButton(
                    text = "PLAY VS BOTS",
                    onClick = onPlayOffline,
                    icon = Icons.Default.SportsEsports,
                    containerColor = CoralPrimary,
                    lipColor = CoralDark,
                    fontSize = 18.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("play_bots_button")
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Online Friends Section
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ONLINE PRIVATE ROOMS",
                        style = MaterialTheme.typography.labelMedium,
                        color = ToyInkSoft
                    )
                    if (state.signedInUid != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ToyBadge(
                                text = state.signedInDisplayName?.substringBefore(" ") ?: "Signed in",
                                backgroundColor = StarYellow
                            )
                            IconButton(
                                onClick = {
                                    signOutGoogle(credentialManager, scope) {
                                        onAuthSuccessToast("Signed out")
                                    }
                                },
                                modifier = Modifier.testTag("sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = stringResource(R.string.cd_sign_out),
                                    tint = ToyInk,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ToyButton(
                        text = "CREATE ROOM",
                        onClick = onCreateRoom,
                        icon = Icons.Default.AddCircleOutline,
                        containerColor = GrapePop,
                        lipColor = GrapeDark,
                        enabled = !state.isLoading,
                        fontSize = 14.sp,
                        minHeight = 46.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("create_room_button")
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = state.joinCodeInput,
                        onValueChange = onJoinCodeChange,
                        placeholder = { Text("CODE", fontFamily = FredokaFontFamily, fontWeight = FontWeight.Bold) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            imeAction = ImeAction.Go
                        ),
                        keyboardActions = KeyboardActions(onGo = { onJoinRoom() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ToyInk,
                            unfocusedBorderColor = ToyInkSoft,
                            focusedContainerColor = CreamPaper,
                            unfocusedContainerColor = CreamPaper
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("room_code_input")
                    )
                    ToyButton(
                        text = "JOIN",
                        onClick = onJoinRoom,
                        icon = Icons.AutoMirrored.Filled.Login,
                        containerColor = SkySecondary,
                        lipColor = SkyDark,
                        enabled = !state.isLoading && state.joinCodeInput.length == 6,
                        fontSize = 15.sp,
                        minHeight = 48.dp,
                        modifier = Modifier.testTag("join_room_button")
                    )
                }

                if (state.isLoading) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = CoralPrimary,
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Opening room…", style = MaterialTheme.typography.bodyMedium, color = ToyInk)
                    }
                }
                }
                }
            }
            } else {
                // Compact Portrait Fallback Layout
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ToyBadge(
                            text = "2–16 PLAYERS",
                            backgroundColor = StarYellow,
                            icon = Icons.Default.Group
                        )
                        ToyBadge(
                            text = "5 MIN · 3s REVIVE",
                            backgroundColor = CreamPaper
                        )
                    }
                    ToyTitleBanner()
                    EnvironmentSelectorRow(
                        selectedBiome = state.selectedBiome,
                        onSelect = onBiomeSelect,
                        cardHeight = 62.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ToyCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Ready to Smash?", style = MaterialTheme.typography.headlineMedium, color = ToyInk)
                            Row {
                                IconButton(onClick = onToggleMute) {
                                    Icon(
                                        imageVector = if (state.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = stringResource(R.string.cd_sound_toggle),
                                        tint = ToyInk
                                    )
                                }
                                IconButton(onClick = { onToggleHelp(true) }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                        contentDescription = stringResource(R.string.cd_help),
                                        tint = ToyInk
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = state.playerName,
                            onValueChange = onNameChange,
                            label = { Text("Your Cartoon Name", fontWeight = FontWeight.Bold) },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = ToyInk) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ToyInk,
                                unfocusedBorderColor = ToyInkSoft,
                                focusedContainerColor = CreamPaper,
                                unfocusedContainerColor = CreamPaper
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("name_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(4, 8, 12, 16).forEach { count ->
                                val selected = state.offlinePlayerCount == count
                                ToyButton(
                                    text = "$count",
                                    onClick = { onOfflineCountChange(count) },
                                    containerColor = if (selected) StarYellow else CreamPaper,
                                    lipColor = ToyInk,
                                    contentColor = ToyInk,
                                    minHeight = 40.dp,
                                    fontSize = 14.sp,
                                    cornerRadius = 14.dp,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        ToyButton(
                            text = "PLAY VS BOTS",
                            onClick = onPlayOffline,
                            icon = Icons.Default.SportsEsports,
                            containerColor = CoralPrimary,
                            lipColor = CoralDark,
                            fontSize = 18.sp,
                            modifier = Modifier.fillMaxWidth().testTag("play_bots_button")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        ToyButton(
                            text = "CREATE ROOM",
                            onClick = onCreateRoom,
                            icon = Icons.Default.AddCircleOutline,
                            containerColor = GrapePop,
                            lipColor = GrapeDark,
                            enabled = !state.isLoading,
                            fontSize = 15.sp,
                            modifier = Modifier.fillMaxWidth().testTag("create_room_button")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = state.joinCodeInput,
                                onValueChange = onJoinCodeChange,
                                placeholder = { Text("CODE", fontFamily = FredokaFontFamily, fontWeight = FontWeight.Bold) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).testTag("room_code_input")
                            )
                            ToyButton(
                                text = "JOIN",
                                onClick = onJoinRoom,
                                icon = Icons.AutoMirrored.Filled.Login,
                                containerColor = SkySecondary,
                                lipColor = SkyDark,
                                enabled = !state.isLoading && state.joinCodeInput.length == 6,
                                fontSize = 15.sp,
                                minHeight = 48.dp,
                                modifier = Modifier.testTag("join_room_button")
                            )
                        }
                    }
                }
            }
        }
    }

    // Google Sign-In Gate Dialog (ONLY triggered when creating/joining online rooms)
    if (state.showSignInPrompt) {
        var isSigningIn by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { if (!isSigningIn) onDismissSignInPrompt() },
            title = {
                Text("Sign in for Online Rooms", fontFamily = FredokaFontFamily, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "Online rooms sync up to 16 friends in real time. Sign in with Google to create or join a private room, or play offline vs bots right away!",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                ToyButton(
                    text = if (isSigningIn) "SIGNING IN…" else "SIGN IN WITH GOOGLE",
                    onClick = {
                        isSigningIn = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isSigningIn = false
                                onDismissSignInPrompt()
                                onAuthSuccessToast("Signed in! Ready to smash online.")
                            },
                            onAuthError = { msg ->
                                isSigningIn = false
                                onAuthError(msg)
                            },
                            scope = scope,
                            onAuthCancelled = {
                                isSigningIn = false
                            }
                        )
                    },
                    enabled = !isSigningIn,
                    containerColor = SkySecondary,
                    lipColor = SkyDark,
                    fontSize = 14.sp,
                    minHeight = 44.dp,
                    icon = Icons.Default.PlayArrow,
                    modifier = Modifier.testTag("google_sign_in_button")
                )
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissSignInPrompt,
                    enabled = !isSigningIn
                ) {
                    Text("Not now", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // How to Play & Share Guide Dialog
    if (state.showHelpDialog) {
        AlertDialog(
            onDismissRequest = { onToggleHelp(false) },
            title = {
                Text("How to Play & Share", fontFamily = FredokaFontFamily, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("1. Pick an arena — Alpine Peak, Ancient Forest, Red Canyon, or Deep Pit Ruins — then press E (or PICK UP) beside bats, hockey sticks, golf sticks, brooms, poles, or sticks.")
                    Text("2. Swing with SPACE (or HIT) to knock rivals back! Each KO grows your size & roundness for the round.")
                    Text("3. Press PU (or G/P) near an opponent to lift them overhead, then press PU/THROW to launch them straight into a massive pit!")
                    Text("4. Thrown into a pit? Characters remain trapped inside until the 3-second revive pops them back onto solid ground!")
                    Text("5. Matches run 5 minutes — the player with the most KOs when time runs out wins.")
                }
            },
            confirmButton = {
                ToyButton(
                    text = "GOT IT!",
                    onClick = { onToggleHelp(false) },
                    minHeight = 44.dp,
                    fontSize = 14.sp
                )
            }
        )
    }
}
