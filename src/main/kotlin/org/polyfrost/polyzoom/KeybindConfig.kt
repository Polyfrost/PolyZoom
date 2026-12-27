package org.polyfrost.polyzoom

import com.google.gson.JsonParser
import org.polyfrost.oneconfig.api.config.v1.Config
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.annotations.Keybind
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeybindHelper
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind
import java.nio.file.Files
import java.util.function.Consumer

private const val UNBOUND = -1
private val KEYS = Platform.compatibility().keys()

// used to be in zoomify.json, which Zoomify rewrites without it
private const val MOVED = "keybindScrolling"

class KeybindConfig : Config("polyzoom-keybinds.json", "PolyZoom", Category.QOL) {
    @Keybind(title = "polyzoom.config.zoom-key", subcategory = "polyzoom.config.subcategory.keybinds")
    @JvmField
    var zoomKey: OneConfigKeybind = bind(KEYS.keyC) { PolyZoom.onZoomKey(it) }

    @Keybind(title = "polyzoom.config.secondary-zoom-key", subcategory = "polyzoom.config.subcategory.keybinds")
    @JvmField
    var secondaryZoomKey: OneConfigKeybind = bind(KEYS.keyF6) { PolyZoom.onSecondaryZoomKey(it) }

    @Keybind(title = "polyzoom.config.zoom-in-key", subcategory = "polyzoom.config.subcategory.keybinds")
    @JvmField
    var zoomInKey: OneConfigKeybind = bind(UNBOUND) { if (it) PolyZoom.addScrollStep(1) }

    @Keybind(title = "polyzoom.config.zoom-out-key", subcategory = "polyzoom.config.subcategory.keybinds")
    @JvmField
    var zoomOutKey: OneConfigKeybind = bind(UNBOUND) { if (it) PolyZoom.addScrollStep(-1) }

    @Switch(title = "polyzoom.config.keybind-scrolling", description = "polyzoom.config.keybind-scrolling.description", subcategory = "polyzoom.config.subcategory.scrolling")
    @JvmField
    var keybindScrolling = false

    private var moveFromZoomify = false
    private var viewsLoading = false
    private var zoomifyValue: Boolean? = null

    override fun makeTree(): Tree? {
        val tree: Tree? = super.makeTree()
        tree?.addMetadata("hidden", true)
        moveFromZoomify = !storedHas(MOVED)
        return tree
    }

    // add a view of every option to another config's tree
    internal fun addViews(target: Tree) {
        if (tree == null) initialize(false)
        val own: Tree = tree ?: return
        viewsLoading = true
        zoomifyValue = null
        for (node in own.map.values) {
            if (node is Property<*>) target.put(view(node.id))
        }
    }

    internal fun viewsLoaded() {
        viewsLoading = false
        if (!moveFromZoomify) return
        moveFromZoomify = false
        zoomifyValue?.let { keybindScrolling = it }
        save()
    }

    private fun storedHas(key: String): Boolean {
        val file = ConfigManager.active().folder.resolve(id)
        if (!Files.exists(file)) return false
        return try {
            Files.newBufferedReader(file).use {
                // JsonParser.parseReader needs Gson 2.8.6, newer than the Gson Minecraft 1.8.9 ships
                @Suppress("DEPRECATION")
                val json = JsonParser().parse(it)
                json.isJsonObject && json.asJsonObject.has(key)
            }
        } catch (_: Exception) {
            true
        }
    }

    private fun view(id: String): Property<*> {
        val real = real(id)

        // void typed so the config doesn't save this view, reads/writes go to the real property
        @Suppress("UNCHECKED_CAST")
        val type = Void::class.java as Class<Any?>
        val view = Properties.functional({ real(id).get() }, { value -> setReal(id, value) }, id, real.title, real.description, type)
        real.metadata?.let { view.addMetadata(it) }
        view.addMetadata("oc_no_mc_mirror", true)
        return view
    }

    private fun setReal(id: String, value: Any?) {
        if (viewsLoading) {
            // zoomify.json is loading into the views, it can only have an old keybindScrolling from before it moved here
            if (id == MOVED && value is Boolean) zoomifyValue = value
            return
        }
        real(id).set(value)
        save()
    }

    private fun real(id: String): Property<Any?> = Property.recast(getProperty(id))
}

private fun bind(key: Int, action: Consumer<Boolean>): OneConfigKeybind {
    val builder = KeybindHelper.builder().action(action)
    if (key != UNBOUND) builder.key(key)
    return builder.build()
}
