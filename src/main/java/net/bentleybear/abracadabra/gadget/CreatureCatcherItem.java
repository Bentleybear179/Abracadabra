package net.bentleybear.abracadabra.gadget;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

import net.neoforged.neoforge.common.Tags;

import org.jspecify.annotations.Nullable;

/** Throw it at a mob to catch it, with everything about it; throw the full one at a block to let the mob out there. */
public class CreatureCatcherItem extends Item {

    public CreatureCatcherItem(Properties properties) {
        super(properties);
    }

    /** The type of the mob inside, or null if it is empty. */
    public static @Nullable EntityType<?> caught(ItemStack catcher) {
        TypedEntityData<EntityType<?>> data = catcher.get(DataComponents.ENTITY_DATA);
        return data == null ? null : data.type();
    }

    public static boolean canCatch(Mob mob, @Nullable Entity thrower) {
        if (!mob.isAlive() || mob.isMultipartEntity() || mob.is(Tags.EntityTypes.CAPTURING_NOT_SUPPORTED) || mob.is(Gadgets.CREATURE_CATCHER_DENY)) {
            return false;
        }
        // Not somebody else's pet.
        return !(mob instanceof OwnableEntity pet) || pet.getOwnerReference() == null || thrower instanceof LivingEntity owner && pet.getOwnerReference().matches(owner);
    }

    /** Takes the mob out of the world into a new catcher. */
    static ItemStack catchMob(Mob mob) {
        mob.ejectPassengers();
        mob.stopRiding();
        mob.dropLeash();
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, mob.registryAccess());
        mob.saveWithoutId(output);
        ItemStack catcher = new ItemStack(Gadgets.CREATURE_CATCHER.get());
        catcher.set(DataComponents.ENTITY_DATA, TypedEntityData.of(mob.getType(), output.buildResult()));
        mob.discard();
        return catcher;
    }

    /** Puts the mob back into the world. */
    static boolean release(ServerLevel level, ItemStack catcher, Vec3 at) {
        TypedEntityData<EntityType<?>> data = catcher.get(DataComponents.ENTITY_DATA);
        Entity entity = data == null ? null : data.type().create(level, EntitySpawnReason.LOAD);
        if (entity == null) return false;
        entity.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), data.copyTagWithoutId()));
        // A catcher copied in creative mode holds the same mob twice.
        if (level.getEntity(entity.getUUID()) != null) entity.setUUID(java.util.UUID.randomUUID());
        entity.snapTo(at.x, at.y, at.z, entity.getYRot(), entity.getXRot());
        entity.setDeltaMovement(Vec3.ZERO);
        entity.resetFallDistance();
        return level.addFreshEntity(entity);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack catcher = player.getItemInHand(hand);
        level.playSound(null, player.blockPosition(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.5F, 0.6F);
        if (level instanceof ServerLevel) {
            ThrownCreatureCatcher thrown = new ThrownCreatureCatcher(level, player, catcher);
            thrown.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.5F, 0.5F);
            level.addFreshEntity(thrown);
        }
        catcher.consume(1, player);
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return caught(stack) != null || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        EntityType<?> caught = caught(stack);
        tooltip.accept(caught == null ? Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY)
                : Component.translatable("tooltip.abracadabra.caught", caught.getDescription()).withStyle(ChatFormatting.GREEN));
    }
}
