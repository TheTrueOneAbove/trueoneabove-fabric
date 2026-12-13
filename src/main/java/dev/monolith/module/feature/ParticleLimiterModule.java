package dev.monolith.module.feature;

import dev.monolith.module.Category;
import dev.monolith.module.Module;
import dev.monolith.module.Setting;

import java.util.concurrent.ThreadLocalRandom;

/** Drops a share of new particles. Big help on phones and low-end PCs. */
public class ParticleLimiterModule extends Module {
	private final Setting amount = add(new Setting("amount", "Particles kept %", 50, 0, 100, 5));

	public ParticleLimiterModule() {
		super("particles", "Particle Limiter", "Spawn fewer particles", Category.PERFORMANCE, false);
	}

	public boolean shouldDrop() {
		if (!isEnabled()) return false;
		double keep = amount.get();
		return keep < 100 && ThreadLocalRandom.current().nextDouble(100) >= keep;
	}
}
