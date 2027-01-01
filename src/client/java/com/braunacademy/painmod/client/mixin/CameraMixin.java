package com.braunacademy.painmod.client.mixin;

import com.braunacademy.painmod.client.ClientEffects;
import com.braunacademy.painmod.network.ClientEffectPayload.Effect;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Zooms the view in. */
@Mixin(Camera.class)
abstract class CameraMixin {
	@ModifyReturnValue(method = "calculateFov", at = @At("RETURN"))
	private float painMod$zoom(float fov) {
		return ClientEffects.active(Effect.ZOOM) ? fov * 0.25F : fov;
	}
}
