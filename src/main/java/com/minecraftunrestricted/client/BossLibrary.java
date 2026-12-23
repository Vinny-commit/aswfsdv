package com.minecraftunrestricted.client;

import com.minecraftunrestricted.MinecraftUnrestricted;
import com.minecraftunrestricted.boss.BossDefinition;
import com.minecraftunrestricted.boss.BossJson;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/** The player's saved bosses, stored in config/boss_forge/bosses.json. */
public final class BossLibrary {
    private static final List<BossDefinition> BOSSES = new ArrayList<>();

    private static class Data {
        List<BossDefinition> bosses = new ArrayList<>();
    }

    private BossLibrary() {
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("minecraft_unrestricted").resolve("bosses.json");
    }

    public static List<BossDefinition> list() {
        return BOSSES;
    }

    public static void load() {
        BOSSES.clear();
        Path file = file();
        if (!Files.exists(file)) {
            return;
        }
        try {
            Data data = BossJson.GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), Data.class);
            if (data != null && data.bosses != null) {
                for (BossDefinition def : data.bosses) {
                    if (def != null) {
                        BossDefinition fixed = BossJson.fromJson(BossJson.toJson(def));
                        if (fixed != null) {
                            BOSSES.add(fixed);
                        }
                    }
                }
            }
        } catch (IOException | RuntimeException e) {
            MinecraftUnrestricted.LOGGER.error("Could not read boss library, keeping a backup copy", e);
            try {
                Files.copy(file, file.resolveSibling("bosses.broken.json"), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ignored) {
            }
        }
    }

    public static void save() {
        Path file = file();
        try {
            Files.createDirectories(file.getParent());
            Data data = new Data();
            data.bosses = BOSSES;
            Path temp = file.resolveSibling("bosses.json.tmp");
            Files.writeString(temp, BossJson.PRETTY.toJson(data), StandardCharsets.UTF_8);
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            MinecraftUnrestricted.LOGGER.error("Could not save boss library", e);
        }
    }

    public static void upsert(BossDefinition def) {
        for (int i = 0; i < BOSSES.size(); i++) {
            if (BOSSES.get(i).id.equals(def.id)) {
                BOSSES.set(i, def);
                save();
                return;
            }
        }
        BOSSES.add(def);
        save();
    }

    public static void remove(BossDefinition def) {
        BOSSES.removeIf(b -> b.id.equals(def.id));
        save();
    }
}
