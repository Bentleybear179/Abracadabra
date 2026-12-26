package net.bentleybear.abracadabra.entity;

import net.bentleybear.abracadabra.Abracadabra;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {

    private ModEntities() {
    }

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, Abracadabra.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<PiglichEntity>> PIGLICH =
            ENTITIES.register("piglich", id -> EntityType.Builder.of(PiglichEntity::new, MobCategory.MONSTER)
                    .fireImmune()
                    .sized(1.0F, 2.8F)
                    .eyeHeight(2.2F)
                    .clientTrackingRange(10)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

    public static final DeferredHolder<EntityType<?>, EntityType<AlloyTrident>> ALLOY_TRIDENT =
            ENTITIES.register("alloy_trident", id -> EntityType.Builder.<AlloyTrident>of(AlloyTrident::new, MobCategory.MISC)
                    .noLootTable()
                    .sized(0.5F, 0.5F)
                    .eyeHeight(0.13F)
                    .clientTrackingRange(4)
                    .updateInterval(20)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

    public static final DeferredHolder<EntityType<?>, EntityType<UpgradedArrow>> UPGRADED_ARROW =
            ENTITIES.register("upgraded_arrow", id -> EntityType.Builder.<UpgradedArrow>of(UpgradedArrow::new, MobCategory.MISC)
                    .noLootTable()
                    .sized(0.5F, 0.5F)
                    .eyeHeight(0.13F)
                    .clientTrackingRange(4)
                    .updateInterval(20)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

    public static void register(IEventBus modEventBus) {
        ENTITIES.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) ->
                event.put(PIGLICH.get(), PiglichEntity.createAttributes().build()));
    }
}
