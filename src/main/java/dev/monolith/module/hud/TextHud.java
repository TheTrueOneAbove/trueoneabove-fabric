package dev.monolith.module.hud;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.function.Supplier;

/** HUD element that shows one line of text. */
public class TextHud extends HudModule {
	private final String label;
	private final Supplier<String> text;

	public TextHud(String id, String name, String description, boolean defaultOn, int x, int y, String label, Supplier<String> text) {
		super(id, name, description, defaultOn, x, y);
		this.label = label;
		this.text = text;
	}

	@Override
	public void draw(GuiGraphicsExtractor g, Font font, boolean preview) {
		String s;
		try {
			s = text.get();
		} catch (Exception e) {
			s = null;
		}
		if (s == null) s = preview ? "-" : null;
		if (s != null) labelValue(g, font, label, s);
		else width = height = 0;
	}
}
