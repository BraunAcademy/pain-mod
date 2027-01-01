package com.braunacademy.painmod.client.mixin;

import com.braunacademy.painmod.client.ClientEffects;
import com.braunacademy.painmod.network.ClientEffectPayload.Effect;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Speeds up the player's own game during fast forward. A tick rate above 20 only speeds up the server in Minecraft, so
 * without this the player still walks, mines and animates at normal speed.
 */
@Mixin(Minecraft.class)
abstract class MinecraftMixin {
	@Shadow
	public ClientLevel level;

	@ModifyReturnValue(method = "getTickTargetMillis", at = @At("RETURN"))
	private float painMod$fastForward(float normalMillis) {
		if (level == null || !level.tickRateManager().runsNormally() || !ClientEffects.active(Effect.FAST_FORWARD)) {
			return normalMillis;
		}
		return level.tickRateManager().millisecondsPerTick();
	}
}
