package com.aiyu.retrocam

import android.content.Context

/** Tiny app flags. shortcut: SharedPreferences for one boolean; move to DataStore with the settings backlog item. */
object Prefs {
    private fun prefs(context: Context) = context.getSharedPreferences("retrocam", Context.MODE_PRIVATE)
    fun onboarded(context: Context) = prefs(context).getBoolean("onboarded", false)
    fun setOnboarded(context: Context) = prefs(context).edit().putBoolean("onboarded", true).apply()
}
