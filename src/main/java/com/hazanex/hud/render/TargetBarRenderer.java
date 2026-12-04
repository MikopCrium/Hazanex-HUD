package com.hazanex.hud.render;

import com.hazanex.hud.config.HazanexConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Barra de vida del mob (o jugador) al que apuntas: nombre, vida con numeros y armadura.
 * Estilo segun el diseno: Futurist = barra segmentada con esquinas de visor;
 * Minimalist y Vanilla = panel con cuadrados.
 */
public final class TargetBarRenderer {
    private TargetBarRenderer() {}

    private static LivingEntity last;
    private static long lastSeen;

    private static final int EMPTY = 0x182033;

    public static void render(DrawContext ctx, MinecraftClient mc, ClientPlayerEntity p, HazanexConfig cfg) {
        HazanexConfig.TargetBar tb = cfg.target;
        if (!tb.enabled || mc.world == null) return;

        long now = System.currentTimeMillis();
        LivingEntity t = find(p, tb);
        float fade = 1f;
        if (t != null) {
            last = t;
            lastSeen = now;
        } else if (last != null && last.isAlive() && !last.isRemoved() && now - lastSeen < 1000) {
            t = last;
            fade = 1f - (now - lastSeen) / 1000f;
        } else {
            last = null;
            return;
        }
        if (fade < 0.06f) return;

        TextRenderer tr = mc.textRenderer;
        int w = mc.getWindow().getScaledWidth();
        HazanexConfig.Palette pal = cfg.palette();

        if (cfg.design == HazanexConfig.Design.FUTURIST) {
            drawFuturist(ctx, tr, t, tb, pal, w, fade, cfg.futurist.visorFrame);
        } else if (cfg.design == HazanexConfig.Design.ADVENTURE) {
            drawAdventure(ctx, tr, t, tb, pal, w, fade);
        } else if (cfg.design == HazanexConfig.Design.VANILLA) {
            drawVanilla(ctx, tr, t, tb, w);
        } else {
            drawMinimalist(ctx, tr, t, tb, pal, w, fade);
        }
    }

    // --------------------------------------------------------------- objetivo
    private static LivingEntity find(ClientPlayerEntity p, HazanexConfig.TargetBar tb) {
        double range = tb.rangeBlocks;
        Vec3d start = p.getCameraPosVec(1f);
        Vec3d dir = p.getRotationVec(1f);
        Vec3d end = start.add(dir.multiply(range));
        Box box = p.getBoundingBox().stretch(dir.multiply(range)).expand(1.0, 1.0, 1.0);
        EntityHitResult hit = ProjectileUtil.raycast(p, start, end, box,
            e -> !e.isSpectator() && e.canHit() && e instanceof LivingEntity, range * range);
        if (hit == null || !(hit.getEntity() instanceof LivingEntity le)) return null;
        if (!tb.showPlayers && le instanceof PlayerEntity) return null;

        // no mostrar a traves de bloques
        HitResult block = p.raycast(range, 1f, false);
        if (block.getType() != HitResult.Type.MISS) {
            double bd = block.getPos().squaredDistanceTo(start);
            double ed = hit.getPos().squaredDistanceTo(start);
            if (bd < ed) return null;
        }
        return le;
    }

