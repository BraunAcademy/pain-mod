package com.braunacademy.painmod.client.mixin;

import com.braunacademy.painmod.client.ClientEffects;
import com.braunacademy.painmod.network.ClientEffectPayload.Effect;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Swaps forward with back, left with right, and jump with sneak while the controls are reversed. */
@Mixin(KeyboardInput.class)
abstract class KeyboardInputMixin extends ClientInput {
	@Inject(method = "tick", at = @At("TAIL"))
	private void painMod$reverse(CallbackInfo info) {
		if (ClientEffects.active(Effect.REVERSED_CONTROLS)) {
			Input keys = keyPresses;
			keyPresses = new Input(keys.backward(), keys.forward(), keys.right(), keys.left(), keys.shift(), keys.jump(),
				keys.sprint());
			moveVector = moveVector.negated();
		}
	}
}
