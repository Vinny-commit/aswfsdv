package com.minecraftunrestricted.boss;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Everything that describes one custom boss. Plain public fields so Gson can read and
 * write it; the same JSON is stored in the client library, inside spawn eggs and in the
 * spawner block.
 */
public class BossDefinition {
    public static final int MAX_LIST = 8;

    public String id = UUID.randomUUID().toString();
    public String name = "Custom Boss";
    public String nameColor = "gold";
    public boolean nameBold = true;
    public String entityType = "minecraft:zombie";
    public boolean baby = false;
    public boolean glowing = false;
    public boolean nameVisible = true;

    public double health = 200;
    public double damage = 8;
    public double armor = 0;
    public double toughness = 0;
    public double knockbackResistance = 0;
    public double speedMultiplier = 1.0;
    public double scale = 1.0;
    public double followRange = 40;
    public int xpReward = 0;

    /** Item ids. Empty = keep what the mob spawns with, "none" = nothing in that slot. */
    public String mainHand = "";
    public String offHand = "";
    public String head = "";
    public String chest = "";
    public String legs = "";
    public String feet = "";
    public boolean dropGear = false;

    public boolean bossBar = true;
    public String barTitle = "";
    public String barColor = "PURPLE";
    public String barStyle = "PROGRESS";
    public boolean darkenSky = false;
    public boolean dragonMusic = false;
    public boolean thickenFog = false;
    public int barRange = 64;

    public boolean killMinionsOnDeath = true;
    public String spawnMessage = "";
    public String deathMessage = "";

    public List<EffectEntry> effects = new ArrayList<>();
    public List<DropEntry> drops = new ArrayList<>();
    public List<AbilityEntry> abilities = new ArrayList<>();

    public static class EffectEntry {
        public String effect = "minecraft:strength";
        public int amplifier = 1;
    }

    public static class DropEntry {
        public String item = "minecraft:diamond";
        public int count = 1;
    }

    public static final String SUMMON = "SUMMON";
    public static final String LIGHTNING = "LIGHTNING";
    public static final String AURA = "AURA";
    public static final String HEAL = "HEAL";
    public static final List<String> ABILITY_TYPES = List.of(SUMMON, LIGHTNING, AURA, HEAL);

    public static class AbilityEntry {
        public String type = SUMMON;
        public double intervalSec = 5;
        /** The ability only runs while the boss is at or below this health percentage. */
        public int belowHealthPercent = 100;

        // SUMMON
        public String entity = "minecraft:zombie";
        public int count = 10;
        public int maxAlive = 60;
        public double healthMultiplier = 0.5;
        public double damageMultiplier = 0.8;
        public boolean baby = false;

        // LIGHTNING / AURA
        public double radius = 16;
        // AURA
        public String effect = "minecraft:slowness";
        public int amplifier = 1;
        public double durationSec = 5;
        // HEAL
        public double healPercent = 5;

        public String summary() {
            return switch (type) {
                case SUMMON -> "Summon " + count + " " + shortId(entity) + " / " + trim(intervalSec) + "s";
                case LIGHTNING -> "Lightning / " + trim(intervalSec) + "s";
                case AURA -> shortId(effect) + " aura / " + trim(intervalSec) + "s";
                default -> "Heal " + trim(healPercent) + "% / " + trim(intervalSec) + "s";
            };
        }
    }

    // ------------------------------------------------------------------ helpers

    public static String trim(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }

    public static String shortId(String id) {
        int colon = id.indexOf(':');
        return colon >= 0 ? id.substring(colon + 1) : id;
    }

    public BossDefinition copy() {
        return BossJson.fromJson(BossJson.toJson(this));
    }

    private static Identifier parseId(String id) {
        return Identifier.tryParse(id == null ? "" : id.trim());
    }

    public static Optional<EntityType<?>> entityType(String id) {
        Identifier identifier = parseId(id);
        if (identifier == null) {
            return Optional.empty();
        }
        return BuiltInRegistries.ENTITY_TYPE.getOptional(identifier).map(type -> (EntityType<?>) type);
    }

    public static Optional<Item> item(String id) {
        Identifier identifier = parseId(id);
        if (identifier == null) {
            return Optional.empty();
        }
        return BuiltInRegistries.ITEM.getOptional(identifier);
    }

    public static Optional<Holder<MobEffect>> effect(String id) {
        Identifier identifier = parseId(id);
        if (identifier == null) {
            return Optional.empty();
        }
        return BuiltInRegistries.MOB_EFFECT.get(identifier).map(holder -> (Holder<MobEffect>) holder);
    }

    /** True for living mobs that can be spawned as a boss or minion. */
    public static boolean isBossCapable(EntityType<?> type) {
        return type.canSummon() && DefaultAttributes.hasSupplier(type)
                && type != EntityTypes.PLAYER && type != EntityTypes.ARMOR_STAND;
    }

