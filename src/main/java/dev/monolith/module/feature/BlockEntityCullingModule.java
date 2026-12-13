package dev.monolith.module.feature;

import dev.monolith.module.Category;
import dev.monolith.module.Module;
import dev.monolith.module.Setting;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/** Skips far chests, signs, banners, heads... Huge win in bases and lobbies. */
public class BlockEntityCullingModule extends Module {
	private final Setting distance = add(new Setting("distance", "Max distance", 32, 8, 96, 4));

	public BlockEntityCullingModule() {
		super("beculling", "Block Entity Culling", "Don't draw far chests, signs, banners", Category.PERFORMANCE, true);
	}

	public boolean shouldSkip(BlockEntity be, Vec3 camera) {
		if (!isEnabled()) return false;
		double d = distance.get();
		return Vec3.atCenterOf(be.getBlockPos()).distanceToSqr(camera) > d * d;
	}
}
