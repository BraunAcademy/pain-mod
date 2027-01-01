package com.braunacademy.painmod.network;

import com.braunacademy.painmod.PainMod;
import com.braunacademy.painmod.core.PainLevel;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Tells a player's game which level the world is on, so the world options screen can show it. */
public record LevelPayload(PainLevel level, int customSeconds) implements CustomPacketPayload {
	public static final Type<LevelPayload> TYPE = new Type<>(PainMod.id("level"));
	public static final StreamCodec<FriendlyByteBuf, LevelPayload> CODEC = StreamCodec.of(
		(buffer, payload) -> {
			buffer.writeEnum(payload.level);
			buffer.writeVarInt(payload.customSeconds);
		},
		buffer -> new LevelPayload(buffer.readEnum(PainLevel.class), buffer.readVarInt()));

	@Override
	public Type<LevelPayload> type() {
		return TYPE;
	}
}
