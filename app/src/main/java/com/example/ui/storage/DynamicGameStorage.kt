package com.example.ui.storage

import android.content.Context
import com.example.admin.model.GameConfig
import com.example.firebase.FirebaseServiceBridge
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class DailyGameStats(
    val dateKey: String = "",
    val uniquePlayersCount: Int = 0,
    val totalRounds: Int = 0,
    val totalWageredDiamonds: Long = 0L,
    val totalWonDiamonds: Long = 0L,
    val houseNetDiamonds: Long = 0L
)

object DynamicGameStorage {
    private const val PREF_NAME = "priya_dynamic_games_v1"
    private const val KEY_GAMES = "games_json"
    private const val KEY_DAILY_STATS = "daily_game_stats_json"

    private val LEGACY_FAKE_GAME_IDS = setOf(
        "game_teen_patti",
        "game_fruit_loop",
        "game_roulette",
        "game_lucky_777",
        "game_wheel_fortune"
    )

    // Zero hardcoded/fake mini-games: games only appear when Owner configures a real URL game.
    val defaultGames: List<GameConfig> = emptyList()

    private val _gamesFlow = MutableStateFlow(defaultGames)
    val gamesFlow: StateFlow<List<GameConfig>> = _gamesFlow.asStateFlow()

    private val _statsFlow = MutableStateFlow(DailyGameStats(dateKey = todayDhakaDateKey()))
    val statsFlow: StateFlow<DailyGameStats> = _statsFlow.asStateFlow()

    fun todayDhakaDateKey(nowMs: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("Asia/Dhaka")
        return sdf.format(Date(nowMs))
    }

    fun hasValidGameUrl(url: String): Boolean {
        val trimmed = url.trim()
        return trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
    }

    private fun isLegacyFakeWithoutUrl(gameId: String, gameUrl: String): Boolean {
        return gameId in LEGACY_FAKE_GAME_IDS && !hasValidGameUrl(gameUrl)
    }

