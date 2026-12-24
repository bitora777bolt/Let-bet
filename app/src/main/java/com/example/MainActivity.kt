package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.ScreenRoute
import com.example.ui.LetterSmashViewModel
import com.example.ui.screens.GameArenaScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.WinnerScreen
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.CreamPaper
import com.example.ui.theme.LetterSmashTheme
import com.example.ui.theme.ToyInk

class MainActivity : ComponentActivity() {
    private val viewModel: LetterSmashViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        parseDeepLink(intent)

        setContent {
            LetterSmashTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(state.errorMessage) {
                    state.errorMessage?.let { msg ->
                        snackbarHostState.showSnackbar(msg)
                        viewModel.clearError()
                    }
                }
                LaunchedEffect(state.infoToast) {
                    state.infoToast?.let { msg ->
                        snackbarHostState.showSnackbar(msg)
                        viewModel.clearInfoToast()
                    }
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    snackbarHost = {
                        SnackbarHost(snackbarHostState) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = ToyInk,
                                contentColor = CreamPaper,
                                actionColor = CoralPrimary
                            )
                        }
                    }
                ) { _ ->
                    Box(modifier = Modifier.fillMaxSize().padding()) {
                        when (state.screen) {
                            ScreenRoute.HOME -> HomeScreen(
                                state = state,
                                onNameChange = viewModel::updatePlayerName,
                                onColorSelect = viewModel::updateAvatarColor,
                                onBiomeSelect = viewModel::updateArenaBiome,
                                onOfflineCountChange = viewModel::updateOfflinePlayerCount,
                                onJoinCodeChange = viewModel::updateJoinCodeInput,
                                onPlayOffline = viewModel::startOfflineBotMatch,
                                onCreateRoom = viewModel::createOnlineRoom,
                                onJoinRoom = { viewModel.joinOnlineRoom() },
                                onToggleMute = viewModel::toggleMute,
                                onToggleHelp = viewModel::setShowHelpDialog,
                                onDismissSignInPrompt = { viewModel.setShowSignInPrompt(false) },
                                onAuthSuccessToast = viewModel::showToast,
                                onAuthError = viewModel::showToast
                            )

                            ScreenRoute.LOBBY -> LobbyScreen(
                                state = state,
                                onColorSelect = viewModel::updateAvatarColor,
                                onBiomeSelect = viewModel::updateArenaBiome,
                                onToggleBotFill = viewModel::toggleBotFill,
                                onStartMatch = viewModel::startOnlineMatchAsHost,
                                onLeaveLobby = viewModel::leaveCurrentScreen,
                                onShowToast = viewModel::showToast
                            )

                            ScreenRoute.GAME -> GameArenaScreen(
                                state = state,
                                onJoystickMove = viewModel::onJoystickMove,
                                onKeyMoveChange = viewModel::onKeyMoveChange,
                                onPickup = viewModel::triggerPickup,
                                onGrab = viewModel::triggerGrab,
                                onHit = viewModel::triggerHit,
                                onToggleMute = viewModel::toggleMute,
                                onLeave = viewModel::leaveCurrentScreen
                            )

                            ScreenRoute.WINNER -> {
                                val summary = state.matchResult
                                if (summary != null) {
                                    WinnerScreen(
                                        result = summary,
                                        biome = state.snapshot.biome,
                                        onPlayAgain = viewModel::playAgain,
                                        onHome = viewModel::leaveCurrentScreen
                                    )
                                } else {
                                    HomeScreen(
                                        state = state,
                                        onNameChange = viewModel::updatePlayerName,
                                        onColorSelect = viewModel::updateAvatarColor,
                                        onBiomeSelect = viewModel::updateArenaBiome,
                                        onOfflineCountChange = viewModel::updateOfflinePlayerCount,
                                        onJoinCodeChange = viewModel::updateJoinCodeInput,
                                        onPlayOffline = viewModel::startOfflineBotMatch,
                                        onCreateRoom = viewModel::createOnlineRoom,
                                        onJoinRoom = { viewModel.joinOnlineRoom() },
                                        onToggleMute = viewModel::toggleMute,
                                        onToggleHelp = viewModel::setShowHelpDialog,
                                        onDismissSignInPrompt = { viewModel.setShowSignInPrompt(false) },
                                        onAuthSuccessToast = viewModel::showToast,
                                        onAuthError = viewModel::showToast
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        parseDeepLink(intent)
    }

    private fun parseDeepLink(intent: Intent?) {
        val uri = intent?.data ?: return
        if (uri.scheme == "lettersmash" && uri.host == "join") {
            val code = uri.lastPathSegment ?: return
            viewModel.handleIncomingDeepLinkCode(code)
        }
    }
}
