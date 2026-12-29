package com.example.ui.main

import android.app.ActivityManager
import android.content.Context
import android.media.MediaCodecList
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.clearImageCacheOnly
import com.example.computeDatabaseBytes
import com.example.computeImageCacheBytes
import com.example.data.model.IptvResult
import com.example.data.repository.IptvRepository
import com.example.getImageCacheLimitBytes
import com.example.ui.components.formatMessage
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceHigh
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PurpleGlow
import com.example.ui.theme.SoftOrchid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.remoteFocus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class RamSnapshot(
    val heapUsedMb: Double,
    val heapMaxMb: Double,
    val totalRamMb: Long,
    val availRamMb: Long,
    val isLowMemory: Boolean,
)

private data class CodecInfoRow(
    val label: String,
    val mime: String,
    val hwSupported: Boolean,
    val swSupported: Boolean,
)

@Composable
fun DiagnosticsScreen(
    repository: IptvRepository,
    lowEndMode: Boolean,
    isTv: Boolean,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var ram by remember { mutableStateOf<RamSnapshot?>(null) }
    var decoders by remember { mutableStateOf<List<CodecInfoRow>>(emptyList()) }
    var imageCacheBytes by remember { mutableLongStateOf(0L) }
    var dbBytes by remember { mutableLongStateOf(0L) }
    var speedSample by remember { mutableStateOf(repository.lastSpeedSample) }
    var isTestingSpeed by remember { mutableStateOf(false) }
    var speedError by remember { mutableStateOf<String?>(null) }
    var isClearingCache by remember { mutableStateOf(false) }
    var isRefreshingStats by remember { mutableStateOf(false) }

    suspend fun loadAllStats() {
        isRefreshingStats = true
        ram = readRamSnapshot(context)
        imageCacheBytes = computeImageCacheBytes(context)
        dbBytes = computeDatabaseBytes(context)
        speedSample = repository.lastSpeedSample
        if (decoders.isEmpty()) {
            decoders = scanVideoDecoders()
        }
        isRefreshingStats = false
    }

    LaunchedEffect(Unit) {
        loadAllStats()
    }

    val cacheLimitMb = getImageCacheLimitBytes(lowEndMode) / (1024L * 1024L)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            var backFocused by remember { mutableStateOf(false) }
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .onFocusChanged { backFocused = it.isFocused }
                    .remoteFocus(backFocused, RoundedCornerShape(12.dp))
                    .testTag("diag_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.player_back),
                    tint = TextPrimary,
                )
            }
            Icon(Icons.Rounded.Speed, contentDescription = null, tint = PurpleGlow)
            Text(
                text = stringResource(R.string.diag_title),
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
                modifier = Modifier.weight(1f),
            )
            var refreshFocused by remember { mutableStateOf(false) }
            IconButton(
                onClick = { scope.launch { loadAllStats() } },
                enabled = !isRefreshingStats,
                modifier = Modifier
                    .onFocusChanged { refreshFocused = it.isFocused }
                    .remoteFocus(refreshFocused, RoundedCornerShape(12.dp))
                    .testTag("diag_refresh_button"),
            ) {
                if (isRefreshingStats) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = SoftOrchid, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.diag_refresh), tint = TextPrimary)
                }
            }
        }

        // RAM Section
        DiagSectionCard(icon = Icons.Rounded.Memory, title = stringResource(R.string.diag_ram_title)) {
            val snap = ram
            if (snap == null) {
                Text(stringResource(R.string.diag_loading), color = TextSecondary, style = MaterialTheme.typography.bodySmall)
            } else {
                DiagMetricRow(
                    label = stringResource(R.string.diag_app_heap),
                    value = stringResource(R.string.diag_heap_fmt, snap.heapUsedMb, snap.heapMaxMb),
                )
                DiagMetricRow(
                    label = stringResource(R.string.diag_device_ram),
                    value = stringResource(R.string.diag_ram_fmt, snap.availRamMb, snap.totalRamMb),
                    valueColor = if (snap.isLowMemory) AmberGold else TextPrimary,
                )
                DiagMetricRow(
                    label = stringResource(R.string.diag_low_mem_flag),
                    value = if (snap.isLowMemory) stringResource(R.string.diag_yes) else stringResource(R.string.diag_no),
                    valueColor = if (snap.isLowMemory) AmberGold else EmeraldLive,
                )
            }
        }

        // Speed & Network Section
        DiagSectionCard(icon = Icons.Rounded.Speed, title = stringResource(R.string.diag_network_title)) {
            DiagMetricRow(
                label = stringResource(R.string.diag_download_speed),
                value = if (speedSample.speedMbps > 0.0) {
                    stringResource(R.string.diag_mbps_fmt, speedSample.speedMbps)
                } else {
                    "—"
                },
            )
            DiagMetricRow(
                label = stringResource(R.string.diag_latency),
                value = if (speedSample.latencyMs > 0L) {
                    stringResource(R.string.diag_ms_fmt, speedSample.latencyMs)
                } else {
                    "—"
                },
            )
            DiagMetricRow(
                label = stringResource(R.string.diag_retries),
                value = "${repository.totalNetworkRetries}",
            )
            if (speedError != null) {
                Text(
                    text = speedError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = AmberGold,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            var speedFocused by remember { mutableStateOf(false) }
            val btnShape = RoundedCornerShape(12.dp)
            Button(
                onClick = {
                    if (!isTestingSpeed) {
                        isTestingSpeed = true
                        speedError = null
                        scope.launch {
                            when (val res = repository.measureDownloadSpeed()) {
                                is IptvResult.Success -> speedSample = res.data
                                is IptvResult.Failure -> speedError = res.error.formatMessage(context)
                            }
                            isTestingSpeed = false
                        }
                    }
                },
                enabled = !isTestingSpeed,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple),
                shape = btnShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .onFocusChanged { speedFocused = it.isFocused }
                    .remoteFocus(speedFocused, btnShape)
                    .testTag("diag_speed_test_button"),
            ) {
                if (isTestingSpeed) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = PureWhite, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.diag_testing_speed), color = PureWhite)
                } else {
                    Icon(Icons.Rounded.Speed, contentDescription = null, tint = PureWhite)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.diag_run_speed_test), color = PureWhite, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Video Decoders Section
        DiagSectionCard(icon = Icons.Rounded.DeveloperBoard, title = stringResource(R.string.diag_decoders_title)) {
            if (decoders.isEmpty()) {
                Text(stringResource(R.string.diag_loading), color = TextSecondary, style = MaterialTheme.typography.bodySmall)
            } else {
                decoders.forEach { row ->
                    val statusText = when {
                        row.hwSupported -> stringResource(R.string.diag_decoder_hw)
                        row.swSupported -> stringResource(R.string.diag_decoder_sw)
                        else -> stringResource(R.string.diag_decoder_none)
                    }
                    val statusColor = when {
                        row.hwSupported -> EmeraldLive
                        row.swSupported -> AmberGold
                        else -> TextMuted
                    }
                    DiagMetricRow(label = row.label, value = statusText, valueColor = statusColor)
                }
            }
        }

        // Storage & Cache Section
        DiagSectionCard(icon = Icons.Rounded.Storage, title = stringResource(R.string.diag_storage_title)) {
            DiagMetricRow(
                label = stringResource(R.string.diag_image_cache),
                value = stringResource(
                    R.string.diag_cache_with_limit,
                    imageCacheBytes / (1024.0 * 1024.0),
                    cacheLimitMb,
                ),
            )
            DiagMetricRow(
                label = stringResource(R.string.diag_db_size),
                value = stringResource(R.string.settings_cache_size_mb, dbBytes / (1024.0 * 1024.0)),
            )
            Spacer(modifier = Modifier.height(4.dp))
            var clearFocused by remember { mutableStateOf(false) }
            val btnShape = RoundedCornerShape(12.dp)
            OutlinedButton(
                onClick = {
                    if (!isClearingCache) {
                        isClearingCache = true
                        scope.launch {
                            clearImageCacheOnly(context)
                            imageCacheBytes = computeImageCacheBytes(context)
                            isClearingCache = false
                            Toast.makeText(
                                context,
                                context.getString(R.string.settings_cache_cleared),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                },
                enabled = !isClearingCache,
                shape = btnShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .onFocusChanged { clearFocused = it.isFocused }
                    .remoteFocus(clearFocused, btnShape)
                    .testTag("diag_clear_cache_button"),
            ) {
                Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = SoftOrchid)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.settings_clear_cache), color = TextPrimary)
            }
        }

        // Device & Build Section
        DiagSectionCard(icon = Icons.Rounded.DeveloperBoard, title = stringResource(R.string.diag_device_title)) {
            DiagMetricRow(
                label = stringResource(R.string.diag_android_version),
                value = "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})",
            )
            DiagMetricRow(
                label = stringResource(R.string.diag_device_type),
                value = if (isTv) stringResource(R.string.diag_type_tv) else stringResource(R.string.diag_type_mobile),
            )
            DiagMetricRow(
                label = stringResource(R.string.diag_build_type),
                value = "${BuildConfig.VERSION_NAME} (${BuildConfig.BUILD_TYPE})",
            )
            DiagMetricRow(
                label = stringResource(R.string.settings_low_end_mode),
                value = if (lowEndMode) stringResource(R.string.logos_on) else stringResource(R.string.logos_off),
            )
        }
    }
}

