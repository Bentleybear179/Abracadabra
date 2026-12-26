package net.bentleybear.abracadabra.buildinggadgets.common.blockentities;

import net.bentleybear.abracadabra.buildinggadgets.client.particles.fluidparticle.FluidFlowParticleData;
import net.bentleybear.abracadabra.buildinggadgets.client.particles.itemparticle.ItemFlowParticleData;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetUtils;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.fluids.FluidStack;

public class RenderBlockBE extends BlockEntity {
    public byte drawSize;
    public BlockState renderBlock;
    public BlockState sourceBlock;
    public BlockState targetBlock;
    public CompoundTag blockEntityData;
    public boolean shrinking;
    public boolean exchanging;
    public byte renderType;

    public RenderBlockBE(BlockPos pos, BlockState state) {
        super(net.bentleybear.abracadabra.buildinggadgets.setup.Registration.RenderBlock_BE.get(), pos, state);
    }

    public void tickClient() {
        this.increaseDrawSize();
        if (this.renderType == 5) {
            this.drawParticles();
        }
    }

    public void drawParticles() {
        if (this.renderBlock != null) {
            Random random = new Random();
            float nowScale = (float)this.drawSize / this.getMaxSize();
            if (this.renderBlock.getFluidState().isEmpty()) {
                if (this.shrinking) {
                    if (nowScale != 0.0F && nowScale < 0.5F) {
                        return;
                    }

                    ItemStack itemStack = GadgetUtils.getSimpleItemForBlock(this.renderBlock);
                    BlockPos startPos = this.getBlockPos();
                    if (nowScale != 0.0F) {
                        float yscale = Mth.lerp(nowScale, 0.75F, 1.0F);
                        ItemFlowParticleData data = new ItemFlowParticleData(itemStack, false, this.shrinking);

                        for (int i = 0; i < 2; i++) {
                            double randomX = random.nextFloat();
                            double randomZ = random.nextFloat();
                            this.level.addParticle(data, startPos.getX() + randomX, startPos.getY() + yscale, startPos.getZ() + randomZ, 0.0, 0.0, 0.0);
                        }
                    } else {
                        ItemFlowParticleData data = new ItemFlowParticleData(itemStack, true, this.shrinking);

                        for (int i = 0; i < 100; i++) {
                            double randomX = random.nextFloat();
                            double randomY = random.nextFloat();
                            double randomZ = random.nextFloat();
                            this.level.addParticle(data, startPos.getX() + randomX, startPos.getY() + randomY, startPos.getZ() + randomZ, 0.0, 0.0, 0.0);
                        }
                    }
                } else {
                    ItemStack itemStack = GadgetUtils.getSimpleItemForBlock(this.renderBlock);
                    BlockPos startPos = this.getBlockPos();
                    if (nowScale < 0.05) {
                        ItemFlowParticleData data = new ItemFlowParticleData(itemStack, true, !this.shrinking);

                        for (int i = 0; i < 100; i++) {
                            double randomX = random.nextFloat();
                            double randomY = random.nextFloat();
                            double randomZ = random.nextFloat();
                            this.level.addParticle(data, startPos.getX() + randomX, startPos.getY() + randomY, startPos.getZ() + randomZ, 0.0, 0.0, 0.0);
                        }
                    }

                    if (nowScale > 0.5F) {
                        return;
                    }

                    ItemFlowParticleData data = new ItemFlowParticleData(itemStack, false, this.shrinking);

                    for (int i = 0; i < 2; i++) {
                        this.level.addParticle(data, startPos.getX() + 0.5F, startPos.getY() + 0.5F, startPos.getZ() + 0.5F, 0.0, 0.0, 0.0);
                    }
                }
            } else if (this.shrinking) {
                if (nowScale != 0.0F && nowScale < 0.5F) {
                    return;
                }

                BlockPos startPos = this.getBlockPos();
                if (nowScale != 0.0F) {
                    float yscale = Mth.lerp(nowScale, 0.75F, 1.0F);
                    FluidFlowParticleData data = new FluidFlowParticleData(new FluidStack(this.renderBlock.getFluidState().getType(), 1000), false, this.shrinking);

                    for (int i = 0; i < 2; i++) {
                        double randomX = random.nextFloat();
                        double randomZ = random.nextFloat();
                        this.level.addParticle(data, startPos.getX() + randomX, startPos.getY() + yscale, startPos.getZ() + randomZ, 0.0, 0.0, 0.0);
                    }
                } else {
                    FluidFlowParticleData data = new FluidFlowParticleData(new FluidStack(this.renderBlock.getFluidState().getType(), 1000), true, this.shrinking);

                    for (int i = 0; i < 100; i++) {
                        double randomX = random.nextFloat();
                        double randomY = random.nextFloat();
                        double randomZ = random.nextFloat();
                        this.level.addParticle(data, startPos.getX() + randomX, startPos.getY() + randomY, startPos.getZ() + randomZ, 0.0, 0.0, 0.0);
                    }
                }
            } else {
                BlockPos startPos = this.getBlockPos();
                if (nowScale < 0.05) {
                    FluidFlowParticleData data = new FluidFlowParticleData(new FluidStack(this.renderBlock.getFluidState().getType(), 1000), true, !this.shrinking);

                    for (int i = 0; i < 100; i++) {
                        double randomX = random.nextFloat();
                        double randomY = random.nextFloat();
                        double randomZ = random.nextFloat();
                        this.level.addParticle(data, startPos.getX() + randomX, startPos.getY() + randomY, startPos.getZ() + randomZ, 0.0, 0.0, 0.0);
                    }
                }

                if (nowScale > 0.5F) {
                    return;
                }

                FluidFlowParticleData data = new FluidFlowParticleData(new FluidStack(this.renderBlock.getFluidState().getType(), 1000), false, this.shrinking);

                for (int i = 0; i < 2; i++) {
                    this.level.addParticle(data, startPos.getX() + 0.5F, startPos.getY() + 0.5F, startPos.getZ() + 0.5F, 0.0, 0.0, 0.0);
                }
            }
        }
    }

