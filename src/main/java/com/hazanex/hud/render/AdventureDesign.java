package com.hazanex.hud.render;

import com.hazanex.hud.config.HazanexConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.GameMode;

/**
 * Diseno "Adventure" (inspirado en Hollow Knight):
 *  - Vasija circular = experiencia (el "alma" sube con el nivel de XP, con el nivel en el centro).
 *  - Brazo plateado con 10 cabezas del jugador como vida, y debajo la comida.
 *  - Hotbar con el mismo encabezado plateado y el oxigeno (burbujas) encima.
 * Animaciones opcionales: oleaje del alma, resplandor, temblor al recibir dano, pulso con poca vida.
 */
public final class AdventureDesign {
    private AdventureDesign() {}

    private static float lastHp = -1f;
    private static long hurtUntil;
    private static long healUntil;

    private static final int HUNGER = 0x8BA34A;
    private static final int POISON = 0x9ACD32;
    private static final int WITHER = 0x6B6F7A;

    public static void render(DrawContext ctx, MinecraftClient mc, ClientPlayerEntity p,
                              HazanexConfig.Adventure cfg) {
        int w = mc.getWindow().getScaledWidth();
        int h = mc.getWindow().getScaledHeight();
        HazanexConfig.Palette pal = cfg.colors;
        float s = cfg.scalePercent / 100f;
        TextRenderer tr = mc.textRenderer;
        MatrixStack m = ctx.getMatrices();

        boolean statusBars = mc.interactionManager.hasStatusBars();
        boolean xpBar = mc.interactionManager.hasExperienceBar();
        boolean spectator = mc.interactionManager.getCurrentGameMode() == GameMode.SPECTATOR;
        boolean anim = cfg.animations;
        long now = System.currentTimeMillis();
        float t = now / 1000f;

        // dano y curacion (para las animaciones)
        float hp = p.getHealth();
        if (lastHp < 0f) lastHp = hp;
        if (anim && hp < lastHp - 0.01f) hurtUntil = now + 500;
        if (anim && hp > lastHp + 0.01f) healUntil = now + 450;
        lastHp = hp;

        // ---- arriba a la izquierda: vasija + brazo + cabezas + comida ----
        if (statusBars || xpBar) {
            m.push();
            m.translate(10f, 8f, 0f);
            m.scale(s, s, 1f);
            drawHeader(ctx, tr, p, cfg, pal, statusBars, xpBar, anim, t, now);
            m.pop();
        }

        // ---- abajo: hotbar con encabezado + oxigeno ----
        boolean hotbar = cfg.customHotbar && !spectator;
        boolean showAir = statusBars && p.getAir() < p.getMaxAir();
        if (hotbar || showAir) {
            m.push();
            m.translate(w / 2f, h - 8f, 0f);
            m.scale(s, s, 1f);
            if (hotbar) drawHotbar(ctx, tr, p, pal, anim, t);
            if (showAir) drawAir(ctx, p, pal, hotbar ? -62 : -26);
            m.pop();
        }
    }

    // ----------------------------------------------------------- vasija y cabezas
    private static void drawHeader(DrawContext ctx, TextRenderer tr, ClientPlayerEntity p,
                                   HazanexConfig.Adventure cfg, HazanexConfig.Palette pal,
                                   boolean statusBars, boolean xpBar, boolean anim, float t, long now) {
        int cx = 32;
        int cy = 32;

        // resplandor suave detras de la vasija
        float pulse = anim ? 0.5f + 0.5f * (float) Math.sin(t * 1.6f) : 0.5f;
        Tex.draw(ctx, Tex.GLOW, cx - 40, cy - 40, 80, 80, 128, 128, pal.xp, 0.08f + 0.10f * pulse);

        // fondo de la vasija y alma (experiencia)
        Tex.draw(ctx, Tex.DISC, cx - 19, cy - 19, 38, 38, 256, 256, pal.panel, 0.92f);
        if (xpBar) drawSoul(ctx, cx, cy, p.experienceProgress, pal.xp, anim, t);

        // marco plateado (vasija + brazo + espinas)
        Tex.draw(ctx, Tex.HEADER, 0, 0, 232, 64, 928, 256, pal.accent, 1f);

        // nivel en el centro
        if (xpBar && cfg.showLevel) {
            String lvl = String.valueOf(p.experienceLevel);
            float sc = lvl.length() <= 2 ? 2f : 1f;
            Gfx.smallTextS(ctx, tr, lvl, cx, cy - Math.round(4 * sc), 0xFFFFFFFF, sc, true, true);
        }

        if (statusBars) {
            drawHeads(ctx, tr, p, pal, anim, t, now);
            if (cfg.showFood) drawFood(ctx, tr, p, cfg, pal);
        }
    }

