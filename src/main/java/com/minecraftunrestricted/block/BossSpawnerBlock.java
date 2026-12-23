package com.minecraftunrestricted.block;

import com.minecraftunrestricted.boss.BossEggs;
import com.minecraftunrestricted.network.Access;
import com.minecraftunrestricted.network.OpenSpawnerPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * The Boss Spawner: load a boss egg into it (right-click with the egg), right-click with
 * an empty hand to set the timer, and the boss spawns on top of the block.
 */
public class BossSpawnerBlock extends BaseEntityBlock {
    public BossSpawnerBlock(Properties properties) {
        super(properties);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BossSpawnerBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlocks.BOSS_SPAWNER_BE, BossSpawnerBlockEntity::tick);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        if (BossEggs.read(stack) == null) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer serverPlayer && Access.checkAndNotify(serverPlayer)
                && level.getBlockEntity(pos) instanceof BossSpawnerBlockEntity spawner) {
            ItemStack old = spawner.setEgg(stack.copyWithCount(1));
            if (!player.isCreative()) {
                stack.shrink(1);
                if (!old.isEmpty()) {
                    player.getInventory().placeItemBackInInventory(old, net.minecraft.util.Prediction.SERVER_ONLY);
                }
            }
            serverPlayer.sendSystemMessage(Component.literal("Boss egg loaded. Right-click with an empty hand to set the timer.")
                    .withStyle(ChatFormatting.GREEN), true);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer serverPlayer && Access.checkAndNotify(serverPlayer)
                && level.getBlockEntity(pos) instanceof BossSpawnerBlockEntity spawner) {
            ServerPlayNetworking.send(serverPlayer, new OpenSpawnerPayload(spawner.toStateJson()));
        }
        return InteractionResult.SUCCESS;
    }

    /** Hands the loaded egg back when the block is broken by a player. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof BossSpawnerBlockEntity spawner
                && !spawner.getEgg().isEmpty()) {
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, spawner.getEgg());
            spawner.setEgg(ItemStack.EMPTY);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }
}
