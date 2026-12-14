package dev.monolith.module.hud;

import dev.monolith.gui.Draw;
import dev.monolith.module.Setting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Armour pieces and held item, with remaining durability. */
public class ArmorHud extends HudModule {
	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND};
	private final Setting percent = add(Setting.bool("percent", "Durability as %", false));

	public ArmorHud() {
		super("armor", "Armor Status", "Shows armour and held item durability", true, -4, 116);
	}

	@Override
	public void draw(GuiGraphicsExtractor g, Font font, boolean preview) {
		if (mc.level == null) {
			// No world yet (HUD editor on the title screen): items can't be created before a world
			// is loaded in 26.3, so show a placeholder you can still drag.
			if (preview) labelValue(g, font, "ARMOR", "-");
			else width = height = 0;
			return;
		}
		int row = 0, maxW = 20;
		// Uses last frame's size so the background sits behind the items.
		if (height > 0) panel(g, x, y, width, height, 6f);
		for (EquipmentSlot slot : SLOTS) {
			ItemStack stack = mc.player == null ? ItemStack.EMPTY : mc.player.getItemBySlot(slot);
			if (stack.isEmpty() && preview) stack = new ItemStack(slot == EquipmentSlot.MAINHAND ? Items.DIAMOND_SWORD : Items.DIAMOND_CHESTPLATE);
			if (stack.isEmpty()) continue;
			int iy = y + 3 + row * 17;
			g.item(stack, x + 4, iy);
			String txt;
			int col = VALUE;
			if (stack.isDamageableItem()) {
				int left = stack.getMaxDamage() - stack.getDamageValue();
				float frac = left / (float) Math.max(1, stack.getMaxDamage());
				txt = percent.on() ? Math.round(frac * 100) + "%" : String.valueOf(left);
				if (frac < 0.15f) col = 0xFFFF7A7A;
				else if (frac < 0.4f) col = LABEL;
			} else {
				txt = String.valueOf(stack.getCount());
			}
			g.text(font, Draw.bold(txt), x + 24, iy + 5, col, !background.on());
			maxW = Math.max(maxW, 24 + PAD + font.width(Draw.bold(txt)));
			row++;
		}
		width = row == 0 ? 0 : Math.max(maxW, 40);
		height = row == 0 ? 0 : row * 17 + 5;
	}
}
