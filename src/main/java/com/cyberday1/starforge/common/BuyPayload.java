package com.cyberday1.starforge.common;

import com.cyberday1.starforge.adapter.Mc;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * The input revision identifies the stack the player selected, even after a swap between identical tools.
 * The server also checks the starting level and the minimum contribution the buyer expects from the table.
 */
public record BuyPayload(int container, String enchantment, int from, int to, int revision, int fromTable) implements CustomPacketPayload {
    public static final Type<BuyPayload> TYPE = new Type<>(Mc.modId("buy"));
    public static final StreamCodec<ByteBuf, BuyPayload> CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, BuyPayload::container, ByteBufCodecs.stringUtf8(TableAccess.MAX_ID_LENGTH), BuyPayload::enchantment,
        ByteBufCodecs.VAR_INT, BuyPayload::from, ByteBufCodecs.VAR_INT, BuyPayload::to,
        ByteBufCodecs.VAR_INT, BuyPayload::revision, ByteBufCodecs.VAR_INT, BuyPayload::fromTable, BuyPayload::new);

    @Override
    public Type<BuyPayload> type() {
        return TYPE;
    }
}