    // ------------------------------------------------------------- Minimalist
    private static void drawMinimalist(DrawContext ctx, TextRenderer tr, LivingEntity t,
                                       HazanexConfig.TargetBar tb, HazanexConfig.Palette pal,
                                       int w, float fade) {
        float s = tb.scalePercent / 100f;
        MatrixStack m = ctx.getMatrices();

        float hp = t.getHealth();
        float max = Math.max(1f, t.getMaxHealth());
        float frac = MathHelper.clamp(hp / max, 0f, 1f);
        int armor = t.getArmor();
        float abs = t.getAbsorptionAmount();
        boolean second = (tb.showArmor && armor > 0) || abs > 0f;

        int seg = 6;
        int gap = 2;
        int pw = 134;
        int ph = (tb.showName ? 12 : 4) + 12 + (second ? 11 : 0) + 3;
        int white = Gfx.argb(Math.round(255 * fade), 0xFFFFFF);

        m.push();
        m.translate(w / 2f - pw * s / 2f, 8f, 0f);
        m.scale(s, s, 1f);

        ctx.fill(0, 0, pw, ph, Gfx.fade(0xB0, fade, pal.panel));
        ctx.drawBorder(0, 0, pw, ph, Gfx.fade(0xC0, fade, pal.accent));

        int y = 3;
        if (tb.showName) {
            String name = tr.trimToWidth(t.getDisplayName().getString(), pw - 12);
            ctx.drawText(tr, name, 6, y, white, true);
            y += 11;
        }
        Gfx.squares(ctx, 6, y, seg, gap, 10, frac,
            Gfx.fade(0xFF, fade, pal.health), Gfx.fade(0xFF, fade, EMPTY));
        if (tb.showNumbers) {
            String num = (int) Math.ceil(hp) + "/" + (int) Math.ceil(max);
            ctx.drawText(tr, num, 6 + 10 * seg + 9 * gap + 5, y - 1, white, true);
        }
        y += seg + 5;

        if (second) {
            int x = 6;
            if (tb.showArmor && armor > 0) {
                Tex.icon(ctx, Tex.SHIELD, x + 5, y + 4, 12, pal.armor, fade);
                String as = String.valueOf(armor);
                ctx.drawText(tr, as, x + 13, y, Gfx.argb(Math.round(255 * fade), pal.armor), true);
                x += 13 + tr.getWidth(as) + 8;
            }
            if (abs > 0f) {
                ctx.drawText(tr, "+" + (int) Math.ceil(abs), x, y,
                    Gfx.argb(Math.round(255 * fade), pal.absorption), true);
            }
        }
        m.pop();
    }

    // --------------------------------------------------------------- Futurist
    private static void drawFuturist(DrawContext ctx, TextRenderer tr, LivingEntity t,
                                     HazanexConfig.TargetBar tb, HazanexConfig.Palette pal,
                                     int w, float fade, boolean visor) {
        float s = tb.scalePercent / 100f;
        MatrixStack m = ctx.getMatrices();

        float hp = t.getHealth();
        float max = Math.max(1f, t.getMaxHealth());
        float frac = MathHelper.clamp(hp / max, 0f, 1f);
        int armor = t.getArmor();
        float abs = t.getAbsorptionAmount();
        boolean showArmor = tb.showArmor && armor > 0;

        int bw = 150;
        int bh = 9;
        int by = tb.showName ? 11 : 0;
        int white = Gfx.argb(Math.round(255 * fade), 0xFFFFFF);

        m.push();
        m.translate(w / 2f, visor ? 26f : 14f, 0f);
        m.scale(s, s, 1f);

        if (tb.showName) {
            String name = tr.trimToWidth(t.getDisplayName().getString(), 200);
            Gfx.centerText(ctx, tr, name, 0, 0, white, true);
        }

        // marco de visor
        Gfx.brackets(ctx, -bw / 2 - 8, -4, bw + 16, by + bh + 10, 5, Gfx.fade(0xE0, fade, pal.accent));

        // barra
        ctx.fill(-bw / 2 - 2, by - 2, bw / 2 + 2, by + bh + 2, Gfx.fade(0x42, fade, pal.panel));
        ctx.drawBorder(-bw / 2 - 2, by - 2, bw + 4, bh + 4, Gfx.fade(0xA0, fade, pal.health));
        Gfx.segmentsH(ctx, -bw / 2, by, bw, bh, 20, frac,
            Gfx.fade(0xE6, fade, pal.health), Gfx.fade(0x3A, fade, pal.health), 1);
        if (tb.showNumbers) {
            String num = (int) Math.ceil(hp) + "/" + (int) Math.ceil(max);
            Gfx.centerText(ctx, tr, num, 0, by + 1, white, true);
        }

        // armadura a la derecha, absorcion a la izquierda
        if (showArmor) {
            Tex.icon(ctx, Tex.SHIELD, bw / 2 + 14, by + 4, 13, pal.armor, fade);
            ctx.drawText(tr, String.valueOf(armor), bw / 2 + 22, by + 1,
                Gfx.argb(Math.round(255 * fade), pal.armor), true);
        }
        if (abs > 0f) {
            String as = "+" + (int) Math.ceil(abs);
            ctx.drawText(tr, as, -bw / 2 - 10 - tr.getWidth(as), by + 1,
                Gfx.argb(Math.round(255 * fade), pal.absorption), true);
        }
        m.pop();
    }

