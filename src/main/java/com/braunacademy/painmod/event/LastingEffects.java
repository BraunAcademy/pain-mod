package com.braunacademy.painmod.event;

import com.braunacademy.painmod.PainMod;
import java.util.Random;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.phys.Vec3;

/** The events that keep going on the server for a while. They use real time, so they last as long at any game speed. */
final class LastingEffects {
	private LastingEffects() { }

	static final class TickRate implements PainDirector.LastingEffect {
		private final MinecraftServer server;
		private final float normalRate;
		private final long endsAt;

		TickRate(MinecraftServer server, float rate, int durationMillis) {
			this.server = server;
			this.normalRate = server.tickRateManager().tickrate();
			this.endsAt = System.currentTimeMillis() + durationMillis;
			server.tickRateManager().setTickRate(rate);
		}

		@Override
		public boolean tick(long now) {
			return now < endsAt;
		}

		@Override
		public void end() {
			server.tickRateManager().setTickRate(normalRate);
		}
	}

	/** Does something to one player over and over until the time is up, or until they die or leave. */
	private abstract static class Repeating implements PainDirector.LastingEffect {
		protected final ServerPlayer player;
		protected final Random random;
		private final int everyMillis;
		private final long endsAt;
		private long next;

		Repeating(ServerPlayer player, Random random, int everyMillis, int durationMillis) {
			this.player = player;
			this.random = random;
			this.everyMillis = everyMillis;
			this.endsAt = System.currentTimeMillis() + durationMillis;
		}

		@Override
		public final boolean tick(long now) {
			if (now >= endsAt || player.hasDisconnected() || !player.isAlive()) {
				return false;
			}
			if (now >= next) {
				next = now + everyMillis;
				repeat();
			}
			return true;
		}

		protected abstract void repeat();

		@Override
		public void end() { }
	}

	static final class SlipperyHotbar extends Repeating {
		SlipperyHotbar(ServerPlayer player, Random random, int durationMillis) {
			super(player, random, 1000, durationMillis);
		}

		@Override
		protected void repeat() {
			Inventory inventory = player.getInventory();
			int slot = (inventory.getSelectedSlot() + 1 + random.nextInt(Inventory.SELECTION_SIZE - 1))
				% Inventory.SELECTION_SIZE;
			inventory.setSelectedSlot(slot);
			player.connection.send(new ClientboundSetHeldSlotPacket(slot));
		}
	}

	static final class Hiccups extends Repeating {
		Hiccups(ServerPlayer player, Random random, int durationMillis) {
			super(player, random, 2000, durationMillis);
		}

		@Override
		protected void repeat() {
			double angle = random.nextDouble() * Math.PI * 2;
			player.setDeltaMovement(Math.cos(angle) * 0.25, 0.42, Math.sin(angle) * 0.25);
			player.connection.send(new ClientboundSetEntityMotionPacket(player));
		}
	}

	static final class CreeperNoises extends Repeating {
		CreeperNoises(ServerPlayer player, Random random, int durationMillis) {
			super(player, random, 4000, durationMillis);
		}

		@Override
		protected void repeat() {
			Vec3 behind = player.getEyePosition().subtract(player.getLookAngle().scale(2));
			player.connection.send(new ClientboundSoundPacket(
				BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.CREEPER_PRIMED), SoundSource.HOSTILE,
				behind.x, behind.y, behind.z, 1.0F, 0.5F, random.nextLong()));
		}
	}

	static final class Tiny implements PainDirector.LastingEffect {
		private static final Identifier MODIFIER = PainMod.id("tiny");
		private static final double SCALE = 0.2;

		private final ServerPlayer player;
		private final long endsAt;

		Tiny(ServerPlayer player, int durationMillis) {
			this.player = player;
			this.endsAt = System.currentTimeMillis() + durationMillis;
			// A transient modifier isn't saved, so nobody stays tiny after leaving.
			scale().addOrUpdateTransientModifier(
				new AttributeModifier(MODIFIER, SCALE - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}

		private AttributeInstance scale() {
			return player.getAttribute(Attributes.SCALE);
		}

		boolean isFor(ServerPlayer other) {
			return player == other;
		}

		@Override
		public boolean tick(long now) {
			return now < endsAt && !player.hasDisconnected() && player.isAlive();
		}

		@Override
		public void end() {
			scale().removeModifier(MODIFIER);
		}
	}
}
