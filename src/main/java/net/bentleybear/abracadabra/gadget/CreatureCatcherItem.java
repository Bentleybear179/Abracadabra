package net.bentleybear.abracadabra.gadget;

import java.util.List;
import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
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
    public static ItemStack catchMob(Mob mob) {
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

    /** A new copy of the mob inside, which isn't in the world yet, or null if there is none. */
    public static @Nullable Entity creature(ItemStack catcher, Level level) {
        TypedEntityData<EntityType<?>> data = catcher.get(DataComponents.ENTITY_DATA);
        Entity entity = data == null ? null : data.type().create(level, EntitySpawnReason.LOAD);
        if (entity != null) entity.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), data.copyTagWithoutId()));
        return entity;
    }

    /** The way the mob inside looked when it was caught. */
    public static float yRot(ItemStack catcher) {
        TypedEntityData<EntityType<?>> data = catcher.get(DataComponents.ENTITY_DATA);
        return data == null ? 0 : data.copyTagWithoutId().getListOrEmpty("Rotation").getFloatOr(0, 0);
    }

    /** What changes all the time or says nothing about what kind of mob it is. */
    private static final List<String> IGNORED = List.of("UUID", "Pos", "Motion", "Rotation", "OnGround", "fall_distance", "Fire", "Air",
            "PortalCooldown", "Invulnerable", "HasVisualFire", "TicksFrozen", "CustomName", "CustomNameVisible", "Silent", "NoGravity", "Glowing", "Tags", "Passengers",
            "Health", "HurtTime", "HurtByTimestamp", "DeathTime", "AbsorptionAmount", "attributes", "active_effects", "FallFlying", "Brain", "equipment",
            "drop_chances", "CanPickUpLoot", "PersistenceRequired", "leash", "LeftHanded", "NoAI", "Age", "ForcedAge", "InLove", "LoveCause",
            "FromBucket", "neoforge:spawn_type");

    /** Whether the mob inside is of the same type as another or, if {@code exact}, has the same color, variant and so on too. */
    public static boolean matches(ItemStack catcher, Entity other, boolean exact) {
        if (caught(catcher) != other.getType()) return false;
        if (!exact) return true;
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, other.registryAccess());
        other.saveWithoutId(output);
        CompoundTag theirs = output.buildResult();
        CompoundTag ours = catcher.get(DataComponents.ENTITY_DATA).copyTagWithoutId();
        for (String key : IGNORED) {
            theirs.remove(key);
            ours.remove(key);
        }
        return ours.equals(theirs);
    }

    /** Puts the mob back into the world. */
    static boolean release(ServerLevel level, ItemStack catcher, Vec3 at) {
        Entity entity = creature(catcher, level);
        if (entity == null) return false;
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
        level.playSound(null, player.blockPosition(), SoundEvents.SNOWBALL_THROW, SoundSource.NEUTRAL, 0.5F,
                0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
        if (level instanceof ServerLevel) {
            ThrownCreatureCatcher thrown = new ThrownCreatureCatcher(level, player, catcher);
            thrown.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.5F, 1.0F);
            level.addFreshEntity(thrown);
        }
        catcher.consume(1, player);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        TypedEntityData<EntityType<?>> data = stack.get(DataComponents.ENTITY_DATA);
        if (data == null) {
            tooltip.accept(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
            return;
        }
        Component name = context.registries() == null ? null : data.copyTagWithoutId()
                .read("CustomName", ComponentSerialization.CODEC, context.registries().createSerializationContext(NbtOps.INSTANCE)).orElse(null);
        tooltip.accept(Component.translatable("tooltip.abracadabra.caught",
                (name == null ? data.type().getDescription() : name).copy().withStyle(ChatFormatting.GREEN)).withStyle(ChatFormatting.DARK_GRAY));
    }
}
