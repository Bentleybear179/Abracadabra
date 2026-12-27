package net.bentleybear.abracadabra.ability;

import net.minecraft.world.entity.player.Player;
import java.util.function.BiConsumer;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.gadget.Gadgets;
import net.bentleybear.abracadabra.gadget.WandItem;
import net.bentleybear.abracadabra.item.GemGearItem;
import net.bentleybear.abracadabra.item.PotionCanisterItem;
import net.bentleybear.abracadabra.item.TimeCrystalItem;
import net.bentleybear.abracadabra.registry.ModBlocks;
import net.bentleybear.abracadabra.registry.ModItems;

import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Unit;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The tool upgrade system, from Just Dire Things. Craft an upgrade, then put the tool
 * and the upgrade in an Upgrade Station to install it; click an installed upgrade there to
 * take it back out. Sneak-right-click the
 * tool or armor piece to switch abilities on and off or bind them to keys.
 */
public final class ModAbilities {

    private ModAbilities() {
    }

    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Abracadabra.MODID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, Abracadabra.MODID);

    /** Tools and armor that can take upgrades. */
    public static final TagKey<Item> UPGRADEABLE = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(Abracadabra.MODID, "upgradeable"));

    /** Where upgrades are installed and taken back out. */
    public static final DeferredBlock<Block> UPGRADE_STATION = ModBlocks.BLOCKS.registerBlock("upgrade_station", UpgradeStationBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.5F).sound(BlockSoundSets.METAL));
    public static final DeferredItem<BlockItem> UPGRADE_STATION_ITEM = ModItems.ITEMS.registerSimpleBlockItem("upgrade_station", UPGRADE_STATION);
    public static final DeferredHolder<MenuType<?>, MenuType<UpgradeStationMenu>> UPGRADE_STATION_MENU =
            MENUS.register("upgrade_station", () -> new MenuType<>(UpgradeStationMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>, MenuType<net.bentleybear.abracadabra.block.PlantPotMenu>> PLANT_POT_MENU =
            MENUS.register("plant_pot", () -> new MenuType<>(net.bentleybear.abracadabra.block.PlantPotMenu::new, FeatureFlags.DEFAULT_FLAGS));

    /** The abilities installed on an item and their settings. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Abilities>> ABILITIES =
            COMPONENTS.registerComponentType("abilities",
                    builder -> builder.persistent(Abilities.CODEC).networkSynchronized(Abilities.STREAM_CODEC));

    /** The key bound to each ability in the tool settings screen: a GLFW key code, or {@link #mouseCode} for a mouse button. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Abilities>> ABILITY_KEYS =
            COMPONENTS.registerComponentType("ability_keys",
                    builder -> builder.persistent(Abilities.CODEC).networkSynchronized(Abilities.STREAM_CODEC));

    /** Switches of abilities, for each a combination of {@link #ANYWHERE} and {@link #HIDE_PREVIEW}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Abilities>> ABILITY_OPTIONS =
            COMPONENTS.registerComponentType("ability_options",
                    builder -> builder.persistent(Abilities.CODEC).networkSynchronized(Abilities.STREAM_CODEC));

    /** The ability's key works while the item is anywhere in the inventory. */
    public static final int ANYWHERE = 1;
    /** Don't show where Void Shift goes. */
    public static final int HIDE_PREVIEW = 2;

    /** The game's own numbers for these buttons (InputConstants, which a server doesn't have). */
    public static final int LEFT_CLICK = mouseCode(1);
    public static final int RIGHT_CLICK = mouseCode(3);

    /** How many upgrades of a stacking ability (Fortune) are installed, if more than one. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Abilities>> ABILITY_LEVELS =
            COMPONENTS.registerComponentType("ability_levels",
                    builder -> builder.persistent(Abilities.CODEC).networkSynchronized(Abilities.STREAM_CODEC));

    /** The game time at which each active ability can be used again. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Abilities>> ABILITY_COOLDOWNS =
            COMPONENTS.registerComponentType("ability_cooldowns",
                    builder -> builder.persistent(Abilities.CODEC).networkSynchronized(Abilities.STREAM_CODEC));

    /** The inventory a Drops Teleport tool sends its drops to. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GlobalPos>> DROP_TARGET =
            COMPONENTS.registerComponentType("drop_target",
                    builder -> builder.persistent(GlobalPos.CODEC).networkSynchronized(GlobalPos.STREAM_CODEC));

    /** Set on a bow by the Epic Arrow key: the next arrow it shoots is an epic one. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> EPIC_READY =
            COMPONENTS.registerComponentType("epic_ready",
                    builder -> builder.persistent(Unit.CODEC).networkSynchronized(Unit.STREAM_CODEC));

    /** How much potion a Potion Canister holds, in millibuckets. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> POTION_AMOUNT =
            COMPONENTS.registerComponentType("potion_amount",
                    builder -> builder.persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Holds potions for the Potion Arrow, Splash and Lingering upgrades. */
    public static final DeferredItem<PotionCanisterItem> POTION_CANISTER =
            ModItems.ITEMS.registerItem("potion_canister", PotionCanisterItem::new, properties -> properties.stacksTo(1));

    /** Crafts the time upgrades. Carrying one speeds you up or slows you down at random. */
    public static final DeferredItem<TimeCrystalItem> TIME_CRYSTAL =
            ModItems.ITEMS.registerItem("time_crystal", TimeCrystalItem::new);

    /** Crafted into every upgrade. */
    public static final DeferredItem<Item> BLANK = ModItems.ITEMS.registerSimpleItem("upgrade_blank");

    public static final Map<Ability, DeferredItem<Item>> UPGRADES = new EnumMap<>(Ability.class);

    static {
        for (Ability ability : Ability.values()) {
            if (!ability.isWandAbility()) UPGRADES.put(ability, ModItems.ITEMS.registerSimpleItem("upgrade_" + ability.id()));
        }
    }

    /** Opens the settings screen for the item in a hand. Set by the client; does nothing on a server. */
    public static Consumer<InteractionHand> openSettings = hand -> {
    };

    /** Shows what an ore or mob scanner found. Set by the client; does nothing on a server. */
    public static BiConsumer<Player, Ability> showScan = (player, ability) -> {
    };

    /** Called once from the Abracadabra constructor. */
    public static void register(IEventBus modEventBus) {
        COMPONENTS.register(modEventBus);
        MENUS.register(modEventBus);
    }

    /** The ability an upgrade item installs, or null. */
    public static Ability abilityOf(ItemStack upgrade) {
        for (var entry : UPGRADES.entrySet()) {
            if (upgrade.is(entry.getValue().get())) return entry.getKey();
        }
        return null;
    }

    public static Abilities get(ItemStack stack) {
        return stack.getOrDefault(ABILITIES.get(), Abilities.NONE);
    }

    /** The same, but none for gem gear without power, whose abilities don't work. */
    public static Abilities working(ItemStack stack) {
        return GemGearItem.isDead(stack) ? Abilities.NONE : get(stack);
    }

    /** Whether there is something to set up: anything installed but a battery. */
    public static boolean hasSettings(ItemStack stack) {
        return get(stack).settings().keySet().stream().anyMatch(ability -> ability != Ability.FE_POWER);
    }

    /** How many upgrades of an ability are installed: 0, 1, or more for Fortune and Efficiency. */
    public static int upgrades(ItemStack stack, Ability ability) {
        if (!get(stack).has(ability)) return 0;
        return Math.max(1, stack.getOrDefault(ABILITY_LEVELS.get(), Abilities.NONE).setting(ability));
    }

    /** The highest setting an ability can be switched to on this item. */
    public static int maxSetting(ItemStack stack, Ability ability) {
        if (stack.getItem() instanceof WandItem wand) return wand.strongest(ability);
        return ability.isLayered() ? upgrades(stack, ability) : ability.settings();
    }

    /** Ticks until an active ability on this item can be used again, 0 if ready. */
    public static int cooldownLeft(ItemStack stack, Ability ability, long gameTime) {
        int readyAt = stack.getOrDefault(ABILITY_COOLDOWNS.get(), Abilities.NONE).setting(ability);
        return (int) Math.max(0, readyAt - gameTime);
    }

    /** Starts an active ability's cooldown. */
    public static void startCooldown(ItemStack stack, Ability ability, long gameTime) {
        Abilities cooldowns = stack.getOrDefault(ABILITY_COOLDOWNS.get(), Abilities.NONE);
        stack.set(ABILITY_COOLDOWNS.get(), cooldowns.with(ability, (int) (gameTime + ability.cooldownSeconds() * 20L)));
    }

    /** The gear with one more of this upgrade installed, or empty if it can't take it. */
    public static ItemStack install(ItemStack gear, Ability ability) {
        if (!ability.fits(gear)) return ItemStack.EMPTY;
        // No going back to the basic version once the upgraded one is installed.
        for (Ability other : Ability.values()) {
            if (other.upgradeOf() == ability && get(gear).has(other)) return ItemStack.EMPTY;
        }
        int upgrades = upgrades(gear, ability) + 1;
        if (upgrades > ability.maxUpgrades(gear)) return ItemStack.EMPTY;
        ItemStack result = gear.copyWithCount(1);
        // A new upgrade switches the ability on at its new highest setting (Fortune IV, V, ...).
        result.set(ABILITIES.get(), get(gear).set(ability, ability.isLayered() ? upgrades : 1));
        if (upgrades > 1) {
            result.set(ABILITY_LEVELS.get(), gear.getOrDefault(ABILITY_LEVELS.get(), Abilities.NONE).with(ability, upgrades));
        }
        // An upgraded version replaces the basic one and takes over its key.
        Ability basic = ability.upgradeOf();
        if (basic != null && get(gear).has(basic)) {
            result.set(ABILITIES.get(), get(result).without(basic));
            Abilities keys = keys(gear);
            if (keys.has(basic)) result.set(ABILITY_KEYS.get(), keys.without(basic).with(ability, keys.setting(basic)));
        }
        return result;
    }

    /** The gear with one of this upgrade taken out (one Fortune or Efficiency level at a time), and everything that belonged to it. */
    public static ItemStack remove(ItemStack gear, Ability ability) {
        ItemStack result = gear.copy();
        int upgrades = upgrades(gear, ability);
        if (upgrades > 1) {
            int setting = get(gear).setting(ability);
            int max = upgrades - 1;
            result.set(ABILITIES.get(), get(gear).with(ability, Math.clamp(setting, -max, max)));
            Abilities levels = gear.getOrDefault(ABILITY_LEVELS.get(), Abilities.NONE);
            setOrClear(result, ABILITY_LEVELS.get(), max > 1 ? levels.with(ability, max) : levels.without(ability));
            return result;
        }
        setOrClear(result, ABILITIES.get(), get(gear).without(ability));
        setOrClear(result, ABILITY_KEYS.get(), keys(gear).without(ability));
        setOrClear(result, ABILITY_COOLDOWNS.get(), gear.getOrDefault(ABILITY_COOLDOWNS.get(), Abilities.NONE).without(ability));
        if (ability == Ability.ELYTRA) result.remove(DataComponents.GLIDER);
        if (ability == Ability.DROP_TELEPORT) result.remove(DROP_TARGET.get());
        if (ability == Ability.EPIC_ARROW) result.remove(EPIC_READY.get());
        if (ability == Ability.FE_POWER) result.remove(Gadgets.WAND_POWER.get());
        return result;
    }

    /** Stores the map, or removes the component when it is empty so the item is clean again. */
    private static void setOrClear(ItemStack stack, DataComponentType<Abilities> type, Abilities value) {
        if (value.settings().isEmpty()) {
            stack.remove(type);
        } else {
            stack.set(type, value);
        }
    }

    /** Mouse buttons are stored as -2, -3, ... so they can't clash with key codes (-1 means unbound). */
    public static int mouseCode(int button) {
        return -2 - button;
    }

    public static boolean hasOption(ItemStack stack, Ability ability, int option) {
        return (stack.getOrDefault(ABILITY_OPTIONS.get(), Abilities.NONE).setting(ability) & option) != 0;
    }

    /** The key code bound to each ability on this item. */
    public static Abilities keys(ItemStack stack) {
        return stack.getOrDefault(ABILITY_KEYS.get(), Abilities.NONE);
    }

    /** Whether a click with this button code uses an ability; without a key, a right-click does. */
    public static boolean usedBy(ItemStack stack, Ability ability, int code) {
        Abilities keys = keys(stack);
        return ability.usedWithClick() && isOn(stack, ability) && (keys.has(ability) ? keys.setting(ability) : RIGHT_CLICK) == code;
    }

    /** Whether {@code stack} has {@code ability} installed, switched on and working. */
    public static boolean isOn(ItemStack stack, Ability ability) {
        return working(stack).isOn(ability);
    }
}
