package net.bentleybear.abracadabra.buildinggadgets.client.particles.fluidparticle;

import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.BreakingItemParticle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.fluid.FluidTintSource;
import net.neoforged.neoforge.fluids.FluidStack;

public class FluidFlowParticle extends BreakingItemParticle {
    private double targetX;
    private double targetY;
    private double targetZ;
    Random random = new Random();
    private float partSize;
    private boolean doGravity;
    private boolean shrinking;
    private FluidStack fluidStack;
    public static ParticleProvider<FluidFlowParticleData> FACTORY = (data, world, x, y, z, xAux, yAux, zAux, random) -> new FluidFlowParticle(
        world, x, y, z, data.getFluidStack(), data.doGravity, data.shrinking
    );

    public FluidFlowParticle(ClientLevel world, double x, double y, double z, FluidStack fluidStack, boolean gravity, boolean shrinking) {
        super(world, x, y, z, resolveSprite(fluidStack));
        this.fluidStack = fluidStack;
        this.doGravity = gravity;
        this.shrinking = shrinking;
        this.xd = 0.0;
        this.yd = 0.0;
        this.zd = 0.0;
        if (shrinking) {
            this.targetX = x + 1.75;
            this.targetY = y + 1.75;
            this.targetZ = z + 1.75;
        } else {
            double randomX = this.random.nextFloat();
            double randomY = this.random.nextFloat();
            double randomZ = this.random.nextFloat();
            this.xo = x + randomX;
            this.yo = y + randomY;
            this.zo = z + randomZ;
            this.setPos(this.xo, this.yo, this.zo);
            this.targetX = x;
            this.targetY = y;
            this.targetZ = z;
        }

        Vec3 target = new Vec3(this.targetX, this.targetY, this.targetZ);
        Vec3 source = new Vec3(this.x, this.y, this.z);
        Vec3 path = target.subtract(source).normalize().multiply(1.0, 1.0, 1.0);
        float minSize = 0.25F;
        float maxSize = 0.5F;
        this.partSize = minSize + this.random.nextFloat() * (maxSize - minSize);
        float speedModifier = 0.5F * (this.partSize - minSize) / (maxSize - minSize) + 0.25F;
        int ticksPerBlock = 15;
        float speedAdjust = ticksPerBlock * (1.0F / speedModifier);
        this.xd = this.xd + path.x / speedAdjust;
        this.yd = this.yd + path.y / speedAdjust;
        this.zd = this.zd + path.z / speedAdjust;
        this.lifetime = 30;
        int longLifeChance = this.random.nextInt(20);
        if (longLifeChance == 0) {
            this.lifetime = 120;
        }

        this.scale(this.partSize);
        this.partSize = this.quadSize;
        int i = resolveTintColor(fluidStack);
        this.rCol *= (i >> 16 & 0xFF) / 255.0F;
        this.gCol *= (i >> 8 & 0xFF) / 255.0F;
        this.bCol *= (i & 0xFF) / 255.0F;
        if (gravity) {
            this.xd = 0.0;
            this.yd = 0.0;
            this.zd = 0.0;
            this.gravity = 0.0625F;
            this.hasPhysics = true;
            this.age = this.lifetime / 2;
            this.scale(2.0F);
            this.partSize = this.quadSize;
            this.updateColorAndGravity();
        } else {
            this.gravity = 0.0F;
            this.hasPhysics = false;
        }

        if (!shrinking) {
            this.updateColorAndGravity();
        }
    }

    private static TextureAtlasSprite resolveSprite(FluidStack fluidStack) {
        FluidState state = fluidStack.getFluid().defaultFluidState();
        FluidModel model = Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(state);
        return model.stillMaterial().sprite();
    }

    private static int resolveTintColor(FluidStack fluidStack) {
        FluidState state = fluidStack.getFluid().defaultFluidState();
        FluidModel model = Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(state);
        FluidTintSource tintSource = model.fluidTintSource();
        return tintSource != null ? tintSource.colorAsStack(fluidStack) : -1;
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
        } else {
            this.yd = this.yd - 0.04 * this.gravity;
            this.move(this.xd, this.yd, this.zd);
        }

        if (!this.shrinking && this.y <= this.targetY) {
            this.remove();
        }

        this.updateColorAndGravity();
    }

    public void updateColorAndGravity() {
        float relativeAge = (float)(this.lifetime - this.age) / this.lifetime;
        float shrink = Mth.lerp(relativeAge, 0.1F, 1.0F);
        this.quadSize = this.partSize * shrink;
        float adjustedAge = (float)Math.pow(relativeAge, 2.0);
        if (this.shrinking) {
            this.rCol = Mth.lerp(adjustedAge, 0.0F, this.rCol);
            this.gCol = Mth.lerp(adjustedAge, 0.0F, this.gCol);
            this.bCol = Mth.lerp(adjustedAge, 0.0F, this.bCol);
        } else {
            int i = resolveTintColor(this.fluidStack);
            float targetRed = (i >> 16 & 0xFF) / 255.0F;
            float targetGreen = (i >> 8 & 0xFF) / 255.0F;
            float targetBlue = (i & 0xFF) / 255.0F;
            this.rCol = Mth.lerp(adjustedAge, targetRed, this.rCol);
            this.gCol = Mth.lerp(adjustedAge, targetGreen, this.gCol);
            this.bCol = Mth.lerp(adjustedAge, targetBlue, this.bCol);
        }

        if (relativeAge < 0.5F) {
            adjustedAge = (float)Math.pow(relativeAge / 0.5F, 2.0);
            if (this.shrinking) {
                this.alpha = Mth.lerp(adjustedAge, 0.4F, 1.0F);
            } else {
                this.alpha = Mth.lerp(adjustedAge, 1.0F, 0.2F);
            }
        }

        if (!this.doGravity) {
            int gravityChance = this.random.nextInt(2);
            if (relativeAge < 0.75F && gravityChance == 0) {
                this.gravity = 0.05F;
            }
        }
    }

    @Override
    protected int getLightCoords(float pPartialTick) {
        return 15728768;
    }
}
