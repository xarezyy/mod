package com.twohearts.network;

import com.twohearts.TwoHearts;
import com.twohearts.romantic.Action;
import com.twohearts.romantic.InteractionManager;
import com.twohearts.romantic.PoseState;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.UUID;

/** Пакеты. Клиент только просит; решения принимает сервер. */
public final class Network {
    private Network() {}

    /** Клиент → сервер: пригласить партнёра. */
    public record InviteC2S(UUID target, int action) implements CustomPacketPayload {
        public static final Type<InviteC2S> TYPE = new Type<>(TwoHearts.id("invite_request"));
        public static final StreamCodec<RegistryFriendlyByteBuf, InviteC2S> CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC, InviteC2S::target,
                ByteBufCodecs.VAR_INT, InviteC2S::action,
                InviteC2S::new);

        @Override
        public Type<InviteC2S> type() { return TYPE; }
    }

    /** Клиент → сервер: 1 принять, 0 отклонить, 2 прекратить. */
    public record ReplyC2S(int reply) implements CustomPacketPayload {
        public static final Type<ReplyC2S> TYPE = new Type<>(TwoHearts.id("reply"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ReplyC2S> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, ReplyC2S::reply,
                ReplyC2S::new);

        @Override
        public Type<ReplyC2S> type() { return TYPE; }
    }

    /** Сервер → клиент: вас приглашают (action = -1 убирает приглашение). */
    public record InviteS2C(String from, int action) implements CustomPacketPayload {
        public static final Type<InviteS2C> TYPE = new Type<>(TwoHearts.id("invite"));
        public static final StreamCodec<RegistryFriendlyByteBuf, InviteS2C> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, InviteS2C::from,
                ByteBufCodecs.VAR_INT, InviteS2C::action,
                InviteS2C::new);

        @Override
        public Type<InviteS2C> type() { return TYPE; }
    }

    /** Сервер → клиент: поза игрока (action = -1 — поза снята). */
    public record PoseS2C(UUID player, int action, UUID partner, boolean initiator) implements CustomPacketPayload {
        public static final Type<PoseS2C> TYPE = new Type<>(TwoHearts.id("pose"));
        public static final StreamCodec<RegistryFriendlyByteBuf, PoseS2C> CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC, PoseS2C::player,
                ByteBufCodecs.VAR_INT, PoseS2C::action,
                UUIDUtil.STREAM_CODEC, PoseS2C::partner,
                ByteBufCodecs.BOOL, PoseS2C::initiator,
                PoseS2C::new);

        public static PoseS2C of(UUID player, PoseState state) {
            return state == null
                    ? new PoseS2C(player, -1, player, false)
                    : new PoseS2C(player, state.action().ordinal(), state.partner(), state.initiator());
        }

        @Override
        public Type<PoseS2C> type() { return TYPE; }
    }

    public static void register() {
        PayloadTypeRegistry.playC2S().register(InviteC2S.TYPE, InviteC2S.CODEC);
        PayloadTypeRegistry.playC2S().register(ReplyC2S.TYPE, ReplyC2S.CODEC);
        PayloadTypeRegistry.playS2C().register(InviteS2C.TYPE, InviteS2C.CODEC);
        PayloadTypeRegistry.playS2C().register(PoseS2C.TYPE, PoseS2C.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(InviteC2S.TYPE, (payload, context) -> {
            Action action = Action.byId(payload.action());
            if (action != null) InteractionManager.invite(context.player(), payload.target(), action);
        });
        ServerPlayNetworking.registerGlobalReceiver(ReplyC2S.TYPE, (payload, context) -> {
            switch (payload.reply()) {
                case 0 -> InteractionManager.answer(context.player(), false);
                case 1 -> InteractionManager.answer(context.player(), true);
                default -> InteractionManager.stop(context.player());
            }
        });
    }
}
