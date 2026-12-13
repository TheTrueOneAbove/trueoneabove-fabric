package dev.monolith.gui;

/**
 * A value that glides toward a target with exponential ease-out. Based on real
 * time, so it feels the same at 30 FPS on a phone and 300 FPS on a gaming PC.
 */
public final class Anim {
	private float value, target;
	private final float speed;
	private long last = System.nanoTime();

	/** @param speed higher = snappier. 14 is about a 200 ms settle, like OneClient's UI. */
	public Anim(float initial, float speed) {
		this.value = this.target = initial;
		this.speed = speed;
	}

	public Anim(float initial) {
		this(initial, 14f);
	}

	public float get() {
		long now = System.nanoTime();
		float dt = Math.min(0.1f, (now - last) / 1_000_000_000f);
		last = now;
		value += (target - value) * (1f - (float) Math.exp(-speed * dt));
		if (Math.abs(target - value) < 0.0005f) value = target;
		return value;
	}

	public float to(float target) {
		this.target = target;
		return get();
	}

	public float to(boolean on) {
		return to(on ? 1f : 0f);
	}

	public void snap(float v) {
		value = target = v;
		last = System.nanoTime();
	}

	public float target() {
		return target;
	}

	public boolean settled() {
		return value == target;
	}
}
