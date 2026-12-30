package com.braunacademy.painmod.core;

/** How often a random event happens. */
public enum PainLevel {
	DISTRACTIVE("distractive", 300),
	IRRITATING("irritating", 180),
	ANNOYING("annoying", 120),
	AGGRAVATING("aggravating", 60),
	INFURIATING("infuriating", 30);

	private final String id;
	private final int seconds;

	PainLevel(String id, int seconds) {
		this.id = id;
		this.seconds = seconds;
	}

	public String id() {
		return id;
	}

	public int seconds() {
		return seconds;
	}

	public long intervalMillis() {
		return seconds * 1000L;
	}

	/** The name used in the /gamerule command. */
	@Override
	public String toString() {
		return id;
	}
}
