package com.yuvinatech.bookshooter

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.yuvinatech.bookshooter.audio.SoundFxManager
import com.yuvinatech.bookshooter.game.AttackRule
import com.yuvinatech.bookshooter.game.GameEngine
import com.yuvinatech.bookshooter.game.GameMode
import com.yuvinatech.bookshooter.game.GameSettings
import com.yuvinatech.bookshooter.game.SoundTheme
import com.yuvinatech.bookshooter.online.OnlineSession
import com.yuvinatech.bookshooter.ui.screens.GameScreen
import com.yuvinatech.bookshooter.ui.screens.HomeScreen
import com.yuvinatech.bookshooter.ui.screens.OnlineLobbyDialog
import com.yuvinatech.bookshooter.ui.screens.RulesDialog
import com.yuvinatech.bookshooter.ui.screens.SettingsDialog
import com.yuvinatech.bookshooter.ui.theme.BookShooterTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )

        val prefs = getSharedPreferences("book_shooter_prefs", Context.MODE_PRIVATE)

        setContent {
            BookShooterTheme {
                val soundFx = remember { SoundFxManager(applicationContext) }
                DisposableEffect(Unit) {
                    onDispose { soundFx.release() }
                }

                var inGame by remember { mutableStateOf(false) }
                var selectedMode by remember {
                    val savedMode = prefs.getString("selected_mode", GameMode.PASS_AND_PLAY.name)
                    mutableStateOf(runCatching { GameMode.valueOf(savedMode.orEmpty()) }.getOrDefault(GameMode.PASS_AND_PLAY))
                }
                var player1Name by remember {
                    mutableStateOf(prefs.getString("player1_name", "Player 1").orEmpty().ifBlank { "Player 1" })
                }
                var player2Name by remember {
                    mutableStateOf(prefs.getString("player2_name", "Player 2").orEmpty().ifBlank { "Player 2" })
                }
                var settings by remember {
                    val savedRule = prefs.getString("attack_rule", AttackRule.DEVELOPED_ONLY.name)
                    val savedTheme = prefs.getString("sound_theme", SoundTheme.CLASSIC_NOTEBOOK.name)
                    mutableStateOf(
                        GameSettings(
                            attackRule = runCatching { AttackRule.valueOf(savedRule.orEmpty()) }.getOrDefault(AttackRule.DEVELOPED_ONLY),
                            maxBookPages = prefs.getInt("max_book_pages", 200),
                            soundEnabled = prefs.getBoolean("sound_enabled", true),
                            hapticsEnabled = prefs.getBoolean("haptics_enabled", true),
                            soundTheme = runCatching { SoundTheme.valueOf(savedTheme.orEmpty()) }.getOrDefault(SoundTheme.CLASSIC_NOTEBOOK)
                        )
                    )
                }

                fun persistSettings(updated: GameSettings) {
                    settings = updated
                    prefs.edit()
                        .putString("attack_rule", updated.attackRule.name)
                        .putInt("max_book_pages", updated.maxBookPages)
                        .putBoolean("sound_enabled", updated.soundEnabled)
                        .putBoolean("haptics_enabled", updated.hapticsEnabled)
                        .putString("sound_theme", updated.soundTheme.name)
                        .apply()
                }
                var showRules by remember { mutableStateOf(false) }
                var showSettings by remember { mutableStateOf(false) }
                var showOnlineLobby by remember { mutableStateOf(false) }
                var serverUrl by remember {
                    mutableStateOf(
                        prefs.getString("relay_url", "https://book-shooter-relay.fly.dev")
                            .orEmpty()
                            .ifBlank { "https://book-shooter-relay.fly.dev" }
                    )
                }
                var onlineSession by remember { mutableStateOf<OnlineSession?>(null) }
                var matchId by remember { mutableStateOf(0) }
                var activeGameState by remember {
                    mutableStateOf(
                        GameEngine.createNewGame(player1Name, player2Name, selectedMode, settings)
                    )
                }

                // Keep audio manager synced with settings
                soundFx.soundEnabled = settings.soundEnabled
                soundFx.hapticsEnabled = settings.hapticsEnabled
                soundFx.soundTheme = settings.soundTheme

                if (!inGame) {
                    HomeScreen(
                        selectedMode = selectedMode,
                        player1Name = player1Name,
                        player2Name = player2Name,
                        onModeChange = { mode ->
                            selectedMode = mode
                            prefs.edit().putString("selected_mode", mode.name).apply()
                        },
                        onPlayer1NameChange = { name ->
                            player1Name = name
                            prefs.edit().putString("player1_name", name).apply()
                        },
                        onPlayer2NameChange = { name ->
                            player2Name = name
                            prefs.edit().putString("player2_name", name).apply()
                        },
                        onStartGame = {
                            if (selectedMode == GameMode.ONLINE) {
                                showOnlineLobby = true
                            } else {
                                onlineSession = null
                                matchId += 1
                                activeGameState = GameEngine.createNewGame(
                                    player1Name = player1Name,
                                    player2Name = player2Name,
                                    mode = selectedMode,
                                    settings = settings
                                )
                                inGame = true
                            }
                        },
                        onOpenRules = { showRules = true },
                        onOpenSettings = { showSettings = true }
                    )
                } else {
                    GameScreen(
                        matchId = matchId,
                        initialState = activeGameState.copy(settings = settings),
                        onlineSession = onlineSession,
                        soundFx = soundFx,
                        onStateChanged = { activeGameState = it },
                        onBackHome = {
                            onlineSession = null
                            inGame = false
                        },
                        onOpenRules = { showRules = true },
                        onOpenSettings = { showSettings = true },
                        onToggleSound = {
                            persistSettings(settings.copy(soundEnabled = !settings.soundEnabled))
                        },
                        onRestartMatch = {
                            matchId += 1
                            activeGameState = GameEngine.createNewGame(
                                player1Name = player1Name,
                                player2Name = player2Name,
                                mode = selectedMode,
                                settings = settings
                            )
                        }
                    )
                }

                if (showOnlineLobby) {
                    OnlineLobbyDialog(
                        initialServerUrl = serverUrl,
                        playerName = player1Name,
                        settings = settings,
                        onSaveServerUrl = { url ->
                            serverUrl = url
                            prefs.edit().putString("relay_url", url).apply()
                        },
                        onMatchReady = { session, snapshot ->
                            onlineSession = session
                            activeGameState = snapshot.state
                            matchId += 1
                            showOnlineLobby = false
                            inGame = true
                        },
                        onDismiss = { showOnlineLobby = false }
                    )
                }

                if (showRules) {
                    RulesDialog(onDismiss = { showRules = false })
                }
                if (showSettings) {
                    SettingsDialog(
                        settings = settings,
                        onUpdateSettings = { updated ->
                            persistSettings(updated)
                            activeGameState = activeGameState.copy(settings = updated)
                        },
                        onPreviewTheme = { theme ->
                            soundFx.playPreview(theme)
                        },
                        onDismiss = { showSettings = false }
                    )
                }
            }
        }
    }
}
