package com.braunacademy.painmod.gametest;

import com.braunacademy.painmod.PainMod;
import com.braunacademy.painmod.client.ChoreScreen;
import com.braunacademy.painmod.client.PainModClient;
import com.braunacademy.painmod.core.Chore;
import com.braunacademy.painmod.core.PainLevel;
import com.braunacademy.painmod.event.ItemSwap;
import com.braunacademy.painmod.event.PainEvent;
import com.braunacademy.painmod.event.PainEvents;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.WorldOptionsScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Plays through every event in a real client with a real world. */
public class PainModGameTest implements FabricClientGameTest {
	private static final List<Item> TOOLS = List.of(Items.DIAMOND_SWORD, Items.DIAMOND_PICKAXE, Items.DIAMOND_SHOVEL);

	private ClientGameTestContext context;
	private TestServerContext server;
	private final List<String> failures = new ArrayList<>();

	@Override
	public void runTest(ClientGameTestContext context) {
		this.context = context;
		worldCreationButton();

		TestWorldSave save;
		try (TestSingleplayerContext world = context.worldBuilder()
				.adjustSettings(state -> state.getGameRules().set(PainMod.PAIN_LEVEL, PainLevel.DISTRACTIVE, null)).create()) {
			server = world.getServer();
			check(level() == PainLevel.DISTRACTIVE, "level chosen at creation is used by the world");
			context.waitTicks(20);
			worldOptionsButton();
			shuffle();
			axes();
			bundles();
			dropHotbar();
			itemSwap();
			slipperyHotbar();
			reversedControls();
			bees();
			chores();
			slowMotion();
			countdown();
			save = world.getWorldSave();
		}
		try (TestSingleplayerContext world = save.open()) {
			server = world.getServer();
			check(level() == PainLevel.INFURIATING, "the level is saved with the world");
		}
		if (!failures.isEmpty()) {
			throw new AssertionError("Failed: " + failures);
		}
	}

	private void worldCreationButton() {
		context.runOnClient(client -> CreateWorldScreen.openFresh(client, () -> { }));
		context.waitForScreen(CreateWorldScreen.class);
		context.waitTicks(5);
		context.takeScreenshot("create-world");
		click("Pain Level");
		context.waitTicks(2);
		PainLevel level = context.computeOnClient(client ->
			((CreateWorldScreen) client.gui.screen()).getUiState().getGameRules().get(PainMod.PAIN_LEVEL));
		check(level == PainLevel.AGGRAVATING, "clicking the create world button moves Annoying to Aggravating, got " + level);
		context.setScreen(net.minecraft.client.gui.screens.TitleScreen::new);
	}

	private void worldOptionsButton() {
		context.setScreen(() -> new WorldOptionsScreen(null, Minecraft.getInstance().level));
		context.waitTicks(5);
		click("Pain Level");
		context.waitTicks(5);
		context.takeScreenshot("world-options");
		check(level() == PainLevel.DISTRACTIVE, "nothing changes before Apply changes");
		click("Apply");
		waitUntil(5, client -> PainModClient.worldLevel() == PainLevel.IRRITATING, "world options change reaches the client");
		check(level() == PainLevel.IRRITATING, "world options change reaches the server");
	}

	private void shuffle() {
		resetInventory();
		fire(PainEvents.SHUFFLE_INVENTORY);
		check(count(Items.DIRT) == 64 && count(Items.DIAMOND_SWORD) == 1, "shuffle keeps every item");
		boolean moved = onPlayer(player -> !player.getInventory().getItem(0).is(Items.DIAMOND_SWORD)
			|| !player.getInventory().getItem(1).is(Items.DIAMOND_PICKAXE)
			|| !player.getInventory().getItem(3).is(Items.DIRT));
		check(moved, "shuffle moves items");
	}

	private void axes() {
		resetInventory();
		fire(PainEvents.WOODEN_AXES);
		waitFor(5, () -> count(Items.WOODEN_AXE) >= 31, "axes fill the 31 empty slots");
		check(onPlayer(player -> player.getInventory().getFreeSlot() == -1), "inventory is full after axes");
		server.runCommand("kill @e[type=item]");
	}

	private void bundles() {
		resetInventory();
		fire(PainEvents.BUNDLES);
		check(count(Items.BUNDLE) == 5, "each of the 5 stacks is in a bundle");
		check(onPlayer(player -> player.getInventory().getItem(3).get(DataComponents.BUNDLE_CONTENTS).items().getFirst()
			.count() == 64), "a whole stack goes in the bundle");
	}

