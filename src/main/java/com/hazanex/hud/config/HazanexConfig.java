package com.hazanex.hud.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Ajustes del mod. Se guardan en config/hazanex-hud.json */
public class HazanexConfig {

    public enum Design {
        MINIMALIST("Minimalist"),
        FUTURIST("Futurist"),
        ADVENTURE("Adventure"),
        VANILLA("Vanilla");

        public final String label;
        Design(String label) { this.label = label; }
    }

    public enum Corner {
        TOP_LEFT("Arriba-izq."),
        TOP_RIGHT("Arriba-der."),
        BOTTOM_LEFT("Abajo-izq."),
        BOTTOM_RIGHT("Abajo-der.");

        public final String label;
        Corner(String label) { this.label = label; }
    }

    public enum OxygenPosition {
        SCREEN_RIGHT("Pantalla der."),
        NEXT_TO_BARS("Junto a barras");

        public final String label;
        OxygenPosition(String label) { this.label = label; }
    }

    public enum MapShape {
        AUTO("Auto"),
        SQUARE("Cuadrado"),
        ROUND("Redondo"),
        OCTAGON("Octágono");

        public final String label;
        MapShape(String label) { this.label = label; }
    }

    public enum TerrainDetail {
        DETAILED("Detallado"),
        MINIMAL("Minimalista");

        public final String label;
        TerrainDetail(String label) { this.label = label; }
    }

    public enum LayerMode {
        AUTO("Auto"),
        SURFACE("Superficie"),
        LAYER("Nivel");

        public final String label;
        LayerMode(String label) { this.label = label; }
    }

    public enum EntityDisplay {
        DOTS("Puntos"),
        HEADS("Caras");

        public final String label;
        EntityDisplay(String label) { this.label = label; }
    }

    /** Colores (RGB) de un diseno. */
    public static class Palette {
        public int accent = 0x5CE1FF;
        public int health = 0xFF3B5C;
        public int food = 0xFFB02E;
        public int saturation = 0xFFE9A8;
        public int xp = 0x4DFFB4;
        public int armor = 0x8FD3FF;
        public int air = 0x4FC3FF;
        public int absorption = 0xFFD84A;
        public int panel = 0x080C16;
    }

    /** Colores por defecto de cada diseno. */
    public static Palette defaultPalette(Design d) {
        Palette p = new Palette();
        if (d == Design.FUTURIST) {
            p.panel = 0x03060D;
        } else if (d == Design.ADVENTURE) {
            p.accent = 0xFFFFFF;   // el plateado natural del marco
            p.health = 0xFFFFFF;   // las cabezas con sus colores reales
            p.food = 0xFFB02E;
            p.saturation = 0xFFE9A8;
            p.xp = 0xBFE2FF;       // "alma" azul palido
            p.armor = 0xC8D2E6;
            p.air = 0x9ED8FF;
            p.absorption = 0xFFD84A;
            p.panel = 0x0A0F1A;
        }
        return p;
    }

    /** Opciones del diseno Minimalist */
    public static class Minimalist {
        public Corner corner = Corner.TOP_LEFT;
        public int scalePercent = 100;
        public boolean showFace = true;
        public boolean showArmor = true;
        public boolean showSaturation = true;
        public int squareSize = 6;
        public int panelOpacity = 65;
        public Palette colors = defaultPalette(Design.MINIMALIST);
    }

    /** Opciones del diseno Futurist */
    public static class Futurist {
        public int scalePercent = 100;
        public boolean visorFrame = true;
        public int visorOpacity = 55;
        public int hudOpacity = 85;
        public int barWidth = 120;
        public int segments = 20;
        public boolean showNumbers = true;
        public boolean showArmor = true;
        public boolean showSaturation = true;
        public boolean customHotbar = true;
        public boolean crosshairBrackets = true;
        /** Movimiento ligero del HUD al caminar y girar la cabeza. */
        public boolean hudMotion = true;
        public int motionPercent = 100;
        public OxygenPosition oxygen = OxygenPosition.SCREEN_RIGHT;
        public Palette colors = defaultPalette(Design.FUTURIST);
    }

