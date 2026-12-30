package com.braunacademy.painmod.event;

import com.braunacademy.painmod.PainMod;
import com.braunacademy.painmod.core.SwapPlan;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.BundleContents;

/**
 * Makes items look like one item and act like another for a minute. A swapped stack really is the item it acts like,
 * wearing the model and name of the item it looks like. The original is stored inside the stack, so it can be restored
 * wherever the stack ends up: when it is picked up, when its chest is opened, or after the game restarts.
 */
public final class ItemSwap {
	private static final long SWAP_MILLIS = 60_000;

	/** The item this stack really is, and when to turn it back. */
	public record Disguise(ItemStackTemplate original, long endsAt) {
		static final Codec<Disguise> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			ItemStackTemplate.CODEC.fieldOf("original").forGetter(Disguise::original),
			Codec.LONG.fieldOf("ends_at").forGetter(Disguise::endsAt)
		).apply(instance, Disguise::new));
		static final StreamCodec<RegistryFriendlyByteBuf, Disguise> STREAM_CODEC = StreamCodec.composite(
			ItemStackTemplate.STREAM_CODEC, Disguise::original,
			ByteBufCodecs.VAR_LONG, Disguise::endsAt,
			Disguise::new);
	}

	public static final DataComponentType<Disguise> DISGUISE = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE, PainMod.id("disguise"),
		DataComponentType.<Disguise>builder().persistent(Disguise.CODEC).networkSynchronized(Disguise.STREAM_CODEC).build());

	private ItemSwap() { }

	/** Loads this class while registries are still open. */
	public static void register() { }

	public static boolean canSwap(ServerPlayer player) {
		return groups(player).stream().anyMatch(group -> group.size() >= 2)
			&& swappableSlots().stream().noneMatch(slot -> player.getInventory().getItem(slot).has(DISGUISE));
	}

	public static void swap(ServerPlayer player, Random random) {
		Inventory inventory = player.getInventory();
		long endsAt = System.currentTimeMillis() + SWAP_MILLIS;
		for (Map<Item, ItemStack> group : groups(player)) {
			if (group.size() < 2) {
				continue;
			}
			SwapPlan<Item> plan = SwapPlan.create(List.copyOf(group.keySet()), random);
			for (int slot : swappableSlots()) {
				ItemStack stack = inventory.getItem(slot);
				if (!stack.has(DISGUISE) && group.containsKey(stack.getItem())) {
					inventory.setItem(slot, disguise(stack, group.get(plan.looksLike().get(stack.getItem())),
						group.get(plan.actsLike().get(stack.getItem())), endsAt));
				}
			}
		}
	}

	/**
	 * Tools, weapons and armor swap with each other, and stackable items swap with each other. That way a sword never
	 * turns into something that is used up or placed. Everything else, such as potions, is left alone.
	 */
	private static List<Map<Item, ItemStack>> groups(ServerPlayer player) {
		Map<Item, ItemStack> durable = new LinkedHashMap<>();
		Map<Item, ItemStack> stackable = new LinkedHashMap<>();
		for (int slot : swappableSlots()) {
			ItemStack stack = player.getInventory().getItem(slot);
			if (stack.isEmpty() || stack.has(DataComponents.CONTAINER) || stack.has(DataComponents.BUNDLE_CONTENTS)) {
				continue;
			}
			if (stack.has(DataComponents.MAX_DAMAGE)) {
				durable.putIfAbsent(stack.getItem(), stack.copy());
			} else if (stack.getMaxStackSize() > 1) {
				stackable.putIfAbsent(stack.getItem(), stack.copy());
			}
		}
		return List.of(durable, stackable);
	}

	private static List<Integer> swappableSlots() {
		List<Integer> slots = new ArrayList<>();
		for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
			slots.add(slot);
		}
		slots.add(Inventory.SLOT_OFFHAND);
		return slots;
	}

	private static ItemStack disguise(ItemStack original, ItemStack looks, ItemStack acts, long endsAt) {
		ItemStack result = acts.copyWithCount(original.getCount());
		// Without durability the borrowed tool cannot break and take the original with it.
		result.remove(DataComponents.MAX_DAMAGE);
		result.remove(DataComponents.DAMAGE);
		result.set(DataComponents.MAX_STACK_SIZE, original.getMaxStackSize());
		result.set(DataComponents.ITEM_MODEL, looks.get(DataComponents.ITEM_MODEL));
		result.remove(DataComponents.CUSTOM_NAME);
		result.set(DataComponents.ITEM_NAME, looks.getHoverName());
		result.set(DISGUISE, new Disguise(ItemStackTemplate.fromNonEmptyStack(original, 1), endsAt));
		return result;
	}

	/** Turns back every swapped stack the player can reach whose minute is up. */
	public static void restoreExpired(ServerPlayer player, long now) {
		Inventory inventory = player.getInventory();
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			ItemStack stack = inventory.getItem(slot);
			ItemStack restored = restore(stack, now);
			if (restored != stack) {
				boolean worn = slot >= Inventory.INVENTORY_SIZE && slot != Inventory.SLOT_OFFHAND;
				inventory.setItem(slot, worn ? ItemStack.EMPTY : restored);
				if (worn) {
					// It may not be armor anymore, so take it off.
					inventory.placeItemBackInInventory(restored, Prediction.SERVER_ONLY);
				}
			}
		}
		AbstractContainerMenu menu = player.containerMenu;
		ItemStack carried = menu.getCarried();
		ItemStack restoredCarried = restore(carried, now);
		if (restoredCarried != carried) {
			menu.setCarried(restoredCarried);
		}
		for (Slot slot : menu.slots) {
			if (slot.container != inventory) {
				ItemStack stack = slot.getItem();
				ItemStack restored = restore(stack, now);
				if (restored != stack) {
					slot.set(restored);
				}
			}
		}
	}

	public static void restoreAll(ServerPlayer player) {
		restoreExpired(player, Long.MAX_VALUE);
	}

	/** Returns the same stack when there is nothing to restore. */
	private static ItemStack restore(ItemStack stack, long now) {
		if (stack.isEmpty()) {
			return stack;
		}
		Disguise disguise = stack.get(DISGUISE);
		if (disguise != null) {
			return disguise.endsAt <= now ? disguise.original.withCount(stack.getCount()).create() : stack;
		}
		BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
		if (bundle != null && bundle.items().stream().anyMatch(item -> isExpired(item, now))) {
			ItemStack copy = stack.copy();
			copy.set(DataComponents.BUNDLE_CONTENTS,
				bundle.copyWithContents(bundle.itemCopies().map(item -> restore(item, now))));
			return copy;
		}
		return stack;
	}

	private static boolean isExpired(ItemStackTemplate item, long now) {
		Disguise disguise = item.get(DISGUISE);
		return disguise != null && disguise.endsAt <= now;
	}
}
