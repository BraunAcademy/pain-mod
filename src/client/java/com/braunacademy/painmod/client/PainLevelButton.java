package com.braunacademy.painmod.client;

import com.braunacademy.painmod.PainMod;
import com.braunacademy.painmod.core.PainLevel;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

/** The button that picks the pain level, shared by the world creation and world options screens. */
public final class PainLevelButton {
	private PainLevelButton() { }

	/** A custom time can't be typed here, so Custom is only offered when it is already in use. */
	public static CycleButton<PainLevel> create(int width, PainLevel initial, IntSupplier customSeconds,
			Consumer<PainLevel> onChange) {
		List<PainLevel> choices = new ArrayList<>(PainLevel.presets());
		if (initial == PainLevel.CUSTOM) {
			choices.add(PainLevel.CUSTOM);
		}
		return CycleButton.<PainLevel>builder(PainLevelButton::name, initial)
			.withValues(choices)
			.withTooltip(level -> Tooltip.create(description(level.seconds(customSeconds.getAsInt()))))
			.create(0, 0, width, 20, Component.translatable(PainMod.PAIN_LEVEL.getDescriptionId()),
				(button, level) -> onChange.accept(level));
	}

	private static Component name(PainLevel level) {
		return Component.translatable(PainMod.PAIN_LEVEL.getDescriptionId() + "." + level.name());
	}

	private static Component description(int seconds) {
		if (seconds == 60) {
			return Component.translatable("pain-mod.level.every_minute");
		}
		return seconds % 60 == 0 ? Component.translatable("pain-mod.level.every_minutes", seconds / 60)
			: Component.translatable("pain-mod.level.every_seconds", seconds);
	}
}
