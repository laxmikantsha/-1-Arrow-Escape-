package com.laxmikantsah.arrowescape.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.laxmikantsah.arrowescape.game.DifficultyTier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private const val PROGRESS_STORE_NAME = "arrow_escape_progress"

private val Context.progressDataStore: DataStore<Preferences> by preferencesDataStore(
    name = PROGRESS_STORE_NAME,
    produceMigrations = { context ->
        listOf(SharedPreferencesMigration(context, PROGRESS_STORE_NAME))
    }
)

/**
 * Per-level completion and failure record stored locally.
 */
data class LevelRecord(
    val stars: Int = 0,
    val bestTimeMs: Long? = null,
    val bestMoves: Int? = null,
    val skipped: Boolean = false,
    val failedAttempts: Int = 0
)

/**
 * Persistent player progression and achievement statistics.
 */
data class PlayerProgress(
    val maxUnlockedLevel: Int = 1,
    val levelRecords: Map<Int, LevelRecord> = emptyMap(),
    val dailyStreak: Int = 0,
    val dailyLastDate: String? = null,
    val dailyLastWon: Boolean = false,
    val totalCleared: Int = 0,
    val totalPlayTimeMs: Long = 0L,
    val challengingCleared: Int = 0
) {
    /** Total stars collected across all campaign levels. */
    val totalStars: Int
        get() = levelRecords.values.sumOf { it.stars }

    /** Count of campaign levels genuinely cleared (at least 1 star). */
    val levelsClearedCount: Int
        get() = levelRecords.values.count { it.stars > 0 }

    /** Number of campaign levels cleared with 3 stars. */
    val threeStarCount: Int
        get() = levelRecords.values.count { it.stars == 3 }

    /** Fastest clear time across any campaign level, or null if none cleared yet. */
    val bestAnyLevelTimeMs: Long?
        get() = levelRecords.values.mapNotNull { it.bestTimeMs }.minOrNull()

    /** Highest unlocked tier title for display on Home stats. */
    val bestTierTitle: String
        get() = DifficultyTier.forLevel(maxUnlockedLevel).title

    /** Returns failed attempt count recorded for [levelNumber]. */
    fun failedAttemptsForLevel(levelNumber: Int): Int =
        levelRecords[levelNumber]?.failedAttempts ?: 0

    /** Returns true if today's Daily puzzle ([todayDateKey]) has already been played. */
    fun isDailyPlayedToday(todayDateKey: String): Boolean =
        dailyLastDate == todayDateKey

    /** Returns true if [tier] is unlocked based on [maxUnlockedLevel]. */
    fun isTierUnlocked(tier: DifficultyTier): Boolean =
        maxUnlockedLevel >= tier.startLevelNumber

    /** Total stars earned within [tier]. */
    fun starsForTier(tier: DifficultyTier): Int {
        var sum = 0
        for (lvl in tier.startLevelNumber..tier.endLevelNumber) {
            sum += levelRecords[lvl]?.stars ?: 0
        }
        return sum
    }

    /** Count of cleared levels within [tier]. */
    fun clearedCountForTier(tier: DifficultyTier): Int {
        var count = 0
        for (lvl in tier.startLevelNumber..tier.endLevelNumber) {
            if ((levelRecords[lvl]?.stars ?: 0) > 0) {
                count++
            }
        }
        return count
    }
}

/**
 * App-private Jetpack DataStore persistence for campaign progress, best times,
 * failed attempts, and daily streaks.
 */
class ProgressRepository(context: Context) {

    private val dataStore: DataStore<Preferences> = context.applicationContext.progressDataStore
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _progress = MutableStateFlow(PlayerProgress())
    val progress: StateFlow<PlayerProgress> = _progress.asStateFlow()

    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    @Volatile
    private var localMutationOccurred = false

