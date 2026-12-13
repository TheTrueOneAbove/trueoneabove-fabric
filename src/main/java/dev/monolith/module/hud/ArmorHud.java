package dev.monolith.module.hud;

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
		super("armor", "Armor Status", "Shows armour and held item durability", true, 4, 150);
	}

	@Override
	public void draw(GuiGraphicsExtractor g, Font font, boolean preview) {
		int row = 0, maxW = 20;
		for (EquipmentSlot slot : SLOTS) {
			ItemStack stack = mc.player == null ? ItemStack.EMPTY : mc.player.getItemBySlot(slot);
			if (stack.isEmpty() && preview) stack = new ItemStack(slot == EquipmentSlot.MAINHAND ? Items.DIAMOND_SWORD : Items.DIAMOND_CHESTPLATE);
			if (stack.isEmpty()) continue;
			int iy = y + row * 17;
			if (background.on()) g.fill(x, iy, x + width, iy + 17, 0x70000000);
			g.item(stack, x + 1, iy);
			String txt;
			if (stack.isDamageableItem()) {
				int left = stack.getMaxDamage() - stack.getDamageValue();
				txt = percent.on() ? (left * 100 / Math.max(1, stack.getMaxDamage())) + "%" : String.valueOf(left);
			} else {
				txt = String.valueOf(stack.getCount());
			}
			g.text(font, txt, x + 20, iy + 5, 0xFFFFFFFF, true);
			maxW = Math.max(maxW, 22 + font.width(txt));
			row++;
		}
		width = Math.max(maxW, 40);
		height = Math.max(17, row * 17);
	}
}
