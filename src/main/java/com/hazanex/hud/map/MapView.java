package com.hazanex.hud.map;

import com.hazanex.hud.config.HazanexConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

/** Textura dinamica donde se compone el mapa a partir de los tiles. */
public final class MapView {
    private final Identifier id;
    private NativeImageBackedTexture tex;
    private NativeImage img;
    private int w;
    private int h;
    private boolean smooth;

    public MapView(String name) {
        this.id = Identifier.of("hazanexhud", name);
    }

    /** @return true si se (re)creo la textura (hay que recomponer). */
    public boolean ensureSize(int nw, int nh) {
        if (tex != null && nw == w && nh == h) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (tex != null) mc.getTextureManager().destroyTexture(id);
        w = nw;
        h = nh;
        img = new NativeImage(NativeImage.Format.RGBA, w, h, false);
        tex = new NativeImageBackedTexture(img);
        mc.getTextureManager().registerTexture(id, tex);
        tex.setFilter(false, false);
        smooth = false;
        return true;
    }

    /** Filtro bilineal (suave) o por vecino mas cercano (bloques nitidos). */
    public void setSmooth(boolean value) {
        if (tex == null || value == smooth) return;
        tex.setFilter(value, false);
        smooth = value;
    }

    public static long stamp(int... vals) {
        long hsh = 1125899906842597L;
        for (int v : vals) hsh = 31 * hsh + v;
        return hsh;
    }

    /** Mascara de forma (null = cuadrado completo) para una imagen de n x n texeles. */
    public static boolean[] makeMask(int n, HazanexConfig.MapShape shape) {
        if (shape == HazanexConfig.MapShape.SQUARE || shape == HazanexConfig.MapShape.AUTO) return null;
        boolean[] m = new boolean[n * n];
        double half = n / 2.0;
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                double dx = x + 0.5 - half;
                double dy = y + 0.5 - half;
                boolean in;
                if (shape == HazanexConfig.MapShape.ROUND) {
                    in = dx * dx + dy * dy <= half * half;
                } else {
                    in = Math.abs(dx) + Math.abs(dy) <= half * 1.55;
                }
                m[y * n + x] = in;
            }
        }
        return m;
    }

    /**
     * Compone la imagen. Cada texel representa step/ss bloques empezando en (originX, originZ)
     * (ss = supermuestreo: texeles por bloque; con 2 el borde de formas redondas queda mucho mas suave).
     * Con mascara, los texeles fuera son transparentes y el borde se pinta con borderArgb (si != 0).
     */
    public void compose(int originX, int originZ, int step, boolean[] mask, int borderArgb, int ss) {
        int lastCx = Integer.MIN_VALUE;
        int lastCz = Integer.MIN_VALUE;
        MapCache.Tile tile = null;
        for (int ty = 0; ty < h; ty++) {
            int bz = originZ + Math.floorDiv(ty * step, ss);
            for (int tx = 0; tx < w; tx++) {
                int idx = ty * w + tx;
                if (mask != null && !mask[idx]) {
                    img.setColor(tx, ty, 0);
                    continue;
                }
                int bx = originX + Math.floorDiv(tx * step, ss);
                int cx = bx >> 4;
                int cz = bz >> 4;
                if (cx != lastCx || cz != lastCz) {
                    tile = MapCache.get(cx, cz);
                    lastCx = cx;
                    lastCz = cz;
                }
                int argb;
                if (tile == null || !tile.built) {
                    argb = MapCache.UNKNOWN;
                } else {
                    argb = tile.colors[((bz & 15) << 4) | (bx & 15)];
                    if (tile.stale) argb = ((argb >> 1) & 0x7F7F7F) | 0xFF000000;
                }
                if (mask != null && borderArgb != 0 && isEdge(mask, tx, ty, idx, ss)) argb = borderArgb;
                img.setColor(tx, ty, toAbgr(argb));
            }
        }
        tex.upload();
    }

    private boolean isEdge(boolean[] mask, int x, int y, int idx, int ss) {
        int t = Math.max(1, ss);
        if (x < t || y < t || x >= w - t || y >= h - t) return true;
        for (int k = 1; k <= t; k++) {
            if (!mask[idx - k] || !mask[idx + k] || !mask[idx - k * w] || !mask[idx + k * w]) return true;
        }
        return false;
    }

    private static int toAbgr(int argb) {
        return (argb & 0xFF00FF00) | ((argb >> 16) & 0xFF) | ((argb & 0xFF) << 16);
    }

    public void draw(DrawContext ctx, int x, int y, int dw, int dh) {
        if (tex == null) return;
        ctx.drawTexture(id, x, y, dw, dh, 0f, 0f, w, h, w, h);
    }
}
