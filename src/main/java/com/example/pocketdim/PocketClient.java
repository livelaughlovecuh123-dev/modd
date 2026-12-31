package com.example.pocketdim;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.lwjgl.glfw.GLFW;

public class PocketClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(PocketMod.PORTAL, PortalRenderer::new);
        String[] names = {"portal", "heaven", "hell", "wings"};
        int[] defaults = {GLFW.GLFW_KEY_G, GLFW.GLFW_KEY_H, GLFW.GLFW_KEY_J, GLFW.GLFW_KEY_V};
        KeyMapping[] keys = new KeyMapping[4];
        for (int i = 0; i < 4; i++) {
            keys[i] = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                    "key.pocketdim." + names[i], InputConstants.Type.KEYSYM, defaults[i], "category.pocketdim"));
        }
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            for (int i = 0; i < 4; i++) {
                while (keys[i].consumeClick()) {
                    if (client.player != null) ClientPlayNetworking.send(new OpenPortalPayload(i));
                }
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(WingsPayload.TYPE, (payload, context) -> {
            if (payload.on()) WingsLayer.WINGED.add(payload.player());
            else WingsLayer.WINGED.remove(payload.player());
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> WingsLayer.WINGED.clear());
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof PlayerRenderer player) helper.register(new WingsLayer(player));
        });
    }
}
