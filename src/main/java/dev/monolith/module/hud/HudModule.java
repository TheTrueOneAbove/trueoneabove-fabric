package dev.monolith.module.hud;

import dev.monolith.MonolithClient;
import dev.monolith.config.MonolithConfig;
import dev.monolith.module.Category;
import dev.monolith.module.Module;
import dev.monolith.module.Setting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import dev.monolith.gui.Draw;

/** A draggable on-screen element. Positions are stored in GUI-scaled pixels. */
public abstract class HudModule extends Module {
	public int x, y;
	protected int width = 40, height = 14;
	protected final Setting background = add(Setting.bool("background", "Background", true));
	private final int defaultX, defaultY;

	protected HudModule(String id, String name, String description, boolean defaultOn, int defaultX, int defaultY) {
		super(id, name, description, Category.HUD, defaultOn);
		this.defaultX = defaultX;
		this.x = Math.max(0, defaultX);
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
		if (failed) return;
		try {
			draw(g, mc.font, preview);
		} catch (Throwable t) {
			// A HUD element must never take the game down: log it once and hide that element.
			failed = true;
			width = height = 0;
			MonolithClient.LOGGER.error("[Monolith] HUD element '{}' failed and was hidden", id, t);
			return;
		}
		if (!placed && width > 0) {
			// Negative default X = anchored to the right edge of the screen.
			if (defaultX < 0) x = g.guiWidth() + defaultX - width;
			placed = true;
		}
		clamp(g.guiWidth(), g.guiHeight());
	}

	private boolean placed;

	public boolean isPlaced() {
		return placed;
	}
	private boolean failed;

	public void clamp(int screenW, int screenH) {
		if (width <= 0) return;
		x = Math.max(0, Math.min(x, screenW - width));
		y = Math.max(0, Math.min(y, screenH - height));
	}

	public void resetPosition() {
		x = Math.max(0, defaultX);
		y = defaultY;
		placed = false;
	}

	/** Glass panel with a hairline edge, shared by every HUD element. */
	protected void panel(GuiGraphicsExtractor g, float px, float py, float w, float h, float radius) {
		if (background.on()) Draw.card(g, px, py, w, h, radius, GLASS, HAIRLINE);
	}

	/** Single-line pill: a quiet label followed by a bold value, e.g. "FPS  144". */
	protected void labelValue(GuiGraphicsExtractor g, Font font, String label, String value) {
		boolean bg = background.on();
		Component l = label == null || label.isEmpty() ? null : Draw.ui(label);
		Component v = Draw.bold(value);
		int lw = l == null ? 0 : font.width(l) + 5;
		width = PAD * 2 + lw + font.width(v);
		height = 16;
		panel(g, x, y, width, height, 5f);
		int ty = y + 4;
		if (l != null) g.text(font, l, x + PAD, ty, LABEL, !bg);
		g.text(font, v, x + PAD + lw, ty, VALUE, !bg);
	}

	protected void textBox(GuiGraphicsExtractor g, Font font, String text) {
		labelValue(g, font, null, text);
	}

	public static final int PAD = 7;
	/** Neutral dark glass, hairline edge, and the two text tones used across the HUD. */
	public static final int GLASS = 0xA80B0B0D;
	public static final int HAIRLINE = 0x24FFFFFF;
	public static final int LABEL = 0xFF9C9CA3;
	public static final int VALUE = 0xFFF5F5F6;
	public static final int BG = GLASS;

	@Override
	public void load(MonolithConfig.ModuleData data) {
		super.load(data);
		if (data.x >= 0 && data.y >= 0) {
			x = data.x;
			y = data.y;
			placed = true;
		}
	}

	@Override
	public MonolithConfig.ModuleData save() {
		MonolithConfig.ModuleData d = super.save();
		// Not placed yet: keep the default (possibly right-anchored) spot.
		d.x = placed ? x : -1;
		d.y = placed ? y : -1;
		return d;
	}
}
