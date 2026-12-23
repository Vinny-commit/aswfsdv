package com.minecraftunrestricted.block;

import com.minecraftunrestricted.boss.BossDefinition;
import com.minecraftunrestricted.boss.BossEggs;
import com.minecraftunrestricted.boss.BossJson;
import com.minecraftunrestricted.boss.BossSpawner;
import com.minecraftunrestricted.network.SpawnerState;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.UUID;

/** Holds the egg and the timer settings of one Boss Spawner. */
public class BossSpawnerBlockEntity extends BlockEntity {
    private ItemStack egg = ItemStack.EMPTY;
    private int delaySeconds = 30;
    private boolean repeat = false;
    private int repeatSeconds = 120;
    /** Timer only runs while a player is within this many blocks (0 = always runs). */
    private int activationRange = 0;
    private boolean waitForDeath = true;
    private boolean armed = false;
    private int ticksLeft = 0;
    private String lastBoss = "";

    public BossSpawnerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.BOSS_SPAWNER_BE, pos, state);
    }

    public ItemStack getEgg() {
        return egg;
    }

    /** Replaces the egg and returns the previous one. Disarms the spawner when emptied. */
    public ItemStack setEgg(ItemStack newEgg) {
        ItemStack old = egg;
        egg = newEgg;
        if (newEgg.isEmpty()) {
            armed = false;
        }
        setChanged();
        return old;
    }

    public void applyConfig(SpawnerState s) {
        boolean wasArmed = armed;
        int oldDelay = delaySeconds;
        delaySeconds = Math.max(1, Math.min(s.delaySeconds, 86400));
        repeat = s.repeat;
        repeatSeconds = Math.max(1, Math.min(s.repeatSeconds, 86400));
        activationRange = Math.max(0, Math.min(s.activationRange, 256));
        waitForDeath = s.waitForDeath;
        armed = s.armed && !egg.isEmpty();
        if (armed && (!wasArmed || oldDelay != delaySeconds)) {
            ticksLeft = delaySeconds * 20;
        }
        setChanged();
    }

    public SpawnerState toState() {
        SpawnerState s = new SpawnerState();
        s.x = worldPosition.getX();
        s.y = worldPosition.getY();
        s.z = worldPosition.getZ();
        s.hasEgg = !egg.isEmpty();
        BossDefinition def = BossEggs.read(egg);
        s.eggName = def == null ? "" : def.name;
        s.delaySeconds = delaySeconds;
        s.repeat = repeat;
        s.repeatSeconds = repeatSeconds;
        s.activationRange = activationRange;
        s.waitForDeath = waitForDeath;
        s.armed = armed;
        s.secondsLeft = armed ? ticksLeft / 20 : -1;
        return s;
    }

    public String toStateJson() {
        return BossJson.GSON.toJson(toState());
    }

    // ------------------------------------------------------------------ ticking

    public static void tick(Level level, BlockPos pos, BlockState state, BossSpawnerBlockEntity spawner) {
        if (!(level instanceof ServerLevel serverLevel) || !spawner.armed || spawner.egg.isEmpty()) {
            return;
        }
        if (spawner.activationRange > 0 && !playerNear(serverLevel, pos, spawner.activationRange)) {
            return;
        }
        if (spawner.ticksLeft > 0) {
            spawner.ticksLeft--;
            if (spawner.ticksLeft % 20 == 0) {
                int seconds = spawner.ticksLeft / 20;
                if (seconds <= 10 || seconds == 30 || seconds == 60) {
                    announce(serverLevel, pos, seconds);
                }
                if (spawner.ticksLeft % 200 == 0) {
                    spawner.setChanged();
                }
            }
            return;
        }
        if (spawner.waitForDeath && spawner.previousBossAlive(serverLevel)) {
            spawner.ticksLeft = 20;
            return;
        }
        spawner.spawn(serverLevel, pos);
    }

    private void spawn(ServerLevel level, BlockPos pos) {
        BossDefinition def = BossEggs.read(egg);
        String problem = def == null ? "the egg has no boss data" : def.validate();
        if (problem != null) {
            armed = false;
            setChanged();
            for (ServerPlayer player : level.players()) {
                if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < 64 * 64) {
                    player.sendSystemMessage(Component.literal("Boss Spawner stopped: " + problem).withStyle(ChatFormatting.RED), true);
                }
            }
            return;
        }
        Mob boss = BossSpawner.spawnBoss(level, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 0f, def);
        lastBoss = boss == null ? "" : boss.getUUID().toString();
        if (repeat) {
            ticksLeft = repeatSeconds * 20;
        } else {
            armed = false;
        }
        setChanged();
    }

    private boolean previousBossAlive(ServerLevel level) {
        if (lastBoss.isEmpty()) {
            return false;
        }
        try {
            Entity entity = level.getEntity(UUID.fromString(lastBoss));
            return entity != null && entity.isAlive();
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static boolean playerNear(ServerLevel level, BlockPos pos, int range) {
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator()
                    && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= (double) range * range) {
                return true;
            }
        }
        return false;
    }

    private static void announce(ServerLevel level, BlockPos pos, int seconds) {
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < 48 * 48) {
                player.sendSystemMessage(Component.literal("Boss spawns in " + seconds + "s").withStyle(ChatFormatting.GOLD), true);
            }
        }
    }

    // ------------------------------------------------------------------ saving

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        egg = input.read("Egg", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        delaySeconds = input.getIntOr("Delay", 30);
        repeat = input.getBooleanOr("Repeat", false);
        repeatSeconds = input.getIntOr("RepeatSeconds", 120);
        activationRange = input.getIntOr("Range", 0);
        waitForDeath = input.getBooleanOr("WaitForDeath", true);
        armed = input.getBooleanOr("Armed", false);
        ticksLeft = input.getIntOr("TicksLeft", 0);
        lastBoss = input.getStringOr("LastBoss", "");
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("Egg", ItemStack.OPTIONAL_CODEC, egg);
        output.putInt("Delay", delaySeconds);
        output.putBoolean("Repeat", repeat);
        output.putInt("RepeatSeconds", repeatSeconds);
        output.putInt("Range", activationRange);
        output.putBoolean("WaitForDeath", waitForDeath);
        output.putBoolean("Armed", armed);
        output.putInt("TicksLeft", ticksLeft);
        output.putString("LastBoss", lastBoss);
    }
}
