package net.bentleybear.abracadabra.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.authlib.GameProfile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import net.neoforged.neoforge.common.util.FakePlayer;

/**
 * The unseen player that does a machine's work. It counts as the machine's owner, so mods that
 * protect land treat the machine as they would its owner.
 */
class MachinePlayer extends FakePlayer {

    private static final GameProfile NO_OWNER =
            new GameProfile(UUID.fromString("6b1f63b4-0d0c-4d52-8f8b-0c6b0a6f3f1e"), "[Machine]");

    MachinePlayer(ServerLevel level, @org.jspecify.annotations.Nullable UUID owner, String ownerName) {
        super(level, owner == null ? NO_OWNER : new GameProfile(owner, ownerName));
        // Buckets and the like reach only into the block being worked on.
        getAttribute(Attributes.BLOCK_INTERACTION_RANGE).setBaseValue(0.95);
    }

    /** Stands at the near side of a block, looking through it, holding {@code stack}. */
    void prepare(BlockPos target, Direction look, ItemStack stack, boolean sneaking) {
        setShiftKeyDown(sneaking);
        setPose(sneaking ? net.minecraft.world.entity.Pose.CROUCHING : net.minecraft.world.entity.Pose.STANDING);
        Vec3 eye = Vec3.atCenterOf(target).relative(look, -0.49);
        float yaw = look.getAxis().isHorizontal() ? look.toYRot() : 0;
        float pitch = look == Direction.DOWN ? 90 : look == Direction.UP ? -90 : 0;
        snapTo(eye.x, eye.y - getEyeHeight(), eye.z, yaw, pitch);
        setYHeadRot(yaw);
        getInventory().clearContent();
        getInventory().setItem(getInventory().getSelectedSlot(), stack);
        applyModifiers(stack, true);
    }

    /** Takes back the held item, and drops anything else the work gave the player. */
    ItemStack finish(ItemStack before, Vec3 dropAt) {
        if (isUsingItem()) stopUsingItem();
        applyModifiers(before, false);
        ItemStack held = getMainHandItem();
        getInventory().setItem(getInventory().getSelectedSlot(), ItemStack.EMPTY);
        List<ItemStack> extra = new ArrayList<>();
        for (ItemStack stack : getInventory()) if (!stack.isEmpty()) extra.add(stack.copy());
        getInventory().clearContent();
        for (ItemStack stack : extra) MachineBlockEntity.dropItem(level(), dropAt, Vec3.ZERO, stack);
        setShiftKeyDown(false);
        return held;
    }

    /** Fake players don't tick, so the held item's damage, efficiency and so on have to be applied by hand. */
    private void applyModifiers(ItemStack stack, boolean add) {
        stack.forEachModifier(EquipmentSlot.MAINHAND, (Holder<Attribute> attribute, AttributeModifier modifier) -> {
            AttributeInstance instance = getAttribute(attribute);
            if (instance == null) return;
            instance.removeModifier(modifier.id());
            if (add) instance.addTransientModifier(modifier);
        });
    }

    static BlockHitResult hit(BlockPos target, Direction look) {
        return new BlockHitResult(Vec3.atCenterOf(target).relative(look, -0.5), look.getOpposite(), target, false);
    }

    /** A fully charged attack. */
    void hitEntity(Entity entity) {
        attackStrengthTicker = 1000;
        attack(entity);
    }

    void useItemInAir() {
        gameMode.useItem(this, level(), getMainHandItem(), InteractionHand.MAIN_HAND);
    }
}
