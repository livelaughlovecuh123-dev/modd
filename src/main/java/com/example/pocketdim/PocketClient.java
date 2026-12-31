package com.example.pocketdim;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public class PocketClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(PocketMod.PORTAL, PortalRenderer::new);
        KeyMapping key = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.pocketdim.portal", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "category.pocketdim"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (key.consumeClick()) {
                if (client.player != null) ClientPlayNetworking.send(new OpenPortalPayload());
            }
        });
    }
}
