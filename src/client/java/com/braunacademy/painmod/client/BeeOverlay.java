package com.braunacademy.painmod.client;

import com.braunacademy.painmod.PainMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;

/** Covers the whole screen with a wriggling wall of bees. */
final class BeeOverlay {
	private static final Identifier TEXTURE = PainMod.id("textures/gui/bee.png");
	private static final int BEE_SIZE = 32;
	private static final int SPACING = 24;
	private static final int FRAMES = 2;
	private static final int BACKGROUND = 0xFFE8A317;
	private static final int BUZZ_EVERY_TICKS = 30;

	private static long endsAt;
	private static int ticksUntilBuzz;

	private BeeOverlay() { }

	static void start(int durationMillis) {
		endsAt = System.currentTimeMillis() + durationMillis;
		ticksUntilBuzz = 0;
	}

	static void stop() {
		endsAt = 0;
	}

	static boolean active() {
		return System.currentTimeMillis() < endsAt;
	}

	static void tick(Minecraft client) {
		if (active() && --ticksUntilBuzz <= 0) {
			ticksUntilBuzz = BUZZ_EVERY_TICKS;
			PainModClient.playSound(client, SoundEvents.BEE_LOOP_AGGRESSIVE);
		}
	}

	static void draw(GuiGraphicsExtractor graphics) {
		if (!active()) {
			return;
		}
		graphics.nextStratum();
		graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), BACKGROUND);
		double seconds = System.currentTimeMillis() % 1_000_000 / 1000.0;
		int frame = (int) (seconds * 16) % FRAMES;
		int bee = 0;
		for (int y = -BEE_SIZE; y < graphics.guiHeight() + BEE_SIZE; y += SPACING) {
			for (int x = -BEE_SIZE; x < graphics.guiWidth() + BEE_SIZE; x += SPACING) {
				// Each bee circles at its own speed, so they don't move as one block.
				double phase = bee * 2.4;
				double speed = 4 + bee % 5;
				int drawX = x + (int) (Math.sin(seconds * speed + phase) * 8);
				int drawY = y + (int) (Math.cos(seconds * (speed + 1) + phase) * 8);
				int beeFrame = (frame + bee) % FRAMES;
				graphics.blit(GuiPipeline.TEXTURED, TEXTURE, drawX, drawY, 0, beeFrame * BEE_SIZE, BEE_SIZE, BEE_SIZE,
					BEE_SIZE, BEE_SIZE * FRAMES);
				bee++;
			}
		}
	}
}
