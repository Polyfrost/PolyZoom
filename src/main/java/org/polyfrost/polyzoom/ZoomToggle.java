package org.polyfrost.polyzoom;

import org.polyfrost.oneconfig.api.config.v1.ConfigManager;
import org.polyfrost.oneconfig.api.toggle.v1.ModToggle;
import org.polyfrost.oneconfig.api.ui.v1.ModToggles;

public final class ZoomToggle implements ModToggle {
    static final String KEY = "zoomify";

    private final ModToggle shared = ModToggles.handle(KEY);

    public ZoomToggle() {
        ModToggles.register(KEY, this);
        // OneConfig creates its toggle entrypoints only once disabled-mods is loaded, so a change made now is saved
        ZoomConfig.migrateEnabled(true);
        ConfigManager.addProfileChangeListener(profile -> ZoomConfig.migrateEnabled(true));
    }

    public static boolean enabled() {
        return ModToggles.isEnabled(KEY);
    }

    @Override
    public boolean isEnabled() {
        return shared.isEnabled();
    }

    @Override
    public void setEnabled(boolean enabled) {
        shared.setEnabled(enabled);
    }
}
