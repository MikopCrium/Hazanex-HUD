package com.hazanex.hud.screen;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.function.IntConsumer;

/** Paleta de colores amplia (128 colores) + codigo hexadecimal. */
public class ColorPickerScreen extends Screen {

    private static final int COLS = 16;
    private static final int ROWS = 8;
    private static final int CW = 14;
    private static final int CH = 12;
    private static final float[] SAT = {0.25f, 0.5f, 0.8f, 1f, 1f, 1f, 0.8f, 0.6f};
    private static final float[] VAL = {1f, 1f, 1f, 1f, 0.8f, 0.6f, 0.4f, 0.25f};

    private final Screen parent;
    private final String heading;
    private final int defaultValue;
    private final IntConsumer onPick;
    private final int[] palette = new int[COLS * ROWS];
    private int color;
    private int gx;
    private int gy;
    private TextFieldWidget hex;

    public ColorPickerScreen(Screen parent, String title, int initial, int defaultValue, IntConsumer onPick) {
        super(Text.literal(title));
        this.parent = parent;
        this.heading = title;
        this.defaultValue = defaultValue;
        this.onPick = onPick;
        this.color = initial & 0xFFFFFF;
        buildPalette();
    }

    private void buildPalette() {
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS - 1; col++) {
                palette[row * COLS + col] = hsv(col * 24f, SAT[row], VAL[row]);
            }
            float g = 1f - row / (float) (ROWS - 1);
            int gv = Math.round(g * 255f);
            palette[row * COLS + (COLS - 1)] = (gv << 16) | (gv << 8) | gv;
        }
    }

    private static int hsv(float h, float s, float v) {
        float c = v * s;
        float hp = (h % 360f) / 60f;
        float x = c * (1f - Math.abs(hp % 2f - 1f));
        float r = 0f;
        float g = 0f;
        float b = 0f;
        if (hp < 1f) { r = c; g = x; }
        else if (hp < 2f) { r = x; g = c; }
        else if (hp < 3f) { g = c; b = x; }
        else if (hp < 4f) { g = x; b = c; }
        else if (hp < 5f) { r = x; b = c; }
        else { r = c; b = x; }
        float m = v - c;
        return (Math.round((r + m) * 255f) << 16) | (Math.round((g + m) * 255f) << 8) | Math.round((b + m) * 255f);
    }

    @Override
    protected void init() {
        gx = this.width / 2 - COLS * CW / 2;
        gy = 30;
        int y2 = gy + ROWS * CH + 10;

        hex = new TextFieldWidget(this.textRenderer, gx, y2, 76, 20, Text.literal("Hex"));
        hex.setMaxLength(7);
        hex.setText(String.format("#%06X", color));
        hex.setChangedListener(this::onHexChanged);
        this.addDrawableChild(hex);

        int y3 = y2 + 26;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Aceptar"), b -> {
            onPick.accept(color);
            this.close();
        }).dimensions(gx, y3, 72, 20).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Restablecer"), b -> {
            onPick.accept(defaultValue);
            this.close();
        }).dimensions(gx + 76, y3, 72, 20).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Cancelar"), b -> this.close())
            .dimensions(gx + 152, y3, 72, 20).build());
    }

    private void onHexChanged(String s) {
        String t = s.trim();
        if (t.startsWith("#")) t = t.substring(1);
        if (t.length() != 6) return;
        try {
            color = Integer.parseInt(t, 16) & 0xFFFFFF;
        } catch (NumberFormatException ignored) {
            // texto incompleto: se ignora
        }
    }

    private void pick(int c) {
        color = c & 0xFFFFFF;
        hex.setText(String.format("#%06X", color));
    }

    private boolean pickAt(double mx, double my) {
        int col = (int) Math.floor((mx - gx) / CW);
        int row = (int) Math.floor((my - gy) / CH);
        if (col < 0 || col >= COLS || row < 0 || row >= ROWS) return false;
        pick(palette[row * COLS + col]);
        return true;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        if (this.client != null && this.client.world == null) {
            super.renderBackground(ctx, mouseX, mouseY, delta);
        }
        ctx.fill(this.width / 2 - 130, 4, this.width / 2 + 130, this.height - 4, 0xD0000000);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal(heading), this.width / 2, 12, 0xFFFFFFFF);

        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                int c = palette[row * COLS + col];
                int x = gx + col * CW;
                int y = gy + row * CH;
                ctx.fill(x, y, x + CW - 1, y + CH - 1, 0xFF000000 | c);
                if (c == color) ctx.drawBorder(x - 1, y - 1, CW + 1, CH + 1, 0xFFFFFFFF);
            }
        }

        int y2 = gy + ROWS * CH + 10;
        ctx.fill(gx + 80, y2, gx + 104, y2 + 20, 0xFF000000);
        ctx.fill(gx + 81, y2 + 1, gx + 103, y2 + 19, 0xFF000000 | color);
        ctx.drawText(this.textRenderer, "Color actual", gx + 110, y2 + 6, 0xFFB8C4D8, true);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        return button == 0 && pickAt(mouseX, mouseY);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY)) return true;
        return button == 0 && pickAt(mouseX, mouseY);
    }

    @Override
    public void close() {
        if (this.client != null) this.client.setScreen(this.parent);
    }
}
