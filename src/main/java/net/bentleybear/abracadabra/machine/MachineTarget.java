package net.bentleybear.abracadabra.machine;

import java.util.List;
import java.util.Locale;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/** What a clicker, swapper or sensor looks for. */
public enum MachineTarget {
    BLOCK("filter-block"),
    AIR("filter-air"),
    NONE("entity-none"),
    ALL("entity-all"),
    LIVING("target-both"),
    HOSTILE("mobscanner"),
    PASSIVE("passivemob"),
    ADULT("passivemob-adult"),
    CHILD("passivemob-child"),
    PLAYER("player"),
    ITEM("item");

    public static final List<MachineTarget> CLICKER = List.of(BLOCK, AIR, LIVING, HOSTILE, PASSIVE, ADULT, CHILD, PLAYER);
    public static final List<MachineTarget> SWAPPER = List.of(NONE, ALL, LIVING, HOSTILE, PASSIVE, ADULT, CHILD, PLAYER, ITEM);
    public static final List<MachineTarget> SENSOR = List.of(BLOCK, AIR, LIVING, HOSTILE, PASSIVE, ADULT, CHILD, PLAYER, ITEM);

    final String icon;

    MachineTarget(String icon) {
        this.icon = icon;
    }

    public boolean isEntity() {
        return this != BLOCK && this != AIR && this != NONE;
    }

    /** Whether an entity is one of these. */
    public boolean matches(Entity entity) {
        if (!entity.isAlive() || entity.isSpectator()) return false;
        return switch (this) {
            case BLOCK, AIR, NONE -> false;
            case ALL -> true;
            case LIVING -> entity instanceof LivingEntity;
            case HOSTILE -> entity instanceof Enemy;
            case PASSIVE -> entity instanceof LivingEntity && !(entity instanceof Enemy) && !(entity instanceof Player);
            case ADULT -> entity instanceof AgeableMob mob && !mob.isBaby();
            case CHILD -> entity instanceof LivingEntity living && living.isBaby();
            case PLAYER -> entity instanceof Player;
            case ITEM -> entity instanceof ItemEntity;
        };
    }

    Component displayName() {
        return Component.translatable("machine_target.abracadabra." + name().toLowerCase(Locale.ROOT));
    }
}
