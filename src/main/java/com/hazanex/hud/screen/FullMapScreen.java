package com.hazanex.hud.screen;

import com.hazanex.hud.HazanexKeys;
import com.hazanex.hud.config.HazanexConfig;
import com.hazanex.hud.map.MapCache;
import com.hazanex.hud.map.MapEntities;
import com.hazanex.hud.map.MapView;
import com.hazanex.hud.map.Waypoint;
import com.hazanex.hud.map.WaypointStore;
import com.hazanex.hud.render.Gfx;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.Entity;
import net.minecraft.text.Text;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.WorldChunk;

import java.util.ArrayList;
import java.util.List;

/**
 * Mapa grande a pantalla completa (tecla H). Los paneles y botones siguen el estilo del diseno
 * (Minimalist, Futurist o Vanilla). La primera vez que se abre muestra una ventana con los controles.
 */
public class FullMapScreen extends Screen {

    private static final float[] ZOOMS = {0.25f, 0.5f, 1f, 2f, 4f, 8f, 16f};
    private static int zoomIdx = 2;
    private static final MapView VIEW = new MapView("fullmap");

    private static final int BW = 58;
    private static final int BGAP = 3;
    private static final int HELP_W = 320;
    private static final int HELP_H = 190;

    private static final String[][] HELP_ROWS = {
        {"Arrastrar", "mover el mapa"},
        {"Rueda", "acercar / alejar"},
        {"Clic derecho", "crear un punto en ese lugar"},
        {"Clic en un punto", "editar o borrar el punto"},
        {"H", "abrir y cerrar este mapa"},
        {"J", "crear un punto donde estás"},
        {"Capa", "alternar superficie / nivel"},
        {"Chunks oscuros", "fuera de tu distancia de render"},
        {"Línea de color", "límite de tu distancia de render"}
    };

    private double centerX;
    private double centerZ;
    private boolean positioned;
    private long lastStamp = Long.MIN_VALUE;
    private boolean showHelp;

    private int texW;
    private int texH;
    private int step = 1;
    private int texelPx = 1;
    private double ppb = 1.0; // pixeles de GUI por bloque

    private static final class Hit {
        final Waypoint wp;
        final int x;
        final int y;

        Hit(Waypoint wp, int x, int y) {
            this.wp = wp;
            this.x = x;
            this.y = y;
        }
    }

    private final List<Hit> hits = new ArrayList<>();

    public FullMapScreen() {
        super(Text.literal("Mapa"));
        HazanexConfig cfg = HazanexConfig.get();
        if (!cfg.mapTutorialSeen) { // solo la primera vez
            showHelp = true;
            cfg.mapTutorialSeen = true;
            HazanexConfig.save();
        }
    }

    private void rebuild() {
        this.clearChildren();
        this.init();
    }

