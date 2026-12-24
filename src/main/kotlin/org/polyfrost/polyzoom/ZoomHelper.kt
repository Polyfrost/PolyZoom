package org.polyfrost.polyzoom

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class ZoomHelper(private val c: ZoomConfig, private val secondary: Boolean) {
    private var prevInitial = 0.0
    private var initial = 0.0
    private var prevTarget = 0.0
    private var goingIn = true
    private var justSwapped = false
    private var zoomingLastTick = false
    private var active = Transition.LINEAR
    private var inactive = Transition.LINEAR

    private var prevScroll = 0.0
    private var scroll = 0.0
    private var lastTier = 0

    private var resetting = false
    private var resetMultiplier = 0.0

    private fun transitionIn() = if (secondary) Transition.LINEAR else transitionOf(c.zoomInTransition)
    private fun transitionOut() = if (secondary) Transition.LINEAR else transitionOf(c.zoomOutTransition)
    private fun timeIn() = if (secondary) c.secondaryZoomInTime else c.zoomInTime
    private fun timeOut() = if (secondary) c.secondaryZoomOutTime else c.zoomOutTime
    private fun zoomAmount() = if (secondary) c.secondaryZoomAmount else c.initialZoom
    private fun maxTiers() = if (secondary) 0 else c.scrollStepCount

    // Scrolling out stops at normal FOV
    fun minTiers(): Int {
        val stepMultiplier = c.zoomPerStep / 100.0
        if (secondary || stepMultiplier <= 1.0) return 0
        val stepsToNormalFov = ceil(ln(zoomAmount().toDouble()) / ln(stepMultiplier)).toInt()
        return -Math.clamp(stepsToNormalFov.toLong(), 0, maxTiers())
    }

    private fun smoothness() = if (secondary) 1.0 else lerp(c.scrollZoomSmoothness / 100.0, 1.0, 0.1)

    fun tick(zooming: Boolean, tiers: Int, dt: Double) {
        if (zooming && !zoomingLastTick) resetting = false
        prevInitial = initial
        initial = tickTransition(if (zooming) 1.0 else 0.0, initial, dt)
        if (justSwapped) {
            justSwapped = false
            prevInitial = active.inverse(inactive.apply(prevInitial))
        }
        if (!initialIsSmooth()) prevInitial = initial
        zoomingLastTick = zooming

        if (abs(tiers) > abs(lastTier)) resetting = false
        prevScroll = scroll
        scroll = tickSmooth(if (maxTiers() > 0) tiers.toDouble() / maxTiers() else 0.0, scroll, dt)
        if (!initialIsSmooth()) prevInitial = initial
        lastTier = tiers
    }

    fun getZoomDivisor(tickDelta: Float): Double {
        val t = if (initialIsSmooth()) active.apply(lerp(tickDelta.toDouble(), prevInitial, initial)) else initial
        val base = 1 / lerp(t, 1.0, if (resetting) resetMultiplier else 1.0 / zoomAmount())
        val scrollT = when {
            resetting -> 0.0
            smoothness() != 1.0 -> lerp(tickDelta.toDouble(), prevScroll, scroll)
            else -> scroll
        }

        val divisor = Math.clamp(base * (c.zoomPerStep / 100.0).pow(scrollT * maxTiers()), 1.0, 500.0)

        if (initial == 0.0 && scroll == 0.0) resetting = false
        if (!resetting) resetMultiplier = 1 / divisor
        return divisor
    }

    fun reset() {
        if (!resetting && scroll != 0.0) {
            resetting = true
            prevScroll = 0.0
            scroll = 0.0
        }
    }

    private fun tickTransition(target: Double, previous: Double, dt: Double): Double {
        var current = previous
        if (target != current) {
            val up = target > current
            active = if (up) transitionIn() else transitionOut().opposite()
            inactive = if (up) transitionOut().opposite() else transitionIn()
            if ((if (up) prevTarget < target else prevTarget > target) && active.hasInverse()) {
                justSwapped = true
                current = active.inverse(inactive.apply(current))
            }
        }
        prevTarget = target
        if (active == Transition.INSTANT) return target

        if (target > current) {
            goingIn = true
            return min(current + dt / timeIn(), target)
        }
        if (target < current) {
            goingIn = false
            return max(current - dt / timeOut(), target)
        }
        goingIn = true
        return target
    }

    private fun initialIsSmooth(): Boolean {
        if (justSwapped || active == Transition.INSTANT) return false
        return (if (goingIn) timeIn() else timeOut()) > 0.0
    }

    private fun tickSmooth(target: Double, current: Double, dt: Double): Double {
        val s = smoothness()
        if (s == 1.0) return target
        val step = abs(target - current) * s / 0.05 * dt
        return if (target > current) min(current + step, target) else max(current - step, target)
    }
}

internal fun lerp(delta: Double, start: Double, end: Double): Double = start + delta * (end - start)
