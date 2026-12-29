package com.example.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "rahaal_prefs")

enum class StreamFormat(val ext: String) {
    M3U8("m3u8"),
    TS("ts");

    companion object {
        fun fromExt(value: String?): StreamFormat =
            if (value.equals("ts", ignoreCase = true)) TS else M3U8
    }
}

enum class AspectRatioMode {
    FIT, FILL, STRETCH;

    fun next(): AspectRatioMode = when (this) {
        FIT -> FILL
        FILL -> STRETCH
        STRETCH -> FIT
    }

    companion object {
        fun fromName(value: String?): AspectRatioMode =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: FIT
    }
}

enum class ColorButtonKey {
    RED, GREEN, YELLOW, BLUE
}

enum class ColorButtonAction {
    NONE,
    FAVORITES,
    SEARCH,
    LAST_CHANNEL,
    LIVE_TV,
    MOVIES,
    SERIES,
    REFRESH,
    SETTINGS,
    REMOTE_GUIDE;

    fun next(): ColorButtonAction {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }

    companion object {
        fun fromName(value: String?, fallback: ColorButtonAction): ColorButtonAction =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: fallback
    }
}

enum class BufferPreset(
    val minBufferMs: Int,
    val maxBufferMs: Int,
    val bufferForPlaybackMs: Int,
    val bufferForPlaybackAfterRebufferMs: Int,
    val targetBufferBytes: Int,
) {
    FAST(
        minBufferMs = 2_500,
        maxBufferMs = 12_000,
        bufferForPlaybackMs = 500,
        bufferForPlaybackAfterRebufferMs = 1_200,
        targetBufferBytes = 10 * 1024 * 1024,
    ),
    BALANCED(
        minBufferMs = 5_000,
        maxBufferMs = 25_000,
        bufferForPlaybackMs = 1_000,
        bufferForPlaybackAfterRebufferMs = 2_500,
        targetBufferBytes = 20 * 1024 * 1024,
    ),
    STABLE(
        minBufferMs = 10_000,
        maxBufferMs = 45_000,
        bufferForPlaybackMs = 2_000,
        bufferForPlaybackAfterRebufferMs = 4_000,
        targetBufferBytes = 32 * 1024 * 1024,
    );

    companion object {
        fun fromName(value: String?): BufferPreset =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: FAST
    }
}

enum class DecoderMode {
    AUTO, HARDWARE, SOFTWARE;

    companion object {
        fun fromName(value: String?): DecoderMode =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: AUTO
    }
}

enum class SubtitleSize(val textSizeSp: Float) {
    SMALL(14f),
    NORMAL(18f),
    LARGE(22f),
    XLARGE(26f);

    companion object {
        fun fromName(value: String?): SubtitleSize =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: NORMAL
    }
}

val SKIP_INTRO_OPTIONS_SEC = listOf(30, 60, 85, 90, 120)

data class AppPrefsState(
    val languageCode: String = defaultDeviceLanguage(),
    val activeAccountId: Long = -1L,
    val streamFormat: StreamFormat = StreamFormat.M3U8,
    val aspectRatioMode: AspectRatioMode = AspectRatioMode.FIT,
    val showLogos: Boolean = true,
    val lastLiveCategoryId: String = "__ALL__",
    val lastLiveChannelId: String = "",
    val previousLiveChannelId: String = "",
    val lastMovieCategoryId: String = "__ALL__",
    val lastSeriesCategoryId: String = "__ALL__",
    val lowEndMode: Boolean = false,
    val colorRedAction: ColorButtonAction = ColorButtonAction.FAVORITES,
    val colorGreenAction: ColorButtonAction = ColorButtonAction.SEARCH,
    val colorYellowAction: ColorButtonAction = ColorButtonAction.LAST_CHANNEL,
    val colorBlueAction: ColorButtonAction = ColorButtonAction.SETTINGS,
    val bufferPreset: BufferPreset = BufferPreset.FAST,
    val decoderMode: DecoderMode = DecoderMode.AUTO,
    val subtitleSize: SubtitleSize = SubtitleSize.NORMAL,
    val autoNextEpisode: Boolean = true,
    val skipIntroSeconds: Int = 85,
    val searchHistory: List<String> = emptyList(),
    val favoriteGroups: List<String> = emptyList(),
)

private fun defaultDeviceLanguage(): String =
    if (Locale.getDefault().language.equals("ar", ignoreCase = true)) "ar" else "en"