    private static void drawSoul(DrawContext ctx, int cx, int cy, float frac, int rgb, boolean anim, float t) {
        float level = MathHelper.clamp(frac, 0f, 1f);
        if (level <= 0.003f) return;
        int d = 38;
        int x0 = cx - d / 2;
        int y0 = cy - d / 2;
        int strips = 16;
        float stripW = d / (float) strips;
        float amp = anim ? 1.1f : 0f;
        for (int layer = 0; layer < 2; layer++) {
            float alpha = layer == 0 ? 0.93f : 0.36f;
            int color = layer == 0 ? rgb : 0xFFFFFF;
            float phase = t * (layer == 0 ? 2.0f : 1.3f) + layer * 1.7f;
            for (int i = 0; i < strips; i++) {
                float wave = amp * (float) Math.sin(phase + i * 0.55f);
                float top = y0 + d - level * d + wave - layer * 0.8f;
                int ty = Math.round(MathHelper.clamp(top, y0, y0 + d - 1));
                int sx = x0 + Math.round(i * stripW);
                int ex = x0 + Math.round((i + 1) * stripW);
                int dw = Math.max(1, ex - sx);
                int dh = y0 + d - ty;
                if (dh <= 0) continue;
                int u = Math.round(i * 256f / strips);
                int uw = Math.max(1, Math.round((i + 1) * 256f / strips) - u);
                int v = Math.round((ty - y0) * 256f / d);
                Tex.region(ctx, Tex.DISC, sx, ty, dw, dh, u, v, uw, 256 - v, 256, 256, color, alpha);
            }
        }
    }

    private static void drawHeads(DrawContext ctx, TextRenderer tr, ClientPlayerEntity p, HazanexConfig.Palette pal,
                                  boolean anim, float t, long now) {
        Identifier skin = p.getSkinTextures().texture();
        float max = Math.max(1f, p.getMaxHealth());
        float hp = p.getHealth();
        int heads = max <= 20f ? (int) Math.ceil(max / 2f) : 10;
        float hp20 = max <= 20f ? hp : (hp / max) * 20f;
        boolean low = hp / max <= 0.3f;
        boolean hurt = anim && now < hurtUntil;
        float shake = hurt ? (hurtUntil - now) / 500f * 2.2f : 0f;
        float healFlash = anim && now < healUntil ? (healUntil - now) / 450f : 0f;

        int tint = pal.health;
        if (p.hasStatusEffect(StatusEffects.POISON)) tint = POISON;
        else if (p.hasStatusEffect(StatusEffects.WITHER)) tint = WITHER;

        int x0 = 64;
        int y0 = 23;
        int pitch = 15;
        int face = 11;
        float lowPulse = 0.5f + 0.5f * (float) Math.sin(t * 6f);

        for (int i = 0; i < heads; i++) {
            float v = hp20 - 2 * i;
            int state = v >= 2f ? 2 : (v >= 1f ? 1 : 0);
            int hx = x0 + i * pitch;
            int hy = y0;
            if (hurt) hx += Math.round((float) Math.sin(now * 0.09 + i * 1.3) * shake);

            if (anim && low && state > 0) {
                Tex.draw(ctx, Tex.GLOW, hx - 5, hy - 5, 24, 24, 128, 128, 0xFF3040, 0.12f + 0.22f * lowPulse);
            }
            if (healFlash > 0f && state > 0) {
                Tex.draw(ctx, Tex.GLOW, hx - 5, hy - 5, 24, 24, 128, 128, 0xFFFFFF, 0.35f * healFlash);
            }

            int fx = hx + 2;
            int fy = hy + 2;
            if (state == 0) {
                Tex.region(ctx, skin, fx, fy, face, face, 8, 8, 8, 8, 64, 64, 0x1A1E2A, 0.9f);
            } else {
                if (state == 1) {
                    Tex.region(ctx, skin, fx, fy, face, face, 8, 8, 8, 8, 64, 64, 0x2A3040, 0.92f);
                    int half = face / 2;
                    Tex.region(ctx, skin, fx, fy, half, face, 8, 8, 4, 8, 64, 64, tint, 1f);
                    Tex.region(ctx, skin, fx, fy, half, face, 40, 8, 4, 8, 64, 64, tint, 1f);
                } else {
                    Tex.region(ctx, skin, fx, fy, face, face, 8, 8, 8, 8, 64, 64, tint, 1f);
                    Tex.region(ctx, skin, fx, fy, face, face, 40, 8, 8, 8, 64, 64, tint, 1f);
                }
            }
            Tex.draw(ctx, Tex.HEAD_FRAME, hx - 1, hy - 1, 16, 16, 96, 96, pal.accent, state > 0 ? 1f : 0.5f);
        }

        float abs = p.getAbsorptionAmount();
        if (abs > 0f) {
            ctx.drawText(tr, "+" + (int) Math.ceil(abs), x0 + heads * pitch + 2, y0 + 3,
                Gfx.argb(255, pal.absorption), true);
        }
    }

