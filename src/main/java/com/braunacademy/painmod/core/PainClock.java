package com.braunacademy.painmod.core;

/**
 * Decides when to announce and when to fire events. Works in real milliseconds rather than ticks, because one of the
 * events changes the tick rate. The server does not tick while the game is paused, so long gaps are capped and a
 * pause does not count towards the next event.
 */
public final class PainClock {
	public static final long WARNING_MILLIS = 3000;
	private static final long MAX_STEP_MILLIS = 500;

	public enum Signal { NONE, COUNTDOWN, FIRE }

	private long elapsed;
	private int lastSecondShown;

	/** Advances the clock. COUNTDOWN is returned once for each second of the warning. */
	public Signal advance(long deltaMillis, long intervalMillis) {
		elapsed += Math.clamp(deltaMillis, 0, MAX_STEP_MILLIS);
		long remaining = intervalMillis - elapsed;
		// If the interval was just made shorter, still give the full warning.
		if (lastSecondShown == 0 && remaining < WARNING_MILLIS - MAX_STEP_MILLIS) {
			elapsed = intervalMillis - WARNING_MILLIS;
			remaining = WARNING_MILLIS;
		}
		if (remaining <= 0) {
			reset();
			return Signal.FIRE;
		}
		if (remaining <= WARNING_MILLIS) {
			int second = (int) ((remaining + 999) / 1000);
			if (second != lastSecondShown) {
				lastSecondShown = second;
				return Signal.COUNTDOWN;
			}
		} else {
			lastSecondShown = 0;
		}
		return Signal.NONE;
	}

	/** Seconds left in the current warning, or 0 when no warning is showing. */
	public int secondsLeft() {
		return lastSecondShown;
	}

	public void reset() {
		elapsed = 0;
		lastSecondShown = 0;
	}
}
