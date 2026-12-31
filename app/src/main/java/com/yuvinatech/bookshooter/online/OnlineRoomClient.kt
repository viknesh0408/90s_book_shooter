package com.yuvinatech.bookshooter.online

import com.yuvinatech.bookshooter.game.AttackRule
import com.yuvinatech.bookshooter.game.CharacterStage
import com.yuvinatech.bookshooter.game.GameMode
import com.yuvinatech.bookshooter.game.GameSettings
import com.yuvinatech.bookshooter.game.GameState
import com.yuvinatech.bookshooter.game.LastTurnSummary
import com.yuvinatech.bookshooter.game.ODD_SLOTS
import com.yuvinatech.bookshooter.game.PlayerState
import com.yuvinatech.bookshooter.game.ShotEvent
import com.yuvinatech.bookshooter.game.TurnOutcomeType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class OnlineSession(
    val serverUrl: String,
    val roomCode: String,
    val token: String,
    val myPlayerIndex: Int
)

data class RoomSnapshot(
    val code: String,
    val status: String, // waiting, playing, finished
    val version: Int,
    val state: GameState,
    val playerIndex: Int? = null,
    val token: String? = null
)

object OnlineRoomClient {

    private fun normalizeBaseUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "http://$trimmed"
        }
    }

    suspend fun createRoom(
        serverUrl: String,
        playerName: String,
        settings: GameSettings
    ): Result<RoomSnapshot> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("playerName", playerName.trim().ifBlank { "Player 1" })
            put("attackRule", settings.attackRule.name)
            put("maxBookPages", settings.maxBookPages)
        }
        requestJson(
            url = "${normalizeBaseUrl(serverUrl)}/api/rooms",
            method = "POST",
            body = payload,
            localSettings = settings
        )
    }

    suspend fun joinRoom(
        serverUrl: String,
        code: String,
        playerName: String,
        settings: GameSettings
    ): Result<RoomSnapshot> = withContext(Dispatchers.IO) {
        val cleanCode = code.trim().uppercase()
        val payload = JSONObject().apply {
            put("playerName", playerName.trim().ifBlank { "Player 2" })
        }
        requestJson(
            url = "${normalizeBaseUrl(serverUrl)}/api/rooms/$cleanCode/join",
            method = "POST",
            body = payload,
            localSettings = settings
        )
    }

    suspend fun fetchRoom(
        serverUrl: String,
        code: String,
        settings: GameSettings
    ): Result<RoomSnapshot> = withContext(Dispatchers.IO) {
        val cleanCode = code.trim().uppercase()
        requestJson(
            url = "${normalizeBaseUrl(serverUrl)}/api/rooms/$cleanCode",
            method = "GET",
            body = null,
            localSettings = settings
        )
    }

    suspend fun sendAction(
        session: OnlineSession,
        type: String,
        shooterSlot: Int? = null,
        targetSlot: Int? = null,
        settings: GameSettings
    ): Result<RoomSnapshot> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("token", session.token)
            put("type", type)
            if (shooterSlot != null) {
                put("shooterSlot", shooterSlot)
                put("slot", shooterSlot)
            }
            if (targetSlot != null) put("targetSlot", targetSlot)
        }
        requestJson(
            url = "${normalizeBaseUrl(session.serverUrl)}/api/rooms/${session.roomCode}/action",
            method = "POST",
            body = payload,
            localSettings = settings
        )
    }

    private fun requestJson(
        url: String,
        method: String,
        body: JSONObject?,
        localSettings: GameSettings
    ): Result<RoomSnapshot> {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("Accept", "application/json")
                if (body != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                }
            }
            if (body != null) {
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(body.toString())
                    writer.flush()
                }
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val responseText = stream?.use {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readText()
            }.orEmpty()

            val json = if (responseText.isNotBlank()) JSONObject(responseText) else JSONObject()
            if (code !in 200..299) {
                val msg = json.optString("error", "Server error ($code)")
                Result.failure(IllegalStateException(msg))
            } else {
                Result.success(parseRoomSnapshot(json, localSettings))
            }
        } catch (t: Throwable) {
            Result.failure(
                IllegalStateException(
                    t.message ?: "Unable to reach relay server. Check URL & Wi-Fi."
                )
            )
        } finally {
            conn?.disconnect()
        }
    }

    private fun parseRoomSnapshot(json: JSONObject, localSettings: GameSettings): RoomSnapshot {
        val stateJson = json.getJSONObject("state")
        val playersArray = stateJson.getJSONArray("players")
        val players = (0 until playersArray.length()).map { idx ->
            val pObj = playersArray.getJSONObject(idx)
            val slotsObj = pObj.getJSONObject("slots")
            val slotMap = ODD_SLOTS.associateWith { slot ->
                val raw = slotsObj.optString(slot.toString(), CharacterStage.EMPTY.name)
                runCatching { CharacterStage.valueOf(raw) }.getOrDefault(CharacterStage.EMPTY)
            }
            PlayerState(
                id = pObj.optInt("id", idx),
                name = pObj.optString("name", "Player ${idx + 1}"),
                isAi = false,
                slots = slotMap,
                pagesFlipped = pObj.optInt("pagesFlipped", 0),
                evenRolls = pObj.optInt("evenRolls", 0),
                shotsFired = pObj.optInt("shotsFired", 0),
                eliminations = pObj.optInt("eliminations", 0)
            )
        }

        val ruleName = stateJson.optString("attackRule", localSettings.attackRule.name)
        val attackRule = runCatching { AttackRule.valueOf(ruleName) }.getOrDefault(localSettings.attackRule)
        val maxPages = stateJson.optInt("maxBookPages", localSettings.maxBookPages)

        val lt = stateJson.getJSONObject("lastTurn")
        val outcome = runCatching {
            TurnOutcomeType.valueOf(lt.optString("outcome", TurnOutcomeType.GAME_START.name))
        }.getOrDefault(TurnOutcomeType.GAME_START)

        val lastTurn = LastTurnSummary(
            actorName = lt.optString("actorName", ""),
            pageNumber = if (lt.isNull("pageNumber")) null else lt.optInt("pageNumber"),
            lastDigit = if (lt.isNull("lastDigit")) null else lt.optInt("lastDigit"),
            outcome = outcome,
            message = lt.optString("message", ""),
            slotAffected = if (lt.isNull("slotAffected")) null else lt.optInt("slotAffected")
        )

        val pendingShot = if (stateJson.isNull("pendingShot")) {
            null
        } else {
            val s = stateJson.getJSONObject("pendingShot")
            val fallbackSlot = s.optInt("slotNumber", 1)
            ShotEvent(
                id = s.optLong("id", 0L),
                shooterIndex = s.optInt("shooterIndex", 0),
                targetIndex = s.optInt("targetIndex", 1),
                shooterSlot = s.optInt("shooterSlot", fallbackSlot),
                targetSlot = s.optInt("targetSlot", fallbackSlot)
            )
        }

        val gameState = GameState(
            players = players,
            currentPlayerIndex = stateJson.optInt("currentPlayerIndex", 0),
            mode = GameMode.ONLINE,
            settings = localSettings.copy(attackRule = attackRule, maxBookPages = maxPages),
            turnNumber = stateJson.optInt("turnNumber", 1),
            lastPageOpened = if (stateJson.isNull("lastPageOpened")) null else stateJson.optInt("lastPageOpened"),
            lastDigit = if (stateJson.isNull("lastDigit")) null else stateJson.optInt("lastDigit"),
            highlightedSlot = if (stateJson.isNull("highlightedSlot")) null else stateJson.optInt("highlightedSlot"),
            winnerIndex = if (stateJson.isNull("winnerIndex")) null else stateJson.optInt("winnerIndex"),
            lastTurn = lastTurn,
            pendingShot = pendingShot,
            eventCounter = stateJson.optLong("eventCounter", 0L)
        )

        return RoomSnapshot(
            code = json.getString("code"),
            status = json.optString("status", "waiting"),
            version = json.optInt("version", 1),
            state = gameState,
            playerIndex = if (json.has("playerIndex") && !json.isNull("playerIndex")) json.getInt("playerIndex") else null,
            token = if (json.has("token") && !json.isNull("token")) json.getString("token") else null
        )
    }
}
