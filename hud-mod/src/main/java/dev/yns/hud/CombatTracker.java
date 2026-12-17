package dev.yns.hud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

/** Tracks your last hit: reach distance, combo and the target. Fed by left clicks. */
public final class CombatTracker {
    public static double lastReach = -1;
    public static long lastReachAt;
    public static int combo;
    public static long lastHitAt;
    public static LivingEntity target;
    public static long targetAt;

    private CombatTracker() {}

    public static void onAttack(MinecraftClient mc) {
        if (mc.player == null) return;
        HitResult hit = mc.crosshairTarget;
        if (!(hit instanceof EntityHitResult eh)) return;
        lastReach = mc.player.getEyePos().distanceTo(eh.getPos());
        long now = System.currentTimeMillis();
        lastReachAt = now;
        if (eh.getEntity() instanceof LivingEntity le) {
            if (le != target || now - lastHitAt > 2500) combo = 0;
            combo++;
            target = le;
            targetAt = now;
        }
        lastHitAt = now;
    }

    public static void tick(MinecraftClient mc) {
        if (mc.player == null) return;
        if (mc.player.hurtTime > 0) combo = 0;                       // you got hit: combo over
        if (System.currentTimeMillis() - lastHitAt > 2500) combo = 0;
        if (target != null && (target.isRemoved() || System.currentTimeMillis() - targetAt > 8000)) target = null;
    }
}
