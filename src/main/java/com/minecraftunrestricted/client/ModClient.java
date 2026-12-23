package com.minecraftunrestricted.client;

import com.minecraftunrestricted.MinecraftUnrestricted;
import com.minecraftunrestricted.boss.BossJson;
import com.minecraftunrestricted.gui.LibraryScreen;
import com.minecraftunrestricted.gui.SpawnerScreen;
import com.minecraftunrestricted.network.OpenSpawnerPayload;
import com.minecraftunrestricted.network.SpawnerState;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;

/** Client entrypoint: loads the libraries, adds the creative tab and the menu key. */
public class ModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BossLibrary.load();
        KitLibrary.load();
        BossTab.register();

        KeyMapping open = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.minecraft_unrestricted.open_menu", InputConstants.Type.KEYBOARD, InputConstants.KEY_RSHIFT,
                KeyMapping.Category.register(MinecraftUnrestricted.id("main"))));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (open.consumeClick()) {
                if (client.player != null && client.gui.screen() == null) {
                    client.gui.setScreen(new LibraryScreen());
                }
            }
        });

        ClientPlayNetworking.registerGlobalReceiver(OpenSpawnerPayload.TYPE, (payload, context) -> {
            SpawnerState state = BossJson.GSON.fromJson(payload.json(), SpawnerState.class);
            if (state != null) {
                context.client().gui.setScreen(new SpawnerScreen(state));
            }
        });
    }
}
