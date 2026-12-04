package com.hazanex.hud;

import com.hazanex.hud.config.HazanexConfig;
import com.hazanex.hud.map.MapCache;
import com.hazanex.hud.map.Waypoint;
import com.hazanex.hud.map.WaypointStore;
import com.hazanex.hud.render.HudRenderer;
import com.hazanex.hud.screen.FullMapScreen;
import com.hazanex.hud.screen.HazanexConfigScreen;
import com.hazanex.hud.screen.WaypointEditScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.List;

public class HazanexHudClient implements ClientModInitializer {
    public static final String MOD_ID = "hazanexhud";

    @Override
    public void onInitializeClient() {
        HazanexConfig.load();
        WaypointStore.load();
        HazanexKeys.register();

        HudRenderCallback.EVENT.register(HudRenderer::render);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            MapCache.tick(client);

            while (HazanexKeys.openMap.wasPressed()) {
                if (client.currentScreen == null && client.world != null && client.player != null) {
                    client.setScreen(new FullMapScreen());
                }
            }
            while (HazanexKeys.waypointMenu.wasPressed()) {
                if (client.currentScreen == null) openWaypointMenu(client);
            }
        });

        // Boton en la esquina superior derecha del menu principal y del menu de pausa
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof TitleScreen || screen instanceof GameMenuScreen) {
                Screens.getButtons(screen).add(
                    ButtonWidget.builder(Text.literal("Hazanex HUD"),
                            b -> client.setScreen(new HazanexConfigScreen(screen)))
                        .dimensions(scaledWidth - 96, 6, 90, 20)
                        .build());
            }
        });
    }

    /** Tecla J: abre el menu para crear un punto de ruta donde estas (no lo anade solo). */
    private static void openWaypointMenu(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return;
        List<Waypoint> list = WaypointStore.forWorld(mc);
        Waypoint wp = new Waypoint();
        wp.name = "Punto " + (list.size() + 1);
        wp.x = mc.player.getBlockX();
        wp.y = mc.player.getBlockY();
        wp.z = mc.player.getBlockZ();
        wp.color = Waypoint.COLORS[list.size() % Waypoint.COLORS.length];
        wp.dimension = WaypointStore.dimensionKey(mc);
        mc.setScreen(new WaypointEditScreen(null, wp, true));
    }
}
