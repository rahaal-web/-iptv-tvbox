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

enum class ThemeMode {
    DARK, AMOLED;

    companion object {
        fun fromName(value: String?): ThemeMode =
            if (value.equals(AMOLED.name, ignoreCase = true)) AMOLED else DARK
    }
}

enum class AccentColorPreset(
    val primaryHex: Long,
    val glowHex: Long,
    val containerHex: Long,
    val deepHex: Long,
    val softHex: Long,
) {
    CRIMSON(0xFFE50914, 0xFFFF2E3B, 0xFF3A0E12, 0xFFB20710, 0xFFFF6B73),
    BLUE(0xFF2563EB, 0xFF60A5FA, 0xFF102247, 0xFF1D4ED8, 0xFF93C5FD),
    EMERALD(0xFF10B981, 0xFF34D399, 0xFF0A3326, 0xFF047857, 0xFF6EE7B7),
    AMBER(0xFFD97706, 0xFFFBBF24, 0xFF3A2506, 0xFFB45309, 0xFFFCD34D),
    PURPLE(0xFF9333EA, 0xFFC084FC, 0xFF2B1045, 0xFF7E22CE, 0xFFD8B4FE);

    companion object {
        fun fromName(value: String?): AccentColorPreset =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: CRIMSON
    }
}

enum class FontScalePreset(val multiplier: Float) {
    SMALL(0.90f),
    NORMAL(1.00f),
    LARGE(1.14f),
    XLARGE(1.26f);

    companion object {
        fun fromName(value: String?): FontScalePreset =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: NORMAL
    }
}

enum class CatalogViewMode {
    GRID, LIST;

    companion object {
        fun fromName(value: String?): CatalogViewMode =
            if (value.equals(LIST.name, ignoreCase = true)) LIST else GRID
    }
}

data class UserProfile(
    val id: String,
    val name: String,
    val colorIndex: Int = 0,
    val isKids: Boolean = false,
)

const val DEFAULT_PROFILE_ID = "main"