    public void tickServer() {
        this.increaseDrawSize();
        if (!this.shrinking || this.drawSize > 0) {
            if (this.drawSize >= this.getMaxSize()) {
                this.setRealBlock(this.targetBlock);
            }
        } else if (this.exchanging) {
            this.shrinking = false;
            this.renderBlock = this.targetBlock;
            this.markDirtyClient();
        } else {
            this.setRealBlock(Blocks.AIR.defaultBlockState());
        }
    }

    public byte getMaxSize() {
        return (byte)(this.renderType == 5 ? 40 : 20);
    }

    public void setRealBlock(BlockState realBlock) {
        if (realBlock == null) {
            this.level.setBlockAndUpdate(this.getBlockPos(), Blocks.AIR.defaultBlockState());
        } else {
            if (!realBlock.canSurvive(this.level, this.getBlockPos())) {
                List<ItemStack> drops = GadgetUtils.getDropsForBlockState((ServerLevel)this.level, this.getBlockPos(), realBlock, null);
                Iterator newBE = drops.iterator();
                if (newBE.hasNext()) {
                    ItemStack returnedItem = (ItemStack)newBE.next();
                    ItemEntity itementity = new ItemEntity(this.level, this.getBlockPos().getX(), this.getBlockPos().getY(), this.getBlockPos().getZ(), returnedItem);
                    itementity.setPickUpDelay(40);
                    this.level.addFreshEntity(itementity);
                    this.level.setBlockAndUpdate(this.getBlockPos(), Blocks.AIR.defaultBlockState());
                    return;
                }
            }

            BlockState adjustedState = Block.updateFromNeighbourShapes(realBlock, this.level, this.getBlockPos());
            this.level.setBlockAndUpdate(this.getBlockPos(), adjustedState);
            if (this.blockEntityData != null) {
                BlockEntity newBE = this.level.getBlockEntity(this.getBlockPos());
                if (newBE != null) {
                    try {
                        ValueInput wrapped = TagValueInput.create(ProblemReporter.DISCARDING, this.level.registryAccess(), this.blockEntityData);
                        newBE.loadCustomOnly(wrapped);
                    } catch (Exception e) {
                        System.out
                            .println(
                                "Failed to restore tile data for block at: "
                                    + this.getBlockPos()
                                    + " with NBT: "
                                    + this.blockEntityData
                                    + ". Consider adding it to the blacklist"
                            );
                    }
                }
            }
        }
    }

