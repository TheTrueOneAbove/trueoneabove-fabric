package dev.monolith.module;

import dev.monolith.config.MonolithConfig;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.List;

public abstract class Module {
	protected static final Minecraft mc = Minecraft.getInstance();

	public final String id;
	public final String name;
	public final String description;
	public final Category category;
	public final List<Setting> settings = new ArrayList<>();
	/** One glyph drawn large on the module's card. */
	public String icon;
	private boolean enabled;

	protected Module(String id, String name, String description, Category category, boolean defaultOn) {
		this.id = id;
		this.name = name;
		this.description = description;
		this.category = category;
		this.enabled = defaultOn;
		this.icon = name.substring(0, 1);
	}

	public Module icon(String glyph) {
		this.icon = glyph;
		return this;
	}

	protected Setting add(Setting s) {
		settings.add(s);
		return s;
	}

	public boolean isEnabled() {
		return enabled;
	}

	public void setEnabled(boolean on) {
		if (on == enabled) return;
		enabled = on;
		if (on) onEnable(); else onDisable();
	}

	public void toggle() {
		setEnabled(!enabled);
	}

	protected void onEnable() {}

	protected void onDisable() {}

	/** Called every client tick while enabled. */
	public void tick() {}

	public void load(MonolithConfig.ModuleData data) {
		this.enabled = data.enabled;
		for (Setting s : settings) {
			Double v = data.settings.get(s.id);
			if (v != null) s.set(v);
		}
	}

	public MonolithConfig.ModuleData save() {
		MonolithConfig.ModuleData data = new MonolithConfig.ModuleData();
		data.enabled = enabled;
		for (Setting s : settings) data.settings.put(s.id, s.get());
		return data;
	}
}
