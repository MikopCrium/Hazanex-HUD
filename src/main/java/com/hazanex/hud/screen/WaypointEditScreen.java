package com.hazanex.hud.screen;

import com.hazanex.hud.map.Waypoint;
import com.hazanex.hud.map.WaypointStore;
import com.hazanex.hud.render.Tex;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

/**
 * Menu para crear o editar un punto de ruta (se abre con J o desde el mapa).
 * Su estilo cambia segun el diseno del HUD (Minimalist, Futurist, Vanilla).
 */
public class WaypointEditScreen extends Screen {

    private static final int PW = 270;
    private static final int PH = 206;
    private static final int[] PRESETS = {
        0xFF4A4A, 0xFF8A3D, 0xFFB02E, 0xFFD84A, 0xA6E22E, 0x4DFFB4,
        0x5CE1FF, 0x6C8BFF, 0xA98BFF, 0xFF5CC8, 0xFFFFFF, 0x8C9AB4
    };

    private final Screen parent; // puede ser null (vuelve al juego)
    private final Waypoint wp;
    private final boolean isNew;

    // valores en edicion (se conservan al abrir la paleta o la lista)
    private String nameText;
    private String xText;
    private String yText;
    private String zText;
    private int colorValue;
    private int shapeValue;

    private TextFieldWidget nameField;
    private TextFieldWidget xField;
    private TextFieldWidget yField;
    private TextFieldWidget zField;

    public WaypointEditScreen(Screen parent, Waypoint wp, boolean isNew) {
        super(Text.literal(isNew ? "Nuevo punto de ruta" : "Editar punto de ruta"));
        this.parent = parent;
        this.wp = wp;
        this.isNew = isNew;
        this.nameText = wp.name;
        this.xText = String.valueOf(wp.x);
        this.yText = String.valueOf(wp.y);
        this.zText = String.valueOf(wp.z);
        this.colorValue = wp.rgb();
        this.shapeValue = wp.shape;
    }

    private int px() {
        return this.width / 2 - PW / 2;
    }

    private int py() {
        return this.height / 2 - PH / 2;
    }

