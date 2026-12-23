package com.minecraftunrestricted.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.minecraftunrestricted.client.ClientNetworking;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Item browser and customizer in one screen: pick any item from the registry on the left,
 * edit it on the right (name, lore, count, unrestricted enchantments, unbreakable, glint,
 * bonus attack damage) and give it to yourself.
 */
public class ItemsScreen extends ForgeScreen {
    private static final int PER_PAGE = 11;
    private static final List<String> ENCHANTS = List.of("sharpness", "smite", "bane_of_arthropods", "knockback",
            "fire_aspect", "looting", "sweeping_edge", "efficiency", "silk_touch", "unbreaking", "fortune", "power",
            "punch", "flame", "infinity", "luck_of_the_sea", "lure", "loyalty", "impaling", "riptide", "channeling",
            "multishot", "piercing", "quick_charge", "protection", "fire_protection", "blast_protection",
            "projectile_protection", "feather_falling", "respiration", "aqua_affinity", "thorns", "depth_strider",
            "frost_walker", "soul_speed", "swift_sneak", "mending", "binding_curse", "vanishing_curse", "density",
            "breach", "wind_burst", "lunge");

    private static List<String> allItems;
    private static String search = "";
    private static int page;
    private static String selected = "minecraft:diamond_sword";
    private static String count = "1";
    private static String name = "";
    private static String lore = "";
    private static String damage = "";
    private static boolean unbreakable;
    private static boolean glint;
    private static int enchantIdx;
    private static String level = "5";
    private static String customEnchant = "";
    private static final Map<String, Integer> ENCH = new LinkedHashMap<>();

    public ItemsScreen() {
        super("Items");
    }

    private static List<String> items() {
        if (allItems == null) {
            List<String> list = new ArrayList<>();
            for (Identifier id : BuiltInRegistries.ITEM.keySet()) {
                list.add(id.toString());
            }
            Collections.sort(list);
            allItems = list;
        }
        return allItems;
    }

    private static Component flag(boolean v) {
        return Component.literal(v ? "ON" : "OFF");
    }

