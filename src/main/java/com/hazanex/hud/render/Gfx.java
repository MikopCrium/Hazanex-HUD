package com.hazanex.hud.render;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;

/** Utilidades de dibujo (solo rectangulos, degradados y texto: nada fragil). */
public final class Gfx {
    private Gfx() {}

    public static final String[] SHIELD = {
        "#######",
        "#######",
        "#######",
        "#######",
        ".#####.",
        "..###..",
        "...#..."
    };

    public static final String[] HEART = {
        ".##.##.",
        "#######",
        "#######",
        ".#####.",
        "..###..",
        "...#..."
    };

    public static final String[] DRUMSTICK = {
        "....###",
        "...####",
        "..#####",
        "..####.",
        ".#.##..",
        "##.#..."
    };

    public static int argb(int alpha, int rgb) {
        return (MathHelper.clamp(alpha, 0, 255) << 24) | (rgb & 0xFFFFFF);
    }

    /** alpha base (0-255) multiplicado por un factor (0-1). */
    public static int fade(int baseAlpha, float mul, int rgb) {
        return argb(Math.round(baseAlpha * mul), rgb);
    }

    public static void pattern(DrawContext ctx, String[] rows, int x, int y, int color) {
        for (int r = 0; r < rows.length; r++) {
            String row = rows[r];
            int c = 0;
            while (c < row.length()) {
                if (row.charAt(c) == '#') {
                    int start = c;
                    while (c < row.length() && row.charAt(c) == '#') c++;
                    ctx.fill(x + start, y + r, x + c, y + r + 1, color);
                } else {
                    c++;
                }
            }
        }
    }

    /** Barra horizontal dividida en 'count' segmentos. */
    public static void segmentsH(DrawContext ctx, int x, int y, int w, int h, int count,
                                 float frac, int fillColor, int emptyColor, int gap) {
        float segW = (w - (count - 1) * gap) / (float) count;
        for (int i = 0; i < count; i++) {
            int x0 = x + Math.round(i * (segW + gap));
            int x1 = x + Math.round(i * (segW + gap) + segW);
            if (x1 <= x0) x1 = x0 + 1;
            float seg = MathHelper.clamp(frac * count - i, 0f, 1f);
            int fx = x0 + Math.round((x1 - x0) * seg);
            if (seg > 0f && fx == x0) fx = x0 + 1;
            if (fx > x0) ctx.fill(x0, y, Math.min(fx, x1), y + h, fillColor);
            if (fx < x1) ctx.fill(fx, y, x1, y + h, emptyColor);
        }
    }

    /** Barra vertical (se llena de abajo hacia arriba). */
    public static void segmentsV(DrawContext ctx, int x, int y, int w, int h, int count,
                                 float frac, int fillColor, int emptyColor, int gap) {
        float segH = (h - (count - 1) * gap) / (float) count;
        for (int i = 0; i < count; i++) {
            int y1 = y + h - Math.round(i * (segH + gap));
            int y0 = y + h - Math.round(i * (segH + gap) + segH);
            if (y1 <= y0) y0 = y1 - 1;
            float seg = MathHelper.clamp(frac * count - i, 0f, 1f);
            int fy = y1 - Math.round((y1 - y0) * seg);
            if (seg > 0f && fy == y1) fy = y1 - 1;
            if (fy < y1) ctx.fill(x, Math.max(fy, y0), x + w, y1, fillColor);
            if (fy > y0) ctx.fill(x, y0, x + w, fy, emptyColor);
        }
    }

    /** Solo las cuatro esquinas de un rectangulo. */
    public static void brackets(DrawContext ctx, int x, int y, int w, int h, int len, int color) {
        ctx.fill(x, y, x + len, y + 1, color);
        ctx.fill(x, y, x + 1, y + len, color);
        ctx.fill(x + w - len, y, x + w, y + 1, color);
        ctx.fill(x + w - 1, y, x + w, y + len, color);
        ctx.fill(x, y + h - 1, x + len, y + h, color);
        ctx.fill(x, y + h - len, x + 1, y + h, color);
        ctx.fill(x + w - len, y + h - 1, x + w, y + h, color);
        ctx.fill(x + w - 1, y + h - len, x + w, y + h, color);
    }

    /** Diagonal de 45 grados. dir=+1 baja hacia la derecha, dir=-1 baja hacia la izquierda. */
    public static void diag(DrawContext ctx, int x, int y, int len, int dir, int color) {
        for (int i = 0; i <= len; i++) {
            int px = x + dir * i;
            ctx.fill(px, y + i, px + 2, y + i + 1, color);
        }
    }

