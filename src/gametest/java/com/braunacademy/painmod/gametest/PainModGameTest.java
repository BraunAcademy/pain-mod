package com.braunacademy.painmod.gametest;

import com.braunacademy.painmod.PainMod;
import com.braunacademy.painmod.client.ChoreScreen;
import com.braunacademy.painmod.client.ClientEffects;
import com.braunacademy.painmod.client.PainModClient;
import com.braunacademy.painmod.client.PictureTurn;
import com.braunacademy.painmod.client.PopupsScreen;
import com.braunacademy.painmod.core.Chore;
import com.braunacademy.painmod.core.PainLevel;
import com.braunacademy.painmod.event.ItemSwap;
import com.braunacademy.painmod.event.PainEvent;
import com.braunacademy.painmod.event.PainEvents;
import com.braunacademy.painmod.network.ClientEffectPayload.Effect;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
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
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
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
				.adjustSettings(state -> {
					state.getGameRules().set(PainMod.PAIN_LEVEL, PainLevel.DISTRACTIVE, null);
					state.setAllowCommands(false);
				}).create()) {
			server = world.getServer();
			check(level() == PainLevel.DISTRACTIVE, "level chosen at creation is used by the world");
			check(PainEvents.ALL.size() == 20, "there are 20 events");
			context.waitTicks(20);
			worldOptionsButton();
			commands();
			shuffle();
			axes();
			bundles();
			itemSwapStart();
			long swapped = System.currentTimeMillis();
			tickRates();
			slipperyHotbar();
			hiccups();
			tiny();
			mouseAndKeys();
			pictureTurns();
			overlays();
			chores();
			popups();
			itemSwapEnd(swapped);
			countdown();
			save = world.getWorldSave();
		}
		try (TestSingleplayerContext world = save.open()) {
			server = world.getServer();
			check(level() == PainLevel.CUSTOM && server.computeOnServer(PainMod::customSeconds) == 5,
				"the custom time is saved with the world");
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
		waitUntil(5, client -> PainModClient.worldLevel().level() == PainLevel.IRRITATING, "world options change reaches the client");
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

	private void itemSwapStart() {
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
	}

	private void itemSwapEnd(long swapped) {
		check(onPlayer(player -> player.getInventory().getItem(1).has(ItemSwap.DISGUISE))
			|| System.currentTimeMillis() - swapped > 59_000, "the swap lasts the whole minute");
		waitFor(70, () -> onPlayer(player -> player.getInventory().getItem(1).is(Items.DIAMOND_PICKAXE)),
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

	private void commands() {
		command("pain level pain");
		waitFor(5, () -> level() == PainLevel.PAIN, "/pain level works in survival without cheats");
		// Long enough that no random event gets in the way of the tests.
		command("pain every 80000");
		waitFor(5, () -> server.computeOnServer(PainMod::seconds) == 80_000, "/pain every sets a custom time");
		command("pain every 2");
		context.waitTicks(5);
		check(server.computeOnServer(PainMod::seconds) == 80_000, "a time shorter than 5 seconds is refused");
	}

	private void tickRates() {
		// The test draws at least one frame per tick, so a slow graphics card needs small frames to show 60 ticks a second.
		context.getInput().resizeWindow(320, 240);
		context.runOnClient(client -> client.options.renderDistance().set(2));
		double normal = blocksWalkedPerSecond();
		fire(PainEvents.FAST_FORWARD);
		double fast = blocksWalkedPerSecond();
		check(fast > normal * 2.7 && fast < normal * 3.3,
			"walking is 3 times as fast in real time, " + normal + " and then " + fast + " blocks a second");
		check(tickRate() == 60, "fast forward is 3 times the normal speed");
		context.getInput().resizeWindow(854, 480);
		fire(PainEvents.SLOW_MOTION);
		long start = System.currentTimeMillis();
		check(tickRate() == 4, "slow motion is 0.2 times the normal speed");
		waitFor(40, () -> tickRate() == 20, "the speed returns to normal even after both");
		long took = System.currentTimeMillis() - start;
		check(took > 19_000 && took < 23_000, "slow motion lasts 20 real seconds, took " + took);
	}

	private double blocksWalkedPerSecond() {
		context.getInput().lookAt(0, 0);
		context.getInput().holdKey(options -> options.keyUp);
		context.waitTicks(20);
		long serverTick = server.computeOnServer(MinecraftServer::getTickCount);
		long clientTick = context.computeOnClient(client -> client.level.getGameTime());
		double from = onServer(ServerPlayer::getZ);
		long start = System.nanoTime();
		long end = start + 4_000_000_000L;
		while (System.nanoTime() < end) {
			context.waitTicks(10);
		}
		double seconds = (System.nanoTime() - start) / 1e9;
		double walked = onServer(ServerPlayer::getZ) - from;
		PainMod.LOGGER.info("SPEED: server {} ticks/s, client {} ticks/s, {} blocks/s",
			(server.computeOnServer(MinecraftServer::getTickCount) - serverTick) / seconds,
			(context.computeOnClient(client -> client.level.getGameTime()) - clientTick) / seconds, walked / seconds);
		PainMod.LOGGER.info("SPEED: {} frames/s", (int) context.computeOnClient(Minecraft::getFps));
		context.getInput().releaseKey(options -> options.keyUp);
		return walked / seconds;
	}

	private void hiccups() {
		double ground = onServer(ServerPlayer::getY);
		fire(PainEvents.HICCUPS);
		waitUntil(5, client -> client.player.getY() > ground + 0.5, "hiccups throw the player up");
	}

	private void tiny() {
		fire(PainEvents.TINY);
		check(onPlayer(player -> player.getBbHeight() < 0.5F), "the player shrinks");
		context.waitTicks(10);
		context.takeScreenshot("tiny");
	}

	private void mouseAndKeys() {
		context.getInput().lookAt(0, 0);
		double start = context.computeOnClient(client -> client.player.getZ());
		fire(PainEvents.REVERSED_CONTROLS);
		waitUntil(5, client -> ClientEffects.active(Effect.REVERSED_CONTROLS), "controls are reversed");
		context.getInput().holdKeyFor(options -> options.keyUp, 20);
		double moved = context.computeOnClient(client -> client.player.getZ()) - start;
		check(moved < -0.1, "holding forward while facing south walks north, moved " + moved);

		// The first move after a menu is ignored by the game.
		yawAfterMovingMouse();
		float normal = yawAfterMovingMouse();
		fire(PainEvents.INVERTED_MOUSE);
		waitUntil(5, client -> ClientEffects.active(Effect.INVERTED_MOUSE), "the mouse is inverted");
		float inverted = yawAfterMovingMouse();
		check(normal * inverted < 0, "the same mouse move turns the other way, " + normal + " and " + inverted);

		fire(PainEvents.ZOOM);
		waitUntil(5, client -> ClientEffects.active(Effect.ZOOM), "zoom starts");
		context.getInput().lookAt(0, 0);
		context.waitTicks(3);
		float fov = context.computeOnClient(client -> client.gameRenderer.mainCamera().getFov());
		check(fov > 10 && fov < 25, "the view is zoomed in, field of view " + fov);
		context.takeScreenshot("zoom");
	}

	private float yawAfterMovingMouse() {
		context.getInput().lookAt(0, 0);
		context.waitTicks(2);
		context.getInput().moveCursor(100, 0);
		context.waitTicks(3);
		return context.computeOnClient(client -> client.player.getYRot());
	}

	private void pictureTurns() {
		for (PainEvent event : List.of(PainEvents.UPSIDE_DOWN, PainEvents.SIDEWAYS, PainEvents.SPINNING)) {
			fire(event);
			Effect effect = Effect.valueOf(event.id().toUpperCase());
			waitUntil(5, client -> ClientEffects.pictureTurn() == effect, event.id() + " replaces the turn before it");
			context.waitTicks(3);
			context.takeScreenshot(event.id());
			context.setScreen(() -> new WorldOptionsScreen(null, Minecraft.getInstance().level));
			context.waitTicks(3);
			AbstractWidget button = widget("Apply");
			check(!button.active, "nothing to apply yet");
			double[] cursor = clickWidget(widget("Pain Level"));
			check(button.active, event.id() + ": clicking where a button is shown clicks that button");
			context.takeScreenshot(event.id() + "-menu-" + (int) cursor[0] + "-" + (int) cursor[1]);
			context.setScreen(() -> null);
		}
		context.runOnClient(client -> ClientEffects.stopAll());
	}

	private void overlays() {
		fire(PainEvents.BEES);
		context.waitTicks(10);
		context.takeScreenshot("bees");
		context.runOnClient(client -> ClientEffects.stopAll());
		fire(PainEvents.DARKNESS);
		long start = System.currentTimeMillis();
		for (int second : new int[] {4, 10, 16}) {
			waitUntil(20, client -> System.currentTimeMillis() - start > second * 1000L, "darkness after " + second + " seconds");
			context.takeScreenshot("darkness-" + second);
		}
		context.runOnClient(client -> ClientEffects.stopAll());
	}

	private void popups() {
		fire(PainEvents.POPUPS);
		context.waitForScreen(PopupsScreen.class);
		context.waitTicks(2);
		context.takeScreenshot("popups");
		int clicks = 0;
		while (context.computeOnClient(client -> client.gui.screen() instanceof PopupsScreen) && clicks < 20) {
			double[] close = context.computeOnClient(client -> ((PopupsScreen) client.gui.screen()).closeButton());
			clickAt(close[0], close[1]);
			clicks++;
		}
		check(clicks >= 8 && clicks <= 12, "8 to 12 pop-ups have to be closed, closed " + clicks);
	}

	private void chores() {
		fire(PainEvents.CHORES);
		context.waitForScreen(ChoreScreen.class);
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

	private void countdown() {
		command("pain every 5");
		waitUntil(10, client -> overlay(client).endsWith("in 3 seconds"), "the warning shows");
		context.waitTicks(1);
		context.takeScreenshot("countdown");
		waitUntil(5, client -> overlay(client).endsWith("in 1 second"), "the warning counts down");
		waitFor(5, () -> server.computeOnServer(running -> PainMod.director().lastEvent() != null),
			"a random event happens after the warning");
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

	/** Uses the real command as the player, and waits for it to get to the server. */
	private void fire(PainEvent event) {
		command("pain test " + event.id());
		context.waitTicks(3);
	}

	private void command(String command) {
		context.runOnClient(client -> client.player.connection.sendCommand(command));
	}

	private float tickRate() {
		return server.computeOnServer(running -> running.tickRateManager().tickrate());
	}

	private <T> T onServer(Function<ServerPlayer, T> read) {
		return server.computeOnServer(running -> read.apply(player(running)));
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
		clickWidget(widget(label));
	}

	private AbstractWidget widget(String label) {
		return widgets().stream().filter(widget -> widget.getMessage().getString().startsWith(label)).findFirst()
			.orElseThrow(() -> new AssertionError("No widget labelled " + label));
	}

	private void clickNth(int index) {
		clickWidget(widgets().get(index));
	}

	private double[] clickWidget(AbstractWidget widget) {
		return clickAt(widget.getX() + widget.getWidth() / 2.0, widget.getY() + widget.getHeight() / 2.0);
	}

	/** Clicks the place where this point is shown, which is somewhere else while the picture is turned. */
	private double[] clickAt(double x, double y) {
		double[] cursor = context.computeOnClient(client -> {
			double width = client.getWindow().getGuiScaledWidth();
			double height = client.getWindow().getGuiScaledHeight();
			// Every turn is linear, so two steps away from the origin are enough to invert it.
			PictureTurn.Point origin = PictureTurn.sourceOf(0, 0, width, height);
			PictureTurn.Point right = PictureTurn.sourceOf(1, 0, width, height);
			PictureTurn.Point down = PictureTurn.sourceOf(0, 1, width, height);
			double a = right.x() - origin.x();
			double b = down.x() - origin.x();
			double c = right.y() - origin.y();
			double d = down.y() - origin.y();
			double determinant = a * d - b * c;
			double scale = client.getWindow().getGuiScale();
			return new double[] {(d * (x - origin.x()) - b * (y - origin.y())) / determinant * scale,
				(a * (y - origin.y()) - c * (x - origin.x())) / determinant * scale};
		});
		context.getInput().setCursorPos(cursor[0], cursor[1]);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTick();
		return cursor;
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
