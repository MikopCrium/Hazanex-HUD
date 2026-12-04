package com.hazanex.hud.map;

import com.hazanex.hud.config.HazanexConfig;
import com.hazanex.hud.screen.FullMapScreen;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.MapColor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.color.world.BiomeColors;
import net.minecraft.world.biome.FoliageColors;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.LightType;
import net.minecraft.world.chunk.WorldChunk;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Cache de "tiles" (un chunk = 16x16 colores). Se actualiza cada tick con un presupuesto
 * de chunks por tick, empezando por los mas cercanos al jugador.
 *  - Modo superficie: color del bloque solido mas alto (se ignoran plantas y aire).
 *  - Modo nivel (cuevas, edificios, Nether): color del primer bloque solido bajo la altura del jugador.
 *    La altura de referencia solo cambia cada "paso de capa" bloques (como las secciones de JourneyMap).
 * En modo detallado se usan los colores del bioma (cesped, hojas, agua), relieve con sombras,
 * profundidad del agua (se ve el fondo en aguas poco profundas) y un ligero grano por bloque.
 */
public final class MapCache {
    private MapCache() {}

    public static final int UNKNOWN = 0xFF0A0E16;

    public static final class Tile {
        public final int cx;
        public final int cz;
        public final int[] colors = new int[256];
        public boolean built;
        public boolean stale;
        public boolean detailed;
        public int layerKey = -2;
        public long builtAt;

        Tile(int cx, int cz) {
            this.cx = cx;
            this.cz = cz;
        }
    }

    private static final class Cand {
        final Tile tile;
        final WorldChunk chunk;
        final int d2;

        Cand(Tile tile, WorldChunk chunk, int d2) {
            this.tile = tile;
            this.chunk = chunk;
            this.d2 = d2;
        }
    }

    private static final Map<Long, Tile> TILES = new HashMap<>();
    private static final BlockPos.Mutable POS = new BlockPos.Mutable();
    private static ClientWorld world;
    private static boolean layerActive;
    private static int layerKey = -1;
    private static int layerAnchor = Integer.MIN_VALUE;

    /** Sube cada vez que cambian los datos: sirve para saber cuando recomponer la imagen. */
    public static int version;

    public static Tile get(int chunkX, int chunkZ) {
        return TILES.get(ChunkPos.toLong(chunkX, chunkZ));
    }

    public static int size() {
        return TILES.size();
    }

    public static boolean isLayerActive() {
        return layerActive;
    }

    public static int layerKey() {
        return layerKey;
    }

    // ------------------------------------------------------------------ tick
    public static void tick(MinecraftClient mc) {
        ClientWorld w = mc.world;
        ClientPlayerEntity p = mc.player;
        if (w == null || p == null) {
            if (world != null) {
                TILES.clear();
                world = null;
                version++;
            }
            return;
        }
        if (w != world) {
            TILES.clear();
            world = w;
            layerActive = false;
            layerAnchor = Integer.MIN_VALUE;
            version++;
        }

        HazanexConfig.Minimap cfg = HazanexConfig.get().minimap;
        boolean fullOpen = mc.currentScreen instanceof FullMapScreen;
        if (!cfg.enabled && !fullOpen) return;

        // ---- capa: la altura de referencia solo cambia cada "paso" bloques ----
        boolean wasLayer = layerActive;
        layerActive = decideLayer(w, p, cfg);
        if (layerActive) {
            int py = p.getBlockY();
            int step = Math.max(1, cfg.layerStep);
            if (!wasLayer || layerAnchor == Integer.MIN_VALUE || step == 1
                || Math.abs(py - layerAnchor) >= step) {
                layerAnchor = py;
            }
            layerKey = layerAnchor + 1;
        } else {
            layerAnchor = Integer.MIN_VALUE;
            layerKey = -1;
        }

        boolean detailed = cfg.terrain == HazanexConfig.TerrainDetail.DETAILED;
        long now = w.getTime();

        int rd = Math.max(2, Math.min(mc.options.getClampedViewDistance(), 24));
        int radius = fullOpen ? rd : Math.min(rd, cfg.viewBlocks / 32 + 2);
        final ChunkPos pc = p.getChunkPos();

        List<Cand> cands = new ArrayList<>();
        for (int dz = -radius; dz <= radius; dz++) {
            for (int dx = -radius; dx <= radius; dx++) {
                int cx = pc.x + dx;
                int cz = pc.z + dz;
                long key = ChunkPos.toLong(cx, cz);
                Tile t = TILES.get(key);
                WorldChunk chunk = w.getChunkManager().getWorldChunk(cx, cz);
                if (chunk == null) {
                    if (t != null && !t.stale) {
                        t.stale = true;
                        version++;
                    }
                    continue;
                }
                int dist = Math.max(Math.abs(dx), Math.abs(dz));
                boolean need;
                if (t == null || !t.built || t.stale || t.detailed != detailed) {
                    need = true;
                } else {
                    boolean mismatch = layerActive
                        ? (t.layerKey == -1 || (dist <= 5 && t.layerKey != layerKey))
                        : t.layerKey != -1;
                    long interval = dist <= 2 ? 10 : (dist <= 6 ? 60 : 300);
                    need = mismatch || now - t.builtAt >= interval;
                }
                if (need) {
                    if (t == null) {
                        t = new Tile(cx, cz);
                        TILES.put(key, t);
                    }
                    cands.add(new Cand(t, chunk, dx * dx + dz * dz));
                }
            }
        }

        if (!cands.isEmpty()) {
            cands.sort((a, b) -> Integer.compare(a.d2, b.d2));
            int budget = fullOpen ? 40 : 10;
            for (int i = 0; i < cands.size() && i < budget; i++) {
                Cand c = cands.get(i);
                int lk = layerActive ? layerKey : -1;
                build(w, c.chunk, c.tile, lk, detailed);
                c.tile.built = true;
                c.tile.stale = false;
                c.tile.detailed = detailed;
                c.tile.layerKey = lk;
                c.tile.builtAt = now;
            }
            version++;
        }

        if (TILES.size() > 7000) {
            final int maxD = rd + 8;
            TILES.values().removeIf(t ->
                Math.max(Math.abs(t.cx - pc.x), Math.abs(t.cz - pc.z)) > maxD);
        }
    }

