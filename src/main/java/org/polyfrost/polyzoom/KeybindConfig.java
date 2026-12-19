package org.polyfrost.polyzoom;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.function.Consumer;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

import org.polyfrost.oneconfig.api.config.v1.Config;
import org.polyfrost.oneconfig.api.config.v1.ConfigManager;
import org.polyfrost.oneconfig.api.config.v1.Node;
import org.polyfrost.oneconfig.api.config.v1.Properties;
import org.polyfrost.oneconfig.api.config.v1.Property;
import org.polyfrost.oneconfig.api.config.v1.Tree;
import org.polyfrost.oneconfig.api.config.v1.annotations.Keybind;
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch;
import org.polyfrost.oneconfig.api.platform.v1.Keys;
import org.polyfrost.oneconfig.api.platform.v1.Platform;
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeybindHelper;
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind;

public class KeybindConfig extends Config {
    private static final int UNBOUND = -1;
    private static final Keys KEYS = Platform.compatibility().keys();
    // used to be in zoomify.json, which Zoomify rewrites without it
    private static final String MOVED = "keybindScrolling";

    @Keybind(title = "Zoom", subcategory = "Keybinds")
    public OneConfigKeybind zoomKey = bind(KEYS.getKeyC(), down -> PolyZoom.instance().onZoomKey(down));

    @Keybind(title = "Secondary Zoom", subcategory = "Keybinds")
    public OneConfigKeybind secondaryZoomKey = bind(KEYS.getKeyF6(), down -> PolyZoom.instance().onSecondaryZoomKey(down));

    @Keybind(title = "Zoom In", subcategory = "Keybinds")
    public OneConfigKeybind zoomInKey = bind(UNBOUND, down -> { if (down) PolyZoom.instance().addScrollStep(1); });

    @Keybind(title = "Zoom Out", subcategory = "Keybinds")
    public OneConfigKeybind zoomOutKey = bind(UNBOUND, down -> { if (down) PolyZoom.instance().addScrollStep(-1); });

    @Switch(title = "Keybind Scrolling", description = "Use the Zoom In/Out keys instead of the scroll wheel.", subcategory = "Scrolling")
    public boolean keybindScrolling = false;

    private boolean moveFromZoomify;
    private boolean viewsLoading;
    private Boolean zoomifyValue;

    public KeybindConfig() {
        super("polyzoom-keybinds.json", "PolyZoom", Category.QOL);
    }

    @Override
    protected Tree makeTree() {
        Tree tree = super.makeTree();
        if (tree != null) tree.addMetadata("hidden", true);
        moveFromZoomify = !storedHas(MOVED);
        return tree;
    }

    // add a view of every option to another config's tree
    void addViews(Tree target) {
        if (tree == null) initialize(false);
        if (tree == null) return;
        viewsLoading = true;
        zoomifyValue = null;
        for (Node node : tree.map.values()) {
            if (node instanceof Property) target.put(view(node.getID()));
        }
    }

    void viewsLoaded() {
        viewsLoading = false;
        if (!moveFromZoomify) return;
        moveFromZoomify = false;
        if (zoomifyValue != null) keybindScrolling = zoomifyValue;
        save();
    }

    private boolean storedHas(String key) {
        Path file = ConfigManager.active().getFolder().resolve(id);
        if (!Files.exists(file)) return false;
        try (Reader reader = Files.newBufferedReader(file)) {
            JsonElement json = JsonParser.parseReader(reader);
            return json.isJsonObject() && json.getAsJsonObject().has(key);
        } catch (Exception e) {
            return true;
        }
    }

    // void typed so the config doesn't save this view, reads/writes go to the real property
    @SuppressWarnings({"unchecked", "rawtypes"})
    private Property<?> view(String id) {
        Property<Object> real = real(id);
        Property<Object> view = Properties.functional(() -> real(id).get(), value -> {
            if (viewsLoading) {
                // zoomify.json is loading into the views, it can only have an old keybindScrolling from before it moved here
                if (MOVED.equals(id) && value instanceof Boolean old) zoomifyValue = old;
                return;
            }
            real(id).set(value);
            save();
        }, id, real.getTitle(), real.description, (Class) Void.class);
        Map<String, Object> metadata = real.getMetadata();
        if (metadata != null) view.addMetadata(metadata);
        view.addMetadata("oc_no_mc_mirror", true);
        return view;
    }

    private Property<Object> real(String id) {
        return Property.recast(getProperty(id));
    }

    private static OneConfigKeybind bind(int key, Consumer<Boolean> action) {
        KeybindHelper builder = KeybindHelper.builder().action(action);
        if (key != UNBOUND) builder.key(key);
        return builder.build();
    }
}
