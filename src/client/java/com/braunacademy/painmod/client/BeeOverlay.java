package com.braunacademy.painmod.client;

import com.braunacademy.painmod.PainMod;
import com.braunacademy.painmod.network.ClientEffectPayload.Effect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;

/** Covers the screen with a see-through swarm of bees. */
final class BeeOverlay {
	private static final Identifier TEXTURE = PainMod.id("textures/gui/bee.png");
	private static final int BEE_SIZE = 32;
	private static final int SPACING = 36;
	private static final int FRAMES = 2;
	/** White with some transparency, so the game shows through the bees. */
	private static final int TINT = 0xB0FFFFFF;
	private static final float VOLUME = 0.2F;
	private static final int BUZZ_EVERY_TICKS = 30;

	private static int ticksUntilBuzz;

	private BeeOverlay() { }

	static void tick(Minecraft client) {
		if (ClientEffects.active(Effect.BEES) && --ticksUntilBuzz <= 0) {
			ticksUntilBuzz = BUZZ_EVERY_TICKS;
			PainModClient.playSound(client, SoundEvents.BEE_LOOP_AGGRESSIVE, VOLUME);
		}
	}

	static void draw(GuiGraphicsExtractor graphics) {
		if (!ClientEffects.active(Effect.BEES)) {
			return;
		}
		graphics.nextStratum();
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
					BEE_SIZE, BEE_SIZE * FRAMES, TINT);
				bee++;
			}
		}
	}
}
