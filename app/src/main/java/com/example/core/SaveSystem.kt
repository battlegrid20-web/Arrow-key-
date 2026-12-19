package com.example.core

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Corruption-safe atomic JSON save system with backup copy.
 * Writes to a temp file, flushes, backs up the previous primary file, and atomically replaces primary.
 */
class SaveSystem(private val context: Context) {

    private val primaryFile: File get() = File(context.filesDir, "arrow_flow_save.json")
    private val backupFile: File get() = File(context.filesDir, "arrow_flow_save.bak.json")
    private val tempFile: File get() = File(context.filesDir, "arrow_flow_save.tmp.json")

    @Synchronized
    fun load(): SaveData {
        tryLoadFile(primaryFile)?.let { return it }
        tryLoadFile(backupFile)?.let { return it }
        return SaveData()
    }

    @Synchronized
    fun save(data: SaveData) {
        val json = toJson(data).toString()
        runCatching {
            tempFile.writeText(json, Charsets.UTF_8)
            if (primaryFile.exists()) {
                primaryFile.copyTo(backupFile, overwrite = true)
            }
            if (!tempFile.renameTo(primaryFile)) {
                tempFile.copyTo(primaryFile, overwrite = true)
                tempFile.delete()
            }
        }
    }

    private fun tryLoadFile(file: File): SaveData? {
        if (!file.exists()) return null
        return runCatching {
            val raw = file.readText(Charsets.UTF_8)
            if (raw.isBlank()) return null
            fromJson(JSONObject(raw))
        }.getOrNull()
    }

    private fun toJson(d: SaveData): JSONObject {
        val obj = JSONObject()
        obj.put("version", d.version)
        obj.put("currentLevel", d.currentLevel)
        obj.put("hintsRemaining", d.hintsRemaining)
        obj.put("undosRemaining", d.undosRemaining)
        obj.put("coins", d.coins)
        obj.put("soundEnabled", d.soundEnabled)
        obj.put("musicEnabled", d.musicEnabled)
        obj.put("vibrationEnabled", d.vibrationEnabled)
        obj.put("gridVisible", d.gridVisible)
        obj.put("colorBlindMode", d.colorBlindMode)
        obj.put("lineThicknessScale", d.lineThicknessScale.toDouble())
        obj.put("fontSizeScale", d.fontSizeScale.toDouble())
        obj.put("selectedThemeId", d.selectedThemeId)
        obj.put("languageCode", d.languageCode)
        obj.put("ageMode", d.ageMode)
        obj.put("streakDays", d.streakDays)
        obj.put("lastPlayedEpochDay", d.lastPlayedEpochDay)
        obj.put("weekCompletedDaysMask", d.weekCompletedDaysMask)
        obj.put("todayCompletedCount", d.todayCompletedCount)
        obj.put("todayEpochDay", d.todayEpochDay)
        obj.put("consentAccepted", d.consentAccepted)
        obj.put("zoomTooltipShown", d.zoomTooltipShown)
        obj.put("tutorialCompleted", d.tutorialCompleted)
        obj.put("adsRemoved", d.adsRemoved)
        obj.put("dailyBonusLastClaimedEpochDay", d.dailyBonusLastClaimedEpochDay)
        obj.put("leagueScore", d.leagueScore)
        obj.put("cloudPromptDismissedForLevel", d.cloudPromptDismissedForLevel)
        obj.put("bestCombo", d.bestCombo)
        obj.put("flawlessClears", d.flawlessClears)
        obj.put("sRankClears", d.sRankClears)
        obj.put("hardLevelsCleared", d.hardLevelsCleared)
        obj.put("bestEndlessStreak", d.bestEndlessStreak)
        obj.put("lastFreeSpinEpochDay", d.lastFreeSpinEpochDay)
        obj.put("totalSpins", d.totalSpins)
        obj.put("shieldsRemaining", d.shieldsRemaining)
        obj.put("missionEpochDay", d.missionEpochDay)
        obj.put("dailyFlawlessCount", d.dailyFlawlessCount)
        obj.put("dailyBestCombo", d.dailyBestCombo)
        obj.put("dailyEndlessClears", d.dailyEndlessClears)
        obj.put("dailySpinCount", d.dailySpinCount)
        obj.put("bestRushCleared", d.bestRushCleared)
        obj.put("bestRushScore", d.bestRushScore)

        val scoresObj = JSONObject()
        d.bestScores.forEach { (k, v) -> scoresObj.put(k.toString(), v) }
        obj.put("bestScores", scoresObj)

        val starsObj = JSONObject()
        d.bestStars.forEach { (k, v) -> starsObj.put(k.toString(), v) }
        obj.put("bestStars", starsObj)

        obj.put("unlockedThemes", JSONArray(d.unlockedThemes.toList()))
        obj.put("dailyChallengeCompletedDates", JSONArray(d.dailyChallengeCompletedDates.toList()))
        obj.put("unlockedAchievements", JSONArray(d.unlockedAchievements.toList()))
        obj.put("claimedMissionIds", JSONArray(d.claimedMissionIds.toList()))
        return obj
    }

    private fun fromJson(obj: JSONObject): SaveData {
        val scoresMap = HashMap<Int, Int>()
        obj.optJSONObject("bestScores")?.let { sObj ->
            val keys = sObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                k.toIntOrNull()?.let { lvl -> scoresMap[lvl] = sObj.optInt(k, 0) }
            }
        }

