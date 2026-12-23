package com.minecraftunrestricted;

import com.minecraftunrestricted.block.ModBlocks;
import com.minecraftunrestricted.boss.BossEggs;
import com.minecraftunrestricted.boss.BossManager;
import com.minecraftunrestricted.network.ModNetworking;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Common entrypoint (client, integrated server and dedicated server). */
public class MinecraftUnrestricted implements ModInitializer {
    public static final String MOD_ID = "minecraft_unrestricted";
    public static final Logger LOGGER = LoggerFactory.getLogger("Minecraft Unrestricted");

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ModBlocks.register();
        ModNetworking.registerPayloadTypes();
        ModNetworking.registerServerReceivers();
        BossEggs.registerEvents();
        BossManager.init();
        LOGGER.info("Minecraft Unrestricted initialised");
    }
}
