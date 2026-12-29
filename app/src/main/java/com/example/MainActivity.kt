package com.example

import android.app.UiModeManager
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.preferences.AppPrefsState
import com.example.core.preferences.AspectRatioMode
import com.example.core.preferences.BufferPreset
import com.example.core.preferences.DecoderMode
import com.example.core.preferences.StreamFormat
import com.example.core.preferences.SubtitleSize
import com.example.core.util.ResolvedTrailer
import com.example.data.local.LiveChannelEntity
import com.example.data.local.MovieEntity
import com.example.data.local.SeriesEntity
import com.example.ui.components.RahaalAtmosphereBackground
import com.example.ui.components.RahaalBrandLogo
import com.example.ui.detail.MovieDetailScreen
import com.example.ui.detail.SeriesDetailScreen
import com.example.ui.login.LoginScreen
import com.example.ui.login.LoginViewModel
import com.example.ui.main.MainShellScreen
import com.example.ui.main.MainViewModel
import com.example.ui.player.LivePlayerScreen
import com.example.ui.player.TrailerWebPlayerScreen
import com.example.ui.player.VodPlaybackTarget
import com.example.ui.player.VodPlayerScreen
import com.example.ui.theme.RahaalTvTheme

private sealed interface RootScreen {
    data object Splash : RootScreen
    data class Login(val fromMain: Boolean = false) : RootScreen
    data object Main : RootScreen
    data class LivePlayer(
        val accountId: Long,
        val channel: LiveChannelEntity,
        val categoryId: String,
    ) : RootScreen
    data class MovieDetail(
        val accountId: Long,
        val movie: MovieEntity,
    ) : RootScreen
    data class SeriesDetail(
        val accountId: Long,
        val series: SeriesEntity,
    ) : RootScreen
    data class VodPlayer(
        val accountId: Long,
        val target: VodPlaybackTarget,
        val returnTo: RootScreen,
    ) : RootScreen
    data class TrailerPlayer(
        val title: String,
        val trailer: ResolvedTrailer,
        val returnTo: RootScreen,
    ) : RootScreen
}

private fun isTvDevice(context: Context): Boolean {
    val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
    return uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
}

class MainActivity : ComponentActivity() {
    private lateinit var appContainer: AppContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val isTv = isTvDevice(this)
        if (isTv) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        appContainer = (application as RahaalApp).container

