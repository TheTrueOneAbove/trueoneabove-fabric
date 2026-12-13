package dev.monolith.module.hud;

import dev.monolith.config.MonolithConfig;
import dev.monolith.module.Category;
import dev.monolith.module.Module;
import dev.monolith.module.Setting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** A draggable on-screen element. Positions are stored in GUI-scaled pixels. */
public abstract class HudModule extends Module {
	public int x, y;
	protected int width = 40, height = 14;
	protected final Setting background = add(Setting.bool("background", "Background", true));
	private final int defaultX, defaultY;

	protected HudModule(String id, String name, String description, boolean defaultOn, int defaultX, int defaultY) {
		super(id, name, description, Category.HUD, defaultOn);
		this.defaultX = this.x = defaultX;
		this.defaultY = this.y = defaultY;
	}

	public int width() {
		return width;
	}

	public int height() {
		return height;
	}

	/** Draws this element at (x, y). Implementations update width/height. */
	public abstract void draw(GuiGraphicsExtractor g, Font font, boolean preview);

	public void render(GuiGraphicsExtractor g, boolean preview) {
		clamp(g.guiWidth(), g.guiHeight());
		draw(g, mc.font, preview);
	}

	public void clamp(int screenW, int screenH) {
		x = Math.max(0, Math.min(x, screenW - width));
		y = Math.max(0, Math.min(y, screenH - height));
	}

	public void resetPosition() {
		x = defaultX;
		y = defaultY;
	}

	/** Standard "label: value" pill used by most text elements. */
	protected void textBox(GuiGraphicsExtractor g, Font font, String text) {
		width = font.width(text) + 8;
		height = 14;
		if (background.on()) g.fill(x, y, x + width, y + height, 0x90000000);
		g.text(font, text, x + 4, y + 3, 0xFFFFFFFF, true);
	}

	@Override
	public void load(MonolithConfig.ModuleData data) {
		super.load(data);
		if (data.x >= 0 && data.y >= 0) {
			x = data.x;
			y = data.y;
		}
	}

	@Override
	public MonolithConfig.ModuleData save() {
		MonolithConfig.ModuleData d = super.save();
		d.x = x;
		d.y = y;
		return d;
	}
}
