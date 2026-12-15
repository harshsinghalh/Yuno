package com.yuno

import android.content.Context
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.AnimationSpec

/**
 * Native Compose motion tokens ported from the user's Sakuga VFX reference.
 * Do not use a WebView for controls; it breaks Media3's surface and touch routing.
 *
 * Tuning rule: spring motion must be deterministic and respect reduced motion.
 */
internal object SakugaMotion {
    const val PressCompression = 0.92f
    const val SeekCompression = 0.88f
    const val TabStretch = 0.16f
    const val Overshoot = 0.08f
    const val TouchTargetDp = 48

    fun <T> responsive(): AnimationSpec<T> =
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 850f)

    fun <T> settle(): AnimationSpec<T> =
        spring(dampingRatio = 0.74f, stiffness = 450f)
}

/** Per-flavor glass defaults, separate from the in-app optional glass switch. */
internal fun flavorDefaultGlass(context: Context): Boolean =
    BuildConfig.DEFAULT_LIQUID_GLASS && isGlassSupported()
