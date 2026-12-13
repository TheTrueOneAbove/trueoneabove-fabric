package dev.monolith.module.feature;

import dev.monolith.module.Category;
import dev.monolith.module.Module;
import dev.monolith.module.Setting;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Skips drawing entities beyond a distance. One of the biggest FPS wins in busy areas. */
public class EntityCullingModule extends Module {
	private final Setting distance = add(new Setting("distance", "Max distance", 48, 16, 128, 4));
	private final Setting players = add(Setting.bool("players", "Cull players too", false));

	public EntityCullingModule() {
		super("entityculling", "Entity Culling", "Don't draw far-away entities", Category.PERFORMANCE, true);
	}

	public boolean shouldSkip(Entity entity, double camX, double camY, double camZ) {
		if (!isEnabled()) return false;
		if (entity == mc.getCameraEntity()) return false;
		if (entity instanceof Player && !players.on()) return false;
		double d = distance.get();
		return entity.distanceToSqr(camX, camY, camZ) > d * d;
	}
}
