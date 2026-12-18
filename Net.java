package com.racemod;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

/** Сообщения между клиентом и сервером. */
public final class Net {
    public static final int SYNC = 0, CHOOSE = 1, BUY = 2, FIREBALL = 3, WEB = 4, DASH = 5;

    public record Action(int kind, int index) implements CustomPacketPayload {
        public static final Type<Action> TYPE = new Type<>(RaceMod.id("action"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Action> CODEC = StreamCodec.of(
                (buf, a) -> {
                    buf.writeVarInt(a.kind);
                    buf.writeVarInt(a.index);
                },
                buf -> new Action(buf.readVarInt(), buf.readVarInt()));

        @Override
        public Type<Action> type() { return TYPE; }
    }

    public record State(int tier, String race, int earned, int spent, boolean free,
                        List<Integer> ranks, List<Integer> progress) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(RaceMod.id("state"));
        private static final StreamCodec<io.netty.buffer.ByteBuf, List<Integer>> INTS =
                ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list());
        public static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = StreamCodec.of(
                (buf, s) -> {
                    buf.writeVarInt(s.tier);
                    buf.writeUtf(s.race);
                    buf.writeVarInt(s.earned);
                    buf.writeVarInt(s.spent);
                    buf.writeBoolean(s.free);
                    INTS.encode(buf, s.ranks);
                    INTS.encode(buf, s.progress);
                },
                buf -> new State(buf.readVarInt(), buf.readUtf(), buf.readVarInt(), buf.readVarInt(),
                        buf.readBoolean(), INTS.decode(buf), INTS.decode(buf)));

        @Override
        public Type<State> type() { return TYPE; }
    }
}
