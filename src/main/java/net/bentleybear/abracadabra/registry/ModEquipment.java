package net.bentleybear.abracadabra.registry;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.item.AlloyTridentItem;
import net.bentleybear.abracadabra.item.GemGearItem;
import net.bentleybear.abracadabra.item.ModBowItem;
import net.bentleybear.abracadabra.item.ModBrushItem;
import net.bentleybear.abracadabra.item.ModCrossbowItem;
import net.bentleybear.abracadabra.item.ModiumArmorItem;
import net.bentleybear.abracadabra.item.PaxelItem;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.component.UseEffects;
import net.minecraft.world.item.component.Weapon;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.level.block.Block;

import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Allthemodium, Vibranium and Unobtainium tools and armor, and those of the gems.
 *
 * Every piece that isn't from a gem is unbreakable, fire resistant and epic. The tiers upgrade in
 * the smithing table: netherite -> allthemodium -> vibranium -> unobtainium.
 */
public final class ModEquipment {

    private ModEquipment() {
    }

    private static final int DURABILITY = 32767;

    /** Every registered piece, in registration order (used by the creative tab). */
    public static final Map<String, DeferredItem<Item>> EQUIPMENT = new LinkedHashMap<>();

    private record Tier(
            String metal,
            ToolMaterial tool,
            ArmorMaterial armor,
            float swordDamage, float swordSpeed,
            float pickaxeDamage, float pickaxeSpeed,
            float axeDamage, float axeSpeed,
            float shovelDamage, float shovelSpeed,
            float hoeDamage, float hoeSpeed
    ) {
    }

    // --------------------------------------------------
    // MATERIALS
    // --------------------------------------------------

    private static TagKey<Block> incorrectBlocksFor(String metal) {
        return TagKey.create(Registries.BLOCK,
                Identifier.fromNamespaceAndPath(Abracadabra.MODID, "incorrect_for_" + metal + "_tool"));
    }

    private static TagKey<Item> ingotTag(String metal) {
        return TagKey.create(Registries.ITEM,
                Identifier.fromNamespaceAndPath("c", "ingots/" + metal));
    }

    private static ToolMaterial toolMaterial(String metal, float speed, float damageBonus, int enchantability) {
        return new ToolMaterial(
                incorrectBlocksFor(metal), DURABILITY, speed, damageBonus, enchantability, ingotTag(metal));
    }

    private static ArmorMaterial armorMaterial(
            String metal,
            int helmet, int chestplate, int leggings, int boots, int body,
            int enchantability, float toughness, float knockbackResistance
    ) {
        Map<ArmorType, Integer> defense = new EnumMap<>(ArmorType.class);
        defense.put(ArmorType.HELMET, helmet);
        defense.put(ArmorType.CHESTPLATE, chestplate);
        defense.put(ArmorType.LEGGINGS, leggings);
        defense.put(ArmorType.BOOTS, boots);
        defense.put(ArmorType.BODY, body);

        return new ArmorMaterial(
                DURABILITY,
                defense,
                enchantability,
                SoundEvents.ARMOR_EQUIP_NETHERITE,
                toughness,
                knockbackResistance,
                ingotTag(metal),
                ResourceKey.create(EquipmentAssets.ROOT_ID,
                        Identifier.fromNamespaceAndPath(Abracadabra.MODID, metal))
        );
    }

    private static final Tier ALLTHEMODIUM = new Tier(
            "allthemodium",
            toolMaterial("allthemodium", 15.0F, 12.0F, 85),
            armorMaterial("allthemodium", 4, 9, 7, 4, 8, 85, 5.0F, 0.5F),
            5.0F, -1.5F, 2.0F, -1.0F, 9.0F, -3.2F, 2.0F, -1.0F, -3.0F, 0.0F
    );

    private static final Tier VIBRANIUM = new Tier(
            "vibranium",
            toolMaterial("vibranium", 20.0F, 25.0F, 100),
            armorMaterial("vibranium", 6, 11, 9, 6, 10, 100, 9.0F, 0.8F),
            10.0F, -0.5F, 4.0F, -0.8F, 12.0F, -3.0F, 4.0F, -0.8F, -2.0F, 0.0F
    );

    private static final Tier UNOBTAINIUM = new Tier(
            "unobtainium",
            toolMaterial("unobtainium", 25.0F, 35.0F, 125),
            armorMaterial("unobtainium", 8, 13, 11, 8, 12, 125, 15.0F, 1.0F),
            15.0F, 0.5F, 6.0F, -0.6F, 15.0F, -2.8F, 6.0F, -0.6F, -1.0F, 0.0F
    );

    // --------------------------------------------------
    // REGISTRATION
    // --------------------------------------------------

