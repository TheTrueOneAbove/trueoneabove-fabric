package dev.monolith;

import com.mojang.blaze3d.platform.InputConstants;
import dev.monolith.config.MonolithConfig;
import dev.monolith.gui.ClickGuiScreen;
import dev.monolith.gui.HudEditorScreen;
import dev.monolith.module.ModuleManager;
import dev.monolith.module.hud.HudModule;
import dev.monolith.module.hud.CombatTracker;
import dev.monolith.render.FpsPresets;
import dev.monolith.render.MotionBlur;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.world.InteractionResult;
import dev.monolith.render.RendererManager;
import dev.monolith.util.Platform;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MonolithClient implements ClientModInitializer {
	public static final String MOD_ID = "monolith";
	public static final Logger LOGGER = LoggerFactory.getLogger("Monolith");
	public static String VERSION = "1.0.0";

	public static KeyMapping menuKey;
	public static KeyMapping zoomKey;

	@Override
	public void onInitializeClient() {
		VERSION = FabricLoader.getInstance().getModContainer(MOD_ID).map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse(VERSION);
		LOGGER.info("Monolith Client {} starting on {}", VERSION, Platform.describe());
		MonolithConfig.load();
		MotionBlur.init();
		ModuleManager.init();

		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));
		menuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.monolith.menu", InputConstants.KEY_RSHIFT, category));
		zoomKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.monolith.zoom", InputConstants.KEY_C, category));

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (menuKey.consumeClick()) {
				if (mc.gui.screen() == null) mc.gui.setScreen(new ClickGuiScreen(null));
			}
			ModuleManager.tick();
		});

		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MOD_ID, "hud"), (graphics, delta) -> {
			Minecraft mc = Minecraft.getInstance();
			if (mc.gui.hud.isHidden() || mc.gui.screen() instanceof HudEditorScreen) return;
			if (mc.gui.hud.getDebugOverlay().showDebugScreen()) return;
			for (HudModule m : ModuleManager.HUD) {
				if (m.isEnabled()) m.render(graphics, false);
			}
		});

		// Custom crosshair replaces vanilla's only while the module is on.
		HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (graphics, delta) -> {
			Minecraft mc = Minecraft.getInstance();
			if (ModuleManager.crosshair.isEnabled() && mc.options.getCameraType().isFirstPerson() && mc.gui.screen() == null
				&& !mc.gui.hud.getDebugOverlay().showDebugScreen()) {
				ModuleManager.crosshair.draw(graphics);
			} else if (!ModuleManager.crosshair.isEnabled()) {
				vanilla.extractRenderState(graphics, delta);
			}
		});

		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (level.isClientSide()) CombatTracker.onAttack(entity);
			return InteractionResult.PASS;
		});

		// A "Monolith" button on the title and pause screens, so touch players can
		// open the menu without a keyboard.
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (screen instanceof TitleScreen || screen instanceof PauseScreen) {
				int bw = Platform.isMobile() ? 90 : 76, bh = 20;
				Screens.getWidgets(screen).add(Button.builder(Component.literal("Monolith"), b -> mc.gui.setScreen(new ClickGuiScreen(screen)))
					.bounds(w - bw - 6, 6, bw, bh).build());
			}
		});

		ClientLifecycleEvents.CLIENT_STARTED.register(mc -> {
			RendererManager.onStarted();
			MonolithConfig cfg = MonolithConfig.get();
			if (!cfg.firstRunDone) {
				cfg.firstRunDone = true;
				// First launch: pick a sensible FPS preset for the device.
				FpsPresets.apply(Platform.isMobile() ? FpsPresets.Preset.POTATO : FpsPresets.Preset.BALANCED);
				MonolithConfig.save();
			}
		});
		ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> {
			ModuleManager.save();
			RendererManager.syncFromVanilla();
		});
	}

	/** Monolith is monochrome: the "accent" is white. */
	public static int accent() {
		return 0xFFFFFF;
	}

	public static void toast(String message) {
		Minecraft mc = Minecraft.getInstance();
		LOGGER.info(message);
		if (mc.player != null) mc.player.sendOverlayMessage(Component.literal("[Monolith] " + message));
	}
}
