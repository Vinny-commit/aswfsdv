package com.minecraftunrestricted.gui;

import com.minecraftunrestricted.boss.BossDefinition;
import com.minecraftunrestricted.boss.BossDefinition.AbilityEntry;
import com.minecraftunrestricted.client.BossLibrary;
import com.minecraftunrestricted.client.BossTab;
import com.minecraftunrestricted.client.ClientNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.BossEvent;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/** Multi-page boss editor. Works on a copy; nothing is stored until Save. */
public class BossEditorScreen extends ForgeScreen {
    private enum Page {
        GENERAL("General"), STATS("Stats"), BAR("Boss Bar"), GEAR("Gear"),
        ABILITIES("Abilities"), EFFECTS("Effects"), DROPS("Drops");

        final String title;

        Page(String title) {
            this.title = title;
        }
    }

    private static final List<String> COLORS = List.of("black", "dark_blue", "dark_green", "dark_aqua", "dark_red",
            "dark_purple", "gold", "gray", "dark_gray", "blue", "green", "aqua", "red", "light_purple", "yellow", "white");
    private static final List<String> BAR_COLORS = Arrays.stream(BossEvent.BossBarColor.values()).map(Enum::name).toList();
    private static final List<String> BAR_STYLES = Arrays.stream(BossEvent.BossBarOverlay.values()).map(Enum::name).toList();

    private final Screen parent;
    private final BossDefinition def;
    private Page page = Page.GENERAL;
    private int abilityIndex;
    private int effectIndex;
    private int dropIndex;
    private final Set<String> invalid = new HashSet<>();
    private int rowY;
    private int labelX;
    private int ctrlX;
    private int ctrlW;

    public BossEditorScreen(Screen parent, BossDefinition def) {
        super("Boss Editor");
        this.parent = parent;
        this.def = def;
    }

    @Override
    public void onClose() {
        open(parent);
    }

    // ------------------------------------------------------------------ layout

    @Override
    protected void initContent() {
        labelX = px + 10;
        ctrlX = px + 200;
        ctrlW = pw - 200 - 10;
        int tabW = (pw - 8) / Page.values().length;
        for (int i = 0; i < Page.values().length; i++) {
            Page p = Page.values()[i];
            button(px + 4 + i * tabW, py + 18, tabW - 2, 16, p.title, b -> {
                page = p;
                rebuild();
            }).active = p != page;
        }
        rowY = py + 42;
        switch (page) {
            case GENERAL -> general();
            case STATS -> stats();
            case BAR -> bossBar();
            case GEAR -> gear();
            case ABILITIES -> abilities();
            case EFFECTS -> effects();
            case DROPS -> drops();
        }
        int by = py + ph - 36;
        int w = (pw - 20 - 12) / 4;
        button(px + 10, by, w, 20, Component.literal("Save").withStyle(ChatFormatting.GREEN), b -> save(false));
        button(px + 14 + w, by, w, 20, "Save + Give Egg", b -> save(true));
        button(px + 18 + 2 * w, by, w, 20, "Test Spawn", b -> {
            if (check()) {
                ClientNetworking.spawnNow(def);
                setStatus("Spawn requested", false);
            }
        });
        button(px + 22 + 3 * w, by, w, 20, "Cancel", b -> onClose());
    }

    private boolean check() {
        if (!invalid.isEmpty()) {
            setStatus("Not a valid number: " + String.join(", ", invalid), true);
            return false;
        }
        String problem = def.validate();
        if (problem != null) {
            setStatus(problem, true);
            return false;
        }
        return true;
    }

    private void save(boolean giveEgg) {
        if (!check()) {
            return;
        }
        BossLibrary.upsert(def);
        BossTab.refresh();
        if (giveEgg) {
            ClientNetworking.giveEgg(def);
        }
        setStatus("Saved " + def.name, false);
        open(parent);
    }

    // ------------------------------------------------------------------ pages

