package dev.monolith.module.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Tracks reach and combo for the Reach / Combo HUD elements. Fed by the attack callback. */
public final class CombatTracker {
	private static double lastReach = -1;
	private static long lastHitTime;
	private static int combo;
	private static int lastHurtTime;

	private CombatTracker() {}

	public static void onAttack(Entity target) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		Vec3 eye = mc.player.getEyePosition();
		AABB box = target.getBoundingBox();
		double x = Math.max(box.minX, Math.min(eye.x, box.maxX));
		double y = Math.max(box.minY, Math.min(eye.y, box.maxY));
		double z = Math.max(box.minZ, Math.min(eye.z, box.maxZ));
		lastReach = eye.distanceTo(new Vec3(x, y, z));
		long now = System.currentTimeMillis();
		combo = now - lastHitTime < 2000 ? combo + 1 : 1;
		lastHitTime = now;
	}

	public static void tick() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		int hurt = mc.player.hurtTime;
		if (hurt > 0 && lastHurtTime == 0) combo = 0; // we got hit: combo broken
		lastHurtTime = hurt;
		if (System.currentTimeMillis() - lastHitTime > 2000) combo = 0;
	}

	public static String reach() {
		if (lastReach < 0 || System.currentTimeMillis() - lastHitTime > 3000) return "-";
		return String.format("%.2f", lastReach);
	}

	public static String combo() {
		return String.valueOf(combo);
	}
}
