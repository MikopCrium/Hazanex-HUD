package com.hazanex.hud.render;

import com.hazanex.hud.config.HazanexConfig;
import com.hazanex.hud.config.HazanexConfig.OxygenPosition;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.GameMode;

/**
 * Diseno "Futurist": visor de casco tipo Halo.
 *  - Arriba a la izquierda: vida y comida (con saturacion), numeros dentro de las barras.
 *  - Oxigeno: barra azul (lado derecho de la pantalla, o junto a las barras).
 *  - Abajo: hotbar integrada en el HUD y la experiencia con su nivel debajo.
 */
public final class FuturistDesign {
    private FuturistDesign() {}

    private static final int BH = 9;
    private static final int POISON = 0x9ACD32;
    private static final int WITHER = 0x6B6F7A;
    private static final int HUNGER = 0x8BA34A;
    private static final int DIM    = 0x4A5568;

    public static void render(DrawContext ctx, MinecraftClient mc, ClientPlayerEntity p,
                              HazanexConfig.Futurist cfg) {
        int w = mc.getWindow().getScaledWidth();
        int h = mc.getWindow().getScaledHeight();
        HazanexConfig.Palette pal = cfg.colors;
        int accent = pal.accent;
        float a = cfg.hudOpacity / 100f;
        float s = cfg.scalePercent / 100f;
        TextRenderer tr = mc.textRenderer;
        MatrixStack m = ctx.getMatrices();

        boolean statusBars = mc.interactionManager.hasStatusBars();
        boolean xpBar = mc.interactionManager.hasExperienceBar();
        boolean spectator = mc.interactionManager.getCurrentGameMode() == GameMode.SPECTATOR;
        boolean showAir = statusBars && p.getAir() < p.getMaxAir();

        HudMotion.update(p, cfg.hudMotion, cfg.motionPercent / 100f);

        if (cfg.visorFrame) drawVisor(ctx, w, h, accent, pal.panel, cfg.visorOpacity / 100f);

        if (cfg.crosshairBrackets && !spectator) {
            Gfx.brackets(ctx, w / 2 - 10, h / 2 - 10, 20, 20, 4, Gfx.argb(0xA0, accent));
        }

        // ---- arriba a la izquierda: vida, comida, armadura ----
        if (statusBars) {
            m.push();
            m.translate((cfg.visorFrame ? 42f : 14f) + HudMotion.x(1f), (cfg.visorFrame ? 26f : 12f) + HudMotion.y(1f), 0f);
            m.scale(s, s, 1f);
            drawVitals(ctx, tr, p, cfg, a, showAir);
            m.pop();

            if (showAir && cfg.oxygen == OxygenPosition.SCREEN_RIGHT) {
                m.push();
                m.translate(w - (cfg.visorFrame ? 30f : 16f) + HudMotion.x(0.8f), h / 2f + HudMotion.y(0.8f), 0f);
                m.scale(s, s, 1f);
                drawOxygenSide(ctx, tr, p, pal, a);
                m.pop();
            }
        }

        // ---- abajo: hotbar + experiencia ----
        boolean hotbar = cfg.customHotbar && !spectator;
        if (hotbar || xpBar) {
            m.push();
            m.translate(w / 2f + HudMotion.x(0.6f), (hotbar ? h - 14f : h - 22f) + HudMotion.y(0.6f), 0f);
            m.scale(s, s, 1f);
            if (hotbar) drawHotbar(ctx, tr, p, accent, pal.panel, a);
            if (xpBar) drawXp(ctx, tr, p, hotbar, pal.xp, a);
            m.pop();
        }
    }

