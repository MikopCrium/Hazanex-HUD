package com.hazanex.hud.map;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;

/**
 * Cara de los mobs: se recorta la parte frontal de la cabeza de la textura real del mob.
 * Hay una tabla con los mobs vanilla; si un mob no esta en la tabla se dibuja un punto.
 */
public final class MobFaces {
    private MobFaces() {}

    /** Trozo de textura (u, v, ancho, alto) y su posicion dentro de la cara final. */
    private record Part(int u, int v, int w, int h, int dx, int dy) {}

    /** ow x oh = tamano total de la cara en texeles; tw x th = tamano de la textura. */
    private record Face(int ow, int oh, int tw, int th, Part[] parts) {}

    private static final Map<String, Face> FACES = new HashMap<>();

    private static void put(String id, int u, int v, int w, int h, int tw, int th) {
        FACES.put(id, new Face(w, h, tw, th, new Part[]{new Part(u, v, w, h, 0, 0)}));
    }

    /** Caballos: frente (6x5) + hocico (4x5) apilados. */
    private static void putHorse(String id) {
        FACES.put(id, new Face(6, 10, 64, 64, new Part[]{
            new Part(7, 20, 6, 5, 0, 0),
            new Part(5, 30, 4, 5, 1, 5)
        }));
    }

    static {
        // bipedos (cabeza 8x8x8)
        put("zombie", 8, 8, 8, 8, 64, 64);
        put("husk", 8, 8, 8, 8, 64, 64);
        put("drowned", 8, 8, 8, 8, 64, 64);
        put("giant", 8, 8, 8, 8, 64, 64);
        put("skeleton", 8, 8, 8, 8, 64, 32);
        put("stray", 8, 8, 8, 8, 64, 32);
        put("bogged", 8, 8, 8, 8, 64, 32);
        put("wither_skeleton", 8, 8, 8, 8, 64, 32);
        put("creeper", 8, 8, 8, 8, 64, 32);
        put("enderman", 8, 8, 8, 8, 64, 32);
        put("blaze", 8, 8, 8, 8, 64, 32);
        put("snow_golem", 8, 8, 8, 8, 64, 64);
        // aldeanos e illagers (cabeza 8x10x8)
        put("villager", 8, 8, 8, 10, 64, 64);
        put("wandering_trader", 8, 8, 8, 10, 64, 64);
        put("zombie_villager", 8, 8, 8, 10, 64, 64);
        put("pillager", 8, 8, 8, 10, 64, 64);
        put("vindicator", 8, 8, 8, 10, 64, 64);
        put("evoker", 8, 8, 8, 10, 64, 64);
        put("illusioner", 8, 8, 8, 10, 64, 64);
        put("witch", 8, 8, 8, 10, 64, 128);
        put("iron_golem", 8, 8, 8, 10, 128, 128);
        // piglins
        put("piglin", 8, 8, 10, 8, 64, 64);
        put("piglin_brute", 8, 8, 10, 8, 64, 64);
        put("zombified_piglin", 8, 8, 10, 8, 64, 64);
        // animales de granja y mascotas
        put("pig", 8, 8, 8, 8, 64, 32);
        put("cow", 6, 6, 8, 8, 64, 32);
        put("mooshroom", 6, 6, 8, 8, 64, 32);
        put("sheep", 8, 8, 6, 6, 64, 32);
        put("chicken", 3, 3, 4, 6, 64, 32);
        put("wolf", 4, 4, 6, 6, 64, 32);
        put("cat", 4, 4, 5, 4, 64, 32);
        put("ocelot", 4, 4, 5, 4, 64, 32);
        put("rabbit", 37, 5, 5, 4, 64, 32);
        put("polar_bear", 7, 7, 7, 7, 128, 64);
        put("fox", 7, 11, 8, 6, 48, 32);
        // caballos
        putHorse("horse");
        putHorse("donkey");
        putHorse("mule");
        putHorse("skeleton_horse");
        putHorse("zombie_horse");
        // acuaticos y voladores
        put("cod", 14, 3, 2, 4, 32, 32);
        put("salmon", 25, 14, 2, 4, 32, 32);
        put("squid", 12, 12, 12, 16, 64, 32);
        put("glow_squid", 12, 12, 12, 16, 64, 32);
        put("guardian", 16, 16, 12, 12, 64, 64);
        put("elder_guardian", 16, 16, 12, 12, 64, 64);
        put("bat", 6, 6, 6, 6, 64, 64);
        put("allay", 5, 5, 5, 5, 32, 32);
        put("phantom", 5, 5, 7, 3, 64, 64);
        // otros
        put("spider", 40, 12, 8, 8, 64, 32);
        put("cave_spider", 40, 12, 8, 8, 64, 32);
        put("ghast", 16, 16, 16, 16, 64, 32);
        put("slime", 8, 8, 8, 8, 64, 32);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Identifier textureOf(Entity e) {
        try {
            EntityRenderer renderer = MinecraftClient.getInstance().getEntityRenderDispatcher().getRenderer(e);
            return renderer == null ? null : renderer.getTexture(e);
        } catch (Exception ex) {
            return null;
        }
    }

    /** Dibuja la cara centrada en (cx, cy). @return false si no hay cara para ese mob. */
    public static boolean draw(DrawContext ctx, Entity e, int cx, int cy, int size) {
        String id = Registries.ENTITY_TYPE.getId(e.getType()).getPath();
        Face f = FACES.get(id);
        if (f == null) return false;
        Identifier tex = textureOf(e);
        if (tex == null) return false;

        float k = size / (float) Math.max(f.ow(), f.oh());
        float ox = cx - f.ow() * k / 2f;
        float oy = cy - f.oh() * k / 2f;
        for (Part p : f.parts()) {
            int x0 = (int) Math.floor(ox + p.dx() * k);
            int y0 = (int) Math.floor(oy + p.dy() * k);
            int dw = Math.max(1, (int) Math.ceil(p.w() * k));
            int dh = Math.max(1, (int) Math.ceil(p.h() * k));
            ctx.drawTexture(tex, x0, y0, dw, dh,
                (float) p.u(), (float) p.v(), p.w(), p.h(), f.tw(), f.th());
        }
        return true;
    }
}
