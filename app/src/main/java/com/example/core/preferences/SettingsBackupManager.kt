package com.example.core.preferences

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Exports and restores app settings as a portable JSON file via Android SAF.
 * Strictly EXCLUDES passwords, usernames, server/M3U URLs, account tokens, and parental PIN hashes.
 */
object SettingsBackupManager {
    private const val BACKUP_FORMAT_VERSION = 1
    private const val MAX_BACKUP_BYTES = 512 * 1024 // 512 KB cap

    private val allowedLockKeys = setOf(
        LOCK_KEY_LIVE_TV,
        LOCK_KEY_MOVIES,
        LOCK_KEY_SERIES,
        LOCK_KEY_FAVORITES,
        LOCK_KEY_SEARCH,
    )

    fun buildBackupJson(state: AppPrefsState): String {
        val root = JSONObject()
        root.put("app", "RahaalTv")
        root.put("backupVersion", BACKUP_FORMAT_VERSION)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("credentialsIncluded", false)

        val settings = JSONObject().apply {
            put("languageCode", state.languageCode)
            put("streamFormat", state.streamFormat.ext)
            put("aspectRatioMode", state.aspectRatioMode.name)
            put("showLogos", state.showLogos)
            put("lowEndMode", state.lowEndMode)
            put("colorRedAction", state.colorRedAction.name)
            put("colorGreenAction", state.colorGreenAction.name)
            put("colorYellowAction", state.colorYellowAction.name)
            put("colorBlueAction", state.colorBlueAction.name)
            put("bufferPreset", state.bufferPreset.name)
            put("decoderMode", state.decoderMode.name)
            put("subtitleSize", state.subtitleSize.name)
            put("autoNextEpisode", state.autoNextEpisode)
            put("skipIntroSeconds", state.skipIntroSeconds)
            put("themeMode", state.themeMode.name)
            put("accentColor", state.accentColor.name)
            put("fontScalePreset", state.fontScalePreset.name)
            put("catalogViewMode", state.catalogViewMode.name)
            put("simpleHomeMode", state.simpleHomeMode)
            put("showClockOverlay", state.showClockOverlay)
            put("openLastChannelOnLaunch", state.openLastChannelOnLaunch)
            put("kidsMode", state.kidsMode)
            put("lockSettings", state.lockSettings)
            put("lockedSections", JSONArray(state.lockedSections.filter { it in allowedLockKeys }))
            put("favoriteGroups", JSONArray(state.favoriteGroups))
            put("searchHistory", JSONArray(state.searchHistory))
            val profilesArr = JSONArray()
            state.profiles.forEach { p ->
                profilesArr.put(
                    JSONObject()
                        .put("id", p.id)
                        .put("name", p.name)
                        .put("colorIndex", p.colorIndex)
                        .put("isKids", p.isKids)
                )
            }
            put("profiles", profilesArr)
        }
        root.put("settings", settings)
        return root.toString(2)
    }

