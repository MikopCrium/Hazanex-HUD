package com.hazanex.hud.render;

import com.hazanex.hud.config.HazanexConfig;
import com.hazanex.hud.map.MapCache;
import com.hazanex.hud.map.MapEntities;
import com.hazanex.hud.map.MapView;
import com.hazanex.hud.map.Waypoint;
import com.hazanex.hud.map.WaypointStore;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;

/**
 * Minimapa. Es global (mismos ajustes en todos los disenos) pero se dibuja con el estilo del diseno activo:
 * Minimalist = marco fino, Futurist = marco de visor (integrado en el casco si esta activo y con el mismo
 * movimiento), Adventure = anillo plateado, Vanilla = marco gris de Minecraft.
 * La imagen se genera con supermuestreo y filtro suave para que no se vea pixelada.
 */
public final class MinimapRenderer {
    private MinimapRenderer() {}

    private static final MapView VIEW = new MapView("minimap");
    private static boolean[] mask;
    private static int maskN = -1;
    private static HazanexConfig.MapShape maskShape;
    private static long lastStamp = Long.MIN_VALUE;

    public static void render(DrawContext ctx, MinecraftClient mc, ClientPlayerEntity p, HazanexConfig cfg) {
        HazanexConfig.Minimap mm = cfg.minimap;
        if (!mm.enabled || mc.world == null) return;

        TextRenderer tr = mc.textRenderer;
        HazanexConfig.Design design = cfg.design;
        boolean futurist = design == HazanexConfig.Design.FUTURIST;
        boolean adventure = design == HazanexConfig.Design.ADVENTURE;
        boolean vanilla = design == HazanexConfig.Design.VANILLA;
        boolean integrated = futurist && cfg.futurist.visorFrame;
        int accent = mm.borderColor >= 0 ? mm.borderColor : cfg.palette().accent;

        HazanexConfig.MapShape shape = mm.shape;
        if (shape == HazanexConfig.MapShape.AUTO) {
            shape = futurist ? HazanexConfig.MapShape.OCTAGON
                : (adventure ? HazanexConfig.MapShape.ROUND : HazanexConfig.MapShape.SQUARE);
        }
        boolean square = shape == HazanexConfig.MapShape.SQUARE;
        boolean round = shape == HazanexConfig.MapShape.ROUND;

        int n = mm.viewBlocks;
        int size = mm.sizePx;
        int ss = mm.smooth ? 2 : 1;
        int tn = n * ss;

        int sw = mc.getWindow().getScaledWidth();
        int sh = mc.getWindow().getScaledHeight();
        int pad = adventure && round ? Math.round(size * 0.17f) : 0;
        int mx = (integrated ? 42 : 8) + pad;
        int myTop = (integrated ? 26 : 8) + pad;
        int myBottom = (integrated ? 20 : 8) + pad;
        int textH = mm.showCoords ? 14 : 0;

        int x;
        int y;
        switch (mm.corner) {
            case TOP_LEFT -> { x = mx; y = myTop; }
            case BOTTOM_LEFT -> { x = mx; y = sh - myBottom - size - textH; }
            case BOTTOM_RIGHT -> { x = sw - mx - size; y = sh - myBottom - size - textH; }
            default -> { x = sw - mx - size; y = myTop; }
        }
        // movimiento del casco (Futurist)
        float depth = futurist && cfg.futurist.hudMotion ? 0.8f : 0f;
        x += Math.round(HudMotion.x(depth));
        y += Math.round(HudMotion.y(depth));

        // ---- componer la imagen del terreno (solo si algo cambio) ----
        if (VIEW.ensureSize(tn, tn)) lastStamp = Long.MIN_VALUE;
        if (maskN != tn || maskShape != shape) {
            mask = MapView.makeMask(tn, shape);
            maskN = tn;
            maskShape = shape;
            lastStamp = Long.MIN_VALUE;
        }
        boolean bakeBorder = !square && !(adventure && round);
        int ox = p.getBlockX() - n / 2;
        int oz = p.getBlockZ() - n / 2;
        long stamp = MapView.stamp(ox, oz, n, ss, shape.ordinal(), MapCache.version, accent, bakeBorder ? 1 : 0);
        if (stamp != lastStamp) {
            VIEW.compose(ox, oz, 1, mask, bakeBorder ? Gfx.argb(0xFF, accent) : 0, ss);
            lastStamp = stamp;
        }

        // ---- fondo y textura ----
        if (vanilla) {
            Gfx.vanillaPanel(ctx, x - 4, y - 4, size + 8, size + 8);
            ctx.fill(x - 1, y - 1, x + size + 1, y + size + 1, 0xFF000000);
        } else if (square) {
            ctx.fill(x - 1, y - 1, x + size + 1, y + size + 1, 0xC0080C16);
        } else if (adventure && round) {
            Tex.draw(ctx, Tex.DISC, x - 1, y - 1, size + 2, size + 2, 256, 256, cfg.palette().panel, 0.92f);
        }
        VIEW.setSmooth(mm.smooth);
        float alpha = mm.mapOpacity / 100f;
        if (alpha < 0.999f) RenderSystem.setShaderColor(1f, 1f, 1f, alpha);
        VIEW.draw(ctx, x, y, size, size);
        if (alpha < 0.999f) RenderSystem.setShaderColor(1f, 1f, 1f, 1f);

        // ---- marco segun el diseno ----
        if (futurist) {
            int a1 = Gfx.argb(0xFF, accent);
            Gfx.brackets(ctx, x - 4, y - 4, size + 8, size + 8, 10, a1);
            ctx.fill(x + size / 2 - 14, y - 5, x + size / 2 + 14, y - 4, a1);
            ctx.fill(x + size / 2 - 14, y + size + 4, x + size / 2 + 14, y + size + 5, a1);
            if (square) ctx.drawBorder(x - 1, y - 1, size + 2, size + 2, Gfx.argb(0x90, accent));
        } else if (adventure) {
            if (round) {
                int rw = Math.round(384f * (size / 2f - 0.5f) / 142f);
                Tex.draw(ctx, Tex.MAP_RING, x + size / 2 - rw / 2, y + size / 2 - rw / 2, rw, rw,
                    384, 384, accent, 1f);
            } else {
                ctx.drawBorder(x - 1, y - 1, size + 2, size + 2, Gfx.argb(0xFF, 0xC8D2E6));
                ctx.drawBorder(x - 3, y - 3, size + 6, size + 6, Gfx.argb(0x80, 0xC8D2E6));
            }
        } else if (square && !vanilla) {
            ctx.drawBorder(x - 1, y - 1, size + 2, size + 2, Gfx.argb(0xFF, accent));
        }

        // ---- marcadores ----
        double k = size / (double) n;
        double half = n / 2.0;
        double cxs = x + size / 2.0;
        double cys = y + size / 2.0;
        double px = p.getX();
        double py = p.getY();
        double pz = p.getZ();

        // puntos de ruta
        if (mm.showWaypoints) {
            String dim = WaypointStore.dimensionKey(mc);
            double lim = half - 2;
            for (Waypoint wp : WaypointStore.forWorld(mc)) {
                if (!wp.visible || !wp.dimension.equals(dim)) continue;
                double dx = wp.x + 0.5 - px;
                double dz = wp.z + 0.5 - pz;
                boolean inside = round
                    ? dx * dx + dz * dz <= lim * lim
                    : Math.abs(dx) <= lim && Math.abs(dz) <= lim;
                double ddx = dx;
                double ddz = dz;
                if (!inside) {
                    double f = round
                        ? lim / Math.sqrt(dx * dx + dz * dz)
                        : lim / Math.max(Math.abs(dx), Math.abs(dz));
                    ddx = dx * f;
                    ddz = dz * f;
                }
                int sx = (int) Math.round(cxs + ddx * k);
                int sy = (int) Math.round(cys + ddz * k);
                wp.drawIcon(ctx, sx, sy, 11, inside ? 1f : 0.85f);
                if (inside && mm.waypointNames) {
                    Gfx.smallText(ctx, tr, wp.name, sx, sy + 6, 0xFFFFFFFF, 0.6f, true);
                }
            }
        }

        // jugadores y mobs
        boolean faces = mm.entityDisplay == HazanexConfig.EntityDisplay.HEADS;
        boolean layerOn = MapCache.isLayerActive();
        double lim = half - 1;
        for (Entity e : mc.world.getEntities()) {
            if (e == p) continue;
            MapEntities.Kind kind = MapEntities.classify(e);
            if (kind == null || !MapEntities.allowed(kind, mm)) continue;
            double dx = e.getX() - px;
            double dz = e.getZ() - pz;
            if (Math.abs(dx) > lim || Math.abs(dz) > lim) continue;
            if (round && dx * dx + dz * dz > lim * lim) continue;
            if (kind != MapEntities.Kind.PLAYER && layerOn && Math.abs(e.getY() - py) > 12) continue;
            int sx = (int) Math.round(cxs + dx * k);
            int sy = (int) Math.round(cys + dz * k);
            MapEntities.draw(ctx, e, kind, mm, sx, sy, faces, 3, 8);
        }

        // el propio jugador: punto redondo con flecha, con su propio color
        MapEntities.drawSelf(ctx, (int) Math.round(cxs), (int) Math.round(cys), p.getYaw(), mm.selfColor, 0.8f);

        // norte
        if (mm.showNorth) {
            Gfx.smallText(ctx, tr, "N", x + size / 2, y + 2, 0xFFFF6B6B, 0.8f, true);
        }

        // coordenadas
        if (mm.showCoords) {
            String coords = p.getBlockX() + ", " + p.getBlockY() + ", " + p.getBlockZ();
            if (layerOn) coords += "  [nivel]";
            int col = futurist ? Gfx.argb(0xFF, accent) : (vanilla || adventure ? 0xFFFFFFFF : 0xFFB8C4D8);
            int ty = y + size + (futurist || vanilla ? 8 : (adventure ? pad - 1 : 4));
            Gfx.smallText(ctx, tr, coords, x + size / 2, ty, col, 0.85f, true);
        }
    }
}