    @Override
    protected void init() {
        int px = px();
        int py = py();

        nameField = new TextFieldWidget(this.textRenderer, px + 12, py + 36, 246, 20, Text.literal("Nombre"));
        nameField.setMaxLength(24);
        nameField.setText(nameText);
        nameField.setChangedListener(s -> nameText = s);
        this.addDrawableChild(nameField);

        xField = new TextFieldWidget(this.textRenderer, px + 12, py + 76, 78, 20, Text.literal("X"));
        xField.setText(xText);
        xField.setChangedListener(s -> xText = s);
        this.addDrawableChild(xField);
        yField = new TextFieldWidget(this.textRenderer, px + 96, py + 76, 78, 20, Text.literal("Y"));
        yField.setText(yText);
        yField.setChangedListener(s -> yText = s);
        this.addDrawableChild(yField);
        zField = new TextFieldWidget(this.textRenderer, px + 180, py + 76, 78, 20, Text.literal("Z"));
        zField.setText(zText);
        zField.setChangedListener(s -> zText = s);
        this.addDrawableChild(zField);

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Mi posición"), b -> {
            if (this.client != null && this.client.player != null) {
                xField.setText(String.valueOf(this.client.player.getBlockX()));
                yField.setText(String.valueOf(this.client.player.getBlockY()));
                zField.setText(String.valueOf(this.client.player.getBlockZ()));
            }
        }).dimensions(px + 12, py + 100, 120, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Lista de puntos"), b -> {
            if (this.client != null) this.client.setScreen(new WaypointListScreen(this));
        }).dimensions(px + 138, py + 100, 120, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Más colores..."), b -> {
            if (this.client != null) {
                this.client.setScreen(new ColorPickerScreen(this, "Color del punto", colorValue, 0x5CE1FF,
                    v -> colorValue = v));
            }
        }).dimensions(px + 12, py + 154, 120, 20).build());

        this.addDrawableChild(ButtonWidget.builder(shapeText(), b -> {
            shapeValue = (shapeValue + 1) % Waypoint.SHAPE_CELLS.length;
            b.setMessage(shapeText());
        }).dimensions(px + 138, py + 154, 120, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Guardar"), b -> save())
            .dimensions(px + 12, py + 180, 78, 20).build());
        if (!isNew) {
            this.addDrawableChild(ButtonWidget.builder(Text.literal("Borrar"), b -> delete())
                .dimensions(px + 96, py + 180, 78, 20).build());
        }
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Cancelar"), b -> this.close())
            .dimensions(px + 180, py + 180, 78, 20).build());

        this.setInitialFocus(nameField);
    }

    private Text shapeText() {
        return Text.literal("Forma: " + Waypoint.SHAPE_NAMES[Math.floorMod(shapeValue, Waypoint.SHAPE_NAMES.length)]);
    }

    private void save() {
        String name = nameText.trim();
        wp.name = name.isEmpty() ? "Punto" : name;
        wp.x = parse(xText, wp.x);
        wp.y = parse(yText, wp.y);
        wp.z = parse(zText, wp.z);
        wp.color = colorValue & 0xFFFFFF;
        wp.shape = shapeValue;
        if (isNew && this.client != null) WaypointStore.forWorld(this.client).add(wp);
        WaypointStore.save();
        this.close();
    }

    private void delete() {
        if (this.client != null) WaypointStore.forWorld(this.client).remove(wp);
        WaypointStore.save();
        this.close();
    }

    private static int parse(String s, int fallback) {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    // ------------------------------------------------------------------ dibujo
    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        if (this.client != null && this.client.world == null) {
            super.renderBackground(ctx, mouseX, mouseY, delta);
        } else {
            ctx.fill(0, 0, this.width, this.height, 0x70000000);
        }
        int px = px();
        int py = py();
        Theme.panel(ctx, px, py, PW, PH);
        Theme.title(ctx, this.textRenderer, this.title.getString(), this.width / 2, py + 9);
        String dim = wp.dimension == null ? "" : wp.dimension.replace("minecraft:", "");
        Theme.small(ctx, this.textRenderer, "Dimensión: " + dim, this.width / 2, py + 21, 0.75f, true, true);
        Theme.muted(ctx, this.textRenderer, "Nombre", px + 12, py + 27);
        Theme.muted(ctx, this.textRenderer, "X", px + 12, py + 66);
        Theme.muted(ctx, this.textRenderer, "Y", px + 96, py + 66);
        Theme.muted(ctx, this.textRenderer, "Z", px + 180, py + 66);
        Theme.muted(ctx, this.textRenderer, "Color", px + 12, py + 124);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int px = px();
        int py = py();

        // colores rapidos
        for (int i = 0; i < PRESETS.length; i++) {
            int sx = px + 12 + i * 20;
            int sy = py + 134;
            ctx.fill(sx - 1, sy - 1, sx + 17, sy + 15, 0xFF000000);
            ctx.fill(sx, sy, sx + 16, sy + 14, 0xFF000000 | PRESETS[i]);
            if ((PRESETS[i] & 0xFFFFFF) == (colorValue & 0xFFFFFF)) {
                ctx.drawBorder(sx - 2, sy - 2, 20, 18, 0xFFFFFFFF);
            }
        }
        // color actual + vista previa de la forma
        ctx.fill(px + 50, py + 123, px + 66, py + 135, 0xFF000000);
        ctx.fill(px + 51, py + 124, px + 65, py + 134, 0xFF000000 | (colorValue & 0xFFFFFF));
        Theme.small(ctx, this.textRenderer, String.format("#%06X", colorValue & 0xFFFFFF),
            px + 72, py + 126, 0.9f, false, true);
        Tex.icon(ctx, Waypoint.SHAPE_CELLS[Math.floorMod(shapeValue, Waypoint.SHAPE_CELLS.length)],
            px + 246, py + 126, 16, colorValue & 0xFFFFFF, 1f);

        Theme.overlayButtons(ctx, this.textRenderer, this.children());
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        if (button != 0) return false;
        int px = px();
        int py = py();
        for (int i = 0; i < PRESETS.length; i++) {
            int sx = px + 12 + i * 20;
            int sy = py + 134;
            if (mouseX >= sx && mouseX < sx + 16 && mouseY >= sy && mouseY < sy + 14) {
                colorValue = PRESETS[i];
                return true;
            }
        }
        return false;
    }

    @Override
    public void close() {
        if (this.client != null) this.client.setScreen(this.parent);
    }
}
