package org.polyfrost.polyzoom

import java.util.Locale
import java.util.function.DoubleUnaryOperator
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

enum class Transition(private val forward: DoubleUnaryOperator, private val backward: DoubleUnaryOperator? = null) {
    INSTANT({ it }),
    LINEAR({ it }),
    EASE_IN_SINE({ 1 - cos(it * PI / 2) }, { acos(1 - it) * 2 / PI }),
    EASE_OUT_SINE({ sin(it * PI / 2) }, { asin(it) * 2 / PI }),
    EASE_IN_OUT_SINE({ -(cos(PI * it) - 1) / 2 }),
    EASE_IN_QUAD({ it * it }, { sqrt(it) }),
    EASE_OUT_QUAD({ 1 - (1 - it) * (1 - it) }, { 1 - sqrt(1 - it) }),
    EASE_IN_OUT_QUAD({ if (it < 0.5) 2 * it * it else 1 - (2 - 2 * it).pow(2.0) / 2 }),
    EASE_IN_CUBIC({ it * it * it }, { it.pow(1 / 3.0) }),
    EASE_OUT_CUBIC({ 1 - (1 - it).pow(3.0) }, { 1 - (1 - it).pow(1 / 3.0) }),
    EASE_IN_OUT_CUBIC({ if (it < 0.5) 4 * it * it * it else 1 - (2 - 2 * it).pow(3.0) / 2 }),
    EASE_IN_EXP({ exp(10 * it) }, { log(1023 * it + 1) }),
    EASE_OUT_EXP({ 1 - exp(10 - 10 * it) }, { 1 - log(1023 * (1 - it) + 1) }),
    EASE_IN_OUT_EXP({ if (it < 0.5) exp(20 * it) / 2 else 1 - exp(20 - 20 * it) / 2 }),
    ;

    fun apply(t: Double): Double = forward.applyAsDouble(t)

    fun inverse(x: Double): Double = checkNotNull(backward).applyAsDouble(x)

    fun hasInverse(): Boolean = backward != null

    fun opposite(): Transition = when (this) {
        EASE_IN_SINE -> EASE_OUT_SINE
        EASE_OUT_SINE -> EASE_IN_SINE
        EASE_IN_QUAD -> EASE_OUT_QUAD
        EASE_OUT_QUAD -> EASE_IN_QUAD
        EASE_IN_CUBIC -> EASE_OUT_CUBIC
        EASE_OUT_CUBIC -> EASE_IN_CUBIC
        EASE_IN_EXP -> EASE_OUT_EXP
        EASE_OUT_EXP -> EASE_IN_EXP
        else -> this
    }
}

// internal rather than private, so the curves above call them without a synthetic accessor
internal fun exp(e: Double): Double = (2.0.pow(e) - 1) / 1023

internal fun log(v: Double): Double = ln(v) / (10 * ln(2.0))

/**
 * Parses Zoomify's serialized form. Unknown names fall back rather than break rendering.
 */
internal fun transitionOf(serializedName: String): Transition =
    try {
        Transition.valueOf(serializedName.uppercase(Locale.ROOT))
    } catch (_: IllegalArgumentException) {
        Transition.EASE_OUT_EXP
    }
