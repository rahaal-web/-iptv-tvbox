package com.example.ui.player

import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * Keeps the screen awake, hides system bars for immersive playback, and locks sensor-landscape
 * while inside the player, then restores the previous orientation on exit so mobile stays flexible.
 */
@Composable
fun PlayerLandscapeFullscreenEffect(activity: Activity?) {
    DisposableEffect(activity) {
        if (activity == null) {
            return@DisposableEffect onDispose {}
        }
        val window = activity.window
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        val previousBehavior = insetsController.systemBarsBehavior
        val previousOrientation = activity.requestedOrientation

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        insetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController.hide(WindowInsetsCompat.Type.systemBars())
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE

        onDispose {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            insetsController.show(WindowInsetsCompat.Type.systemBars())
            insetsController.systemBarsBehavior = previousBehavior
            activity.requestedOrientation = previousOrientation
        }
    }
}