        setContent {
            val prefs by appContainer.preferences.state.collectAsStateWithLifecycle(initialValue = AppPrefsState())
            val mainVm: MainViewModel = viewModel(factory = MainViewModel.Factory(appContainer.repository))

            RahaalTvTheme(
                languageCode = prefs.languageCode,
                isTv = isTv,
                lowEndMode = prefs.lowEndMode,
                themeMode = prefs.themeMode,
                accentColor = prefs.accentColor,
                fontScalePreset = prefs.fontScalePreset,
            ) {
                RahaalRootApp(
                    container = appContainer,
                    mainViewModel = mainVm,
                    languageCode = prefs.languageCode,
                    activeAccountId = prefs.activeAccountId,
                    streamFormat = prefs.streamFormat,
                    aspectRatioMode = prefs.aspectRatioMode,
                    lastLiveCategoryId = prefs.lastLiveCategoryId,
                    lastLiveChannelId = prefs.lastLiveChannelId,
                    openLastChannelOnLaunch = prefs.openLastChannelOnLaunch,
                    bufferPreset = prefs.bufferPreset,
                    decoderMode = prefs.decoderMode,
                    subtitleSize = prefs.subtitleSize,
                    autoNextEpisode = prefs.autoNextEpisode,
                    skipIntroSeconds = prefs.skipIntroSeconds,
                    isTv = isTv,
                )
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (::appContainer.isInitialized) {
            appContainer.releasePlayerIfInitialized(force = false)
        }
    }

    override fun onDestroy() {
        if (isFinishing && ::appContainer.isInitialized) {
            appContainer.releasePlayerIfInitialized(force = true)
        }
        super.onDestroy()
    }
}

@Composable
private fun RahaalRootApp(
    container: AppContainer,
    mainViewModel: MainViewModel,
    languageCode: String,
    activeAccountId: Long,
    streamFormat: StreamFormat,
    aspectRatioMode: AspectRatioMode,
    lastLiveCategoryId: String,
    lastLiveChannelId: String,
    openLastChannelOnLaunch: Boolean,
    bufferPreset: BufferPreset,
    decoderMode: DecoderMode,
    subtitleSize: SubtitleSize,
    autoNextEpisode: Boolean,
    skipIntroSeconds: Int,
    isTv: Boolean,
) {
    var rootScreen by remember { mutableStateOf<RootScreen>(RootScreen.Splash) }
    var cachedAccountId by remember { mutableStateOf(-1L) }

    // Instant startup from Room cache (optionally resuming last live channel when enabled)
    LaunchedEffect(Unit) {
        val autoAccount = container.repository.getAutoLoginAccount()
        if (autoAccount != null) {
            cachedAccountId = autoAccount.id
            if (openLastChannelOnLaunch && lastLiveChannelId.isNotBlank()) {
                val lastCh = container.repository.getChannelById(autoAccount.id, lastLiveChannelId)
                rootScreen = if (lastCh != null) {
                    RootScreen.LivePlayer(autoAccount.id, lastCh, lastLiveCategoryId)
                } else {
                    RootScreen.Main
                }
            } else {
                rootScreen = RootScreen.Main
            }
        } else {
            rootScreen = RootScreen.Login(fromMain = false)
        }
    }
    val effectiveAccountId = if (activeAccountId > 0L) activeAccountId else cachedAccountId

    when (val screen = rootScreen) {
        RootScreen.Splash -> {
            RahaalAtmosphereBackground {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    RahaalBrandLogo(iconSize = 72.dp, showWordmark = true, compactHorizontal = false)
                }
            }
        }

        is RootScreen.Login -> {
            val loginViewModel: LoginViewModel = viewModel(factory = LoginViewModel.Factory(container.repository))
            LoginScreen(
                viewModel = loginViewModel,
                languageCode = languageCode,
                activeAccountId = activeAccountId,
                onLanguageChange = mainViewModel::setLanguage,
                onLoginSuccess = { rootScreen = RootScreen.Main },
                showCloseButton = screen.fromMain,
                onClose = { rootScreen = RootScreen.Main },
            )
        }

        RootScreen.Main -> {
            MainShellScreen(
                viewModel = mainViewModel,
                isTv = isTv,
                onPlayChannel = { channel, _ ->
                    if (effectiveAccountId > 0L) {
                        if (lastLiveChannelId.isNotBlank() && lastLiveChannelId != channel.streamId) {
                            mainViewModel.setPreviousLiveChannel(lastLiveChannelId)
                        }
                        val catId = mainViewModel.selectedCategoryId.value.ifBlank { lastLiveCategoryId }
                        rootScreen = RootScreen.LivePlayer(effectiveAccountId, channel, catId)
                    }
                },
                onOpenMovie = { movie ->
                    if (effectiveAccountId > 0L) {
                        rootScreen = RootScreen.MovieDetail(effectiveAccountId, movie)
                    }
                },
                onOpenSeries = { series ->
                    if (effectiveAccountId > 0L) {
                        rootScreen = RootScreen.SeriesDetail(effectiveAccountId, series)
                    }
                },
                onManageAccounts = { rootScreen = RootScreen.Login(fromMain = true) },
                onSignedOut = {
                    cachedAccountId = -1L
                    rootScreen = RootScreen.Login(fromMain = false)
                },
                onPlayCatchup = { channelName, programTitle, url ->
                    if (effectiveAccountId > 0L) {
                        rootScreen = RootScreen.VodPlayer(
                            accountId = effectiveAccountId,
                            target = VodPlaybackTarget.Catchup(channelName, programTitle, url),
                            returnTo = RootScreen.Main,
                        )
                    }
                },
            )
        }

        is RootScreen.LivePlayer -> {
            LivePlayerScreen(
                accountId = screen.accountId,
                initialChannel = screen.channel,
                initialCategoryId = screen.categoryId,
                streamFormat = streamFormat,
                aspectRatioMode = aspectRatioMode,
                playerManager = container.playerManager,
                repository = container.repository,
                onAspectRatioChange = mainViewModel::setAspectRatio,
                onToggleFavorite = mainViewModel::toggleFavorite,
                onBack = { rootScreen = RootScreen.Main },
                bufferPreset = bufferPreset,
                decoderMode = decoderMode,
                subtitleSize = subtitleSize,
                onSubtitleSizeChange = mainViewModel::setSubtitleSize,
                onPlayCatchup = { channelName, programTitle, url ->
                    rootScreen = RootScreen.VodPlayer(
                        accountId = screen.accountId,
                        target = VodPlaybackTarget.Catchup(channelName, programTitle, url),
                        returnTo = screen,
                    )
                },
            )
        }

        is RootScreen.MovieDetail -> {
            MovieDetailScreen(
                accountId = screen.accountId,
                movie = screen.movie,
                repository = container.repository,
                onToggleFavorite = mainViewModel::toggleMovieFavorite,
                onPlay = { movie, ext, startPos ->
                    rootScreen = RootScreen.VodPlayer(
                        accountId = screen.accountId,
                        target = VodPlaybackTarget.Movie(movie, ext, startPos),
                        returnTo = screen,
                    )
                },
                onPlayTrailer = { title, trailer ->
                    rootScreen = if (trailer is ResolvedTrailer.DirectVideo) {
                        RootScreen.VodPlayer(
                            accountId = screen.accountId,
                            target = VodPlaybackTarget.Trailer(title, trailer.url),
                            returnTo = screen,
                        )
                    } else {
                        RootScreen.TrailerPlayer(
                            title = title,
                            trailer = trailer,
                            returnTo = screen,
                        )
                    }
                },
                onBack = { rootScreen = RootScreen.Main },
            )
        }

        is RootScreen.SeriesDetail -> {
            SeriesDetailScreen(
                accountId = screen.accountId,
                series = screen.series,
                repository = container.repository,
                onToggleFavorite = mainViewModel::toggleSeriesFavorite,
                onPlayEpisode = { series, ep, queue, startPos ->
                    rootScreen = RootScreen.VodPlayer(
                        accountId = screen.accountId,
                        target = VodPlaybackTarget.Episode(series, ep, queue, startPos),
                        returnTo = screen,
                    )
                },
                onPlayTrailer = { title, trailer ->
                    rootScreen = if (trailer is ResolvedTrailer.DirectVideo) {
                        RootScreen.VodPlayer(
                            accountId = screen.accountId,
                            target = VodPlaybackTarget.Trailer(title, trailer.url),
                            returnTo = screen,
                        )
                    } else {
                        RootScreen.TrailerPlayer(
                            title = title,
                            trailer = trailer,
                            returnTo = screen,
                        )
                    }
                },
                onBack = { rootScreen = RootScreen.Main },
            )
        }

        is RootScreen.VodPlayer -> {
            VodPlayerScreen(
                accountId = screen.accountId,
                initialTarget = screen.target,
                aspectRatioMode = aspectRatioMode,
                playerManager = container.playerManager,
                repository = container.repository,
                onAspectRatioChange = mainViewModel::setAspectRatio,
                onBack = { rootScreen = screen.returnTo },
                bufferPreset = bufferPreset,
                decoderMode = decoderMode,
                subtitleSize = subtitleSize,
                autoNextEpisode = autoNextEpisode,
                skipIntroSeconds = skipIntroSeconds,
                onSubtitleSizeChange = mainViewModel::setSubtitleSize,
            )
        }

        is RootScreen.TrailerPlayer -> {
            TrailerWebPlayerScreen(
                title = screen.title,
                trailer = screen.trailer,
                onBack = { rootScreen = screen.returnTo },
            )
        }
    }
}
