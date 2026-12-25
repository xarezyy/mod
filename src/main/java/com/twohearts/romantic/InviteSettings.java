package com.twohearts.romantic;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Кто отключил приглашения. Хранится в мире по UUID и переживает перезапуск. */
public class InviteSettings extends SavedData {
    private final Set<UUID> muted = new HashSet<>();

    public static InviteSettings get(MinecraftServer server) {
        // null вместо DataFixTypes: Fabric API это поддерживает, старые форматы нам чинить не нужно.
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(InviteSettings::new, InviteSettings::load, null),
                "twohearts_invites");
    }

    private static InviteSettings load(CompoundTag tag, HolderLookup.Provider registries) {
        InviteSettings settings = new InviteSettings();
        CompoundTag players = tag.getCompound("muted");
        for (String key : players.getAllKeys()) {
            settings.muted.add(UUID.fromString(key));
        }
        return settings;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag players = new CompoundTag();
        for (UUID id : muted) players.putBoolean(id.toString(), true);
        tag.put("muted", players);
        return tag;
    }

    public boolean isMuted(UUID player) {
        return muted.contains(player);
    }

    public void setMuted(UUID player, boolean value) {
        if (value) muted.add(player);
        else muted.remove(player);
        setDirty();
    }
}
