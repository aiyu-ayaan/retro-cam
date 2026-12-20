package com.aiyu.retrocam

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.view.ViewTreeObserver
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.aiyu.retrocam.ui.theme.RetroCamTheme

/** `drawable/splash_mark` runs 1000ms from process start; onCreate is ~200ms in, so the first frame waits the rest. */
private const val SPLASH_MS = 800L

class MainActivity : ComponentActivity() {
    /** Android 12+ drops the system splash at the first drawn frame, so hold that frame on a cold start. */
    private fun holdSplash(coldStart: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || !coldStart) return
        val until = SystemClock.uptimeMillis() + SPLASH_MS
        val content = findViewById<View>(android.R.id.content)
        content.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                if (SystemClock.uptimeMillis() < until) return false
                content.viewTreeObserver.removeOnPreDrawListener(this)
                return true
            }
        })
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Dark-only app: light system-bar icons on a transparent bar.
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        holdSplash(savedInstanceState == null)
        val granted = checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        val start: Route = when {
            !Prefs.onboarded(this) -> Route.Landing
            granted -> Route.Camera
            else -> Route.Permission
        }
        setContent { RetroCamTheme { RetroCamNavHost(start) } }
    }
}
