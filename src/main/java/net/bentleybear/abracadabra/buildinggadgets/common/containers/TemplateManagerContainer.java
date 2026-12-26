package net.bentleybear.abracadabra.buildinggadgets.common.containers;

import net.bentleybear.abracadabra.buildinggadgets.common.blockentities.TemplateManagerBE;
import net.bentleybear.abracadabra.buildinggadgets.common.containers.customhandler.TemplateManagerHandler;
import net.bentleybear.abracadabra.buildinggadgets.setup.Registration;
import java.util.Objects;
import javax.annotation.Nonnull;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities.Item;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ResourceHandlerSlot;

public class TemplateManagerContainer extends BaseContainer {
    public static final String TEXTURE_LOC_SLOT_TOOL = "abracadabra:textures/gui/building_gadgets/slot_copy_paste_gadget.png";
    public static final String TEXTURE_LOC_SLOT_TEMPLATE = "abracadabra:gui/slot_template";
    public static final int SLOTS = 2;
    private TemplateManagerBE be;

    public TemplateManagerContainer(int windowId, Inventory playerInventory, FriendlyByteBuf extraData) {
        super(Registration.TemplateManager_Container.get(), windowId);
        BlockPos pos = extraData.readBlockPos();
        this.be = (TemplateManagerBE)playerInventory.player.level().getBlockEntity(pos);
        this.addOwnSlots();
        this.addPlayerSlots(playerInventory, -12, 70);
    }

    public TemplateManagerContainer(int windowId, Inventory playerInventory, TemplateManagerBE tileEntity) {
        super(Registration.TemplateManager_Container.get(), windowId);
        this.be = Objects.requireNonNull(tileEntity);
        this.addOwnSlots();
        this.addPlayerSlots(playerInventory, -12, 70);
    }

    @Override
    public boolean stillValid(Player playerIn) {
        return stillValid(ContainerLevelAccess.create(this.be.getLevel(), this.be.getBlockPos()), playerIn, Registration.TemplateManager.get());
    }

    private void addOwnSlots() {
        ResourceHandler<ItemResource> cap = this.be.getLevel().getCapability(Item.BLOCK, this.be.getBlockPos(), this.be.getBlockState(), this.be, null);
        if (cap instanceof TemplateManagerHandler handler) {
            int x = 132;
            this.addSlot(new TemplateManagerContainer.SlotTemplateManager(handler, 0, x, 18, "abracadabra:textures/gui/building_gadgets/slot_copy_paste_gadget.png"));
            this.addSlot(new TemplateManagerContainer.SlotTemplateManager(handler, 1, x, 63, "abracadabra:gui/slot_template"));
        }
    }

    @Nonnull
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack itemstack = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack currentStack = slot.getItem();
            itemstack = currentStack.copy();
            if (index < 2) {
                if (!this.moveItemStackTo(currentStack, 2, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(currentStack, 0, 2, false)) {
                return ItemStack.EMPTY;
            }

            if (currentStack.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }

        return itemstack;
    }

    public TemplateManagerBE getTe() {
        return this.be;
    }

    public static class SlotTemplateManager extends ResourceHandlerSlot {
        private final String backgroundLoc;

        public SlotTemplateManager(TemplateManagerHandler handler, int index, int xPosition, int yPosition, String backgroundLoc) {
            super(handler, handler::set, index, xPosition, yPosition, index == 0 ? Slot.Section.INPUT : Slot.Section.SECOND_INPUT);
            this.backgroundLoc = backgroundLoc;
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }
}
