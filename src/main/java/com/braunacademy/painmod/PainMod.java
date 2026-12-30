package com.braunacademy.painmod;

import com.braunacademy.painmod.core.PainLevel;
import com.braunacademy.painmod.event.ItemSwap;
import com.braunacademy.painmod.event.PainDirector;
import com.braunacademy.painmod.network.ClientEffectPayload;
import com.braunacademy.painmod.network.LevelPayload;
import com.braunacademy.painmod.network.SetLevelPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PainMod implements ModInitializer {
	public static final String MOD_ID = "pain-mod";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	/** The chosen level is a game rule, so Minecraft saves it with the world. */
	public static final GameRule<PainLevel> PAIN_LEVEL = GameRuleBuilder.forEnum(PainLevel.ANNOYING)
		.category(GameRuleCategory.MISC)
		.buildAndRegister(id("pain_level"));

	/** Null while no world is running. */
	private static PainDirector director;

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	public static PainDirector director() {
		return director;
	}

	public static PainLevel level(MinecraftServer server) {
		return server.getGameRules().get(PAIN_LEVEL);
	}

	@Override
	public void onInitialize() {
		ItemSwap.register();
		PayloadTypeRegistry.clientboundPlay().register(ClientEffectPayload.TYPE, ClientEffectPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(LevelPayload.TYPE, LevelPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SetLevelPayload.TYPE, SetLevelPayload.CODEC);

		ServerLifecycleEvents.SERVER_STARTED.register(server -> director = new PainDirector(server));
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			if (director != null) {
				director.stop();
				director = null;
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (director != null) {
				director.tick();
			}
		});

		ServerPlayConnectionEvents.JOIN.register((listener, sender, server) ->
			ServerPlayNetworking.send(listener.player, new LevelPayload(level(server))));
		GameRuleEvents.changeCallback(PAIN_LEVEL).register((level, server) -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				ServerPlayNetworking.send(player, new LevelPayload(level));
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(SetLevelPayload.TYPE, (payload, context) -> {
			if (canChangeLevel(context.server(), context.player())) {
				context.server().getGameRules().set(PAIN_LEVEL, payload.level(), context.server());
			}
		});
	}

	private static boolean canChangeLevel(MinecraftServer server, ServerPlayer player) {
		return server.isSingleplayerOwner(player.nameAndId())
			|| player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
	}
}
