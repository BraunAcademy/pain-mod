package com.braunacademy.painmod.client.mixin;

import com.braunacademy.painmod.client.PainLevelButton;
import com.braunacademy.painmod.client.PainModClient;
import com.braunacademy.painmod.core.PainLevel;
import com.braunacademy.painmod.network.SetLevelPayload;
import com.llamalad7.mixinextras.sugar.Local;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.WorldOptionsScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permissions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Adds the pain level to the world options screen. Like the other options, it is saved by "Apply changes". */
@Mixin(WorldOptionsScreen.class)
abstract class WorldOptionsScreenMixin extends Screen {
	@Unique
	private PainLevel painMod$initialLevel;
	@Unique
	private PainLevel painMod$wantedLevel;

	private WorldOptionsScreenMixin(Component title) {
		super(title);
	}

	@Shadow
	private void updateApplyChangesActiveState() { }

	@Inject(method = "generalOptions", at = @At("TAIL"))
	private void painMod$addLevelButton(LinearLayout content, IntegratedServer server, CallbackInfo info,
			@Local GridLayout.RowHelper helper) {
		painMod$initialLevel = PainModClient.worldLevel().level();
		painMod$wantedLevel = painMod$initialLevel;
		CycleButton<PainLevel> button = helper.addChild(PainLevelButton.create(308, painMod$initialLevel,
				() -> PainModClient.worldLevel().customSeconds(), level -> {
			painMod$wantedLevel = level;
			updateApplyChangesActiveState();
		}), 2);
		boolean allowed = minecraft.player != null && (server != null && server.isSingleplayerOwner(minecraft.player.nameAndId())
			|| minecraft.player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER));
		if (!allowed) {
			button.active = false;
			button.setTooltip(Tooltip.create(Component.translatable("pain-mod.level.no_permission")));
		}
	}

	@Inject(method = "hasSettingsChanges", at = @At("RETURN"), cancellable = true)
	private void painMod$countLevelChange(CallbackInfoReturnable<Boolean> info) {
		if (painMod$wantedLevel != painMod$initialLevel) {
			info.setReturnValue(true);
		}
	}

	@Inject(method = "applyChanges", at = @At("TAIL"))
	private void painMod$applyLevel(IntegratedServer server, CallbackInfo info) {
		if (painMod$wantedLevel != painMod$initialLevel && ClientPlayNetworking.canSend(SetLevelPayload.TYPE)) {
			ClientPlayNetworking.send(new SetLevelPayload(painMod$wantedLevel));
		}
	}
}
