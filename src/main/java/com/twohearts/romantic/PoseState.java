package com.twohearts.romantic;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Поза игрока. Две отдельные карты нужны потому, что в одиночной игре
 * сервер и клиент живут в одной JVM.
 *
 * @param initiator true для того, кто предложил действие (он же несёт на руках)
 * @param start     игровое время начала, нужно для плавного перехода
 */
public record PoseState(Action action, UUID partner, boolean initiator, long start) {
    public static final Map<UUID, PoseState> SERVER = new ConcurrentHashMap<>();
    public static final Map<UUID, PoseState> CLIENT = new ConcurrentHashMap<>();

    public static PoseState get(boolean clientSide, UUID player) {
        return (clientSide ? CLIENT : SERVER).get(player);
    }
}
