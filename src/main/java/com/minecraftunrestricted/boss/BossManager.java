package com.minecraftunrestricted.boss;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Keeps track of every living boss: boss bar, timed abilities, minions and death handling.
 * The definition travels with the boss entity as an entity tag, so a boss keeps its
 * abilities and bar after the world is saved and reloaded.
 */
public final class BossManager {
    public static final String TAG_PREFIX = "bossforge:";

    private static final Map<UUID, Controller> CONTROLLERS = new HashMap<>();

    private BossManager() {
    }

    private static final class Controller {
        final Mob boss;
        final BossDefinition def;
        final ServerBossEvent bar;
        final int[] timers;
        final List<UUID> minions = new ArrayList<>();
        int age;

        Controller(Mob boss, BossDefinition def) {
            this.boss = boss;
            this.def = def;
            this.bar = new ServerBossEvent(UUID.randomUUID(), def.barTitle == null || def.barTitle.isBlank()
                    ? BossText.name(def) : Component.literal(def.barTitle), def.barColorEnum(), def.barStyleEnum());
            this.bar.setDarkenScreen(def.darkenSky);
            this.bar.setPlayBossMusic(def.dragonMusic);
            this.bar.setCreateWorldFog(def.thickenFog);
            this.timers = new int[def.abilities.size()];
            for (int i = 0; i < timers.length; i++) {
                timers[i] = ticks(def.abilities.get(i).intervalSec);
            }
        }
    }

