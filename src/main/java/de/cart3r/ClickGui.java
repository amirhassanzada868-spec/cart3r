package de.cart3r;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.List;

public class ClickGui extends Screen {
    private static final Identifier LOGO = Identifier.of("cart3r", "textures/logo.png");
    private static final String[] CATS = {"HUD", "Movement", "Visuals", "Misc", "Configs"};
    private static final int W = 410, H = 180, RED = 0xFFFF2038, ROW = 24;

    private String category = "HUD", search = "", status = "";
    private Module selected = Cart3r.FPS;
    private Module.Setting dragging;
    private boolean listening, swallow;
    private int scroll, px, py;
    private final long opened = System.currentTimeMillis();

    public ClickGui() { super(Text.literal("CART3R Client")); }

    private List<Module> visible() {
        String q = search.toLowerCase();
        return Cart3r.MODULES.stream()
                .filter(m -> q.isEmpty() ? m.category.equals(category) : m.name.toLowerCase().contains(q))
                .toList();
    }

    @Override public boolean shouldPause() { return false; }

    @Override public void renderBackground(DrawContext c, int mx, int my, float delta) {
        c.fill(0, 0, width, height, 0x90000000);
    }

    @Override public void render(DrawContext c, int mx, int my, float delta) {
        float t = Math.min(1, (System.currentTimeMillis() - opened) / 220f);
        px = (width - W) / 2;
        py = Math.max(50, (height - H) / 2 + 20) + (int) ((1 - t) * (1 - t) * 30);
        c.drawTexture(RenderPipelines.GUI_TEXTURED, LOGO, width / 2 - 68, py - 49, 0, 0, 136, 48, 578, 204, 578, 204);

        c.fill(px - 1, py - 1, px + W + 1, py + H + 1, RED);
        c.fill(px, py, px + W, py + H, 0xF5120A0C);

        // Suche und Kategorien
        c.fill(px + 5, py + 5, px + 95, py + 21, 0xFF261A1D);
        label(c, search.isEmpty() ? "Suchen..." : search + "_", px + 9, py + 9, search.isEmpty() ? 0xFF888888 : -1);
        for (int i = 0; i < CATS.length; i++) {
            int y = py + 27 + i * 22;
            if (CATS[i].equals(category) && search.isEmpty()) c.fill(px + 5, y, px + 95, y + 19, 0xFF7A101D);
            label(c, CATS[i], px + 12, y + 6, -1);
        }
        label(c, "CART3R v2.0", px + 12, py + H - 14, RED);

        if (category.equals("Configs") && search.isEmpty()) {
            for (int i = 1; i <= 3; i++)
                button(c, px + 110, py + 8 + (i - 1) * 22, 100, "Profil " + i, Cart3r.profile == i);
            button(c, px + 110, py + 80, 100, "Speichern", false);
            button(c, px + 110, py + 102, 100, "Laden", false);
            label(c, status, px + 110, py + 130, 0xFF66DD66);
        } else if (category.equals("Misc") && search.isEmpty()) {
            label(c, "Taste zum Öffnen des Menüs", px + 110, py + 10, -1);
            button(c, px + 110, py + 24, 150, listening ? "Taste drücken..." : keyName(Cart3r.menuKey), listening);
        } else {
            c.enableScissor(px + 100, py + 5, px + 250, py + H - 5);
            List<Module> list = visible();
            for (int i = 0; i < list.size(); i++) {
                Module m = list.get(i);
                int y = py + 5 + i * ROW - scroll;
                c.fill(px + 100, y, px + 250, y + ROW - 2, m == selected ? 0xFF3A141B : in(mx, my, px + 100, y, 150, ROW - 2) ? 0xFF2D1B1F : 0xFF1E1315);
                label(c, m.name, px + 105, y + 7, -1);
                toggle(c, m, px + 224, y + 6);
            }
            c.disableScissor();
            settings(c);
        }
        super.render(c, mx, my, delta);
    }

    private void settings(DrawContext c) {
        int x = px + 258, y = py + 8;
        label(c, selected.name, x, y, RED);
        label(c, selected.description, x, y + 12, 0xFFAAAAAA);
        y += 28;
        for (Module.Setting s : selected.settings) {
            label(c, s.name + (s.toggle ? "" : ": " + (int) s.value + "%"), x, y, -1);
            if (s.toggle) button(c, x + 104, y - 3, 40, s.value > 0 ? "AN" : "AUS", s.value > 0);
            else {
                c.fill(x, y + 12, x + 144, y + 15, 0xFF444444);
                c.fill(x, y + 12, x + (int) (144 * s.value / 100), y + 15, RED);
            }
            y += 24;
        }
        button(c, x, py + H - 24, 144, listening ? "Taste drücken..." : "Keybind: " + keyName(selected.key), listening);
    }

