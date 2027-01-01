package com.braunacademy.painmod.client;

import com.braunacademy.painmod.core.Chore;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** The "you have been hacked" busywork. It can't be closed until every task is done, and the game keeps running. */
public final class ChoreScreen extends Screen {
	private static final int CHORES = 4;
	private static final int GREEN = 0xFF33FF66;
	private static final int RED = 0xFFFF5555;
	private static final int BUTTON_WIDTH = 60;
	private static final int BUTTON_HEIGHT = 20;
	private static final int GAP = 4;

	private final List<Chore> chores = Chore.batch(CHORES, new Random());
	private final List<Button> choreButtons = new ArrayList<>();
	private int current;
	private int clicked;
	private boolean wrong;
	private boolean refocusInput;
	private EditBox input;

	public ChoreScreen() {
		super(Component.translatable("pain-mod.chores.title"));
	}

	public Chore currentChore() {
		return chores.get(current);
	}

	@Override
	protected void init() {
		choreButtons.clear();
		clicked = 0;
		Chore chore = currentChore();
		int top = height / 2 - 20;
		if (chore.kind() == Chore.Kind.TYPE) {
			input = addRenderableWidget(new EditBox(font, width / 2 - 100, top, 200, 20, Component.literal(chore.prompt())));
			setInitialFocus(input);
			addRenderableWidget(Button.builder(Component.translatable("pain-mod.chores.submit"), button -> submit())
				.bounds(width / 2 - 50, top + 28, 100, 20).build());
		} else {
			input = null;
			int left = width / 2 - (3 * BUTTON_WIDTH + 2 * GAP) / 2;
			for (int i = 0; i < chore.buttons().size(); i++) {
				int index = i;
				choreButtons.add(addRenderableWidget(
					Button.builder(Component.literal(chore.buttons().get(i)), button -> click(index))
						.bounds(left + i % 3 * (BUTTON_WIDTH + GAP), top + i / 3 * (BUTTON_HEIGHT + GAP), BUTTON_WIDTH, BUTTON_HEIGHT)
						.build()));
			}
		}
	}

	private void submit() {
		if (currentChore().accepts(input.getValue())) {
			advance();
		} else {
			input.setValue("");
			refocusInput = true;
			fail();
		}
	}

	private void click(int index) {
		List<Integer> order = currentChore().clickOrder();
		if (order.get(clicked) != index) {
			clicked = 0;
			choreButtons.forEach(button -> button.active = true);
			fail();
			return;
		}
		wrong = false;
		choreButtons.get(index).active = false;
		clicked++;
		if (clicked == order.size()) {
			advance();
		}
	}

	/** Clicking a button focuses it once the click is over, so typing is only possible if the box is focused after that. */
	@Override
	public void tick() {
		if (refocusInput && input != null) {
			setFocused(input);
		}
		refocusInput = false;
	}

	private void fail() {
		wrong = true;
		PainModClient.playSound(minecraft, SoundEvents.VILLAGER_NO, 1.0F);
	}

	private void advance() {
		wrong = false;
		PainModClient.playSound(minecraft, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0F);
		current++;
		if (current == chores.size()) {
			current--;
			minecraft.gui.setScreen(null);
		} else {
			rebuildWidgets();
			refocusInput = true;
		}
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (input != null && event.isConfirmation() && getFocused() == input) {
			submit();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		graphics.fill(0, 0, width, height, 0xE0001005);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		int middle = width / 2;
		int top = height / 2 - 20;
		graphics.centeredText(font, title, middle, top - 70, RED);
		graphics.centeredText(font, Component.translatable("pain-mod.chores.progress", current + 1, chores.size()), middle,
			top - 52, 0xFFAAAAAA);
		graphics.centeredText(font, currentChore().prompt(), middle, top - 24, GREEN);
		if (wrong) {
			graphics.centeredText(font, Component.translatable("pain-mod.chores.wrong"), middle, top + 80, RED);
		}
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
