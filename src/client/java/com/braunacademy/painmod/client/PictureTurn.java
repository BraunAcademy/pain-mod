package com.braunacademy.painmod.client;

import com.braunacademy.painmod.PainMod;
import com.braunacademy.painmod.network.ClientEffectPayload.Effect;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/**
 * Turns the finished picture, menus included, with the shader in shaders/post/turn.fsh. The mouse position goes through
 * the same turn, so clicking on a button still clicks that button.
 */
public final class PictureTurn {
	private static final Identifier UPSIDE_DOWN = PainMod.id("upside_down");
	private static final Identifier SIDEWAYS = PainMod.id("sideways");
	private static final Identifier SPINNING = PainMod.id("spinning");
	/** Must match SPIN_TICKS in the shader. */
	private static final double SPIN_TICKS = 160;

	public record Point(double x, double y) { }

	private PictureTurn() { }

	public static Identifier shader(Effect effect) {
		return switch (effect) {
			case UPSIDE_DOWN -> UPSIDE_DOWN;
			case SIDEWAYS -> SIDEWAYS;
			default -> SPINNING;
		};
	}

	/** Finds what is shown at a point of the turned picture. Positions are measured from the top left. */
	public static Point sourceOf(double x, double y, double width, double height) {
		Effect effect = ClientEffects.pictureTurn();
		if (effect == null) {
			return new Point(x, y);
		}
		return switch (effect) {
			case UPSIDE_DOWN -> new Point(width - x, height - y);
			case SIDEWAYS -> new Point((1 - y / height) * width, x / width * height);
			default -> {
				double angle = spinAngle();
				double dx = x - width / 2;
				double dy = y - height / 2;
				yield new Point(width / 2 + dx * Math.cos(angle) + dy * Math.sin(angle),
					height / 2 - dx * Math.sin(angle) + dy * Math.cos(angle));
			}
		};
	}

	private static double spinAngle() {
		Minecraft client = Minecraft.getInstance();
		double ticks = client.level.getGameTime() % 24000 + client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		return ticks / SPIN_TICKS * Math.PI * 2;
	}
}
