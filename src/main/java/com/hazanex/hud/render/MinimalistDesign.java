package com.hazanex.hud.render;

import com.hazanex.hud.config.HazanexConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

/**
 * Diseno "Minimalist": panel compacto con cara, XP, vida y comida en cuadrados,
 * armadura en numero y aire (solo bajo el agua).
 */
public final class MinimalistDesign {
    private MinimalistDesign() {}

    private static final int MARGIN = 6;
    private static final int GAP = 2;
    private static final int FACE_PX_MARGIN = 6;

    private static final int EMPTY  = 0xFF182033;
    private static final int BORDER = 0xFF2A3A5C;
    private static final int POISON = 0xFF9ACD32;
    private static final int WITHER = 0xFF6B6F7A;
    private static final int HUNGER = 0xFF8BA34A;
    private static final int DIM    = 0xFF4A5568;

    public static void render(DrawContext ctx, MinecraftClient mc, ClientPlayerEntity p,
                              HazanexConfig.Minimalist cfg) {
        boolean statusBars = mc.interactionManager.hasStatusBars();
        boolean xpBar = mc.interactionManager.hasExperienceBar();
        TextRenderer tr = mc.textRenderer;
        HazanexConfig.Palette pal = cfg.colors;

        int seg = cfg.squareSize;
        int barW = 10 * seg + 9 * GAP;
        int faceBox = 18 + 2 * seg;

        float s = cfg.scalePercent / 100f;
        int sw = Math.round(mc.getWindow().getScaledWidth() / s);
        int sh = Math.round(mc.getWindow().getScaledHeight() / s);

        int panel = Gfx.argb(Math.round(255 * cfg.panelOpacity / 100f), pal.panel);
        int accent = Gfx.argb(255, pal.accent);

        int bx = cfg.showFace ? faceBox + 6 : 0;
        int panelW = bx + barW + 22;
        int panelH = faceBox + 18;

        int x;
        int y;
        switch (cfg.corner) {
            case TOP_RIGHT -> { x = sw - MARGIN - panelW; y = MARGIN; }
            case BOTTOM_LEFT -> { x = MARGIN; y = sh - MARGIN - panelH; }
            case BOTTOM_RIGHT -> { x = sw - MARGIN - panelW; y = sh - MARGIN - panelH; }
            default -> { x = MARGIN; y = MARGIN; }
        }

        ctx.getMatrices().push();
        ctx.getMatrices().scale(s, s, 1.0f);

        if (cfg.showFace) drawFace(ctx, p, x, y, faceBox, panel, accent);
        if (xpBar) drawXp(ctx, tr, p, x + bx, y + 2, barW, pal.xp);

        if (statusBars) {
            int healthY = y + 12;
            int foodY = healthY + seg + 4;
            drawHealth(ctx, tr, p, x + bx, healthY, seg, barW, pal);
            drawFood(ctx, p, x + bx, foodY, seg, barW, pal, cfg.showSaturation);
            int armorY = y + faceBox + 4;
            if (cfg.showArmor) drawArmor(ctx, tr, p.getArmor(), x, armorY, faceBox, panel, pal);
            int airX = cfg.showArmor ? x + faceBox + 6 : x + bx;
            drawAir(ctx, p, airX, armorY + (14 - seg) / 2, seg, pal.air);
        }

        ctx.getMatrices().pop();
    }

    private static void drawFace(DrawContext ctx, ClientPlayerEntity p, int x, int y, int box,
                                 int panel, int accent) {
        ctx.fill(x, y, x + box, y + box, panel);
        Identifier skin = p.getSkinTextures().texture();
        int px = box - FACE_PX_MARGIN;
        int fx = x + (box - px) / 2;
        int fy = y + (box - px) / 2;
        ctx.drawTexture(skin, fx, fy, px, px, 8f, 8f, 8, 8, 64, 64);
        ctx.drawTexture(skin, fx, fy, px, px, 40f, 8f, 8, 8, 64, 64);
        ctx.drawBorder(x, y, box, box, accent);
    }

    private static void drawXp(DrawContext ctx, TextRenderer tr, ClientPlayerEntity p, int x, int y,
                               int barW, int xpRgb) {
        int xp = Gfx.argb(255, xpRgb);
        ctx.fill(x, y, x + barW, y + 4, EMPTY);
        int w = Math.round(barW * MathHelper.clamp(p.experienceProgress, 0f, 1f));
        if (w > 0) ctx.fill(x, y, x + w, y + 4, xp);
        ctx.drawText(tr, String.valueOf(p.experienceLevel), x + barW + 5, y - 2, xp, false);
    }

    private static void drawHealth(DrawContext ctx, TextRenderer tr, ClientPlayerEntity p, int x, int y,
                                   int seg, int barW, HazanexConfig.Palette pal) {
        float max = Math.max(1f, p.getMaxHealth());
        float frac = MathHelper.clamp(p.getHealth() / max, 0f, 1f);

        int color = Gfx.argb(255, pal.health);
        if (p.hasStatusEffect(StatusEffects.POISON)) color = POISON;
        else if (p.hasStatusEffect(StatusEffects.WITHER)) color = WITHER;

        if (frac <= 0.3f) {
            float pulse = 0.6f + 0.4f * (float) Math.sin(System.currentTimeMillis() / 110.0);
            color = Gfx.argb(Math.round(pulse * 255f), color);
        }

        Gfx.squares(ctx, x, y, seg, GAP, 10, frac, color, EMPTY);

        float absorption = p.getAbsorptionAmount();
        if (absorption > 0f) {
            ctx.drawText(tr, "+" + (int) Math.ceil(absorption), x + barW + 5, y - 1,
                Gfx.argb(255, pal.absorption), false);
        }
    }

    private static void drawFood(DrawContext ctx, ClientPlayerEntity p, int x, int y, int seg, int barW,
                                 HazanexConfig.Palette pal, boolean showSaturation) {
        int food = p.getHungerManager().getFoodLevel();
        float sat = p.getHungerManager().getSaturationLevel();

        int color = p.hasStatusEffect(StatusEffects.HUNGER) ? HUNGER : Gfx.argb(255, pal.food);
        Gfx.squares(ctx, x, y, seg, GAP, 10, MathHelper.clamp(food / 20f, 0f, 1f), color, EMPTY);

        if (showSaturation) {
            int w = Math.round(barW * MathHelper.clamp(Math.min(sat, food) / 20f, 0f, 1f));
            if (w > 0) ctx.fill(x, y + seg + 1, x + w, y + seg + 2, Gfx.argb(255, pal.saturation));
        }
    }

    private static void drawArmor(DrawContext ctx, TextRenderer tr, int armor, int x, int y, int w,
                                  int panel, HazanexConfig.Palette pal) {
        int h = 14;
        ctx.fill(x, y, x + w, y + h, panel);
        ctx.drawBorder(x, y, w, h, BORDER);

        int color = armor > 0 ? Gfx.argb(255, pal.armor) : DIM;
        Tex.icon(ctx, Tex.SHIELD, x + 9, y + 7, 13, color & 0xFFFFFF, 1f);
        ctx.drawText(tr, String.valueOf(armor), x + 14, y + 3, color, false);
    }

    private static void drawAir(DrawContext ctx, ClientPlayerEntity p, int x, int y, int seg, int airRgb) {
        int air = p.getAir();
        int max = Math.max(1, p.getMaxAir());
        if (air >= max) return;
        Gfx.squares(ctx, x, y, seg, GAP, 10, MathHelper.clamp(air / (float) max, 0f, 1f),
            Gfx.argb(255, airRgb), EMPTY);
    }
}
