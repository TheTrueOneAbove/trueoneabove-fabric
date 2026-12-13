package dev.monolith.module;

import dev.monolith.config.MonolithConfig;
import dev.monolith.module.feature.*;
import dev.monolith.module.hud.ArmorHud;
import dev.monolith.module.hud.CpsCounter;
import dev.monolith.module.hud.HudModule;
import dev.monolith.module.hud.CombatTracker;
import dev.monolith.module.hud.KeystrokesHud;
import dev.monolith.module.hud.PotionHud;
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
	public static MotionBlurModule motionBlur;
	public static CrosshairModule crosshair;
	public static BlockOutlineModule blockOutline;
	public static LowFireModule lowFire;
	public static Module noHurtCam;
	public static Module noPumpkin;
	public static Module clearWeather;
	public static BlockEntityCullingModule blockEntityCulling;

	private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");

	private ModuleManager() {}

	public static void init() {
		Minecraft mc = Minecraft.getInstance();

		// HUD
		hud(new TextHud("fps", "FPS", "Frames per second", true, 4, 4, "FPS", () -> String.valueOf(mc.getFps())));
		hud(new TextHud("cps", "CPS", "Clicks per second", true, 4, 22, "CPS", () -> CpsCounter.left() + " · " + CpsCounter.right()));
		hud(new TextHud("coords", "Coordinates", "Your XYZ position", true, 4, 58, "XYZ", () -> {
			if (mc.player == null) return null;
			var p = mc.player.blockPosition();
			return p.getX() + "  " + p.getY() + "  " + p.getZ();
		}));
		hud(new TextHud("direction", "Direction", "Which way you're facing", false, 4, 76, "FACING", () -> {
			if (mc.player == null) return null;
			Direction d = mc.player.getDirection();
			String n = d.getName();
			return Character.toUpperCase(n.charAt(0)) + n.substring(1);
		}));
		hud(new TextHud("ping", "Ping", "Latency to the server", true, 4, 40, "PING", () -> {
			if (mc.player == null || mc.getConnection() == null) return null;
			PlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
			return info == null ? "? ms" : info.getLatency() + " ms";
		}));
		hud(new TextHud("speed", "Speed", "Horizontal speed in blocks/s", false, 4, 94, "SPEED", () -> {
			if (mc.player == null) return null;
			Vec3 v = mc.player.getDeltaMovement();
			return String.format("%.2f m/s", Math.sqrt(v.x * v.x + v.z * v.z) * 20);
		}));
		hud(new TextHud("clock", "Clock", "Real-world time", false, -4, 22, "TIME", () -> LocalTime.now().format(CLOCK)));
		hud(new TextHud("memory", "Memory", "Java memory usage", false, -4, 40, "RAM", () -> {
			Runtime r = Runtime.getRuntime();
			long used = (r.totalMemory() - r.freeMemory()) >> 20;
			return used + " / " + (r.maxMemory() >> 20) + " MB";
		}));
		hud(new TextHud("renderer", "Renderer", "Active graphics API (Vulkan / OpenGL)", true, -4, 4, "API", RendererManager::activeShortName));
		hud(new PotionHud());
		hud(new TextHud("reach", "Reach Display", "Distance of your last hit", false, -4, 76, "REACH", CombatTracker::reach));
		hud(new TextHud("combo", "Combo Counter", "Hits in a row without getting hit", false, -4, 94, "COMBO", CombatTracker::combo));
		hud(new TextHud("server", "Server Address", "The server you're playing on", false, -4, 58, "SERVER", () -> {
			var server = mc.getCurrentServer();
			return server == null ? (mc.hasSingleplayerServer() ? "Singleplayer" : null) : server.ip;
		}));
		hud(new KeystrokesHud());
		hud(new ArmorHud());

		// Visual
		motionBlur = add(new MotionBlurModule());
		crosshair = add(new CrosshairModule());
		blockOutline = add(new BlockOutlineModule());
		fullbright = add(new SimpleModule("fullbright", "Fullbright", "See clearly in the dark", Category.VISUAL, false));
		lowFire = add(new LowFireModule());
		noHurtCam = add(new SimpleModule("nohurtcam", "No Hurt Cam", "No screen shake when you take damage", Category.VISUAL, false));
		noPumpkin = add(new SimpleModule("nopumpkin", "No Pumpkin Overlay", "Hide the carved pumpkin view blocker", Category.VISUAL, true));
		clearWeather = add(new SimpleModule("clearweather", "Clear Weather", "Hide rain and storms (client-side)", Category.VISUAL, false));

		// Performance
		entityCulling = add(new EntityCullingModule());
		blockEntityCulling = add(new BlockEntityCullingModule());
		particles = add(new ParticleLimiterModule());
		dynamicFps = add(new DynamicFpsModule());

		// Utility
		zoom = add(new ZoomModule());
		add(new ToggleSprintModule());
		add(new ToggleSneakModule());

		icons();
		load();
	}

	/** Short monogram shown large on each module's card in the menu. */
	private static void icons() {
		String[][] map = {
			{"fps", "FPS"}, {"cps", "CPS"}, {"coords", "XYZ"}, {"direction", "N"}, {"ping", "MS"},
			{"speed", "m/s"}, {"clock", "12:00"}, {"memory", "RAM"}, {"renderer", "API"}, {"potions", "FX"},
			{"reach", "3.0"}, {"combo", "x3"}, {"server", "IP"}, {"keystrokes", "WASD"}, {"armor", "ARM"},
			{"motionblur", "MB"}, {"crosshair", "+"}, {"blockoutline", "[ ]"}, {"fullbright", "LUX"},
			{"lowfire", "FIRE"}, {"nohurtcam", "CAM"}, {"nopumpkin", "PMK"}, {"clearweather", "SKY"},
			{"entityculling", "EC"}, {"beculling", "BEC"}, {"particles", "PTX"}, {"dynamicfps", "DFPS"},
			{"zoom", "ZM"}, {"togglesprint", "SPR"}, {"togglesneak", "SNK"},
		};
		for (String[] e : map) for (Module m : MODULES) if (m.id.equals(e[0])) m.icon = e[1];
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
		CombatTracker.tick();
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