    private void toggle(DrawContext c, Module m, int x, int y) {
        m.anim += ((m.enabled ? 1 : 0) - m.anim) * 0.25f;
        c.fill(x, y, x + 20, y + 10, m.enabled ? RED : 0xFF555555);
        int k = x + 1 + Math.round(m.anim * 10);
        c.fill(k, y + 1, k + 8, y + 9, -1);
    }

    private void label(DrawContext c, String s, int x, int y, int color) {
        c.drawText(textRenderer, s, x, y, color, true);
    }

    private void button(DrawContext c, int x, int y, int w, String s, boolean active) {
        c.fill(x, y, x + w, y + 16, active ? 0xFF9A1426 : 0xFF2A1C20);
        c.drawCenteredTextWithShadow(textRenderer, s, x + w / 2, y + 4, -1);
    }

    private static String keyName(int key) {
        return key < 0 ? "keine" : InputUtil.Type.KEYSYM.createFromCode(key).getLocalizedText().getString();
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        if (click.button() != 0) return false;
        for (int i = 0; i < CATS.length; i++)
            if (in(mx, my, px + 5, py + 27 + i * 22, 90, 19)) {
                category = CATS[i]; search = ""; scroll = 0; listening = false; status = "";
                List<Module> list = visible();
                if (!list.isEmpty()) selected = list.get(0);
                return true;
            }
        if (category.equals("Configs") && search.isEmpty()) {
            for (int i = 1; i <= 3; i++)
                if (in(mx, my, px + 110, py + 8 + (i - 1) * 22, 100, 16)) { Cart3r.switchProfile(i); status = "Profil " + i + " aktiv"; }
            if (in(mx, my, px + 110, py + 80, 100, 16)) status = Cart3r.save() ? "Gespeichert!" : "Fehler beim Speichern";
            if (in(mx, my, px + 110, py + 102, 100, 16)) status = Cart3r.load() ? "Geladen!" : "Keine gültige Config";
            return true;
        }
        if (category.equals("Misc") && search.isEmpty()) {
            if (in(mx, my, px + 110, py + 24, 150, 16)) listening = true;
            return true;
        }
        List<Module> list = visible();
        for (int i = 0; i < list.size(); i++) {
            int y = py + 5 + i * ROW - scroll;
            if (in(mx, my, px + 100, y, 150, ROW - 2) && in(mx, my, px + 100, py + 5, 150, H - 10)) {
                selected = list.get(i); listening = false;
                if (mx >= px + 218) Cart3r.toggle(selected);
                return true;
            }
        }
        int x = px + 258, y = py + 36;
        for (Module.Setting s : selected.settings) {
            if (s.toggle && in(mx, my, x + 104, y - 3, 40, 16)) s.value = s.value > 0 ? 0 : 1;
            if (!s.toggle && in(mx, my, x, y + 8, 145, 11)) { dragging = s; slide(mx); }
            y += 24;
        }
        if (in(mx, my, x, py + H - 24, 144, 16)) listening = true;
        return true;
    }

    private void slide(double mx) {
        dragging.value = Math.max(0, Math.min(100, (mx - px - 258) / 144 * 100));
    }

    @Override public boolean mouseDragged(Click click, double dx, double dy) {
        if (dragging == null) return false;
        slide(click.x());
        return true;
    }

    @Override public boolean mouseReleased(Click click) { dragging = null; return true; }

    @Override public boolean mouseScrolled(double mx, double my, double h, double v) {
        int max = Math.max(0, visible().size() * ROW - (H - 10));
        scroll = Math.max(0, Math.min(max, scroll - (int) (v * 12)));
        return true;
    }

    @Override public boolean keyPressed(KeyInput input) {
        int key = input.key();
        if (listening) {
            boolean clear = key == 256 || key == 261; // ESC oder ENTF
            if (category.equals("Misc") && search.isEmpty()) { if (!clear) Cart3r.menuKey = key; }
            else selected.key = clear ? -1 : key;
            Cart3r.HELD.add(key);
            listening = false;
            swallow = true;
            Cart3r.save();
            return true;
        }
        swallow = false;
        if (key == Cart3r.menuKey || key == 256) { Cart3r.HELD.add(key); close(); return true; }
        if (key == 259 && !search.isEmpty()) { search = search.substring(0, search.length() - 1); scroll = 0; return true; }
        return super.keyPressed(input);
    }

    @Override public boolean charTyped(CharInput input) {
        if (swallow) { swallow = false; return true; }
        if (listening || search.length() >= 14) return false;
        search += Character.toString(input.codepoint());
        scroll = 0;
        List<Module> list = visible();
        if (!list.isEmpty()) selected = list.get(0);
        return true;
    }

    @Override public void removed() { Cart3r.save(); }
}
