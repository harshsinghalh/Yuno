package com.yuno

import kotlin.math.max

/** Source pull-refresh.js: linear 0..72, 0.48 beyond, cap 118, release >=56.
 * DP mapping is deliberate; native gestures do not depend on physical density. */
internal object SakugaPullPhysics {
    const val ARM_DP = 56f
    const val MAX_RAW_DP = 118f
    private const val KNEE = 72f
    private const val RESISTANCE = .48f

    fun eased(raw: Float): Float {
        val d = raw.coerceIn(0f, MAX_RAW_DP)
        return if (d <= KNEE) d else KNEE + (d - KNEE) * RESISTANCE
    }

    fun rawForEased(value: Float): Float {
        val d = value.coerceIn(0f, eased(MAX_RAW_DP))
        return if (d <= KNEE) d else KNEE + (d - KNEE) / RESISTANCE
    }

    // Reserve actual feed space so the liquid never covers a video thumbnail.
    // Scale the source's desktop demo silhouette down to a mobile refresh slot.
    fun gap(pullDp: Float, refreshing: Boolean, snapPulse: Float): Float {
        val p = pullDp.coerceIn(0f, eased(MAX_RAW_DP))
        val dragged = p * .78f + 36f * (p / 12f).coerceIn(0f, 1f)
        return max(dragged, max(if (refreshing) 48f else 0f, 78f * (snapPulse / .45f).coerceIn(0f,1f)))
    }
}
