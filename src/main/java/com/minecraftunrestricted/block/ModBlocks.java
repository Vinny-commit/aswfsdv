package com.minecraftunrestricted.block;

import com.minecraftunrestricted.MinecraftUnrestricted;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Registration of the Boss Spawner block, its item and its block entity type. */
public final class ModBlocks {
    public static Block BOSS_SPAWNER;
    public static Item BOSS_SPAWNER_ITEM;
    public static BlockEntityType<BossSpawnerBlockEntity> BOSS_SPAWNER_BE;

    private ModBlocks() {
    }

    public static void register() {
        Identifier id = MinecraftUnrestricted.id("boss_spawner");
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
        BOSS_SPAWNER = Registry.register(BuiltInRegistries.BLOCK, id,
                new BossSpawnerBlock(BlockBehaviour.Properties.of()
                        .setId(blockKey)
                        .strength(3.0f, 3600000.0f)
                        .sound(SoundType.METAL)
                        .lightLevel(state -> 7)));
        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
        BOSS_SPAWNER_ITEM = Registry.register(BuiltInRegistries.ITEM, id,
                new BlockItem(BOSS_SPAWNER, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));
        BOSS_SPAWNER_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id,
                FabricBlockEntityTypeBuilder.create(BossSpawnerBlockEntity::new, BOSS_SPAWNER).build());
    }
}
