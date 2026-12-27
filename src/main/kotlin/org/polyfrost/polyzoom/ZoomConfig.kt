package org.polyfrost.polyzoom

import org.polyfrost.oneconfig.api.config.v1.Config
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.ValueFormatter
import org.polyfrost.oneconfig.api.config.v1.annotations.Button
import org.polyfrost.oneconfig.api.config.v1.annotations.Dropdown
import org.polyfrost.oneconfig.api.config.v1.annotations.Include
import org.polyfrost.oneconfig.api.config.v1.annotations.Slider
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch
import org.polyfrost.oneconfig.api.notifications.v1.Notifications
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.ModToggles
import org.polyfrost.oneconfig.api.ui.v1.OptionWidgets
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

private const val OLD_SWITCH = "modEnabled"

// set while an old "modEnabled": false is still in zoomify.json, waiting to be moved over to ZoomToggle
private var pending: ZoomConfig? = null
private var toggleReady = false

class ZoomConfig(@JvmField internal val keybinds: KeybindConfig) : Config("zoomify.json", null, "PolyZoom", Category.QOL) {
    @Dropdown(title = "polyzoom.config.zoom-key-behaviour", subcategory = "polyzoom.config.subcategory.keybinds", options = ["hold", "toggle"])
    @JvmField
    var zoomKeyBehaviour = "hold"

    @Slider(title = "polyzoom.config.initial-zoom", description = "polyzoom.config.initial-zoom.description", subcategory = "polyzoom.config.subcategory.zoom", min = 1f, max = 50f, formatter = Times::class)
    @JvmField
    var initialZoom = 4

    @Slider(title = "polyzoom.config.zoom-in-time", description = "polyzoom.config.zoom-in-time.description", subcategory = "polyzoom.config.subcategory.zoom", min = 0f, max = 5f, step = 0.05f, formatter = Seconds::class)
    @JvmField
    var zoomInTime = 1.0

    @Slider(title = "polyzoom.config.zoom-out-time", description = "polyzoom.config.zoom-out-time.description", subcategory = "polyzoom.config.subcategory.zoom", min = 0f, max = 5f, step = 0.05f, formatter = Seconds::class)
    @JvmField
    var zoomOutTime = 0.5

    @Dropdown(title = "polyzoom.config.zoom-in-transition", description = "polyzoom.config.zoom-in-transition.description", subcategory = "polyzoom.config.subcategory.zoom", options = ["instant", "linear", "ease_in_sine", "ease_out_sine", "ease_in_out_sine", "ease_in_quad",
        "ease_out_quad", "ease_in_out_quad", "ease_in_cubic", "ease_out_cubic", "ease_in_out_cubic",
        "ease_in_exp", "ease_out_exp", "ease_in_out_exp"])
    @JvmField
    var zoomInTransition = "ease_out_exp"

    @Dropdown(title = "polyzoom.config.zoom-out-transition", description = "polyzoom.config.zoom-out-transition.description", subcategory = "polyzoom.config.subcategory.zoom", options = ["instant", "linear", "ease_in_sine", "ease_out_sine", "ease_in_out_sine", "ease_in_quad",
        "ease_out_quad", "ease_in_out_quad", "ease_in_cubic", "ease_out_cubic", "ease_in_out_cubic",
        "ease_in_exp", "ease_out_exp", "ease_in_out_exp"])
    @JvmField
    var zoomOutTransition = "ease_out_exp"

    @Switch(title = "polyzoom.config.affect-hand-fov", description = "polyzoom.config.affect-hand-fov.description", subcategory = "polyzoom.config.subcategory.zoom")
    @JvmField
    var affectHandFov = true

    @Switch(title = "polyzoom.config.retain-zoom-steps", description = "polyzoom.config.retain-zoom-steps.description", subcategory = "polyzoom.config.subcategory.scrolling")
    @JvmField
    var retainZoomSteps = false

    @Switch(title = "polyzoom.config.scroll-zoom", description = "polyzoom.config.scroll-zoom.description", subcategory = "polyzoom.config.subcategory.scrolling")
    @JvmField
    var scrollZoom = true

    @Slider(title = "polyzoom.config.scroll-step-count", description = "polyzoom.config.scroll-step-count.description", subcategory = "polyzoom.config.subcategory.scrolling", min = 0f, max = 50f)
    @JvmField
    var scrollStepCount = 10

    @Slider(title = "polyzoom.config.zoom-per-step", description = "polyzoom.config.zoom-per-step.description", subcategory = "polyzoom.config.subcategory.scrolling", min = 100f, max = 500f, formatter = PercentAsTimes::class)
    @JvmField
    var zoomPerStep = 150

    @Slider(title = "polyzoom.config.scroll-zoom-smoothness", description = "polyzoom.config.scroll-zoom-smoothness.description", subcategory = "polyzoom.config.subcategory.scrolling", min = 0f, max = 100f, formatter = Percent::class)
    @JvmField
    var scrollZoomSmoothness = 70

    @Slider(title = "polyzoom.config.relative-sensitivity", description = "polyzoom.config.relative-sensitivity.description", subcategory = "polyzoom.config.subcategory.camera", min = 0f, max = 100f, formatter = Percent::class)
    @JvmField
    var relativeSensitivity = 100

    @Switch(title = "polyzoom.config.relative-view-bobbing", description = "polyzoom.config.relative-view-bobbing.description", subcategory = "polyzoom.config.subcategory.camera")
    @JvmField
    var relativeViewBobbing = true

    @Slider(title = "polyzoom.config.cinematic-camera", description = "polyzoom.config.cinematic-camera.description", subcategory = "polyzoom.config.subcategory.camera", min = 0f, max = 100f, formatter = Percent::class)
    @JvmField
    var cinematicCamera = 0

