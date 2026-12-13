package dev.monolith.module.hud;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.function.Supplier;

/** HUD element that shows one line of text. */
public class TextHud extends HudModule {
	private final Supplier<String> text;

	public TextHud(String id, String name, String description, boolean defaultOn, int x, int y, Supplier<String> text) {
		super(id, name, description, defaultOn, x, y);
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
		if (s == null) s = preview ? name : null;
		if (s != null) textBox(g, font, s);
	}
}
