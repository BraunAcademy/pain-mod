package com.braunacademy.painmod.client.mixin;

import com.braunacademy.painmod.client.ClientEffects;
import com.braunacademy.painmod.client.PictureTurn;
import com.braunacademy.painmod.network.ClientEffectPayload.Effect;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Inverts looking around, and keeps the pointer on target while the picture is turned. */
@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
	@Shadow
	private double xpos;
	@Shadow
	private double ypos;

	@WrapOperation(method = "turnPlayer",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
	private void painMod$invert(LocalPlayer player, double x, double y, Operation<Void> original) {
		boolean inverted = ClientEffects.active(Effect.INVERTED_MOUSE);
		original.call(player, inverted ? -x : x, inverted ? -y : y);
	}

	@Inject(method = "getScaledXPos(Lcom/mojang/blaze3d/platform/Window;)D", at = @At("RETURN"), cancellable = true)
	private void painMod$turnX(Window window, CallbackInfoReturnable<Double> info) {
		if (ClientEffects.pictureTurn() != null) {
			info.setReturnValue(painMod$source(window).x());
		}
	}

	@Inject(method = "getScaledYPos(Lcom/mojang/blaze3d/platform/Window;)D", at = @At("RETURN"), cancellable = true)
	private void painMod$turnY(Window window, CallbackInfoReturnable<Double> info) {
		if (ClientEffects.pictureTurn() != null) {
			info.setReturnValue(painMod$source(window).y());
		}
	}

	@Unique
	private PictureTurn.Point painMod$source(Window window) {
		return PictureTurn.sourceOf(MouseHandler.getScaledXPos(window, xpos), MouseHandler.getScaledYPos(window, ypos),
			window.getGuiScaledWidth(), window.getGuiScaledHeight());
	}
}
