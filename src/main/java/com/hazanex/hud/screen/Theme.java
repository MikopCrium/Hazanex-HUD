package com.hazanex.hud.screen;

import com.hazanex.hud.config.HazanexConfig;
import com.hazanex.hud.render.Gfx;
import com.hazanex.hud.render.Tex;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.widget.ButtonWidget;

import java.util.List;

/**
 * Estilo visual de los menus del mapa y de los puntos segun el diseno del HUD:
 * Minimalist = paneles planos oscuros, Futurist = paneles de visor con esquinas de neon,
 * Vanilla = paneles grises de Minecraft con botones originales.
 */
public final class Theme {
    private Theme() {}

    public enum Style { MINIMALIST, FUTURIST, ADVENTURE, VANILLA }

    public static Style style() {
        switch (HazanexConfig.get().design) {
            case FUTURIST:
                return Style.FUTURIST;
            case ADVENTURE:
                return Style.ADVENTURE;
            case VANILLA:
                return Style.VANILLA;
            default:
                return Style.MINIMALIST;
        }
    }

    public static int accentRgb() {
        return HazanexConfig.get().palette().accent & 0xFFFFFF;
    }

    // ----------------------------------------------------------------- colores
    public static int textColor() {
        return style() == Style.VANILLA ? 0xFF404040 : 0xFFFFFFFF;
    }

    public static int mutedColor() {
        return style() == Style.VANILLA ? 0xFF6B6B6B : 0xFF8C9AB4;
    }

    public static int keyColor() {
        return style() == Style.VANILLA ? 0xFF3A3AA8 : Gfx.argb(0xFF, accentRgb());
    }

    public static boolean shadow() {
        return style() != Style.VANILLA;
    }

    // ------------------------------------------------------------------- texto
    public static void text(DrawContext ctx, TextRenderer tr, String s, int x, int y) {
        ctx.drawText(tr, s, x, y, textColor(), shadow());
    }

    public static void muted(DrawContext ctx, TextRenderer tr, String s, int x, int y) {
        ctx.drawText(tr, s, x, y, mutedColor(), shadow());
    }

    public static void key(DrawContext ctx, TextRenderer tr, String s, int x, int y) {
        ctx.drawText(tr, s, x, y, keyColor(), shadow());
    }

    public static void title(DrawContext ctx, TextRenderer tr, String s, int cx, int y) {
        int color = style() == Style.FUTURIST ? Gfx.argb(0xFF, accentRgb()) : textColor();
        ctx.drawText(tr, s, cx - tr.getWidth(s) / 2, y, color, shadow());
    }

    public static void small(DrawContext ctx, TextRenderer tr, String s, int x, int y, float scale,
                             boolean center, boolean muted) {
        Gfx.smallTextS(ctx, tr, s, x, y, muted ? mutedColor() : textColor(), scale, center, shadow());
    }

    // ------------------------------------------------------------------ paneles
    public static void panel(DrawContext ctx, int x, int y, int w, int h) {
        switch (style()) {
            case VANILLA -> Gfx.vanillaPanel(ctx, x, y, w, h);
            case FUTURIST -> {
                int acc = accentRgb();
                ctx.fill(x, y, x + w, y + h, 0xE0050A14);
                ctx.fillGradient(x, y, x + w, y + Math.min(26, h), Gfx.argb(0x40, acc), 0x00000000);
                Gfx.brackets(ctx, x, y, w, h, 8, Gfx.argb(0xFF, acc));
                ctx.fill(x + 10, y, x + w - 10, y + 1, Gfx.argb(0x70, acc));
                ctx.fill(x + 10, y + h - 1, x + w - 10, y + h, Gfx.argb(0x70, acc));
            }
            case ADVENTURE -> {
                ctx.fill(x, y, x + w, y + h, 0xE60A0F1A);
                ctx.drawBorder(x, y, w, h, 0xFFAEB8CC);
                ctx.drawBorder(x + 2, y + 2, w - 4, h - 4, 0x55AEB8CC);
                Tex.icon(ctx, Tex.DIAMOND, x + 1, y + 1, 9, 0xE6ECFA, 1f);
                Tex.icon(ctx, Tex.DIAMOND, x + w - 1, y + 1, 9, 0xE6ECFA, 1f);
                Tex.icon(ctx, Tex.DIAMOND, x + 1, y + h - 1, 9, 0xE6ECFA, 1f);
                Tex.icon(ctx, Tex.DIAMOND, x + w - 1, y + h - 1, 9, 0xE6ECFA, 1f);
            }
            default -> {
                ctx.fill(x, y, x + w, y + h, 0xE60B0F18);
                ctx.drawBorder(x, y, w, h, Gfx.argb(0x90, accentRgb()));
            }
        }
    }

    // ------------------------------------------------------------------ botones
    /** Repinta los botones con el estilo del diseno (en Vanilla se dejan los originales). */
    public static void overlayButtons(DrawContext ctx, TextRenderer tr, List<? extends Element> children) {
        Style st = style();
        if (st == Style.VANILLA) return;
        int acc = accentRgb();
        for (Element e : children) {
            if (!(e instanceof ButtonWidget bw) || !bw.visible) continue;
            int x = bw.getX();
            int y = bw.getY();
            int w = bw.getWidth();
            int h = bw.getHeight();
            boolean hover = bw.isHovered() && bw.active;
            int textCol;
            if (!bw.active) {
                textCol = 0xFF6B7488;
            } else {
                textCol = hover ? Gfx.argb(0xFF, acc) : 0xFFFFFFFF;
            }
            if (st == Style.FUTURIST) {
                ctx.fill(x, y, x + w, y + h, hover ? Gfx.argb(0x40, acc) : 0xD0050A14);
                Gfx.brackets(ctx, x, y, w, h, 4, Gfx.argb(hover ? 0xFF : 0x99, acc));
            } else if (st == Style.ADVENTURE) {
                ctx.fill(x, y, x + w, y + h, hover ? 0xF0182034 : 0xF00A0F1A);
                ctx.drawBorder(x, y, w, h, hover ? 0xFFFFFFFF : 0xFFAEB8CC);
                ctx.drawBorder(x + 2, y + 2, w - 4, h - 4, hover ? 0x80FFFFFF : 0x40AEB8CC);
            } else {
                ctx.fill(x, y, x + w, y + h, hover ? 0xFF1B2335 : 0xFF111725);
                ctx.drawBorder(x, y, w, h, hover ? Gfx.argb(0xFF, acc) : 0xFF2A3A5C);
            }
            ctx.drawCenteredTextWithShadow(tr, bw.getMessage(), x + w / 2, y + (h - 8) / 2, textCol);
        }
    }
}
