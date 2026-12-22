package org.polyfrost.polyzoom

import net.fabricmc.api.ClientModInitializer
import net.minecraft.client.renderer.LevelRenderer
import org.polyfrost.oneconfig.api.ui.v1.ModToggles

object PolyZoom : ClientModInitializer {
    private val config = ZoomConfig(KeybindConfig())
    private val zoom = ZoomHelper(config, false)
    private val secondaryZoom = ZoomHelper(config, true)

    private var zooming = false
    private var secondaryZooming = false
    private var scrollSteps = 0
    private var divisor = 1.0
    private var lastWorldDivisor = 1.0
    private var handPass = false

    override fun onInitializeClient() {
        // Fabric Loader creates this object for the entrypoint, which sets up everything above
    }

    fun onZoomKey(down: Boolean) {
        if (!toggling()) {
            zooming = down
        } else if (down) {
            zooming = !zooming
        }
    }

    fun onSecondaryZoomKey(down: Boolean) {
        if (!toggling()) {
            secondaryZooming = down
        } else if (down) {
            secondaryZooming = !secondaryZooming
        }
    }

    private fun toggling() = config.zoomKeyBehaviour == "toggle"

    fun addScrollStep(delta: Int) {
        scrollSteps = Math.clamp((scrollSteps + delta).toLong(), zoom.minTiers(), config.scrollStepCount)
    }

    @JvmStatic
    fun consumeScroll(dWheel: Int): Int {
        if (dWheel == 0 || !zooming || !config.scrollZoom || config.keybinds.keybindScrolling) return dWheel
        addScrollStep(if (dWheel > 0) 1 else -1)
        return 0
    }

    @JvmStatic
    fun tick() {
        if (!ModToggles.isEnabled(TOGGLE_KEY)) {
            zooming = false
            secondaryZooming = false
            scrollSteps = 0
        }
        addScrollStep(0)
        zoom.tick(zooming, scrollSteps, 0.05)
        secondaryZoom.tick(secondaryZooming, scrollSteps, 0.05)
    }

    @JvmStatic
    fun zoomFov(fov: Float, tickDelta: Float, worldPass: Boolean, levelRenderer: LevelRenderer): Float {
        if (!zooming) {
            if (!config.retainZoomSteps) scrollSteps = 0
            zoom.reset()
        }
        divisor = zoom.getZoomDivisor(tickDelta) * secondaryZoom.getZoomDivisor(tickDelta)
        handPass = !worldPass
        if (!worldPass) return if (config.affectHandFov) (fov / divisor).toFloat() else fov
        if (divisor != lastWorldDivisor) {
            lastWorldDivisor = divisor
            levelRenderer.onViewChanged()
        }
        return (fov / divisor).toFloat()
    }

    @JvmStatic
    fun useCinematicCamera(): Boolean = secondaryZooming || (zooming && config.cinematicCamera > 0)

    @JvmStatic
    fun cinematicSmoothness(smoother: Float): Float {
        if (!zooming || config.cinematicCamera <= 0) return smoother
        return (smoother / (config.cinematicCamera / 100.0)).toFloat()
    }

    @JvmStatic
    fun relativeSensitivity(multiplier: Float): Float =
        (multiplier / lerp(config.relativeSensitivity / 100.0, 1.0, divisor)).toFloat()

    @JvmStatic
    fun relativeViewBobbing(bob: Float): Float {
        if (!config.relativeViewBobbing) return bob
        if (handPass) return if (config.affectHandFov) (bob / divisor).toFloat() else bob
        return (bob / lerp(0.2, 1.0, divisor)).toFloat()
    }

    @JvmStatic
    fun hideHud(): Boolean = secondaryZooming && config.secondaryHideHUDOnZoom
}
