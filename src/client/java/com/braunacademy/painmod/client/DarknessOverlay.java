package com.braunacademy.painmod.client;

import com.braunacademy.painmod.network.ClientEffectPayload.Effect;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Fades everything to black and back. */
final class DarknessOverlay {
	private DarknessOverlay() { }

	static void draw(GuiGraphicsExtractor graphics) {
		if (ClientEffects.active(Effect.DARKNESS)) {
			// Slightly over 1 at the peak, so it stays fully black for a moment.
			double darkness = Math.min(1, Math.sin(ClientEffects.progress(Effect.DARKNESS) * Math.PI) * 1.05);
			graphics.nextStratum();
			graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), (int) Math.round(darkness * 255) << 24);
		}
	}
}
