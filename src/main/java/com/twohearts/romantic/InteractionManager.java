package com.twohearts.romantic;

import com.twohearts.items.ModItems;
import com.twohearts.network.Network;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Единственный источник истины: приглашения и активные взаимодействия на сервере. */
public final class InteractionManager {
    private static final double INVITE_RANGE = 4.0;
    private static final int INVITE_TICKS = 20 * 20;
    private static final int COOLDOWN_TICKS = 20 * 5;

    private record Invite(UUID from, Action action, int expiresAt) {}

    private static final class Session {
        Action action;
        UUID first;
        UUID second;
        int startTick;
        Vec3 firstAnchor;
        Vec3 secondAnchor;
    }

    private static final Map<UUID, Invite> INVITES = new HashMap<>();
    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    private static final Map<UUID, Integer> COOLDOWNS = new HashMap<>();

    private InteractionManager() {}

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(InteractionManager::tick);
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer player) forget(player);
        });
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, from, to) -> forget(player));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sendAll(handler.getPlayer()));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) forget(player);
            INVITES.clear();
            SESSIONS.clear();
            COOLDOWNS.clear();
            PoseState.SERVER.clear();
        });
        // Пассажир не должен задыхаться, если его пронесли вплотную к стене.
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
                !(source.is(DamageTypes.IN_WALL) && entity.isPassenger()
                        && PoseState.SERVER.containsKey(entity.getUUID())));
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (level.isClientSide || hand != InteractionHand.MAIN_HAND
                    || !(player instanceof ServerPlayer serverPlayer)
                    || player.isSpectator() || player.isShiftKeyDown() || player.isPassenger()
                    || !player.getMainHandItem().isEmpty()) {
                return InteractionResult.PASS;
            }
            return sitOnBlock(serverPlayer, hit.getBlockPos()) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        });
    }

    // ---------- приглашения ----------

    public static void invite(ServerPlayer from, UUID targetId, Action action) {
        if (action == Action.SIT) {
            sitOnGround(from);
            return;
        }
        MinecraftServer server = from.server;
        ServerPlayer target = server.getPlayerList().getPlayer(targetId);
        if (target == null || target == from) {
            say(from, "Рядом нет партнёра.");
            return;
        }
        if (!nearby(from, target)) {
            say(from, "Подойди поближе ❤");
            return;
        }
        if (InviteSettings.get(server).isMuted(targetId)) {
            say(from, "Партнёр пока отключил приглашения.");
            return;
        }
        int now = server.getTickCount();
        if (COOLDOWNS.getOrDefault(from.getUUID(), 0) > now) {
            say(from, "Не так быстро, подожди пару секунд.");
            return;
        }
        COOLDOWNS.put(from.getUUID(), now + COOLDOWN_TICKS);
        INVITES.put(targetId, new Invite(from.getUUID(), action, now + INVITE_TICKS));
        ServerPlayNetworking.send(target, new Network.InviteS2C(
                from.getGameProfile().getName(), action.ordinal()));
        say(from, "Приглашение отправлено: " + action.title);
    }

    public static void answer(ServerPlayer target, boolean accept) {
        Invite invite = INVITES.remove(target.getUUID());
        ServerPlayNetworking.send(target, new Network.InviteS2C("", -1));
        if (invite == null) return;
        ServerPlayer from = target.server.getPlayerList().getPlayer(invite.from());
        if (from == null) return;
        if (!accept) {
            say(from, "Сейчас не получится 🤍");
            return;
        }
        if (!nearby(from, target)) {
            say(target, "Вы разошлись слишком далеко.");
            return;
        }
        start(from, target, invite.action());
    }

    private static boolean nearby(ServerPlayer a, ServerPlayer b) {
        return a.level() == b.level() && a.distanceTo(b) <= INVITE_RANGE
                && a.isAlive() && b.isAlive() && !a.isSpectator() && !b.isSpectator()
                && !a.isSleeping() && !b.isSleeping();
    }

    // ---------- запуск ----------

    private static void start(ServerPlayer from, ServerPlayer to, Action action) {
        if (action == Action.TEA && !(from.getMainHandItem().is(ModItems.HOT_COCOA)
                && to.getMainHandItem().is(ModItems.HOT_COCOA))) {
            both(from, to, "Обоим нужно взять в руку горячее какао ☕");
            return;
        }
        // Если партнёр уже сидит, «посиделки» начинаются на его месте.
        PoseState targetPose = PoseState.SERVER.get(to.getUUID());
        boolean targetSits = action.kind == Action.Kind.SEATED && targetPose != null
                && targetPose.action() == Action.SIT && to.getVehicle() instanceof SeatEntity;

        stop(from);
        if (targetSits) drop(to.getUUID());
        else stop(to);

        if (from.isPassenger() || from.isVehicle() || (!targetSits && (to.isPassenger() || to.isVehicle()))) {
            both(from, to, "Сначала слезьте с того, на чём сидите.");
            return;
        }

        boolean ok = switch (action.kind) {
            case STANDING -> face(from, to, action);
            case HANDS -> true;
            case CARRY -> true;
            case SEATED -> seatBoth(from, to, action, targetSits);
            case SOLO -> false;
        };
        if (!ok) {
            both(from, to, "Здесь не хватает места.");
            return;
        }

        open(action, from, to);
        if (action.kind == Action.Kind.CARRY) {
            if (!to.startRiding(from, true)) {
                stop(from);
                return;
            }
            // Сам «носильщик» не отслеживает себя, поэтому пакет о пассажире шлём ему вручную.
            from.connection.send(new ClientboundSetPassengersPacket(from));
        }
        play(from, SoundEvents.AMETHYST_BLOCK_CHIME, 1.4F);
    }

    private static boolean face(ServerPlayer from, ServerPlayer to, Action action) {
        double dx = to.getX() - from.getX();
        double dz = to.getZ() - from.getZ();
        float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
        Vec3 spot;
        float fromYaw = yaw;
        float toYaw = yaw + 180.0F;
        if (action == Action.HUG_BACK) {
            toYaw = to.getYRot();
            fromYaw = toYaw;
            spot = to.position().subtract(Vec3.directionFromRotation(0, toYaw).scale(0.4));
        } else {
            double length = Math.max(0.01, Math.sqrt(dx * dx + dz * dz));
            double gap = action == Action.WISH ? 1.0 : 0.65;
            spot = new Vec3(to.getX() - dx / length * gap, to.getY(), to.getZ() - dz / length * gap);
        }
        if (Math.abs(from.getY() - to.getY()) > 0.6
                || !from.level().noCollision(from, from.getBoundingBox().move(spot.subtract(from.position())))) {
            return false;
        }
        from.connection.teleport(spot.x, spot.y, spot.z, fromYaw, 0.0F);
        to.connection.teleport(to.getX(), to.getY(), to.getZ(), toYaw, 0.0F);
        return true;
    }

    private static boolean seatBoth(ServerPlayer from, ServerPlayer to, Action action, boolean targetSits) {
        double gap = action == Action.SIT_TOGETHER || action == Action.TEA ? 0.8 : 0.62;
        Vec3 surface;
        float yaw;
        if (targetSits) {
            surface = to.getVehicle().position();
            yaw = to.getVehicle().getYRot();
        } else {
            if (!to.onGround()) return false;
            surface = to.position();
            yaw = to.getYRot();
        }
        Vec3 spot = Seats.beside(to.serverLevel(), surface, yaw, gap);
        if (spot == null) return false;
        if (!targetSits && !Seats.sit(to, surface, yaw)) return false;
        if (!Seats.sit(from, spot, yaw)) {
            to.stopRiding();
            return false;
        }
        return true;
    }

    private static void sitOnGround(ServerPlayer player) {
        if (player.isPassenger() || player.isVehicle() || !player.onGround() || player.isSpectator()) return;
        stop(player);
        if (Seats.sit(player, player.position(), player.getYRot())) {
            open(Action.SIT, player, player);
        }
    }

    private static boolean sitOnBlock(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        BlockState state = level.getBlockState(pos);
        boolean stair = state.getBlock() instanceof StairBlock && state.getValue(StairBlock.HALF) == Half.BOTTOM;
        boolean slab = state.getBlock() instanceof SlabBlock && state.getValue(SlabBlock.TYPE) == SlabType.BOTTOM;
        if (!stair && !slab) return false;
        if (!level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) return false;
        Vec3 surface = new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        if (player.position().distanceTo(surface) > 2.5) return false;
        boolean taken = !level.getEntitiesOfClass(SeatEntity.class,
                new net.minecraft.world.phys.AABB(pos)).isEmpty();
        if (taken) return false;
        float yaw = stair ? state.getValue(StairBlock.FACING).getOpposite().toYRot() : player.getYRot();
        stop(player);
        if (!Seats.sit(player, surface, yaw)) return false;
        open(Action.SIT, player, player);
        return true;
    }

    private static void open(Action action, ServerPlayer first, ServerPlayer second) {
        Session session = new Session();
        session.action = action;
        session.first = first.getUUID();
        session.second = second.getUUID();
        session.startTick = first.server.getTickCount();
        session.firstAnchor = first.position();
        session.secondAnchor = second.position();
        SESSIONS.put(session.first, session);
        SESSIONS.put(session.second, session);
        long time = first.level().getGameTime();
        publish(first.server, session.first, new PoseState(action, session.second, true, time));
        if (!session.first.equals(session.second)) {
            publish(first.server, session.second, new PoseState(action, session.first, false, time));
        }
    }

    // ---------- завершение ----------

    /** Прекращает действие игрока; партнёр освобождается вместе с ним. */
    public static void stop(ServerPlayer player) {
        Session session = SESSIONS.get(player.getUUID());
        if (session != null) end(player.server, session, false);
    }

    /** Полная очистка: выход, смерть, смена измерения. */
    public static void forget(ServerPlayer player) {
        stop(player);
        UUID id = player.getUUID();
        INVITES.remove(id);
        INVITES.values().removeIf(invite -> invite.from().equals(id));
    }

    /** Убирает запись о действии, не поднимая игрока с места. */
    private static void drop(UUID id) {
        SESSIONS.remove(id);
        PoseState.SERVER.remove(id);
    }

    private static void end(MinecraftServer server, Session session, boolean finished) {
        SESSIONS.remove(session.first);
        SESSIONS.remove(session.second);
        publish(server, session.first, null);
        publish(server, session.second, null);

        ServerPlayer first = server.getPlayerList().getPlayer(session.first);
        ServerPlayer second = server.getPlayerList().getPlayer(session.second);
        switch (session.action.kind) {
            case CARRY -> {
                if (first != null && second != null) {
                    if (second.getVehicle() == first) second.stopRiding();
                    first.connection.send(new ClientboundSetPassengersPacket(first));
                    // Носильщик стоит в свободном месте, значит и партнёр там не застрянет.
                    if (second.level() == first.level() && first.isAlive() && second.isAlive()) {
                        second.teleportTo(first.serverLevel(), first.getX(), first.getY(), first.getZ(),
                                second.getYRot(), second.getXRot());
                    }
                }
            }
            case SEATED, SOLO -> {
                if (first != null && first.getVehicle() instanceof SeatEntity) first.stopRiding();
                if (second != null && second != first && second.getVehicle() instanceof SeatEntity) second.stopRiding();
            }
            default -> {}
        }

        if (finished && session.action == Action.TEA && first != null && second != null) {
            for (ServerPlayer player : List.of(first, second)) {
                if (player.getMainHandItem().is(ModItems.HOT_COCOA)) {
                    player.getMainHandItem().shrink(1);
                    player.getFoodData().eat(4, 0.4F);
                    player.addEffect(new MobEffectInstance(ModItems.WARMTH, 20 * 120));
                }
            }
        }
    }

    // ---------- тик ----------

    private static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        for (UUID id : new ArrayList<>(INVITES.keySet())) {
            if (INVITES.get(id).expiresAt() > now) continue;
            INVITES.remove(id);
            ServerPlayer target = server.getPlayerList().getPlayer(id);
            if (target != null) ServerPlayNetworking.send(target, new Network.InviteS2C("", -1));
        }
        for (Session session : new HashSet<>(SESSIONS.values())) {
            ServerPlayer first = server.getPlayerList().getPlayer(session.first);
            ServerPlayer second = server.getPlayerList().getPlayer(session.second);
            if (first == null || second == null) {
                end(server, session, false);
                continue;
            }
            int age = now - session.startTick;
            if (session.action.duration > 0 && age >= session.action.duration) {
                end(server, session, true);
            } else if (broken(session, first, second, age)) {
                end(server, session, false);
            } else {
                effects(session.action, first, second, age);
            }
        }
    }

    private static boolean broken(Session s, ServerPlayer first, ServerPlayer second, int age) {
        if (!first.isAlive() || !second.isAlive() || first.level() != second.level()) return true;
        boolean sneak = age > 10 && (first.isShiftKeyDown() || second.isShiftKeyDown());
        return switch (s.action.kind) {
            case STANDING -> sneak || age > 10 && (first.position().distanceTo(s.firstAnchor) > 0.9
                    || second.position().distanceTo(s.secondAnchor) > 0.9);
            case HANDS -> first.distanceTo(second) > 3.0 || first.isPassenger() || second.isPassenger();
            case CARRY -> second.getVehicle() != first || sneak || first.isFallFlying() || first.isSwimming();
            case SEATED -> !(first.getVehicle() instanceof SeatEntity && second.getVehicle() instanceof SeatEntity);
            case SOLO -> !(first.getVehicle() instanceof SeatEntity);
        };
    }

    private static void effects(Action action, ServerPlayer first, ServerPlayer second, int age) {
        Vec3 middle = first.position().add(second.position()).scale(0.5);
        switch (action) {
            case KISS -> {
                if (age == 16) {
                    particles(first, ParticleTypes.HEART, middle.add(0, 1.9, 0), 6, 0.25);
                    play(first, SoundEvents.CHICKEN_EGG, 1.8F);
                }
            }
            case HUG, HUG_BACK, HUG_LONG, HOLD_HANDS -> {
                if (age % 30 == 10) particles(first, ParticleTypes.HEART, middle.add(0, 2.0, 0), 1, 0.3);
            }
            case LEAN -> {
                if (age % 20 == 0) particles(first, ParticleTypes.SNOWFLAKE, middle.add(0, 1.8, 0), 3, 0.7);
                if (age % 40 == 20) particles(first, ParticleTypes.HEART, middle.add(0, 1.7, 0), 1, 0.2);
            }
            case TEA -> {
                if (age % 8 == 0) {
                    particles(first, ParticleTypes.CLOUD, first.position().add(0, 1.2, 0), 1, 0.15);
                    particles(first, ParticleTypes.CLOUD, second.position().add(0, 1.2, 0), 1, 0.15);
                }
                if (age % 40 == 20) play(first, SoundEvents.GENERIC_DRINK, 1.1F);
            }
            case SLEEP -> {
                if (age % 30 == 0) particles(first, ParticleTypes.NOTE, middle.add(0, 1.9, 0), 1, 0.1);
            }
            case WISH -> {
                if (age % 5 == 0) particles(first, ParticleTypes.END_ROD, middle.add(0, 1.0 + age / 30.0, 0), 4, 0.3);
                if (age == 40) play(first, SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F);
            }
            default -> {}
        }
    }

    private static void particles(ServerPlayer player, ParticleOptions type, Vec3 pos, int count, double spread) {
        player.serverLevel().sendParticles(type, pos.x, pos.y, pos.z, count, spread, spread / 2, spread, 0.01);
    }

    private static void play(ServerPlayer player, SoundEvent sound, float pitch) {
        player.level().playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 0.7F, pitch);
    }

    // ---------- синхронизация ----------

    private static void publish(MinecraftServer server, UUID id, PoseState state) {
        if (state == null) PoseState.SERVER.remove(id);
        else PoseState.SERVER.put(id, state);
        Network.PoseS2C packet = Network.PoseS2C.of(id, state);
        for (ServerPlayer viewer : server.getPlayerList().getPlayers()) {
            ServerPlayNetworking.send(viewer, packet);
        }
    }

    private static void sendAll(ServerPlayer viewer) {
        PoseState.SERVER.forEach((id, state) -> ServerPlayNetworking.send(viewer, Network.PoseS2C.of(id, state)));
    }

    private static void say(ServerPlayer player, String text) {
        player.displayClientMessage(Component.literal(text), true);
    }

    private static void both(ServerPlayer a, ServerPlayer b, String text) {
        say(a, text);
        say(b, text);
    }
}