    public static void centerText(DrawContext ctx, TextRenderer tr, String s, int cx, int y,
                                  int color, boolean shadow) {
        ctx.drawText(tr, s, cx - tr.getWidth(s) / 2, y, color, shadow);
    }

    /** Rombo relleno de radio r. */
    public static void diamond(DrawContext ctx, int cx, int cy, int r, int color) {
        for (int i = -r; i <= r; i++) {
            int half = r - Math.abs(i);
            ctx.fill(cx - half, cy + i, cx + half + 1, cy + i + 1, color);
        }
    }

    /** Texto escalado (con sombra). */
    public static void smallText(DrawContext ctx, TextRenderer tr, String s, int x, int y,
                                 int color, float scale, boolean center) {
        MatrixStack m = ctx.getMatrices();
        m.push();
        m.translate((float) x, (float) y, 0f);
        m.scale(scale, scale, 1f);
        int off = center ? tr.getWidth(s) / 2 : 0;
        ctx.drawText(tr, s, -off, 0, color, true);
        m.pop();
    }

    /** Fila de cuadrados que se llenan de abajo hacia arriba (estilo bateria). */
    public static void squares(DrawContext ctx, int x, int y, int seg, int gap, int count,
                               float frac, int fillColor, int emptyColor) {
        for (int i = 0; i < count; i++) {
            int sx = x + i * (seg + gap);
            ctx.fill(sx, y, sx + seg, y + seg, emptyColor);
            float s = MathHelper.clamp(frac * count - i, 0f, 1f);
            if (s > 0f) {
                int h = Math.max(1, Math.round(seg * s));
                ctx.fill(sx, y + seg - h, sx + seg, y + seg, fillColor);
            }
        }
    }

    /** Como pattern(), pero solo las columnas [fromCol, toCol). */
    public static void patternCols(DrawContext ctx, String[] rows, int x, int y, int color, int fromCol, int toCol) {
        for (int r = 0; r < rows.length; r++) {
            String row = rows[r];
            for (int c = Math.max(0, fromCol); c < Math.min(row.length(), toCol); c++) {
                if (row.charAt(c) == '#') {
                    ctx.fill(x + c, y + r, x + c + 1, y + r + 1, color);
                }
            }
        }
    }

    /** Texto escalado con control de sombra. */
    public static void smallTextS(DrawContext ctx, TextRenderer tr, String s, int x, int y,
                                  int color, float scale, boolean center, boolean shadow) {
        MatrixStack m = ctx.getMatrices();
        m.push();
        m.translate((float) x, (float) y, 0f);
        m.scale(scale, scale, 1f);
        int off = center ? tr.getWidth(s) / 2 : 0;
        ctx.drawText(tr, s, -off, 0, color, shadow);
        m.pop();
    }

    /** Panel gris con relieve, como los menus de Minecraft. */
    public static void vanillaPanel(DrawContext ctx, int x, int y, int w, int h) {
        ctx.fill(x, y, x + w, y + h, 0xFF000000);
        ctx.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFFC6C6C6);
        ctx.fill(x + 1, y + 1, x + w - 2, y + 3, 0xFFFFFFFF);
        ctx.fill(x + 1, y + 1, x + 3, y + h - 2, 0xFFFFFFFF);
        ctx.fill(x + 2, y + h - 3, x + w - 1, y + h - 1, 0xFF555555);
        ctx.fill(x + w - 3, y + 2, x + w - 1, y + h - 1, 0xFF555555);
    }

    /** Caja de tooltip de Minecraft (fondo oscuro con borde morado). */
    public static void tooltipBox(DrawContext ctx, int x, int y, int w, int h) {
        ctx.fill(x + 1, y, x + w - 1, y + h, 0xF0100010);
        ctx.fill(x, y + 1, x + 1, y + h - 1, 0xF0100010);
        ctx.fill(x + w - 1, y + 1, x + w, y + h - 1, 0xF0100010);
        ctx.fillGradient(x + 1, y + 1, x + 2, y + h - 1, 0x505000FF, 0x5028007F);
        ctx.fillGradient(x + w - 2, y + 1, x + w - 1, y + h - 1, 0x505000FF, 0x5028007F);
        ctx.fill(x + 1, y + 1, x + w - 1, y + 2, 0x505000FF);
        ctx.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, 0x5028007F);
    }
}
