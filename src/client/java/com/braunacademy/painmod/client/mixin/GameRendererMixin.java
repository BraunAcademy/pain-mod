package com.braunacademy.painmod.client.mixin;

import com.braunacademy.painmod.client.ClientEffects;
import com.braunacademy.painmod.client.PictureTurn;
import com.braunacademy.painmod.network.ClientEffectPayload.Effect;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Turns the finished picture. Minecraft's own post effects run before the HUD and menus are drawn, so they can't. */
@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
	@Shadow
	@Final
	private Minecraft minecraft;
	@Shadow
	@Final
	private RenderTarget mainRenderTarget;
	@Shadow
	@Final
	private CrossFrameResourcePool resourcePool;

	@Inject(method = "render", at = @At(value = "INVOKE",
		target = "Lcom/mojang/blaze3d/resource/CrossFrameResourcePool;endFrame()V"))
	private void painMod$turnPicture(CallbackInfo info) {
		Effect effect = ClientEffects.pictureTurn();
		if (effect != null) {
			PostChain chain = minecraft.getShaderManager().getPostChain(PictureTurn.shader(effect), LevelTargetBundle.MAIN_TARGETS);
			if (chain != null) {
				chain.process(mainRenderTarget, resourcePool);
			}
		}
	}
}
