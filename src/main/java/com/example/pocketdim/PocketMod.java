package com.example.pocketdim;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public class PocketMod implements ModInitializer {
    public static final String ID = "pocketdim";
    public static final ResourceKey<Level> POCKET = ResourceKey.create(Registries.DIMENSION, id("pocket"));

    public static final EntityType<PortalEntity> PORTAL = Registry.register(
            BuiltInRegistries.ENTITY_TYPE, id("portal"),
            EntityType.Builder.<PortalEntity>of(PortalEntity::new, MobCategory.MISC)
                    .sized(1.8f, 2.7f).clientTrackingRange(8).updateInterval(20).noSave().noSummon()
                    .build("portal"));

    public static final Item KEY = Registry.register(
            BuiltInRegistries.ITEM, id("pocket_key"), new PocketKeyItem(new Item.Properties().stacksTo(1)));

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    @Override
    public void onInitialize() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(e -> e.accept(KEY));
        ServerTickEvents.END_SERVER_TICK.register(PocketManager::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> PocketManager.OPEN.clear());
        // Backup exit in case you lose the key.
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, env) ->
                dispatcher.register(Commands.literal("pocket").then(Commands.literal("leave").executes(ctx -> {
                    var player = ctx.getSource().getPlayerOrException();
                    if (player.level().dimension() == POCKET) PocketManager.leave(player);
                    return 1;
                }))));
    }
}
