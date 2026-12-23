package com.minecraftunrestricted.boss;

import com.minecraftunrestricted.block.ModBlocks;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Boss spawn eggs: a vanilla spawn egg item that carries the full boss definition. */
public final class BossEggs {
    public static final String KEY = "boss_forge_def";

    private BossEggs() {
    }

    public static ItemStack create(BossDefinition def) {
        Item base = Items.ZOMBIE_SPAWN_EGG;
        Identifier type = Identifier.tryParse(def.entityType);
        if (type != null) {
            Identifier eggId = Identifier.fromNamespaceAndPath(type.getNamespace(), type.getPath() + "_spawn_egg");
            base = BuiltInRegistries.ITEM.getOptional(eggId).orElse(Items.ZOMBIE_SPAWN_EGG);
        }
        ItemStack stack = new ItemStack(base);
        CompoundTag data = new CompoundTag();
        data.putString(KEY, BossJson.toJson(def));
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        stack.set(DataComponents.CUSTOM_NAME, BossText.name(def));
        // The enchantment glint gives the egg its glowing name.
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        List<Component> lore = new ArrayList<>();
        lore.add(BossText.plain("Boss Egg", ChatFormatting.DARK_PURPLE));
        lore.add(BossText.plain(BossDefinition.shortId(def.entityType) + "  |  " + BossDefinition.trim(def.health) + " HP", ChatFormatting.GRAY));
        if (!def.abilities.isEmpty()) {
            lore.add(BossText.plain(def.abilities.size() + " abilities", ChatFormatting.GRAY));
        }
        stack.set(DataComponents.LORE, new ItemLore(lore));
        return stack;
    }

    /** Returns the definition stored in the stack, or null if it is not a boss egg. */
    public static BossDefinition read(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        CustomData component = stack.get(DataComponents.CUSTOM_DATA);
        if (component == null) {
            return null;
        }
        String json = component.copyTag().getStringOr(KEY, "");
        return json.isEmpty() ? null : BossJson.fromJson(json);
    }

    public static void registerEvents() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            ItemStack stack = player.getItemInHand(hand);
            BossDefinition def = read(stack);
            if (def == null || player.isSpectator()) {
                return InteractionResult.PASS;
            }
            // Clicking a Boss Spawner with an egg loads the egg into it instead.
            if (level.getBlockState(hit.getBlockPos()).is(ModBlocks.BOSS_SPAWNER)) {
                return InteractionResult.PASS;
            }
            if (level instanceof ServerLevel serverLevel) {
                String problem = def.validate();
                if (problem != null) {
                    if (player instanceof ServerPlayer serverPlayer) {
                        serverPlayer.sendSystemMessage(Component.literal("Cannot spawn boss: " + problem).withStyle(ChatFormatting.RED), true);
                    }
                    return InteractionResult.FAIL;
                }
                BlockPos target = hit.getBlockPos().relative(hit.getDirection());
                Vec3 at = Vec3.atBottomCenterOf(target);
                Mob boss = BossSpawner.spawnBoss(serverLevel, at.x, at.y, at.z, player.getYRot() + 180f, def);
                if (boss != null && !player.isCreative()) {
                    stack.shrink(1);
                }
            }
            return InteractionResult.SUCCESS;
        });
        // Using the egg on water/air must not fall back to the vanilla spawn egg behaviour.
        UseItemCallback.EVENT.register((player, level, hand) ->
                read(player.getItemInHand(hand)) != null ? InteractionResult.FAIL : InteractionResult.PASS);
    }
}
