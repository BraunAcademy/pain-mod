package com.braunacademy.painmod.network;

import com.braunacademy.painmod.PainMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Starts one of the events that happen on the player's screen. */
public record ClientEffectPayload(Effect effect, int durationMillis) implements CustomPacketPayload {
	public enum Effect { BEES, REVERSED_CONTROLS, CHORES }

	public static final Type<ClientEffectPayload> TYPE = new Type<>(PainMod.id("client_effect"));
	public static final StreamCodec<FriendlyByteBuf, ClientEffectPayload> CODEC = StreamCodec.of(
		(buffer, payload) -> {
			buffer.writeEnum(payload.effect);
			buffer.writeVarInt(payload.durationMillis);
		},
		buffer -> new ClientEffectPayload(buffer.readEnum(Effect.class), buffer.readVarInt()));

	@Override
	public Type<ClientEffectPayload> type() {
		return TYPE;
	}
}
