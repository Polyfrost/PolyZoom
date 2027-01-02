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
    @Dropdown(title = "Zoom Key Behaviour", subcategory = "Keybinds", options = ["hold", "toggle"])
    @JvmField
    var zoomKeyBehaviour = "hold"

    @Slider(title = "Initial Zoom", description = "How many times closer the initial zoom is.", subcategory = "Zoom", min = 1f, max = 50f, formatter = Times::class)
    @JvmField
    var initialZoom = 4

    @Slider(title = "Zoom In Time", description = "How long it takes to reach full zoom.", subcategory = "Zoom", min = 0f, max = 5f, step = 0.05f, formatter = Seconds::class)
    @JvmField
    var zoomInTime = 1.0

    @Slider(title = "Zoom Out Time", description = "How long it takes to return to normal.", subcategory = "Zoom", min = 0f, max = 5f, step = 0.05f, formatter = Seconds::class)
    @JvmField
    var zoomOutTime = 0.5

    @Dropdown(title = "Zoom In Transition", description = "How the zoom speeds up and slows down. Ease Out starts fast and ends slow.", subcategory = "Zoom", options = ["instant", "linear", "ease_in_sine", "ease_out_sine", "ease_in_out_sine", "ease_in_quad",
        "ease_out_quad", "ease_in_out_quad", "ease_in_cubic", "ease_out_cubic", "ease_in_out_cubic",
        "ease_in_exp", "ease_out_exp", "ease_in_out_exp"])
    @JvmField
    var zoomInTransition = "ease_out_exp"

    @Dropdown(title = "Zoom Out Transition", description = "How the zoom speeds up and slows down. Ease Out starts fast and ends slow.", subcategory = "Zoom", options = ["instant", "linear", "ease_in_sine", "ease_out_sine", "ease_in_out_sine", "ease_in_quad",
        "ease_out_quad", "ease_in_out_quad", "ease_in_cubic", "ease_out_cubic", "ease_in_out_cubic",
        "ease_in_exp", "ease_out_exp", "ease_in_out_exp"])
    @JvmField
    var zoomOutTransition = "ease_out_exp"

    @Switch(title = "Affect Hand FOV", description = "Zoom the held item along with the world.", subcategory = "Zoom")
    @JvmField
    var affectHandFov = true

    @Switch(title = "Retain Zoom Steps", description = "Keep scroll steps after letting go of the zoom key.", subcategory = "Scrolling")
    @JvmField
    var retainZoomSteps = false

    @Switch(title = "Scroll Zoom", description = "Scroll while zooming to zoom further.", subcategory = "Scrolling")
    @JvmField
    var scrollZoom = true

    @Slider(title = "Scroll Step Count", description = "How many steps you can scroll in or out.", subcategory = "Scrolling", min = 0f, max = 50f)
    @JvmField
    var scrollStepCount = 10

    @Slider(title = "Zoom Per Step", description = "The zoom multiplier applied per scroll step. 1.5x means each step zooms in 50% more.", subcategory = "Scrolling", min = 100f, max = 500f, formatter = PercentAsTimes::class)
    @JvmField
    var zoomPerStep = 150

    @Slider(title = "Scroll Zoom Smoothness", description = "Higher is smoother but slower. 0% is instant.", subcategory = "Scrolling", min = 0f, max = 100f, formatter = Percent::class)
    @JvmField
    var scrollZoomSmoothness = 70

    @Slider(title = "Relative Sensitivity", description = "How much mouse sensitivity scales down with zoom.", subcategory = "Camera", min = 0f, max = 100f, formatter = Percent::class)
    @JvmField
    var relativeSensitivity = 100

    @Switch(title = "Relative View Bobbing", description = "Scale view bobbing down with zoom.", subcategory = "Camera")
    @JvmField
    var relativeViewBobbing = true

    @Slider(title = "Cinematic Camera", description = "Amount of cinematic camera smoothing while zooming. 0 disables it.", subcategory = "Camera", min = 0f, max = 100f, formatter = Percent::class)
    @JvmField
    var cinematicCamera = 0

    @Slider(title = "Secondary Zoom Amount", subcategory = "Secondary Zoom", min = 1f, max = 50f, formatter = Times::class)
    @JvmField
    var secondaryZoomAmount = 4

    @Slider(title = "Secondary Zoom In Time", subcategory = "Secondary Zoom", min = 0f, max = 30f, step = 0.5f, formatter = Seconds::class)
    @JvmField
    var secondaryZoomInTime = 10.0

    @Slider(title = "Secondary Zoom Out Time", subcategory = "Secondary Zoom", min = 0f, max = 30f, step = 0.5f, formatter = Seconds::class)
    @JvmField
    var secondaryZoomOutTime = 1.0

    @Switch(title = "Hide HUD On Secondary Zoom", subcategory = "Secondary Zoom")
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

    @Button(title = "Default", description = "Resets every setting except your keybinds.", text = "Apply Preset", subcategory = "Presets")
    private fun defaultPreset() {
        applyPreset("Default", emptyMap())
    }

    @Button(title = "OptiFine", description = "Makes PolyZoom behave like OptiFine. Replaces every setting except your keybinds.", text = "Apply Preset", subcategory = "Presets")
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

    @Button(title = "OK Zoomer", description = "Makes PolyZoom behave like OK Zoomer. Replaces every setting except your keybinds.", text = "Apply Preset", subcategory = "Presets")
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

    init {
        addDependency("zoomInTime", "Zoom In Transition") {
            if (transitionOf(zoomInTransition) == Transition.INSTANT) Property.Display.DISABLED else Property.Display.SHOWN
        }
        addDependency("zoomOutTime", "Zoom Out Transition") {
            if (transitionOf(zoomOutTransition) == Transition.INSTANT) Property.Display.DISABLED else Property.Display.SHOWN
        }
        addDependency("keybindScrolling", "scrollZoom")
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
    value.split("_").joinToString(" ") { if (it == "exp") "Exponential" else it.replaceFirstChar(Char::uppercaseChar) }

private fun number(value: Double): String = DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT)).format(value)