    init {
        ioScope.launch {
            val prefs = dataStore.data
                .catch { exception ->
                    if (exception is IOException) {
                        emit(emptyPreferences())
                    } else {
                        throw exception
                    }
                }
                .first()
            if (!localMutationOccurred) {
                val raw = prefs[KEY_PROGRESS_JSON]
                if (raw != null) {
                    _progress.value = runCatching { deserialize(raw) }.getOrDefault(PlayerProgress())
                }
            }
            _isLoaded.value = true
        }
    }

    /** Records a campaign level victory, updates play time, and unlocks the next level. */
    fun recordCampaignWin(
        levelNumber: Int,
        stars: Int,
        timeMs: Long,
        moves: Int,
        arrowsClearedInRun: Int
    ) {
        val current = _progress.value
        val existing = current.levelRecords[levelNumber]
        val updatedRecord = LevelRecord(
            stars = maxOf(existing?.stars ?: 0, stars.coerceIn(1, 3)),
            bestTimeMs = listOfNotNull(existing?.bestTimeMs, timeMs).minOrNull(),
            bestMoves = listOfNotNull(existing?.bestMoves, moves).minOrNull(),
            skipped = false,
            failedAttempts = existing?.failedAttempts ?: 0
        )
        val newMap = current.levelRecords.toMutableMap().apply {
            put(levelNumber, updatedRecord)
        }
        val nextUnlocked = if (levelNumber >= current.maxUnlockedLevel) {
            (levelNumber + 1).coerceAtMost(DifficultyTier.TOTAL_CAMPAIGN_LEVELS)
        } else {
            current.maxUnlockedLevel
        }
        updateAndSave(
            current.copy(
                maxUnlockedLevel = nextUnlocked,
                levelRecords = newMap,
                totalCleared = current.totalCleared + arrowsClearedInRun,
                totalPlayTimeMs = current.totalPlayTimeMs + timeMs.coerceAtLeast(0L)
            )
        )
    }

    /** Records a failed campaign attempt (loss or deadlock) and accumulates play time. */
    fun recordCampaignFailure(
        levelNumber: Int,
        timeMs: Long,
        arrowsClearedInRun: Int
    ) {
        val current = _progress.value
        val existing = current.levelRecords[levelNumber]
        val updatedRecord = (existing ?: LevelRecord()).copy(
            failedAttempts = (existing?.failedAttempts ?: 0) + 1
        )
        val newMap = current.levelRecords.toMutableMap().apply {
            put(levelNumber, updatedRecord)
        }
        updateAndSave(
            current.copy(
                levelRecords = newMap,
                totalCleared = current.totalCleared + arrowsClearedInRun,
                totalPlayTimeMs = current.totalPlayTimeMs + timeMs.coerceAtLeast(0L)
            )
        )
    }

    /**
     * Marks [levelNumber] as unlocked-not-cleared (0 stars unless already cleared),
     * unlocks [levelNumber] + 1, and persists immediately to DataStore.
     */
    fun unlockNextLevel(levelNumber: Int, timeMs: Long = 0L, arrowsClearedInRun: Int = 0) {
        val current = _progress.value
        val existing = current.levelRecords[levelNumber]
        val updatedRecord = if (existing != null && existing.stars > 0) {
            existing
        } else {
            (existing ?: LevelRecord()).copy(
                stars = 0,
                skipped = false
            )
        }
        val newMap = current.levelRecords.toMutableMap().apply {
            put(levelNumber, updatedRecord)
        }
        val targetNext = (levelNumber + 1).coerceAtMost(DifficultyTier.TOTAL_CAMPAIGN_LEVELS)
        updateAndSave(
            current.copy(
                maxUnlockedLevel = maxOf(current.maxUnlockedLevel, targetNext),
                levelRecords = newMap,
                totalCleared = current.totalCleared + arrowsClearedInRun,
                totalPlayTimeMs = current.totalPlayTimeMs + timeMs.coerceAtLeast(0L)
            )
        )
    }

