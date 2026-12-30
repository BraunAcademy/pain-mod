package com.braunacademy.painmod.event;

import com.braunacademy.painmod.network.ClientEffectPayload;
import com.braunacademy.painmod.network.ClientEffectPayload.Effect;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BundleContents;

/** The list of events the mod picks from. */
public final class PainEvents {
	private static final int AXES = 36;
	private static final float SLOW_TICK_RATE = 4;
	private static final int SLOW_MILLIS = 20_000;
	private static final int BEES_MILLIS = 10_000;
	private static final int REVERSED_MILLIS = 20_000;
	private static final int SLIPPERY_MILLIS = 20_000;
	private static final int SLIPPERY_EVERY_MILLIS = 1000;

	public static final PainEvent SHUFFLE_INVENTORY =
		event("shuffle_inventory", PainEvents::hasItems, (player, director, random) -> shuffle(player, random));
	public static final PainEvent WOODEN_AXES =
		event("wooden_axes", player -> true, (player, director, random) -> dropAxes(player));
	public static final PainEvent BEES = clientEvent("bees", Effect.BEES, BEES_MILLIS);
	public static final PainEvent SLOW_MOTION =
		event("slow_motion", player -> true, (player, director, random) -> slowDown(director));
	public static final PainEvent BUNDLES =
		event("bundles", PainEvents::hasItems, (player, director, random) -> bundleUp(player));
	public static final PainEvent DROP_HOTBAR =
		event("drop_hotbar", PainEvents::hasHotbarItems, (player, director, random) -> dropHotbar(player));
	public static final PainEvent ITEM_SWAP =
		event("item_swap", ItemSwap::canSwap, (player, director, random) -> ItemSwap.swap(player, random));
	public static final PainEvent CHORES = clientEvent("chores", Effect.CHORES, 0);
	public static final PainEvent REVERSED_CONTROLS =
		clientEvent("reversed_controls", Effect.REVERSED_CONTROLS, REVERSED_MILLIS);
	public static final PainEvent SLIPPERY_HOTBAR =
		event("slippery_hotbar", player -> true, (player, director, random) ->
			director.addLasting(new SlipperyHotbar(player, random)));

	public static final List<PainEvent> ALL = List.of(SHUFFLE_INVENTORY, WOODEN_AXES, BEES, SLOW_MOTION, BUNDLES,
		DROP_HOTBAR, ITEM_SWAP, CHORES, REVERSED_CONTROLS, SLIPPERY_HOTBAR);

	private PainEvents() { }

	private interface Action {
		void run(ServerPlayer player, PainDirector director, Random random);
	}

	private record SimpleEvent(String id, Predicate<ServerPlayer> condition, Action action) implements PainEvent {
		@Override
		public boolean affects(ServerPlayer player) {
			return condition.test(player);
		}

		@Override
		public void hit(ServerPlayer player, PainDirector director, Random random) {
			action.run(player, director, random);
		}
	}

	private static PainEvent event(String id, Predicate<ServerPlayer> condition, Action action) {
		return new SimpleEvent(id, condition, action);
	}

	private static PainEvent clientEvent(String id, Effect effect, int durationMillis) {
		return event(id, player -> true, (player, director, random) ->
			ServerPlayNetworking.send(player, new ClientEffectPayload(effect, durationMillis)));
	}

	private static boolean hasItems(ServerPlayer player) {
		return player.getInventory().getNonEquipmentItems().stream().anyMatch(stack -> !stack.isEmpty());
	}

	private static boolean hasHotbarItems(ServerPlayer player) {
		return player.getInventory().getNonEquipmentItems().subList(0, Inventory.SELECTION_SIZE).stream()
			.anyMatch(stack -> !stack.isEmpty());
	}

	private static void shuffle(ServerPlayer player, Random random) {
		Inventory inventory = player.getInventory();
		List<ItemStack> stacks = new ArrayList<>(inventory.getNonEquipmentItems());
		Collections.shuffle(stacks, random);
		for (int slot = 0; slot < stacks.size(); slot++) {
			inventory.setItem(slot, stacks.get(slot));
		}
	}

	private static void dropAxes(ServerPlayer player) {
		for (int i = 0; i < AXES; i++) {
			ItemEntity axe = new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(),
				new ItemStack(Items.WOODEN_AXE));
			axe.setNoPickUpDelay();
			player.level().addFreshEntity(axe);
		}
	}

	private static void slowDown(PainDirector director) {
		// The tick rate belongs to the whole server, so only the first affected player starts it.
		if (!director.hasLasting(SlowMotion.class)) {
			director.addLasting(new SlowMotion(director));
		}
	}

	private static void bundleUp(ServerPlayer player) {
		ItemSwap.restoreAll(player);
		Inventory inventory = player.getInventory();
		for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (stack.isEmpty() || stack.has(DataComponents.BUNDLE_CONTENTS)) {
				continue;
			}
			BundleContents.Mutable contents = new BundleContents.Mutable();
			// Some items, such as shulker boxes, cannot go in a bundle and are left alone.
			if (contents.tryInsert(stack.copy()) == stack.getCount()) {
				ItemStack bundle = new ItemStack(Items.BUNDLE);
				bundle.set(DataComponents.BUNDLE_CONTENTS, contents.toImmutable());
				inventory.setItem(slot, bundle);
			}
		}
	}

	private static void dropHotbar(ServerPlayer player) {
		Inventory inventory = player.getInventory();
		for (int slot = 0; slot < Inventory.SELECTION_SIZE; slot++) {
			ItemStack stack = inventory.removeItemNoUpdate(slot);
			if (!stack.isEmpty()) {
				player.drop(stack, true, Prediction.SERVER_ONLY);
			}
		}
	}

	private static final class SlowMotion implements PainDirector.LastingEffect {
		private final PainDirector director;
		private final float normalRate;
		private final long endsAt = System.currentTimeMillis() + SLOW_MILLIS;

		SlowMotion(PainDirector director) {
			this.director = director;
			this.normalRate = director.server().tickRateManager().tickrate();
			director.server().tickRateManager().setTickRate(SLOW_TICK_RATE);
		}

		@Override
		public boolean tick(long now) {
			return now < endsAt;
		}

		@Override
		public void end() {
			director.server().tickRateManager().setTickRate(normalRate);
		}
	}

	private static final class SlipperyHotbar implements PainDirector.LastingEffect {
		private final ServerPlayer player;
		private final Random random;
		private final long endsAt = System.currentTimeMillis() + SLIPPERY_MILLIS;
		private long nextSlip;

		SlipperyHotbar(ServerPlayer player, Random random) {
			this.player = player;
			this.random = random;
		}

		@Override
		public boolean tick(long now) {
			if (now >= endsAt || player.hasDisconnected() || !player.isAlive()) {
				return false;
			}
			if (now >= nextSlip) {
				nextSlip = now + SLIPPERY_EVERY_MILLIS;
				Inventory inventory = player.getInventory();
				int slot = (inventory.getSelectedSlot() + 1 + random.nextInt(Inventory.SELECTION_SIZE - 1))
					% Inventory.SELECTION_SIZE;
				inventory.setSelectedSlot(slot);
				player.connection.send(new ClientboundSetHeldSlotPacket(slot));
			}
			return true;
		}

		@Override
		public void end() { }
	}
}
