package com.braunacademy.painmod.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** A pile of fake ads that each have to be closed with their small X. Closing one sometimes opens another. */
public final class PopupsScreen extends Screen {
	private static final int START = 8;
	private static final int MOST_EXTRA = 4;
	private static final int ADS = 8;
	private static final int WIDTH = 150;
	private static final int HEIGHT = 62;
	private static final int BAR = 12;

	/** Positions are fractions of the free space, so the pile survives resizing the window. */
	private record Popup(int ad, double x, double y) { }

	private final Random random = new Random();
	/** The last one is on top. */
	private final List<Popup> popups = new ArrayList<>();
	private int extraLeft = MOST_EXTRA;

	public PopupsScreen() {
		super(Component.translatable("pain-mod.event.popups"));
		for (int i = 0; i < START; i++) {
			open();
		}
	}

	private void open() {
		popups.add(new Popup(1 + random.nextInt(ADS), random.nextDouble(), random.nextDouble()));
	}

	private int left(Popup popup) {
		return (int) (popup.x * (width - WIDTH));
	}

	private int top(Popup popup) {
		return (int) (popup.y * (height - HEIGHT));
	}

	/** The middle of the X on the top popup. */
	public double[] closeButton() {
		Popup popup = popups.getLast();
		return new double[] {left(popup) + WIDTH - BAR / 2.0, top(popup) + BAR / 2.0};
	}

	public int count() {
		return popups.size();
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		for (int i = popups.size() - 1; i >= 0; i--) {
			Popup popup = popups.get(i);
			double x = event.x() - left(popup);
			double y = event.y() - top(popup);
			if (x < 0 || y < 0 || x >= WIDTH || y >= HEIGHT) {
				continue;
			}
			popups.remove(i);
			if (x >= WIDTH - BAR && y < BAR) {
				close();
			} else {
				// Clicking anywhere else only brings it to the front.
				popups.add(popup);
			}
			return true;
		}
		return false;
	}

	private void close() {
		PainModClient.playSound(minecraft, SoundEvents.ITEM_PICKUP, 0.5F);
		if (extraLeft > 0 && random.nextInt(3) == 0) {
			extraLeft--;
			open();
		}
		if (popups.isEmpty()) {
			minecraft.gui.setScreen(null);
		}
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) { }

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		for (Popup popup : popups) {
			int left = left(popup);
			int top = top(popup);
			int right = left + WIDTH;
			graphics.nextStratum();
			graphics.fill(left - 1, top - 1, right + 1, top + HEIGHT + 1, 0xFF000000);
			graphics.fill(left, top, right, top + HEIGHT, 0xFFF4F0D8);
			graphics.fill(left, top, right, top + BAR, 0xFF1F4FA8);
			graphics.fill(right - BAR, top, right, top + BAR, 0xFFC8342B);
			graphics.text(font, "x", right - BAR + 4, top + 1, 0xFFFFFFFF, false);
			graphics.text(font, Component.translatable("pain-mod.popup." + popup.ad + ".title"), left + 3, top + 2, 0xFFFFFFFF, false);
			graphics.textWithWordWrap(font, Component.translatable("pain-mod.popup." + popup.ad), left + 6, top + BAR + 8,
				WIDTH - 12, 0xFF202020, false);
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
