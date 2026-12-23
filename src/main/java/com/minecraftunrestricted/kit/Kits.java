package com.minecraftunrestricted.kit;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Turns kits to and from item stacks and shulker boxes. Works on client and server. */
public final class Kits {
    public static final int BOX_SIZE = 27;

    private Kits() {
    }

    public static Optional<JsonElement> encode(HolderLookup.Provider registries, ItemStack stack) {
        RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, registries);
        return ItemStack.CODEC.encodeStart(ops, stack).result();
    }

    public static List<ItemStack> decode(HolderLookup.Provider registries, KitData kit) {
        RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, registries);
        List<ItemStack> stacks = new ArrayList<>();
        for (JsonElement element : kit.items) {
            ItemStack.CODEC.parse(ops, element).result().ifPresent(stacks::add);
        }
        return stacks;
    }

    /** Builds one shulker box per 27 stacks, all named after the kit. */
    public static List<ItemStack> shulkerBoxes(HolderLookup.Provider registries, KitData kit) {
        List<ItemStack> stacks = decode(registries, kit);
        List<ItemStack> boxes = new ArrayList<>();
        int count = Math.max(1, (stacks.size() + BOX_SIZE - 1) / BOX_SIZE);
        for (int box = 0; box < count; box++) {
            List<ItemStack> part = new ArrayList<>(stacks.subList(box * BOX_SIZE, Math.min(stacks.size(), (box + 1) * BOX_SIZE)));
            ItemStack shulker = new ItemStack(Items.SHULKER_BOX);
            shulker.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(part));
            shulker.set(DataComponents.CUSTOM_NAME, Component.literal(count > 1 ? kit.name + " (" + (box + 1) + "/" + count + ")" : kit.name));
            boxes.add(shulker);
        }
        return boxes;
    }
}
