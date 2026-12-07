package com.se2521.widget

import android.content.Context
import android.graphics.Color

data class WidgetColors(
    val bgHex: String = "#1F2737",
    val rightBgHex: String = "#171D29",
    val accentHex: String = "#A8C7FA",
    val onlineHex: String = "#34D399",
    val textHex: String = "#F8FAFC"
)

object WidgetPrefs {
    private const val PREFS_NAME = "se2521_widget_prefs"
    private const val KEY_SCHEDULE_JSON = "schedule_json"
    private const val KEY_BG = "color_bg"
    private const val KEY_RIGHT_BG = "color_right_bg"
    private const val KEY_ACCENT = "color_accent"
    private const val KEY_ONLINE = "color_online"
    private const val KEY_TEXT = "color_text"

    fun getScheduleJson(context: Context): String? =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SCHEDULE_JSON, null)

    fun saveScheduleJson(context: Context, json: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_SCHEDULE_JSON, json).apply()
    }

    fun getColors(context: Context): WidgetColors {
        val p = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return WidgetColors(
            bgHex = p.getString(KEY_BG, "#1F2737") ?: "#1F2737",
            rightBgHex = p.getString(KEY_RIGHT_BG, "#171D29") ?: "#171D29",
            accentHex = p.getString(KEY_ACCENT, "#A8C7FA") ?: "#A8C7FA",
            onlineHex = p.getString(KEY_ONLINE, "#34D399") ?: "#34D399",
            textHex = p.getString(KEY_TEXT, "#F8FAFC") ?: "#F8FAFC"
        )
    }

    fun saveColors(context: Context, colors: WidgetColors) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BG, colors.bgHex)
            .putString(KEY_RIGHT_BG, colors.rightBgHex)
            .putString(KEY_ACCENT, colors.accentHex)
            .putString(KEY_ONLINE, colors.onlineHex)
            .putString(KEY_TEXT, colors.textHex)
            .apply()
    }

    fun parseColorSafe(hex: String, fallback: String): Int = try {
        Color.parseColor(if (hex.startsWith("#")) hex else "#$hex")
    } catch (_: Exception) {
        Color.parseColor(fallback)
    }
}
