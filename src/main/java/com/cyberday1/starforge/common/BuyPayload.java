package com.cyberday1.starforge.common;

import com.cyberday1.starforge.adapter.Mc;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * The input revision identifies the stack the player selected, even after a swap between identical tools.
 * The server checks the starting level and the payment terms shown with the Enchant button.
 */
public record BuyPayload(int container, String enchantment, int from, int to, int revision, Payment payment) implements CustomPacketPayload {
    /** A client may refuse a worse deal. Only the server can waive payment. */
    public record Payment(int fromTable, boolean free) {
        private static final StreamCodec<ByteBuf, Payment> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Payment::fromTable, ByteBufCodecs.BOOL, Payment::free, Payment::new);
    }

    public static final Type<BuyPayload> TYPE = new Type<>(Mc.modId("buy"));
    public static final StreamCodec<ByteBuf, BuyPayload> CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, BuyPayload::container, ByteBufCodecs.stringUtf8(TableAccess.MAX_ID_LENGTH), BuyPayload::enchantment,
        ByteBufCodecs.VAR_INT, BuyPayload::from, ByteBufCodecs.VAR_INT, BuyPayload::to,
        ByteBufCodecs.VAR_INT, BuyPayload::revision, Payment.CODEC, BuyPayload::payment, BuyPayload::new);

    @Override
    public Type<BuyPayload> type() {
        return TYPE;
    }
}
