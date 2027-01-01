package com.braunacademy.painmod.core;

import java.util.Arrays;
import java.util.List;

/** How often a random event happens. */
public enum PainLevel {
	DISTRACTIVE("distractive", 120),
	IRRITATING("irritating", 60),
	ANNOYING("annoying", 45),
	AGGRAVATING("aggravating", 30),
	INFURIATING("infuriating", 15),
	PAIN("pain", 10),
	/** The time is set by the player with /pain every. */
	CUSTOM("custom", 0);

	public static final int MIN_CUSTOM_SECONDS = 5;
	public static final int MAX_CUSTOM_SECONDS = 86_400;

	private final String id;
	private final int seconds;

	PainLevel(String id, int seconds) {
		this.id = id;
		this.seconds = seconds;
	}

	public String id() {
		return id;
	}

	/** Seconds between events. The custom time only matters for CUSTOM. */
	public int seconds(int customSeconds) {
		return this == CUSTOM ? customSeconds : seconds;
	}

	/** The levels that can be picked from a list, which is all but CUSTOM. */
	public static List<PainLevel> presets() {
		return Arrays.stream(values()).filter(level -> level != CUSTOM).toList();
	}

	/** The name used in the /gamerule command. */
	@Override
	public String toString() {
		return id;
	}
}
