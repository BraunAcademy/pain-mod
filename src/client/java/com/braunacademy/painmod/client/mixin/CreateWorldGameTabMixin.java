package com.braunacademy.painmod.client.mixin;

import com.braunacademy.painmod.PainMod;
import com.braunacademy.painmod.client.PainLevelButton;
import com.braunacademy.painmod.core.PainLevel;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the pain level to the Game tab of the world creation screen. */
@Mixin(targets = "net.minecraft.client.gui.screens.worldselection.CreateWorldScreen$GameTab")
abstract class CreateWorldGameTabMixin {
	@Inject(method = "<init>", at = @At("TAIL"))
	private void painMod$addLevelButton(CreateWorldScreen screen, CallbackInfo info, @Local GridLayout.RowHelper helper) {
		WorldCreationUiState state = screen.getUiState();
		CycleButton<PainLevel> button = helper.addChild(PainLevelButton.create(210,
			state.getGameRules().get(PainMod.PAIN_LEVEL),
			() -> state.getGameRules().get(PainMod.CUSTOM_SECONDS),
			level -> state.getGameRules().set(PainMod.PAIN_LEVEL, level, null)));
		// The game rules screen can change it too.
		state.addListener(changed -> button.setValue(changed.getGameRules().get(PainMod.PAIN_LEVEL)));
	}
}
