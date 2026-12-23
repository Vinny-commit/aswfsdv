package com.minecraftunrestricted.client;

import com.minecraftunrestricted.MinecraftUnrestricted;
import com.minecraftunrestricted.boss.BossJson;
import com.minecraftunrestricted.kit.KitData;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/** The player's saved kits, stored in config/minecraft_unrestricted/kits.json. */
public final class KitLibrary {
    private static final List<KitData> KITS = new ArrayList<>();

    private static class Data {
        List<KitData> kits = new ArrayList<>();
    }

    private KitLibrary() {
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("minecraft_unrestricted").resolve("kits.json");
    }

    public static List<KitData> list() {
        return KITS;
    }

    public static void load() {
        KITS.clear();
        Path file = file();
        if (!Files.exists(file)) {
            return;
        }
        try {
            Data data = BossJson.GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), Data.class);
            if (data != null && data.kits != null) {
                for (KitData kit : data.kits) {
                    if (kit != null && kit.items != null) {
                        KITS.add(kit);
                    }
                }
            }
        } catch (IOException | RuntimeException e) {
            MinecraftUnrestricted.LOGGER.error("Could not read kit library", e);
        }
    }

    public static void save() {
        Path file = file();
        try {
            Files.createDirectories(file.getParent());
            Data data = new Data();
            data.kits = KITS;
            Path temp = file.resolveSibling("kits.json.tmp");
            Files.writeString(temp, BossJson.PRETTY.toJson(data), StandardCharsets.UTF_8);
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            MinecraftUnrestricted.LOGGER.error("Could not save kit library", e);
        }
    }

    public static void add(KitData kit) {
        KITS.add(kit);
        save();
    }

    public static void remove(KitData kit) {
        KITS.remove(kit);
        save();
    }
}