    // ------------------------------------------------------------- visor
    private static void drawVisor(DrawContext ctx, int w, int h, int accent, int darkRgb, float opacity) {
        final int L = 8;
        final int T = 8;
        final int R = w - 8;
        final int B = h - 8;
        final int C = 34;
        final int N = 88;
        int cx = w / 2;

        int dark = Gfx.fade(0xE0, opacity, darkRgb);
        int line = Gfx.argb(0xB4, accent);
        int bright = Gfx.argb(0xF0, accent);

        // zonas oscuras fuera del visor
        ctx.fill(0, 0, w, T, dark);
        ctx.fill(0, B, w, h, dark);
        ctx.fill(0, T, L, B, dark);
        ctx.fill(R, T, w, B, dark);
        for (int i = 0; i < C; i++) {
            int span = C - i;
            ctx.fill(L, T + i, L + span, T + i + 1, dark);
            ctx.fill(R - span, T + i, R, T + i + 1, dark);
            ctx.fill(L, B - i - 1, L + span, B - i, dark);
            ctx.fill(R - span, B - i - 1, R, B - i, dark);
        }
        // muesca superior central
        for (int j = 0; j <= 8; j++) {
            ctx.fill(cx - N - 8 + j, T + j, cx + N + 8 - j, T + j + 1, dark);
        }

        // sombreado suave dentro del visor
        int soft = Gfx.fade(0x70, opacity, darkRgb);
        ctx.fillGradient(L + C, T + 10, R - C, T + 44, soft, 0x00000000);
        ctx.fillGradient(L + C, B - 44, R - C, B, 0x00000000, soft);
        for (int i = 0; i < 28; i++) {
            float k = 1f - i / 28f;
            int sa = Math.round(0x58 * opacity * k * k);
            if (sa <= 0) continue;
            int col = Gfx.argb(sa, darkRgb);
            ctx.fill(L + 1 + i, T + C, L + 2 + i, B - C, col);
            ctx.fill(R - 2 - i, T + C, R - 1 - i, B - C, col);
        }

        // lineas del borde
        ctx.fill(L + C, T, cx - N - 8, T + 1, line);
        ctx.fill(cx + N + 8, T, R - C, T + 1, line);
        Gfx.diag(ctx, cx - N - 8, T, 8, 1, bright);
        Gfx.diag(ctx, cx + N + 8, T, 8, -1, bright);
        ctx.fill(cx - N, T + 8, cx + N, T + 10, bright);

        ctx.fill(L + C, B - 1, R - C, B, line);
        ctx.fill(cx - 40, B - 3, cx + 40, B - 1, bright);

        ctx.fill(L, T + C, L + 1, B - C, line);
        ctx.fill(R - 1, T + C, R, B - C, line);

        Gfx.diag(ctx, L + C, T, C, -1, line);
        Gfx.diag(ctx, R - C, T, C, 1, line);
        Gfx.diag(ctx, L, B - C, C, 1, line);
        Gfx.diag(ctx, R, B - C, C, -1, line);

        for (int k = 0; k < 3; k++) {
            ctx.fill(cx - N - 30 - k * 8, T + 4, cx - N - 26 - k * 8, T + 5, line);
            ctx.fill(cx + N + 26 + k * 8, T + 4, cx + N + 30 + k * 8, T + 5, line);
        }
    }

    // --------------------------------------------------- vida / comida
    private static void drawVitals(DrawContext ctx, TextRenderer tr, ClientPlayerEntity p,
                                   HazanexConfig.Futurist cfg, float a, boolean showAir) {
        HazanexConfig.Palette pal = cfg.colors;
        int bw = cfg.barWidth;
        int segs = cfg.segments;
        int bx = 12;

        // vida
        float maxHp = Math.max(1f, p.getMaxHealth());
        float hp = p.getHealth();
        float hpFrac = MathHelper.clamp(hp / maxHp, 0f, 1f);
        int hpColor = pal.health;
        if (p.hasStatusEffect(StatusEffects.POISON)) hpColor = POISON;
        else if (p.hasStatusEffect(StatusEffects.WITHER)) hpColor = WITHER;
        float hpA = a;
        if (hpFrac <= 0.3f) {
            hpA = a * (0.6f + 0.4f * (float) Math.sin(System.currentTimeMillis() / 110.0));
        }
        Tex.icon(ctx, Tex.HEART, 5, 4, 15, hpColor, hpA);
        String hpText = cfg.showNumbers ? (int) Math.ceil(hp) + "/" + (int) Math.ceil(maxHp) : null;
        bar(ctx, tr, bx, 0, bw, segs, hpFrac, hpColor, pal.panel, hpA, hpText);

        float absorption = p.getAbsorptionAmount();
        if (absorption > 0f) {
            ctx.drawText(tr, "+" + (int) Math.ceil(absorption), bx + bw + 6, 1,
                Gfx.argb(255, pal.absorption), true);
        }

        // comida + saturacion
        int food = p.getHungerManager().getFoodLevel();
        float sat = p.getHungerManager().getSaturationLevel();
        int foodColor = p.hasStatusEffect(StatusEffects.HUNGER) ? HUNGER : pal.food;
        int fy = 15;
        Tex.icon(ctx, Tex.DRUMSTICK, 5, fy + 4, 15, foodColor, a);
        String foodText = cfg.showNumbers ? food + "/20" : null;
        bar(ctx, tr, bx, fy, bw, segs, MathHelper.clamp(food / 20f, 0f, 1f), foodColor, pal.panel, a, foodText);

        int rowEnd = fy + BH + 4;
        if (cfg.showSaturation) {
            int satW = Math.round(bw * MathHelper.clamp(Math.min(sat, food) / 20f, 0f, 1f));
            ctx.fill(bx, rowEnd, bx + bw, rowEnd + 2, Gfx.fade(0x40, a, pal.saturation));
            if (satW > 0) ctx.fill(bx, rowEnd, bx + satW, rowEnd + 2, Gfx.fade(0xE6, a, pal.saturation));
            rowEnd += 7;
        }

        // armadura
        if (cfg.showArmor) {
            int ay = rowEnd;
            int armor = p.getArmor();
            int col = armor > 0 ? pal.armor : DIM;
            Tex.icon(ctx, Tex.SHIELD, 5, ay + 3, 14, col, a);
            ctx.drawText(tr, String.valueOf(armor), bx, ay, Gfx.argb(255, col), true);
        }

        // oxigeno junto a las barras
        if (showAir && cfg.oxygen == OxygenPosition.NEXT_TO_BARS) {
            float frac = MathHelper.clamp(p.getAir() / (float) Math.max(1, p.getMaxAir()), 0f, 1f);
            int ox = bx + bw + 26;
            ctx.drawBorder(ox - 2, -2, 9, 28, Gfx.fade(0xA0, a, pal.air));
            Gfx.segmentsV(ctx, ox, 0, 5, 24, 8, frac,
                Gfx.fade(0xE6, a, pal.air), Gfx.fade(0x3A, a, pal.air), 1);
        }
    }

