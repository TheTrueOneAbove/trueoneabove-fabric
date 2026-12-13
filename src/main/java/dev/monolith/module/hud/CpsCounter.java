package dev.monolith.module.hud;

import java.util.ArrayDeque;
import java.util.Deque;

/** Counts mouse clicks in the last second. Fed from MouseHandlerMixin. */
public final class CpsCounter {
	private static final Deque<Long> LEFT = new ArrayDeque<>();
	private static final Deque<Long> RIGHT = new ArrayDeque<>();

	private CpsCounter() {}

	public static synchronized void click(boolean left) {
		(left ? LEFT : RIGHT).addLast(System.currentTimeMillis());
	}

	public static synchronized int left() {
		return count(LEFT);
	}

	public static synchronized int right() {
		return count(RIGHT);
	}

	private static int count(Deque<Long> q) {
		long cutoff = System.currentTimeMillis() - 1000;
		while (!q.isEmpty() && q.peekFirst() < cutoff) q.pollFirst();
		return q.size();
	}
}
