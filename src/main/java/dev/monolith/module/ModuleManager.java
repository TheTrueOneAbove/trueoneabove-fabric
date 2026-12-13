package dev.monolith.module;

import dev.monolith.config.MonolithConfig;
import dev.monolith.module.feature.*;
import dev.monolith.module.hud.ArmorHud;
import dev.monolith.module.hud.CpsCounter;
import dev.monolith.module.hud.HudModule;
import dev.monolith.module.hud.KeystrokesHud;
import dev.monolith.module.hud.TextHud;
import dev.monolith.render.RendererManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public final class ModuleManager {
	public static final List<Module> MODULES = new ArrayList<>();
	public static final List<HudModule> HUD = new ArrayList<>();

	public static ZoomModule zoom;
	public static Module fullbright;
	public static EntityCullingModule entityCulling;
	public static ParticleLimiterModule particles;
	public static DynamicFpsModule dynamicFps;

	private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");

	private ModuleManager() {}

	public static void init() {
		Minecraft mc = Minecraft.getInstance();

		// HUD
		hud(new TextHud("fps", "FPS", "Frames per second", true, 4, 4, () -> mc.getFps() + " FPS"));
		hud(new TextHud("cps", "CPS", "Clicks per second", true, 4, 20, () -> CpsCounter.left() + " | " + CpsCounter.right() + " CPS"));
		hud(new TextHud("coords", "Coordinates", "Your XYZ position", true, 4, 36, () -> {
			if (mc.player == null) return null;
			var p = mc.player.blockPosition();
			return "XYZ " + p.getX() + " " + p.getY() + " " + p.getZ();
		}));
		hud(new TextHud("direction", "Direction", "Which way you're facing", false, 70, 4, () -> {
			if (mc.player == null) return null;
			Direction d = mc.player.getDirection();
			return "Facing " + d.getName().toUpperCase();
		}));
		hud(new TextHud("ping", "Ping", "Latency to the server", true, 70, 20, () -> {
			if (mc.player == null || mc.getConnection() == null) return null;
			PlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
			return info == null ? "? ms" : info.getLatency() + " ms";
		}));
		hud(new TextHud("speed", "Speed", "Horizontal speed in blocks/s", false, 70, 36, () -> {
			if (mc.player == null) return null;
			Vec3 v = mc.player.getDeltaMovement();
			return String.format("%.2f m/s", Math.sqrt(v.x * v.x + v.z * v.z) * 20);
		}));
		hud(new TextHud("clock", "Clock", "Real-world time", false, 140, 4, () -> LocalTime.now().format(CLOCK)));
		hud(new TextHud("memory", "Memory", "Java memory usage", false, 140, 20, () -> {
			Runtime r = Runtime.getRuntime();
			long used = (r.totalMemory() - r.freeMemory()) >> 20;
			return "RAM " + used + "/" + (r.maxMemory() >> 20) + " MB";
		}));
		hud(new TextHud("renderer", "Renderer", "Active graphics API (Vulkan / OpenGL)", true, 140, 36, RendererManager::activeShortName));
		hud(new KeystrokesHud());
		hud(new ArmorHud());

		// Performance
		entityCulling = add(new EntityCullingModule());
		particles = add(new ParticleLimiterModule());
		dynamicFps = add(new DynamicFpsModule());

		// Utility
		zoom = add(new ZoomModule());
		fullbright = add(new SimpleModule("fullbright", "Fullbright", "See in the dark", Category.UTILITY, false));
		add(new ToggleSprintModule());

		load();
	}

	private static <T extends Module> T add(T m) {
		MODULES.add(m);
		return m;
	}

	private static void hud(HudModule m) {
		add(m);
		HUD.add(m);
	}

	public static void tick() {
		for (Module m : MODULES) if (m.isEnabled()) m.tick();
	}

	public static void load() {
		var cfg = MonolithConfig.get();
		for (Module m : MODULES) {
			var data = cfg.modules.get(m.id);
			if (data != null) m.load(data);
		}
	}

	public static void save() {
		var cfg = MonolithConfig.get();
		for (Module m : MODULES) cfg.modules.put(m.id, m.save());
		MonolithConfig.save();
	}
}
