package com.minecraftunrestricted.client;

import com.minecraftunrestricted.boss.BossDefinition;
import com.minecraftunrestricted.boss.BossJson;
import com.minecraftunrestricted.kit.KitData;
import com.minecraftunrestricted.network.GiveEggPayload;
import com.minecraftunrestricted.network.GiveKitPayload;
import com.minecraftunrestricted.network.SpawnNowPayload;
import com.minecraftunrestricted.network.SpawnerConfigPayload;
import com.minecraftunrestricted.network.SpawnerState;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Client -> server requests. */
public final class ClientNetworking {
    private ClientNetworking() {
    }

    public static void giveEgg(BossDefinition def) {
        ClientPlayNetworking.send(new GiveEggPayload(BossJson.toJson(def)));
    }

    public static void giveKit(KitData kit) {
        ClientPlayNetworking.send(new GiveKitPayload(BossJson.GSON.toJson(kit)));
    }

    public static void giveStack(String json) {
        ClientPlayNetworking.send(new com.minecraftunrestricted.network.GiveStackPayload(json));
    }

    public static void tool(com.google.gson.JsonObject action) {
        ClientPlayNetworking.send(new com.minecraftunrestricted.network.ToolPayload(action.toString()));
    }

    public static void spawnNow(BossDefinition def) {
        ClientPlayNetworking.send(new SpawnNowPayload(BossJson.toJson(def)));
    }

    public static void configureSpawner(SpawnerState state) {
        ClientPlayNetworking.send(new SpawnerConfigPayload(BossJson.GSON.toJson(state)));
    }
}