    private static void drawFood(DrawContext ctx, TextRenderer tr, ClientPlayerEntity p,
                                 HazanexConfig.Adventure cfg, HazanexConfig.Palette pal) {
        int food = p.getHungerManager().getFoodLevel();
        float sat = p.getHungerManager().getSaturationLevel();
        int col = p.hasStatusEffect(StatusEffects.HUNGER) ? HUNGER : pal.food;
        int x0 = 70;
        int cy = 46;
        int pitch = 12;
        for (int i = 0; i < 10; i++) {
            int fx = x0 + i * pitch;
            float v = food - 2 * i;
            Tex.icon(ctx, Tex.DRUMSTICK, fx, cy, 13, 0x2B3140, 0.85f);
            if (v >= 2f) {
                Tex.icon(ctx, Tex.DRUMSTICK, fx, cy, 13, col, 1f);
            } else if (v >= 1f) {
                Tex.icon(ctx, Tex.DRUMSTICK, fx, cy, 13, col, 0.55f);
            }
        }
        if (cfg.showSaturation) {
            int total = 10 * pitch - 4;
            int w = Math.round(total * MathHelper.clamp(Math.min(sat, food) / 20f, 0f, 1f));
            ctx.fill(x0 - 6, cy + 9, x0 - 6 + total, cy + 10, Gfx.argb(0x40, pal.saturation));
            if (w > 0) ctx.fill(x0 - 6, cy + 9, x0 - 6 + w, cy + 10, Gfx.argb(0xE0, pal.saturation));
        }
        if (cfg.showArmor) {
            int armor = p.getArmor();
            if (armor > 0) {
                int ax = x0 + 10 * pitch + 8;
                Tex.icon(ctx, Tex.SHIELD, ax, cy, 14, pal.armor, 1f);
                ctx.drawText(tr, String.valueOf(armor), ax + 9, cy - 4, Gfx.argb(255, pal.armor), true);
            }
        }
    }

    // ------------------------------------------------------------------ hotbar
    private static void drawHotbar(DrawContext ctx, TextRenderer tr, ClientPlayerEntity p,
                                   HazanexConfig.Palette pal, boolean anim, float t) {
        int selected = p.getInventory().selectedSlot;
        int sy = -30;

        // encabezado plateado
        Tex.draw(ctx, Tex.HOTBAR_ARM, -112, sy - 19, 224, 20, 880, 80, pal.accent, 1f);

        for (int i = 0; i < 9; i++) {
            int sx = -98 + i * 22;
            drawSlot(ctx, sx, sy, i == selected, pal, anim, t);
            ItemStack st = p.getInventory().getStack(i);
            if (!st.isEmpty()) {
                ctx.drawItem(st, sx + 2, sy + 2);
                ctx.drawItemInSlot(tr, st, sx + 2, sy + 2);
            }
        }
        ItemStack off = p.getOffHandStack();
        if (!off.isEmpty()) {
            int sx = -98 - 28;
            drawSlot(ctx, sx, sy, false, pal, anim, t);
            ctx.drawItem(off, sx + 2, sy + 2);
            ctx.drawItemInSlot(tr, off, sx + 2, sy + 2);
        }
    }

    private static void drawSlot(DrawContext ctx, int x, int y, boolean selected, HazanexConfig.Palette pal,
                                 boolean anim, float t) {
        Tex.draw(ctx, Tex.SLOT, x - 1, y - 1, 23, 23, 96, 96, 0xFFFFFF, 1f);
        if (selected) {
            float a = anim ? 0.85f + 0.15f * (float) Math.sin(t * 3f) : 1f;
            Tex.draw(ctx, Tex.SLOT_SEL, x + 10 - 16, y + 10 - 16, 33, 33, 160, 160, pal.accent, a);
        }
    }

    // ------------------------------------------------------------------ oxigeno
    private static void drawAir(DrawContext ctx, ClientPlayerEntity p, HazanexConfig.Palette pal, int cy) {
        int air = Math.max(0, p.getAir());
        int max = Math.max(1, p.getMaxAir());
        float units = MathHelper.clamp(air / (float) max, 0f, 1f) * 10f;
        int pitch = 13;
        int x0 = -(10 * pitch) / 2 + pitch / 2;
        for (int i = 0; i < 10; i++) {
            float v = MathHelper.clamp(units - i, 0f, 1f);
            int bx = x0 + i * pitch;
            Tex.icon(ctx, Tex.BUBBLE, bx, cy, 14, 0x2B3140, 0.5f);
            if (v > 0f) Tex.icon(ctx, Tex.BUBBLE, bx, cy, 14, pal.air, 0.35f + 0.65f * v);
        }
    }
}