    public void increaseDrawSize() {
        if (this.shrinking) {
            this.drawSize--;
            if (this.drawSize <= 0) {
                this.drawSize = 0;
            }
        } else {
            this.drawSize++;
            if (this.drawSize >= this.getMaxSize()) {
                this.drawSize = this.getMaxSize();
            }
        }
    }

    public byte nextDrawSize() {
        return this.shrinking ? (byte)(this.drawSize - 1) : (byte)(this.drawSize + 1);
    }

    public void setRenderData(BlockState sourceBlock, BlockState targetBlock, byte renderType) {
        this.sourceBlock = sourceBlock;
        this.targetBlock = targetBlock;
        this.renderType = renderType;
        if (sourceBlock.equals(Blocks.AIR.defaultBlockState())) {
            this.exchanging = false;
            this.shrinking = false;
            this.renderBlock = targetBlock;
            this.drawSize = 0;
        } else if (targetBlock.equals(Blocks.AIR.defaultBlockState())) {
            this.exchanging = false;
            this.shrinking = true;
            this.renderBlock = sourceBlock;
            this.drawSize = this.getMaxSize();
        } else {
            this.exchanging = true;
            this.shrinking = true;
            this.renderBlock = sourceBlock;
            this.drawSize = this.getMaxSize();
        }

        this.markDirtyClient();
    }

    public void setBlockEntityData(CompoundTag tag) {
        this.blockEntityData = tag;
        this.markDirtyClient();
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.renderBlock = input.read("renderBlock", BlockState.CODEC).orElse(null);
        this.sourceBlock = input.read("sourceBlock", BlockState.CODEC).orElse(null);
        this.targetBlock = input.read("targetBlock", BlockState.CODEC).orElse(null);
        this.shrinking = input.getBooleanOr("shrinking", false);
        this.exchanging = input.getBooleanOr("exchanging", false);
        this.drawSize = input.getByteOr("drawSize", (byte)0);
        this.renderType = input.getByteOr("renderType", (byte)0);
        this.blockEntityData = input.read("blockEntityData", CompoundTag.CODEC).orElse(null);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (this.renderBlock != null) {
            output.store("renderBlock", BlockState.CODEC, this.renderBlock);
        }

        if (this.sourceBlock != null) {
            output.store("sourceBlock", BlockState.CODEC, this.sourceBlock);
        }

        if (this.targetBlock != null) {
            output.store("targetBlock", BlockState.CODEC, this.targetBlock);
        }

        output.putBoolean("shrinking", this.shrinking);
        output.putBoolean("exchanging", this.exchanging);
        output.putByte("drawSize", this.drawSize);
        output.putByte("renderType", this.renderType);
        if (this.blockEntityData != null) {
            output.store("blockEntityData", CompoundTag.CODEC, this.blockEntityData);
        }
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void handleUpdateTag(ValueInput input) {
        this.loadAdditional(input);
    }

    @Override
    public CompoundTag getUpdateTag(Provider provider) {
        return this.saveCustomOnly(provider);
    }

    @Override
    public void onDataPacket(Connection net, ValueInput input) {
        this.loadAdditional(input);
    }

    public void markDirtyClient() {
        this.setChanged();
        if (this.getLevel() != null) {
            BlockState state = this.getLevel().getBlockState(this.getBlockPos());
            this.getLevel().sendBlockUpdated(this.getBlockPos(), state, state, 3);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
    }
}
