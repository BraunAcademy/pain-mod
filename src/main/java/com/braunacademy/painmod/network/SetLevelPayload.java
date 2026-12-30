package com.braunacademy.painmod.network;

import com.braunacademy.painmod.PainMod;
import com.braunacademy.painmod.core.PainLevel;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Asks the server to change the level. The server checks that the player is allowed to. */
public record SetLevelPayload(PainLevel level) implements CustomPacketPayload {
	public static final Type<SetLevelPayload> TYPE = new Type<>(PainMod.id("set_level"));
	public static final StreamCodec<FriendlyByteBuf, SetLevelPayload> CODEC = StreamCodec.of(
		(buffer, payload) -> buffer.writeEnum(payload.level),
		buffer -> new SetLevelPayload(buffer.readEnum(PainLevel.class)));

	@Override
	public Type<SetLevelPayload> type() {
		return TYPE;
	}
}
