package com.minecraftunrestricted.gui;

import com.minecraftunrestricted.boss.BossDefinition;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/** Searchable pop-up list of every spawnable mob, used as the boss / minion type "drop down". */
public class MobPickerScreen extends ForgeScreen {
    private static final int PER_PAGE = 9;
    private static List<String> allMobs;

    private final Screen parent;
    private final String current;
    private final Consumer<String> onPick;
    private String filter = "";
    private int page;

    public MobPickerScreen(Screen parent, String current, Consumer<String> onPick) {
        super("Choose mob");
        this.parent = parent;
        this.current = current;
        this.onPick = onPick;
    }

    public static List<String> allMobs() {
        if (allMobs == null) {
            List<String> list = new ArrayList<>();
            for (Identifier id : BuiltInRegistries.ENTITY_TYPE.keySet()) {
                BossDefinition.entityType(id.toString()).ifPresent(type -> {
                    if (BossDefinition.isBossCapable(type)) {
                        list.add(id.toString());
                    }
                });
            }
            Collections.sort(list);
            allMobs = list;
        }
        return allMobs;
    }

    private List<String> filtered() {
        String needle = filter.trim().toLowerCase();
        List<String> result = new ArrayList<>();
        for (String id : allMobs()) {
            if (needle.isEmpty() || id.toLowerCase().contains(needle)) {
                result.add(id);
            }
        }
        return result;
    }

    @Override
    public void onClose() {
        open(parent);
    }

    @Override
    protected void initContent() {
        int x = px + 12;
        int w = pw - 24;
        label(x, py + 22, "Search (type part of a name, e.g. zomb)");
        EditBox search = field(x, py + 34, w, 16, filter, null, text -> {
            filter = text;
            page = 0;
            rebuild();
        });
        setInitialFocus(search);
        List<String> list = filtered();
        int pages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.min(page, pages - 1);
        int y = py + 56;
        for (int i = page * PER_PAGE; i < Math.min(list.size(), (page + 1) * PER_PAGE); i++) {
            String id = list.get(i);
            String text = id.equals(current) ? "> " + id : id;
            button(x, y, w, 18, text, b -> {
                onPick.accept(id);
                open(parent);
            });
            y += 20;
        }
        if (list.isEmpty()) {
            label(x, y + 4, "No mob matches that search.");
        }
        int ny = py + ph - 36;
        button(x, ny, 60, 18, "< Prev", b -> {
            page = Math.max(0, page - 1);
            rebuild();
        }).active = page > 0;
        label(px + pw / 2 - 20, ny + 5, "Page " + (page + 1) + "/" + pages);
        button(px + pw / 2 + 40, ny, 60, 18, "Next >", b -> {
            page = Math.min(pages - 1, page + 1);
            rebuild();
        }).active = page < pages - 1;
        button(px + pw - 72, ny, 60, 18, "Cancel", b -> open(parent));
    }
}
