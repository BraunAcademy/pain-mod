package com.braunacademy.painmod;

import com.braunacademy.painmod.core.PainLevel;
import com.braunacademy.painmod.event.PainEvent;
import com.braunacademy.painmod.event.PainEvents;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

/**
 * /pain shows the current setting, /pain level and /pain every change it, and /pain test starts one event. It has no
 * permission requirement, so it works in survival without cheats. Each use is checked instead.
 */
final class PainCommand {
	private PainCommand() { }

	static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		LiteralArgumentBuilder<CommandSourceStack> level = Commands.literal("level");
		for (PainLevel choice : PainLevel.presets()) {
			level.then(Commands.literal(choice.id()).executes(context -> setLevel(context.getSource(), choice)));
		}
		LiteralArgumentBuilder<CommandSourceStack> test = Commands.literal("test");
		for (PainEvent event : PainEvents.ALL) {
			test.then(Commands.literal(event.id()).executes(context -> test(context.getSource(), event)));
		}
		dispatcher.register(Commands.literal("pain")
			.executes(context -> show(context.getSource()))
			.then(level)
			.then(Commands.literal("every").then(
				Commands.argument("seconds",
						IntegerArgument.integer(PainLevel.MIN_CUSTOM_SECONDS, PainLevel.MAX_CUSTOM_SECONDS))
					.executes(context -> setSeconds(context.getSource(), IntegerArgument.getInteger(context, "seconds")))))
			.then(test));
	}

	private static int show(CommandSourceStack source) {
		MinecraftServer server = source.getServer();
		PainLevel level = PainMod.level(server);
		source.sendSuccess(() -> Component.translatable("pain-mod.command.show",
			Component.translatable(PainMod.PAIN_LEVEL.getDescriptionId() + "." + level.name()), PainMod.seconds(server)), false);
		return PainMod.seconds(server);
	}

	private static int setLevel(CommandSourceStack source, PainLevel level) {
		if (!allowed(source)) {
			return 0;
		}
		source.getServer().getGameRules().set(PainMod.PAIN_LEVEL, level, source.getServer());
		return show(source);
	}

	private static int setSeconds(CommandSourceStack source, int seconds) {
		if (!allowed(source)) {
			return 0;
		}
		source.getServer().getGameRules().set(PainMod.CUSTOM_SECONDS, seconds, source.getServer());
		return setLevel(source, PainLevel.CUSTOM);
	}

	private static int test(CommandSourceStack source, PainEvent event) throws CommandSyntaxException {
		if (!allowed(source)) {
			return 0;
		}
		ServerPlayer player = source.getPlayerOrException();
		if (PainMod.director() == null || !PainMod.director().hit(event, player)) {
			source.sendFailure(Component.translatable("pain-mod.command.no_effect", event.displayName()));
			return 0;
		}
		return 1;
	}

	private static boolean allowed(CommandSourceStack source) {
		ServerPlayer player = source.getPlayer();
		boolean allowed = player == null ? source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)
			: PainMod.canChangeLevel(source.getServer(), player);
		if (!allowed) {
			source.sendFailure(Component.translatable("pain-mod.level.no_permission"));
		}
		return allowed;
	}
}
