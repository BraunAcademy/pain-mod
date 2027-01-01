package com.braunacademy.painmod.network;

import com.braunacademy.painmod.PainMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Starts one of the events that happen on the player's screen. */
public record ClientEffectPayload(Effect effect, int durationMillis) implements CustomPacketPayload {
	public enum Effect {
		BEES, DARKNESS, UPSIDE_DOWN, SIDEWAYS, SPINNING, REVERSED_CONTROLS, INVERTED_MOUSE, ZOOM, FAST_FORWARD, CHORES, POPUPS;

		/** These three turn the whole picture, so only one of them can run at a time. */
		public boolean turnsPicture() {
			return this == UPSIDE_DOWN || this == SIDEWAYS || this == SPINNING;
		}
	}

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
