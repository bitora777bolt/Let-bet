package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FirestoreRoomRepository
import com.example.data.HitDoc
import com.example.data.RoomDoc
import com.example.game.ArenaBiome
import com.example.game.ArenaDimensions
import com.example.game.ArenaPit
import com.example.game.CartoonRoster
import com.example.game.CartoonSoundEngine
import com.example.game.GameEngine
import com.example.game.GameSnapshot
import com.example.game.GroundLetter
import com.example.game.InputState
import com.example.game.LetterCatalog
import com.example.game.MatchMode
import com.example.game.MatchResultSummary
import com.example.game.PlayerEntity
import com.example.game.RoomStatus
import com.example.game.ScreenRoute
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

data class LetterSmashUiState(
    val screen: ScreenRoute = ScreenRoute.HOME,
    val matchMode: MatchMode = MatchMode.OFFLINE_BOTS,
    val playerName: String = "Player",
    val avatarColorIndex: Int = 0,
    val offlinePlayerCount: Int = 6,
    val selectedBiome: ArenaBiome = ArenaBiome.MOUNTAIN_PEAK,
    val joinCodeInput: String = "",
    val isMuted: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoToast: String? = null,
    val showSignInPrompt: Boolean = false,
    val showHelpDialog: Boolean = false,
    // Auth
    val signedInUid: String? = null,
    val signedInDisplayName: String? = null,
    // Online room state
    val roomCode: String = "",
    val isHost: Boolean = false,
    val roomStatus: RoomStatus = RoomStatus.LOBBY,
    val botFillEnabled: Boolean = false,
    val roundNumber: Long = 1L,
    val lobbyPlayers: List<PlayerEntity> = emptyList(),
    val arenaSize: ArenaDimensions = ArenaDimensions.forPlayerCount(6),
    // Live match state
    val snapshot: GameSnapshot = GameSnapshot(),
    val localPlayerId: String = "local_player",
    val matchResult: MatchResultSummary? = null,
    val swingCooldownFraction: Float = 0f,
    val canPickupNearby: Boolean = false,
    val canGrabNearby: Boolean = false,
    val isGrabbingRival: Boolean = false
)

class LetterSmashViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("letter_smash_prefs", Context.MODE_PRIVATE)
    private val soundEngine = CartoonSoundEngine()
    private val gameEngine = GameEngine()
    private val repository: FirestoreRoomRepository by lazy { FirestoreRoomRepository(application) }

    private val firebaseAuth: FirebaseAuth? = runCatching {
        if (FirebaseApp.getApps(application).isEmpty()) {
            FirebaseApp.initializeApp(application)
        }
        Firebase.auth
    }.getOrNull()

    private val _uiState = MutableStateFlow(
        LetterSmashUiState(
            playerName = prefs.getString("player_name", "")?.ifBlank { "Sunny" } ?: "Sunny",
            avatarColorIndex = prefs.getInt("avatar_color", 0).coerceIn(0, 15),
            selectedBiome = ArenaBiome.fromRaw(prefs.getString("arena_biome", null)),
            isMuted = prefs.getBoolean("is_muted", false),
            signedInUid = firebaseAuth?.currentUser?.uid,
            signedInDisplayName = firebaseAuth?.currentUser?.displayName
        )
    )
    val uiState: StateFlow<LetterSmashUiState> = _uiState.asStateFlow()

    private val authListener = FirebaseAuth.AuthStateListener { auth ->
        val user = auth.currentUser
        _uiState.update {
            it.copy(
                signedInUid = user?.uid,
                signedInDisplayName = user?.displayName,
                playerName = if (it.playerName == "Sunny" && !user?.displayName.isNullOrBlank()) {
                    user.displayName!!.substringBefore(" ").take(16)
                } else it.playerName
            )
        }
    }

    private var gameLoopJob: Job? = null
    private var roomListenersJob: Job? = null
    private val seenHitIds = mutableSetOf<String>()

    // Dual-source input state (touch + hardware keyboard merged)
    @Volatile private var joyX = 0f
    @Volatile private var joyY = 0f
    @Volatile private var keyUp = false
    @Volatile private var keyDown = false
    @Volatile private var keyLeft = false
    @Volatile private var keyRight = false
    @Volatile private var pendingPickup = false
    @Volatile private var pendingHit = false
    @Volatile private var pendingGrab = false

    // Online live state cache
    private var remotePlayersMap = mapOf<String, PlayerEntity>()
    private var remoteLettersList = listOf<GroundLetter>()
    private var localOnlinePlayer: PlayerEntity? = null
    private var lastPushTimeMs = 0L
    private var lastLetterSpawnTimeMs = 0L
    private var onlineElapsedMs = 0L

    init {
        soundEngine.isMuted = _uiState.value.isMuted
        firebaseAuth?.addAuthStateListener(authListener)
    }

    override fun onCleared() {
        super.onCleared()
        firebaseAuth?.removeAuthStateListener(authListener)
        stopGameLoop()
        roomListenersJob?.cancel()
    }

    // --- Home & Preferences ---

    fun updatePlayerName(raw: String) {
        val clean = raw.take(16)
        _uiState.update { it.copy(playerName = clean) }
        prefs.edit().putString("player_name", clean.trim()).apply()
    }

    fun updateAvatarColor(index: Int) {
        val safe = index.coerceIn(0, 15)
        _uiState.update { it.copy(avatarColorIndex = safe) }
        prefs.edit().putInt("avatar_color", safe).apply()
        soundEngine.playUiPop()
        val state = _uiState.value
        if (state.screen == ScreenRoute.LOBBY && state.matchMode == MatchMode.ONLINE_ROOM && state.roomCode.isNotBlank()) {
            viewModelScope.launch {
                repository.updateOwnLobbyProfile(state.roomCode, state.playerName, safe)
            }
        }
    }

    fun updateOfflinePlayerCount(count: Int) {
        val clamped = count.coerceIn(2, 16)
        _uiState.update {
            it.copy(
                offlinePlayerCount = clamped,
                arenaSize = ArenaDimensions.forPlayerCount(clamped)
            )
        }
        soundEngine.playUiPop()
    }

    fun updateArenaBiome(biome: ArenaBiome) {
        _uiState.update { it.copy(selectedBiome = biome) }
        prefs.edit().putString("arena_biome", biome.name).apply()
        soundEngine.playUiPop()
        val state = _uiState.value
        if (state.screen == ScreenRoute.LOBBY && state.matchMode == MatchMode.ONLINE_ROOM && state.isHost && state.roomCode.isNotBlank()) {
            viewModelScope.launch {
                repository.setArenaBiome(state.roomCode, biome)
            }
        }
    }

    fun updateJoinCodeInput(raw: String) {
        val clean = raw.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(6)
        _uiState.update { it.copy(joinCodeInput = clean) }
    }

    fun toggleMute() {
        val next = !_uiState.value.isMuted
        soundEngine.isMuted = next
        _uiState.update { it.copy(isMuted = next) }
        prefs.edit().putBoolean("is_muted", next).apply()
    }

    fun setShowHelpDialog(show: Boolean) {
        _uiState.update { it.copy(showHelpDialog = show) }
    }

    fun setShowSignInPrompt(show: Boolean) {
        _uiState.update { it.copy(showSignInPrompt = show) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun clearInfoToast() {
        _uiState.update { it.copy(infoToast = null) }
    }

    fun showToast(msg: String) {
        _uiState.update { it.copy(infoToast = msg) }
    }

    fun handleIncomingDeepLinkCode(code: String) {
        val clean = code.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(6)
        if (clean.length == 6) {
            _uiState.update { it.copy(joinCodeInput = clean) }
            if (_uiState.value.signedInUid != null) {
                joinOnlineRoom(clean)
            } else {
                _uiState.update { it.copy(showSignInPrompt = true, infoToast = "Sign in to join room $clean!") }
            }
        }
    }

    // --- Offline Bot Practice Mode ---

    fun startOfflineBotMatch() {
        soundEngine.playUiPop()
        val state = _uiState.value
        val safeName = state.playerName.trim().ifBlank { "Player" }
        val totalPlayers = state.offlinePlayerCount.coerceIn(2, 16)
        val localId = "local_player"

        val participants = mutableListOf<PlayerEntity>()
        participants += PlayerEntity(
            id = localId,
            name = safeName,
            colorIndex = state.avatarColorIndex,
            isBot = false,
            isHost = true
        )
        val usedColors = mutableSetOf(state.avatarColorIndex)
        for (i in 1 until totalPlayers) {
            val botColor = (0..15).firstOrNull { it !in usedColors } ?: (i % 16)
            usedColors += botColor
            val botName = CartoonRoster.botNames[(i - 1) % CartoonRoster.botNames.size]
            participants += PlayerEntity(
                id = "bot_$i",
                name = botName,
                colorIndex = botColor,
                isBot = true
            )
        }

        roomListenersJob?.cancel()
        gameEngine.setupMatch(participants, state.selectedBiome)
        resetInputBuffers()

        _uiState.update {
            it.copy(
                screen = ScreenRoute.GAME,
                matchMode = MatchMode.OFFLINE_BOTS,
                localPlayerId = localId,
                arenaSize = ArenaDimensions.forPlayerCount(totalPlayers),
                snapshot = gameEngine.getSnapshot(),
                matchResult = null,
                errorMessage = null,
                isHost = true
            )
        }
        startOfflineGameLoop()
    }

    // --- Online Multiplayer Room Mode ---

    fun createOnlineRoom() {
        val state = _uiState.value
        if (state.signedInUid == null) {
            _uiState.update { it.copy(showSignInPrompt = true) }
            return
        }
        soundEngine.playUiPop()
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            val result = repository.createRoom(state.playerName, state.avatarColorIndex, state.selectedBiome)
            result.onSuccess { code ->
                enterOnlineLobby(code, isHost = true, uid = state.signedInUid)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = err.message ?: "Could not create room.")
                }
            }
        }
    }

    fun joinOnlineRoom(codeOverride: String? = null) {
        val state = _uiState.value
        val code = (codeOverride ?: state.joinCodeInput).trim().uppercase()
        if (code.length != 6) {
            _uiState.update { it.copy(errorMessage = "Please enter a 6-character room code.") }
            return
        }
        if (state.signedInUid == null) {
            _uiState.update { it.copy(joinCodeInput = code, showSignInPrompt = true) }
            return
        }
        soundEngine.playUiPop()
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            val result = repository.joinRoom(code, state.playerName, state.avatarColorIndex)
            result.onSuccess { joinedCode ->
                enterOnlineLobby(joinedCode, isHost = false, uid = state.signedInUid)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = err.message ?: "Could not join room $code.")
                }
            }
        }
    }

    private fun enterOnlineLobby(code: String, isHost: Boolean, uid: String) {
        seenHitIds.clear()
        stopGameLoop()
        roomListenersJob?.cancel()
        _uiState.update {
            it.copy(
                screen = ScreenRoute.LOBBY,
                matchMode = MatchMode.ONLINE_ROOM,
                roomCode = code,
                isHost = isHost,
                localPlayerId = uid,
                roomStatus = RoomStatus.LOBBY,
                isLoading = false,
                matchResult = null,
                errorMessage = null
            )
        }
        attachRoomListeners(code, uid)
    }

    private fun attachRoomListeners(code: String, uid: String) {
        roomListenersJob = viewModelScope.launch {
            // 1. Observe Room doc
            launch {
                repository.observeRoom(code)
                    .catch { err -> handleStreamFailure(err, "Lost connection to room.") }
                    .collect { room ->
                        if (room == null) {
                            _uiState.update {
                                it.copy(
                                    screen = ScreenRoute.HOME,
                                    errorMessage = "The room was closed by the host.",
                                    roomCode = ""
                                )
                            }
                            stopGameLoop()
                            return@collect
                        }
                        onRoomSnapshot(room, uid)
                    }
            }
            // 2. Observe Players subcollection
            launch {
                repository.observePlayers(code)
                    .catch { err -> handleStreamFailure(err, "Player sync interrupted.") }
                    .collect { docs ->
                        val hostUid = _uiState.value.lobbyPlayers.firstOrNull { it.isHost }?.id
                            ?: if (_uiState.value.isHost) uid else ""
                        val entities = docs.map { it.toEntity(hostUid) }
                        remotePlayersMap = entities.associateBy { it.id }
                        if (_uiState.value.screen == ScreenRoute.LOBBY) {
                            _uiState.update {
                                it.copy(
                                    lobbyPlayers = entities.sortedByDescending { p -> p.isHost },
                                    arenaSize = ArenaDimensions.forPlayerCount(entities.size.coerceAtLeast(2))
                                )
                            }
                        }
                        // Sync incoming damage onto local online player
                        val remoteSelf = remotePlayersMap[uid]
                        val curLocal = localOnlinePlayer
                        if (remoteSelf != null && curLocal != null && _uiState.value.screen == ScreenRoute.GAME) {
                            if (!curLocal.eliminated && remoteSelf.lives < curLocal.lives) {
                                val nextReviveAt = if (remoteSelf.eliminated) onlineElapsedMs + PlayerEntity.REVIVE_DELAY_MS else 0L
                                localOnlinePlayer = curLocal.copy(
                                    lives = remoteSelf.lives,
                                    vx = remoteSelf.vx,
                                    vy = remoteSelf.vy,
                                    stunnedUntilMs = remoteSelf.stunnedUntilMs,
                                    squashFactor = 1f,
                                    heldLetterId = if (remoteSelf.eliminated) null else curLocal.heldLetterId,
                                    heldChar = if (remoteSelf.eliminated) null else curLocal.heldChar,
                                    eliminated = remoteSelf.eliminated,
                                    eliminatedAtMs = remoteSelf.eliminatedAtMs,
                                    reviveAtMs = nextReviveAt
                                )
                                if (remoteSelf.eliminated) soundEngine.playEliminated()
                            }
                        }
                    }
            }
            // 3. Observe Letters subcollection
            launch {
                repository.observeLetters(code)
                    .catch { err -> handleStreamFailure(err, "Letter sync interrupted.") }
                    .collect { docs ->
                        remoteLettersList = docs.map { it.toGroundLetter() }
                    }
            }
            // 4. Observe comic Hit events
            launch {
                repository.observeHits(code)
                    .catch { err -> handleStreamFailure(err, "Hit sync interrupted.") }
                    .collect { docs ->
                        docs.forEach { hit ->
                            if (hit.id.isNotBlank() && seenHitIds.add(hit.id)) {
                                if (_uiState.value.screen == ScreenRoute.GAME && hit.attackerUid != uid) {
                                    applyRemoteHitEffect(hit)
                                }
                            }
                        }
                    }
            }
        }
    }

    private fun handleStreamFailure(error: Throwable, fallbackMsg: String) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        _uiState.update { it.copy(errorMessage = fsError?.message ?: fallbackMsg) }
    }

    private fun onRoomSnapshot(room: RoomDoc, uid: String) {
        val isHostNow = room.hostUid == uid
        val prevStatus = _uiState.value.roomStatus
        val nextStatus = room.parsedStatus
        val arena = ArenaDimensions(
            width = room.arenaWidth.toFloat(),
            height = room.arenaHeight.toFloat(),
            label = ArenaDimensions.forPlayerCount(room.memberUids.size.coerceAtLeast(2)).label,
            targetLetters = ArenaDimensions.forPlayerCount(room.memberUids.size.coerceAtLeast(2)).targetLetters
        )

        _uiState.update {
            it.copy(
                isHost = isHostNow,
                roomStatus = nextStatus,
                botFillEnabled = room.botFillEnabled,
                roundNumber = room.roundNumber,
                arenaSize = arena,
                selectedBiome = room.parsedBiome
            )
        }

        if (nextStatus == RoomStatus.PLAYING && prevStatus != RoomStatus.PLAYING) {
            beginOnlineGamePlay(uid)
        } else if (nextStatus == RoomStatus.FINISHED && prevStatus == RoomStatus.PLAYING) {
            stopGameLoop()
            val snap = _uiState.value.snapshot.copy(
                winnerId = room.winnerId,
                matchFinished = true
            )
            soundEngine.playVictoryFanfare()
            _uiState.update {
                it.copy(
                    screen = ScreenRoute.WINNER,
                    snapshot = snap,
                    matchResult = MatchResultSummary.fromSnapshot(snap)
                )
            }
        } else if (nextStatus == RoomStatus.LOBBY && _uiState.value.screen != ScreenRoute.LOBBY) {
            stopGameLoop()
            _uiState.update {
                it.copy(screen = ScreenRoute.LOBBY, matchResult = null)
            }
        }
    }

    fun toggleBotFill(enabled: Boolean) {
        val state = _uiState.value
        if (!state.isHost || state.roomCode.isBlank()) return
        soundEngine.playUiPop()
        viewModelScope.launch {
            repository.setBotFill(state.roomCode, enabled)
        }
    }

    fun startOnlineMatchAsHost() {
        val state = _uiState.value
        if (!state.isHost || state.roomCode.isBlank()) return
        val realPlayers = state.lobbyPlayers.filter { !it.isBot }.toMutableList()
        if (realPlayers.size < 2 && !state.botFillEnabled) {
            _uiState.update { it.copy(errorMessage = "Need at least 2 players — invite a friend or turn on Fill with Bots!") }
            return
        }
        val allPlayers = realPlayers.toMutableList()
        if (state.botFillEnabled && allPlayers.size < 4) {
            val needed = (4 - allPlayers.size).coerceAtLeast(1)
            for (i in 0 until needed) {
                val botName = CartoonRoster.botNames[i % CartoonRoster.botNames.size]
                allPlayers += PlayerEntity(
                    id = "bot_${i + 1}",
                    name = botName,
                    colorIndex = (allPlayers.size + i) % 16,
                    isBot = true
                )
            }
        }

        val arena = ArenaDimensions.forPlayerCount(allPlayers.size)
        val initialLetters = (1..arena.targetLetters).map { idx ->
            GroundLetter(
                id = "ltr_${state.roundNumber}_$idx",
                char = LetterCatalog.randomLetter(),
                colorIndex = Random.nextInt(LetterCatalog.blockColors.size),
                x = 110f + Random.nextFloat() * (arena.width - 220f),
                y = 110f + Random.nextFloat() * (arena.height - 220f),
                rotationDeg = Random.nextFloat() * 44f - 22f
            )
        }

        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            val res = repository.startMatchAsHost(
                code = state.roomCode,
                players = allPlayers,
                nextRound = state.roundNumber + if (state.roomStatus == RoomStatus.FINISHED) 1L else 0L,
                letters = initialLetters,
                biome = state.selectedBiome
            )
            _uiState.update { it.copy(isLoading = false) }
            res.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.message ?: "Failed to start match.") }
            }
        }
    }

    private fun beginOnlineGamePlay(uid: String) {
        stopGameLoop()
        resetInputBuffers()
        onlineElapsedMs = 0L
        lastPushTimeMs = 0L
        lastLetterSpawnTimeMs = 0L
        localOnlinePlayer = remotePlayersMap[uid] ?: PlayerEntity(
            id = uid,
            name = _uiState.value.playerName,
            colorIndex = _uiState.value.avatarColorIndex,
            x = _uiState.value.arenaSize.width / 2f,
            y = _uiState.value.arenaSize.height / 2f
        )
        _uiState.update {
            it.copy(
                screen = ScreenRoute.GAME,
                matchResult = null,
                errorMessage = null
            )
        }
        startOnlineGameLoop()
    }

    private fun applyRemoteHitEffect(hit: HitDoc) {
        val quirk = LetterCatalog.quirkFor(hit.letterChar.firstOrNull() ?: 'A')
        soundEngine.playBonk(quirk)
        gameEngine.applyRemoteHitVisual(
            x = hit.x.toFloat(),
            y = hit.y.toFloat(),
            word = hit.word,
            colorIndex = hit.colorIndex.toInt()
        )
    }

    // --- Actions: Leave / Rematch ---

    fun leaveCurrentScreen() {
        val state = _uiState.value
        soundEngine.playUiPop()
        stopGameLoop()
        roomListenersJob?.cancel()
        if (state.matchMode == MatchMode.ONLINE_ROOM && state.roomCode.isNotBlank()) {
            val code = state.roomCode
            val host = state.isHost
            viewModelScope.launch {
                repository.leaveRoom(code, host)
            }
        }
        _uiState.update {
            it.copy(
                screen = ScreenRoute.HOME,
                roomCode = "",
                isHost = false,
                matchResult = null,
                errorMessage = null
            )
        }
    }

    fun playAgain() {
        soundEngine.playUiPop()
        val state = _uiState.value
        if (state.matchMode == MatchMode.OFFLINE_BOTS) {
            startOfflineBotMatch()
        } else if (state.isHost) {
            viewModelScope.launch {
                repository.returnToLobbyAsHost(state.roomCode)
            }
        } else {
            _uiState.update { it.copy(infoToast = "Waiting for host to start the next round!") }
        }
    }

    // --- Input Mixing (Touch + Keyboard) ---

    fun onJoystickMove(x: Float, y: Float) {
        joyX = x.coerceIn(-1f, 1f)
        joyY = y.coerceIn(-1f, 1f)
    }

    fun onKeyMoveChange(up: Boolean? = null, down: Boolean? = null, left: Boolean? = null, right: Boolean? = null) {
        up?.let { keyUp = it }
        down?.let { keyDown = it }
        left?.let { keyLeft = it }
        right?.let { keyRight = it }
    }

    fun triggerPickup() {
        pendingPickup = true
    }

    fun triggerHit() {
        pendingHit = true
    }

    fun triggerGrab() {
        pendingGrab = true
    }

    private fun consumeInput(): InputState {
        val kx = (if (keyRight) 1f else 0f) - (if (keyLeft) 1f else 0f)
        val ky = (if (keyDown) 1f else 0f) - (if (keyUp) 1f else 0f)
        val mx = (joyX + kx).coerceIn(-1f, 1f)
        val my = (joyY + ky).coerceIn(-1f, 1f)
        val pickup = pendingPickup
        val hit = pendingHit
        val grab = pendingGrab
        pendingPickup = false
        pendingHit = false
        pendingGrab = false
        return InputState(moveX = mx, moveY = my, pickupTriggered = pickup, hitTriggered = hit, grabTriggered = grab)
    }

    private fun resetInputBuffers() {
        joyX = 0f; joyY = 0f
        keyUp = false; keyDown = false; keyLeft = false; keyRight = false
        pendingPickup = false; pendingHit = false; pendingGrab = false
    }

    // --- 60 FPS Game Loops ---

    private fun startOfflineGameLoop() {
        stopGameLoop()
        gameLoopJob = viewModelScope.launch {
            var lastNs = System.nanoTime()
            while (true) {
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
                lastNs = nowNs

                val input = consumeInput()
                val localId = _uiState.value.localPlayerId
                val events = gameEngine.step(dt, localId, input, simulateBots = true)
                val snap = gameEngine.getSnapshot()

                events.forEach { ev ->
                    when (ev) {
                        is GameEngine.GameEvent.PickedUp -> if (ev.playerId == localId) soundEngine.playPickup(ev.quirk)
                        is GameEngine.GameEvent.PickedUpWeapon -> if (ev.playerId == localId) soundEngine.playPickup(com.example.game.LetterQuirkType.HEAVY_CHONK)
                        is GameEngine.GameEvent.Swung -> if (ev.playerId == localId) soundEngine.playSwing(ev.quirk)
                        is GameEngine.GameEvent.SwungWeapon -> if (ev.playerId == localId) soundEngine.playSwing(com.example.game.LetterQuirkType.HEAVY_CHONK)
                        is GameEngine.GameEvent.Grabbed -> if (ev.carrierId == localId || ev.victimId == localId) soundEngine.playGrab()
                        is GameEngine.GameEvent.Threw -> if (ev.carrierId == localId || ev.victimId == localId) soundEngine.playThrow()
                        is GameEngine.GameEvent.FellInPit -> {
                            soundEngine.playPitFall()
                            if (ev.creditedAttackerId == localId) soundEngine.playKillGrow()
                        }
                        is GameEngine.GameEvent.Footstep -> if (ev.playerId == localId) soundEngine.playFootstep(ev.isScared, ev.speedFactor)
                        is GameEngine.GameEvent.Startled -> if (ev.playerId == localId) soundEngine.playScaredYelp()
                        is GameEngine.GameEvent.HitLanded -> {
                            soundEngine.playBonk(ev.quirk, ev.comboLevel)
                            if (ev.eliminated) {
                                soundEngine.playEliminated()
                                if (ev.attackerId == localId) soundEngine.playKillGrow()
                            }
                        }
                        is GameEngine.GameEvent.WallBounced -> if (ev.playerId == localId) soundEngine.playWallBounce()
                        is GameEngine.GameEvent.Revived -> if (ev.playerId == localId) soundEngine.playRevive()
                        is GameEngine.GameEvent.MatchWon -> {
                            soundEngine.playVictoryFanfare()
                            val summary = MatchResultSummary.fromSnapshot(snap)
                            _uiState.update {
                                it.copy(
                                    screen = ScreenRoute.WINNER,
                                    snapshot = snap,
                                    matchResult = summary
                                )
                            }
                            return@launch
                        }
                    }
                }

                val local = snap.players.firstOrNull { it.id == localId }
                val cdTotal = (local?.heldWeaponType?.swingCooldownMs ?: 500L).toFloat().coerceAtLeast(1f)
                val cdFrac = ((local?.swingCooldownMs ?: 0L) / cdTotal).coerceIn(0f, 1f)
                val canPickWeapon = local != null && !local.eliminated && snap.weapons.any {
                    it.heldByUid == null && hypot(it.x - local.x, it.y - local.y) <= 118f
                }
                val canGrab = local != null && !local.eliminated && local.grabbedPlayerId == null && snap.players.any { other ->
                    other.id != local.id && !other.eliminated && other.grabbedById == null && other.grabbedPlayerId == null &&
                        other.trappedInPitId == null &&
                        hypot(other.x - local.x, other.y - local.y) <= (local.effectiveRadius + other.effectiveRadius + 72f)
                }

                _uiState.update {
                    it.copy(
                        snapshot = snap,
                        swingCooldownFraction = cdFrac,
                        canPickupNearby = canPickWeapon,
                        canGrabNearby = canGrab,
                        isGrabbingRival = local?.grabbedPlayerId != null
                    )
                }
                delay(16L)
            }
        }
    }

    private fun startOnlineGameLoop() {
        stopGameLoop()
        gameLoopJob = viewModelScope.launch {
            var lastNs = System.nanoTime()
            while (_uiState.value.screen == ScreenRoute.GAME) {
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
                val dtMs = (dt * 1000f).toLong()
                lastNs = nowNs
                onlineElapsedMs += dtMs

                val state = _uiState.value
                val uid = state.localPlayerId
                val code = state.roomCode
                val arena = state.arenaSize
                val input = consumeInput()

                // Advance local player smoothly (including automatic 3-second revive preserving round growth!)
                val cur = localOnlinePlayer ?: continue
                if (cur.eliminated) {
                    if (cur.reviveAtMs > 0L && onlineElapsedMs >= cur.reviveAtMs) {
                        val spawnMargin = cur.effectiveRadius + 60f
                        val rx = spawnMargin + Random.nextFloat() * (arena.width - spawnMargin * 2f).coerceAtLeast(80f)
                        val ry = spawnMargin + Random.nextFloat() * (arena.height - spawnMargin * 2f).coerceAtLeast(80f)
                        localOnlinePlayer = cur.copy(
                            x = rx,
                            y = ry,
                            vx = 0f,
                            vy = 0f,
                            lives = PlayerEntity.MAX_LIVES,
                            heldLetterId = null,
                            heldChar = null,
                            swingProgress = 0f,
                            swingCooldownMs = 0L,
                            stunnedUntilMs = 0L,
                            invulnerableUntilMs = onlineElapsedMs + 1600L,
                            squashFactor = 0.55f,
                            eliminated = false,
                            eliminatedAtMs = 0L,
                            reviveAtMs = 0L,
                            scaredLevel = 0f
                        )
                        soundEngine.playRevive()
                    }
                } else {
                    val stunned = onlineElapsedMs < cur.stunnedUntilMs
                    val nextCd = (cur.swingCooldownMs - dtMs).coerceAtLeast(0L)
                    val nextSwing = if (cur.swingProgress > 0f) {
                        val sp = if (cur.heldQuirk == com.example.game.LetterQuirkType.ZIPPY_STICK) 4.8f else 3.3f
                        val p = cur.swingProgress + dt * sp
                        if (p >= 1f) 0f else p
                    } else 0f
                    val moveLen = hypot(input.moveX, input.moveY)
                    val nxIn = if (moveLen > 0.01f) input.moveX / moveLen.coerceAtLeast(1f) else 0f
                    val nyIn = if (moveLen > 0.01f) input.moveY / moveLen.coerceAtLeast(1f) else 0f
                    val mult = cur.heldQuirk?.speedMultiplier ?: 1.04f
                    var vx = cur.vx
                    var vy = cur.vy
                    if (!stunned) {
                        vx += (nxIn * 320f * mult - vx) * (11f * dt).coerceAtMost(1f)
                        vy += (nyIn * 320f * mult - vy) * (11f * dt).coerceAtMost(1f)
                    } else {
                        vx *= (1f - 3.2f * dt).coerceAtLeast(0f)
                        vy *= (1f - 3.2f * dt).coerceAtLeast(0f)
                    }
                    val pad = cur.effectiveRadius + 24f
                    var x = cur.x + vx * dt
                    var y = cur.y + vy * dt
                    if (x < pad) { x = pad; vx = kotlin.math.abs(vx) * 0.4f }
                    if (x > arena.width - pad) { x = arena.width - pad; vx = -kotlin.math.abs(vx) * 0.4f }
                    if (y < pad) { y = pad; vy = kotlin.math.abs(vy) * 0.4f }
                    if (y > arena.height - pad) { y = arena.height - pad; vy = -kotlin.math.abs(vy) * 0.4f }
                    val facing = if (moveLen > 0.14f && !stunned) atan2(nyIn, nxIn) else cur.facingAngle
                    val speedMag = hypot(vx, vy)
                    val runFactor = ((speedMag - 25f) / 290f).coerceIn(0f, 1f)
                    val nextBounce = if (speedMag > 36f && !stunned) (cur.bouncePhase + dt * speedMag / 26f) % 6.283f else 0f
                    var maxDanger = 0f
                    for (other in remotePlayersMap.values) {
                        if (other.id == uid || other.eliminated || other.heldChar == null) continue
                        val d = hypot(other.x - x, other.y - y)
                        val radius = if (other.swingProgress > 0f) 240f else 175f
                        if (d < radius) {
                            val raw = ((radius - d) / radius).coerceIn(0f, 1f)
                            val boosted = if (other.swingProgress > 0f) (raw + 0.55f).coerceAtMost(1f) else raw * 0.85f
                            if (boosted > maxDanger) maxDanger = boosted
                        }
                    }
                    val nextScared = (cur.scaredLevel + (maxDanger - cur.scaredLevel) * (dt * 9f).coerceAtMost(1f)).coerceIn(0f, 1f)
                    val curStepSide = if (sin(nextBounce) >= 0f) 1 else -1
                    if (speedMag > 90f && !stunned && curStepSide != cur.lastStepSide) {
                        soundEngine.playFootstep(isScared = nextScared > 0.35f, speedFactor = runFactor)
                    }
                    if (nextScared > 0.55f && cur.scaredLevel <= 0.45f) {
                        soundEngine.playScaredYelp()
                    }
                    var updated = cur.copy(
                        x = x,
                        y = y,
                        vx = vx,
                        vy = vy,
                        facingAngle = facing,
                        swingCooldownMs = nextCd,
                        swingProgress = nextSwing,
                        squashFactor = (cur.squashFactor - dt * 3.6f).coerceAtLeast(0f),
                        bouncePhase = nextBounce,
                        runSpeedFactor = runFactor,
                        scaredLevel = nextScared,
                        lastStepSide = curStepSide
                    )

                    // Pickup online letter
                    if (input.pickupTriggered && !stunned) {
                        val nearest = remoteLettersList
                            .filter { it.heldByUid == null }
                            .minByOrNull { hypot(it.x - updated.x, it.y - updated.y) }
                        if (nearest != null && hypot(nearest.x - updated.x, nearest.y - updated.y) <= 105f) {
                            soundEngine.playPickup(nearest.quirk)
                            val prevId = updated.heldLetterId
                            updated = updated.copy(
                                heldLetterId = nearest.id,
                                heldChar = nearest.char,
                                heldColorIndex = nearest.colorIndex
                            )
                            viewModelScope.launch {
                                if (prevId != null) {
                                    repository.updateLetterOwnership(code, prevId, null, updated.x, updated.y)
                                }
                                repository.updateLetterOwnership(code, nearest.id, uid, updated.x, updated.y)
                            }
                        }
                    }

                    // Swing & bonk remote players (growth increases reach & each KO increments kills!)
                    if (input.hitTriggered && !stunned && updated.heldChar != null && updated.swingCooldownMs <= 0L) {
                        val ch = updated.heldChar
                        val quirk = LetterCatalog.quirkFor(ch)
                        updated = updated.copy(
                            swingProgress = 0.02f,
                            swingSeq = updated.swingSeq + 1L,
                            swingCooldownMs = quirk.swingCooldownMs
                        )
                        soundEngine.playSwing(quirk)
                        val targets = remotePlayersMap.values.filter { it.id != uid && !it.eliminated }
                        for (t in targets) {
                            val dx = t.x - updated.x
                            val dy = t.y - updated.y
                            val dist = hypot(dx, dy)
                            val hitRange = quirk.swingReach * (1f + (updated.sizeScale - 1f) * 0.45f) + t.effectiveRadius
                            if (dist <= hitRange) {
                                val ux = if (dist > 0.01f) dx / dist else cos(updated.facingAngle)
                                val uy = if (dist > 0.01f) dy / dist else sin(updated.facingAngle)
                                val newLives = (t.lives - 1).coerceAtLeast(0)
                                val isElim = newLives == 0
                                val word = if (isElim) "KO!" else LetterCatalog.randomComicWord(ch)
                                val force = quirk.knockbackForce
                                soundEngine.playBonk(quirk, (updated.bonksDealt + 1).coerceIn(1, 6))
                                if (isElim) {
                                    soundEngine.playEliminated()
                                    soundEngine.playKillGrow()
                                }
                                updated = updated.copy(
                                    kills = updated.kills + if (isElim) 1 else 0,
                                    bonksDealt = updated.bonksDealt + 1,
                                    squashFactor = if (isElim) 0.45f else updated.squashFactor
                                )
                                viewModelScope.launch {
                                    repository.applyRemoteBonk(
                                        code = code,
                                        targetId = t.id,
                                        attackerUid = uid,
                                        letterChar = ch,
                                        word = word,
                                        colorIndex = updated.heldColorIndex,
                                        x = t.x,
                                        y = t.y,
                                        newLives = newLives,
                                        knockVx = ux * force,
                                        knockVy = uy * force,
                                        stunnedUntilMs = onlineElapsedMs + 650L,
                                        eliminated = isElim,
                                        eliminatedAtMs = if (isElim) onlineElapsedMs else 0L,
                                        reviveAtMs = if (isElim) onlineElapsedMs + PlayerEntity.REVIVE_DELAY_MS else 0L
                                    )
                                }
                            }
                        }
                    }

                    localOnlinePlayer = updated
                }

                // Publish own state ~10 Hz
                if (onlineElapsedMs - lastPushTimeMs >= 100L) {
                    lastPushTimeMs = onlineElapsedMs
                    localOnlinePlayer?.let { p ->
                        viewModelScope.launch { repository.pushPlayerState(code, p) }
                    }
                }

                // Host periodically spawns fresh letters & checks winner
                if (state.isHost && onlineElapsedMs - lastLetterSpawnTimeMs >= 3200L) {
                    lastLetterSpawnTimeMs = onlineElapsedMs
                    if (remoteLettersList.count { it.heldByUid == null } < arena.targetLetters) {
                        val ltr = GroundLetter(
                            id = "ltr_${System.currentTimeMillis() % 999999}",
                            char = LetterCatalog.randomLetter(),
                            colorIndex = Random.nextInt(LetterCatalog.blockColors.size),
                            x = 110f + Random.nextFloat() * (arena.width - 220f),
                            y = 110f + Random.nextFloat() * (arena.height - 220f),
                            rotationDeg = Random.nextFloat() * 48f - 24f
                        )
                        viewModelScope.launch { repository.spawnLetterAsHost(code, ltr) }
                    }
                    val allNow = remotePlayersMap.values.toList()
                    if (allNow.size >= 2 && onlineElapsedMs >= GameSnapshot.MATCH_DURATION_MS) {
                        val winner = allNow.sortedWith(
                            compareByDescending<PlayerEntity> { it.kills }
                                .thenByDescending { it.bonksDealt }
                                .thenByDescending { it.lives }
                                .thenByDescending { !it.eliminated }
                        ).firstOrNull()?.id ?: uid
                        viewModelScope.launch { repository.finishMatchAsHost(code, winner) }
                    }
                }

                // Build interpolated render snapshot
                val combined = remotePlayersMap.values.map { p ->
                    if (p.id == uid) localOnlinePlayer ?: p else p
                }.ifEmpty { listOfNotNull(localOnlinePlayer) }

                val snap = GameSnapshot(
                    arena = arena,
                    biome = state.selectedBiome,
                    players = combined,
                    letters = remoteLettersList,
                    pits = ArenaPit.generateFor(arena, state.selectedBiome),
                    elapsedMs = onlineElapsedMs
                )
                val loc = localOnlinePlayer
                val cdTotal = (loc?.heldQuirk?.swingCooldownMs ?: 500L).toFloat().coerceAtLeast(1f)
                val canPick = loc != null && !loc.eliminated && remoteLettersList.any {
                    it.heldByUid == null && hypot(it.x - loc.x, it.y - loc.y) <= 105f
                }

                _uiState.update {
                    it.copy(
                        snapshot = snap,
                        swingCooldownFraction = ((loc?.swingCooldownMs ?: 0L) / cdTotal).coerceIn(0f, 1f),
                        canPickupNearby = canPick,
                        canGrabNearby = false,
                        isGrabbingRival = false
                    )
                }
                delay(16L)
            }
        }
    }

    private fun stopGameLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = null
    }
}
