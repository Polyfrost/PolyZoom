package org.polyfrost.polyzoom;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import org.polyfrost.oneconfig.api.config.v1.Config;
import org.polyfrost.oneconfig.api.config.v1.ConfigManager;
import org.polyfrost.oneconfig.api.config.v1.Node;
import org.polyfrost.oneconfig.api.config.v1.Property;
import org.polyfrost.oneconfig.api.config.v1.Tree;
import org.polyfrost.oneconfig.api.config.v1.ValueFormatter;
import org.polyfrost.oneconfig.api.config.v1.annotations.Button;
import org.polyfrost.oneconfig.api.config.v1.annotations.Dropdown;
import org.polyfrost.oneconfig.api.config.v1.annotations.Include;
import org.polyfrost.oneconfig.api.config.v1.annotations.Slider;
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch;
import org.polyfrost.oneconfig.api.notifications.v1.Notifications;
import org.polyfrost.oneconfig.api.ui.v1.ModToggles;
import org.polyfrost.oneconfig.api.ui.v1.OptionWidgets;
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind;

public class ZoomConfig extends Config {
    private static final String OLD_SWITCH = "modEnabled";
    // set while an old "modEnabled": false is still in zoomify.json, waiting to be moved over to ZoomToggle
    private static ZoomConfig pending;
    private static boolean toggleReady;

    @Dropdown(title = "Zoom Key Behaviour", subcategory = "Keybinds", options = {"hold", "toggle"})
    public String zoomKeyBehaviour = "hold";

    @Slider(title = "Initial Zoom", description = "How many times closer the initial zoom is.", subcategory = "Zoom", min = 1, max = 50, formatter = Times.class)
    public int initialZoom = 4;

    @Slider(title = "Zoom In Time", description = "How long it takes to reach full zoom.", subcategory = "Zoom", min = 0, max = 5, step = 0.05f, formatter = Seconds.class)
    public double zoomInTime = 1.0;

    @Slider(title = "Zoom Out Time", description = "How long it takes to return to normal.", subcategory = "Zoom", min = 0, max = 5, step = 0.05f, formatter = Seconds.class)
    public double zoomOutTime = 0.5;

    @Dropdown(title = "Zoom In Transition", description = "How the zoom speeds up and slows down. Ease Out starts fast and ends slow.", subcategory = "Zoom", options = {"instant", "linear", "ease_in_sine", "ease_out_sine", "ease_in_out_sine", "ease_in_quad",
            "ease_out_quad", "ease_in_out_quad", "ease_in_cubic", "ease_out_cubic", "ease_in_out_cubic",
            "ease_in_exp", "ease_out_exp", "ease_in_out_exp"})
    public String zoomInTransition = "ease_out_exp";

    @Dropdown(title = "Zoom Out Transition", description = "How the zoom speeds up and slows down. Ease Out starts fast and ends slow.", subcategory = "Zoom", options = {"instant", "linear", "ease_in_sine", "ease_out_sine", "ease_in_out_sine", "ease_in_quad",
            "ease_out_quad", "ease_in_out_quad", "ease_in_cubic", "ease_out_cubic", "ease_in_out_cubic",
            "ease_in_exp", "ease_out_exp", "ease_in_out_exp"})
    public String zoomOutTransition = "ease_out_exp";

    @Switch(title = "Affect Hand FOV", description = "Zoom the held item along with the world.", subcategory = "Zoom")
    public boolean affectHandFov = true;

    @Switch(title = "Retain Zoom Steps", description = "Keep scroll steps after letting go of the zoom key.", subcategory = "Scrolling")
    public boolean retainZoomSteps = false;

    @Switch(title = "Scroll Zoom", description = "Scroll while zooming to zoom further.", subcategory = "Scrolling")
    public boolean scrollZoom = true;

    @Slider(title = "Scroll Step Count", description = "How many steps you can scroll in or out.", subcategory = "Scrolling", min = 0, max = 50)
    public int scrollStepCount = 10;

    @Slider(title = "Zoom Per Step", description = "The zoom multiplier applied per scroll step. 1.5x means each step zooms in 50% more.", subcategory = "Scrolling", min = 100, max = 500, formatter = PercentAsTimes.class)
    public int zoomPerStep = 150;

    @Slider(title = "Scroll Zoom Smoothness", description = "Higher is smoother but slower. 0% is instant.", subcategory = "Scrolling", min = 0, max = 100, formatter = Percent.class)
    public int scrollZoomSmoothness = 70;

    @Slider(title = "Relative Sensitivity", description = "How much mouse sensitivity scales down with zoom.", subcategory = "Camera", min = 0, max = 100, formatter = Percent.class)
    public int relativeSensitivity = 100;

    @Switch(title = "Relative View Bobbing", description = "Scale view bobbing down with zoom.", subcategory = "Camera")
    public boolean relativeViewBobbing = true;

    @Slider(title = "Cinematic Camera", description = "Amount of cinematic camera smoothing while zooming. 0 disables it.", subcategory = "Camera", min = 0, max = 100, formatter = Percent.class)
    public int cinematicCamera = 0;

    @Slider(title = "Secondary Zoom Amount", subcategory = "Secondary Zoom", min = 1, max = 50, formatter = Times.class)
    public int secondaryZoomAmount = 4;

