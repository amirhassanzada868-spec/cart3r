package de.cart3r;

import java.util.ArrayList;
import java.util.List;

public class Module {
    public static class Setting {
        public final String name;
        public final boolean toggle;
        public double value;
        Setting(String name, boolean toggle, double value) {
            this.name = name; this.toggle = toggle; this.value = value;
        }
    }

    public final String name, category, description;
    public final List<Setting> settings = new ArrayList<>();
    public boolean enabled;
    public int key = -1;
    public float anim;

    Module(String name, String category, String description, boolean enabled) {
        this.name = name; this.category = category; this.description = description;
        this.enabled = enabled; this.anim = enabled ? 1 : 0;
    }

    Module position(int x, int y) {
        settings.add(new Setting("Position X", false, x));
        settings.add(new Setting("Position Y", false, y));
        settings.add(new Setting("Hintergrund", true, 1));
        return this;
    }

    public double get(int i) { return settings.get(i).value; }
}