    private void general() {
        text("Name", () -> def.name, v -> def.name = v);
        cycle("Name colour", COLORS, () -> def.nameColor, v -> def.nameColor = v);
        toggle("Bold name", () -> def.nameBold, v -> def.nameBold = v);
        mobRow("Mob type (click to choose)", () -> def.entityType, v -> def.entityType = v);
        toggle("Baby", () -> def.baby, v -> def.baby = v);
        toggle("Glowing outline", () -> def.glowing, v -> def.glowing = v);
        toggle("Show name tag", () -> def.nameVisible, v -> def.nameVisible = v);
        toggle("Kill minions when boss dies", () -> def.killMinionsOnDeath, v -> def.killMinionsOnDeath = v);
        text("Chat message on spawn", () -> def.spawnMessage, v -> def.spawnMessage = v);
        text("Chat message on death", () -> def.deathMessage, v -> def.deathMessage = v);
    }

    private void stats() {
        number("Health (1-1024)", "health", () -> def.health, v -> def.health = v, false);
        number("Attack damage (0-2048)", "damage", () -> def.damage, v -> def.damage = v, false);
        number("Armor (0-30)", "armor", () -> def.armor, v -> def.armor = v, false);
        number("Armor toughness (0-20)", "toughness", () -> def.toughness, v -> def.toughness = v, false);
        number("Knockback resistance (0-1)", "knockback", () -> def.knockbackResistance, v -> def.knockbackResistance = v, false);
        number("Speed multiplier (0.05-10)", "speed", () -> def.speedMultiplier, v -> def.speedMultiplier = v, false);
        number("Scale / size (0.0625-16)", "scale", () -> def.scale, v -> def.scale = v, false);
        number("Follow range (1-128)", "follow", () -> def.followRange, v -> def.followRange = v, false);
        number("XP dropped on death", "xp", () -> def.xpReward, v -> def.xpReward = (int) Math.round(v), true);
        label(labelX, rowY + 4, "Mobs without an attack (e.g. cows) ignore damage.");
    }

    private void bossBar() {
        toggle("Show boss bar", () -> def.bossBar, v -> def.bossBar = v);
        text("Bar title (empty = boss name)", () -> def.barTitle, v -> def.barTitle = v);
        cycle("Bar colour", BAR_COLORS, () -> def.barColor, v -> def.barColor = v);
        cycle("Bar style", BAR_STYLES, () -> def.barStyle, v -> def.barStyle = v);
        toggle("Darken sky", () -> def.darkenSky, v -> def.darkenSky = v);
        toggle("Boss music (dragon)", () -> def.dragonMusic, v -> def.dragonMusic = v);
        toggle("Thicken fog", () -> def.thickenFog, v -> def.thickenFog = v);
        number("Bar visible within (blocks, 8-256)", "barRange", () -> def.barRange, v -> def.barRange = (int) Math.round(v), true);
    }

    private void gear() {
        label(labelX, rowY, "Item ids. Empty = keep the mob's own gear, none = nothing.");
        rowY += 14;
        text("Main hand", () -> def.mainHand, v -> def.mainHand = v);
        text("Off hand", () -> def.offHand, v -> def.offHand = v);
        text("Helmet", () -> def.head, v -> def.head = v);
        text("Chestplate", () -> def.chest, v -> def.chest = v);
        text("Leggings", () -> def.legs, v -> def.legs = v);
        text("Boots", () -> def.feet, v -> def.feet = v);
        toggle("Drop this gear on death", () -> def.dropGear, v -> def.dropGear = v);
    }

