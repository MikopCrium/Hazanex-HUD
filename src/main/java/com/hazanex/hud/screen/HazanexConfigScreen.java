package com.hazanex.hud.screen;

import com.hazanex.hud.config.HazanexConfig;
import com.hazanex.hud.render.Gfx;
import com.hazanex.hud.screen.ConfigWidgets.WidgetFactory;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;

import static com.hazanex.hud.screen.ConfigWidgets.button;
import static com.hazanex.hud.screen.ConfigWidgets.color;
import static com.hazanex.hud.screen.ConfigWidgets.cycle;
import static com.hazanex.hud.screen.ConfigWidgets.slider;
import static com.hazanex.hud.screen.ConfigWidgets.toggle;

/** Pantalla de ajustes de Hazanex HUD, con pestanas. */
public class HazanexConfigScreen extends Screen {

    private static final int COL_W = 150;
    private static final int GAP = 6;
    private static final int ROW = 24;
    private static final int PER_PAGE = 10;
    private static final String[] TABS = {"Diseño", "Detalle", "Colores", "Mapa", "Marcas", "Mobs"};
    private static final int[] BAR_WIDTHS = {80, 100, 120, 150, 180, 220};
    private static final int[] SEGMENTS = {10, 20, 30, 40};
    private static final int[] SQUARES = {5, 6, 7, 8, 9};
    private static final int[] SIZES = {64, 80, 96, 112, 128, 160};
    private static final int[] VIEWS = {32, 48, 64, 96, 128, 192};
    private static final int[] RANGES = {16, 24, 32, 48, 64};
    private static final int[] LAYER_STEPS = {1, 4, 8, 16};

    private static int lastTab = 0;

    private final Screen parent;
    private int tab;
    private int page;
    private final List<Swatch> swatches = new ArrayList<>();

    private record Swatch(int x, int y, int w, ConfigWidgets.ColorFactory factory) {}

    public HazanexConfigScreen(Screen parent) {
        this(parent, lastTab);
    }

    public HazanexConfigScreen(Screen parent, int tab) {
        super(Text.literal("Hazanex HUD"));
        this.parent = parent;
        this.tab = Math.max(0, Math.min(TABS.length - 1, tab));
    }

    private void rebuild() {
        this.clearChildren();
        this.init();
    }

