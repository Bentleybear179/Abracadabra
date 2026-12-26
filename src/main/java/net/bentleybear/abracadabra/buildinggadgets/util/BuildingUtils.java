package net.bentleybear.abracadabra.buildinggadgets.util;

import net.bentleybear.abracadabra.buildinggadgets.common.events.ServerBuildList;
import net.bentleybear.abracadabra.buildinggadgets.common.events.ServerTickHandler;
import net.bentleybear.abracadabra.buildinggadgets.common.items.BaseGadget;
import net.bentleybear.abracadabra.buildinggadgets.common.items.GadgetBuilding;
import net.bentleybear.abracadabra.buildinggadgets.common.worlddata.GadgetData;
import net.bentleybear.abracadabra.buildinggadgets.integration.AE2Integration;
import net.bentleybear.abracadabra.buildinggadgets.integration.AE2Methods;
import net.bentleybear.abracadabra.buildinggadgets.util.datatypes.StatePos;
import net.bentleybear.abracadabra.buildinggadgets.util.datatypes.TagPos;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.capabilities.Capabilities.Energy;
import net.neoforged.neoforge.capabilities.Capabilities.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities.Item;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public class BuildingUtils {
    public static Level getLevel(MinecraftServer server, GlobalPos globalPos) {
        return server == null ? null : server.getLevel(globalPos.dimension());
    }

    public static ResourceHandler<ItemResource> getHandlerFromBound(Player player, GlobalPos boundInventory, Direction direction) {
        Level level = getLevel(player.level().getServer(), boundInventory);
        if (level == null) {
            return null;
        }

        BlockEntity blockEntity = level.getBlockEntity(boundInventory.pos());
        return blockEntity == null ? null : level.getCapability(Item.BLOCK, boundInventory.pos(), direction);
    }

    public static boolean drainFluidFromHandler(ResourceHandler<FluidResource> handler, FluidStack fluidStack, boolean simulate) {
        if (fluidStack.isEmpty()) {
            return false;
        }

        FluidResource resource = FluidResource.of(fluidStack);
        int needed = fluidStack.getAmount();

        try (Transaction tx = Transaction.openRoot()) {
            int extracted = handler.extract(resource, needed, tx);
            if (extracted == needed) {
                if (!simulate) {
                    tx.commit();
                }

                fluidStack.shrink(extracted);
                return true;
            }
        }

        return false;
    }

    public static boolean insertFluidIntoHandler(ResourceHandler<FluidResource> handler, FluidStack fluidStack, boolean simulate) {
        if (fluidStack.isEmpty()) {
            return false;
        }

        FluidResource resource = FluidResource.of(fluidStack);
        int amount = fluidStack.getAmount();

        try (Transaction tx = Transaction.openRoot()) {
            int inserted = ResourceHandlerUtil.insertStacking(handler, resource, amount, tx);
            if (inserted == amount) {
                if (!simulate) {
                    tx.commit();
                }

                fluidStack.shrink(inserted);
                return true;
            }
        }

        return false;
    }

    public static void checkItemForFluids(ItemAccess itemAccess, FluidStack fluidStack, boolean simulate) {
        if (!fluidStack.isEmpty()) {
            ResourceHandler<ItemResource> itemHandlerCap = itemAccess.getCapability(Item.ITEM);
            if (itemHandlerCap != null) {
                checkItemHandlerForFluids(itemHandlerCap, fluidStack, simulate);
                if (fluidStack.isEmpty()) {
                    return;
                }
            }

            ResourceHandler<FluidResource> fluidHandlerCap = itemAccess.getCapability(Fluid.ITEM);
            if (fluidHandlerCap != null) {
                drainFluidFromHandler(fluidHandlerCap, fluidStack, simulate);
            }
        }
    }

    public static void insertFluidIntoItem(ItemAccess itemAccess, FluidStack fluidStack, boolean simulate) {
        if (!fluidStack.isEmpty()) {
            ResourceHandler<ItemResource> itemHandlerCap = itemAccess.getCapability(Item.ITEM);
            if (itemHandlerCap != null) {
                insertFluidIntoItemHandler(itemHandlerCap, fluidStack, simulate);
                if (fluidStack.isEmpty()) {
                    return;
                }
            }

            ResourceHandler<FluidResource> fluidHandlerCap = itemAccess.getCapability(Fluid.ITEM);
            if (fluidHandlerCap != null) {
                insertFluidIntoHandler(fluidHandlerCap, fluidStack, simulate);
            }
        }
    }

    public static void checkItemHandlerForFluids(ResourceHandler<ItemResource> handler, FluidStack fluidStack, boolean simulate) {
        int size = handler.size();

        for (int j = 0; j < size; j++) {
            if (!handler.getResource(j).isEmpty()) {
                ItemAccess slotAccess = ItemAccess.forHandlerIndex(handler, j);
                checkItemForFluids(slotAccess, fluidStack, simulate);
                if (fluidStack.isEmpty()) {
                    return;
                }
            }
        }
    }

    public static void insertFluidIntoItemHandler(ResourceHandler<ItemResource> handler, FluidStack fluidStack, boolean simulate) {
        int size = handler.size();

        for (int j = 0; j < size; j++) {
            if (!handler.getResource(j).isEmpty()) {
                ItemAccess slotAccess = ItemAccess.forHandlerIndex(handler, j);
                insertFluidIntoItem(slotAccess, fluidStack, simulate);
                if (fluidStack.isEmpty()) {
                    return;
                }
            }
        }
    }

    public static void checkInventoryForFluids(Player player, Inventory inventory, FluidStack fluidStack, boolean simulate) {
        for (int j = 0; j < inventory.getContainerSize(); j++) {
            ItemStack itemInSlot = inventory.getItem(j);
            if (!itemInSlot.isEmpty()) {
                ResourceHandler<ItemResource> nestedHandler = itemInSlot.getCapability(Item.ITEM, ItemAccess.forStack(itemInSlot));
                if (nestedHandler != null) {
                    checkItemHandlerForFluids(nestedHandler, fluidStack, simulate);
                    if (fluidStack.isEmpty()) {
                        return;
                    }
                }

                ResourceHandler<FluidResource> fluidHandlerCap = itemInSlot.getCapability(Fluid.ITEM, ItemAccess.forStack(itemInSlot));
                if (fluidHandlerCap != null) {
                    drainFluidFromHandler(fluidHandlerCap, fluidStack, simulate);
                    if (fluidStack.isEmpty()) {
                        return;
                    }
                }
            }
        }
    }

    public static boolean removeFluidStacksFromInventory(Player player, FluidStack fluidStack, boolean simulate, GlobalPos boundInventory, Direction direction) {
        if (fluidStack.isEmpty()) {
            return false;
        }

        if (boundInventory != null) {
            if (AE2Integration.isLoaded()) {
                AE2Methods.checkAE2ForFluids(boundInventory, player, fluidStack, simulate);
                if (fluidStack.isEmpty()) {
                    return true;
                }
            }

            ResourceHandler<ItemResource> boundHandler = getHandlerFromBound(player, boundInventory, direction);
            if (boundHandler != null) {
                checkItemHandlerForFluids(boundHandler, fluidStack, simulate);
            }
        }

        if (fluidStack.isEmpty()) {
            return true;
        }


        if (fluidStack.isEmpty()) {
            return true;
        }

        checkInventoryForFluids(player, player.getInventory(), fluidStack, simulate);
        return fluidStack.isEmpty();
    }

    public static void checkHandlerForItems(ResourceHandler<ItemResource> handler, List<ItemStack> testArray, boolean simulate) {
        int size = handler.size();

        for (int j = 0; j < size; j++) {
            ItemResource slotResource = handler.getResource(j);
            if (!slotResource.isEmpty()) {
                ItemStack itemInSlot = slotResource.toStack(handler.getAmountAsInt(j));
                ResourceHandler<ItemResource> nestedHandler = ItemAccess.forHandlerIndex(handler, j).getCapability(Item.ITEM);
                if (nestedHandler != null && nestedHandler != handler) {
                    checkHandlerForItems(nestedHandler, testArray, simulate);
                    if (testArray.isEmpty()) {
                        return;
                    }
                } else {
                    Optional<ItemStack> matchStack = testArray.stream()
                        .filter(e -> ItemStack.isSameItem(e, itemInSlot) && itemInSlot.getCount() >= e.getCount())
                        .findFirst();
                    if (matchStack.isPresent()) {
                        ItemStack matchingStack = matchStack.get();

                        try (Transaction tx = Transaction.openRoot()) {
                            int extracted = handler.extract(j, slotResource, matchingStack.getCount(), tx);
                            if (extracted == matchingStack.getCount()) {
                                if (!simulate) {
                                    tx.commit();
                                }

                                testArray.remove(matchingStack);
                            }
                        }
                    }

                    if (testArray.isEmpty()) {
                        return;
                    }
                }
            }
        }
    }

    public static void checkInventoryForItems(Player player, Inventory inventory, List<ItemStack> testArray, boolean simulate) {
        for (int j = 0; j < inventory.getContainerSize(); j++) {
            ItemStack itemInSlot = inventory.getItem(j);
            if (!itemInSlot.isEmpty()) {
                ResourceHandler<ItemResource> nestedHandler = itemInSlot.getCapability(Item.ITEM, ItemAccess.forStack(itemInSlot));
                if (nestedHandler != null) {
                    checkHandlerForItems(nestedHandler, testArray, simulate);
                    if (testArray.isEmpty()) {
                        return;
                    }
                } else {
                    Optional<ItemStack> matchStack = testArray.stream()
                        .filter(e -> ItemStack.isSameItem(e, itemInSlot) && itemInSlot.getCount() >= e.getCount())
                        .findFirst();
                    if (matchStack.isPresent()) {
                        ItemStack matchingStack = matchStack.get();
                        if (!simulate) {
                            itemInSlot.shrink(matchingStack.getCount());
                        }

                        testArray.remove(matchingStack);
                    }
                }

                if (testArray.isEmpty()) {
                    return;
                }
            }
        }
    }

    public static boolean removeStacksFromInventory(Player player, List<ItemStack> itemStacks, boolean simulate, GlobalPos boundInventory, Direction direction) {
        if (!itemStacks.isEmpty() && !itemStacks.contains(Items.AIR.getDefaultInstance())) {
            ArrayList<ItemStack> testArray = new ArrayList<>(itemStacks);
            if (boundInventory != null) {
                if (AE2Integration.isLoaded()) {
                    AE2Methods.checkAE2ForItems(boundInventory, player, testArray, simulate);
                    if (testArray.isEmpty()) {
                        return true;
                    }
                }

                ResourceHandler<ItemResource> boundHandler = getHandlerFromBound(player, boundInventory, direction);
                if (boundHandler != null) {
                    checkHandlerForItems(boundHandler, testArray, simulate);
                }
            }

            if (testArray.isEmpty()) {
                return true;
            }


            if (testArray.isEmpty()) {
                return true;
            }

            checkInventoryForItems(player, player.getInventory(), testArray, simulate);
            return testArray.isEmpty();
        } else {
            return false;
        }
    }

    public static int countItemStacks(Player player, ItemStack itemStack) {
        if (!itemStack.isEmpty() && !itemStack.is(Items.AIR)) {
            Inventory playerInventory = player.getInventory();
            int[] counter = new int[]{0};

            for (int i = 0; i < playerInventory.getContainerSize(); i++) {
                ItemStack slotStack = playerInventory.getItem(i);
                if (!slotStack.isEmpty()) {
                    ResourceHandler<ItemResource> nestedHandler = slotStack.getCapability(Item.ITEM, ItemAccess.forStack(slotStack));
                    if (nestedHandler != null) {
                        int size = nestedHandler.size();

                        for (int j = 0; j < size; j++) {
                            ItemResource nestedResource = nestedHandler.getResource(j);
                            if (!nestedResource.isEmpty() && ItemStack.isSameItem(nestedResource.toStack(), itemStack)) {
                                counter[0] += nestedHandler.getAmountAsInt(j);
                            }
                        }
                    } else if (ItemStack.isSameItem(slotStack, itemStack)) {
                        counter[0] += slotStack.getCount();
                    }
                }
            }

            return counter[0];
        } else {
            return 0;
        }
    }

    public static void giveFluidToPlayer(Player player, FluidStack returnedFluid, GlobalPos boundInventory, Direction direction) {
        if (boundInventory != null) {
            if (AE2Integration.isLoaded()) {
                AE2Methods.insertFluidIntoAE2(player, boundInventory, returnedFluid);
                if (returnedFluid.isEmpty()) {
                    return;
                }
            }

            ResourceHandler<ItemResource> boundHandler = getHandlerFromBound(player, boundInventory, direction);
            if (boundHandler != null) {
                insertFluidIntoItemHandler(boundHandler, returnedFluid, false);
            }
        }

        if (!returnedFluid.isEmpty()) {

            if (!returnedFluid.isEmpty()) {
                Inventory playerInventory = player.getInventory();

                for (int i = 0; i < playerInventory.getContainerSize(); i++) {
                    ItemStack slotStack = playerInventory.getItem(i);
                    if (!slotStack.isEmpty()) {
                        ResourceHandler<ItemResource> nestedHandler = slotStack.getCapability(Item.ITEM, ItemAccess.forStack(slotStack));
                        if (nestedHandler != null) {
                            insertFluidIntoItemHandler(nestedHandler, returnedFluid, false);
                            if (returnedFluid.isEmpty()) {
                                return;
                            }
                        }

                        ResourceHandler<FluidResource> fluidHandlerCap = slotStack.getCapability(Fluid.ITEM, ItemAccess.forStack(slotStack));
                        if (fluidHandlerCap != null) {
                            insertFluidIntoHandler(fluidHandlerCap, returnedFluid, false);
                            if (returnedFluid.isEmpty()) {
                                return;
                            }
                        }
                    }
                }
            }
        }
    }

    public static void giveItemToPlayer(Player player, ItemStack returnedItem, GlobalPos boundInventory, Direction direction) {
        ItemStack tempReturnedItem = returnedItem.copy();
        if (boundInventory != null) {
            if (AE2Integration.isLoaded()) {
                AE2Methods.insertIntoAE2(player, boundInventory, tempReturnedItem);
                if (tempReturnedItem.isEmpty()) {
                    return;
                }
            }

            ResourceHandler<ItemResource> boundHandler = getHandlerFromBound(player, boundInventory, direction);
            if (boundHandler != null) {
                int inserted = ResourceHandlerUtil.insertStacking(boundHandler, ItemResource.of(tempReturnedItem), tempReturnedItem.getCount(), null);
                tempReturnedItem.shrink(inserted);
            }
        }

        if (!tempReturnedItem.isEmpty()) {
            ItemStack realReturnedItem = tempReturnedItem.copy();
            Inventory playerInventory = player.getInventory();

            for (int i = 0; i < playerInventory.getContainerSize(); i++) {
                ItemStack slotStack = playerInventory.getItem(i);
                if (!slotStack.isEmpty()) {
                    ResourceHandler<ItemResource> nestedHandler = slotStack.getCapability(Item.ITEM, ItemAccess.forStack(slotStack));
                    if (nestedHandler != null) {
                        int inserted = ResourceHandlerUtil.insertStacking(nestedHandler, ItemResource.of(realReturnedItem), realReturnedItem.getCount(), null);
                        realReturnedItem.shrink(inserted);
                        if (realReturnedItem.isEmpty()) {
                            return;
                        }
                    }
                }
            }

            if (!realReturnedItem.isEmpty()) {
                if (!player.addItem(realReturnedItem)) {
                    BlockPos dropPos = player.getOnPos();
                    ItemEntity itementity = new ItemEntity(player.level(), dropPos.getX(), dropPos.getY(), dropPos.getZ(), realReturnedItem);
                    itementity.setPickUpDelay(40);
                    player.level().addFreshEntity(itementity);
                }
            }
        }
    }

    public static int getEnergyStored(ItemStack gadget) {
        if (gadget.getItem() instanceof BaseGadget baseGadget) {
            EnergyHandler energy = gadget.getCapability(Energy.ITEM, null);
            return energy != null ? energy.getAmountAsInt() : 0;
        } else {
            return 0;
        }
    }

    public static int getEnergyCost(ItemStack gadget) {
        return gadget.getItem() instanceof BaseGadget baseGadget ? baseGadget.getEnergyCost() : -1;
    }

    public static boolean hasEnoughEnergy(ItemStack gadget) {
        int energyStored = getEnergyStored(gadget);
        int energyCost = getEnergyCost(gadget);
        return energyCost <= energyStored;
    }

    public static boolean hasEnoughEnergy(ItemStack gadget, int cost) {
        int energyStored = getEnergyStored(gadget);
        return cost <= energyStored;
    }

    public static void useEnergy(ItemStack gadget) {
        if (gadget.getItem() instanceof BaseGadget baseGadget) {
            EnergyHandler energy = gadget.getCapability(Energy.ITEM, null);
            if (energy == null) {
                return;
            }

            int cost = baseGadget.getEnergyCost();

            try (Transaction tx = Transaction.openRoot()) {
                energy.extract(cost, tx);
                tx.commit();
            }
        }
    }

    public static UUID build(Level level, Player player, ArrayList<StatePos> blockPosList, BlockPos lookingAt, ItemStack gadget, boolean needItems) {
        UUID buildUUID = UUID.randomUUID();
        FakeRenderingWorld fakeRenderingWorld = new FakeRenderingWorld(level, blockPosList, lookingAt);
        GlobalPos boundPos = GadgetNBT.getBoundPos(gadget);
        int dir = boundPos == null ? -1 : GadgetNBT.getToolValue(gadget, GadgetNBT.IntSettings.BIND_DIRECTION.getName());
        Direction direction = dir == -1 ? null : Direction.values()[dir];

        for (StatePos pos : blockPosList) {
            if (!pos.state.isAir()) {
                BlockPos blockPos = pos.pos;
                if (level.mayInteract(player, blockPos.offset(lookingAt))
                    && !EventHooks.onBlockPlace(player, BlockSnapshot.create(level.dimension(), level, blockPos.offset(lookingAt).below()), Direction.UP)
                    && level.getBlockState(blockPos.offset(lookingAt)).canBeReplaced()
                    && (!(gadget.getItem() instanceof GadgetBuilding) || !needItems || pos.state.canSurvive(level, blockPos.offset(lookingAt)))) {
                    if (pos.state.getFluidState().isEmpty()) {
                        if (!player.isCreative() && needItems) {
                            List<ItemStack> neededItems = GadgetUtils.getDropsForBlockState((ServerLevel)level, blockPos.offset(lookingAt), pos.state, player);
                            if (!removeStacksFromInventory(player, neededItems, true, boundPos, direction)) {
                                continue;
                            }
                        }
                    } else {
                        FluidState fluidState = pos.state.getFluidState();
                        if (!fluidState.isEmpty() && fluidState.isSource()) {
                            net.minecraft.world.level.material.Fluid fluid = fluidState.getType();
                            FluidStack fluidStack = new FluidStack(fluid, 1000);
                            if (!player.isCreative() && needItems && !removeFluidStacksFromInventory(player, fluidStack, true, boundPos, direction)) {
                                continue;
                            }
                        }
                    }

                    if (!player.isCreative() && !hasEnoughEnergy(gadget)) {
                        player.sendOverlayMessage(Component.translatable("building_gadgets.abracadabra.messages.outofpower"));
                        break;
                    }

                    if (!player.isCreative()) {
                        useEnergy(gadget);
                    }

                    ServerTickHandler.addToMap(
                        buildUUID,
                        new StatePos(fakeRenderingWorld.getBlockStateWithoutReal(pos.pos), pos.pos),
                        level,
                        GadgetNBT.getRenderTypeByte(gadget),
                        player,
                        needItems,
                        false,
                        gadget,
                        ServerBuildList.BuildType.BUILD,
                        true,
                        lookingAt
                    );
                }
            }
        }

        return buildUUID;
    }

    public static UUID exchange(
        Level level, Player player, ArrayList<StatePos> blockPosList, BlockPos lookingAt, ItemStack gadget, boolean needItems, boolean returnItems
    ) {
        UUID buildUUID = UUID.randomUUID();
        FakeRenderingWorld fakeRenderingWorld = new FakeRenderingWorld(level, blockPosList, lookingAt);
        GlobalPos boundPos = GadgetNBT.getBoundPos(gadget);
        int dir = boundPos == null ? -1 : GadgetNBT.getToolValue(gadget, GadgetNBT.IntSettings.BIND_DIRECTION.getName());
        Direction direction = dir == -1 ? null : Direction.values()[dir];

        for (StatePos pos : blockPosList) {
            BlockPos blockPos = pos.pos;
            if (level.mayInteract(player, blockPos.offset(lookingAt))) {
                BreakBlockEvent event = new BreakBlockEvent(level, blockPos.offset(lookingAt), level.getBlockState(blockPos.offset(lookingAt)), player);
                if (!NeoForge.EVENT_BUS.post(event).isCanceled()
                    && !EventHooks.onBlockPlace(player, BlockSnapshot.create(level.dimension(), level, blockPos.offset(lookingAt).below()), Direction.UP)
                    && !level.getBlockState(blockPos.offset(lookingAt)).equals(pos.state)
                    && GadgetUtils.isValidBlockState(level.getBlockState(blockPos.offset(lookingAt)), level, blockPos)
                    && (!(gadget.getItem() instanceof GadgetBuilding) || !needItems || pos.state.canSurvive(level, blockPos.offset(lookingAt)))) {
                    if (pos.state.getFluidState().isEmpty()) {
                        if (!player.isCreative() && needItems && !pos.state.isAir()) {
                            List<ItemStack> neededItems = GadgetUtils.getDropsForBlockState((ServerLevel)level, blockPos.offset(lookingAt), pos.state, player);
                            if (!removeStacksFromInventory(player, neededItems, true, boundPos, direction)) {
                                continue;
                            }
                        }
                    } else {
                        FluidState fluidState = pos.state.getFluidState();
                        if (!fluidState.isEmpty() && fluidState.isSource()) {
                            net.minecraft.world.level.material.Fluid fluid = fluidState.getType();
                            FluidStack fluidStack = new FluidStack(fluid, 1000);
                            if (!player.isCreative() && needItems && !removeFluidStacksFromInventory(player, fluidStack, true, boundPos, direction)) {
                                continue;
                            }
                        }
                    }

                    if (!player.isCreative() && !hasEnoughEnergy(gadget)) {
                        player.sendOverlayMessage(Component.translatable("building_gadgets.abracadabra.messages.outofpower"));
                        break;
                    }

                    if (!player.isCreative()) {
                        useEnergy(gadget);
                    }

                    ServerTickHandler.addToMap(
                        buildUUID,
                        new StatePos(fakeRenderingWorld.getBlockStateWithoutReal(pos.pos), pos.pos),
                        level,
                        GadgetNBT.getRenderTypeByte(gadget),
                        player,
                        needItems,
                        returnItems,
                        gadget,
                        ServerBuildList.BuildType.EXCHANGE,
                        true,
                        lookingAt
                    );
                }
            }
        }

        return buildUUID;
    }

    public static ArrayList<StatePos> buildWithTileData(
        Level level, Player player, ArrayList<StatePos> blockPosList, BlockPos lookingAt, ArrayList<TagPos> teData, ItemStack gadget
    ) {
        ArrayList<StatePos> actuallyBuiltList = new ArrayList<>();
        if (teData == null) {
            return actuallyBuiltList;
        }

        boolean replace = GadgetNBT.getPasteReplace(gadget);
        UUID buildUUID;
        if (!replace) {
            buildUUID = build(level, player, blockPosList, lookingAt, gadget, false);
        } else {
            buildUUID = exchange(level, player, blockPosList, lookingAt, gadget, false, false);
        }

        ServerTickHandler.addTEData(buildUUID, teData);
        GadgetData bg2Data = GadgetData.get(Objects.requireNonNull(level.getServer()).overworld());
        if (!bg2Data.containsUndoList(GadgetNBT.getUUID(gadget))) {
            GadgetUtils.addToUndoList(level, gadget, new ArrayList<>(), GadgetNBT.getUUID(gadget));
        }

        return actuallyBuiltList;
    }

    public static UUID removeTickHandler(Level level, Player player, List<BlockPos> blockPosList, boolean giveItem, boolean dropContents, ItemStack gadget) {
        UUID buildUUID = UUID.randomUUID();

        for (BlockPos pos : blockPosList) {
            if (level.mayInteract(player, pos)) {
                if (!player.isCreative() && !hasEnoughEnergy(gadget)) {
                    player.sendOverlayMessage(Component.translatable("building_gadgets.abracadabra.messages.outofpower"));
                    break;
                }

                BlockState oldState = level.getBlockState(pos);
                if (!oldState.isAir() && GadgetUtils.isValidBlockState(oldState, level, pos)) {
                    if (!player.isCreative()) {
                        useEnergy(gadget);
                    }

                    ServerTickHandler.addToMap(
                        buildUUID,
                        new StatePos(Blocks.AIR.defaultBlockState(), pos),
                        level,
                        GadgetNBT.getRenderTypeByte(gadget),
                        player,
                        false,
                        giveItem,
                        gadget,
                        ServerBuildList.BuildType.DESTROY,
                        dropContents,
                        BlockPos.ZERO
                    );
                }
            }
        }

        return buildUUID;
    }
}
