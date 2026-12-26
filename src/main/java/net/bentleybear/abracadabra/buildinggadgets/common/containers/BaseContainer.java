package net.bentleybear.abracadabra.buildinggadgets.common.containers;

import javax.annotation.Nullable;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;

public abstract class BaseContainer extends AbstractContainerMenu {
    public BaseContainer(@Nullable MenuType<?> p_i50105_1_, int p_i50105_2_) {
        super(p_i50105_1_, p_i50105_2_);
    }

    protected void addPlayerSlots(Inventory playerInventory, int inX, int inY) {
        for (int row = 0; row < 9; row++) {
            int x = inX + row * 18;
            int y = inY + 86;
            this.addSlot(new Slot(playerInventory, row, x, y, Slot.Section.HOTBAR));
        }

        for (int row = 1; row < 4; row++) {
            for (int col = 0; col < 9; col++) {
                int x = inX + col * 18;
                int y = row * 18 + inY + 10;
                this.addSlot(new Slot(playerInventory, col + row * 9, x, y, Slot.Section.INVENTORY));
            }
        }
    }

    protected void addPlayerSlots(Inventory playerInventory) {
        this.addPlayerSlots(playerInventory, 8, 56);
    }
}