    /** Marks a campaign level as skipped (0 stars) and unlocks the next level. */
    fun recordCampaignSkip(levelNumber: Int, arrowsClearedInRun: Int, timeMs: Long = 0L) {
        val current = _progress.value
        val existing = current.levelRecords[levelNumber]
        val updatedRecord = if (existing != null && existing.stars > 0) {
            existing
        } else {
            LevelRecord(
                stars = 0,
                bestTimeMs = existing?.bestTimeMs,
                bestMoves = existing?.bestMoves,
                skipped = true,
                failedAttempts = existing?.failedAttempts ?: 0
            )
        }
        val newMap = current.levelRecords.toMutableMap().apply {
            put(levelNumber, updatedRecord)
        }
        val nextUnlocked = if (levelNumber >= current.maxUnlockedLevel) {
            (levelNumber + 1).coerceAtMost(DifficultyTier.TOTAL_CAMPAIGN_LEVELS)
        } else {
            current.maxUnlockedLevel
        }
        updateAndSave(
            current.copy(
                maxUnlockedLevel = nextUnlocked,
                levelRecords = newMap,
                totalCleared = current.totalCleared + arrowsClearedInRun,
                totalPlayTimeMs = current.totalPlayTimeMs + timeMs.coerceAtLeast(0L)
            )
        )
    }

    /** Adds elapsed play time when exiting a session without clearing. */
    fun addPlayTime(timeMs: Long, arrowsClearedInRun: Int = 0) {
        if (timeMs <= 0L && arrowsClearedInRun <= 0) return
        val current = _progress.value
        updateAndSave(
            current.copy(
                totalCleared = current.totalCleared + arrowsClearedInRun.coerceAtLeast(0),
                totalPlayTimeMs = current.totalPlayTimeMs + timeMs.coerceAtLeast(0L)
            )
        )
    }

    /** Records completion of an Endless Zen round. */
    fun recordEndlessClear(arrowsClearedInRun: Int, timeMs: Long = 0L) {
        val current = _progress.value
        updateAndSave(
            current.copy(
                totalCleared = current.totalCleared + arrowsClearedInRun,
                totalPlayTimeMs = current.totalPlayTimeMs + timeMs.coerceAtLeast(0L)
            )
        )
    }

    /** Records completion of a Challenging Phase round. */
    fun recordChallengingClear(arrowsClearedInRun: Int, timeMs: Long = 0L) {
        val current = _progress.value
        updateAndSave(
            current.copy(
                totalCleared = current.totalCleared + arrowsClearedInRun,
                totalPlayTimeMs = current.totalPlayTimeMs + timeMs.coerceAtLeast(0L),
                challengingCleared = current.challengingCleared + 1
            )
        )
    }

    /** Records the single daily challenge attempt for [dateKey] (yyyyMMdd). */
    fun recordDailyResult(dateKey: String, won: Boolean, arrowsClearedInRun: Int, timeMs: Long = 0L) {
        val current = _progress.value
        val newStreak = if (won) {
            if (current.dailyLastDate != null &&
                current.dailyLastWon &&
                isYesterday(current.dailyLastDate, dateKey)
            ) {
                current.dailyStreak + 1
            } else if (current.dailyLastDate == dateKey && current.dailyLastWon) {
                current.dailyStreak
            } else {
                1
            }
        } else {
            0
        }
        updateAndSave(
            current.copy(
                dailyStreak = newStreak,
                dailyLastDate = dateKey,
                dailyLastWon = won,
                totalCleared = current.totalCleared + arrowsClearedInRun,
                totalPlayTimeMs = current.totalPlayTimeMs + timeMs.coerceAtLeast(0L)
            )
        )
    }

    /** Clears all saved campaign and daily progress. */
    fun resetProgress() {
        updateAndSave(PlayerProgress())
    }

    private fun updateAndSave(updated: PlayerProgress) {
        localMutationOccurred = true
        _progress.value = updated
        val serialized = serialize(updated)
        ioScope.launch {
            dataStore.edit { prefs ->
                prefs[KEY_PROGRESS_JSON] = serialized
            }
        }
    }