    @Override
    protected void init() {
        MinecraftClient mc = this.client;
        if (!positioned && mc != null && mc.player != null) {
            centerX = mc.player.getX();
            centerZ = mc.player.getZ();
            positioned = true;
        }

        if (showHelp) {
            int px = this.width / 2 - HELP_W / 2;
            int py = this.height / 2 - HELP_H / 2;
            this.addDrawableChild(ButtonWidget.builder(Text.literal("Entendido"), b -> {
                showHelp = false;
                rebuild();
            }).dimensions(px + HELP_W / 2 - 60, py + HELP_H - 28, 120, 20).build());
            return;
        }

        int x0 = barX0();
        int y = this.height - 24;

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Centrar"), b -> {
            if (this.client != null && this.client.player != null) {
                centerX = this.client.player.getX();
                centerZ = this.client.player.getZ();
            }
        }).dimensions(x0, y, BW, 20).build());

        this.addDrawableChild(ButtonWidget.builder(layerText(), b -> {
            HazanexConfig.Minimap m = HazanexConfig.get().minimap;
            m.layer = HazanexConfig.next(m.layer);
            HazanexConfig.save();
            b.setMessage(layerText());
        }).dimensions(x0 + (BW + BGAP), y, BW, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("+ Punto"), b -> {
            if (this.client != null && this.client.player != null) {
                this.client.setScreen(new WaypointEditScreen(this, newWaypoint(
                    this.client.player.getBlockX(), this.client.player.getBlockY(),
                    this.client.player.getBlockZ()), true));
            }
        }).dimensions(x0 + 2 * (BW + BGAP), y, BW, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Puntos"), b -> {
            if (this.client != null) this.client.setScreen(new WaypointListScreen(this));
        }).dimensions(x0 + 3 * (BW + BGAP), y, BW, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Ajustes"), b -> {
            if (this.client != null) this.client.setScreen(new HazanexConfigScreen(this, 3));
        }).dimensions(x0 + 4 * (BW + BGAP), y, BW, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("?"), b -> {
            showHelp = true;
            rebuild();
        }).dimensions(this.width - 26, this.height - 24, 20, 20).build());
    }

    private int barTotal() {
        return 5 * BW + 4 * BGAP;
    }

    private int barX0() {
        return (this.width - barTotal()) / 2;
    }

    private Text layerText() {
        return Text.literal("Capa: " + HazanexConfig.get().minimap.layer.label);
    }

    private Waypoint newWaypoint(int x, int y, int z) {
        Waypoint wp = new Waypoint();
        wp.x = x;
        wp.y = y;
        wp.z = z;
        int count = WaypointStore.forWorld(this.client).size();
        wp.name = "Punto " + (count + 1);
        wp.color = Waypoint.COLORS[count % Waypoint.COLORS.length];
        wp.dimension = WaypointStore.dimensionKey(this.client);
        return wp;
    }

    // -------------------------------------------------------------- calculos
    private void computeParams() {
        float zoom = ZOOMS[zoomIdx];
        int baseTexel = zoom >= 1f ? Math.round(zoom) : 1;
        step = zoom >= 1f ? 1 : Math.round(1f / zoom);
        double cover = Math.max(this.width / 720.0, this.height / 420.0);
        texelPx = Math.max(baseTexel, (int) Math.ceil(cover));
        texW = (int) Math.ceil(this.width / (double) texelPx) + 2;
        texH = (int) Math.ceil(this.height / (double) texelPx) + 2;
        ppb = texelPx / (double) step;
    }

    private double sxOf(double blockX) {
        return this.width / 2.0 + (blockX - centerX) * ppb;
    }

    private double szOf(double blockZ) {
        return this.height / 2.0 + (blockZ - centerZ) * ppb;
    }

    // ----------------------------------------------------------------- dibujo
    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // el fondo lo pinta render()
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        MinecraftClient mc = this.client;
        TextRenderer tr = this.textRenderer;
        ctx.fill(0, 0, this.width, this.height, 0xFF05080F);
        if (mc == null || mc.world == null || mc.player == null) {
            super.render(ctx, mouseX, mouseY, delta);
            return;
        }

        HazanexConfig cfg = HazanexConfig.get();
        HazanexConfig.Minimap mm = cfg.minimap;
        int accentRgb = mm.borderColor >= 0 ? mm.borderColor : cfg.palette().accent;

        computeParams();

        // ---- terreno ----
        int ox = (int) Math.floor(centerX - texW * step / 2.0);
        int oz = (int) Math.floor(centerZ - texH * step / 2.0);
        if (VIEW.ensureSize(texW, texH)) lastStamp = Long.MIN_VALUE;
        long stamp = MapView.stamp(ox, oz, step, texW, texH, MapCache.version);
        if (stamp != lastStamp) {
            VIEW.compose(ox, oz, step, null, 0, 1);
            lastStamp = stamp;
        }
        int dx0 = (int) Math.round(this.width / 2.0 + (ox - centerX) * ppb);
        int dz0 = (int) Math.round(this.height / 2.0 + (oz - centerZ) * ppb);
        VIEW.setSmooth(mm.smooth && ppb < 4);
        VIEW.draw(ctx, dx0, dz0, texW * texelPx, texH * texelPx);

        // ---- cuadricula de bloques (con mucho zoom) ----
        double bpp = 1.0 / ppb;
        if (ppb >= 6) {
            int b0 = (int) Math.floor(centerX - this.width / 2.0 * bpp);
            int b1 = (int) Math.ceil(centerX + this.width / 2.0 * bpp);
            for (int b = b0; b <= b1; b++) {
                int sx = (int) Math.round(sxOf(b));
                ctx.fill(sx, 0, sx + 1, this.height, 0x18000000);
            }
            int r0 = (int) Math.floor(centerZ - this.height / 2.0 * bpp);
            int r1 = (int) Math.ceil(centerZ + this.height / 2.0 * bpp);
            for (int r = r0; r <= r1; r++) {
                int sz = (int) Math.round(szOf(r));
                ctx.fill(0, sz, this.width, sz + 1, 0x18000000);
            }
        }

        // ---- rejilla de chunks ----
        if (ppb >= 0.5) {
            int c0 = (int) Math.floor((centerX - this.width / 2.0 * bpp) / 16.0);
            int c1 = (int) Math.ceil((centerX + this.width / 2.0 * bpp) / 16.0);
            if (c1 - c0 < 160) {
                for (int c = c0; c <= c1; c++) {
                    int sx = (int) Math.round(sxOf(c * 16.0));
                    ctx.fill(sx, 0, sx + 1, this.height, 0x30FFFFFF);
                }
            }
            int r0 = (int) Math.floor((centerZ - this.height / 2.0 * bpp) / 16.0);
            int r1 = (int) Math.ceil((centerZ + this.height / 2.0 * bpp) / 16.0);
            if (r1 - r0 < 160) {
                for (int r = r0; r <= r1; r++) {
                    int sz = (int) Math.round(szOf(r * 16.0));
                    ctx.fill(0, sz, this.width, sz + 1, 0x30FFFFFF);
                }
            }
        }

        // ---- limite de la distancia de renderizado ----
        ChunkPos pc = mc.player.getChunkPos();
        int rd = mc.options.getClampedViewDistance();
        int bx0 = (int) Math.round(sxOf((pc.x - rd) * 16.0));
        int bx1 = (int) Math.round(sxOf((pc.x + rd + 1) * 16.0));
        int bz0 = (int) Math.round(szOf((pc.z - rd) * 16.0));
        int bz1 = (int) Math.round(szOf((pc.z + rd + 1) * 16.0));
        ctx.drawBorder(bx0, bz0, bx1 - bx0, bz1 - bz0, Gfx.argb(0xB0, accentRgb));

        // ---- puntos de ruta (el nombre solo al pasar el raton) ----
        hits.clear();
        if (mm.showWaypoints) {
            String dim = WaypointStore.dimensionKey(mc);
            for (Waypoint wp : WaypointStore.forWorld(mc)) {
                if (!wp.visible || !wp.dimension.equals(dim)) continue;
                int sx = (int) Math.round(sxOf(wp.x + 0.5));
                int sz = (int) Math.round(szOf(wp.z + 0.5));
                if (sx < -10 || sx > this.width + 10 || sz < -10 || sz > this.height + 10) continue;
                double mdx = mouseX - sx;
                double mdy = mouseY - sz;
                boolean hover = !showHelp && mdx * mdx + mdy * mdy <= 81;
                wp.drawIcon(ctx, sx, sz, hover ? 19 : 16, 1f);
                if (hover) {
                    Gfx.smallText(ctx, tr, wp.name, sx, sz + 9, 0xFFFFFFFF, 0.8f, true);
                    Gfx.smallText(ctx, tr, wp.x + ", " + wp.y + ", " + wp.z, sx, sz + 18, 0xFFB8C4D8, 0.6f, true);
                } else if (mm.waypointNames) {
                    Gfx.smallText(ctx, tr, wp.name, sx, sz + 8, 0xFFFFFFFF, 0.6f, true);
                }
                hits.add(new Hit(wp, sx, sz));
            }
        }

        // ---- mobs y jugadores ----
        boolean faces = mm.entityDisplay == HazanexConfig.EntityDisplay.HEADS;
        int dot = ppb >= 4 ? 5 : 3;
        int facePx = ppb >= 8 ? 16 : (ppb >= 4 ? 12 : 8);
        boolean layerOn = MapCache.isLayerActive();
        double py = mc.player.getY();
        for (Entity e : mc.world.getEntities()) {
            if (e == mc.player) continue;
            MapEntities.Kind kind = MapEntities.classify(e);
            if (kind == null || !MapEntities.allowed(kind, mm)) continue;
            if (kind != MapEntities.Kind.PLAYER && layerOn && Math.abs(e.getY() - py) > 12) continue;
            int sx = (int) Math.round(sxOf(e.getX()));
            int sz = (int) Math.round(szOf(e.getZ()));
            if (sx < -8 || sx > this.width + 8 || sz < -8 || sz > this.height + 8) continue;
            MapEntities.draw(ctx, e, kind, mm, sx, sz, faces, dot, facePx);
            if (kind == MapEntities.Kind.PLAYER) {
                Gfx.smallText(ctx, tr, e.getName().getString(), sx, sz + facePx / 2 + 3,
                    0xFFFFFFFF, 0.7f, true);
            }
        }

        // ---- el propio jugador ----
        int psx = (int) Math.round(sxOf(mc.player.getX()));
        int psz = (int) Math.round(szOf(mc.player.getZ()));
        MapEntities.drawSelf(ctx, psx, psz, mc.player.getYaw(), mm.selfColor, 1.25f);

        // ---- paneles con el estilo del diseno ----
        String layerStr = MapCache.isLayerActive() ? "nivel Y=" + MapCache.layerKey() : "superficie";
        Theme.panel(ctx, 6, 6, 206, 32);
        Theme.text(ctx, tr, "Hazanex Map  -  Capa: " + layerStr, 13, 11);
        Theme.muted(ctx, tr, "Chunks: " + MapCache.size() + "   Zoom: " + ZOOMS[zoomIdx] + "x", 13, 23);

        String[] names = {"Jugador", "Hostil", "Neutral", "Pasivo"};
        MapEntities.Kind[] kinds = {MapEntities.Kind.PLAYER, MapEntities.Kind.HOSTILE,
            MapEntities.Kind.NEUTRAL, MapEntities.Kind.PASSIVE};
        Theme.panel(ctx, this.width - 82, 6, 76, 4 * 11 + 10);
        for (int i = 0; i < names.length; i++) {
            int ly = 11 + i * 11;
            ctx.fill(this.width - 76, ly + 1, this.width - 70, ly + 7, MapEntities.dotColor(kinds[i], mm));
            Theme.text(ctx, tr, names[i], this.width - 66, ly);
        }

        int mbx = (int) Math.floor(centerX + (mouseX - this.width / 2.0) / ppb);
        int mbz = (int) Math.floor(centerZ + (mouseY - this.height / 2.0) / ppb);
        Theme.panel(ctx, 6, this.height - 24, 124, 18);
        Theme.text(ctx, tr, "X " + mbx + "   Z " + mbz, 12, this.height - 19);

        if (!showHelp) {
            Theme.panel(ctx, barX0() - 6, this.height - 28, barTotal() + 12, 26);
            Gfx.smallText(ctx, tr, "Arrastra: mover  |  Rueda: zoom  |  Clic der.: nuevo punto  |  H: cerrar  |  J: punto aquí",
                this.width / 2, this.height - 40, 0xFFB8C4D8, 0.75f, true);
        }

        // ---- ventana de controles (solo la primera vez) ----
        if (showHelp) {
            ctx.fill(0, 0, this.width, this.height, 0xB0000000);
            int px = this.width / 2 - HELP_W / 2;
            int pyy = this.height / 2 - HELP_H / 2;
            Theme.panel(ctx, px, pyy, HELP_W, HELP_H);
            Theme.title(ctx, tr, "Mapa grande - Controles", this.width / 2, pyy + 10);
            for (int i = 0; i < HELP_ROWS.length; i++) {
                int ty = pyy + 28 + i * 13;
                Theme.key(ctx, tr, HELP_ROWS[i][0], px + 14, ty);
                Theme.text(ctx, tr, HELP_ROWS[i][1], px + 112, ty);
            }
            Theme.small(ctx, tr, "Esta ventana solo aparece la primera vez. Pulsa ? para verla otra vez.",
                this.width / 2, pyy + HELP_H - 44, 0.8f, true, true);
        }

        super.render(ctx, mouseX, mouseY, delta); // botones
        Theme.overlayButtons(ctx, tr, this.children());
    }

    // ------------------------------------------------------------------ input
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        if (showHelp) return true;
        MinecraftClient mc = this.client;
        if (mc == null || mc.world == null || mc.player == null) return false;
        computeParams();

        if (button == 0) {
            for (Hit h : hits) {
                double dx = mouseX - h.x;
                double dy = mouseY - h.y;
                if (dx * dx + dy * dy <= 49) {
                    mc.setScreen(new WaypointEditScreen(this, h.wp, false));
                    return true;
                }
            }
        } else if (button == 1) {
            int bx = (int) Math.floor(centerX + (mouseX - this.width / 2.0) / ppb);
            int bz = (int) Math.floor(centerZ + (mouseY - this.height / 2.0) / ppb);
            int by = mc.player.getBlockY();
            WorldChunk c = mc.world.getChunkManager().getWorldChunk(bx >> 4, bz >> 4);
            if (c != null) {
                by = c.sampleHeightmap(Heightmap.Type.MOTION_BLOCKING, bx & 15, bz & 15);
            }
            mc.setScreen(new WaypointEditScreen(this, newWaypoint(bx, by, bz), true));
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY)) return true;
        if (showHelp) return true;
        if (button == 0) {
            computeParams();
            centerX -= deltaX / ppb;
            centerZ -= deltaY / ppb;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (showHelp) return true;
        if (verticalAmount > 0) zoomIdx = Math.min(zoomIdx + 1, ZOOMS.length - 1);
        else if (verticalAmount < 0) zoomIdx = Math.max(zoomIdx - 1, 0);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (HazanexKeys.openMap != null && HazanexKeys.openMap.matchesKey(keyCode, scanCode)) {
            this.close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean shouldPause() {
        return false; // el juego sigue en marcha: el mapa se actualiza en tiempo real
    }
}
