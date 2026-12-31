package com.example.pocketdim;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;

public class PocketMod implements ModInitializer {
    public static final String ID = "pocketdim";
    public static final ResourceKey<Level> POCKET = ResourceKey.create(Registries.DIMENSION, id("pocket"));
    public static final ResourceKey<Level> HEAVEN = ResourceKey.create(Registries.DIMENSION, id("heaven"));
    public static final ResourceKey<Level> HELL = ResourceKey.create(Registries.DIMENSION, id("hell"));

    public static final EntityType<PortalEntity> PORTAL = Registry.register(
            BuiltInRegistries.ENTITY_TYPE, id("portal"),
            EntityType.Builder.<PortalEntity>of(PortalEntity::new, MobCategory.MISC)
                    .sized(1.8f, 2.7f).clientTrackingRange(8).updateInterval(20).noSave().noSummon()
                    .build("portal"));

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playC2S().register(OpenPortalPayload.TYPE, OpenPortalPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(OpenPortalPayload.TYPE,
                (payload, context) -> PocketManager.onKey(context.player(), payload.action()));
        PayloadTypeRegistry.playS2C().register(WingsPayload.TYPE, WingsPayload.CODEC);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> PocketManager.onJoin(handler.player));
        ServerTickEvents.END_SERVER_TICK.register(PocketManager::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> PocketManager.OPEN.clear());
        // Backup exit as a command.
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, env) ->
                dispatcher.register(Commands.literal("pocket").then(Commands.literal("leave").executes(ctx -> {
                    var player = ctx.getSource().getPlayerOrException();
                    if (PocketManager.isRealm(player.level())) PocketManager.leave(player);
                    return 1;
                }))));
    }
}