    private fun serialize(progress: PlayerProgress): String {
        val root = JSONObject()
        root.put("maxUnlockedLevel", progress.maxUnlockedLevel)
        root.put("dailyStreak", progress.dailyStreak)
        root.put("dailyLastDate", progress.dailyLastDate ?: JSONObject.NULL)
        root.put("dailyLastWon", progress.dailyLastWon)
        root.put("totalCleared", progress.totalCleared)
        root.put("totalPlayTimeMs", progress.totalPlayTimeMs)
        root.put("challengingCleared", progress.challengingCleared)

        val levelsObj = JSONObject()
        for ((lvl, rec) in progress.levelRecords) {
            val item = JSONObject()
            item.put("stars", rec.stars)
            if (rec.bestTimeMs != null) item.put("bestTimeMs", rec.bestTimeMs)
            if (rec.bestMoves != null) item.put("bestMoves", rec.bestMoves)
            item.put("skipped", rec.skipped)
            item.put("failedAttempts", rec.failedAttempts)
            levelsObj.put(lvl.toString(), item)
        }
        root.put("levels", levelsObj)
        return root.toString()
    }

    private fun deserialize(raw: String): PlayerProgress {
        val root = JSONObject(raw)
        val maxUnlocked = root.optInt("maxUnlockedLevel", 1)
            .coerceIn(1, DifficultyTier.TOTAL_CAMPAIGN_LEVELS)
        val dailyStreak = root.optInt("dailyStreak", 0).coerceAtLeast(0)
        val dailyLastDate = if (root.isNull("dailyLastDate")) {
            null
        } else {
            root.optString("dailyLastDate", "").ifBlank { null }
        }
        val dailyLastWon = root.optBoolean("dailyLastWon", false)
        val totalCleared = root.optInt("totalCleared", 0).coerceAtLeast(0)
        val totalPlayTimeMs = root.optLong("totalPlayTimeMs", 0L).coerceAtLeast(0L)
        val challengingCleared = root.optInt("challengingCleared", 0).coerceAtLeast(0)

        val map = mutableMapOf<Int, LevelRecord>()
        val levelsObj = root.optJSONObject("levels")
        if (levelsObj != null) {
            val keys = levelsObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val lvl = key.toIntOrNull() ?: continue
                val item = levelsObj.optJSONObject(key) ?: continue
                map[lvl] = LevelRecord(
                    stars = item.optInt("stars", 0).coerceIn(0, 3),
                    bestTimeMs = if (item.has("bestTimeMs")) item.getLong("bestTimeMs") else null,
                    bestMoves = if (item.has("bestMoves")) item.getInt("bestMoves") else null,
                    skipped = item.optBoolean("skipped", false),
                    failedAttempts = item.optInt("failedAttempts", 0).coerceAtLeast(0)
                )
            }
        }

        return PlayerProgress(
            maxUnlockedLevel = maxUnlocked,
            levelRecords = map,
            dailyStreak = dailyStreak,
            dailyLastDate = dailyLastDate,
            dailyLastWon = dailyLastWon,
            totalCleared = totalCleared,
            totalPlayTimeMs = totalPlayTimeMs,
            challengingCleared = challengingCleared
        )
    }

    companion object {
        private val KEY_PROGRESS_JSON = stringPreferencesKey("progress_json")

        /** Returns today's date formatted as yyyyMMdd. */
        fun todayDateKey(): String {
            val fmt = SimpleDateFormat("yyyyMMdd", Locale.US)
            return fmt.format(Calendar.getInstance().time)
        }

        private fun isYesterday(previousKey: String, currentKey: String): Boolean {
            return try {
                val fmt = SimpleDateFormat("yyyyMMdd", Locale.US)
                val prevDate = fmt.parse(previousKey) ?: return false
                val currDate = fmt.parse(currentKey) ?: return false
                val cal = Calendar.getInstance().apply {
                    time = prevDate
                    add(Calendar.DAY_OF_YEAR, 1)
                }
                fmt.format(cal.time) == fmt.format(currDate)
            } catch (_: Exception) {
                false
            }
        }
    }
}
