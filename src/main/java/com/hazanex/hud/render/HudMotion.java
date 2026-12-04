package com.hazanex.hud.render;

import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Movimiento ligero del HUD Futurist, como el cristal de un casco: al girar la cabeza el HUD se queda
 * un poco atras y vuelve (inercia), y al caminar o correr hay un vaiven suave.
 */
public final class HudMotion {
    private HudMotion() {}

    private static boolean init;
    private static long lastNs;
    private static float lastYaw;
    private static float lastPitch;
    private static float ox;
    private static float oy;
    private static float bobPhase;
    private static float walk;
    private static float bobX;
    private static float bobY;

    /** Llamar una vez por fotograma. strength: 1.0 = normal. */
    public static void update(ClientPlayerEntity p, boolean enabled, float strength) {
        long now = System.nanoTime();
        float dt = init ? Math.min(0.1f, (now - lastNs) / 1.0e9f) : 0.016f;
        lastNs = now;

        float yaw = p.getYaw();
        float pitch = p.getPitch();
        if (!init) {
            lastYaw = yaw;
            lastPitch = pitch;
            init = true;
        }
        float dyaw = MathHelper.wrapDegrees(yaw - lastYaw);
        float dpitch = pitch - lastPitch;
        lastYaw = yaw;
        lastPitch = pitch;

        if (!enabled) {
            ox = 0f;
            oy = 0f;
            bobX = 0f;
            bobY = 0f;
            walk = 0f;
            return;
        }

        // inercia al girar la cabeza
        ox += -dyaw * 0.35f * strength;
        oy += -dpitch * 0.35f * strength;
        float decay = (float) Math.exp(-dt * 6.5f);
        ox *= decay;
        oy *= decay;
        ox = MathHelper.clamp(ox, -9f * strength, 9f * strength);
        oy = MathHelper.clamp(oy, -7f * strength, 7f * strength);

        // vaiven al caminar / correr
        Vec3d v = p.getVelocity();
        float speed = (float) Math.min(1.0, Math.hypot(v.x, v.z) / 0.25);
        walk += (speed - walk) * Math.min(1f, dt * 8f);
        bobPhase += dt * (5f + walk * 9f);
        bobX = (float) Math.sin(bobPhase) * 0.9f * walk * strength;
        bobY = (float) Math.abs(Math.sin(bobPhase)) * 1.5f * walk * strength;

        // salto y caida
        oy += (float) (-v.y * 0.9) * strength * dt * 20f * 0.1f;
    }

    /** Desplazamiento horizontal para una capa con "profundidad" (1 = capa cercana, 0 = fija). */
    public static float x(float depth) {
        return (ox + bobX) * depth;
    }

    public static float y(float depth) {
        return (oy + bobY) * depth;
    }
}