    private static Item.Properties unbreakable(Item.Properties properties) {
        return properties
                .component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
                .fireResistant()
                .rarity(Rarity.EPIC);
    }

    private static void add(String name, Function<Item.Properties, Item> factory) {
        EQUIPMENT.put(name, ModItems.ITEMS.registerItem(name, factory));
    }

    private static Tool maceTool(ToolMaterial material) {
        return new Tool(List.of(), material.speed(), 2, false);
    }

    private static ItemAttributeModifiers maceAttributes(ToolMaterial material) {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID,
                                material.attackDamageBonus(), AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED,
                        new AttributeModifier(Item.BASE_ATTACK_SPEED_ID,
                                material.speed(), AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build();
    }

    private static void registerTier(Tier tier) {
        String metal = tier.metal();
        ToolMaterial tool = tier.tool();

        add(metal + "_sword", properties ->
                new Item(unbreakable(properties.sword(tool, tier.swordDamage(), tier.swordSpeed()))));
        add(metal + "_pickaxe", properties ->
                new Item(unbreakable(properties.pickaxe(tool, tier.pickaxeDamage(), tier.pickaxeSpeed()))));
        add(metal + "_axe", properties ->
                new Item(unbreakable(properties.axe(tool, tier.axeDamage(), tier.axeSpeed()))));
        add(metal + "_shovel", properties ->
                new Item(unbreakable(properties.shovel(tool, tier.shovelDamage(), tier.shovelSpeed()))));
        add(metal + "_hoe", properties ->
                new Item(unbreakable(properties.hoe(tool, tier.hoeDamage(), tier.hoeSpeed()))));
        add(metal + "_mace", properties ->
                new MaceItem(unbreakable(properties
                        .durability(DURABILITY)
                        .component(DataComponents.TOOL, maceTool(tool))
                        .repairable(tool.repairItems())
                        .attributes(maceAttributes(tool))
                        .enchantable(tool.enchantmentValue())
                        .component(DataComponents.WEAPON, new Weapon(1)))));

        for (ArmorType type : List.of(
                ArmorType.HELMET, ArmorType.CHESTPLATE, ArmorType.LEGGINGS, ArmorType.BOOTS)) {
            String piece = switch (type) {
                case HELMET -> "helmet";
                case CHESTPLATE -> "chestplate";
                case LEGGINGS -> "leggings";
                default -> "boots";
            };
            add(metal + "_" + piece, properties ->
                    new ModiumArmorItem(properties.humanoidArmor(tier.armor(), type), type));
        }
    }

    // --------------------------------------------------
    // GEMS (as good as diamond, but they need power)
    // --------------------------------------------------

    public static final List<String> GEMS = List.of("ruby", "sapphire", "peridot");

    private static void registerGem(String gem) {
        TagKey<Item> gems = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "gems/" + gem));
        ToolMaterial diamond = ToolMaterial.DIAMOND;
        ToolMaterial tool = new ToolMaterial(diamond.incorrectBlocksForDrops(), diamond.durability(), diamond.speed(), diamond.attackDamageBonus(),
                diamond.enchantmentValue(), gems);
        ArmorMaterial best = ArmorMaterials.DIAMOND;
        ArmorMaterial armor = new ArmorMaterial(best.durability(), best.defense(), best.enchantmentValue(), best.equipSound(), best.toughness(),
                best.knockbackResistance(), gems,
                ResourceKey.create(EquipmentAssets.ROOT_ID, Identifier.fromNamespaceAndPath(Abracadabra.MODID, gem)));

