package com.example.pocketdim;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Saved with the world, so you can quit inside your pocket and still get home. */
public class PocketData extends SavedData {
    private static final Factory<PocketData> FACTORY = new Factory<>(PocketData::new, PocketData::load, null);
    private final Map<UUID, CompoundTag> players = new HashMap<>();

    public static PocketData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "pocketdim");
    }

    public CompoundTag of(UUID id) {
        return players.computeIfAbsent(id, key -> {
            CompoundTag tag = new CompoundTag();
            tag.putInt("plot", players.size());
            setDirty();
            return tag;
        });
    }

    private static PocketData load(CompoundTag tag, HolderLookup.Provider registries) {
        PocketData data = new PocketData();
        for (String key : tag.getAllKeys()) data.players.put(UUID.fromString(key), tag.getCompound(key));
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        players.forEach((id, value) -> tag.put(id.toString(), value));
        return tag;
    }
}