    // ---------------------------------------------------------------- Vanilla
    /** Estilo Minecraft: caja de tooltip, corazones y escudos de armadura. */
    private static void drawVanilla(DrawContext ctx, TextRenderer tr, LivingEntity t,
                                    HazanexConfig.TargetBar tb, int w) {
        float s = tb.scalePercent / 100f;
        MatrixStack m = ctx.getMatrices();

        float hp = t.getHealth();
        float max = Math.max(1f, t.getMaxHealth());
        int armor = t.getArmor();
        float abs = t.getAbsorptionAmount();
        boolean showArmor = tb.showArmor && armor > 0;

        int hearts = max <= 20f ? (int) Math.ceil(max / 2f) : 10;
        float hp20 = max <= 20f ? hp : (hp / max) * 20f;
        int pitch = 9;
        String num = (int) Math.ceil(hp) + "/" + (int) Math.ceil(max);
        String name = tb.showName ? tr.trimToWidth(t.getDisplayName().getString(), 220) : "";
        int heartsW = hearts * pitch;
        int rowW = heartsW + (tb.showNumbers ? tr.getWidth(num) + 6 : 0);
        int shields = showArmor ? Math.min(10, (int) Math.ceil(armor / 2f)) : 0;
        String as = String.valueOf(armor);
        int armorW = showArmor ? shields * pitch + tr.getWidth(as) + 6 : 0;
        boolean second = showArmor || abs > 0f;
        int contentW = Math.max(Math.max(rowW, armorW), tr.getWidth(name));
        int pw = contentW + 12;
        int ph = (tb.showName ? 12 : 0) + 12 + (second ? 12 : 0) + 4;

        m.push();
        m.translate(w / 2f - pw * s / 2f, 8f, 0f);
        m.scale(s, s, 1f);
        Gfx.tooltipBox(ctx, 0, 0, pw, ph);

        int y = 4;
        if (tb.showName) {
            ctx.drawText(tr, name, 6, y, 0xFFFFFFFF, true);
            y += 12;
        }
        for (int i = 0; i < hearts; i++) {
            float v = hp20 - 2 * i;
            drawHeart(ctx, 7 + i * pitch, y + 1, v >= 2f ? 2 : (v >= 1f ? 1 : 0));
        }
        if (tb.showNumbers) {
            ctx.drawText(tr, num, 6 + heartsW + 4, y, 0xFFFFFFFF, true);
        }
        y += 12;

        if (second) {
            int x = 6;
            if (showArmor) {
                for (int i = 0; i < shields; i++) {
                    float v = armor - 2f * i;
                    drawShield(ctx, x + 1 + i * pitch, y + 1, v >= 2f ? 2 : (v >= 1f ? 1 : 0));
                }
                x += shields * pitch + 4;
                ctx.drawText(tr, as, x, y, 0xFFC8C8C8, true);
                x += tr.getWidth(as) + 8;
            }
            if (abs > 0f) {
                ctx.drawText(tr, "+" + (int) Math.ceil(abs), x, y, 0xFFFFD84A, true);
            }
        }
        m.pop();
    }