@Composable
private fun DiagSectionCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BorderSubtle, shape),
        color = CardSurface,
        shape = shape,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(CardSurfaceHigh, RoundedCornerShape(9.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = PurpleGlow, modifier = Modifier.size(19.dp))
                }
                Text(text = title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            }
            content()
        }
    }
}

@Composable
private fun DiagMetricRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = TextPrimary,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = valueColor,
        )
    }
}

private suspend fun readRamSnapshot(context: Context): RamSnapshot = withContext(Dispatchers.IO) {
    val rt = Runtime.getRuntime()
    val heapUsedMb = (rt.totalMemory() - rt.freeMemory()) / (1024.0 * 1024.0)
    val heapMaxMb = rt.maxMemory() / (1024.0 * 1024.0)
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val memInfo = ActivityManager.MemoryInfo()
    am?.getMemoryInfo(memInfo)
    RamSnapshot(
        heapUsedMb = heapUsedMb,
        heapMaxMb = heapMaxMb,
        totalRamMb = memInfo.totalMem / (1024L * 1024L),
        availRamMb = memInfo.availMem / (1024L * 1024L),
        isLowMemory = memInfo.lowMemory,
    )
}

private suspend fun scanVideoDecoders(): List<CodecInfoRow> = withContext(Dispatchers.IO) {
    val targets = listOf(
        "H.264 / AVC" to "video/avc",
        "H.265 / HEVC" to "video/hevc",
        "VP9" to "video/x-vnd.on2.vp9",
        "AV1" to "video/av01",
        "MPEG-2" to "video/mpeg2",
    )
    val codecs = runCatching { MediaCodecList(MediaCodecList.ALL_CODECS).codecInfos }
        .getOrDefault(emptyArray())
        .filter { !it.isEncoder }

    targets.map { (label, mime) ->
        var hw = false
        var sw = false
        for (info in codecs) {
            if (info.supportedTypes.any { it.equals(mime, ignoreCase = true) }) {
                val isHardware = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    info.isHardwareAccelerated
                } else {
                    val name = info.name.lowercase()
                    !name.startsWith("omx.google.") && !name.startsWith("c2.android.") && !name.contains(".sw.")
                }
                if (isHardware) hw = true else sw = true
            }
        }
        CodecInfoRow(label = label, mime = mime, hwSupported = hw, swSupported = sw)
    }
}
