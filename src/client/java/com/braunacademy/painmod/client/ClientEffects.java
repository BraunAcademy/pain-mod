package com.braunacademy.painmod.client;

import com.braunacademy.painmod.network.ClientEffectPayload.Effect;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.Minecraft;

/** Keeps track of which on-screen effects are running. */
public final class ClientEffects {
	private record Span(long startedAt, long endsAt) { }

	private static final Map<Effect, Span> RUNNING = new EnumMap<>(Effect.class);

	private ClientEffects() { }

	static void start(Effect effect, int durationMillis) {
		if (effect.turnsPicture()) {
			RUNNING.keySet().removeIf(Effect::turnsPicture);
		}
		long now = System.currentTimeMillis();
		RUNNING.put(effect, new Span(now, now + durationMillis));
	}

	public static void stopAll() {
		RUNNING.clear();
	}

	public static boolean active(Effect effect) {
		Span span = RUNNING.get(effect);
		return span != null && System.currentTimeMillis() < span.endsAt;
	}

	/** How far along a running effect is, from 0 to 1. */
	static double progress(Effect effect) {
		Span span = RUNNING.get(effect);
		return (double) (System.currentTimeMillis() - span.startedAt) / (span.endsAt - span.startedAt);
	}

	/** The effect that is turning the picture, or null. Menus outside a world are never turned. */
	public static Effect pictureTurn() {
		if (Minecraft.getInstance().level == null) {
			return null;
		}
		for (Effect effect : RUNNING.keySet()) {
			if (effect.turnsPicture() && active(effect)) {
				return effect;
			}
		}
		return null;
	}
}
