package com.braunacademy.painmod.client;

import com.braunacademy.painmod.PainMod;
import com.braunacademy.painmod.core.PainLevel;
import com.braunacademy.painmod.network.ClientEffectPayload;
import com.braunacademy.painmod.network.LevelPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

public class PainModClient implements ClientModInitializer {
	private static PainLevel worldLevel = PainMod.PAIN_LEVEL.defaultValue();
	private static long controlsReversedUntil;

	/** The level of the world being played, as last told by the server. */
	public static PainLevel worldLevel() {
		return worldLevel;
	}

	public static boolean controlsReversed() {
		return System.currentTimeMillis() < controlsReversedUntil;
	}

	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(LevelPayload.TYPE, (payload, context) -> worldLevel = payload.level());
		ClientPlayNetworking.registerGlobalReceiver(ClientEffectPayload.TYPE,
			(payload, context) -> start(payload, context.client()));
		ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> {
			controlsReversedUntil = 0;
			BeeOverlay.stop();
		});

		ClientTickEvents.END_CLIENT_TICK.register(BeeOverlay::tick);
		// The HUD is drawn under menus, so the bees are also drawn on top of any open menu.
		HudElementRegistry.addLast(PainMod.id("bees"), BeeOverlay::draw);
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) ->
			ScreenEvents.afterExtract(screen).register((shown, graphics) -> BeeOverlay.draw(graphics)));
	}

	static void playSound(Minecraft client, SoundEvent sound) {
		client.getSoundManager().play(
			SimpleSoundInstance.forUI(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), 1.0F, 1.0F));
	}

	private static void start(ClientEffectPayload payload, Minecraft client) {
		switch (payload.effect()) {
			case BEES -> BeeOverlay.start(payload.durationMillis());
			case REVERSED_CONTROLS -> controlsReversedUntil = System.currentTimeMillis() + payload.durationMillis();
			case CHORES -> {
				if (!(client.gui.screen() instanceof ChoreScreen)) {
					client.gui.setScreen(new ChoreScreen());
				}
			}
		}
	}
}
