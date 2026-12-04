package com.hazanex.hud.render;

import com.hazanex.hud.config.HazanexConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderTickCounter;

/** Punto de entrada: dibuja el diseno activo, el minimapa, los puntos de ruta y la barra del mob apuntado. */
public final class HudRenderer {
    private HudRenderer() {}

    public static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.options.hudHidden || mc.interactionManager == null) return;

        HazanexConfig cfg = HazanexConfig.get();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        // Vanilla = se deja el HUD original de Minecraft (solo se anaden minimapa y barra de mob)
        if (cfg.design == HazanexConfig.Design.FUTURIST) {
            FuturistDesign.render(ctx, mc, p, cfg.futurist);
        } else if (cfg.design == HazanexConfig.Design.ADVENTURE) {
            AdventureDesign.render(ctx, mc, p, cfg.adventure);
        } else if (cfg.design == HazanexConfig.Design.MINIMALIST) {
            MinimalistDesign.render(ctx, mc, p, cfg.minimalist);
        }

        MinimapRenderer.render(ctx, mc, p, cfg);
        WaypointOverlay.render(ctx, mc, p, cfg);
        TargetBarRenderer.render(ctx, mc, p, cfg);
    }
}
