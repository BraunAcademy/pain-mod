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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BundleContents;

/** The list of events the mod picks from. */
public final class PainEvents {
	private static final int AXES = 36;
	private static final int LASTING_MILLIS = 20_000;
	private static final float SLOW_TICK_RATE = 4;
	private static final float FAST_TICK_RATE = 60;

	public static final PainEvent SHUFFLE_INVENTORY =
		instant("shuffle_inventory", PainEvents::hasItems, (player, director, random) -> shuffle(player, random));
	public static final PainEvent WOODEN_AXES =
		instant("wooden_axes", player -> true, (player, director, random) -> dropAxes(player));
	public static final PainEvent BUNDLES =
		instant("bundles", PainEvents::hasItems, (player, director, random) -> bundleUp(player));
	public static final PainEvent ITEM_SWAP =
		instant("item_swap", ItemSwap::canSwap, (player, director, random) -> ItemSwap.swap(player, random));

	public static final PainEvent SLOW_MOTION = tickRate("slow_motion", SLOW_TICK_RATE);
	public static final PainEvent FAST_FORWARD = tickRate("fast_forward", FAST_TICK_RATE);

	public static final PainEvent SLIPPERY_HOTBAR = lasting("slippery_hotbar", "slippery_hotbar",
		(player, director, random) -> director.addLasting(new LastingEffects.SlipperyHotbar(player, random, LASTING_MILLIS)));
	public static final PainEvent HICCUPS = lasting("hiccups", "hiccups",
		(player, director, random) -> director.addLasting(new LastingEffects.Hiccups(player, random, LASTING_MILLIS)));
	public static final PainEvent CREEPER_NOISES = lasting("creeper_noises", "creeper_noises",
		(player, director, random) -> director.addLasting(new LastingEffects.CreeperNoises(player, random, LASTING_MILLIS)));
	public static final PainEvent TINY = lasting("tiny", "tiny", (player, director, random) -> {
		director.endLasting(effect -> effect instanceof LastingEffects.Tiny tiny && tiny.isFor(player));
		director.addLasting(new LastingEffects.Tiny(player, LASTING_MILLIS));
	});

	public static final PainEvent BEES = onScreen("bees", Effect.BEES);
	public static final PainEvent DARKNESS = onScreen("darkness", Effect.DARKNESS);
	public static final PainEvent UPSIDE_DOWN = onScreen("upside_down", Effect.UPSIDE_DOWN);
	public static final PainEvent SIDEWAYS = onScreen("sideways", Effect.SIDEWAYS);
	public static final PainEvent SPINNING = onScreen("spinning", Effect.SPINNING);
	public static final PainEvent REVERSED_CONTROLS = onScreen("reversed_controls", Effect.REVERSED_CONTROLS);
	public static final PainEvent INVERTED_MOUSE = onScreen("inverted_mouse", Effect.INVERTED_MOUSE);
	public static final PainEvent ZOOM = onScreen("zoom", Effect.ZOOM);
	public static final PainEvent CHORES =
		instant("chores", player -> true, (player, director, random) -> send(player, Effect.CHORES, 0));
	public static final PainEvent POPUPS =
		instant("popups", player -> true, (player, director, random) -> send(player, Effect.POPUPS, 0));

	public static final List<PainEvent> ALL = List.of(SHUFFLE_INVENTORY, WOODEN_AXES, BUNDLES, ITEM_SWAP, SLOW_MOTION,
		FAST_FORWARD, SLIPPERY_HOTBAR, HICCUPS, CREEPER_NOISES, TINY, BEES, DARKNESS, UPSIDE_DOWN, SIDEWAYS, SPINNING,
		REVERSED_CONTROLS, INVERTED_MOUSE, ZOOM, CHORES, POPUPS);

	private PainEvents() { }

	private interface Action {
		void run(ServerPlayer player, PainDirector director, Random random);
	}

	private record SimpleEvent(String id, String group, int durationMillis, Predicate<ServerPlayer> condition,
			Action action) implements PainEvent {
		@Override
		public boolean affects(ServerPlayer player) {
			return condition.test(player);
		}

		@Override
		public void hit(ServerPlayer player, PainDirector director, Random random) {
			action.run(player, director, random);
		}
	}

	private static PainEvent instant(String id, Predicate<ServerPlayer> condition, Action action) {
		return new SimpleEvent(id, id, 0, condition, action);
	}

	private static PainEvent lasting(String id, String group, Action action) {
		return new SimpleEvent(id, group, LASTING_MILLIS, player -> true, action);
	}

	private static PainEvent onScreen(String id, Effect effect) {
		return lasting(id, effect.turnsPicture() ? "turned_picture" : id,
			(player, director, random) -> send(player, effect, LASTING_MILLIS));
	}

	/** The speed belongs to the whole server, so a new speed replaces the one before it. */
	private static PainEvent tickRate(String id, float rate) {
		return lasting(id, "tick_rate", (player, director, random) -> {
			director.endLasting(LastingEffects.TickRate.class::isInstance);
			director.addLasting(new LastingEffects.TickRate(director.server(), rate, LASTING_MILLIS));
			if (rate == FAST_TICK_RATE) {
				// Minecraft never runs a player's own game faster than normal, so theirs has to be told to.
				director.server().getPlayerList().getPlayers().forEach(each -> send(each, Effect.FAST_FORWARD, LASTING_MILLIS));
			}
		});
	}

	private static void send(ServerPlayer player, Effect effect, int durationMillis) {
		ServerPlayNetworking.send(player, new ClientEffectPayload(effect, durationMillis));
	}

	private static boolean hasItems(ServerPlayer player) {
		return player.getInventory().getNonEquipmentItems().stream().anyMatch(stack -> !stack.isEmpty());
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
}