    private static int toInt(String text, int min, int max, int fallback) {
        try {
            return Math.max(min, Math.min(max, Integer.parseInt(text.trim())));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static boolean validId(String id) {
        return id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+");
    }

    @Override
    protected void initContent() {
        tabs(2);
        int lx = px + 8;
        int lw = 190;
        net.minecraft.client.gui.components.EditBox searchBox = field(lx, py + 42, lw, 16, search, null, t -> {
            search = t;
            page = 0;
            rebuild();
        });
        if (!search.isEmpty()) {
            setInitialFocus(searchBox);
        }
        String needle = search.trim().toLowerCase();
        List<String> list = new ArrayList<>();
        for (String id : items()) {
            if (needle.isEmpty() || id.contains(needle)) {
                list.add(id);
            }
        }
        int pages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.min(page, pages - 1);
        int y = py + 62;
        for (int i = page * PER_PAGE; i < Math.min(list.size(), (page + 1) * PER_PAGE); i++) {
            String id = list.get(i);
            button(lx, y, lw, 15, (id.equals(selected) ? "> " : "") + id.replace("minecraft:", ""), b -> {
                selected = id;
                rebuild();
            });
            y += 16;
        }
        int ny = py + 62 + PER_PAGE * 16 + 2;
        button(lx, ny, 40, 14, "<", b -> {
            page = Math.max(0, page - 1);
            rebuild();
        });
        label(lx + 70, ny + 3, (page + 1) + "/" + pages);
        button(lx + lw - 40, ny, 40, 14, ">", b -> {
            page = Math.min(pages - 1, page + 1);
            rebuild();
        });

        int rx = px + lw + 20;
        int rw = pw - lw - 28;
        int ry = py + 42;
        label(rx, ry + 4, "Item: " + selected);
        ry += 18;
        label(rx, ry + 4, "Count (1-99)");
        field(rx + 90, ry, rw - 90, 14, count, t -> t.matches("\\d{0,2}"), t -> count = t);
        ry += 17;
        label(rx, ry + 4, "Name (& colours)");
        field(rx + 90, ry, rw - 90, 14, name, null, t -> name = t);
        ry += 17;
        label(rx, ry + 4, "Lore line");
        field(rx + 90, ry, rw - 90, 14, lore, null, t -> lore = t);
        ry += 17;
        label(rx, ry + 4, "Bonus attack damage");
        field(rx + 90, ry, rw - 90, 14, damage, t -> t.matches("\\d{0,5}(\\.\\d{0,2})?"), t -> damage = t);
        ry += 17;
        label(rx, ry + 4, "Unbreakable");
        button(rx + 90, ry, 50, 14, flag(unbreakable), b -> {
            unbreakable = !unbreakable;
            b.setMessage(flag(unbreakable));
        });
        label(rx + 150, ry + 4, "Glint");
        button(rx + 180, ry, rw - 180, 14, flag(glint), b -> {
            glint = !glint;
            b.setMessage(flag(glint));
        });
        ry += 19;
        label(rx, ry + 4, "Enchantment (any level 1-255)");
        ry += 14;
        button(rx, ry, rw - 100, 14, ENCHANTS.get(enchantIdx) + "  >", b -> {
            enchantIdx = (enchantIdx + 1) % ENCHANTS.size();
            b.setMessage(Component.literal(ENCHANTS.get(enchantIdx) + "  >"));
        });
        field(rx + rw - 96, ry, 34, 14, level, t -> t.matches("\\d{0,3}"), t -> level = t);
        button(rx + rw - 58, ry, 58, 14, "Add", b -> {
            ENCH.put("minecraft:" + ENCHANTS.get(enchantIdx), toInt(level, 1, 255, 1));
            rebuild();
        });
        ry += 16;
        label(rx, ry + 4, "or other id");
        field(rx + 60, ry, rw - 60 - 62, 14, customEnchant, null, t -> customEnchant = t);
        button(rx + rw - 58, ry, 58, 14, "Add", b -> {
            String id = customEnchant.trim().toLowerCase();
            if (!id.contains(":")) {
                id = "minecraft:" + id;
            }
            if (validId(id)) {
                ENCH.put(id, toInt(level, 1, 255, 1));
                rebuild();
            } else {
                setStatus("That is not a valid enchantment id.", true);
            }
        });
        ry += 17;
        int shown = 0;
        for (Map.Entry<String, Integer> e : new ArrayList<>(ENCH.entrySet())) {
            if (shown >= 3) {
                label(rx, ry + 4, "... and " + (ENCH.size() - 3) + " more");
                ry += 12;
                break;
            }
            String key = e.getKey();
            button(rx, ry, rw, 13, key.replace("minecraft:", "") + " " + e.getValue() + "   (click to remove)", b -> {
                ENCH.remove(key);
                rebuild();
            });
            ry += 14;
            shown++;
        }
        int by = py + ph - 24;
        button(rx, by, 90, 16, "Give item", b -> give());
        button(rx + 94, by, 60, 16, "Reset", b -> {
            ENCH.clear();
            name = "";
            lore = "";
            damage = "";
            count = "1";
            unbreakable = false;
            glint = false;
            rebuild();
        });
        button(px + pw - 68, by, 60, 16, "Close", b -> onClose());
    }

    private static String color(String text) {
        return text.replace('&', '\u00a7');
    }

    private void give() {
        JsonObject stack = new JsonObject();
        stack.addProperty("id", selected);
        stack.addProperty("count", toInt(count, 1, 99, 1));
        JsonObject comps = new JsonObject();
        if (!name.isBlank()) {
            comps.addProperty("minecraft:custom_name", color(name));
        }
        if (!lore.isBlank()) {
            JsonArray lines = new JsonArray();
            lines.add(color(lore));
            comps.add("minecraft:lore", lines);
        }
        if (!ENCH.isEmpty()) {
            JsonObject e = new JsonObject();
            ENCH.forEach(e::addProperty);
            comps.add("minecraft:enchantments", e);
        }
        if (unbreakable) {
            comps.add("minecraft:unbreakable", new JsonObject());
        }
        if (glint) {
            comps.addProperty("minecraft:enchantment_glint_override", true);
        }
        if (!damage.isBlank()) {
            try {
                double amount = Double.parseDouble(damage);
                JsonObject mod = new JsonObject();
                mod.addProperty("type", "minecraft:attack_damage");
                mod.addProperty("id", "minecraft_unrestricted:bonus_damage");
                mod.addProperty("amount", amount);
                mod.addProperty("operation", "add_value");
                mod.addProperty("slot", "mainhand");
                JsonArray mods = new JsonArray();
                mods.add(mod);
                comps.add("minecraft:attribute_modifiers", mods);
            } catch (NumberFormatException ignored) {
                // leave the attribute out
            }
        }
        if (!comps.isEmpty()) {
            stack.add("components", comps);
        }
        ClientNetworking.giveStack(stack.toString());
        setStatus("Requested " + selected, false);
    }
}