    @Override
    protected void init() {
        swatches.clear();
        HazanexConfig cfg = HazanexConfig.get();
        int left = this.width / 2 - COL_W - GAP / 2;
        int right = this.width / 2 + GAP / 2;

        // ---- pestanas ----
        int tw = 50;
        int tg = 2;
        int total = TABS.length * tw + (TABS.length - 1) * tg;
        int tx = (this.width - total) / 2;
        for (int i = 0; i < TABS.length; i++) {
            final int idx = i;
            Text label = i == tab
                ? Text.literal(TABS[i]).formatted(Formatting.GOLD)
                : Text.literal(TABS[i]);
            this.addDrawableChild(ButtonWidget.builder(label, b -> {
                tab = idx;
                lastTab = idx;
                page = 0;
                rebuild();
            }).dimensions(tx + i * (tw + tg), 24, tw, 18).build());
        }

        // ---- opciones de la pestana ----
        List<WidgetFactory> opts = options(cfg);
        int pages = Math.max(1, (opts.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.min(page, pages - 1);
        int from = page * PER_PAGE;
        int to = Math.min(opts.size(), from + PER_PAGE);
        int y0 = 50;
        for (int i = from; i < to; i++) {
            int k = i - from;
            int x = (k % 2 == 0) ? left : right;
            int yy = y0 + (k / 2) * ROW;
            WidgetFactory f = opts.get(i);
            this.addDrawableChild(f.make(x, yy, COL_W, this));
            if (f instanceof ConfigWidgets.ColorFactory cf) {
                swatches.add(new Swatch(x, yy, COL_W, cf));
            }
        }

        // ---- fila inferior ----
        int by = this.height - 28;
        if (pages > 1) {
            int bw = 98;
            this.addDrawableChild(ButtonWidget.builder(Text.literal("Restablecer"), b -> {
                resetTab();
                HazanexConfig.save();
                rebuild();
            }).dimensions(left, by, bw, 20).build());
            this.addDrawableChild(ButtonWidget.builder(Text.literal("Página " + (page + 1) + "/" + pages), b -> {
                page = (page + 1) % pages;
                rebuild();
            }).dimensions(left + bw + GAP, by, bw, 20).build());
            this.addDrawableChild(ButtonWidget.builder(Text.literal("Hecho"), b -> this.close())
                .dimensions(left + 2 * (bw + GAP), by, bw, 20).build());
        } else {
            this.addDrawableChild(ButtonWidget.builder(Text.literal("Restablecer pestaña"), b -> {
                resetTab();
                HazanexConfig.save();
                rebuild();
            }).dimensions(left, by, COL_W, 20).build());
            this.addDrawableChild(ButtonWidget.builder(Text.literal("Hecho"), b -> this.close())
                .dimensions(right, by, COL_W, 20).build());
        }
    }

    private void resetTab() {
        HazanexConfig cfg = HazanexConfig.get();
        switch (tab) {
            case 0, 1 -> cfg.resetCurrentDesign();
            case 2 -> cfg.resetColors();
            case 3, 4 -> cfg.resetMinimap();
            default -> cfg.resetTarget();
        }
    }

    private List<WidgetFactory> options(HazanexConfig cfg) {
        switch (tab) {
            case 0:
                return designTab(cfg);
            case 1:
                return detailTab(cfg);
            case 2:
                return colorTab(cfg);
            case 3:
                return mapTab(cfg.minimap);
            case 4:
                return markersTab(cfg.minimap);
            default:
                return targetTab(cfg.target);
        }
    }

    // ------------------------------------------------------------ Diseno
    private List<WidgetFactory> designTab(HazanexConfig cfg) {
        List<WidgetFactory> l = new ArrayList<>();
        l.add(cycle("Diseño", () -> cfg.design.label, () -> {
            cfg.design = HazanexConfig.next(cfg.design);
            page = 0;
            HazanexConfig.save();
            rebuild();
        }));
        if (cfg.design == HazanexConfig.Design.FUTURIST) {
            HazanexConfig.Futurist f = cfg.futurist;
            l.add(cycle("Tamaño", () -> f.scalePercent + "%", () -> f.scalePercent = HazanexConfig.nextScale(f.scalePercent)));
            l.add(toggle("Marco de casco", () -> f.visorFrame, v -> f.visorFrame = v));
            l.add(slider("Oscuridad casco", 0, 100, () -> f.visorOpacity, v -> f.visorOpacity = v));
            l.add(slider("Opacidad HUD", 20, 100, () -> f.hudOpacity, v -> f.hudOpacity = v));
            l.add(cycle("Oxígeno", () -> f.oxygen.label, () -> f.oxygen = HazanexConfig.next(f.oxygen)));
            l.add(toggle("Movimiento casco", () -> f.hudMotion, v -> f.hudMotion = v));
            l.add(slider("Intensidad mov.", 20, 200, () -> f.motionPercent, v -> f.motionPercent = v));
        } else if (cfg.design == HazanexConfig.Design.ADVENTURE) {
            HazanexConfig.Adventure a = cfg.adventure;
            l.add(cycle("Tamaño", () -> a.scalePercent + "%", () -> a.scalePercent = HazanexConfig.nextScale(a.scalePercent)));
            l.add(toggle("Animaciones", () -> a.animations, v -> a.animations = v));
            l.add(toggle("Hotbar integrada", () -> a.customHotbar, v -> a.customHotbar = v));
        } else if (cfg.design == HazanexConfig.Design.MINIMALIST) {
            HazanexConfig.Minimalist m = cfg.minimalist;
            l.add(cycle("Esquina", () -> m.corner.label, () -> m.corner = HazanexConfig.next(m.corner)));
            l.add(cycle("Tamaño", () -> m.scalePercent + "%", () -> m.scalePercent = HazanexConfig.nextScale(m.scalePercent)));
            l.add(slider("Opacidad panel", 0, 100, () -> m.panelOpacity, v -> m.panelOpacity = v));
        }
        return l;
    }

    private List<WidgetFactory> detailTab(HazanexConfig cfg) {
        List<WidgetFactory> l = new ArrayList<>();
        if (cfg.design == HazanexConfig.Design.FUTURIST) {
            HazanexConfig.Futurist f = cfg.futurist;
            l.add(cycle("Ancho barras", () -> f.barWidth + " px", () -> f.barWidth = HazanexConfig.nextIn(BAR_WIDTHS, f.barWidth)));
            l.add(cycle("Segmentos", () -> String.valueOf(f.segments), () -> f.segments = HazanexConfig.nextIn(SEGMENTS, f.segments)));
            l.add(toggle("Números en barras", () -> f.showNumbers, v -> f.showNumbers = v));
            l.add(toggle("Armadura", () -> f.showArmor, v -> f.showArmor = v));
            l.add(toggle("Saturación", () -> f.showSaturation, v -> f.showSaturation = v));
            l.add(toggle("Hotbar integrada", () -> f.customHotbar, v -> f.customHotbar = v));
            l.add(toggle("Mira de casco", () -> f.crosshairBrackets, v -> f.crosshairBrackets = v));
        } else if (cfg.design == HazanexConfig.Design.ADVENTURE) {
            HazanexConfig.Adventure a = cfg.adventure;
            l.add(toggle("Comida", () -> a.showFood, v -> a.showFood = v));
            l.add(toggle("Saturación", () -> a.showSaturation, v -> a.showSaturation = v));
            l.add(toggle("Armadura", () -> a.showArmor, v -> a.showArmor = v));
            l.add(toggle("Nivel en vasija", () -> a.showLevel, v -> a.showLevel = v));
        } else if (cfg.design == HazanexConfig.Design.MINIMALIST) {
            HazanexConfig.Minimalist m = cfg.minimalist;
            l.add(cycle("Tamaño cuadros", () -> m.squareSize + " px", () -> m.squareSize = HazanexConfig.nextIn(SQUARES, m.squareSize)));
            l.add(toggle("Mostrar cara", () -> m.showFace, v -> m.showFace = v));
            l.add(toggle("Armadura", () -> m.showArmor, v -> m.showArmor = v));
            l.add(toggle("Saturación", () -> m.showSaturation, v -> m.showSaturation = v));
        }
        return l;
    }

    // ------------------------------------------------------------ Colores
    private List<WidgetFactory> colorTab(HazanexConfig cfg) {
        List<WidgetFactory> l = new ArrayList<>();
        HazanexConfig.Palette pal = cfg.palette();
        HazanexConfig.Design base = cfg.design == HazanexConfig.Design.VANILLA
            ? HazanexConfig.Design.MINIMALIST : cfg.design;
        HazanexConfig.Palette d = HazanexConfig.defaultPalette(base);

        l.add(color("Acento / marco", "Color del marco y acento", () -> pal.accent, d.accent, v -> pal.accent = v));
        l.add(color("Vida", "Color de la vida", () -> pal.health, d.health, v -> pal.health = v));
        l.add(color("Comida", "Color de la comida", () -> pal.food, d.food, v -> pal.food = v));
        l.add(color("Saturación", "Color de la saturación", () -> pal.saturation, d.saturation, v -> pal.saturation = v));
        l.add(color("Experiencia", "Color de la experiencia", () -> pal.xp, d.xp, v -> pal.xp = v));
        l.add(color("Armadura", "Color de la armadura", () -> pal.armor, d.armor, v -> pal.armor = v));
        l.add(color("Oxígeno", "Color del oxígeno", () -> pal.air, d.air, v -> pal.air = v));
        l.add(color("Absorción", "Color de la absorción", () -> pal.absorption, d.absorption, v -> pal.absorption = v));
        l.add(color("Fondo", "Color de fondo / casco", () -> pal.panel, d.panel, v -> pal.panel = v));
        l.add(button("Restablecer colores", s -> {
            cfg.resetColors();
            HazanexConfig.save();
            rebuild();
        }));

        // pagina 2: marcadores del mapa
        HazanexConfig.Minimap mm = cfg.minimap;
        l.add(color("Tu marcador", "Color de tu marcador en el mapa", () -> mm.selfColor, 0x5CE1FF, v -> mm.selfColor = v));
        l.add(color("Jugadores", "Color de los jugadores", () -> mm.playerColor, 0xFFFFFF, v -> mm.playerColor = v));
        l.add(color("Hostiles", "Color de mobs hostiles", () -> mm.hostileColor, 0xFF4A4A, v -> mm.hostileColor = v));
        l.add(color("Neutrales", "Color de mobs neutrales", () -> mm.neutralColor, 0xFFD84A, v -> mm.neutralColor = v));
        l.add(color("Pasivos", "Color de mobs pasivos", () -> mm.passiveColor, 0x5BE36B, v -> mm.passiveColor = v));
        l.add(color("Marco del mapa", "Color del marco del mapa", () -> mm.borderColor >= 0 ? mm.borderColor : pal.accent,
            -1, v -> mm.borderColor = v));
        return l;
    }

    // --------------------------------------------------------------- Mapa
    private List<WidgetFactory> mapTab(HazanexConfig.Minimap m) {
        List<WidgetFactory> l = new ArrayList<>();
        l.add(toggle("Minimapa", () -> m.enabled, v -> m.enabled = v));
        l.add(cycle("Esquina", () -> m.corner.label, () -> m.corner = HazanexConfig.next(m.corner)));
        l.add(cycle("Tamaño", () -> m.sizePx + " px", () -> m.sizePx = HazanexConfig.nextIn(SIZES, m.sizePx)));
        l.add(cycle("Alcance", () -> m.viewBlocks + " bloques", () -> m.viewBlocks = HazanexConfig.nextIn(VIEWS, m.viewBlocks)));
        l.add(cycle("Forma", () -> m.shape.label, () -> m.shape = HazanexConfig.next(m.shape)));
        l.add(cycle("Terreno", () -> m.terrain.label, () -> m.terrain = HazanexConfig.next(m.terrain)));
        l.add(cycle("Capa", () -> m.layer.label, () -> m.layer = HazanexConfig.next(m.layer)));
        l.add(cycle("Paso de capa", () -> m.layerStep == 1 ? "Tiempo real" : m.layerStep + " bloques",
            () -> m.layerStep = HazanexConfig.nextIn(LAYER_STEPS, m.layerStep)));
        l.add(cycle("Mobs/jugadores", () -> m.entityDisplay.label, () -> m.entityDisplay = HazanexConfig.next(m.entityDisplay)));
        l.add(slider("Opacidad mapa", 20, 100, () -> m.mapOpacity, v -> m.mapOpacity = v));
        l.add(toggle("Suavizado", () -> m.smooth, v -> m.smooth = v));
        l.add(toggle("Norte (N)", () -> m.showNorth, v -> m.showNorth = v));
        return l;
    }

    private List<WidgetFactory> markersTab(HazanexConfig.Minimap m) {
        List<WidgetFactory> l = new ArrayList<>();
        l.add(toggle("Jugadores", () -> m.showPlayers, v -> m.showPlayers = v));
        l.add(toggle("Hostiles", () -> m.showHostile, v -> m.showHostile = v));
        l.add(toggle("Neutrales", () -> m.showNeutral, v -> m.showNeutral = v));
        l.add(toggle("Pasivos", () -> m.showPassive, v -> m.showPassive = v));
        l.add(toggle("Puntos de ruta", () -> m.showWaypoints, v -> m.showWaypoints = v));
        l.add(toggle("Nombres (minimapa)", () -> m.waypointNames, v -> m.waypointNames = v));
        l.add(toggle("Puntos a distancia", () -> m.worldWaypoints, v -> m.worldWaypoints = v));
        l.add(toggle("Coordenadas", () -> m.showCoords, v -> m.showCoords = v));
        l.add(button("Gestionar puntos", s -> {
            if (this.client != null && this.client.world != null) {
                this.client.setScreen(new WaypointListScreen(s));
            }
        }));
        l.add(button("Abrir mapa (H)", s -> {
            if (this.client != null && this.client.world != null) {
                this.client.setScreen(new FullMapScreen());
            }
        }));
        return l;
    }

    // --------------------------------------------------------------- Mobs
    private List<WidgetFactory> targetTab(HazanexConfig.TargetBar t) {
        List<WidgetFactory> l = new ArrayList<>();
        l.add(toggle("Barra de mob", () -> t.enabled, v -> t.enabled = v));
        l.add(toggle("Nombre", () -> t.showName, v -> t.showName = v));
        l.add(toggle("Números de vida", () -> t.showNumbers, v -> t.showNumbers = v));
        l.add(toggle("Armadura", () -> t.showArmor, v -> t.showArmor = v));
        l.add(toggle("Incluir jugadores", () -> t.showPlayers, v -> t.showPlayers = v));
        l.add(cycle("Alcance", () -> t.rangeBlocks + " bloques", () -> t.rangeBlocks = HazanexConfig.nextIn(RANGES, t.rangeBlocks)));
        l.add(cycle("Tamaño", () -> t.scalePercent + "%", () -> t.scalePercent = HazanexConfig.nextScale(t.scalePercent)));
        return l;
    }

    // ------------------------------------------------------------- dibujo
    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // En partida se deja ver el HUD de fondo para previsualizar los cambios
        if (this.client != null && this.client.world == null) {
            super.renderBackground(ctx, mouseX, mouseY, delta);
        }
        ctx.fill(this.width / 2 - 160, 4, this.width / 2 + 160, this.height - 4, 0xB0000000);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        for (Swatch s : swatches) {
            int sx = s.x() + s.w() - 22;
            int sy = s.y() + 4;
            ctx.fill(sx - 1, sy - 1, sx + 17, sy + 13, 0xFF000000);
            ctx.fill(sx, sy, sx + 16, sy + 12, 0xFF000000 | (s.factory().color() & 0xFFFFFF));
        }
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Hazanex HUD  v1.4.0"),
            this.width / 2, 10, 0xFFFFFFFF);

        HazanexConfig cfg = HazanexConfig.get();
        if (cfg.design == HazanexConfig.Design.VANILLA && (tab == 0 || tab == 1)) {
            Gfx.smallText(ctx, this.textRenderer, "Diseño Vanilla: se mantiene el HUD original de Minecraft.",
                this.width / 2, 90, 0xFFB8C4D8, 0.9f, true);
            Gfx.smallText(ctx, this.textRenderer, "Solo se añaden el minimapa y la barra de vida de mobs.",
                this.width / 2, 102, 0xFFB8C4D8, 0.9f, true);
        }
    }

    @Override
    public void close() {
        if (this.client != null) this.client.setScreen(this.parent);
    }

    @Override
    public void removed() {
        HazanexConfig.save();
    }
}
