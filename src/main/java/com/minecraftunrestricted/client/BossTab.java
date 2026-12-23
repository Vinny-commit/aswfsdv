package com.minecraftunrestricted.client;

import com.minecraftunrestricted.MinecraftUnrestricted;
import com.minecraftunrestricted.block.ModBlocks;
import com.minecraftunrestricted.boss.BossDefinition;
import com.minecraftunrestricted.boss.BossEggs;
import com.minecraftunrestricted.kit.KitData;
import com.minecraftunrestricted.kit.Kits;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Method;

/** The "Boss Eggs & Kits" creative tab: spawner block, an egg per saved boss, a shulker box per kit. */
public final class BossTab {
    private BossTab() {
    }

    public static void register() {
        CreativeModeTab tab = FabricCreativeModeTab.builder()
                .title(Component.literal("Boss Eggs & Kits"))
                .icon(() -> new ItemStack(ModBlocks.BOSS_SPAWNER_ITEM))
                .displayItems((context, output) -> {
                    output.accept(ModBlocks.BOSS_SPAWNER_ITEM);
                    for (BossDefinition def : BossLibrary.list()) {
                        if (def.validate() == null) {
                            output.accept(BossEggs.create(def));
                        }
                    }
                    Minecraft client = Minecraft.getInstance();
                    if (client.level != null) {
                        for (KitData kit : KitLibrary.list()) {
                            for (ItemStack box : Kits.shulkerBoxes(client.level.registryAccess(), kit)) {
                                output.accept(box);
                            }
                        }
                    }
                })
                .build();
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, MinecraftUnrestricted.id("boss_eggs"), tab);
    }

    /**
     * Makes the creative inventory rebuild its tabs so newly saved bosses and kits show up
     * without rejoining. Done by reflection and best-effort: if it fails, rejoining the world works.
     */
    public static void refresh() {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) {
            return;
        }
        try {
            Object features = client.level.getClass().getMethod("enabledFeatures").invoke(client.level);
            for (Method method : CreativeModeTabs.class.getMethods()) {
                if (method.getName().equals("tryRebuildTabContents") && method.getParameterCount() == 3) {
                    method.invoke(null, features, true, client.level.registryAccess());
                    method.invoke(null, features, false, client.level.registryAccess());
                    return;
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            MinecraftUnrestricted.LOGGER.debug("Could not refresh the Boss Eggs tab", e);
        }
    }
}
