package com.minecraftunrestricted.gui;

import com.google.gson.JsonElement;
import com.minecraftunrestricted.boss.BossDefinition;
import com.minecraftunrestricted.client.BossLibrary;
import com.minecraftunrestricted.client.BossTab;
import com.minecraftunrestricted.client.ClientNetworking;
import com.minecraftunrestricted.client.KitLibrary;
import com.minecraftunrestricted.kit.KitData;
import com.minecraftunrestricted.kit.Kits;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Main screen: a Bosses tab and a Kits tab. */
public class LibraryScreen extends ForgeScreen {
    private static final int PER_PAGE = 8;
    private static boolean kitsTab = false;
    private static int bossPage = 0;
    private static int kitPage = 0;

    private BossDefinition selectedBoss;
    private KitData selectedKit;
    private Object pendingDelete;
    private String kitName = "My Kit";

    public LibraryScreen() {
        super("Library");
    }

    @Override
    protected void initContent() {
        tabs(kitsTab ? 1 : 0);
        if (kitsTab) {
            initKits();
        } else {
            initBosses();
        }
        button(px + pw - 68, py + ph - 24, 60, 16, "Close", b -> onClose());
    }

    public static LibraryScreen tab(boolean kits) {
        kitsTab = kits;
        return new LibraryScreen();
    }

    private int pages(int size) {
        return Math.max(1, (size + PER_PAGE - 1) / PER_PAGE);
    }

    // ---------------------------------------------------------------- bosses

    private void initBosses() {
        List<BossDefinition> list = BossLibrary.list();
        bossPage = Math.min(bossPage, pages(list.size()) - 1);
        int listW = 230;
        int y = py + 44;
        for (int i = bossPage * PER_PAGE; i < Math.min(list.size(), (bossPage + 1) * PER_PAGE); i++) {
            BossDefinition def = list.get(i);
            String text = (def == selectedBoss ? "> " : "") + def.name + "  (" + def.entityType.replace("minecraft:", "") + ")";
            button(px + 8, y, listW, 16, text, b -> {
                selectedBoss = def;
                pendingDelete = null;
                rebuild();
            });
            y += 18;
        }
        int navY = py + 44 + PER_PAGE * 18 + 2;
        button(px + 8, navY, 40, 14, "<", b -> {
            bossPage = Math.max(0, bossPage - 1);
            rebuild();
        });
        button(px + 8 + listW - 40, navY, 40, 14, ">", b -> {
            bossPage = Math.min(pages(list.size()) - 1, bossPage + 1);
            rebuild();
        });

        int bx = px + listW + 20;
        int bw = pw - listW - 28;
        int by = py + 44;
        button(bx, by, bw, 16, "New Boss", b -> open(new BossEditorScreen(this, new BossDefinition())));
        by += 22;
        boolean has = selectedBoss != null;
        button(bx, by, bw, 16, "Edit", b -> open(new BossEditorScreen(this, selectedBoss.copy()))).active = has;
        by += 20;
        button(bx, by, bw, 16, "Give Spawn Egg", b -> ClientNetworking.giveEgg(selectedBoss)).active = has;
        by += 20;
        button(bx, by, bw, 16, "Test Spawn", b -> ClientNetworking.spawnNow(selectedBoss)).active = has;
        by += 20;
        button(bx, by, bw, 16, "Duplicate", b -> {
            BossDefinition copy = selectedBoss.copy();
            copy.id = UUID.randomUUID().toString();
            copy.name = copy.name + " 2";
            BossLibrary.upsert(copy);
            BossTab.refresh();
            selectedBoss = copy;
            rebuild();
        }).active = has;
        by += 20;
        boolean confirm = has && pendingDelete == selectedBoss;
        button(bx, by, bw, 16, confirm ? "Click again to delete" : "Delete", b -> {
            if (pendingDelete == selectedBoss) {
                BossLibrary.remove(selectedBoss);
                BossTab.refresh();
                selectedBoss = null;
                pendingDelete = null;
            } else {
                pendingDelete = selectedBoss;
            }
            rebuild();
        }).active = has;
    }

    // ------------------------------------------------------------------ kits

    private void initKits() {
        List<KitData> list = KitLibrary.list();
        kitPage = Math.min(kitPage, pages(list.size()) - 1);
        int listW = 230;
        int y = py + 44;
        for (int i = kitPage * PER_PAGE; i < Math.min(list.size(), (kitPage + 1) * PER_PAGE); i++) {
            KitData kit = list.get(i);
            String text = (kit == selectedKit ? "> " : "") + kit.name + "  (" + kit.items.size() + " stacks)";
            button(px + 8, y, listW, 16, text, b -> {
                selectedKit = kit;
                pendingDelete = null;
                rebuild();
            });
            y += 18;
        }
        int navY = py + 44 + PER_PAGE * 18 + 2;
        button(px + 8, navY, 40, 14, "<", b -> {
            kitPage = Math.max(0, kitPage - 1);
            rebuild();
        });
        button(px + 8 + listW - 40, navY, 40, 14, ">", b -> {
            kitPage = Math.min(pages(list.size()) - 1, kitPage + 1);
            rebuild();
        });

        int bx = px + listW + 20;
        int bw = pw - listW - 28;
        int by = py + 44;
        label(bx, by - 10, "Kit name");
        EditBox name = field(bx, by, bw, 16, kitName, null, t -> kitName = t);
        name.setMaxLength(40);
        by += 22;
        button(bx, by, bw, 16, "Save my inventory as kit", b -> saveInventory());
        by += 24;
        boolean has = selectedKit != null;
        button(bx, by, bw, 16, "Give as Shulker Box", b -> ClientNetworking.giveKit(selectedKit)).active = has;
        by += 20;
        boolean confirm = has && pendingDelete == selectedKit;
        button(bx, by, bw, 16, confirm ? "Click again to delete" : "Delete", b -> {
            if (pendingDelete == selectedKit) {
                KitLibrary.remove(selectedKit);
                BossTab.refresh();
                selectedKit = null;
                pendingDelete = null;
            } else {
                pendingDelete = selectedKit;
            }
            rebuild();
        }).active = has;
    }

    private void saveInventory() {
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }
        String trimmed = kitName.trim();
        if (trimmed.isEmpty()) {
            setStatus("Give the kit a name first.", true);
            return;
        }
        Inventory inv = minecraft.player.getInventory();
        List<JsonElement> items = new ArrayList<>();
        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = inv.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            Optional<JsonElement> json = Kits.encode(minecraft.level.registryAccess(), stack);
            json.ifPresent(items::add);
        }
        if (items.isEmpty()) {
            setStatus("Your inventory is empty.", true);
            return;
        }
        KitData kit = new KitData();
        kit.name = trimmed;
        kit.items = items;
        KitLibrary.add(kit);
        BossTab.refresh();
        selectedKit = kit;
        setStatus("Saved kit \"" + trimmed + "\" with " + items.size() + " stacks.", false);
        rebuild();
    }
}