    private void abilities() {
        selector("Ability", def.abilities.size(), abilityIndex, i -> abilityIndex = i, () -> {
            def.abilities.add(new AbilityEntry());
            abilityIndex = def.abilities.size() - 1;
        }, () -> {
            def.abilities.remove(abilityIndex);
            abilityIndex = Math.max(0, abilityIndex - 1);
        }, BossDefinition.MAX_LIST);
        if (def.abilities.isEmpty()) {
            label(labelX, rowY + 4, "No abilities. Add one, e.g. Summon 10 zombies every 5 seconds.");
            return;
        }
        AbilityEntry a = def.abilities.get(abilityIndex);
        cycleThenRebuild("Type", BossDefinition.ABILITY_TYPES, () -> a.type, v -> a.type = v);
        number("Every (seconds, min 0.5)", "a.interval", () -> a.intervalSec, v -> a.intervalSec = v, false);
        number("Only when boss HP at or below %", "a.below", () -> a.belowHealthPercent, v -> a.belowHealthPercent = (int) Math.round(v), true);
        switch (a.type) {
            case BossDefinition.SUMMON -> {
                mobRow("Minion type (click to choose)", () -> a.entity, v -> a.entity = v);
                number("Minions per summon (1-100)", "a.count", () -> a.count, v -> a.count = (int) Math.round(v), true);
                number("Max minions alive (1-300)", "a.max", () -> a.maxAlive, v -> a.maxAlive = (int) Math.round(v), true);
                number("Minion health x vanilla", "a.hp", () -> a.healthMultiplier, v -> a.healthMultiplier = v, false);
                number("Minion damage x vanilla", "a.dmg", () -> a.damageMultiplier, v -> a.damageMultiplier = v, false);
                toggle("Minions are babies", () -> a.baby, v -> a.baby = v);
            }
            case BossDefinition.LIGHTNING -> number("Strikes a player within (blocks)", "a.radius", () -> a.radius, v -> a.radius = v, false);
            case BossDefinition.AURA -> {
                text("Potion effect id", () -> a.effect, v -> a.effect = v);
                number("Effect level (0 = I)", "a.amp", () -> a.amplifier, v -> a.amplifier = (int) Math.round(v), true);
                number("Effect seconds", "a.dur", () -> a.durationSec, v -> a.durationSec = v, false);
                number("Players within (blocks)", "a.radius", () -> a.radius, v -> a.radius = v, false);
            }
            default -> number("Heals % of max HP", "a.heal", () -> a.healPercent, v -> a.healPercent = v, false);
        }
    }

    private void effects() {
        label(labelX, rowY, "Permanent potion effects on the boss itself.");
        rowY += 14;
        selector("Effect", def.effects.size(), effectIndex, i -> effectIndex = i, () -> {
            def.effects.add(new BossDefinition.EffectEntry());
            effectIndex = def.effects.size() - 1;
        }, () -> {
            def.effects.remove(effectIndex);
            effectIndex = Math.max(0, effectIndex - 1);
        }, BossDefinition.MAX_LIST);
        if (def.effects.isEmpty()) {
            return;
        }
        BossDefinition.EffectEntry e = def.effects.get(effectIndex);
        text("Potion effect id", () -> e.effect, v -> e.effect = v);
        number("Level (0 = I, 255 max)", "e.amp", () -> e.amplifier, v -> e.amplifier = (int) Math.round(v), true);
    }

    private void drops() {
        label(labelX, rowY, "Items dropped when the boss dies (plus its normal loot).");
        rowY += 14;
        selector("Drop", def.drops.size(), dropIndex, i -> dropIndex = i, () -> {
            def.drops.add(new BossDefinition.DropEntry());
            dropIndex = def.drops.size() - 1;
        }, () -> {
            def.drops.remove(dropIndex);
            dropIndex = Math.max(0, dropIndex - 1);
        }, BossDefinition.MAX_LIST);
        if (def.drops.isEmpty()) {
            return;
        }
        BossDefinition.DropEntry d = def.drops.get(dropIndex);
        text("Item id", () -> d.item, v -> d.item = v);
        number("Amount (1-640)", "d.count", () -> d.count, v -> d.count = (int) Math.round(v), true);
    }

