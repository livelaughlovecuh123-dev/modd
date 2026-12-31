package com.example.pocketdim;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public class PocketManager {
    // Set to false to keep your normal game mode inside the pocket.
    private static final boolean CREATIVE_INSIDE = true;
    private static final int FLOOR_Y = 64, RADIUS = 24, SPACING = 2048;

    static final Map<UUID, PortalEntity> OPEN = new HashMap<>();
    private static final Map<ServerPlayer, PortalEntity> PENDING = new LinkedHashMap<>();

    static void openInFront(ServerPlayer player) {
        Vec3 pos = player.position().add(Vec3.directionFromRotation(0, player.getYRot()).scale(2.5));
        PortalEntity portal = spawn(player.serverLevel(), pos, player.getYRot(), player.getUUID(), false);
        if (portal == null) {
            player.displayClientMessage(Component.literal("Not enough room for a portal here."), true);
        }
    }

    private static PortalEntity spawn(ServerLevel level, Vec3 pos, float yaw, UUID owner, boolean arrivalOnly) {
        PortalEntity portal = new PortalEntity(PocketMod.PORTAL, level);
        portal.moveTo(pos.x, pos.y, pos.z, yaw, 0);
        if (!arrivalOnly && !level.noCollision(portal.getBoundingBox().deflate(0.4, 0.05, 0.4))) return null;
        portal.owner = owner;
        portal.arrivalOnly = arrivalOnly;
        PortalEntity old = OPEN.put(owner, portal);
        if (old != null && !old.isRemoved()) old.close();
        level.addFreshEntity(portal);
        return portal;
    }

    /** Teleport after entities finish ticking, which is safer. */
    static void useLater(ServerPlayer player, PortalEntity portal) {
        PENDING.put(player, portal);
    }

    static void tick(MinecraftServer server) {
        PENDING.forEach((player, portal) -> {
            if (player.level().dimension() == PocketMod.POCKET) leave(player);
            else enter(player, portal);
            portal.close();
        });
        PENDING.clear();

        List<ServerPlayer> players = new ArrayList<>(server.getPlayerList().getPlayers());
        for (ServerPlayer player : players) {
            if (!player.isAlive()) continue;
            CompoundTag data = PocketData.get(server).of(player.getUUID());
            if (player.level().dimension() == PocketMod.POCKET) {
                if (player.getY() < FLOOR_Y - 30) { // fell off the island
                    player.fallDistance = 0;
                    Vec3 c = center(data);
                    player.teleportTo(player.serverLevel(), c.x, c.y, c.z, player.getYRot(), player.getXRot());
                }
            } else if (data.getBoolean("inside")) {
                restore(server, player, data); // left by the portal, death, command, etc.
            }
        }
    }

    private static void enter(ServerPlayer player, PortalEntity portal) {
        MinecraftServer server = player.getServer();
        ServerLevel pocket = server.getLevel(PocketMod.POCKET);
        if (pocket == null) {
            player.sendSystemMessage(Component.literal("Pocket dimension is missing. Restart the world."));
            return;
        }
        CompoundTag data = PocketData.get(server).of(player.getUUID());
        data.putString("dim", player.level().dimension().location().toString());
        data.putDouble("x", portal.getX());
        data.putDouble("y", portal.getY());
        data.putDouble("z", portal.getZ());
        data.putFloat("yaw", portal.getYRot());
        data.putString("mode", player.gameMode.getGameModeForPlayer().getName());
        data.putBoolean("inside", true);

        buildIsland(pocket, data);
        Vec3 c = center(data);
        player.fallDistance = 0;
        player.teleportTo(pocket, c.x, c.y, c.z, 0, 0);
        if (CREATIVE_INSIDE) player.setGameMode(GameType.CREATIVE);
        PocketData.get(server).setDirty();
        chime(pocket, c);
    }

    static void leave(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        CompoundTag data = PocketData.get(server).of(player.getUUID());
        player.stopRiding();
        player.fallDistance = 0;

        if (!data.contains("dim")) { // got here without a portal
            ServerLevel overworld = server.overworld();
            BlockPos s = overworld.getSharedSpawnPos();
            player.teleportTo(overworld, s.getX() + 0.5, s.getY(), s.getZ() + 0.5, 0, 0);
            return;
        }
        ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(data.getString("dim")));
        ServerLevel home = server.getLevel(key) != null ? server.getLevel(key) : server.overworld();
        Vec3 door = new Vec3(data.getDouble("x"), data.getDouble("y"), data.getDouble("z"));
        float yaw = data.getFloat("yaw");
        Vec3 out = door.subtract(Vec3.directionFromRotation(0, yaw).scale(1.5));

        restore(server, player, data);
        player.teleportTo(home, out.x, out.y, out.z, yaw + 180, 0);
        spawn(home, door, yaw, player.getUUID(), true); // the same portal reopens
        chime(home, out);
    }

    private static void restore(MinecraftServer server, ServerPlayer player, CompoundTag data) {
        if (CREATIVE_INSIDE) player.setGameMode(GameType.byName(data.getString("mode"), GameType.SURVIVAL));
        data.putBoolean("inside", false);
        PocketData.get(server).setDirty();
    }

    private static Vec3 center(CompoundTag data) {
        return new Vec3(data.getInt("plot") * SPACING + 0.5, FLOOR_Y + 1, 0.5);
    }

    private static void buildIsland(ServerLevel level, CompoundTag data) {
        if (data.getBoolean("built")) return;
        int cx = data.getInt("plot") * SPACING;
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > RADIUS) continue;
                int depth = 2 + (int) ((RADIUS - d) / 3); // tapered floating island
                for (int y = 0; y <= depth; y++) {
                    var block = y == 0 ? Blocks.GRASS_BLOCK : y < 3 ? Blocks.DIRT : Blocks.STONE;
                    level.setBlock(new BlockPos(cx + x, FLOOR_Y - y, z), block.defaultBlockState(), 2);
                }
            }
        }
        data.putBoolean("built", true);
    }

    private static void chime(ServerLevel level, Vec3 p) {
        level.playSound(null, p.x, p.y, p.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1f, 0.8f);
    }
}