    suspend fun exportToUri(context: Context, uri: Uri, state: AppPrefsState): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = buildBackupJson(state).toByteArray(Charsets.UTF_8)
                val out = context.contentResolver.openOutputStream(uri)
                    ?: error("Unable to open output file")
                out.use { it.write(payload) }
            }
        }

    suspend fun importFromUri(context: Context, uri: Uri): Result<AppPreferences.RestoredSafePrefs> =
        withContext(Dispatchers.IO) {
            runCatching {
                val stream = context.contentResolver.openInputStream(uri)
                    ?: error("Unable to open backup file")
                val bytes = stream.use { it.readBytesBounded(MAX_BACKUP_BYTES) }
                parseBackupJson(bytes.toString(Charsets.UTF_8))
            }
        }

    internal fun parseBackupJson(raw: String): AppPreferences.RestoredSafePrefs {
        val root = JSONObject(raw)
        val appName = root.optString("app")
        require(appName == "RahaalTv") { "Invalid backup file format" }
        val s = root.getJSONObject("settings")

        val favGroups = s.optJSONArray("favoriteGroups")?.let { arr ->
            (0 until arr.length()).mapNotNull { arr.optString(it).trim().take(28).takeIf(String::isNotEmpty) }
        }
        val history = s.optJSONArray("searchHistory")?.let { arr ->
            (0 until arr.length()).mapNotNull { arr.optString(it).trim().take(80).takeIf(String::isNotEmpty) }
        }
        val locked = s.optJSONArray("lockedSections")?.let { arr ->
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { k -> k in allowedLockKeys } }.toSet()
        }
        val profiles = s.optJSONArray("profiles")?.let { arr ->
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val id = obj.optString("id").trim().take(40)
                val name = obj.optString("name").trim().take(24)
                if (id.isEmpty() || name.isEmpty()) null
                else UserProfile(
                    id = id,
                    name = name,
                    colorIndex = obj.optInt("colorIndex", 0).coerceIn(0, 5),
                    isKids = obj.optBoolean("isKids", false),
                )
            }.takeIf { it.isNotEmpty() }
        }

        return AppPreferences.RestoredSafePrefs(
            languageCode = if (s.has("languageCode")) s.optString("languageCode") else null,
            streamFormat = if (s.has("streamFormat")) StreamFormat.fromExt(s.optString("streamFormat")) else null,
            aspectRatioMode = if (s.has("aspectRatioMode")) AspectRatioMode.fromName(s.optString("aspectRatioMode")) else null,
            showLogos = if (s.has("showLogos")) s.optBoolean("showLogos") else null,
            lowEndMode = if (s.has("lowEndMode")) s.optBoolean("lowEndMode") else null,
            colorRedAction = if (s.has("colorRedAction")) ColorButtonAction.fromName(s.optString("colorRedAction"), ColorButtonAction.FAVORITES) else null,
            colorGreenAction = if (s.has("colorGreenAction")) ColorButtonAction.fromName(s.optString("colorGreenAction"), ColorButtonAction.SEARCH) else null,
            colorYellowAction = if (s.has("colorYellowAction")) ColorButtonAction.fromName(s.optString("colorYellowAction"), ColorButtonAction.LAST_CHANNEL) else null,
            colorBlueAction = if (s.has("colorBlueAction")) ColorButtonAction.fromName(s.optString("colorBlueAction"), ColorButtonAction.SETTINGS) else null,
            bufferPreset = if (s.has("bufferPreset")) BufferPreset.fromName(s.optString("bufferPreset")) else null,
            decoderMode = if (s.has("decoderMode")) DecoderMode.fromName(s.optString("decoderMode")) else null,
            subtitleSize = if (s.has("subtitleSize")) SubtitleSize.fromName(s.optString("subtitleSize")) else null,
            autoNextEpisode = if (s.has("autoNextEpisode")) s.optBoolean("autoNextEpisode") else null,
            skipIntroSeconds = if (s.has("skipIntroSeconds")) s.optInt("skipIntroSeconds", 85).coerceIn(10, 300) else null,
            themeMode = if (s.has("themeMode")) ThemeMode.fromName(s.optString("themeMode")) else null,
            accentColor = if (s.has("accentColor")) AccentColorPreset.fromName(s.optString("accentColor")) else null,
            fontScalePreset = if (s.has("fontScalePreset")) FontScalePreset.fromName(s.optString("fontScalePreset")) else null,
            catalogViewMode = if (s.has("catalogViewMode")) CatalogViewMode.fromName(s.optString("catalogViewMode")) else null,
            simpleHomeMode = if (s.has("simpleHomeMode")) s.optBoolean("simpleHomeMode") else null,
            showClockOverlay = if (s.has("showClockOverlay")) s.optBoolean("showClockOverlay") else null,
            openLastChannelOnLaunch = if (s.has("openLastChannelOnLaunch")) s.optBoolean("openLastChannelOnLaunch") else null,
            kidsMode = if (s.has("kidsMode")) s.optBoolean("kidsMode") else null,
            lockSettings = if (s.has("lockSettings")) s.optBoolean("lockSettings") else null,
            lockedSections = locked,
            favoriteGroups = favGroups,
            searchHistory = history,
            profiles = profiles,
        )
    }

    private fun java.io.InputStream.readBytesBounded(maxBytes: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val read = read(buf)
            if (read <= 0) break
            total += read
            require(total <= maxBytes) { "Backup file is too large" }
            out.write(buf, 0, read)
        }
        return out.toByteArray()
    }
}