    // ------------------------------------------------------------------ row helpers

    private void text(String name, Supplier<String> get, Consumer<String> set) {
        label(labelX, rowY + 4, name);
        field(ctrlX, rowY, ctrlW, 16, get.get(), null, set);
        rowY += 20;
    }

    private void number(String name, String key, Supplier<Number> get, Consumer<Double> set, boolean integer) {
        label(labelX, rowY + 4, name);
        field(ctrlX, rowY, ctrlW, 16, BossDefinition.trim(get.get().doubleValue()),
                t -> t.matches(integer ? "\\d{0,9}" : "\\d{0,9}([.,]\\d{0,6})?"), t -> {
                    try {
                        set.accept(Double.parseDouble(t.trim().replace(',', '.')));
                        invalid.remove(key);
                    } catch (NumberFormatException e) {
                        invalid.add(key);
                    }
                });
        rowY += 20;
    }

    private void toggle(String name, Supplier<Boolean> get, Consumer<Boolean> set) {
        label(labelX, rowY + 4, name);
        button(ctrlX, rowY, ctrlW, 16, onOff(get.get()), b -> {
            set.accept(!get.get());
            b.setMessage(onOff(get.get()));
        });
        rowY += 20;
    }

    private static Component onOff(boolean value) {
        return value ? Component.literal("ON").withStyle(ChatFormatting.GREEN) : Component.literal("OFF").withStyle(ChatFormatting.RED);
    }

    private void cycle(String name, List<String> options, Supplier<String> get, Consumer<String> set) {
        label(labelX, rowY + 4, name);
        button(ctrlX, rowY, ctrlW, 16, cycleText(get.get()), b -> {
            int next = (options.indexOf(get.get()) + 1) % options.size();
            set.accept(options.get(next));
            b.setMessage(cycleText(get.get()));
        });
        rowY += 20;
    }

    private void cycleThenRebuild(String name, List<String> options, Supplier<String> get, Consumer<String> set) {
        label(labelX, rowY + 4, name);
        button(ctrlX, rowY, ctrlW, 16, cycleText(get.get()), b -> {
            int next = (options.indexOf(get.get()) + 1) % options.size();
            set.accept(options.get(next));
            rebuild();
        });
        rowY += 20;
    }

    private static Component cycleText(String value) {
        ChatFormatting color = com.minecraftunrestricted.boss.BossText.color(value);
        Component text = Component.literal(value);
        return color != null ? Component.literal(value).withStyle(color) : text;
    }

    /** Button showing the current mob; opens the searchable mob list. */
    private void mobRow(String name, Supplier<String> get, Consumer<String> set) {
        label(labelX, rowY + 4, name);
        button(ctrlX, rowY, ctrlW, 16, get.get() + "  v", b ->
                open(new MobPickerScreen(this, get.get(), set)));
        rowY += 20;
    }

    private void selector(String name, int size, int index, IntConsumer setIndex, Runnable add,
                          Runnable remove, int max) {
        int w = (pw - 20) / 5;
        int x = px + 10;
        button(x, rowY, w - 2, 16, "<", b -> {
            setIndex.accept(Math.max(0, index - 1));
            rebuild();
        }).active = index > 0;
        Button position = button(x + w, rowY, w - 2, 16,
                size == 0 ? name + " (none)" : name + " " + (index + 1) + "/" + size, b -> {
                });
        position.active = false;
        button(x + 2 * w, rowY, w - 2, 16, ">", b -> {
            setIndex.accept(Math.min(size - 1, index + 1));
            rebuild();
        }).active = index < size - 1;
        button(x + 3 * w, rowY, w - 2, 16, "Add", b -> {
            add.run();
            rebuild();
        }).active = size < max;
        button(x + 4 * w, rowY, w - 2, 16, "Remove", b -> {
            remove.run();
            rebuild();
        }).active = size > 0;
        rowY += 22;
    }
}
