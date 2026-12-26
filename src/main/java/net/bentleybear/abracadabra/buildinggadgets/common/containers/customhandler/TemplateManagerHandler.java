package net.bentleybear.abracadabra.buildinggadgets.common.containers.customhandler;

import net.bentleybear.abracadabra.buildinggadgets.common.blockentities.TemplateManagerBE;
import net.bentleybear.abracadabra.buildinggadgets.common.items.GadgetCopyPaste;
import net.bentleybear.abracadabra.buildinggadgets.common.items.GadgetCutPaste;
import net.bentleybear.abracadabra.buildinggadgets.setup.Registration;
import com.mojang.serialization.Codec;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;

public class TemplateManagerHandler extends ItemStacksResourceHandler {
    public static final String STACKS_KEY = "stacks";
    public static final Codec<NonNullList<ItemStack>> STACKS_CODEC = ItemStack.OPTIONAL_CODEC
        .listOf()
        .xmap(list -> NonNullList.of(ItemStack.EMPTY, list.toArray(ItemStack[]::new)), list -> (List<ItemStack>)list);
    private final TemplateManagerBE blockEntity;

    public TemplateManagerHandler(int size) {
        super(size);
        this.blockEntity = null;
    }

    public TemplateManagerHandler(int size, TemplateManagerBE blockEntity) {
        super(size);
        this.blockEntity = blockEntity;
    }

    public boolean isValid(int index, ItemResource resource) {
        if (resource.isEmpty()) {
            return false;
        } else {
            Item item = resource.getItem();
            if (index == 0) {
                return item instanceof GadgetCopyPaste || item instanceof GadgetCutPaste;
            } else {
                return index != 1 ? false : item == Items.PAPER || item == Registration.Template.get() || item == Registration.Redprint.get();
            }
        }
    }

    @Override
    protected int getCapacity(int index, ItemResource resource) {
        return 1;
    }

    protected void onContentsChanged(int index, ItemStack previousContents) {
        if (this.blockEntity != null) {
            this.blockEntity.setChanged();
        }
    }

    public void writeToOutput(ValueOutput output) {
        output.store("stacks", STACKS_CODEC, this.copyToList());
    }

    public void readFromInput(ValueInput input) {
        input.read("stacks", STACKS_CODEC).ifPresent(x$0 -> this.setStacks((NonNullList<ItemStack>)x$0));
    }
}
