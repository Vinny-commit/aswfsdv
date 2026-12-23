package com.minecraftunrestricted.boss;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** JSON (de)serialisation helpers for boss definitions and the packets that carry them. */
public final class BossJson {
    public static final Gson GSON = new GsonBuilder().create();
    public static final Gson PRETTY = new GsonBuilder().setPrettyPrinting().create();

    private BossJson() {
    }

    public static String toJson(BossDefinition definition) {
        return GSON.toJson(definition);
    }

    /** Returns null when the text is not a valid boss definition. */
    public static BossDefinition fromJson(String json) {
        try {
            BossDefinition definition = GSON.fromJson(json, BossDefinition.class);
            if (definition == null) {
                return null;
            }
            if (definition.effects == null) definition.effects = new ArrayList<>();
            if (definition.drops == null) definition.drops = new ArrayList<>();
            if (definition.abilities == null) definition.abilities = new ArrayList<>();
            return definition;
        } catch (JsonParseException e) {
            return null;
        }
    }

    /** Compact text form (gzip + base64) used to keep the definition on the boss entity itself. */
    public static String pack(BossDefinition definition) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (GZIPOutputStream gzip = new GZIPOutputStream(bytes)) {
                gzip.write(toJson(definition).getBytes(StandardCharsets.UTF_8));
            }
            return Base64.getEncoder().withoutPadding().encodeToString(bytes.toByteArray());
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    public static BossDefinition unpack(String packed) {
        try (GZIPInputStream gzip = new GZIPInputStream(new ByteArrayInputStream(Base64.getDecoder().decode(packed)))) {
            return fromJson(new String(gzip.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException | IllegalArgumentException e) {
            return null;
        }
    }
}
