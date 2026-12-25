package de.cart3r;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.List;

public class Hud {
    private static final ArrayDeque<Long> LEFT = new ArrayDeque<>(), RIGHT = new ArrayDeque<>();
    private static boolean wasL, wasR;
    private static long joined;

    static void render(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        long now = System.currentTimeMillis();
        long win = mc.getWindow().getHandle();
        boolean l = GLFW.glfwGetMouseButton(win, 0) == GLFW.GLFW_PRESS;
        boolean r = GLFW.glfwGetMouseButton(win, 1) == GLFW.GLFW_PRESS;
        if (l && !wasL && mc.currentScreen == null) LEFT.add(now);
        if (r && !wasR && mc.currentScreen == null) RIGHT.add(now);
        wasL = l; wasR = r;
        while (!LEFT.isEmpty() && now - LEFT.peek() > 1000) LEFT.poll();
        while (!RIGHT.isEmpty() && now - RIGHT.peek() > 1000) RIGHT.poll();
        if (mc.options.hudHidden) return;

        if (joined == 0) joined = now;
        if (now - joined < 5000) {
            int y = c.getScaledWindowHeight() - 80;
            c.fill(4, y, 154, y + 26, 0xC0100608);
            c.fill(4, y, 6, y + 26, 0xFFFF2038);
            c.drawText(mc.textRenderer, "CART3R CLIENT geladen!", 10, y + 4, 0xFFFF4455, true);
            c.drawText(mc.textRenderer, "Viel Spaß!", 10, y + 15, 0xFFFFFFFF, true);
        }

        if (Cart3r.FPS.enabled) text(c, Cart3r.FPS, "FPS: " + mc.getCurrentFps());
        if (Cart3r.CPS.enabled) text(c, Cart3r.CPS, "CPS: " + LEFT.size() + " | " + RIGHT.size());
        if (Cart3r.PING.enabled && mc.getNetworkHandler() != null) {
            var entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            if (entry != null) text(c, Cart3r.PING, "Ping: " + entry.getLatency() + "ms");
        }
        if (Cart3r.KEYS.enabled) {
            int[] p = box(c, Cart3r.KEYS, 58, 56);
            var o = mc.options;
            key(c, p[0] + 20, p[1], 18, "W", o.forwardKey.isPressed());
            key(c, p[0], p[1] + 19, 18, "A", o.leftKey.isPressed());
            key(c, p[0] + 20, p[1] + 19, 18, "S", o.backKey.isPressed());
            key(c, p[0] + 40, p[1] + 19, 18, "D", o.rightKey.isPressed());
            key(c, p[0], p[1] + 38, 28, "LMB", l);
            key(c, p[0] + 30, p[1] + 38, 28, "RMB", r);
        }
        if (Cart3r.ARMOR.enabled) {
            int[] p = box(c, Cart3r.ARMOR, 76, 18);
            int x = p[0];
            for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
                ItemStack s = mc.player.getEquippedStack(slot);
                c.drawItem(s, x + 1, p[1] + 1);
                c.drawStackOverlay(mc.textRenderer, s, x + 1, p[1] + 1);
                x += 19;
            }
        }
        if (Cart3r.TARGET.enabled && mc.targetedEntity instanceof LivingEntity e) {
            int[] p = box(c, Cart3r.TARGET, 110, 28);
            float hp = Math.max(0, Math.min(1, e.getHealth() / e.getMaxHealth()));
            c.drawText(mc.textRenderer, e.getName().getString(), p[0] + 4, p[1] + 4, 0xFFFFFFFF, true);
            c.drawText(mc.textRenderer, String.format("%.1f HP", e.getHealth()), p[0] + 4, p[1] + 14, 0xFFBBBBBB, true);
            c.fill(p[0] + 4, p[1] + 24, p[0] + 4 + (int) (102 * hp), p[1] + 26, 0xFFFF2038);
        }
        if (Cart3r.LIST.enabled) {
            var on = Cart3r.MODULES.stream().filter(m -> m.enabled && m != Cart3r.LIST).toList();
            int[] p = box(c, Cart3r.LIST, 90, on.size() * 11 + 4);
            for (int i = 0; i < on.size(); i++)
                c.drawText(mc.textRenderer, "> " + on.get(i).name, p[0] + 4, p[1] + 3 + i * 11, 0xFFFF5566, true);
        }
    }

    private static int[] box(DrawContext c, Module m, int w, int h) {
        int x = (int) ((c.getScaledWindowWidth() - w) * m.get(0) / 100);
        int y = (int) ((c.getScaledWindowHeight() - h) * m.get(1) / 100);
        if (m.get(2) > 0) c.fill(x, y, x + w, y + h, 0x90100608);
        return new int[]{x, y};
    }

    private static void text(DrawContext c, Module m, String s) {
        int[] p = box(c, m, 74, 13);
        c.drawText(MinecraftClient.getInstance().textRenderer, s, p[0] + 3, p[1] + 3, 0xFFFF4455, true);
    }

    private static void key(DrawContext c, int x, int y, int w, String s, boolean on) {
        c.fill(x, y, x + w, y + 18, on ? 0xE0FF2038 : 0xB0201014);
        c.drawCenteredTextWithShadow(MinecraftClient.getInstance().textRenderer, s, x + w / 2, y + 5, 0xFFFFFFFF);
    }
}
