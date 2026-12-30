package com.braunacademy.painmod.client;

import com.braunacademy.painmod.PainMod;
import com.braunacademy.painmod.core.PainLevel;
import java.util.function.Consumer;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

/** The button that picks the pain level, shared by the world creation and world options screens. */
public final class PainLevelButton {
	private PainLevelButton() { }

	public static CycleButton<PainLevel> create(int width, PainLevel initial, Consumer<PainLevel> onChange) {
		return CycleButton.builder(PainLevelButton::name, initial)
			.withValues(PainLevel.values())
			.withTooltip(level -> Tooltip.create(description(level)))
			.create(0, 0, width, 20, Component.translatable(PainMod.PAIN_LEVEL.getDescriptionId()),
				(button, level) -> onChange.accept(level));
	}

	private static Component name(PainLevel level) {
		return Component.translatable(PainMod.PAIN_LEVEL.getDescriptionId() + "." + level.name());
	}

	private static Component description(PainLevel level) {
		if (level.seconds() < 60) {
			return Component.translatable("pain-mod.level.every_seconds", level.seconds());
		}
		if (level.seconds() == 60) {
			return Component.translatable("pain-mod.level.every_minute");
		}
		return Component.translatable("pain-mod.level.every_minutes", level.seconds() / 60);
	}
}
