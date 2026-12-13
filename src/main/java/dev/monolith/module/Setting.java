package dev.monolith.module;

/** A numeric setting. Booleans are settings with min 0, max 1, step 1. */
public class Setting {
	public final String id;
	public final String name;
	public final double min, max, step;
	private double value;

	public Setting(String id, String name, double def, double min, double max, double step) {
		this.id = id;
		this.name = name;
		this.value = def;
		this.min = min;
		this.max = max;
		this.step = step;
	}

	public static Setting bool(String id, String name, boolean def) {
		return new Setting(id, name, def ? 1 : 0, 0, 1, 1);
	}

	public boolean isBoolean() {
		return min == 0 && max == 1 && step == 1;
	}

	public double get() {
		return value;
	}

	public int getInt() {
		return (int) Math.round(value);
	}

	public boolean on() {
		return value >= 0.5;
	}

	public void set(double v) {
		v = Math.round(v / step) * step;
		value = Math.max(min, Math.min(max, v));
	}

	public String display() {
		if (isBoolean()) return on() ? "ON" : "OFF";
		return step >= 1 ? String.valueOf(getInt()) : String.format("%.1f", value);
	}
}
