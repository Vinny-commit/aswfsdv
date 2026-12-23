package com.minecraftunrestricted.network;

import com.google.gson.JsonObject;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Set;

/**
 * Player utilities. Every action is turned into a normal server command built only from
 * fixed words and clamped numbers, so a client cannot inject anything else.
 */
public final class ToolActions {
    public static final List<String> EFFECTS = List.of("speed", "slowness", "haste", "mining_fatigue", "strength",
            "jump_boost", "regeneration", "resistance", "fire_resistance", "water_breathing", "invisibility",
            "night_vision", "saturation", "absorption", "health_boost", "luck", "slow_falling", "glowing",
            "conduit_power", "dolphins_grace", "levitation");
    public static final List<String> ATTRIBUTES = List.of("movement_speed", "attack_damage", "max_health", "armor",
            "armor_toughness", "jump_strength", "step_height", "scale", "gravity", "attack_speed", "luck",
            "block_interaction_range", "entity_interaction_range", "safe_fall_distance");
    private static final Set<String> TIMES = Set.of("day", "noon", "night", "midnight");
    private static final Set<String> WEATHER = Set.of("clear", "rain", "thunder");
    private static final Set<String> MODES = Set.of("survival", "creative", "adventure", "spectator");

    private ToolActions() {
    }

    private static int num(JsonObject o, String key, int min, int max, int fallback) {
        try {
            double v = o.get(key).getAsDouble();
            return (int) Math.max(min, Math.min(max, v));
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static double dec(JsonObject o, String key, double min, double max, double fallback) {
        try {
            double v = o.get(key).getAsDouble();
            return Math.max(min, Math.min(max, v));
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static String str(JsonObject o, String key) {
        try {
            return o.get(key).getAsString();
        } catch (RuntimeException e) {
            return "";
        }
    }

    public static void handle(ServerPlayer player, JsonObject o) {
        MinecraftServer server = player.level().getServer();
        if (server == null) {
            return;
        }
        String who = player.getName().getString();
        if (!who.matches("[A-Za-z0-9_]{1,16}")) {
            return;
        }
        String action = str(o, "action");
        String cmd = null;
        switch (action) {
            case "flight" -> {
                boolean on = o.has("on") && o.get("on").getAsBoolean();
                player.getAbilities().mayfly = on;
                if (!on) {
                    player.getAbilities().flying = false;
                }
                player.onUpdateAbilities();
                say(player, "Flight " + (on ? "on" : "off"));
                return;
            }
            case "invincible" -> {
                boolean on = o.has("on") && o.get("on").getAsBoolean();
                player.getAbilities().invulnerable = on;
                player.onUpdateAbilities();
                say(player, "Invincibility " + (on ? "on" : "off"));
                return;
            }
            case "time" -> {
                String v = str(o, "value");
                if (TIMES.contains(v)) {
                    cmd = "time set " + v;
                }
            }
            case "weather" -> {
                String v = str(o, "value");
                if (WEATHER.contains(v)) {
                    cmd = "weather " + v;
                }
            }
            case "gamemode" -> {
                String v = str(o, "value");
                if (MODES.contains(v)) {
                    cmd = "gamemode " + v + " " + who;
                }
            }
            case "xp" -> cmd = "xp add " + who + " " + num(o, "amount", -10000, 10000, 10) + " levels";
            case "effect" -> {
                String id = str(o, "id");
                if (EFFECTS.contains(id)) {
                    cmd = "effect give " + who + " minecraft:" + id + " infinite " + num(o, "level", 0, 255, 0) + " true";
                }
            }
            case "clear_effects" -> cmd = "effect clear " + who;
            case "heal" -> {
                run(server, player, "effect give " + who + " minecraft:instant_health 1 20 true");
                cmd = "effect give " + who + " minecraft:saturation 1 20 true";
            }
            case "attribute" -> {
                String id = str(o, "id");
                if (ATTRIBUTES.contains(id)) {
                    boolean reset = o.has("reset") && o.get("reset").getAsBoolean();
                    cmd = "attribute " + who + " minecraft:" + id + " base "
                            + (reset ? "reset" : "set " + dec(o, "value", 0, 1024, 1));
                }
            }
            default -> {
            }
        }
        if (cmd != null) {
            run(server, player, cmd);
            say(player, "Done");
        }
    }

    private static void run(MinecraftServer server, ServerPlayer player, String cmd) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), cmd);
    }

    private static void say(ServerPlayer player, String text) {
        player.sendSystemMessage(Component.literal(text).withStyle(ChatFormatting.GREEN), true);
    }
}