	private void dropHotbar() {
		resetInventory();
		fire(PainEvents.DROP_HOTBAR);
		check(onPlayer(player -> player.getInventory().getNonEquipmentItems().subList(0, 9).stream()
			.allMatch(ItemStack::isEmpty)), "hotbar is empty");
		int dropped = server.computeOnServer(running -> player(running).level().getEntitiesOfClass(ItemEntity.class,
			player(running).getBoundingBox().inflate(8)).size());
		check(dropped == 5, "5 stacks are on the ground, got " + dropped);
		server.runCommand("kill @e[type=item]");
	}

	private void itemSwap() {
		resetInventory();
		fire(PainEvents.ITEM_SWAP);
		for (int slot = 0; slot < 3; slot++) {
			int tested = slot;
			check(onPlayer(player -> {
				ItemStack stack = player.getInventory().getItem(tested);
				Item original = TOOLS.get(tested);
				var model = stack.get(DataComponents.ITEM_MODEL);
				return stack.has(ItemSwap.DISGUISE) && !stack.is(original) && TOOLS.contains(stack.getItem())
					&& !model.equals(new ItemStack(original).get(DataComponents.ITEM_MODEL))
					&& !model.equals(new ItemStack(stack.getItem()).get(DataComponents.ITEM_MODEL));
			}), "tool " + slot + " is, looks like and acts like three different tools");
		}
		check(!onPlayer(player -> PainEvents.ITEM_SWAP.affects(player)), "a swap can't start during a swap");
		context.waitTicks(10);
		context.takeScreenshot("item-swap");
		// Move one to a chest-like place: the offhand, and use up part of a stack.
		server.runOnServer(running -> {
			Inventory inventory = player(running).getInventory();
			inventory.getItem(3).shrink(10);
			inventory.setItem(Inventory.SLOT_OFFHAND, inventory.removeItemNoUpdate(0));
		});
		waitFor(75, () -> onPlayer(player -> player.getInventory().getItem(1).is(Items.DIAMOND_PICKAXE)),
			"items turn back after a minute");
		check(onPlayer(player -> {
			Inventory inventory = player.getInventory();
			ItemStack sword = inventory.getItem(Inventory.SLOT_OFFHAND);
			return sword.is(Items.DIAMOND_SWORD) && sword.getDamageValue() == 7 && inventory.getItem(2).is(Items.DIAMOND_SHOVEL)
				&& inventory.getItem(3).is(Items.DIRT) && inventory.getItem(3).getCount() == 54
				&& !sword.has(ItemSwap.DISGUISE);
		}), "originals come back with their durability and the used-up amount gone");
	}

	private void slipperyHotbar() {
		server.runOnServer(running -> player(running).getInventory().setSelectedSlot(0));
		fire(PainEvents.SLIPPERY_HOTBAR);
		waitUntil(5, client -> client.player.getInventory().getSelectedSlot() != 0, "the client's selected slot slips");
	}

	private void reversedControls() {
		double start = context.computeOnClient(client -> client.player.getZ());
		context.getInput().lookAt(0, 0);
		fire(PainEvents.REVERSED_CONTROLS);
		waitUntil(5, client -> PainModClient.controlsReversed(), "controls are reversed");
		context.getInput().holdKeyFor(options -> options.keyUp, 20);
		double end = context.computeOnClient(client -> client.player.getZ());
		check(end < start - 0.5, "holding forward while facing south walks north, moved " + (end - start));
	}

	private void bees() {
		fire(PainEvents.BEES);
		context.waitTicks(10);
		context.takeScreenshot("bees");
	}

	private void chores() {
		fire(PainEvents.CHORES);
		context.waitForScreen(ChoreScreen.class);
		// Let the bees finish first.
		long clear = System.currentTimeMillis() + 10_000;
		waitUntil(15, client -> System.currentTimeMillis() > clear, "bees finish");
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(2);
		for (int task = 0; task < 4; task++) {
			Chore chore = context.computeOnClient(client -> ((ChoreScreen) client.gui.screen()).currentChore());
			context.takeScreenshot("chore-" + task);
			if (chore.kind() == Chore.Kind.TYPE) {
				context.getInput().typeChars("nope");
				click("Submit");
				context.waitTicks(2);
				check(context.computeOnClient(client -> ((ChoreScreen) client.gui.screen()).currentChore()) == chore,
					"a wrong answer doesn't count");
				context.getInput().typeChars(chore.answer());
				click("Submit");
			} else {
				for (int index : chore.clickOrder()) {
					clickNth(index);
				}
			}
			context.waitTicks(2);
		}
		check(context.computeOnClient(client -> client.gui.screen() == null), "finishing the chores closes the screen");
	}

