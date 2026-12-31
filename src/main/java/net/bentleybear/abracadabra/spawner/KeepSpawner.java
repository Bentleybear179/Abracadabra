package net.bentleybear.abracadabra.spawner;

import java.util.Optional;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/** In a loot table, puts the mob and settings of the broken spawner, vanilla's or ours, in the item. */
public class KeepSpawner extends LootItemConditionalFunction {

    static final MapCodec<KeepSpawner> CODEC = RecordCodecBuilder.mapCodec(instance -> commonFields(instance).apply(instance, KeepSpawner::new));

    private KeepSpawner(Optional<Holder<LootItemCondition>> condition) {
        super(condition);
    }

    public static LootItemConditionalFunction.Builder<?> keepSpawner() {
        return simpleBuilder(KeepSpawner::new);
    }

    @Override
    public MapCodec<KeepSpawner> codec() {
        return CODEC;
    }

    @Override
    protected void validateCustom(ValidationContext context) {
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        var entity = context.getOptional(LootContextParams.BLOCK_ENTITY);
        if (!(entity instanceof SpawnerBlockEntity) && !(entity instanceof ArcaneSpawnerEntity)) return stack;
        CompoundTag saved = entity.saveCustomOnly(context.getLevel().registryAccess());
        // How long it had to wait doesn't matter, and without it equal ones stack.
        saved.remove("Delay");
        stack.set(DataComponents.BLOCK_ENTITY_DATA, TypedEntityData.of(Spawners.ENTITY.get(), saved));
        return stack;
    }
}
