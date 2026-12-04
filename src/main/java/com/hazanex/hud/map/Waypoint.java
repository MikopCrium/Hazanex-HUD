package com.hazanex.hud.map;

import com.hazanex.hud.render.Tex;

/** Punto de ruta guardado. */
public class Waypoint {
    /** Paleta antigua (v1.1): se mantiene para los puntos ya guardados y como colores por defecto. */
    public static final int[] COLORS = {
        0xFF4A4A, 0xFFB02E, 0xFFD84A, 0x4DFFB4, 0x5CE1FF, 0x6C8BFF, 0xA98BFF, 0xFF5CC8, 0xFFFFFF
    };

    /** Disenos de punto: celda del atlas de iconos y nombre. */
    public static final int[] SHAPE_CELLS = {
        Tex.DIAMOND, Tex.DOT, Tex.TARGET, Tex.PIN, Tex.STAR, Tex.FLAG,
        Tex.HOUSE, Tex.SKULL, Tex.CROSS, Tex.TRIANGLE, Tex.SQUARE, Tex.HEART
    };
    public static final String[] SHAPE_NAMES = {
        "Rombo", "Círculo", "Diana", "Chincheta", "Estrella", "Bandera",
        "Casa", "Calavera", "Cruz", "Triángulo", "Cuadrado", "Corazón"
    };

    public String name = "Punto";
    public int x;
    public int y;
    public int z;
    public int colorIndex = 4;
    /** Color RGB personalizado; -1 = usar colorIndex (puntos antiguos). */
    public int color = -1;
    /** Diseno del punto (indice de SHAPE_CELLS). */
    public int shape = 0;
    public String dimension = "minecraft:overworld";
    public boolean visible = true;

    public int rgb() {
        if (color >= 0) return color & 0xFFFFFF;
        return COLORS[Math.floorMod(colorIndex, COLORS.length)];
    }

    public int iconCell() {
        return SHAPE_CELLS[Math.floorMod(shape, SHAPE_CELLS.length)];
    }

    /** Dibuja el icono del punto centrado; las chinchetas apuntan con la punta al sitio. */
    public void drawIcon(net.minecraft.client.gui.DrawContext ctx, int sx, int sy, int size, float alpha) {
        int cell = iconCell();
        int cy = cell == Tex.PIN ? sy - Math.round(size * 0.3f) : sy;
        Tex.icon(ctx, cell, sx, cy, size, rgb(), alpha);
    }
}