    /**
     * Auto: modo "nivel" solo cuando de verdad estas bajo techo o bajo tierra (poca luz del cielo)
     * o en una dimension con techo (Nether). Al aire libre, aunque estes bajo arboles o en una colina,
     * se ve la topografia normal.
     */
    private static boolean decideLayer(ClientWorld w, ClientPlayerEntity p, HazanexConfig.Minimap cfg) {
        switch (cfg.layer) {
            case SURFACE:
                return false;
            case LAYER:
                return true;
            default:
                break;
        }
        if (w.getDimension().hasCeiling()) return true;
        int sky = w.getLightLevel(LightType.SKY, p.getBlockPos().up());
        // histeresis: entra con luz del cielo <= 2, sale con >= 8
        return layerActive ? sky < 8 : sky <= 2;
    }

    // ----------------------------------------------------------------- build
    private static void build(ClientWorld w, WorldChunk chunk, Tile t, int layerK, boolean detailed) {
        int baseX = t.cx << 4;
        int baseZ = t.cz << 4;
        for (int lz = 0; lz < 16; lz++) {
            for (int lx = 0; lx < 16; lx++) {
                int argb = layerK < 0
                    ? surface(w, chunk, baseX + lx, baseZ + lz, lx, lz, detailed)
                    : layer(w, chunk, baseX + lx, baseZ + lz, layerK, detailed);
                t.colors[(lz << 4) | lx] = argb;
            }
        }
    }

    /** Suelo "visible": bloque con colision o fluido (se ignoran aire y plantas). */
    private static boolean isGround(ClientWorld w, BlockState st, BlockPos pos) {
        if (st.isAir()) return false;
        if (!st.getFluidState().isEmpty()) return true;
        return !st.getCollisionShape(w, pos).isEmpty();
    }

    private static int surface(ClientWorld w, WorldChunk chunk, int x, int z, int lx, int lz, boolean detailed) {
        int bottom = w.getBottomY();
        int raw = chunk.sampleHeightmap(Heightmap.Type.MOTION_BLOCKING, lx, lz);
        // se empieza un bloque por encima del mapa de alturas y se baja hasta el primer suelo
        int h = Math.min(raw + 1, w.getTopY() - 1);

        BlockState st = null;
        MapColor col = MapColor.CLEAR;
        int guard = 0;
        while (h >= bottom && guard++ < 72) {
            POS.set(x, h, z);
            st = chunk.getBlockState(POS);
            if (isGround(w, st, POS)) {
                col = st.getMapColor(w, POS);
                if (col != MapColor.CLEAR) break;
            }
            h--;
        }
        if (st == null || h < bottom || col == MapColor.CLEAR) return UNKNOWN;

        int rgb = col.color;
        float f = 1f;
        if (st.getFluidState().isIn(FluidTags.WATER)) {
            if (detailed) {
                int waterRgb = BiomeColors.getWaterColor(w, POS) & 0xFFFFFF;
                int depth = 0;
                int yy = h;
                while (depth < 24 && yy > bottom) {
                    yy--;
                    POS.set(x, yy, z);
                    if (!chunk.getBlockState(POS).getFluidState().isIn(FluidTags.WATER)) break;
                    depth++;
                }
                POS.set(x, yy, z);
                MapColor fc = chunk.getBlockState(POS).getMapColor(w, POS);
                int floorRgb = fc == MapColor.CLEAR ? waterRgb : fc.color;
                float a = Math.min(0.92f, 0.5f + depth * 0.04f);
                rgb = mix(floorRgb, waterRgb, a);
                f = 1.0f - Math.min(depth, 16) * 0.012f + grain(x, z) * 0.5f;
            }
        } else if (detailed) {
            rgb = tint(w, st, rgb);
            int rawN = neighborTop(w, chunk, x, z - 1, lx, lz - 1, raw);
            int rawW = neighborTop(w, chunk, x - 1, z, lx - 1, lz, raw);
            int d = (raw - rawN) + (raw - rawW);
            d = Math.max(-8, Math.min(8, d));
            f = 1f + d * 0.05f + grain(x, z);
            f = Math.max(0.6f, Math.min(1.35f, f));
        }
        return finish(rgb, f, detailed);
    }