    public BossEvent.BossBarColor barColorEnum() {
        try {
            return BossEvent.BossBarColor.valueOf(barColor.toUpperCase());
        } catch (IllegalArgumentException | NullPointerException e) {
            return BossEvent.BossBarColor.PURPLE;
        }
    }

    public BossEvent.BossBarOverlay barStyleEnum() {
        try {
            return BossEvent.BossBarOverlay.valueOf(barStyle.toUpperCase());
        } catch (IllegalArgumentException | NullPointerException e) {
            return BossEvent.BossBarOverlay.PROGRESS;
        }
    }

    // ------------------------------------------------------------------ validation

    /**
     * Returns a human readable problem, or null if the definition is fine. Nothing is
     * clamped silently: out-of-range values are rejected with a message.
     */
    public String validate() {
        if (name == null || name.isBlank()) {
            return "Boss name is empty";
        }
        if (BossText.color(nameColor) == null) {
            return "Unknown name colour: " + nameColor;
        }
        Optional<EntityType<?>> type = entityType(entityType);
        if (type.isEmpty()) {
            return "Unknown entity type: " + entityType;
        }
        if (!isBossCapable(type.get())) {
            return entityType + " cannot be used as a boss (it must be a spawnable mob)";
        }
        String range = range("Health", health, 1, 1024);
        if (range == null) range = range("Attack damage", damage, 0, 2048);
        if (range == null) range = range("Armor", armor, 0, 30);
        if (range == null) range = range("Armor toughness", toughness, 0, 20);
        if (range == null) range = range("Knockback resistance", knockbackResistance, 0, 1);
        if (range == null) range = range("Speed multiplier", speedMultiplier, 0.05, 10);
        if (range == null) range = range("Scale", scale, 0.0625, 16);
        if (range == null) range = range("Follow range", followRange, 1, 128);
        if (range == null) range = range("XP reward", xpReward, 0, 100000);
        if (range == null) range = range("Boss bar range", barRange, 8, 256);
        if (range != null) {
            return range;
        }
        for (String[] slot : new String[][]{{"Main hand", mainHand}, {"Off hand", offHand}, {"Helmet", head},
                {"Chestplate", chest}, {"Leggings", legs}, {"Boots", feet}}) {
            String value = slot[1] == null ? "" : slot[1].trim();
            if (!value.isEmpty() && !value.equalsIgnoreCase("none") && item(value).isEmpty()) {
                return slot[0] + ": unknown item " + value;
            }
        }
        if (effects.size() > MAX_LIST || drops.size() > MAX_LIST || abilities.size() > MAX_LIST) {
            return "At most " + MAX_LIST + " effects, drops and abilities";
        }
        for (EffectEntry entry : effects) {
            if (effect(entry.effect).isEmpty()) {
                return "Unknown potion effect: " + entry.effect;
            }
            if (entry.amplifier < 0 || entry.amplifier > 255) {
                return "Effect level must be 0-255 (0 = level I)";
            }
        }
        for (DropEntry entry : drops) {
            if (item(entry.item).isEmpty()) {
                return "Unknown drop item: " + entry.item;
            }
            if (entry.count < 1 || entry.count > 640) {
                return "Drop count must be 1-640";
            }
        }
        for (AbilityEntry a : abilities) {
            String error = validateAbility(a);
            if (error != null) {
                return error;
            }
        }
        return null;
    }

    private static String validateAbility(AbilityEntry a) {
        if (!ABILITY_TYPES.contains(a.type)) {
            return "Unknown ability type " + a.type;
        }
        String problem = range("Ability interval (s)", a.intervalSec, 0.5, 3600);
        if (problem == null) problem = range("Below-health %", a.belowHealthPercent, 1, 100);
        if (problem != null) {
            return problem;
        }
        switch (a.type) {
            case SUMMON -> {
                Optional<EntityType<?>> type = entityType(a.entity);
                if (type.isEmpty() || !isBossCapable(type.get())) {
                    return "Summon: " + a.entity + " is not a spawnable mob";
                }
                problem = range("Summon count", a.count, 1, 100);
                if (problem == null) problem = range("Max alive minions", a.maxAlive, 1, 300);
                if (problem == null) problem = range("Minion health multiplier", a.healthMultiplier, 0.01, 100);
                if (problem == null) problem = range("Minion damage multiplier", a.damageMultiplier, 0, 100);
            }
            case LIGHTNING -> problem = range("Lightning range", a.radius, 1, 128);
            case AURA -> {
                if (effect(a.effect).isEmpty()) {
                    return "Aura: unknown potion effect " + a.effect;
                }
                problem = range("Aura range", a.radius, 1, 128);
                if (problem == null) problem = range("Aura level", a.amplifier, 0, 255);
                if (problem == null) problem = range("Aura duration (s)", a.durationSec, 1, 3600);
            }
            default -> problem = range("Heal %", a.healPercent, 0.1, 100);
        }
        return problem;
    }

    private static String range(String label, double value, double min, double max) {
        if (Double.isNaN(value) || value < min || value > max) {
            return label + " must be between " + trim(min) + " and " + trim(max);
        }
        return null;
    }
}