    /** Opciones del diseno Adventure (inspirado en Hollow Knight) */
    public static class Adventure {
        public int scalePercent = 100;
        public boolean animations = true;
        public boolean customHotbar = true;
        public boolean showFood = true;
        public boolean showSaturation = true;
        public boolean showArmor = true;
        public boolean showLevel = true;
        public Palette colors = defaultPalette(Design.ADVENTURE);
    }

    /** Opciones GLOBALES del minimapa (iguales en todos los disenos) */
    public static class Minimap {
        public boolean enabled = true;
        public Corner corner = Corner.TOP_RIGHT;
        public int sizePx = 96;
        public int viewBlocks = 64;
        public MapShape shape = MapShape.AUTO;
        public TerrainDetail terrain = TerrainDetail.DETAILED;
        public LayerMode layer = LayerMode.AUTO;
        /** Cada cuantos bloques de altura se actualiza la capa del mapa (1 = tiempo real). */
        public int layerStep = 8;
        public EntityDisplay entityDisplay = EntityDisplay.DOTS;
        public int mapOpacity = 100;
        /** Imagen del mapa suavizada (sin pixeles marcados). */
        public boolean smooth = true;
        public boolean showNorth = true;
        public boolean showPlayers = true;
        public boolean showHostile = true;
        public boolean showNeutral = true;
        public boolean showPassive = true;
        public boolean showWaypoints = true;
        public boolean waypointNames = false;
        public boolean worldWaypoints = true;
        public boolean showCoords = true;
        public int playerColor = 0xFFFFFF;
        public int hostileColor = 0xFF4A4A;
        public int neutralColor = 0xFFD84A;
        public int passiveColor = 0x5BE36B;
        /** Color de TU marcador (punto redondo con flecha). */
        public int selfColor = 0x5CE1FF;
        /** -1 = usar el color de acento del diseno */
        public int borderColor = -1;
    }

    /** Barra de vida del mob al que apuntas. */
    public static class TargetBar {
        public boolean enabled = true;
        public boolean showName = true;
        public boolean showNumbers = true;
        public boolean showArmor = true;
        public boolean showPlayers = true;
        public int rangeBlocks = 32;
        public int scalePercent = 100;
    }

    public Design design = Design.FUTURIST;
    public Minimalist minimalist = new Minimalist();
    public Futurist futurist = new Futurist();
    public Adventure adventure = new Adventure();
    public Minimap minimap = new Minimap();
    public TargetBar target = new TargetBar();
    /** El tutorial del mapa grande solo se muestra la primera vez. */
    public boolean mapTutorialSeen = false;

    /** Paleta del diseno activo (Vanilla usa la de Minimalist). */
    public Palette palette() {
        switch (design) {
            case FUTURIST:
                return futurist.colors;
            case ADVENTURE:
                return adventure.colors;
            default:
                return minimalist.colors;
        }
    }

    // ------------------------------------------------------------ estatico
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static HazanexConfig instance = new HazanexConfig();

    public static HazanexConfig get() {
        return instance;
    }

    public static <T extends Enum<T>> T next(T value) {
        T[] all = value.getDeclaringClass().getEnumConstants();
        return all[(value.ordinal() + 1) % all.length];
    }

    public static int nextIn(int[] steps, int current) {
        for (int s : steps) {
            if (s > current) return s;
        }
        return steps[0];
    }

    public static int nextScale(int current) {
        return nextIn(new int[]{75, 100, 125, 150}, current);
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("hazanex-hud.json");
    }

    public static void load() {
        Path p = file();
        if (Files.exists(p)) {
            try {
                HazanexConfig loaded = GSON.fromJson(Files.readString(p), HazanexConfig.class);
                if (loaded != null) instance = loaded;
            } catch (Exception e) {
                System.err.println("[Hazanex HUD] No se pudo leer la configuracion, se usan los valores por defecto: " + e);
            }
        }
        instance.sanitize();
        save();
    }

