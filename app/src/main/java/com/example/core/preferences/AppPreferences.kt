package com.example.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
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

data class AppPrefsState(
    val languageCode: String = defaultDeviceLanguage(),
    val activeAccountId: Long = -1L,
    val streamFormat: StreamFormat = StreamFormat.M3U8,
    val aspectRatioMode: AspectRatioMode = AspectRatioMode.FIT,
    val showLogos: Boolean = true,
    val lastLiveCategoryId: String = "__ALL__",
    val lastLiveChannelId: String = "",
    val lastMovieCategoryId: String = "__ALL__",
    val lastSeriesCategoryId: String = "__ALL__",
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
        val LAST_MOVIE_CATEGORY = stringPreferencesKey("last_movie_category")
        val LAST_SERIES_CATEGORY = stringPreferencesKey("last_series_category")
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
            lastMovieCategoryId = prefs[Keys.LAST_MOVIE_CATEGORY] ?: "__ALL__",
            lastSeriesCategoryId = prefs[Keys.LAST_SERIES_CATEGORY] ?: "__ALL__",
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

    suspend fun setLastMovieCategory(categoryId: String) {
        context.dataStore.edit { it[Keys.LAST_MOVIE_CATEGORY] = categoryId }
    }

    suspend fun setLastSeriesCategory(categoryId: String) {
        context.dataStore.edit { it[Keys.LAST_SERIES_CATEGORY] = categoryId }
    }
}