    private static void bar(DrawContext ctx, TextRenderer tr, int x, int y, int bw, int segs, float frac,
                            int rgb, int darkRgb, float a, String label) {
        ctx.fill(x - 2, y - 2, x + bw + 2, y + BH + 2, Gfx.fade(0x42, a, darkRgb));
        ctx.drawBorder(x - 2, y - 2, bw + 4, BH + 4, Gfx.fade(0xA0, a, rgb));
        Gfx.segmentsH(ctx, x, y, bw, BH, segs, frac,
            Gfx.fade(0xE6, a, rgb), Gfx.fade(0x3A, a, rgb), 1);
        if (label != null) {
            Gfx.centerText(ctx, tr, label, x + bw / 2, y + 1, 0xFFFFFFFF, true);
        }
    }

    // ----------------------------------------------------------- oxigeno
    private static void drawOxygenSide(DrawContext ctx, TextRenderer tr, ClientPlayerEntity p,
                                       HazanexConfig.Palette pal, float a) {
        int air = Math.max(0, p.getAir());
        float frac = MathHelper.clamp(air / (float) Math.max(1, p.getMaxAir()), 0f, 1f);
        int col = Gfx.argb(255, pal.air);
        Gfx.centerText(ctx, tr, "O2", 0, -58, col, true);
        ctx.fill(-5, -48, 5, 48, Gfx.fade(0x42, a, pal.panel));
        ctx.drawBorder(-5, -48, 10, 96, Gfx.fade(0xA0, a, pal.air));
        Gfx.segmentsV(ctx, -3, -46, 6, 92, 20, frac,
            Gfx.fade(0xE6, a, pal.air), Gfx.fade(0x3A, a, pal.air), 1);
        String sec = ((air + 19) / 20) + "s";
        Gfx.centerText(ctx, tr, sec, 0, 52, col, true);
    }

    // ------------------------------------------------------------ hotbar
    private static void drawHotbar(DrawContext ctx, TextRenderer tr, ClientPlayerEntity p,
                                   int accent, int darkRgb, float a) {
        int selected = p.getInventory().selectedSlot;
        int sy = -46;

        for (int i = 0; i < 9; i++) {
            int sx = -98 + i * 22;
            boolean sel = i == selected;
            slot(ctx, sx, sy, sel, accent, darkRgb, a);
            ItemStack st = p.getInventory().getStack(i);
            if (!st.isEmpty()) {
                ctx.drawItem(st, sx + 2, sy + 2);
                ctx.drawItemInSlot(tr, st, sx + 2, sy + 2);
            }
        }

        ItemStack off = p.getOffHandStack();
        if (!off.isEmpty()) {
            int sx = -98 - 28;
            slot(ctx, sx, sy, false, accent, darkRgb, a);
            ctx.drawItem(off, sx + 2, sy + 2);
            ctx.drawItemInSlot(tr, off, sx + 2, sy + 2);
        }
    }

    private static void slot(DrawContext ctx, int x, int y, boolean selected, int accent, int darkRgb, float a) {
        if (selected) {
            ctx.fill(x, y, x + 20, y + 20, Gfx.fade(0x48, a, accent));
            ctx.drawBorder(x, y, 20, 20, Gfx.fade(0xC8, a, accent));
            Gfx.brackets(ctx, x - 3, y - 3, 26, 26, 6, Gfx.argb(0xFF, accent));
        } else {
            ctx.fill(x, y, x + 20, y + 20, Gfx.fade(0x58, a, darkRgb));
            Gfx.brackets(ctx, x, y, 20, 20, 3, Gfx.fade(0x98, a, accent));
        }
    }

    // ------------------------------------------------------- experiencia
    private static void drawXp(DrawContext ctx, TextRenderer tr, ClientPlayerEntity p,
                               boolean underHotbar, int xpRgb, float a) {
        int by = underHotbar ? -22 : -6;
        int bw = underHotbar ? 196 : 182;
        float frac = MathHelper.clamp(p.experienceProgress, 0f, 1f);
        Gfx.segmentsH(ctx, -bw / 2, by, bw, 3, 40, frac,
            Gfx.fade(0xE6, a, xpRgb), Gfx.fade(0x3A, a, xpRgb), 1);
        String lvl = "LVL " + p.experienceLevel;
        int ty = underHotbar ? by + 6 : by - 10;
        Gfx.centerText(ctx, tr, lvl, 0, ty, Gfx.argb(255, xpRgb), true);
    }
}
