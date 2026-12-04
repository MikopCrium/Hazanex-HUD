package com.hazanex.hud.map;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Puntos de ruta por mundo (un mundo de un jugador o un servidor). */
public final class WaypointStore {
    private WaypointStore() {}

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type TYPE = new TypeToken<Map<String, List<Waypoint>>>() {}.getType();
    private static Map<String, List<Waypoint>> data = new HashMap<>();

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("hazanex-hud-waypoints.json");
    }

    public static void load() {
        Path p = file();
        if (!Files.exists(p)) return;
        try {
            Map<String, List<Waypoint>> loaded = GSON.fromJson(Files.readString(p), TYPE);
            if (loaded != null) data = loaded;
        } catch (Exception e) {
            System.err.println("[Hazanex HUD] No se pudieron leer los puntos de ruta: " + e);
        }
    }

    public static void save() {
        try {
            Files.writeString(file(), GSON.toJson(data, TYPE));
        } catch (IOException e) {
            System.err.println("[Hazanex HUD] No se pudieron guardar los puntos de ruta: " + e);
        }
    }

    public static String worldKey(MinecraftClient mc) {
        if (mc.isInSingleplayer() && mc.getServer() != null) {
            return "sp:" + mc.getServer().getSaveProperties().getLevelName();
        }
        ServerInfo si = mc.getCurrentServerEntry();
        if (si != null) return "mp:" + si.address;
        return "unknown";
    }

    public static String dimensionKey(MinecraftClient mc) {
        if (mc.world == null) return "";
        return mc.world.getRegistryKey().getValue().toString();
    }

    /** Lista (modificable) de todos los puntos del mundo actual, de cualquier dimension. */
    public static List<Waypoint> forWorld(MinecraftClient mc) {
        return data.computeIfAbsent(worldKey(mc), k -> new ArrayList<>());
    }
}