	private void slowMotion() {
		fire(PainEvents.SLOW_MOTION);
		long start = System.currentTimeMillis();
		check(server.computeOnServer(running -> running.tickRateManager().tickrate()) == 4.0F, "tick rate drops to 4");
		waitFor(40, () -> server.computeOnServer(running -> running.tickRateManager().tickrate()) == 20.0F,
			"tick rate returns to 20");
		long took = System.currentTimeMillis() - start;
		check(took > 19_000 && took < 23_000, "slow motion lasts 20 real seconds, took " + took);
	}

	private void countdown() {
		server.runCommand("gamerule pain-mod:pain_level infuriating");
		check(level() == PainLevel.INFURIATING, "the gamerule command works");
		waitUntil(40, client -> overlay(client).endsWith("in 3 seconds"), "the warning shows");
		context.takeScreenshot("countdown");
		waitUntil(5, client -> overlay(client).endsWith("in 1 second"), "the warning counts down");
		waitFor(5, () -> server.computeOnServer(running -> PainMod.director().lastEvent() != PainEvents.SLOW_MOTION),
			"a different event happens after the warning");
	}

	private static String overlay(Minecraft client) {
		return ((HudAccess) client.gui.hud).painModTest$overlayMessage() == null ? ""
			: ((HudAccess) client.gui.hud).painModTest$overlayMessage().getString();
	}

	private void resetInventory() {
		server.runOnServer(running -> {
			Inventory inventory = player(running).getInventory();
			inventory.clearContent();
			for (int slot = 0; slot < TOOLS.size(); slot++) {
				inventory.setItem(slot, new ItemStack(TOOLS.get(slot)));
			}
			inventory.getItem(0).setDamageValue(7);
			inventory.setItem(3, new ItemStack(Items.DIRT, 64));
			inventory.setItem(4, new ItemStack(Items.APPLE, 5));
		});
	}

	private void fire(PainEvent event) {
		server.runOnServer(running -> PainMod.director().fire(event));
	}

	private PainLevel level() {
		return server.computeOnServer(PainMod::level);
	}

	private int count(Item item) {
		return server.computeOnServer(running -> player(running).getInventory().getNonEquipmentItems().stream()
			.filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum());
	}

	private boolean onPlayer(Predicate<ServerPlayer> test) {
		return server.computeOnServer(running -> test.test(player(running)));
	}

	private static ServerPlayer player(net.minecraft.server.MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private void waitUntil(int seconds, Predicate<Minecraft> done, String what) {
		waitFor(seconds, () -> context.computeOnClient(done::test), what);
	}

	/** Uses real time, because the test runs ticks faster than normal and the mod's timers don't. */
	private void waitFor(int seconds, BooleanSupplier done, String what) {
		long deadline = System.currentTimeMillis() + seconds * 1000L;
		boolean passed;
		while (!(passed = done.getAsBoolean()) && System.currentTimeMillis() < deadline) {
			context.waitTick();
		}
		check(passed, what);
	}

	private void click(String label) {
		clickWidget(widgets().stream().filter(widget -> widget.getMessage().getString().startsWith(label)).findFirst()
			.orElseThrow(() -> new AssertionError("No widget labelled " + label)));
	}

	private void clickNth(int index) {
		clickWidget(widgets().get(index));
	}

	private void clickWidget(AbstractWidget widget) {
		double scale = context.computeOnClient(client -> (double) client.getWindow().getGuiScale());
		context.getInput().setCursorPos((widget.getX() + widget.getWidth() / 2.0) * scale,
			(widget.getY() + widget.getHeight() / 2.0) * scale);
		context.waitTick();
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTick();
	}

	private List<AbstractWidget> widgets() {
		return context.computeOnClient(client -> {
			List<AbstractWidget> found = new ArrayList<>();
			collect(client.gui.screen(), found);
			return found;
		});
	}

	private static void collect(ContainerEventHandler parent, List<AbstractWidget> found) {
		for (GuiEventListener child : parent.children()) {
			if (child instanceof ContainerEventHandler container) {
				collect(container, found);
			}
			if (child instanceof AbstractWidget widget) {
				found.add(widget);
			}
		}
	}

	/** Notes a failure and carries on, so one run reports everything that is wrong. */
	private void check(boolean passed, String what) {
		PainMod.LOGGER.info("{}: {}", passed ? "PASSED" : "FAILED", what);
		if (!passed) {
			failures.add(what);
		}
	}
}
