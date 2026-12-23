package com.minecraftunrestricted.network;

import com.minecraftunrestricted.block.BossSpawnerBlockEntity;
import com.minecraftunrestricted.boss.BossDefinition;
import com.minecraftunrestricted.boss.BossEggs;
import com.minecraftunrestricted.boss.BossJson;
import com.minecraftunrestricted.boss.BossSpawner;
import com.minecraftunrestricted.kit.KitData;
import com.minecraftunrestricted.kit.Kits;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Packet registration and the server-side handlers. */
public final class ModNetworking {
    private ModNetworking() {
    }

    public static void registerPayloadTypes() {
        PayloadTypeRegistry.clientboundPlay().register(OpenSpawnerPayload.TYPE, OpenSpawnerPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(SpawnerConfigPayload.TYPE, SpawnerConfigPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(GiveEggPayload.TYPE, GiveEggPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(SpawnNowPayload.TYPE, SpawnNowPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(GiveKitPayload.TYPE, GiveKitPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(GiveStackPayload.TYPE, GiveStackPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ToolPayload.TYPE, ToolPayload.CODEC);
    }

    public static void registerServerReceivers() {
        ServerPlayNetworking.registerGlobalReceiver(GiveEggPayload.TYPE,
                (payload, context) -> giveEgg(context.player(), payload.json()));
        ServerPlayNetworking.registerGlobalReceiver(SpawnNowPayload.TYPE,
                (payload, context) -> spawnNow(context.player(), payload.json()));
        ServerPlayNetworking.registerGlobalReceiver(SpawnerConfigPayload.TYPE,
                (payload, context) -> configureSpawner(context.player(), payload.json()));
        ServerPlayNetworking.registerGlobalReceiver(GiveKitPayload.TYPE,
                (payload, context) -> giveKit(context.player(), payload.json()));
        ServerPlayNetworking.registerGlobalReceiver(GiveStackPayload.TYPE,
                (payload, context) -> giveStack(context.player(), payload.json()));
        ServerPlayNetworking.registerGlobalReceiver(ToolPayload.TYPE, (payload, context) -> {
            if (Access.checkAndNotify(context.player())) {
                try {
                    ToolActions.handle(context.player(), BossJson.GSON.fromJson(payload.json(), com.google.gson.JsonObject.class));
                } catch (RuntimeException e) {
                    context.player().sendSystemMessage(Component.literal("Bad request").withStyle(ChatFormatting.RED), true);
                }
            }
        });
    }

    private static BossDefinition parse(ServerPlayer player, String json) {
        BossDefinition def = BossJson.fromJson(json);
        if (def == null) {
            player.sendSystemMessage(Component.literal("Invalid boss data").withStyle(ChatFormatting.RED), true);
            return null;
        }
        String problem = def.validate();
        if (problem != null) {
            player.sendSystemMessage(Component.literal(problem).withStyle(ChatFormatting.RED), true);
            return null;
        }
        return def;
    }

    private static void giveEgg(ServerPlayer player, String json) {
        if (!Access.checkAndNotify(player)) {
            return;
        }
        BossDefinition def = parse(player, json);
        if (def != null) {
            player.getInventory().placeItemBackInInventory(BossEggs.create(def), net.minecraft.util.Prediction.SERVER_ONLY);
            player.sendSystemMessage(Component.literal("Gave boss egg: " + def.name).withStyle(ChatFormatting.GREEN), true);
        }
    }

    private static void giveStack(ServerPlayer player, String json) {
        if (!Access.checkAndNotify(player)) {
            return;
        }
        KitData one = new KitData();
        try {
            one.items.add(BossJson.GSON.fromJson(json, com.google.gson.JsonElement.class));
        } catch (RuntimeException e) {
            return;
        }
        List<ItemStack> stacks = Kits.decode(player.level().registryAccess(), one);
        if (stacks.isEmpty()) {
            player.sendSystemMessage(Component.literal("Could not build that item").withStyle(ChatFormatting.RED), true);
            return;
        }
        for (ItemStack stack : stacks) {
            player.getInventory().placeItemBackInInventory(stack, net.minecraft.util.Prediction.SERVER_ONLY);
        }
        player.sendSystemMessage(Component.literal("Item given").withStyle(ChatFormatting.GREEN), true);
    }

    private static void giveKit(ServerPlayer player, String json) {
        if (!Access.checkAndNotify(player)) {
            return;
        }
        KitData kit = BossJson.GSON.fromJson(json, KitData.class);
        if (kit == null) {
            return;
        }
        List<ItemStack> boxes = Kits.shulkerBoxes(player.level().registryAccess(), kit);
        for (ItemStack box : boxes) {
            player.getInventory().placeItemBackInInventory(box, net.minecraft.util.Prediction.SERVER_ONLY);
        }
        player.sendSystemMessage(Component.literal("Gave kit: " + kit.name + " (" + boxes.size() + " shulker box"
                + (boxes.size() == 1 ? "" : "es") + ")").withStyle(ChatFormatting.GREEN), true);
    }

    private static void spawnNow(ServerPlayer player, String json) {
        if (!Access.checkAndNotify(player)) {
            return;
        }
        BossDefinition def = parse(player, json);
        if (def == null) {
            return;
        }
        ServerLevel level = player.level();
        double yaw = Math.toRadians(player.getYRot());
        double x = player.getX() - Math.sin(yaw) * 5.0;
        double z = player.getZ() + Math.cos(yaw) * 5.0;
        if (BossSpawner.spawnBoss(level, x, player.getY(), z, player.getYRot() + 180f, def) == null) {
            player.sendSystemMessage(Component.literal("Could not spawn that boss").withStyle(ChatFormatting.RED), true);
        }
    }

    private static void configureSpawner(ServerPlayer player, String json) {
        if (!Access.checkAndNotify(player)) {
            return;
        }
        SpawnerState state = BossJson.GSON.fromJson(json, SpawnerState.class);
        if (state == null) {
            return;
        }
        BlockPos pos = new BlockPos(state.x, state.y, state.z);
        if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 12 * 12) {
            return;
        }
        if (player.level().getBlockEntity(pos) instanceof BossSpawnerBlockEntity spawner) {
            if (state.takeEgg) {
                ItemStack egg = spawner.setEgg(ItemStack.EMPTY);
                if (!egg.isEmpty()) {
                    player.getInventory().placeItemBackInInventory(egg, net.minecraft.util.Prediction.SERVER_ONLY);
                }
            }
            spawner.applyConfig(state);
            player.sendSystemMessage(Component.literal(state.armed && !state.takeEgg ? "Boss Spawner armed" : "Boss Spawner saved")
                    .withStyle(ChatFormatting.GREEN), true);
        }
    }
}