    @Slider(title = "Secondary Zoom In Time", subcategory = "Secondary Zoom", min = 0, max = 30, step = 0.5f, formatter = Seconds.class)
    public double secondaryZoomInTime = 10.0;

    @Slider(title = "Secondary Zoom Out Time", subcategory = "Secondary Zoom", min = 0, max = 30, step = 0.5f, formatter = Seconds.class)
    public double secondaryZoomOutTime = 1.0;

    @Switch(title = "Hide HUD On Secondary Zoom", subcategory = "Secondary Zoom")
    public boolean secondaryHideHUDOnZoom = true;

    // passthrough options
    @Include
    public String spyglassBehaviour = "combine";
    @Include
    public String spyglassOverlayVisibility = "holding";
    @Include
    public String spyglassSoundBehaviour = "with_overlay";

    final KeybindConfig keybinds;

    public ZoomConfig(KeybindConfig keybinds) {
        super("zoomify.json", null, "PolyZoom", Category.QOL);
        this.keybinds = keybinds;
    }

    @Button(title = "Default", description = "Resets every setting except your keybinds.", text = "Apply Preset", subcategory = "Presets")
    private void defaultPreset() {
        applyPreset("Default", Map.of());
    }

    @Button(title = "OptiFine", description = "Makes PolyZoom behave like OptiFine. Replaces every setting except your keybinds.", text = "Apply Preset", subcategory = "Presets")
    private void optifinePreset() {
        applyPreset("OptiFine", Map.of(
                "zoomInTransition", "instant",
                "zoomOutTransition", "instant",
                "scrollZoom", false,
                "relativeSensitivity", 0,
                "relativeViewBobbing", false,
                "cinematicCamera", 100
        ));
    }

    @Button(title = "OK Zoomer", description = "Makes PolyZoom behave like OK Zoomer. Replaces every setting except your keybinds.", text = "Apply Preset", subcategory = "Presets")
    private void okZoomerPreset() {
        applyPreset("OK Zoomer", Map.of(
                "zoomInTime", 0.25,
                "zoomOutTime", 0.25,
                "relativeSensitivity", 50,
                "relativeViewBobbing", false,
                "scrollZoomSmoothness", 25
        ));
    }

    private void applyPreset(String name, Map<String, Object> changes) {
        for (Node node : tree.map.values()) {
            if (!(node instanceof Property<?> property)) continue;
            Object defaultValue = property.getMetadata("default");
            if (defaultValue == null || defaultValue instanceof OneConfigKeybind) continue;
            Property.<Object>recast(property).set(changes.getOrDefault(property.getID(), defaultValue));
            OptionWidgets.refresh(property);
        }
        save();
        Notifications.success("Preset Applied", "PolyZoom applied the " + name + " preset.");
    }

    @Override
    protected Tree makeTree() {
        Tree tree = super.makeTree();
        if (tree == null) return null;
        keybinds.addViews(tree);
        // views are added at the end, so move these after them to keep Keybind Scrolling under Scroll Zoom
        for (String id : new String[]{"scrollStepCount", "zoomPerStep", "scrollZoomSmoothness"}) tree.put(tree.remove(id));
        for (String id : new String[]{"zoomKeyBehaviour", "zoomInTransition", "zoomOutTransition"}) {
            Property<?> option = tree.getProp(id);
            String[] values = option.getMetadata("options");
            option.addMetadata("optionValues", Arrays.asList(values));
            option.addMetadata("optionLabels", Arrays.stream(values).map(ZoomConfig::label).toList());
        }
        return tree;
    }

    @Override
    protected void onInitialized(Tree tree) {
        keybinds.viewsLoaded();
        pending = null;
        if (tree.get(OLD_SWITCH) instanceof Property<?> old) {
            if (Boolean.FALSE.equals(old.get())) {
                pending = this;
            } else {
                tree.remove(OLD_SWITCH);
                save();
            }
        }
        // on a profile switch the new profile's toggles load after this, so ZoomToggle migrates once they have
        if (!ConfigManager.isRebindingProfiles()) migrateEnabled(false);
    }

    static synchronized void migrateEnabled(boolean fromToggle) {
        if (fromToggle) toggleReady = true;
        if (!toggleReady || pending == null) return;
        ModToggles.setEnabled(ZoomToggle.KEY, false);
        pending.tree.remove(OLD_SWITCH);
        pending.save();
        pending = null;
    }

    private static String label(String value) {
        return Arrays.stream(value.split("_"))
                .map(word -> word.equals("exp") ? "Exponential" : Character.toUpperCase(word.charAt(0)) + word.substring(1))
                .collect(Collectors.joining(" "));
    }

    private static String number(double value) {
        return new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT)).format(value);
    }

    static final class Times implements ValueFormatter {
        @Override
        public String format(Number value) {
            return number(value.doubleValue()) + "x";
        }
    }

    static final class PercentAsTimes implements ValueFormatter {
        @Override
        public String format(Number value) {
            return number(value.doubleValue() / 100) + "x";
        }
    }

    static final class Seconds implements ValueFormatter {
        @Override
        public String format(Number value) {
            return number(value.doubleValue()) + "s";
        }
    }

    static final class Percent implements ValueFormatter {
        @Override
        public String format(Number value) {
            return number(value.doubleValue()) + "%";
        }
    }
}