const val LOCK_KEY_LIVE_TV = "LIVE_TV"
const val LOCK_KEY_MOVIES = "MOVIES"
const val LOCK_KEY_SERIES = "SERIES"
const val LOCK_KEY_FAVORITES = "FAVORITES"
const val LOCK_KEY_SEARCH = "SEARCH"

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
    // Batch 5: Appearance, Profiles, Parental Control, Launch
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentColor: AccentColorPreset = AccentColorPreset.CRIMSON,
    val fontScalePreset: FontScalePreset = FontScalePreset.NORMAL,
    val catalogViewMode: CatalogViewMode = CatalogViewMode.GRID,
    val simpleHomeMode: Boolean = false,
    val showClockOverlay: Boolean = false,
    val openLastChannelOnLaunch: Boolean = false,
    val kidsMode: Boolean = false,
    val parentalPinHash: String = "",
    val lockSettings: Boolean = false,
    val lockedSections: Set<String> = emptySet(),
    val profiles: List<UserProfile> = listOf(UserProfile(DEFAULT_PROFILE_ID, "Main", 0, false)),
    val activeProfileId: String = DEFAULT_PROFILE_ID,
) {
    val hasParentalPin: Boolean get() = parentalPinHash.isNotBlank()
    val activeProfile: UserProfile
        get() = profiles.firstOrNull { it.id == activeProfileId } ?: profiles.first()
}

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
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val FONT_SCALE = stringPreferencesKey("font_scale")
        val VIEW_MODE = stringPreferencesKey("catalog_view_mode")
        val SIMPLE_HOME = booleanPreferencesKey("simple_home_mode")
        val SHOW_CLOCK_OVERLAY = booleanPreferencesKey("show_clock_overlay")
        val OPEN_LAST_CHANNEL = booleanPreferencesKey("open_last_channel_on_launch")
        val KIDS_MODE = booleanPreferencesKey("kids_mode")
        val PARENTAL_PIN_HASH = stringPreferencesKey("parental_pin_hash")
        val LOCK_SETTINGS = booleanPreferencesKey("lock_settings")
        val LOCKED_SECTIONS = stringPreferencesKey("locked_sections")
        val PROFILES_JSON = stringPreferencesKey("user_profiles_json")
        val ACTIVE_PROFILE_ID = stringPreferencesKey("active_profile_id")
    }

    val state: Flow<AppPrefsState> = context.dataStore.data.map { prefs ->
        val decodedProfiles = decodeProfiles(prefs[Keys.PROFILES_JSON])
        val requestedProfileId = prefs[Keys.ACTIVE_PROFILE_ID] ?: DEFAULT_PROFILE_ID
        val activeProf = decodedProfiles.firstOrNull { it.id == requestedProfileId } ?: decodedProfiles.first()
        val storedKids = prefs[Keys.KIDS_MODE] ?: false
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
            themeMode = ThemeMode.fromName(prefs[Keys.THEME_MODE]),
            accentColor = AccentColorPreset.fromName(prefs[Keys.ACCENT_COLOR]),
            fontScalePreset = FontScalePreset.fromName(prefs[Keys.FONT_SCALE]),
            catalogViewMode = CatalogViewMode.fromName(prefs[Keys.VIEW_MODE]),
            simpleHomeMode = prefs[Keys.SIMPLE_HOME] ?: false,
            showClockOverlay = prefs[Keys.SHOW_CLOCK_OVERLAY] ?: false,
            openLastChannelOnLaunch = prefs[Keys.OPEN_LAST_CHANNEL] ?: false,
            kidsMode = storedKids || activeProf.isKids,
            parentalPinHash = prefs[Keys.PARENTAL_PIN_HASH].orEmpty(),
            lockSettings = prefs[Keys.LOCK_SETTINGS] ?: false,
            lockedSections = decodeList(prefs[Keys.LOCKED_SECTIONS]).toSet(),
            profiles = decodedProfiles,
            activeProfileId = activeProf.id,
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

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentColor(preset: AccentColorPreset) {
        context.dataStore.edit { it[Keys.ACCENT_COLOR] = preset.name }
    }

    suspend fun setFontScalePreset(preset: FontScalePreset) {
        context.dataStore.edit { it[Keys.FONT_SCALE] = preset.name }
    }

    suspend fun setCatalogViewMode(mode: CatalogViewMode) {
        context.dataStore.edit { it[Keys.VIEW_MODE] = mode.name }
    }

    suspend fun setSimpleHomeMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SIMPLE_HOME] = enabled }
    }

    suspend fun setShowClockOverlay(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_CLOCK_OVERLAY] = enabled }
    }

    suspend fun setOpenLastChannelOnLaunch(enabled: Boolean) {
        context.dataStore.edit { it[Keys.OPEN_LAST_CHANNEL] = enabled }
    }

    suspend fun setKidsMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.KIDS_MODE] = enabled }
    }

    suspend fun setParentalPinHash(hash: String) {
        context.dataStore.edit { prefs ->
            if (hash.isBlank()) {
                prefs.remove(Keys.PARENTAL_PIN_HASH)
                prefs[Keys.LOCK_SETTINGS] = false
                prefs.remove(Keys.LOCKED_SECTIONS)
            } else {
                prefs[Keys.PARENTAL_PIN_HASH] = hash
            }
        }
    }

    suspend fun setLockSettings(locked: Boolean) {
        context.dataStore.edit { it[Keys.LOCK_SETTINGS] = locked }
    }

    suspend fun toggleLockedSection(sectionKey: String) {
        context.dataStore.edit { prefs ->
            val current = decodeList(prefs[Keys.LOCKED_SECTIONS]).toMutableSet()
            if (!current.add(sectionKey)) current.remove(sectionKey)
            prefs[Keys.LOCKED_SECTIONS] = encodeList(current.toList())
        }
    }

    suspend fun addProfile(name: String, colorIndex: Int, isKids: Boolean): UserProfile? {
        val cleaned = name.trim().take(24)
        if (cleaned.isEmpty()) return null
        val newProfile = UserProfile(
            id = "p_${System.currentTimeMillis()}",
            name = cleaned,
            colorIndex = colorIndex.coerceIn(0, 5),
            isKids = isKids,
        )
        context.dataStore.edit { prefs ->
            val current = decodeProfiles(prefs[Keys.PROFILES_JSON])
            if (current.size < MAX_PROFILES) {
                prefs[Keys.PROFILES_JSON] = encodeProfiles(current + newProfile)
            }
        }
        return newProfile
    }

    suspend fun deleteProfile(profileId: String) {
        if (profileId == DEFAULT_PROFILE_ID) return
        context.dataStore.edit { prefs ->
            val current = decodeProfiles(prefs[Keys.PROFILES_JSON])
            val updated = current.filterNot { it.id == profileId }
            val safe = if (updated.isEmpty()) defaultProfiles() else updated
            prefs[Keys.PROFILES_JSON] = encodeProfiles(safe)
            if (prefs[Keys.ACTIVE_PROFILE_ID] == profileId) {
                prefs[Keys.ACTIVE_PROFILE_ID] = safe.first().id
            }
        }
    }

    suspend fun setActiveProfile(profileId: String) {
        context.dataStore.edit { prefs ->
            val current = decodeProfiles(prefs[Keys.PROFILES_JSON])
            val target = current.firstOrNull { it.id == profileId } ?: current.first()
            prefs[Keys.ACTIVE_PROFILE_ID] = target.id
            prefs[Keys.KIDS_MODE] = target.isKids
        }
    }

    /**
     * Applies a validated settings backup WITHOUT modifying passwords, accounts, or parental PIN hashes.
     */
    suspend fun applyRestoredSafePrefs(restored: RestoredSafePrefs) {
        context.dataStore.edit { prefs ->
            restored.languageCode?.let { if (it == "ar" || it == "en") prefs[Keys.LANGUAGE] = it }
            restored.streamFormat?.let { prefs[Keys.STREAM_FORMAT] = it.ext }
            restored.aspectRatioMode?.let { prefs[Keys.ASPECT_RATIO] = it.name }
            restored.showLogos?.let { prefs[Keys.SHOW_LOGOS] = it }
            restored.lowEndMode?.let { prefs[Keys.LOW_END_MODE] = it }
            restored.colorRedAction?.let { prefs[Keys.COLOR_RED] = it.name }
            restored.colorGreenAction?.let { prefs[Keys.COLOR_GREEN] = it.name }
            restored.colorYellowAction?.let { prefs[Keys.COLOR_YELLOW] = it.name }
            restored.colorBlueAction?.let { prefs[Keys.COLOR_BLUE] = it.name }
            restored.bufferPreset?.let { prefs[Keys.BUFFER_PRESET] = it.name }
            restored.decoderMode?.let { prefs[Keys.DECODER_MODE] = it.name }
            restored.subtitleSize?.let { prefs[Keys.SUBTITLE_SIZE] = it.name }
            restored.autoNextEpisode?.let { prefs[Keys.AUTO_NEXT_EPISODE] = it }
            restored.skipIntroSeconds?.let { prefs[Keys.SKIP_INTRO_SECONDS] = it.coerceIn(10, 300) }
            restored.themeMode?.let { prefs[Keys.THEME_MODE] = it.name }
            restored.accentColor?.let { prefs[Keys.ACCENT_COLOR] = it.name }
            restored.fontScalePreset?.let { prefs[Keys.FONT_SCALE] = it.name }
            restored.catalogViewMode?.let { prefs[Keys.VIEW_MODE] = it.name }
            restored.simpleHomeMode?.let { prefs[Keys.SIMPLE_HOME] = it }
            restored.showClockOverlay?.let { prefs[Keys.SHOW_CLOCK_OVERLAY] = it }
            restored.openLastChannelOnLaunch?.let { prefs[Keys.OPEN_LAST_CHANNEL] = it }
            restored.kidsMode?.let { prefs[Keys.KIDS_MODE] = it }
            restored.favoriteGroups?.let { prefs[Keys.FAVORITE_GROUPS] = encodeList(it.take(MAX_FAVORITE_GROUPS)) }
            restored.searchHistory?.let { prefs[Keys.SEARCH_HISTORY] = encodeList(it.take(MAX_SEARCH_HISTORY)) }
            restored.profiles?.let { list ->
                if (list.isNotEmpty()) prefs[Keys.PROFILES_JSON] = encodeProfiles(list.take(MAX_PROFILES))
            }
            // Note: lockedSections / lockSettings are only restored if a parental PIN already exists on device
            if (!prefs[Keys.PARENTAL_PIN_HASH].isNullOrBlank()) {
                restored.lockSettings?.let { prefs[Keys.LOCK_SETTINGS] = it }
                restored.lockedSections?.let { prefs[Keys.LOCKED_SECTIONS] = encodeList(it.toList()) }
            }
        }
    }

    data class RestoredSafePrefs(
        val languageCode: String? = null,
        val streamFormat: StreamFormat? = null,
        val aspectRatioMode: AspectRatioMode? = null,
        val showLogos: Boolean? = null,
        val lowEndMode: Boolean? = null,
        val colorRedAction: ColorButtonAction? = null,
        val colorGreenAction: ColorButtonAction? = null,
        val colorYellowAction: ColorButtonAction? = null,
        val colorBlueAction: ColorButtonAction? = null,
        val bufferPreset: BufferPreset? = null,
        val decoderMode: DecoderMode? = null,
        val subtitleSize: SubtitleSize? = null,
        val autoNextEpisode: Boolean? = null,
        val skipIntroSeconds: Int? = null,
        val themeMode: ThemeMode? = null,
        val accentColor: AccentColorPreset? = null,
        val fontScalePreset: FontScalePreset? = null,
        val catalogViewMode: CatalogViewMode? = null,
        val simpleHomeMode: Boolean? = null,
        val showClockOverlay: Boolean? = null,
        val openLastChannelOnLaunch: Boolean? = null,
        val kidsMode: Boolean? = null,
        val lockSettings: Boolean? = null,
        val lockedSections: Set<String>? = null,
        val favoriteGroups: List<String>? = null,
        val searchHistory: List<String>? = null,
        val profiles: List<UserProfile>? = null,
    )

    private companion object {
        const val LIST_DELIM = "\u001F"
        const val MAX_SEARCH_HISTORY = 12
        const val MAX_FAVORITE_GROUPS = 20
        const val MAX_PROFILES = 8

        fun defaultProfiles(): List<UserProfile> =
            listOf(UserProfile(DEFAULT_PROFILE_ID, "Main", 0, false))

        fun decodeList(raw: String?): List<String> =
            if (raw.isNullOrBlank()) emptyList()
            else raw.split(LIST_DELIM).map { it.trim() }.filter { it.isNotEmpty() }

        fun encodeList(items: List<String>): String =
            items.joinToString(LIST_DELIM)

        fun decodeProfiles(raw: String?): List<UserProfile> {
            if (raw.isNullOrBlank()) return defaultProfiles()
            return runCatching {
                val arr = org.json.JSONArray(raw)
                val out = ArrayList<UserProfile>(arr.length())
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    val name = obj.optString("name").trim()
                    if (id.isNotEmpty() && name.isNotEmpty()) {
                        out.add(
                            UserProfile(
                                id = id.take(40),
                                name = name.take(24),
                                colorIndex = obj.optInt("colorIndex", 0).coerceIn(0, 5),
                                isKids = obj.optBoolean("isKids", false),
                            )
                        )
                    }
                }
                if (out.isEmpty()) defaultProfiles() else out
            }.getOrDefault(defaultProfiles())
        }

        fun encodeProfiles(profiles: List<UserProfile>): String {
            val arr = org.json.JSONArray()
            profiles.forEach { p ->
                val obj = org.json.JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("colorIndex", p.colorIndex)
                    .put("isKids", p.isKids)
                arr.put(obj)
            }
            return arr.toString()
        }
    }
}

