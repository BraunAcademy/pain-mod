package com.braunacademy.painmod.client;

import com.braunacademy.painmod.PainMod;
import com.braunacademy.painmod.network.ClientEffectPayload;
import com.braunacademy.painmod.network.LevelPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

public class PainModClient implements ClientModInitializer {
	private static LevelPayload worldLevel =
		new LevelPayload(PainMod.PAIN_LEVEL.defaultValue(), PainMod.CUSTOM_SECONDS.defaultValue());

	/** The level of the world being played, as last told by the server. */
	public static LevelPayload worldLevel() {
		return worldLevel;
	}

	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(LevelPayload.TYPE, (payload, context) -> worldLevel = payload);
		ClientPlayNetworking.registerGlobalReceiver(ClientEffectPayload.TYPE,
			(payload, context) -> start(payload, context.client()));
		ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> {
			ClientEffects.stopAll();
		});

		ClientTickEvents.END_CLIENT_TICK.register(BeeOverlay::tick);
		// The HUD is drawn under menus, so the overlays are also drawn on top of any open menu.
		HudElementRegistry.addLast(PainMod.id("overlays"), PainModClient::drawOverlays);
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) ->
			ScreenEvents.afterExtract(screen).register((shown, graphics) -> drawOverlays(graphics)));
	}

	private static void drawOverlays(GuiGraphicsExtractor graphics) {
		BeeOverlay.draw(graphics);
		DarknessOverlay.draw(graphics);
	}

	static void playSound(Minecraft client, SoundEvent sound, float volume) {
		client.getSoundManager().play(
			SimpleSoundInstance.forUI(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), 1.0F, volume));
	}

	private static void start(ClientEffectPayload payload, Minecraft client) {
		switch (payload.effect()) {
			case CHORES -> openScreen(client, new ChoreScreen());
			case POPUPS -> openScreen(client, new PopupsScreen());
			default -> ClientEffects.start(payload.effect(), payload.durationMillis());
		}
	}

	/** Never replaces busywork that isn't finished, or the next event would be a way out of it. */
	private static void openScreen(Minecraft client, Screen screen) {
		if (!(client.gui.screen() instanceof ChoreScreen || client.gui.screen() instanceof PopupsScreen)) {
			client.gui.setScreen(screen);
		}
	}
}
