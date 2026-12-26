package net.bentleybear.abracadabra.buildinggadgets.integration;

import appeng.api.config.Actionable;
import appeng.api.features.GridLinkables;
import appeng.api.features.IGridLinkableHandler;
import appeng.api.implementations.blockentities.IWirelessAccessPoint;
import appeng.api.networking.IGrid;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.storage.MEStorage;
import net.bentleybear.abracadabra.buildinggadgets.common.items.BaseGadget;
import net.bentleybear.abracadabra.buildinggadgets.setup.Registration;
import net.bentleybear.abracadabra.buildinggadgets.util.BuildingUtils;
import net.bentleybear.abracadabra.buildinggadgets.util.GadgetNBT;
import java.util.Iterator;
import java.util.List;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.FluidStack;

public class AE2Methods {
    public static final IGridLinkableHandler LINKABLE_HANDLER = new AE2Methods.LinkableHandler();

    public static void registerItems() {
        GridLinkables.register(Registration.Building_Gadget.get(), LINKABLE_HANDLER);
        GridLinkables.register(Registration.Exchanging_Gadget.get(), LINKABLE_HANDLER);
        GridLinkables.register(Registration.CopyPaste_Gadget.get(), LINKABLE_HANDLER);
    }

    public static void checkAE2ForItems(GlobalPos boundInventory, Player player, List<ItemStack> testArray, boolean simulate) {
        Level level = BuildingUtils.getLevel(player.level().getServer(), boundInventory);
        if (level != null) {
            BlockEntity blockEntity = level.getBlockEntity(boundInventory.pos());
            if (blockEntity != null) {
                if (blockEntity instanceof IWirelessAccessPoint accessPoint) {
                    IGrid grid = accessPoint.getGrid();
                    if (grid == null) {
                        return;
                    }

                    MEStorage networkInv = grid.getStorageService().getInventory();
                    Iterator<ItemStack> iterator = testArray.iterator();

                    while (iterator.hasNext()) {
                        ItemStack itemStack = iterator.next();
                        AEItemKey itemKey = AEItemKey.of(itemStack);
                        long amountExtracted = networkInv.extract(itemKey, itemStack.getCount(), Actionable.SIMULATE, IActionSource.ofPlayer(player));
                        if (amountExtracted == itemStack.getCount()) {
                            if (!simulate) {
                                networkInv.extract(itemKey, itemStack.getCount(), Actionable.MODULATE, IActionSource.ofPlayer(player));
                            }

                            iterator.remove();
                        }
                    }
                }
            }
        }
    }

    public static void checkAE2ForFluids(GlobalPos boundInventory, Player player, FluidStack fluidStack, boolean simulate) {
        Level level = BuildingUtils.getLevel(player.level().getServer(), boundInventory);
        if (level != null) {
            BlockEntity blockEntity = level.getBlockEntity(boundInventory.pos());
            if (blockEntity != null) {
                if (blockEntity instanceof IWirelessAccessPoint accessPoint) {
                    IGrid grid = accessPoint.getGrid();
                    if (grid == null) {
                        return;
                    }

                    MEStorage networkInv = grid.getStorageService().getInventory();
                    AEFluidKey fluidKey = AEFluidKey.of(fluidStack);
                    long amountExtracted = networkInv.extract(fluidKey, fluidStack.getAmount(), Actionable.SIMULATE, IActionSource.ofPlayer(player));
                    if (amountExtracted == fluidStack.getAmount()) {
                        if (!simulate) {
                            networkInv.extract(fluidKey, fluidStack.getAmount(), Actionable.MODULATE, IActionSource.ofPlayer(player));
                        }

                        fluidStack.shrink(fluidStack.getAmount());
                    }
                }
            }
        }
    }

    public static void insertIntoAE2(Player player, GlobalPos boundInventory, ItemStack tempReturnedItem) {
        Level level = BuildingUtils.getLevel(player.level().getServer(), boundInventory);
        if (level != null) {
            BlockEntity blockEntity = level.getBlockEntity(boundInventory.pos());
            if (blockEntity != null) {
                if (blockEntity instanceof IWirelessAccessPoint accessPoint) {
                    IGrid grid = accessPoint.getGrid();
                    if (grid == null) {
                        return;
                    }

                    MEStorage networkInv = grid.getStorageService().getInventory();
                    AEItemKey itemKey = AEItemKey.of(tempReturnedItem);
                    long amountInserted = networkInv.insert(itemKey, tempReturnedItem.getCount(), Actionable.MODULATE, IActionSource.ofPlayer(player));
                    tempReturnedItem.shrink((int)amountInserted);
                }
            }
        }
    }

    public static void insertFluidIntoAE2(Player player, GlobalPos boundInventory, FluidStack returnedFluid) {
        Level level = BuildingUtils.getLevel(player.level().getServer(), boundInventory);
        if (level != null) {
            BlockEntity blockEntity = level.getBlockEntity(boundInventory.pos());
            if (blockEntity != null) {
                if (blockEntity instanceof IWirelessAccessPoint accessPoint) {
                    IGrid grid = accessPoint.getGrid();
                    if (grid == null) {
                        return;
                    }

                    MEStorage networkInv = grid.getStorageService().getInventory();
                    AEFluidKey fluidKey = AEFluidKey.of(returnedFluid);
                    long amountInserted = networkInv.insert(fluidKey, returnedFluid.getAmount(), Actionable.SIMULATE, IActionSource.ofPlayer(player));
                    if (amountInserted == returnedFluid.getAmount()) {
                        networkInv.insert(fluidKey, returnedFluid.getAmount(), Actionable.MODULATE, IActionSource.ofPlayer(player));
                        returnedFluid.shrink(returnedFluid.getAmount());
                    }
                }
            }
        }
    }

    public static class LinkableHandler implements IGridLinkableHandler {
        public boolean canLink(ItemStack stack) {
            return stack.getItem() instanceof BaseGadget;
        }

        public void link(ItemStack itemStack, GlobalPos pos) {
            GadgetNBT.setBoundPos(itemStack, pos);
        }

        public void unlink(ItemStack itemStack) {
            GadgetNBT.clearBoundPos(itemStack);
        }
    }
}
