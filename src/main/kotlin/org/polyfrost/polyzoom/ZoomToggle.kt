package org.polyfrost.polyzoom

import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.toggle.v1.ModToggle
import org.polyfrost.oneconfig.api.ui.v1.ModToggles

internal const val TOGGLE_KEY = "zoomify"

class ZoomToggle : ModToggle {
    private val shared = ModToggles.handle(TOGGLE_KEY)

    init {
        ModToggles.register(TOGGLE_KEY, this)
        // OneConfig creates its toggle entrypoints only once disabled-mods is loaded, so a change made now is saved
        migrateEnabled(true)
        ConfigManager.addProfileChangeListener { migrateEnabled(true) }
    }

    override fun isEnabled(): Boolean = shared.isEnabled

    override fun setEnabled(enabled: Boolean) {
        shared.isEnabled = enabled
    }
}
