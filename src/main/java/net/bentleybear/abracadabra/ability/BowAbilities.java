package net.bentleybear.abracadabra.ability;

import java.util.function.Predicate;

import net.bentleybear.abracadabra.entity.UpgradedArrow;
import net.bentleybear.abracadabra.item.PotionCanisterItem;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The bow and crossbow upgrades: they turn the arrow being shot into an {@link UpgradedArrow}. */
public final class BowAbilities {

    private BowAbilities() {
    }

    private static final double AIM_RANGE = 50;

    /** The arrow to shoot from {@code weapon}: the same one if no upgrade changes it. */
    public static AbstractArrow upgrade(AbstractArrow arrow, ItemStack weapon) {
        Abilities abilities = ModAbilities.get(weapon);
        // Spectral and modded arrows keep their own behaviour.
        if (abilities.settings().isEmpty() || arrow.getClass() != Arrow.class || arrow.level().isClientSide()) return arrow;

        boolean epic = abilities.isOn(Ability.EPIC_ARROW) && weapon.has(ModAbilities.EPIC_READY.get());
        int homing = abilities.setting(Ability.HOMING);
        boolean phase = abilities.isOn(Ability.PHASE);
        ItemStack potion = drawPotion(arrow, abilities);
        if (!epic && homing <= 0 && !phase && potion.isEmpty()) return arrow;

        UpgradedArrow upgraded = new UpgradedArrow((Arrow) arrow);
        if (!potion.isEmpty()) {
            upgraded.setPotion(potion, abilities.isOn(Ability.POTION_ARROW), abilities.isOn(Ability.SPLASH), abilities.isOn(Ability.LINGERING));
        }
        upgraded.setPhase(phase);
        if (homing > 0 || epic) {
            upgraded.setHoming(homing == 2);
            if (arrow.getOwner() instanceof LivingEntity shooter) {
                upgraded.setTarget(lookedAt(shooter, AIM_RANGE, upgraded::canHome));
            }
        }
        if (epic) {
            upgraded.setEpic();
            weapon.remove(ModAbilities.EPIC_READY.get());
            ModAbilities.startCooldown(weapon, Ability.EPIC_ARROW, arrow.level().getGameTime());
        }
        return upgraded;
    }

    /** Uses up potion for the upgrades that are on: 25 mB each for Potion Arrow and Splash, 50 for Lingering. Empty if there is none. */
    private static ItemStack drawPotion(AbstractArrow arrow, Abilities abilities) {
        int needed = (abilities.isOn(Ability.POTION_ARROW) ? 25 : 0) + (abilities.isOn(Ability.SPLASH) ? 25 : 0)
                + (abilities.isOn(Ability.LINGERING) ? 50 : 0);
        // Tipped arrows already carry a potion.
        if (needed == 0 || arrow.getPickupItemStackOrigin().has(DataComponents.POTION_CONTENTS)
                || !(arrow.getOwner() instanceof Player player)) return ItemStack.EMPTY;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!(stack.getItem() instanceof PotionCanisterItem) || PotionCanisterItem.amount(stack) < needed) continue;
            PotionContents contents = PotionCanisterItem.contents(stack);
            if (!contents.hasEffects()) continue;
            ItemStack potion = arrow.getPickupItemStackOrigin().copyWithCount(1);
            potion.set(DataComponents.POTION_CONTENTS, contents);
            if (!player.hasInfiniteMaterials()) PotionCanisterItem.drain(stack, needed);
            return potion;
        }
        return ItemStack.EMPTY;
    }

    /** The closest matching entity in the crosshair within {@code range} blocks and not behind a wall, or null. */
    public static LivingEntity lookedAt(LivingEntity looker, double range, Predicate<LivingEntity> matches) {
        Vec3 start = looker.getEyePosition();
        Vec3 end = looker.level().clip(new ClipContext(start, start.add(looker.getLookAngle().scale(range)),
                ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, looker)).getLocation();
        LivingEntity closest = null;
        double closestDistance = Double.MAX_VALUE;
        for (Entity entity : looker.level().getEntities(looker, new AABB(start, end).inflate(1))) {
            if (!(entity instanceof LivingEntity living) || !living.isAlive() || !matches.test(living)) continue;
            AABB box = entity.getBoundingBox().inflate(0.3);
            double distance = box.contains(start) ? 0 : box.clip(start, end).map(start::distanceToSqr).orElse(Double.MAX_VALUE);
            if (distance < closestDistance) {
                closest = living;
                closestDistance = distance;
            }
        }
        return closest;
    }
}
