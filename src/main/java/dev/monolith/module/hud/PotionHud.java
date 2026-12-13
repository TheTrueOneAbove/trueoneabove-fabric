package dev.monolith.module.hud;

import dev.monolith.gui.Draw;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** Active potion effects with icon, level and time left. */
public class PotionHud extends HudModule {
	public PotionHud() {
		super("potions", "Potion Effects", "Active effects and time left", true, -4, 210);
	}

	@Override
	public void draw(GuiGraphicsExtractor g, Font font, boolean preview) {
		Collection<MobEffectInstance> effects = mc.player == null ? List.of() : mc.player.getActiveEffects();
		List<MobEffectInstance> list = new ArrayList<>(effects);
		if (list.isEmpty() && preview) list.add(new MobEffectInstance(MobEffects.SPEED, 20 * 95, 1));
		if (list.isEmpty()) {
			width = 0;
			height = 0;
			return;
		}
		int row = 22, maxW = 60;
		panel(g, x, y, this.width, list.size() * row + 4, 6f);
		for (int i = 0; i < list.size(); i++) {
			MobEffectInstance e = list.get(i);
			Holder<MobEffect> effect = e.getEffect();
			int ry = y + 2 + i * row;
			g.blitSprite(RenderPipelines.GUI_TEXTURED, Hud.getMobEffectSprite(effect), x + 4, ry + 2, 18, 18);
			String level = e.getAmplifier() > 0 ? " " + roman(e.getAmplifier() + 1) : "";
			Component name = Draw.bold(effect.value().getDisplayName().getString() + level);
			Component time = Draw.ui(duration(e));
			g.text(font, name, x + 27, ry + 2, VALUE, !background.on());
			g.text(font, time, x + 27, ry + 12, e.getDuration() < 200 && !e.isInfiniteDuration() ? 0xFFFF7A7A : LABEL, !background.on());
			maxW = Math.max(maxW, 27 + PAD + Math.max(font.width(name), font.width(time)));
		}
		width = maxW;
		height = list.size() * row + 4;
	}

	private static String duration(MobEffectInstance e) {
		if (e.isInfiniteDuration()) return "**:**";
		int s = e.getDuration() / 20;
		return (s / 60) + ":" + String.format("%02d", s % 60);
	}

	private static String roman(int n) {
		return switch (n) {
			case 2 -> "II"; case 3 -> "III"; case 4 -> "IV"; case 5 -> "V";
			case 6 -> "VI"; case 7 -> "VII"; case 8 -> "VIII"; case 9 -> "IX"; case 10 -> "X";
			default -> String.valueOf(n);
		};
	}
}