    public static void init() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof Mob mob) {
                tryRegister(mob);
            }
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> dispose(entity.getUUID()));
        ServerLivingEntityEvents.AFTER_DEATH.register(BossManager::onDeath);
        ServerTickEvents.END_SERVER_TICK.register(BossManager::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> CONTROLLERS.clear());
    }

    /** Reads the entity's command tags; the method was renamed in newer versions, so look it up. */
    @SuppressWarnings("unchecked")
    private static java.util.Set<String> tagsOf(Mob mob) {
        for (String name : new String[]{"entityTags", "getTags", "tags", "getCommandTags"}) {
            try {
                java.lang.reflect.Method m = Entity.class.getMethod(name);
                Object result = m.invoke(mob);
                if (result instanceof java.util.Set<?> set) {
                    return (java.util.Set<String>) set;
                }
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                // try next name
            }
        }
        return java.util.Set.of();
    }

    private static void tryRegister(Mob mob) {
        for (String tag : tagsOf(mob)) {
            if (tag.startsWith(TAG_PREFIX)) {
                BossDefinition def = BossJson.unpack(tag.substring(TAG_PREFIX.length()));
                if (def != null) {
                    CONTROLLERS.put(mob.getUUID(), new Controller(mob, def));
                }
                return;
            }
        }
    }

    private static void dispose(UUID id) {
        Controller controller = CONTROLLERS.remove(id);
        if (controller != null) {
            controller.bar.removeAllPlayers();
        }
    }

    private static int ticks(double seconds) {
        return Math.max(1, (int) Math.round(seconds * 20));
    }

    // ------------------------------------------------------------------ tick

    private static void tick(MinecraftServer server) {
        if (CONTROLLERS.isEmpty()) {
            return;
        }
        for (Controller controller : new ArrayList<>(CONTROLLERS.values())) {
            Mob boss = controller.boss;
            if (boss.isRemoved() || !boss.isAlive()) {
                dispose(boss.getUUID());
                continue;
            }
            if (!(boss.level() instanceof ServerLevel level)) {
                continue;
            }
            controller.age++;
            if (controller.def.bossBar && controller.age % 5 == 1) {
                updateBar(controller, level);
            }
            runAbilities(controller, level);
        }
    }

    private static void updateBar(Controller controller, ServerLevel level) {
        Mob boss = controller.boss;
        double range = controller.def.barRange;
        List<ServerPlayer> inWorld = level.players();
        for (ServerPlayer player : new ArrayList<>(controller.bar.getPlayers())) {
            if (!inWorld.contains(player) || player.distanceToSqr(boss) > range * range) {
                controller.bar.removePlayer(player);
            }
        }
        for (ServerPlayer player : inWorld) {
            if (player.distanceToSqr(boss) <= range * range && !controller.bar.getPlayers().contains(player)) {
                controller.bar.addPlayer(player);
            }
        }
        controller.bar.setProgress(Mth.clamp(boss.getHealth() / boss.getMaxHealth(), 0f, 1f));
    }

    private static void runAbilities(Controller controller, ServerLevel level) {
        Mob boss = controller.boss;
        double healthPercent = boss.getHealth() / boss.getMaxHealth() * 100.0;
        for (int i = 0; i < controller.timers.length; i++) {
            BossDefinition.AbilityEntry ability = controller.def.abilities.get(i);
            if (healthPercent > ability.belowHealthPercent) {
                continue;
            }
            if (--controller.timers[i] > 0) {
                continue;
            }
            controller.timers[i] = ticks(ability.intervalSec);
            switch (ability.type) {
                case BossDefinition.SUMMON -> summon(controller, level, ability);
                case BossDefinition.LIGHTNING -> lightning(boss, level, ability);
                case BossDefinition.AURA -> aura(boss, level, ability);
                case BossDefinition.HEAL -> boss.heal((float) (boss.getMaxHealth() * ability.healPercent / 100.0));
                default -> {
                }
            }
        }
    }

    private static void summon(Controller controller, ServerLevel level, BossDefinition.AbilityEntry ability) {
        controller.minions.removeIf(id -> {
            Entity entity = level.getEntity(id);
            return entity == null || !entity.isAlive();
        });
        int room = Math.max(0, ability.maxAlive - controller.minions.size());
        int amount = Math.min(ability.count, room);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Mob boss = controller.boss;
        for (int i = 0; i < amount; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = 2.0 + random.nextDouble() * 3.0;
            double x = boss.getX() + Math.cos(angle) * distance;
            double z = boss.getZ() + Math.sin(angle) * distance;
            Mob minion = BossSpawner.spawnMinion(level, x, boss.getY(), z, ability);
            if (minion != null) {
                controller.minions.add(minion.getUUID());
                if (boss.getTarget() != null) {
                    minion.setTarget(boss.getTarget());
                }
            }
        }
    }

    private static void lightning(Mob boss, ServerLevel level, BossDefinition.AbilityEntry ability) {
        List<ServerPlayer> players = nearbyPlayers(boss, level, ability.radius);
        if (players.isEmpty()) {
            return;
        }
        ServerPlayer target = players.get(ThreadLocalRandom.current().nextInt(players.size()));
        LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        if (bolt != null) {
            bolt.setPos(target.getX(), target.getY(), target.getZ());
            level.addFreshEntity(bolt);
        }
    }

    private static void aura(Mob boss, ServerLevel level, BossDefinition.AbilityEntry ability) {
        BossDefinition.effect(ability.effect).ifPresent(effect -> {
            int duration = ticks(ability.durationSec);
            for (ServerPlayer player : nearbyPlayers(boss, level, ability.radius)) {
                player.addEffect(new MobEffectInstance(effect, duration, ability.amplifier, false, true, true));
            }
        });
    }

    private static List<ServerPlayer> nearbyPlayers(Entity center, ServerLevel level, double radius) {
        List<ServerPlayer> result = new ArrayList<>();
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator() && player.isAlive() && player.distanceToSqr(center) <= radius * radius) {
                result.add(player);
            }
        }
        return result;
    }

    // ------------------------------------------------------------------ death

    private static void onDeath(LivingEntity entity, DamageSource source) {
        Controller controller = CONTROLLERS.get(entity.getUUID());
        if (controller == null || !(entity.level() instanceof ServerLevel level)) {
            return;
        }
        dispose(entity.getUUID());
        BossDefinition def = controller.def;
        Vec3 pos = entity.position();
        if (def.xpReward > 0) {
            ExperienceOrb.award(level, pos, def.xpReward);
        }
        for (BossDefinition.DropEntry drop : def.drops) {
            Item item = BossDefinition.item(drop.item).orElse(null);
            if (item == null) {
                continue;
            }
            int remaining = drop.count;
            while (remaining > 0) {
                ItemStack stack = new ItemStack(item);
                int size = Math.min(remaining, Math.max(1, stack.getMaxStackSize()));
                stack.setCount(size);
                level.addFreshEntity(new ItemEntity(level, pos.x, pos.y + 0.5, pos.z, stack));
                remaining -= size;
            }
        }
        if (def.killMinionsOnDeath) {
            for (UUID id : controller.minions) {
                Entity minion = level.getEntity(id);
                if (minion != null) {
                    minion.discard();
                }
            }
        }
        if (def.deathMessage != null && !def.deathMessage.isBlank() && level.getServer() != null) {
            level.getServer().getPlayerList().broadcastSystemMessage(Component.literal(def.deathMessage), false);
        }
    }
}
