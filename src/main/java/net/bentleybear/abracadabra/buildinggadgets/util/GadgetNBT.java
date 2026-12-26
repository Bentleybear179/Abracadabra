package net.bentleybear.abracadabra.buildinggadgets.util;

import net.bentleybear.abracadabra.buildinggadgets.api.gadgets.GadgetModes;
import net.bentleybear.abracadabra.buildinggadgets.api.gadgets.GadgetTarget;
import net.bentleybear.abracadabra.buildinggadgets.common.items.BaseGadget;
import net.bentleybear.abracadabra.buildinggadgets.common.items.GadgetBuilding;
import net.bentleybear.abracadabra.buildinggadgets.common.items.GadgetCopyPaste;
import net.bentleybear.abracadabra.buildinggadgets.common.items.GadgetCutPaste;
import net.bentleybear.abracadabra.buildinggadgets.common.items.GadgetExchanger;
import net.bentleybear.abracadabra.buildinggadgets.common.worlddata.GadgetData;
import net.bentleybear.abracadabra.buildinggadgets.setup.GadgetDataComponents;
import net.bentleybear.abracadabra.buildinggadgets.util.modes.BaseMode;
import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableSortedSet;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class GadgetNBT {
    public static final BlockPos nullPos = new BlockPos(-999, -999, -999);
    static final int undoListSize = 10;

    public static void setBoundPos(ItemStack gadget, GlobalPos globalPos) {
        gadget.set(GadgetDataComponents.BOUND_GLOBAL_POS, globalPos);
    }

    public static GlobalPos getBoundPos(ItemStack gadget) {
        return gadget.getOrDefault(GadgetDataComponents.BOUND_GLOBAL_POS, null);
    }

    public static void clearBoundPos(ItemStack gadget) {
        gadget.remove(GadgetDataComponents.BOUND_GLOBAL_POS);
    }

    public static void setAnchorPos(ItemStack gadget, BlockPos blockPos) {
        gadget.set(GadgetDataComponents.ANCHOR_POS, blockPos);
    }

    public static void setRenderType(ItemStack gadget, byte renderType) {
        gadget.set(GadgetDataComponents.RENDER_TYPE, renderType);
    }

    public static byte getRenderTypeByte(ItemStack stack) {
        return stack.getOrDefault(GadgetDataComponents.RENDER_TYPE, (byte)0).byteValue();
    }

    public static GadgetNBT.RenderTypes getRenderType(ItemStack stack) {
        return GadgetNBT.RenderTypes.getByOrdinal(getRenderTypeByte(stack));
    }

    public static BlockPos getAnchorPos(ItemStack gadget) {
        return gadget.getOrDefault(GadgetDataComponents.ANCHOR_POS, nullPos);
    }

    public static void clearAnchorPos(ItemStack gadget) {
        gadget.remove(GadgetDataComponents.ANCHOR_POS);
        gadget.remove(GadgetDataComponents.ANCHOR_LIST);
        gadget.remove(GadgetDataComponents.ANCHOR_SIDE);
    }

    public static List<BlockPos> getAnchorList(ItemStack gadget) {
        return gadget.getOrDefault(GadgetDataComponents.ANCHOR_LIST, new ArrayList<>());
    }

    public static void setAnchorList(ItemStack gadget, ArrayList<BlockPos> anchorList) {
        gadget.set(GadgetDataComponents.ANCHOR_LIST, anchorList);
    }

    public static void setAnchorSide(ItemStack stack, Direction side) {
        if (side == null) {
            stack.remove(GadgetDataComponents.ANCHOR_SIDE);
        } else {
            stack.set(GadgetDataComponents.ANCHOR_SIDE, side.ordinal());
        }
    }

    public static Direction getAnchorSide(ItemStack stack) {
        return !stack.has(GadgetDataComponents.ANCHOR_SIDE) ? null : Direction.values()[stack.get(GadgetDataComponents.ANCHOR_SIDE)];
    }

    public static void setCopyStartPos(ItemStack gadget, BlockPos blockPos) {
        gadget.set(GadgetDataComponents.COPY_START_POS, blockPos);
    }

    public static BlockPos getCopyStartPos(ItemStack gadget) {
        return gadget.getOrDefault(GadgetDataComponents.COPY_START_POS, nullPos);
    }

    public static void setRelativePaste(ItemStack gadget, BlockPos blockPos) {
        gadget.set(GadgetDataComponents.RELATIVE_PASTE, blockPos);
    }

    public static BlockPos getRelativePaste(ItemStack gadget) {
        return gadget.getOrDefault(GadgetDataComponents.RELATIVE_PASTE, BlockPos.ZERO);
    }

    public static void setCopyEndPos(ItemStack gadget, BlockPos blockPos) {
        gadget.set(GadgetDataComponents.COPY_END_POS, blockPos);
    }

    public static BlockPos getCopyEndPos(ItemStack gadget) {
        return gadget.getOrDefault(GadgetDataComponents.COPY_END_POS, nullPos);
    }

    public static UUID setUUID(ItemStack gadget) {
        UUID uuid = UUID.randomUUID();
        gadget.set(GadgetDataComponents.GADGET_UUID, uuid);
        return uuid;
    }

    public static UUID getUUID(ItemStack gadget) {
        return !gadget.has(GadgetDataComponents.GADGET_UUID) ? setUUID(gadget) : gadget.get(GadgetDataComponents.GADGET_UUID);
    }

    public static UUID setCopyUUID(ItemStack gadget) {
        UUID uuid = UUID.randomUUID();
        gadget.set(GadgetDataComponents.COPY_UUID, uuid);
        return uuid;
    }

    public static UUID setCopyUUID(ItemStack gadget, UUID uuid) {
        gadget.set(GadgetDataComponents.COPY_UUID, uuid);
        return uuid;
    }

    public static UUID getCopyUUID(ItemStack gadget) {
        return !gadget.has(GadgetDataComponents.COPY_UUID) ? setCopyUUID(gadget) : gadget.get(GadgetDataComponents.COPY_UUID);
    }

    public static boolean hasCopyUUID(ItemStack gadget) {
        return gadget.has(GadgetDataComponents.COPY_UUID);
    }

    public static void clearCopyUUID(ItemStack gadget) {
        gadget.remove(GadgetDataComponents.COPY_UUID);
    }

    public static void setGadgetBlockState(ItemStack gadget, BlockState blockState) {
        gadget.set(GadgetDataComponents.GADGET_BLOCKSTATE, blockState);
    }

    public static BlockState getGadgetBlockState(ItemStack gadget) {
        return gadget.getOrDefault(GadgetDataComponents.GADGET_BLOCKSTATE, Blocks.AIR.defaultBlockState());
    }

    public static boolean shouldRayTraceFluid(ItemStack stack) {
        return getSetting(stack, GadgetNBT.ToggleableSettings.RAYTRACE_FLUID.getName());
    }

    public static LinkedList<UUID> getUndoList(ItemStack gadget) {
        return new LinkedList<>(gadget.getOrDefault(GadgetDataComponents.UNDO_LIST, new ArrayList<>()));
    }

    public static void setUndoList(ItemStack gadget, LinkedList<UUID> undoList) {
        gadget.set(GadgetDataComponents.UNDO_LIST, undoList);
    }

    public static void addToUndoList(ItemStack gadget, UUID uuid, GadgetData bg2Data) {
        LinkedList<UUID> undoList = getUndoList(gadget);
        if (undoList.size() >= 10) {
            UUID removal = undoList.removeFirst();
            bg2Data.removeFromUndoList(removal);
        }

        undoList.add(uuid);
        setUndoList(gadget, undoList);
    }

    public static UUID peekUndoList(ItemStack gadget) {
        LinkedList<UUID> undoList = getUndoList(gadget);
        return undoList.isEmpty() ? null : undoList.getLast();
    }

    public static UUID popUndoList(ItemStack gadget) {
        LinkedList<UUID> undoList = getUndoList(gadget);
        if (undoList.isEmpty()) {
            return null;
        }

        UUID uuid = undoList.removeLast();
        setUndoList(gadget, undoList);
        return uuid;
    }

    public static boolean toggleSetting(ItemStack stack, String setting) {
        GadgetNBT.ToggleableSettings toggleableSetting = GadgetNBT.ToggleableSettings.byName(setting);
        stack.update((Supplier<? extends DataComponentType<Boolean>>)GadgetDataComponents.SETTING_TOGGLES.get(toggleableSetting), false, k -> !k);
        return stack.getOrDefault((Supplier<? extends DataComponentType<? extends Boolean>>)GadgetDataComponents.SETTING_TOGGLES.get(toggleableSetting), false);
    }

    public static boolean getSetting(ItemStack stack, String setting) {
        GadgetNBT.ToggleableSettings toggleableSetting = GadgetNBT.ToggleableSettings.byName(setting);
        return stack.getOrDefault((Supplier<? extends DataComponentType<? extends Boolean>>)GadgetDataComponents.SETTING_TOGGLES.get(toggleableSetting), false);
    }

    public static boolean getPasteReplace(ItemStack stack) {
        if (!stack.has(
            (Supplier<? extends DataComponentType<? extends Boolean>>)GadgetDataComponents.SETTING_TOGGLES.get(GadgetNBT.ToggleableSettings.PASTE_REPLACE)
        )) {
            return stack.getItem() instanceof GadgetCutPaste ? toggleSetting(stack, GadgetNBT.ToggleableSettings.PASTE_REPLACE.getName()) : false;
        } else {
            return getSetting(stack, GadgetNBT.ToggleableSettings.PASTE_REPLACE.getName());
        }
    }

    public static void setToolRange(ItemStack stack, int range) {
        stack.set(GadgetDataComponents.GADGET_RANGE, range);
    }

    public static int getToolRange(ItemStack stack) {
        return stack.getOrDefault(GadgetDataComponents.GADGET_RANGE, 1);
    }

    public static void setToolValue(ItemStack stack, int value, String valueName) {
        stack.set((Supplier<? extends DataComponentType<Integer>>)GadgetDataComponents.SETTING_VALUES.get(GadgetNBT.IntSettings.byName(valueName)), value);
    }

    public static int getToolValue(ItemStack stack, String valueName) {
        return stack.getOrDefault(
            (Supplier<? extends DataComponentType<? extends Integer>>)GadgetDataComponents.SETTING_VALUES.get(GadgetNBT.IntSettings.byName(valueName)), 0
        );
    }

    public static void setTemplateName(ItemStack stack, String name) {
        stack.set(GadgetDataComponents.TEMPLATE_NAME, name);
    }

    public static String getTemplateName(ItemStack stack) {
        return stack.getOrDefault(GadgetDataComponents.TEMPLATE_NAME, "");
    }

    public static boolean getFuzzy(ItemStack stack) {
        return getSetting(stack, GadgetNBT.ToggleableSettings.FUZZY.getName());
    }

    public static BaseMode getMode(ItemStack stack) {
        Preconditions.checkArgument(stack.getItem() instanceof BaseGadget, "You can not get a mode of a non-gadget item");
        String mode = stack.getOrDefault(GadgetDataComponents.GADGET_MODE, "");
        GadgetTarget gadgetTarget = ((BaseGadget)stack.getItem()).gadgetTarget();
        ImmutableSortedSet<BaseMode> modesForGadget = GadgetModes.INSTANCE.getModesForGadget(gadgetTarget);
        if (mode.isEmpty()) {
            if (stack.getItem() instanceof GadgetBuilding) {
                return modesForGadget.stream().filter(m -> m.getId().getPath().equals("build_to_me")).findFirst().orElse(modesForGadget.first());
            } else if (stack.getItem() instanceof GadgetExchanger) {
                return modesForGadget.stream().filter(m -> m.getId().getPath().equals("surface")).findFirst().orElse(modesForGadget.first());
            } else if (stack.getItem() instanceof GadgetCutPaste) {
                return modesForGadget.stream().filter(m -> m.getId().getPath().equals("cut")).findFirst().orElse(modesForGadget.first());
            } else {
                return stack.getItem() instanceof GadgetCopyPaste
                    ? modesForGadget.stream().filter(m -> m.getId().getPath().equals("copy")).findFirst().orElse(modesForGadget.first())
                    : modesForGadget.first();
            }
        } else {
            Identifier id = Identifier.parse(mode);
            return modesForGadget.stream().filter(m -> m.getId().equals(id)).findFirst().orElse(modesForGadget.first());
        }
    }

    public static void setMode(ItemStack gadget, BaseMode mode) {
        gadget.set(GadgetDataComponents.GADGET_MODE, mode.getId().toString());
    }

    public enum IntSettings {
        BIND_DIRECTION,
        LEFT,
        RIGHT,
        UP,
        DOWN,
        DEPTH;

        public static GadgetNBT.IntSettings byName(String name) {
            return valueOf(name.toUpperCase(Locale.ROOT));
        }

        public String getName() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }

    public enum RenderTypes {
        GROW("building_gadgets.abracadabra.grow"),
        FADE("building_gadgets.abracadabra.fade"),
        SQUISH("building_gadgets.abracadabra.squish"),
        GROWUP("building_gadgets.abracadabra.growup"),
        RISEUP("building_gadgets.abracadabra.riseup"),
        SNAP("building_gadgets.abracadabra.snap");

        private final String lang;

        RenderTypes(String lang) {
            this.lang = lang;
        }

        public GadgetNBT.RenderTypes next() {
            return values()[(this.ordinal() + 1) % values().length];
        }

        public byte getPosition() {
            return (byte)this.ordinal();
        }

        public String getLang() {
            return this.lang;
        }

        public static GadgetNBT.RenderTypes getByOrdinal(byte ordinal) {
            return values()[ordinal];
        }
    }

    public enum ToggleableSettings {
        AFFECT_TILES,
        RAYTRACE_FLUID,
        PLACE_ON_TOP,
        PASTE_REPLACE,
        BIND,
        FUZZY,
        CONNECTED_AREA;

        public static GadgetNBT.ToggleableSettings byName(String name) {
            return valueOf(name.toUpperCase(Locale.ROOT));
        }

        public String getName() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }
}