    private static void drawHeart(DrawContext ctx, int x, int y, int state) {
        String[] h = Gfx.HEART;
        Gfx.pattern(ctx, h, x - 1, y, 0xFF000000);
        Gfx.pattern(ctx, h, x + 1, y, 0xFF000000);
        Gfx.pattern(ctx, h, x, y - 1, 0xFF000000);
        Gfx.pattern(ctx, h, x, y + 1, 0xFF000000);
        Gfx.pattern(ctx, h, x, y, 0xFF3A0A0A);
        if (state == 2) {
            Gfx.pattern(ctx, h, x, y, 0xFFFF1313);
        } else if (state == 1) {
            Gfx.patternCols(ctx, h, x, y, 0xFFFF1313, 0, 4);
        }
        if (state > 0) ctx.fill(x + 1, y + 1, x + 2, y + 2, 0xFFFFB0B0);
    }

    private static void drawShield(DrawContext ctx, int x, int y, int state) {
        String[] sh = Gfx.SHIELD;
        Gfx.pattern(ctx, sh, x - 1, y, 0xFF000000);
        Gfx.pattern(ctx, sh, x + 1, y, 0xFF000000);
        Gfx.pattern(ctx, sh, x, y - 1, 0xFF000000);
        Gfx.pattern(ctx, sh, x, y + 1, 0xFF000000);
        Gfx.pattern(ctx, sh, x, y, 0xFF3F3F3F);
        if (state == 2) {
            Gfx.pattern(ctx, sh, x, y, 0xFFD0D0D0);
        } else if (state == 1) {
            Gfx.patternCols(ctx, sh, x, y, 0xFFD0D0D0, 0, 4);
        }
    }

    // -------------------------------------------------------------- Adventure
    /** Estilo Adventure: brazo plateado y barra con extremos redondeados. */
    private static void drawAdventure(DrawContext ctx, TextRenderer tr, LivingEntity t,
                                      HazanexConfig.TargetBar tb, HazanexConfig.Palette pal,
                                      int w, float fade) {
        float s = tb.scalePercent / 100f;
        MatrixStack m = ctx.getMatrices();

        float hp = t.getHealth();
        float max = Math.max(1f, t.getMaxHealth());
        float frac = MathHelper.clamp(hp / max, 0f, 1f);
        int armor = t.getArmor();
        float abs = t.getAbsorptionAmount();
        boolean showArmor = tb.showArmor && armor > 0;

        int bw = 150;
        int white = Gfx.argb(Math.round(255 * fade), 0xFFFFFF);

        m.push();
        m.translate(w / 2f, 8f, 0f);
        m.scale(s, s, 1f);

        int y = 0;
        if (tb.showName) {
            String name = tr.trimToWidth(t.getDisplayName().getString(), 220);
            Gfx.centerText(ctx, tr, name, 0, 0, white, true);
            y = 11;
        }
        // brazo plateado (encabezado)
        Tex.draw(ctx, Tex.HOTBAR_ARM, -bw / 2 - 14, y - 3, bw + 28, 16, 880, 80, pal.accent, fade);
        // barra
        int by = y + 10;
        Tex.capsule(ctx, -bw / 2 - 1, by - 1, bw + 2, 10, 0x05080F, 0.95f * fade);
        Tex.capsule(ctx, -bw / 2, by, bw, 8, pal.panel, 0.9f * fade);
        Tex.capsule(ctx, -bw / 2, by, Math.round(bw * frac), 8, pal.health, fade);
        if (tb.showNumbers) {
            String num = (int) Math.ceil(hp) + "/" + (int) Math.ceil(max);
            Gfx.centerText(ctx, tr, num, 0, by + 11, white, true);
        }
        if (showArmor) {
            Tex.icon(ctx, Tex.SHIELD, bw / 2 + 12, by + 4, 13, pal.armor, fade);
            ctx.drawText(tr, String.valueOf(armor), bw / 2 + 20, by, Gfx.argb(Math.round(255 * fade), pal.armor), true);
        }
        if (abs > 0f) {
            String as = "+" + (int) Math.ceil(abs);
            ctx.drawText(tr, as, -bw / 2 - 6 - tr.getWidth(as), by, Gfx.argb(Math.round(255 * fade), pal.absorption), true);
        }
        m.pop();
    }
}
