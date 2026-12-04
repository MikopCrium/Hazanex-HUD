package com.hazanex.hud.mixin;

import com.hazanex.hud.config.HazanexConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.world.GameMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Oculta los elementos vanilla que Hazanex HUD dibuja por su cuenta.
 * Con el diseno "Vanilla" no se oculta nada.
 * "require = 0": si un metodo no existe en tu version, se ignora en vez de crashear.
 */
@Mixin(InGameHud.class)
public class InGameHudMixin {

    private static boolean hazanexhud$vanilla() {
        return HazanexConfig.get().design == HazanexConfig.Design.VANILLA;
    }

    @Inject(method = "renderStatusBars", at = @At("HEAD"), cancellable = true, require = 0)
    private void hazanexhud$hideStatusBars(CallbackInfo ci) {
        if (!hazanexhud$vanilla()) ci.cancel();
    }

    @Inject(method = "renderExperienceBar", at = @At("HEAD"), cancellable = true, require = 0)
    private void hazanexhud$hideXpBar(CallbackInfo ci) {
        if (!hazanexhud$vanilla()) ci.cancel();
    }

    @Inject(method = "renderExperienceLevel", at = @At("HEAD"), cancellable = true, require = 0)
    private void hazanexhud$hideXpLevel(CallbackInfo ci) {
        if (!hazanexhud$vanilla()) ci.cancel();
    }

    @Inject(method = "renderHotbar", at = @At("HEAD"), cancellable = true, require = 0)
    private void hazanexhud$hideHotbar(CallbackInfo ci) {
        HazanexConfig cfg = HazanexConfig.get();
        MinecraftClient mc = MinecraftClient.getInstance();
        boolean custom = (cfg.design == HazanexConfig.Design.FUTURIST && cfg.futurist.customHotbar)
            || (cfg.design == HazanexConfig.Design.ADVENTURE && cfg.adventure.customHotbar);
        if (custom
            && mc.interactionManager != null
            && mc.interactionManager.getCurrentGameMode() != GameMode.SPECTATOR) {
            ci.cancel();
        }
    }
}
