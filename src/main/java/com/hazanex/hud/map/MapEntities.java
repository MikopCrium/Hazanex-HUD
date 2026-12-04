package com.hazanex.hud.map;

import com.hazanex.hud.config.HazanexConfig;
import com.hazanex.hud.render.Tex;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.Angerable;
import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.ZombifiedPiglinEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/** Clasificacion y dibujo de jugadores y mobs en los mapas. */
public final class MapEntities {
    private MapEntities() {}

    public enum Kind { PLAYER, HOSTILE, NEUTRAL, PASSIVE }

    /** @return null si la entidad no se debe mostrar. */
    public static Kind classify(Entity e) {
        if (!(e instanceof LivingEntity)) return null;
        if (e instanceof ArmorStandEntity || e.isInvisible() || e.isSpectator()) return null;
        if (e instanceof PlayerEntity) return Kind.PLAYER;
        if (e instanceof EndermanEntity || e instanceof ZombifiedPiglinEntity) return Kind.NEUTRAL;
        if (e instanceof Monster) return Kind.HOSTILE;
        if (e instanceof Angerable) return Kind.NEUTRAL;
        return Kind.PASSIVE;
    }

    public static boolean allowed(Kind k, HazanexConfig.Minimap mm) {
        return switch (k) {
            case PLAYER -> mm.showPlayers;
            case HOSTILE -> mm.showHostile;
            case NEUTRAL -> mm.showNeutral;
            case PASSIVE -> mm.showPassive;
        };
    }

    public static int dotColor(Kind k, HazanexConfig.Minimap mm) {
        int rgb = switch (k) {
            case PLAYER -> mm.playerColor;
            case HOSTILE -> mm.hostileColor;
            case NEUTRAL -> mm.neutralColor;
            case PASSIVE -> mm.passiveColor;
        };
        return 0xFF000000 | (rgb & 0xFFFFFF);
    }

    /** Dibuja una entidad: punto redondo suave de color, o su cara (jugadores y mobs conocidos). */
    public static void draw(DrawContext ctx, Entity e, Kind kind, HazanexConfig.Minimap mm, int sx, int sy,
                            boolean faces, int dot, int facePx) {
        int color = dotColor(kind, mm);
        if (faces) {
            if (e instanceof AbstractClientPlayerEntity ap) {
                Identifier skin = ap.getSkinTextures().texture();
                int x0 = sx - facePx / 2;
                int y0 = sy - facePx / 2;
                ctx.fill(x0 - 1, y0 - 1, x0 + facePx + 1, y0 + facePx + 2, 0xB0000000);
                ctx.drawTexture(skin, x0, y0, facePx, facePx, 8f, 8f, 8, 8, 64, 64);
                ctx.drawTexture(skin, x0, y0, facePx, facePx, 40f, 8f, 8, 8, 64, 64);
                ctx.fill(x0, y0 + facePx, x0 + facePx, y0 + facePx + 1, color);
                return;
            }
            if (MobFaces.draw(ctx, e, sx, sy, facePx)) {
                ctx.fill(sx - facePx / 2, sy + facePx / 2 + 1, sx + facePx / 2, sy + facePx / 2 + 2, color);
                return;
            }
        }
        // punto redondo con borde oscuro (el icono ocupa ~80% de la celda)
        Tex.icon(ctx, Tex.DOT, sx, sy, Math.round(dot * 2.6f), color & 0xFFFFFF, 1f);
    }

    /**
     * Marcador del propio jugador: punto REDONDO (distinto a los puntos de ruta) con una flecha que
     * indica hacia donde miras. k = factor de tamano.
     */
    public static void drawSelf(DrawContext ctx, int sx, int sy, float yawDeg, int rgb, float k) {
        MatrixStack m = ctx.getMatrices();
        m.push();
        m.translate((float) sx, (float) sy, 0f);
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(yawDeg + 180f));
        Tex.icon(ctx, Tex.ARROW, 0, Math.round(-8f * k), Math.round(14f * k), rgb, 1f);
        m.pop();
        Tex.icon(ctx, Tex.DOT, sx, sy, Math.round(13f * k), rgb, 1f);
    }
}
