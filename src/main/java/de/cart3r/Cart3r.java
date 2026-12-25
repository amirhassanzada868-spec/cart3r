package de.cart3r;

import com.google.gson.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;

import java.nio.file.*;
import java.util.*;

public class Cart3r implements ClientModInitializer {
    public static final List<Module> MODULES = new ArrayList<>();
    public static final Set<Integer> HELD = new HashSet<>();
    public static int menuKey = 344; // rechte Shift-Taste
    public static int profile = 1;

    static Module add(Module m) { MODULES.add(m); return m; }

    public static final Module FPS = add(new Module("FPS", "HUD", "Zeigt deine FPS.", true).position(1, 1));
    public static final Module CPS = add(new Module("CPS", "HUD", "Klicks pro Sekunde.", true).position(1, 8));
    public static final Module PING = add(new Module("Ping", "HUD", "Zeigt deinen Ping.", true).position(1, 15));
    public static final Module KEYS = add(new Module("Keystrokes", "HUD", "WASD und Maus.", true).position(1, 28));
    public static final Module ARMOR = add(new Module("Armor HUD", "HUD", "Deine Rüstung.", true).position(99, 99));
    public static final Module TARGET = add(new Module("Target HUD", "HUD", "Leben des Ziels.", true).position(50, 65));
    public static final Module SPRINT = add(new Module("Toggle Sprint", "Movement", "Sprintet automatisch.", false));
    public static final Module SNEAK = add(new Module("Toggle Sneak", "Movement", "Bleibt geduckt.", false));
    public static final Module LIST = add(new Module("Modul-Liste", "Visuals", "Aktive Module.", true).position(99, 45));

    @Override
    public void onInitializeClient() {
        try { profile = Integer.parseInt(Files.readString(last()).trim()); } catch (Exception ignored) { }
        load();
        ClientTickEvents.END_CLIENT_TICK.register(Cart3r::tick);
        HudElementRegistry.addLast(Identifier.of("cart3r", "hud"), (ctx, counter) -> Hud.render(ctx));
    }

    public static boolean down(int key) {
        return key > 0 && InputUtil.isKeyPressed(MinecraftClient.getInstance().getWindow(), key);
    }

    private static boolean pressed(int key) {
        if (!down(key)) { HELD.remove(key); return false; }
        return HELD.add(key);
    }

    private static void tick(MinecraftClient mc) {
        boolean free = mc.currentScreen == null && mc.player != null;
        Set<Integer> fired = new HashSet<>();
        for (Module m : MODULES) if (pressed(m.key)) fired.add(m.key);
        boolean menu = pressed(menuKey) || fired.contains(menuKey);
        if (!free) return;
        for (Module m : MODULES) if (fired.contains(m.key)) toggle(m);
        if (SPRINT.enabled && mc.options.forwardKey.isPressed()) hold(mc.options.sprintKey);
        if (SNEAK.enabled) hold(mc.options.sneakKey);
        if (!fired.isEmpty()) save();
        if (menu) mc.setScreen(new ClickGui());
    }

    public static void toggle(Module m) {
        m.enabled = !m.enabled;
        if (!m.enabled) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (m == SNEAK) release(mc.options.sneakKey);
            if (m == SPRINT) release(mc.options.sprintKey);
        }
    }

    private static void hold(KeyBinding k) {
        if (!k.isPressed()) k.setPressed(true);
    }

    private static void release(KeyBinding k) {
        k.setPressed(false);
        if (k.isPressed()) k.setPressed(true);
    }

    private static Path last() {
        return FabricLoader.getInstance().getConfigDir().resolve("cart3r-profil.txt");
    }

    /** Aktuelles Profil sichern, dann das neue laden (oder neu anlegen). */
    public static void switchProfile(int p) {
        save();
        profile = p;
        if (Files.exists(file())) load(); else save();
        try { Files.writeString(last(), String.valueOf(p)); } catch (Exception ignored) { }
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("cart3r-" + profile + ".json");
    }

    public static boolean save() {
        JsonObject root = new JsonObject();
        root.addProperty("menuKey", menuKey);
        for (Module m : MODULES) {
            JsonObject o = new JsonObject();
            o.addProperty("enabled", m.enabled);
            o.addProperty("key", m.key);
            for (Module.Setting s : m.settings) o.addProperty(s.name, s.value);
            root.add(m.name, o);
        }
        try {
            Files.writeString(file(), new GsonBuilder().setPrettyPrinting().create().toJson(root));
            return true;
        } catch (Exception e) { return false; }
    }

    public static boolean load() {
        try {
            JsonObject root = JsonParser.parseString(Files.readString(file())).getAsJsonObject();
            menuKey = root.get("menuKey").getAsInt();
            for (Module m : MODULES) {
                if (!root.has(m.name)) continue;
                JsonObject o = root.getAsJsonObject(m.name);
                if (o.get("enabled").getAsBoolean() != m.enabled) toggle(m);
                m.key = o.get("key").getAsInt();
                for (Module.Setting s : m.settings) if (o.has(s.name)) s.value = o.get(s.name).getAsDouble();
            }
            return true;
        } catch (Exception e) { return false; }
    }
}
