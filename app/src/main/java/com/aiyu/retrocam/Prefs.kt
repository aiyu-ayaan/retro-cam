package com.aiyu.retrocam

import android.content.Context
import androidx.camera.core.ImageCapture
import com.aiyu.retrocam.core.camera.Aspect
import com.aiyu.retrocam.core.camera.WatermarkSpec

/** App flags and camera settings. shortcut: SharedPreferences; move to DataStore with the settings backlog item. */
object Prefs {
    private fun prefs(context: Context) = context.getSharedPreferences("retrocam", Context.MODE_PRIVATE)
    fun onboarded(context: Context) = prefs(context).getBoolean("onboarded", false)
    fun setOnboarded(context: Context) = prefs(context).edit().putBoolean("onboarded", true).apply()
    fun tipsSeen(context: Context) = prefs(context).getBoolean("tips_seen", false)
    fun setTipsSeen(context: Context) = prefs(context).edit().putBoolean("tips_seen", true).apply()

    /** Photos carry the phone's last known location in EXIF. Off until the user turns it on and grants the permission. */
    fun geotag(context: Context) = prefs(context).getBoolean("geotag", false)
    fun setGeotag(context: Context, on: Boolean) = prefs(context).edit().putBoolean("geotag", on).apply()
    fun haptics(context: Context) = prefs(context).getBoolean("haptics", true)
    fun setHaptics(context: Context, on: Boolean) = prefs(context).edit().putBoolean("haptics", on).apply()
    fun resetTips(context: Context) = prefs(context).edit().putBoolean("tips_seen", false).apply()

    data class Settings(
        val camera: String?, val flash: Int, val date: Boolean, val aspect: Aspect,
        val frame: Boolean, val timer: Int, val grid: Boolean,
        val watermark: Boolean = false, val wmDate: Boolean = false, val wmText: String = "",
    ) {
        val watermarkSpec get() = if (watermark) WatermarkSpec(wmDate, wmText) else null
    }

    fun settings(context: Context) = prefs(context).run {
        Settings(
            camera = getString("camera", null),
            flash = getInt("flash", ImageCapture.FLASH_MODE_OFF),
            date = getBoolean("date", false),
            aspect = runCatching { Aspect.valueOf(getString("aspect", null)!!) }.getOrDefault(Aspect.THREE_FOUR),
            frame = getBoolean("frame", false),
            timer = getInt("timer", 0),
            grid = getBoolean("grid", false),
            watermark = getBoolean("watermark", false),
            wmDate = getBoolean("wm_date", false),
            wmText = getString("wm_text", "") ?: "",
        )
    }

    fun saveSettings(context: Context, s: Settings) = prefs(context).edit()
        .putString("camera", s.camera).putInt("flash", s.flash).putBoolean("date", s.date).putString("aspect", s.aspect.name)
        .putBoolean("frame", s.frame).putInt("timer", s.timer).putBoolean("grid", s.grid)
        .putBoolean("watermark", s.watermark).putBoolean("wm_date", s.wmDate).putString("wm_text", s.wmText.take(WatermarkSpec.MAX_TEXT))
        .apply()
}
