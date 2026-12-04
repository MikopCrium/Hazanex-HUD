package com.hazanex.hud.render;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

/**
 * Texturas suaves (con antialiasing) del mod: iconos, marcos del diseno Adventure, discos, etc.
 * Se tintan con el color que se indique (las texturas son blancas o plateadas).
 */
public final class Tex {
    private Tex() {}

    private static Identifier id(String name) {
        return Identifier.of("hazanexhud", "textures/gui/" + name + ".png");
    }

    public static final Identifier ICONS = id("icons");          // 256x256 (cuadricula 4x4 de 64)
    public static final Identifier HEADER = id("header");        // 928x256
    public static final Identifier HOTBAR_ARM = id("hotbar_arm"); // 880x80
    public static final Identifier SLOT = id("slot");            // 96x96 (aro de 84)
    public static final Identifier SLOT_SEL = id("slot_sel");    // 160x160 (aro de 96)
    public static final Identifier HEAD_FRAME = id("head_frame"); // 96x96 (aro de 86)
    public static final Identifier MAP_RING = id("map_ring");    // 384x384 (hueco de radio 142)
    public static final Identifier DISC = id("disc");            // 256x256
    public static final Identifier GLOW = id("glow");            // 128x128
    public static final Identifier CAPSULE = id("capsule");      // 128x32

    // celdas del atlas de iconos
    public static final int HEART = 0;
    public static final int DRUMSTICK = 1;
    public static final int SHIELD = 2;
    public static final int BUBBLE = 3;
    public static final int DOT = 4;
    public static final int DIAMOND = 5;
    public static final int TARGET = 6;
    public static final int PIN = 7;
    public static final int STAR = 8;
    public static final int FLAG = 9;
    public static final int HOUSE = 10;
    public static final int SKULL = 11;
    public static final int CROSS = 12;
    public static final int TRIANGLE = 13;
    public static final int SQUARE = 14;
    public static final int ARROW = 15;

    private static void begin(int rgb, float alpha) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(((rgb >> 16) & 0xFF) / 255f, ((rgb >> 8) & 0xFF) / 255f,
            (rgb & 0xFF) / 255f, Math.max(0f, Math.min(1f, alpha)));
    }

    private static void end() {
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    }

    /** Dibuja una textura entera. */
    public static void draw(DrawContext ctx, Identifier tex, int x, int y, int w, int h,
                            int tw, int th, int rgb, float alpha) {
        begin(rgb, alpha);
        ctx.drawTexture(tex, x, y, w, h, 0f, 0f, tw, th, tw, th);
        end();
    }

    /** Dibuja una region de una textura. */
    public static void region(DrawContext ctx, Identifier tex, int x, int y, int w, int h,
                              int u, int v, int rw, int rh, int tw, int th, int rgb, float alpha) {
        begin(rgb, alpha);
        ctx.drawTexture(tex, x, y, w, h, (float) u, (float) v, rw, rh, tw, th);
        end();
    }

    /** Icono centrado en (cx, cy); size = lado de la celda (la forma ocupa ~80%). */
    public static void icon(DrawContext ctx, int cell, int cx, int cy, int size, int rgb, float alpha) {
        int u = (cell % 4) * 64;
        int v = (cell / 4) * 64;
        region(ctx, ICONS, cx - size / 2, cy - size / 2, size, size, u, v, 64, 64, 256, 256, rgb, alpha);
    }

    /** Solo la mitad izquierda del icono (medio corazon, medio muslo...). */
    public static void iconLeftHalf(DrawContext ctx, int cell, int cx, int cy, int size, int rgb, float alpha) {
        int u = (cell % 4) * 64;
        int v = (cell / 4) * 64;
        region(ctx, ICONS, cx - size / 2, cy - size / 2, size / 2, size, u, v, 32, 64, 256, 256, rgb, alpha);
    }

    /** Barra con extremos redondeados (3 trozos de la textura). */
    public static void capsule(DrawContext ctx, int x, int y, int w, int h, int rgb, float alpha) {
        if (w <= 0 || h <= 0) return;
        int cap = Math.max(1, h / 2);
        if (w <= 2 * cap) {
            region(ctx, CAPSULE, x, y, w, h, 0, 0, 128, 32, 128, 32, rgb, alpha);
            return;
        }
        region(ctx, CAPSULE, x, y, cap, h, 0, 0, 16, 32, 128, 32, rgb, alpha);
        region(ctx, CAPSULE, x + cap, y, w - 2 * cap, h, 16, 0, 96, 32, 128, 32, rgb, alpha);
        region(ctx, CAPSULE, x + w - cap, y, cap, h, 112, 0, 16, 32, 128, 32, rgb, alpha);
    }
}
