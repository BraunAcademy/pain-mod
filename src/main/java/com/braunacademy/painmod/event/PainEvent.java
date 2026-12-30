package com.braunacademy.painmod.event;

import java.util.Random;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Something annoying. Add new ones to {@link PainEvents#ALL}. */
public interface PainEvent {
	String id();

	/** False when the event would do nothing to this player, such as swapping items with an empty inventory. */
	default boolean affects(ServerPlayer player) {
		return true;
	}

	/** Called once for each affected player. */
	void hit(ServerPlayer player, PainDirector director, Random random);

	default Component displayName() {
		return Component.translatable("pain-mod.event." + id());
	}
}
