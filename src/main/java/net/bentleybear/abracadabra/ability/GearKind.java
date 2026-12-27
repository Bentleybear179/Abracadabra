package net.bentleybear.abracadabra.ability;

import java.util.EnumSet;
import java.util.Set;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.registry.ModEquipment;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.equipment.Equippable;

/** The kinds of gear abilities fit on, and how good a piece of gear is. */
public enum GearKind {
    PICKAXE, AXE, SHOVEL, HOE, SWORD, HELMET, CHESTPLATE, LEGGINGS, BOOTS, BOW;

    /** Tools and swords, which are held and do little on right-click. */
    public boolean isTool() {
        return ordinal() <= SWORD.ordinal();
    }

    /** A paxel counts as a pickaxe, axe and shovel, and a crossbow as a bow. */
    public static Set<GearKind> of(ItemStack stack) {
        Set<GearKind> kinds = EnumSet.noneOf(GearKind.class);
        if (stack.is(ItemTags.PICKAXES)) kinds.add(PICKAXE);
        if (stack.is(ItemTags.AXES)) kinds.add(AXE);
        if (stack.is(ItemTags.SHOVELS)) kinds.add(SHOVEL);
        if (stack.is(ItemTags.HOES)) kinds.add(HOE);
        if (stack.is(ItemTags.SWORDS)) kinds.add(SWORD);
        if (stack.getItem() instanceof ProjectileWeaponItem) kinds.add(BOW);
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        if (equippable != null) {
            EquipmentSlot slot = equippable.slot();
            if (slot == EquipmentSlot.HEAD) kinds.add(HELMET);
            if (slot == EquipmentSlot.CHEST) kinds.add(CHESTPLATE);
            if (slot == EquipmentSlot.LEGS) kinds.add(LEGGINGS);
            if (slot == EquipmentSlot.FEET) kinds.add(BOOTS);
        }
        return kinds;
    }

    /**
     * 0 for gear that takes no upgrades, else 1 (ruby, sapphire and peridot), 2 (allthemodium), 3 (vibranium) or 4
     * (unobtainium and alloy). Just Dire Things' four tiers are 1 to 4, and unobtainium gear gets every ability.
     */
    public static int tier(ItemStack stack) {
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!id.getNamespace().equals(Abracadabra.MODID)) return 0;
        String path = id.getPath();
        if (ModEquipment.GEMS.stream().anyMatch(gem -> path.startsWith(gem + "_"))) return 1;
        if (path.startsWith("allthemodium_")) return 2;
        if (path.startsWith("vibranium_")) return 3;
        if (path.startsWith("unobtainium_") || path.startsWith("alloy_")) return 4;
        return 0;
    }
}