    @Synchronized
    fun getGames(context: Context): List<GameConfig> {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_GAMES, null)
        var cleanedLegacy = false
        val parsed = if (raw.isNullOrBlank()) {
            defaultGames
        } else {
            runCatching {
                val array = JSONArray(raw)
                val list = buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.getJSONObject(i)
                        val gameId = obj.optString("gameId").trim()
                        val gameUrl = obj.optString("gameUrl", "").trim()
                        if (gameId.isBlank()) continue
                        if (isLegacyFakeWithoutUrl(gameId, gameUrl)) {
                            cleanedLegacy = true
                            continue
                        }
                        add(
                            GameConfig(
                                gameId = gameId,
                                title = obj.optString("title", "Game"),
                                isEnabled = obj.optBoolean("isEnabled", true),
                                houseRtpPercent = obj.optDouble("houseRtpPercent", 65.0).coerceIn(5.0, 99.0),
                                minBet = obj.optLong("minBet", 20L).coerceAtLeast(1L),
                                maxBet = obj.optLong("maxBet", 100_000L).coerceAtLeast(10L),
                                iconUrl = obj.optString("iconUrl", ""),
                                gameUrl = gameUrl,
                                screenHeightFraction = obj.optDouble("screenHeightFraction", 0.78).toFloat().coerceIn(0.45f, 0.95f),
                                isCustom = obj.optBoolean("isCustom", true)
                            )
                        )
                    }
                }
                list
            }.getOrDefault(defaultGames)
        }
        if (cleanedLegacy) {
            persistList(context, parsed)
        } else {
            _gamesFlow.value = parsed
        }
        return parsed
    }

    @Synchronized
    fun saveGame(context: Context, game: GameConfig): List<GameConfig> {
        val current = getGames(context).toMutableList()
        val persistedIcon = if (game.iconUrl.startsWith("content://")) {
            DynamicBannerStorage.copyUriToInternalStorage(context, game.iconUrl, "game_icon")
        } else {
            game.iconUrl.trim()
        }
        val normalized = game.copy(
            title = game.title.trim().ifBlank { "Custom Game" },
            houseRtpPercent = game.houseRtpPercent.coerceIn(5.0, 99.0),
            minBet = game.minBet.coerceAtLeast(1L),
            maxBet = game.maxBet.coerceAtLeast(game.minBet.coerceAtLeast(1L)),
            iconUrl = persistedIcon,
            gameUrl = game.gameUrl.trim(),
            screenHeightFraction = game.screenHeightFraction.coerceIn(0.45f, 0.95f)
        )
        val idx = current.indexOfFirst { it.gameId == normalized.gameId }
        if (idx >= 0) {
            current[idx] = normalized
        } else {
            current.add(normalized)
        }
        persistList(context, current)
        return current
    }

    @Synchronized
    fun deleteGame(context: Context, gameId: String): List<GameConfig> {
        val updated = getGames(context).filterNot { it.gameId == gameId }
        persistList(context, updated)
        return updated
    }

    @Synchronized
    fun replaceFromRemote(context: Context, remoteGames: List<GameConfig>): List<GameConfig> {
        val validRemote = remoteGames.filterNot { isLegacyFakeWithoutUrl(it.gameId, it.gameUrl) }
        if (validRemote.isEmpty()) return getGames(context)
        val byId = getGames(context).associateBy { it.gameId }.toMutableMap()
        validRemote.forEach { rg ->
            byId[rg.gameId] = rg.copy(
                houseRtpPercent = rg.houseRtpPercent.coerceIn(5.0, 99.0),
                screenHeightFraction = rg.screenHeightFraction.coerceIn(0.45f, 0.95f),
                gameUrl = rg.gameUrl.trim()
            )
        }
        val merged = byId.values.toList()
        persistList(context, merged)
        return merged
    }

    @Synchronized
    fun resetToDefaults(context: Context): List<GameConfig> {
        persistList(context, defaultGames)
        return defaultGames
    }

    // -------------------------------------------------------------------------
    // Daily Game Stats Telemetry (Asia/Dhaka Day Reset)
    // -------------------------------------------------------------------------

    @Synchronized
    fun getDailyStats(context: Context, nowMs: Long = System.currentTimeMillis()): DailyGameStats {
        val today = todayDhakaDateKey(nowMs)
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_DAILY_STATS, null)
        val parsed = if (raw.isNullOrBlank()) {
            DailyGameStats(dateKey = today)
        } else {
            runCatching {
                val obj = JSONObject(raw)
                val storedDate = obj.optString("dateKey", "")
                if (storedDate != today) {
                    DailyGameStats(dateKey = today)
                } else {
                    val playersArr = obj.optJSONArray("playerUids") ?: JSONArray()
                    val wagered = obj.optLong("totalWageredDiamonds", 0L).coerceAtLeast(0L)
                    val won = obj.optLong("totalWonDiamonds", 0L).coerceAtLeast(0L)
                    DailyGameStats(
                        dateKey = today,
                        uniquePlayersCount = playersArr.length(),
                        totalRounds = obj.optInt("totalRounds", 0).coerceAtLeast(0),
                        totalWageredDiamonds = wagered,
                        totalWonDiamonds = won,
                        houseNetDiamonds = wagered - won
                    )
                }
            }.getOrDefault(DailyGameStats(dateKey = today))
        }
        _statsFlow.value = parsed
        return parsed
    }

    @Synchronized
    fun recordGameBet(
        context: Context,
        userId: String,
        gameId: String,
        betDiamonds: Long,
        nowMs: Long = System.currentTimeMillis()
    ): DailyGameStats {
        if (betDiamonds <= 0L) return getDailyStats(context, nowMs)
        return mutateDailyStats(context, nowMs) { players, rounds, wagered, won ->
            if (userId.isNotBlank()) players.add(userId.trim())
            StatsAccumulator(
                players = players,
                rounds = rounds + 1,
                wagered = wagered + betDiamonds,
                won = won
            )
        }
    }

    @Synchronized
    fun recordGameWin(
        context: Context,
        userId: String,
        gameId: String,
        winDiamonds: Long,
        nowMs: Long = System.currentTimeMillis()
    ): DailyGameStats {
        if (winDiamonds <= 0L) return getDailyStats(context, nowMs)
        return mutateDailyStats(context, nowMs) { players, rounds, wagered, won ->
            if (userId.isNotBlank()) players.add(userId.trim())
            StatsAccumulator(
                players = players,
                rounds = rounds,
                wagered = wagered,
                won = won + winDiamonds
            )
        }
    }

    @Synchronized
    fun recordGameRound(
        context: Context,
        userId: String,
        gameId: String,
        betDiamonds: Long,
        winDiamonds: Long,
        nowMs: Long = System.currentTimeMillis()
    ): DailyGameStats {
        val safeBet = betDiamonds.coerceAtLeast(0L)
        val safeWin = winDiamonds.coerceAtLeast(0L)
        return mutateDailyStats(context, nowMs) { players, rounds, wagered, won ->
            if (userId.isNotBlank()) players.add(userId.trim())
            StatsAccumulator(
                players = players,
                rounds = rounds + 1,
                wagered = wagered + safeBet,
                won = won + safeWin
            )
        }
    }

    @Synchronized
    fun resetDailyStatsForTesting(context: Context) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_DAILY_STATS)
            .apply()
        _statsFlow.value = DailyGameStats(dateKey = todayDhakaDateKey())
    }

    private data class StatsAccumulator(
        val players: MutableSet<String>,
        val rounds: Int,
        val wagered: Long,
        val won: Long
    )

    private fun mutateDailyStats(
        context: Context,
        nowMs: Long,
        mutator: (MutableSet<String>, Int, Long, Long) -> StatsAccumulator
    ): DailyGameStats {
        val today = todayDhakaDateKey(nowMs)
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val players = linkedSetOf<String>()
        var rounds = 0
        var wagered = 0L
        var won = 0L

        val raw = prefs.getString(KEY_DAILY_STATS, null)
        if (!raw.isNullOrBlank()) {
            runCatching {
                val obj = JSONObject(raw)
                if (obj.optString("dateKey", "") == today) {
                    val arr = obj.optJSONArray("playerUids") ?: JSONArray()
                    for (i in 0 until arr.length()) {
                        val uid = arr.optString(i).trim()
                        if (uid.isNotBlank()) players.add(uid)
                    }
                    rounds = obj.optInt("totalRounds", 0).coerceAtLeast(0)
                    wagered = obj.optLong("totalWageredDiamonds", 0L).coerceAtLeast(0L)
                    won = obj.optLong("totalWonDiamonds", 0L).coerceAtLeast(0L)
                }
            }
        }

        val updatedAcc = mutator(players, rounds, wagered, won)
        val playersJson = JSONArray()
        updatedAcc.players.forEach { playersJson.put(it) }

        val outObj = JSONObject().apply {
            put("dateKey", today)
            put("playerUids", playersJson)
            put("totalRounds", updatedAcc.rounds)
            put("totalWageredDiamonds", updatedAcc.wagered)
            put("totalWonDiamonds", updatedAcc.won)
        }
        prefs.edit().putString(KEY_DAILY_STATS, outObj.toString()).apply()

        val result = DailyGameStats(
            dateKey = today,
            uniquePlayersCount = updatedAcc.players.size,
            totalRounds = updatedAcc.rounds,
            totalWageredDiamonds = updatedAcc.wagered,
            totalWonDiamonds = updatedAcc.won,
            houseNetDiamonds = updatedAcc.wagered - updatedAcc.won
        )
        _statsFlow.value = result

        runCatching {
            if (FirebaseServiceBridge.hasSignedInFirebaseUser(context)) {
                FirebaseServiceBridge.writeRtdbNode(
                    context = context,
                    path = "game_daily_stats/$today",
                    data = mapOf(
                        "dateKey" to today,
                        "uniquePlayersCount" to result.uniquePlayersCount,
                        "totalRounds" to result.totalRounds,
                        "totalWageredDiamonds" to result.totalWageredDiamonds,
                        "totalWonDiamonds" to result.totalWonDiamonds,
                        "houseNetDiamonds" to result.houseNetDiamonds,
                        "updatedAt" to System.currentTimeMillis()
                    )
                )
            }
        }
        return result
    }

    private fun persistList(context: Context, games: List<GameConfig>) {
        val array = JSONArray()
        games.forEach { g ->
            array.put(
                JSONObject().apply {
                    put("gameId", g.gameId)
                    put("title", g.title)
                    put("isEnabled", g.isEnabled)
                    put("houseRtpPercent", g.houseRtpPercent)
                    put("minBet", g.minBet)
                    put("maxBet", g.maxBet)
                    put("iconUrl", g.iconUrl)
                    put("gameUrl", g.gameUrl)
                    put("screenHeightFraction", g.screenHeightFraction.toDouble())
                    put("isCustom", g.isCustom)
                }
            )
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_GAMES, array.toString())
            .apply()
        _gamesFlow.value = games
    }
}
