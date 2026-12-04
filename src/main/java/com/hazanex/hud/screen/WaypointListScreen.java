package com.hazanex.hud.screen;

import com.hazanex.hud.map.Waypoint;
import com.hazanex.hud.map.WaypointStore;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** Lista para gestionar los puntos de ruta (estilo segun el diseno del HUD). */
public class WaypointListScreen extends Screen {

    private static final int ROWS = 6;
    private static final int ROW_H = 24;

    private final Screen parent;
    private int page = 0;
    private boolean allDims = false;
    private final List<Waypoint> shown = new ArrayList<>();

    public WaypointListScreen(Screen parent) {
        super(Text.literal("Puntos de ruta"));
        this.parent = parent;
    }

    private void rebuild() {
        this.clearChildren();
        this.init();
    }

    @Override
    protected void init() {
        MinecraftClient mc = this.client;
        int x0 = this.width / 2 - 160;
        shown.clear();

        double px = 0;
        double pz = 0;
        String dim = "";
        if (mc != null && mc.world != null && mc.player != null) {
            px = mc.player.getX();
            pz = mc.player.getZ();
            dim = WaypointStore.dimensionKey(mc);
            for (Waypoint wp : WaypointStore.forWorld(mc)) {
                if (allDims || wp.dimension.equals(dim)) shown.add(wp);
            }
        }
        final double fpx = px;
        final double fpz = pz;
        final String fdim = dim;
        shown.sort((a, b) -> Double.compare(dist(a, fpx, fpz, fdim), dist(b, fpx, fpz, fdim)));

        // ---- botones superiores ----
        this.addDrawableChild(ButtonWidget.builder(Text.literal("+ Nuevo"), b -> {
            if (this.client != null && this.client.player != null) {
                Waypoint wp = new Waypoint();
                wp.x = this.client.player.getBlockX();
                wp.y = this.client.player.getBlockY();
                wp.z = this.client.player.getBlockZ();
                int count = WaypointStore.forWorld(this.client).size();
                wp.name = "Punto " + (count + 1);
                wp.color = Waypoint.COLORS[count % Waypoint.COLORS.length];
                wp.dimension = WaypointStore.dimensionKey(this.client);
                this.client.setScreen(new WaypointEditScreen(this, wp, true));
            }
        }).dimensions(x0, 28, 100, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("Dimensiones: " + (allDims ? "Todas" : "Actual")), b -> {
                allDims = !allDims;
                page = 0;
                rebuild();
            }).dimensions(x0 + 106, 28, 214, 20).build());

        // ---- filas ----
        int pages = Math.max(1, (shown.size() + ROWS - 1) / ROWS);
        page = Math.min(page, pages - 1);
        int from = page * ROWS;
        int to = Math.min(shown.size(), from + ROWS);
        for (int i = from; i < to; i++) {
            final Waypoint wp = shown.get(i);
            int y = 54 + (i - from) * ROW_H;
            this.addDrawableChild(ButtonWidget.builder(visText(wp), b -> {
                wp.visible = !wp.visible;
                WaypointStore.save();
                b.setMessage(visText(wp));
            }).dimensions(x0 + 168, y, 46, 20).build());
            this.addDrawableChild(ButtonWidget.builder(Text.literal("Editar"), b -> {
                if (this.client != null) this.client.setScreen(new WaypointEditScreen(this, wp, false));
            }).dimensions(x0 + 216, y, 46, 20).build());
            this.addDrawableChild(ButtonWidget.builder(Text.literal("Borrar"), b -> {
                if (this.client != null) WaypointStore.forWorld(this.client).remove(wp);
                WaypointStore.save();
                rebuild();
            }).dimensions(x0 + 264, y, 56, 20).build());
        }

        // ---- fila inferior ----
        int by = this.height - 28;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("<"), b -> {
            page = Math.max(0, page - 1);
            rebuild();
        }).dimensions(x0, by, 40, 20).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal(">"), b -> {
            page = Math.min(pages - 1, page + 1);
            rebuild();
        }).dimensions(x0 + 44, by, 40, 20).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Hecho"), b -> this.close())
            .dimensions(x0 + 160, by, 160, 20).build());
    }

    private static Text visText(Waypoint wp) {
        return Text.literal(wp.visible ? "Visible" : "Oculto");
    }

    private static double dist(Waypoint wp, double px, double pz, String dim) {
        if (!wp.dimension.equals(dim)) return 1.0e9;
        double dx = wp.x + 0.5 - px;
        double dz = wp.z + 0.5 - pz;
        return Math.sqrt(dx * dx + dz * dz);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        if (this.client != null && this.client.world == null) {
            super.renderBackground(ctx, mouseX, mouseY, delta);
        } else {
            ctx.fill(0, 0, this.width, this.height, 0x70000000);
        }
        Theme.panel(ctx, this.width / 2 - 168, 4, 336, this.height - 8);
        Theme.title(ctx, this.textRenderer, "Puntos de ruta", this.width / 2, 12);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);

        MinecraftClient mc = this.client;
        int x0 = this.width / 2 - 160;
        int pages = Math.max(1, (shown.size() + ROWS - 1) / ROWS);
        int from = page * ROWS;
        int to = Math.min(shown.size(), from + ROWS);

        if (shown.isEmpty()) {
            Theme.small(ctx, this.textRenderer, "No hay puntos. Usa \"+ Nuevo\", la tecla J o clic derecho en el mapa.",
                this.width / 2, 100, 0.9f, true, true);
        }

        String dim = mc != null && mc.world != null ? WaypointStore.dimensionKey(mc) : "";
        for (int i = from; i < to; i++) {
            Waypoint wp = shown.get(i);
            int y = 54 + (i - from) * ROW_H;
            wp.drawIcon(ctx, x0 + 8, y + 10, 18, 1f);
            String name = this.textRenderer.trimToWidth(wp.name, 140);
            if (wp.visible) {
                Theme.text(ctx, this.textRenderer, name, x0 + 20, y + 1);
            } else {
                Theme.muted(ctx, this.textRenderer, name, x0 + 20, y + 1);
            }
            String info = wp.x + ", " + wp.y + ", " + wp.z;
            if (mc != null && mc.player != null && wp.dimension.equals(dim)) {
                double dx = wp.x + 0.5 - mc.player.getX();
                double dz = wp.z + 0.5 - mc.player.getZ();
                info += "   (" + Math.round(Math.sqrt(dx * dx + dz * dz)) + " m)";
            } else {
                info += "   [" + wp.dimension.replace("minecraft:", "") + "]";
            }
            Theme.small(ctx, this.textRenderer, info, x0 + 20, y + 12, 0.7f, false, true);
        }
        Theme.muted(ctx, this.textRenderer, (page + 1) + "/" + pages, x0 + 92, this.height - 22);

        Theme.overlayButtons(ctx, this.textRenderer, this.children());
    }

    @Override
    public void close() {
        if (this.client != null) this.client.setScreen(this.parent);
    }
}
