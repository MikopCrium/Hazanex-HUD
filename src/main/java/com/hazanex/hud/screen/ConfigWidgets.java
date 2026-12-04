package com.hazanex.hud.screen;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/** Fabricas de botones/sliders/selectores de color para las pantallas de ajustes. */
public final class ConfigWidgets {
    private ConfigWidgets() {}

    public interface WidgetFactory {
        ClickableWidget make(int x, int y, int w, Screen parent);
    }

    /** Selector de color: la pantalla dibuja una muestra del color a la derecha del boton. */
    public interface ColorFactory extends WidgetFactory {
        int color();
    }

    public static WidgetFactory toggle(String label, BooleanSupplier get, Consumer<Boolean> set) {
        return (x, y, w, parent) -> ButtonWidget.builder(toggleText(label, get.getAsBoolean()), b -> {
            set.accept(!get.getAsBoolean());
            b.setMessage(toggleText(label, get.getAsBoolean()));
        }).dimensions(x, y, w, 20).build();
    }

    private static Text toggleText(String label, boolean on) {
        return Text.literal(label + ": " + (on ? "Sí" : "No"));
    }

    public static WidgetFactory cycle(String label, Supplier<String> value, Runnable next) {
        return (x, y, w, parent) -> ButtonWidget.builder(Text.literal(label + ": " + value.get()), b -> {
            next.run();
            b.setMessage(Text.literal(label + ": " + value.get()));
        }).dimensions(x, y, w, 20).build();
    }

    public static WidgetFactory slider(String label, int min, int max, IntSupplier get, IntConsumer set) {
        return (x, y, w, parent) -> new RangeSlider(x, y, w, 20, label, min, max, get.getAsInt(), set);
    }

    /** Boton que ejecuta una accion (recibe la pantalla que lo contiene). */
    public static WidgetFactory button(String label, Consumer<Screen> action) {
        return (x, y, w, parent) -> ButtonWidget.builder(Text.literal(label), b -> action.accept(parent))
            .dimensions(x, y, w, 20).build();
    }

    /**
     * Boton que abre la paleta de colores.
     * @param shown color que se muestra (RGB)
     * @param defaultValue valor al pulsar "Restablecer" en la paleta
     */
    public static ColorFactory color(String label, String title, IntSupplier shown, int defaultValue,
                                     IntConsumer set) {
        return new ColorFactory() {
            @Override
            public ClickableWidget make(int x, int y, int w, Screen parent) {
                return ButtonWidget.builder(Text.literal(label), b ->
                    MinecraftClient.getInstance().setScreen(
                        new ColorPickerScreen(parent, title, shown.getAsInt(), defaultValue, set))
                ).dimensions(x, y, w, 20).build();
            }

            @Override
            public int color() {
                return shown.getAsInt();
            }
        };
    }

    private static class RangeSlider extends SliderWidget {
        private final String label;
        private final int min;
        private final int max;
        private final IntConsumer set;

        RangeSlider(int x, int y, int w, int h, String label, int min, int max, int current, IntConsumer set) {
            super(x, y, w, h, Text.empty(), (current - min) / (double) (max - min));
            this.label = label;
            this.min = min;
            this.max = max;
            this.set = set;
            this.updateMessage();
        }

        private int current() {
            return this.min + (int) Math.round(this.value * (this.max - this.min));
        }

        @Override
        protected void updateMessage() {
            this.setMessage(Text.literal(this.label + ": " + current() + "%"));
        }

        @Override
        protected void applyValue() {
            this.set.accept(current());
        }
    }
}
