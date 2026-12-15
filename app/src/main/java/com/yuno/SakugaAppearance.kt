package com.yuno

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * One APK, two live-switchable styles and three animation intensity levels.
 *
 * This is a migration foundation, NOT a claim that all 30 upstream effects are ported.
 * Keep the existing LiquidGlassSetting so the real in-tree lens shader is used
 * on platforms which support it.
 */
internal object SakugaAppearance {
    enum class Style(val title: String) {
        Original("Original Sakuga"),
        Glass("Liquid Glass Sakuga"),
    }

    enum class MotionLevel(val title: String) {
        Minimal("Minimal"),
        Original("Original"),
        Cinematic("Cinematic"),
    }

    private var prefs: SharedPreferences? = null

    var style by mutableStateOf(Style.Original)
        private set
    var motion by mutableStateOf(MotionLevel.Original)
        private set

    fun init(context: Context) {
        prefs = context.getSharedPreferences("sakuga_appearance", Context.MODE_PRIVATE)
        style = Style.entries.firstOrNull { it.name == prefs?.getString("style", null) }
            ?: if (LiquidGlassSetting.enabled) Style.Glass else Style.Original
        motion = MotionLevel.entries.firstOrNull { it.name == prefs?.getString("motion", null) }
            ?: MotionLevel.Original
        // Do not start an expensive glass shader on unsupported OS versions.
        LiquidGlassSetting.set(style == Style.Glass)
    }

    fun chooseStyle(next: Style) {
        style = next
        prefs?.edit()?.putString("style", next.name)?.apply()
        LiquidGlassSetting.set(next == Style.Glass)
    }

    fun chooseMotion(next: MotionLevel) {
        motion = next
        prefs?.edit()?.putString("motion", next.name)?.apply()
    }

    val effectsEnabled: Boolean
        get() = motion != MotionLevel.Minimal

    val intensity: Float
        get() = when (motion) {
            MotionLevel.Minimal -> 0f
            MotionLevel.Original -> 1f
            MotionLevel.Cinematic -> 1.35f
        }
}
