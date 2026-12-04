package com.hazanex.hud;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public final class HazanexKeys {
    private HazanexKeys() {}

    public static KeyBinding openMap;
    public static KeyBinding waypointMenu;

    public static void register() {
        openMap = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.hazanexhud.map", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, "category.hazanexhud"));
        // Id nuevo (antes "waypoint" con la B) para que arranque en la J
        waypointMenu = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.hazanexhud.waypoint_menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J, "category.hazanexhud"));
    }
}
