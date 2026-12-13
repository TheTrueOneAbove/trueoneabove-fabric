package dev.monolith.module.feature;

import dev.monolith.module.Category;
import dev.monolith.module.Module;

/** Module whose behaviour lives entirely in a mixin that checks isEnabled(). */
public class SimpleModule extends Module {
	public SimpleModule(String id, String name, String description, Category category, boolean defaultOn) {
		super(id, name, description, category, defaultOn);
	}
}