    public static void save() {
        try {
            Files.writeString(file(), GSON.toJson(instance));
        } catch (IOException e) {
            System.err.println("[Hazanex HUD] No se pudo guardar la configuracion: " + e);
        }
    }

    /** Restablece los ajustes del diseno activo (conserva sus colores). */
    public void resetCurrentDesign() {
        if (design == Design.FUTURIST) {
            Palette keep = futurist.colors;
            futurist = new Futurist();
            futurist.colors = keep;
        } else if (design == Design.MINIMALIST) {
            Palette keep = minimalist.colors;
            minimalist = new Minimalist();
            minimalist.colors = keep;
        } else if (design == Design.ADVENTURE) {
            Palette keep = adventure.colors;
            adventure = new Adventure();
            adventure.colors = keep;
        }
    }

    /** Restablece las paletas de los disenos y los colores de los marcadores del mapa. */
    public void resetColors() {
        minimalist.colors = defaultPalette(Design.MINIMALIST);
        futurist.colors = defaultPalette(Design.FUTURIST);
        adventure.colors = defaultPalette(Design.ADVENTURE);
        Minimap d = new Minimap();
        minimap.playerColor = d.playerColor;
        minimap.hostileColor = d.hostileColor;
        minimap.neutralColor = d.neutralColor;
        minimap.passiveColor = d.passiveColor;
        minimap.selfColor = d.selfColor;
        minimap.borderColor = d.borderColor;
    }

    public void resetMinimap() {
        minimap = new Minimap();
    }

    public void resetTarget() {
        target = new TargetBar();
    }

    private void sanitize() {
        if (design == null) design = Design.FUTURIST;
        if (minimalist == null) minimalist = new Minimalist();
        if (futurist == null) futurist = new Futurist();
        if (adventure == null) adventure = new Adventure();
        if (minimap == null) minimap = new Minimap();
        if (target == null) target = new TargetBar();

        if (minimalist.colors == null) minimalist.colors = defaultPalette(Design.MINIMALIST);
        if (futurist.colors == null) futurist.colors = defaultPalette(Design.FUTURIST);
        if (adventure.colors == null) adventure.colors = defaultPalette(Design.ADVENTURE);
        if (minimalist.corner == null) minimalist.corner = Corner.TOP_LEFT;
        minimalist.scalePercent = clamp(minimalist.scalePercent, 50, 200);
        minimalist.panelOpacity = clamp(minimalist.panelOpacity, 0, 100);
        minimalist.squareSize = clamp(minimalist.squareSize, 4, 12);

        if (futurist.oxygen == null) futurist.oxygen = OxygenPosition.SCREEN_RIGHT;
        futurist.scalePercent = clamp(futurist.scalePercent, 50, 200);
        futurist.visorOpacity = clamp(futurist.visorOpacity, 0, 100);
        futurist.hudOpacity = clamp(futurist.hudOpacity, 20, 100);
        futurist.barWidth = clamp(futurist.barWidth, 60, 260);
        futurist.segments = clamp(futurist.segments, 5, 60);
        futurist.motionPercent = clamp(futurist.motionPercent, 20, 200);

        adventure.scalePercent = clamp(adventure.scalePercent, 50, 200);

        if (minimap.corner == null) minimap.corner = Corner.TOP_RIGHT;
        if (minimap.shape == null) minimap.shape = MapShape.AUTO;
        if (minimap.terrain == null) minimap.terrain = TerrainDetail.DETAILED;
        if (minimap.layer == null) minimap.layer = LayerMode.AUTO;
        if (minimap.entityDisplay == null) minimap.entityDisplay = EntityDisplay.DOTS;
        minimap.sizePx = clamp(minimap.sizePx, 48, 192);
        minimap.layerStep = clamp(minimap.layerStep, 1, 32);
        minimap.viewBlocks = clamp(minimap.viewBlocks, 16, 256);
        minimap.mapOpacity = clamp(minimap.mapOpacity, 20, 100);

        target.rangeBlocks = clamp(target.rangeBlocks, 8, 96);
        target.scalePercent = clamp(target.scalePercent, 50, 200);
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }
}