        val starsMap = HashMap<Int, Int>()
        obj.optJSONObject("bestStars")?.let { sObj ->
            val keys = sObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                k.toIntOrNull()?.let { lvl -> starsMap[lvl] = sObj.optInt(k, 1) }
            }
        }

        val themes = HashSet<String>()
        obj.optJSONArray("unlockedThemes")?.let { arr ->
            for (i in 0 until arr.length()) {
                arr.optString(i).takeIf { it.isNotBlank() }?.let { themes.add(it) }
            }
        }
        if (themes.isEmpty()) {
            themes.add("cream_classic")
            themes.add("sage_forest")
        }

        val dailyDates = HashSet<String>()
        obj.optJSONArray("dailyChallengeCompletedDates")?.let { arr ->
            for (i in 0 until arr.length()) {
                arr.optString(i).takeIf { it.isNotBlank() }?.let { dailyDates.add(it) }
            }
        }

        val achievements = HashSet<String>()
        obj.optJSONArray("unlockedAchievements")?.let { arr ->
            for (i in 0 until arr.length()) {
                arr.optString(i).takeIf { it.isNotBlank() }?.let { achievements.add(it) }
            }
        }

        val claimedMissions = HashSet<String>()
        obj.optJSONArray("claimedMissionIds")?.let { arr ->
            for (i in 0 until arr.length()) {
                arr.optString(i).takeIf { it.isNotBlank() }?.let { claimedMissions.add(it) }
            }
        }

        return SaveData(
            version = obj.optInt("version", SaveData.CURRENT_VERSION),
            currentLevel = obj.optInt("currentLevel", 1).coerceAtLeast(1),
            bestScores = scoresMap,
            bestStars = starsMap,
            hintsRemaining = obj.optInt("hintsRemaining", 3).coerceAtLeast(0),
            undosRemaining = obj.optInt("undosRemaining", 3).coerceAtLeast(0),
            coins = obj.optInt("coins", 100).coerceAtLeast(0),
            soundEnabled = obj.optBoolean("soundEnabled", true),
            musicEnabled = obj.optBoolean("musicEnabled", true),
            vibrationEnabled = obj.optBoolean("vibrationEnabled", true),
            gridVisible = obj.optBoolean("gridVisible", true),
            colorBlindMode = obj.optBoolean("colorBlindMode", false),
            lineThicknessScale = obj.optDouble("lineThicknessScale", 1.0).toFloat().coerceIn(0.75f, 1.5f),
            fontSizeScale = obj.optDouble("fontSizeScale", 1.0).toFloat().coerceIn(0.85f, 1.3f),
            selectedThemeId = obj.optString("selectedThemeId", "cream_classic"),
            unlockedThemes = themes,
            languageCode = obj.optString("languageCode", "en"),
            ageMode = AgeMode.fromId(obj.optString("ageMode", AgeMode.STANDARD.id)).id,
            streakDays = obj.optInt("streakDays", 0).coerceAtLeast(0),
            lastPlayedEpochDay = obj.optLong("lastPlayedEpochDay", -1L),
            weekCompletedDaysMask = obj.optInt("weekCompletedDaysMask", 0),
            todayCompletedCount = obj.optInt("todayCompletedCount", 0).coerceAtLeast(0),
            todayEpochDay = obj.optLong("todayEpochDay", -1L),
            consentAccepted = obj.optBoolean("consentAccepted", false),
            zoomTooltipShown = obj.optBoolean("zoomTooltipShown", false),
            tutorialCompleted = obj.optBoolean("tutorialCompleted", false),
            adsRemoved = false,
            dailyChallengeCompletedDates = dailyDates,
            dailyBonusLastClaimedEpochDay = obj.optLong("dailyBonusLastClaimedEpochDay", -1L),
            leagueScore = obj.optInt("leagueScore", 0).coerceAtLeast(0),
            cloudPromptDismissedForLevel = obj.optInt("cloudPromptDismissedForLevel", 0),
            unlockedAchievements = achievements,
            bestCombo = obj.optInt("bestCombo", 0).coerceAtLeast(0),
            flawlessClears = obj.optInt("flawlessClears", 0).coerceAtLeast(0),
            sRankClears = obj.optInt("sRankClears", 0).coerceAtLeast(0),
            hardLevelsCleared = obj.optInt("hardLevelsCleared", 0).coerceAtLeast(0),
            bestEndlessStreak = obj.optInt("bestEndlessStreak", 0).coerceAtLeast(0),
            lastFreeSpinEpochDay = obj.optLong("lastFreeSpinEpochDay", -1L),
            totalSpins = obj.optInt("totalSpins", 0).coerceAtLeast(0),
            shieldsRemaining = obj.optInt("shieldsRemaining", 1).coerceAtLeast(0),
            missionEpochDay = obj.optLong("missionEpochDay", -1L),
            dailyFlawlessCount = obj.optInt("dailyFlawlessCount", 0).coerceAtLeast(0),
            dailyBestCombo = obj.optInt("dailyBestCombo", 0).coerceAtLeast(0),
            dailyEndlessClears = obj.optInt("dailyEndlessClears", 0).coerceAtLeast(0),
            dailySpinCount = obj.optInt("dailySpinCount", 0).coerceAtLeast(0),
            claimedMissionIds = claimedMissions,
            bestRushCleared = obj.optInt("bestRushCleared", 0).coerceAtLeast(0),
            bestRushScore = obj.optInt("bestRushScore", 0).coerceAtLeast(0)
        )
    }
}
