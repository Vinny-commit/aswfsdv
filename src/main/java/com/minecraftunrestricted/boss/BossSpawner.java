package com.minecraftunrestricted.boss;

import com.minecraftunrestricted.MinecraftUnrestricted;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

/** Creates boss and minion entities from definitions. Server side only. */
public final class BossSpawner {
    public static final String MINION_TAG = "bossforge_minion";

    private BossSpawner() {
    }

    /** Spawns the boss. Returns null (and logs) when the entity could not be created. */
    public static Mob spawnBoss(ServerLevel level, double x, double y, double z, float yaw, BossDefinition def) {
        Optional<EntityType<?>> type = BossDefinition.entityType(def.entityType);
        if (type.isEmpty()) {
            return null;
        }
        Mob mob = create(level, type.get(), x, y, z, yaw);
        if (mob == null) {
            return null;
        }
        applyBoss(mob, def);
        mob.addTag(BossManager.TAG_PREFIX + BossJson.pack(def));
        level.addFreshEntity(mob);
        if (def.spawnMessage != null && !def.spawnMessage.isBlank() && level.getServer() != null) {
            level.getServer().getPlayerList().broadcastSystemMessage(Component.literal(def.spawnMessage), false);
        }
        return mob;
    }

    public static Mob spawnMinion(ServerLevel level, double x, double y, double z, BossDefinition.AbilityEntry ability) {
        Optional<EntityType<?>> type = BossDefinition.entityType(ability.entity);
        if (type.isEmpty()) {
            return null;
        }
        Mob mob = create(level, type.get(), x, y, z, level.getRandom().nextFloat() * 360f);
        if (mob == null) {
            return null;
        }
        mob.setBaby(ability.baby);
        scaleAttribute(mob, Attributes.MAX_HEALTH, ability.healthMultiplier);
        mob.setHealth(mob.getMaxHealth());
        scaleAttribute(mob, Attributes.ATTACK_DAMAGE, ability.damageMultiplier);
        mob.addTag(MINION_TAG);
        mob.setPersistenceRequired();
        level.addFreshEntity(mob);
        return mob;
    }

    private static Mob create(ServerLevel level, EntityType<?> type, double x, double y, double z, float yaw) {
        Entity raw = type.create(level, EntitySpawnReason.COMMAND);
        if (!(raw instanceof Mob mob)) {
            if (raw != null) {
                raw.discard();
            }
            MinecraftUnrestricted.LOGGER.warn("{} is not a mob, cannot spawn it", type);
            return null;
        }
        mob.setPos(x, y, z);
        mob.setYRot(yaw);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(x, y, z)), EntitySpawnReason.COMMAND, null);
        return mob;
    }

    private static void applyBoss(Mob mob, BossDefinition def) {
        mob.setCustomName(BossText.name(def));
        mob.setCustomNameVisible(def.nameVisible);
        mob.setGlowingTag(def.glowing);
        mob.setPersistenceRequired();
        mob.setBaby(def.baby);

        setBase(mob, Attributes.MAX_HEALTH, def.health);
        mob.setHealth((float) def.health);
        setBase(mob, Attributes.ATTACK_DAMAGE, def.damage);
        setBase(mob, Attributes.ARMOR, def.armor);
        setBase(mob, Attributes.ARMOR_TOUGHNESS, def.toughness);
        setBase(mob, Attributes.KNOCKBACK_RESISTANCE, def.knockbackResistance);
        setBase(mob, Attributes.FOLLOW_RANGE, def.followRange);
        setBase(mob, Attributes.SCALE, def.scale);
        scaleAttribute(mob, Attributes.MOVEMENT_SPEED, def.speedMultiplier);

        gear(mob, EquipmentSlot.MAINHAND, def.mainHand, def.dropGear);
        gear(mob, EquipmentSlot.OFFHAND, def.offHand, def.dropGear);
        gear(mob, EquipmentSlot.HEAD, def.head, def.dropGear);
        gear(mob, EquipmentSlot.CHEST, def.chest, def.dropGear);
        gear(mob, EquipmentSlot.LEGS, def.legs, def.dropGear);
        gear(mob, EquipmentSlot.FEET, def.feet, def.dropGear);

        for (BossDefinition.EffectEntry entry : def.effects) {
            BossDefinition.effect(entry.effect).ifPresent(effect ->
                    mob.addEffect(new MobEffectInstance(effect, -1, entry.amplifier, false, false, true)));
        }
    }

    private static void setBase(LivingEntity entity, Holder<Attribute> attribute, double value) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(value);
        }
    }

    private static void scaleAttribute(LivingEntity entity, Holder<Attribute> attribute, double multiplier) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(instance.getBaseValue() * multiplier);
        }
    }

    private static void gear(Mob mob, EquipmentSlot slot, String id, boolean drop) {
        if (id == null || id.isBlank()) {
            return;
        }
        ItemStack stack = ItemStack.EMPTY;
        if (!id.trim().equalsIgnoreCase("none")) {
            Optional<Item> item = BossDefinition.item(id);
            if (item.isEmpty()) {
                return;
            }
            stack = new ItemStack(item.get());
        }
        mob.setItemSlot(slot, stack);
        mob.setDropChance(slot, drop ? 1.0f : 0.0f);
    }
}