class AppPreferences(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val ACTIVE_ACCOUNT_ID = longPreferencesKey("active_account_id")
        val STREAM_FORMAT = stringPreferencesKey("stream_format")
        val ASPECT_RATIO = stringPreferencesKey("aspect_ratio")
        val SHOW_LOGOS = booleanPreferencesKey("show_logos")
        val LAST_LIVE_CATEGORY = stringPreferencesKey("last_live_category")
        val LAST_LIVE_CHANNEL = stringPreferencesKey("last_live_channel")
        val PREVIOUS_LIVE_CHANNEL = stringPreferencesKey("previous_live_channel")
        val LAST_MOVIE_CATEGORY = stringPreferencesKey("last_movie_category")
        val LAST_SERIES_CATEGORY = stringPreferencesKey("last_series_category")
        val LOW_END_MODE = booleanPreferencesKey("low_end_mode")
        val COLOR_RED = stringPreferencesKey("color_btn_red")
        val COLOR_GREEN = stringPreferencesKey("color_btn_green")
        val COLOR_YELLOW = stringPreferencesKey("color_btn_yellow")
        val COLOR_BLUE = stringPreferencesKey("color_btn_blue")
        val BUFFER_PRESET = stringPreferencesKey("buffer_preset")
        val DECODER_MODE = stringPreferencesKey("decoder_mode")
        val SUBTITLE_SIZE = stringPreferencesKey("subtitle_size")
        val AUTO_NEXT_EPISODE = booleanPreferencesKey("auto_next_episode")
        val SKIP_INTRO_SECONDS = intPreferencesKey("skip_intro_seconds")
        val SEARCH_HISTORY = stringPreferencesKey("search_history")
        val FAVORITE_GROUPS = stringPreferencesKey("favorite_groups")
    }

    val state: Flow<AppPrefsState> = context.dataStore.data.map { prefs ->
        AppPrefsState(
            languageCode = prefs[Keys.LANGUAGE] ?: defaultDeviceLanguage(),
            activeAccountId = prefs[Keys.ACTIVE_ACCOUNT_ID] ?: -1L,
            streamFormat = StreamFormat.fromExt(prefs[Keys.STREAM_FORMAT]),
            aspectRatioMode = AspectRatioMode.fromName(prefs[Keys.ASPECT_RATIO]),
            showLogos = prefs[Keys.SHOW_LOGOS] ?: true,
            lastLiveCategoryId = prefs[Keys.LAST_LIVE_CATEGORY] ?: "__ALL__",
            lastLiveChannelId = prefs[Keys.LAST_LIVE_CHANNEL] ?: "",
            previousLiveChannelId = prefs[Keys.PREVIOUS_LIVE_CHANNEL] ?: "",
            lastMovieCategoryId = prefs[Keys.LAST_MOVIE_CATEGORY] ?: "__ALL__",
            lastSeriesCategoryId = prefs[Keys.LAST_SERIES_CATEGORY] ?: "__ALL__",
            lowEndMode = prefs[Keys.LOW_END_MODE] ?: false,
            colorRedAction = ColorButtonAction.fromName(prefs[Keys.COLOR_RED], ColorButtonAction.FAVORITES),
            colorGreenAction = ColorButtonAction.fromName(prefs[Keys.COLOR_GREEN], ColorButtonAction.SEARCH),
            colorYellowAction = ColorButtonAction.fromName(prefs[Keys.COLOR_YELLOW], ColorButtonAction.LAST_CHANNEL),
            colorBlueAction = ColorButtonAction.fromName(prefs[Keys.COLOR_BLUE], ColorButtonAction.SETTINGS),
            bufferPreset = BufferPreset.fromName(prefs[Keys.BUFFER_PRESET]),
            decoderMode = DecoderMode.fromName(prefs[Keys.DECODER_MODE]),
            subtitleSize = SubtitleSize.fromName(prefs[Keys.SUBTITLE_SIZE]),
            autoNextEpisode = prefs[Keys.AUTO_NEXT_EPISODE] ?: true,
            skipIntroSeconds = (prefs[Keys.SKIP_INTRO_SECONDS] ?: 85).coerceIn(10, 300),
            searchHistory = decodeList(prefs[Keys.SEARCH_HISTORY]),
            favoriteGroups = decodeList(prefs[Keys.FAVORITE_GROUPS]),
        )
    }

    suspend fun setLanguage(code: String) {
        context.dataStore.edit { it[Keys.LANGUAGE] = code }
    }

    suspend fun setActiveAccountId(id: Long) {
        context.dataStore.edit { it[Keys.ACTIVE_ACCOUNT_ID] = id }
    }

    suspend fun setStreamFormat(format: StreamFormat) {
        context.dataStore.edit { it[Keys.STREAM_FORMAT] = format.ext }
    }

    suspend fun setAspectRatio(mode: AspectRatioMode) {
        context.dataStore.edit { it[Keys.ASPECT_RATIO] = mode.name }
    }

    suspend fun setShowLogos(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_LOGOS] = show }
    }

    suspend fun setLastLiveCategory(categoryId: String) {
        context.dataStore.edit { it[Keys.LAST_LIVE_CATEGORY] = categoryId }
    }

    suspend fun setLastLiveChannel(streamId: String) {
        context.dataStore.edit { it[Keys.LAST_LIVE_CHANNEL] = streamId }
    }

    suspend fun setPreviousLiveChannel(streamId: String) {
        context.dataStore.edit { it[Keys.PREVIOUS_LIVE_CHANNEL] = streamId }
    }

    suspend fun setLastMovieCategory(categoryId: String) {
        context.dataStore.edit { it[Keys.LAST_MOVIE_CATEGORY] = categoryId }
    }

    suspend fun setLastSeriesCategory(categoryId: String) {
        context.dataStore.edit { it[Keys.LAST_SERIES_CATEGORY] = categoryId }
    }

    suspend fun setLowEndMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LOW_END_MODE] = enabled }
    }

    suspend fun setColorButtonAction(key: ColorButtonKey, action: ColorButtonAction) {
        context.dataStore.edit { prefs ->
            when (key) {
                ColorButtonKey.RED -> prefs[Keys.COLOR_RED] = action.name
                ColorButtonKey.GREEN -> prefs[Keys.COLOR_GREEN] = action.name
                ColorButtonKey.YELLOW -> prefs[Keys.COLOR_YELLOW] = action.name
                ColorButtonKey.BLUE -> prefs[Keys.COLOR_BLUE] = action.name
            }
        }
    }

    suspend fun setBufferPreset(preset: BufferPreset) {
        context.dataStore.edit { it[Keys.BUFFER_PRESET] = preset.name }
    }

    suspend fun setDecoderMode(mode: DecoderMode) {
        context.dataStore.edit { it[Keys.DECODER_MODE] = mode.name }
    }

    suspend fun setSubtitleSize(size: SubtitleSize) {
        context.dataStore.edit { it[Keys.SUBTITLE_SIZE] = size.name }
    }

    suspend fun setAutoNextEpisode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_NEXT_EPISODE] = enabled }
    }

    suspend fun setSkipIntroSeconds(seconds: Int) {
        context.dataStore.edit { it[Keys.SKIP_INTRO_SECONDS] = seconds.coerceIn(10, 300) }
    }

    suspend fun addSearchHistory(rawQuery: String) {
        val cleaned = rawQuery.trim()
        if (cleaned.length < 2) return
        context.dataStore.edit { prefs ->
            val current = decodeList(prefs[Keys.SEARCH_HISTORY])
                .filterNot { it.equals(cleaned, ignoreCase = true) }
            val updated = (listOf(cleaned) + current).take(MAX_SEARCH_HISTORY)
            prefs[Keys.SEARCH_HISTORY] = encodeList(updated)
        }
    }

    suspend fun removeSearchHistoryItem(query: String) {
        context.dataStore.edit { prefs ->
            val updated = decodeList(prefs[Keys.SEARCH_HISTORY])
                .filterNot { it.equals(query, ignoreCase = true) }
            prefs[Keys.SEARCH_HISTORY] = encodeList(updated)
        }
    }

    suspend fun clearSearchHistory() {
        context.dataStore.edit { it.remove(Keys.SEARCH_HISTORY) }
    }

    suspend fun addFavoriteGroup(rawName: String) {
        val cleaned = rawName.trim().take(28)
        if (cleaned.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = decodeList(prefs[Keys.FAVORITE_GROUPS])
            if (current.none { it.equals(cleaned, ignoreCase = true) }) {
                prefs[Keys.FAVORITE_GROUPS] = encodeList((current + cleaned).take(MAX_FAVORITE_GROUPS))
            }
        }
    }

    suspend fun removeFavoriteGroup(groupName: String) {
        context.dataStore.edit { prefs ->
            val updated = decodeList(prefs[Keys.FAVORITE_GROUPS])
                .filterNot { it.equals(groupName, ignoreCase = true) }
            prefs[Keys.FAVORITE_GROUPS] = encodeList(updated)
        }
    }

    private companion object {
        const val LIST_DELIM = "\u001F"
        const val MAX_SEARCH_HISTORY = 12
        const val MAX_FAVORITE_GROUPS = 20

        fun decodeList(raw: String?): List<String> =
            if (raw.isNullOrBlank()) emptyList()
            else raw.split(LIST_DELIM).map { it.trim() }.filter { it.isNotEmpty() }

        fun encodeList(items: List<String>): String =
            items.joinToString(LIST_DELIM)
    }
}

