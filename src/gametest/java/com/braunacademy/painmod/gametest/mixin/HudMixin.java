package com.braunacademy.painmod.gametest.mixin;

import com.braunacademy.painmod.gametest.HudAccess;
import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(Hud.class)
abstract class HudMixin implements HudAccess {
	@Shadow
	private Component overlayMessageString;
	@Shadow
	private int overlayMessageTime;

	@Override
	public Component painModTest$overlayMessage() {
		return overlayMessageTime > 0 ? overlayMessageString : null;
	}
}
