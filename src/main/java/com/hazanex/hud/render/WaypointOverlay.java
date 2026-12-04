package com.hazanex.hud.render;

import com.hazanex.hud.config.HazanexConfig;
import com.hazanex.hud.map.Waypoint;
import com.hazanex.hud.map.WaypointStore;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.Camera;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/**
 * Puntos de ruta "a distancia": un rombo pequeno en pantalla. El nombre y la distancia solo
 * aparecen cuando apuntas al punto (el mas cercano al centro de la mira).
 * La posicion se proyecta con la camara y el FOV de las opciones (aproximado).
 */
public final class WaypointOverlay {
    private WaypointOverlay() {}

    private static final double AIM_RADIUS = 22.0;

    public static void render(DrawContext ctx, MinecraftClient mc, ClientPlayerEntity p, HazanexConfig cfg) {
        HazanexConfig.Minimap mm = cfg.minimap;
        if (!mm.showWaypoints || !mm.worldWaypoints || mc.world == null) return;

        List<Waypoint> list = WaypointStore.forWorld(mc);
        if (list.isEmpty()) return;

        Camera cam = mc.gameRenderer.getCamera();
        if (!cam.isReady()) return;
        Vec3d pos = cam.getPos();

        double yaw = Math.toRadians(cam.getYaw());
        double pitch = Math.toRadians(cam.getPitch());
        double sinY = Math.sin(yaw);
        double cosY = Math.cos(yaw);
        double sinP = Math.sin(pitch);
        double cosP = Math.cos(pitch);
        // base de la camara: adelante, derecha, arriba
        double fx = -sinY * cosP;
        double fy = -sinP;
        double fz = cosY * cosP;
        double rx = -cosY;
        double rz = -sinY;
        double ux = -sinY * sinP;
        double uy = cosP;
        double uz = cosY * sinP;

        int w = mc.getWindow().getScaledWidth();
        int h = mc.getWindow().getScaledHeight();
        double tanHalf = Math.tan(Math.toRadians(mc.options.getFov().getValue()) / 2.0);
        double aspect = w / (double) h;
        TextRenderer tr = mc.textRenderer;
        String dim = WaypointStore.dimensionKey(mc);

        Waypoint aimed = null;
        int aimX = 0;
        int aimY = 0;
        double aimDist = 0;
        double bestAim = AIM_RADIUS * AIM_RADIUS;

        for (Waypoint wp : list) {
            if (!wp.visible || !wp.dimension.equals(dim)) continue;
            double dx = wp.x + 0.5 - pos.x;
            double dy = wp.y + 1.5 - pos.y;
            double dz = wp.z + 0.5 - pos.z;
            double fw = dx * fx + dy * fy + dz * fz;
            if (fw < 0.5) continue; // detras de la camara
            double rt = dx * rx + dz * rz;
            double up = dx * ux + dy * uy + dz * uz;
            double ndcX = rt / (fw * tanHalf * aspect);
            double ndcY = up / (fw * tanHalf);
            int sx = (int) Math.round(w / 2.0 + ndcX * w / 2.0);
            int sy = (int) Math.round(h / 2.0 - ndcY * h / 2.0);
            if (sx < 6 || sx > w - 6 || sy < 6 || sy > h - 6) continue;

            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (dist < 3) continue;

            // icono pequeno del punto
            wp.drawIcon(ctx, sx, sy, 10, 0.92f);

            double ax = sx - w / 2.0;
            double ay = sy - h / 2.0;
            double d2 = ax * ax + ay * ay;
            if (d2 < bestAim) {
                bestAim = d2;
                aimed = wp;
                aimX = sx;
                aimY = sy;
                aimDist = dist;
            }
        }

        // el punto apuntado muestra nombre y distancia (pequenos)
        if (aimed != null) {
            int rgb = aimed.rgb();
            aimed.drawIcon(ctx, aimX, aimY, 15, 1f);
            Gfx.smallText(ctx, tr, aimed.name, aimX, aimY - 14, Gfx.argb(0xFF, rgb), 0.7f, true);
            Gfx.smallText(ctx, tr, Math.round(aimDist) + " m", aimX, aimY + 9, 0xFFD8DEE9, 0.55f, true);
        }
    }
}