    @Slider(title = "polyzoom.config.secondary-zoom-amount", subcategory = "polyzoom.config.subcategory.secondary-zoom", min = 1f, max = 50f, formatter = Times::class)
    @JvmField
    var secondaryZoomAmount = 4

    @Slider(title = "polyzoom.config.secondary-zoom-in-time", subcategory = "polyzoom.config.subcategory.secondary-zoom", min = 0f, max = 30f, step = 0.5f, formatter = Seconds::class)
    @JvmField
    var secondaryZoomInTime = 10.0

    @Slider(title = "polyzoom.config.secondary-zoom-out-time", subcategory = "polyzoom.config.subcategory.secondary-zoom", min = 0f, max = 30f, step = 0.5f, formatter = Seconds::class)
    @JvmField
    var secondaryZoomOutTime = 1.0

    @Switch(title = "polyzoom.config.secondary-hide-hud-on-zoom", subcategory = "polyzoom.config.subcategory.secondary-zoom")
    @JvmField
    var secondaryHideHUDOnZoom = true

    // passthrough options
    @Include
    @JvmField
    var spyglassBehaviour = "combine"

    @Include
    @JvmField
    var spyglassOverlayVisibility = "holding"

    @Include
    @JvmField
    var spyglassSoundBehaviour = "with_overlay"

    @Button(title = "polyzoom.config.default-preset", description = "polyzoom.config.default-preset.description", text = "polyzoom.config.default-preset.text", subcategory = "polyzoom.config.subcategory.presets")
    private fun defaultPreset() {
        applyPreset("Default", emptyMap())
    }

    @Button(title = "OptiFine", description = "polyzoom.config.optifine-preset.description", text = "polyzoom.config.optifine-preset.text", subcategory = "polyzoom.config.subcategory.presets")
    private fun optifinePreset() {
        applyPreset(
            "OptiFine",
            mapOf(
                "zoomInTransition" to "instant",
                "zoomOutTransition" to "instant",
                "scrollZoom" to false,
                "relativeSensitivity" to 0,
                "relativeViewBobbing" to false,
                "cinematicCamera" to 100,
            ),
        )
    }

    @Button(title = "OK Zoomer", description = "polyzoom.config.ok-zoomer-preset.description", text = "polyzoom.config.ok-zoomer-preset.text", subcategory = "polyzoom.config.subcategory.presets")
    private fun okZoomerPreset() {
        applyPreset(
            "OK Zoomer",
            mapOf(
                "zoomInTime" to 0.25,
                "zoomOutTime" to 0.25,
                "relativeSensitivity" to 50,
                "relativeViewBobbing" to false,
                "scrollZoomSmoothness" to 25,
            ),
        )
    }

    // OptionWidgets is the only way to redraw options that change while the config screen is open
    @OptIn(ExperimentalOneConfigUiApi::class)
    private fun applyPreset(name: String, changes: Map<String, Any>) {
        for (property in tree.map.values) {
            if (property !is Property<*>) continue
            val defaultValue = property.getMetadata<Any>("default")
            if (defaultValue == null || defaultValue is OneConfigKeybind) continue
            Property.recast<Any>(property).set(changes[property.id] ?: defaultValue)
            OptionWidgets.refresh(property)
        }
        save()
        Notifications.success("Preset Applied", "PolyZoom applied the $name preset.")
    }

    override fun makeTree(): Tree? {
        val tree: Tree = super.makeTree() ?: return null
        keybinds.addViews(tree)
        // views are added at the end, so move these after them to keep Keybind Scrolling under Scroll Zoom
        for (id in arrayOf("scrollStepCount", "zoomPerStep", "scrollZoomSmoothness")) {
            tree.remove(id)?.let { tree.put(it) }
        }
        for (id in arrayOf("zoomKeyBehaviour", "zoomInTransition", "zoomOutTransition")) {
            val option = tree.getProp(id)
            val values = option.getMetadata<Array<String>>("options") ?: continue
            option.addMetadata("optionValues", values.asList())
            option.addMetadata("optionLabels", values.map(::label))
        }
        return tree
    }

    override fun onInitialized(tree: Tree) {
        keybinds.viewsLoaded()
        pending = null
        val old = tree[OLD_SWITCH]
        if (old is Property<*>) {
            if (old.get() == false) {
                pending = this
            } else {
                tree.remove(OLD_SWITCH)
                save()
            }
        }
        // on a profile switch the new profile's toggles load after this, so ZoomToggle migrates once they have
        if (!ConfigManager.isRebindingProfiles()) migrateEnabled(false)
    }

    internal class Times : ValueFormatter {
        override fun format(value: Number): String = number(value.toDouble()) + "x"
    }

    internal class PercentAsTimes : ValueFormatter {
        override fun format(value: Number): String = number(value.toDouble() / 100) + "x"
    }

    internal class Seconds : ValueFormatter {
        override fun format(value: Number): String = number(value.toDouble()) + "s"
    }

    internal class Percent : ValueFormatter {
        override fun format(value: Number): String = number(value.toDouble()) + "%"
    }
}

@Synchronized
internal fun migrateEnabled(fromToggle: Boolean) {
    if (fromToggle) toggleReady = true
    val config = pending
    if (!toggleReady || config == null) return
    ModToggles.setEnabled(TOGGLE_KEY, false)
    config.getTree().remove(OLD_SWITCH)
    config.save()
    pending = null
}

private fun label(value: String): String =
    // option values are saved as-is, so only the labels go through translation keys
    if (value == "hold" || value == "toggle") "polyzoom.config.zoom-key-behaviour.option.$value"
    else "polyzoom.config.transition.option." + value.replace('_', '-')

private fun number(value: Double): String = DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT)).format(value)
