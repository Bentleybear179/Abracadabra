package net.bentleybear.abracadabra.buildinggadgets.client.particles;

import net.bentleybear.abracadabra.Abracadabra;

import net.bentleybear.abracadabra.buildinggadgets.client.particles.fluidparticle.FluidFlowParticleType;
import net.bentleybear.abracadabra.buildinggadgets.client.particles.itemparticle.ItemFlowParticleType;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES = DeferredRegister.create(Registries.PARTICLE_TYPE, Abracadabra.MODID);
    public static final DeferredHolder<ParticleType<?>, ItemFlowParticleType> ITEMFLOWPARTICLE = PARTICLE_TYPES.register(
        "itemflowparticle", () -> new ItemFlowParticleType(false)
    );
    public static final DeferredHolder<ParticleType<?>, FluidFlowParticleType> FLUIDFLOWPARTICLE = PARTICLE_TYPES.register(
        "fluidflowparticle", () -> new FluidFlowParticleType(false)
    );
}