        add(gem + "_sword", properties -> new GemGearItem(properties.sword(tool, 3.0F, -2.4F)));
        add(gem + "_pickaxe", properties -> new GemGearItem(properties.pickaxe(tool, 1.0F, -2.8F)));
        add(gem + "_axe", properties -> new GemGearItem(properties.axe(tool, 5.0F, -3.0F)));
        add(gem + "_shovel", properties -> new GemGearItem(properties.shovel(tool, 1.5F, -3.0F)));
        add(gem + "_hoe", properties -> new GemGearItem(properties.hoe(tool, -3.0F, 0.0F)));
        add(gem + "_helmet", properties -> new GemGearItem(properties.humanoidArmor(armor, ArmorType.HELMET)));
        add(gem + "_chestplate", properties -> new GemGearItem(properties.humanoidArmor(armor, ArmorType.CHESTPLATE)));
        add(gem + "_leggings", properties -> new GemGearItem(properties.humanoidArmor(armor, ArmorType.LEGGINGS)));
        add(gem + "_boots", properties -> new GemGearItem(properties.humanoidArmor(armor, ArmorType.BOOTS)));
    }

    // --------------------------------------------------
    // ALLOY TOOLS (no armor, no hoe: the paxel covers it)
    // --------------------------------------------------

    private static final ToolMaterial ALLOY = new ToolMaterial(
            incorrectBlocksFor("alloy"), DURABILITY, 35.0F, 65.0F, 200,
            TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "ingots/modium_alloy")));

    private static final TagKey<Block> MINEABLE_WITH_PAXEL = TagKey.create(Registries.BLOCK,
            Identifier.fromNamespaceAndPath("c", "mineable/paxel"));

    private static void registerAlloyTools() {
        add("alloy_sword", properties ->
                new Item(unbreakable(properties.sword(ALLOY, 20.0F, 1.5F))));
        add("alloy_pickaxe", properties ->
                new Item(unbreakable(properties.pickaxe(ALLOY, 8.0F, -0.4F))));
        add("alloy_axe", properties ->
                new Item(unbreakable(properties.axe(ALLOY, 18.0F, -2.6F))));
        add("alloy_shovel", properties ->
                new Item(unbreakable(properties.shovel(ALLOY, 8.0F, -0.4F))));
        add("alloy_paxel", properties ->
                new PaxelItem(unbreakable(properties.tool(ALLOY, MINEABLE_WITH_PAXEL, 12.0F, -0.6F, 2.0F))));
        add("alloy_mace", properties ->
                new MaceItem(unbreakable(properties
                        .durability(DURABILITY)
                        .component(DataComponents.TOOL, maceTool(ALLOY))
                        .repairable(ALLOY.repairItems())
                        .attributes(maceAttributes(ALLOY))
                        .enchantable(ALLOY.enchantmentValue())
                        .component(DataComponents.WEAPON, new Weapon(1)))));
    }

    // --------------------------------------------------
    // BRUSHES AND RANGED GEAR
    // --------------------------------------------------

    /** Extra strokes per brush stroke: vanilla needs 10, so 4, 2 and 1 strokes. */
    private static void addBrush(String metal, int bonus) {
        add(metal + "_brush", properties -> new ModBrushItem(unbreakable(properties.durability(DURABILITY)), bonus));
    }

    private static ItemAttributeModifiers tridentAttributes() {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, 16.0, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED,
                        new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -1.8, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build();
    }

    private static void registerRangedGear() {
        addBrush("allthemodium", 2);
        addBrush("vibranium", 5);
        addBrush("unobtainium", 10);
        add("allthemodium_bow", properties ->
                new ModBowItem(unbreakable(properties.durability(DURABILITY).enchantable(10))));
        add("vibranium_shield", properties ->
                new ShieldItem(unbreakable(properties
                        .durability(DURABILITY)
                        .equippableUnswappable(EquipmentSlot.OFFHAND)
                        // Walk at 80% speed while blocking (vanilla 20%).
                        .component(DataComponents.USE_EFFECTS, new UseEffects(false, false, 0.8F))
                        // Raises in 0.15s (vanilla 0.25s); an axe disables it for half as long.
                        .delayedComponent(DataComponents.BLOCKS_ATTACKS, context -> new BlocksAttacks(0.15F, 0.5F,
                                List.of(new BlocksAttacks.DamageReduction(90.0F, Optional.empty(), 0.0F, 1.0F)),
                                new BlocksAttacks.ItemDamageFunction(3.0F, 1.0F, 1.0F),
                                Optional.of(context.getOrThrow(DamageTypeTags.BYPASSES_SHIELD)),
                                Optional.of(SoundEvents.SHIELD_BLOCK),
                                Optional.of(SoundEvents.SHIELD_BREAK)))
                        .component(DataComponents.BREAK_SOUND, SoundEvents.SHIELD_BREAK))));
        add("unobtainium_crossbow", properties ->
                new ModCrossbowItem(unbreakable(properties
                        .durability(DURABILITY)
                        .component(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY)
                        .enchantable(15))));
        add("alloy_trident", properties ->
                new AlloyTridentItem(unbreakable(properties
                        .durability(DURABILITY)
                        .attributes(tridentAttributes())
                        .component(DataComponents.TOOL, TridentItem.createToolProperties())
                        .enchantable(1)
                        .component(DataComponents.WEAPON, new Weapon(1)))));
    }

    /** Called once from the Abracadabra constructor, before the item register is attached. */
    public static void register() {
        registerTier(ALLTHEMODIUM);
        registerTier(VIBRANIUM);
        registerTier(UNOBTAINIUM);
        registerAlloyTools();
        registerRangedGear();
        GEMS.forEach(ModEquipment::registerGem);
    }
}