    private static int neighborTop(ClientWorld w, WorldChunk chunk, int x, int z, int lx, int lz, int fallback) {
        if (lx >= 0 && lz >= 0) {
            return chunk.sampleHeightmap(Heightmap.Type.MOTION_BLOCKING, lx, lz);
        }
        WorldChunk c = w.getChunkManager().getWorldChunk(x >> 4, z >> 4);
        if (c == null) return fallback;
        return c.sampleHeightmap(Heightmap.Type.MOTION_BLOCKING, x & 15, z & 15);
    }

    private static int layer(ClientWorld w, WorldChunk chunk, int x, int z, int layerK, boolean detailed) {
        int bottom = w.getBottomY();
        int y = Math.min(layerK, w.getTopY() - 1);
        int minY = Math.max(bottom, y - 48);
        for (; y >= minY; y--) {
            POS.set(x, y, z);
            BlockState st = chunk.getBlockState(POS);
            if (!isGround(w, st, POS)) continue;
            MapColor col = st.getMapColor(w, POS);
            if (col == MapColor.CLEAR) continue;
            int rgb = col.color;
            float f = 1f;
            if (detailed) {
                rgb = tint(w, st, rgb);
                int depth = layerK - y;
                f = depth <= 1 ? 1.18f : Math.max(0.5f, 1f - depth * 0.03f);
                f += grain(x, z);
            }
            return finish(rgb, f, detailed);
        }
        return UNKNOWN;
    }

    /** Color del bioma para cesped y hojas (POS debe estar sobre el bloque). */
    private static int tint(ClientWorld w, BlockState st, int rgb) {
        Block b = st.getBlock();
        int tint = -1;
        if (b == Blocks.GRASS_BLOCK) {
            tint = BiomeColors.getGrassColor(w, POS);
        } else if (b == Blocks.OAK_LEAVES || b == Blocks.JUNGLE_LEAVES || b == Blocks.ACACIA_LEAVES
            || b == Blocks.DARK_OAK_LEAVES || b == Blocks.MANGROVE_LEAVES) {
            tint = BiomeColors.getFoliageColor(w, POS);
        } else if (b == Blocks.SPRUCE_LEAVES) {
            tint = FoliageColors.getSpruceColor();
        } else if (b == Blocks.BIRCH_LEAVES) {
            tint = FoliageColors.getBirchColor();
        }
        if (tint < 0) return rgb;
        tint &= 0xFFFFFF;
        int r = Math.round(((tint >> 16) & 0xFF) * 0.8f);
        int g = Math.round(((tint >> 8) & 0xFF) * 0.8f);
        int bl = Math.round((tint & 0xFF) * 0.8f);
        return (r << 16) | (g << 8) | bl;
    }

    /** Variacion pseudo-aleatoria por bloque (+-3.5%) para simular la textura. */
    private static float grain(int x, int z) {
        int hsh = x * 374761393 + z * 668265263;
        hsh = (hsh ^ (hsh >> 13)) * 1274126177;
        return (((hsh >>> 16) & 0xFF) / 255f - 0.5f) * 0.07f;
    }

    private static int mix(int rgbA, int rgbB, float t) {
        int r = Math.round(((rgbA >> 16) & 0xFF) * (1 - t) + ((rgbB >> 16) & 0xFF) * t);
        int g = Math.round(((rgbA >> 8) & 0xFF) * (1 - t) + ((rgbB >> 8) & 0xFF) * t);
        int b = Math.round((rgbA & 0xFF) * (1 - t) + (rgbB & 0xFF) * t);
        return (r << 16) | (g << 8) | b;
    }

    private static int finish(int rgb, float f, boolean detailed) {
        int r = clamp255(Math.round(((rgb >> 16) & 0xFF) * f));
        int g = clamp255(Math.round(((rgb >> 8) & 0xFF) * f));
        int b = clamp255(Math.round((rgb & 0xFF) * f));
        if (!detailed) {
            // minimalista: paleta reducida, sin relieve
            r = ((r >> 5) << 5) | 0x10;
            g = ((g >> 5) << 5) | 0x10;
            b = ((b >> 5) << 5) | 0x10;
        }
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static int clamp255(int v) {
        return Math.max(0, Math.min(255, v));
    }
}
