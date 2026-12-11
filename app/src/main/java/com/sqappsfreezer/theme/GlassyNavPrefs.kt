package com.sqappsfreezer.theme

import android.content.Context

/**
 * Synchronous theme prefs (SharedPreferences) so the first frame is already correct
 * (zero theme flash). Read before setContent in MainActivity.
 */
class GlassyNavPrefs(context: Context) {
    private val sp = context.getSharedPreferences("sqapps_theme_prefs", Context.MODE_PRIVATE)

    var variant: GlassyNavVariant
        get() = GlassyNavVariant.fromId(sp.getString(KEY_VARIANT, null))
        set(v) = sp.edit().putString(KEY_VARIANT, v.id).apply()

    var themeMode: ThemeMode
        get() = ThemeMode.fromId(sp.getString(KEY_MODE, null))
        set(v) = sp.edit().putString(KEY_MODE, v.id).apply()

    var glassBlur: Boolean
        get() = sp.getBoolean(KEY_BLUR, true)
        set(v) = sp.edit().putBoolean(KEY_BLUR, v).apply()

    /**
     * Motion is ON by default so the nav matches the reference video.
     * Users can still turn it off in Settings (accessibility / low-end devices).
     */
    var reduceMotion: Boolean
        get() = sp.getBoolean(KEY_REDUCE_MOTION, false)
        set(v) = sp.edit().putBoolean(KEY_REDUCE_MOTION, v).apply()

    /**
     * ON  -> live SQAF.html animation as the backdrop (replaces the BVC logo).
     * OFF -> the static BVC logo backdrop (default).
     */
    var backgroundAnimation: Boolean
        get() = sp.getBoolean(KEY_BG_ANIM, false)
        set(v) = sp.edit().putBoolean(KEY_BG_ANIM, v).apply()

    /** Snapshots for the first composition. */
    data class Snapshot(
        val variant: GlassyNavVariant,
        val themeMode: ThemeMode,
        val glassBlur: Boolean,
        val reduceMotion: Boolean,
        val backgroundAnimation: Boolean
    )

    fun snapshot(): Snapshot = Snapshot(variant, themeMode, glassBlur, reduceMotion, backgroundAnimation)

    fun reset() {
        sp.edit().clear().apply()
    }

    private companion object {
        const val KEY_VARIANT = "glassy_nav_variant"
        const val KEY_MODE = "theme_mode"
        const val KEY_BLUR = "glassy_nav_blur"
        const val KEY_REDUCE_MOTION = "glassy_nav_reduce_motion"
        const val KEY_BG_ANIM = "background_animation"
    }
}
