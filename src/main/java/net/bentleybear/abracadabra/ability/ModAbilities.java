package net.bentleybear.abracadabra.ability;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.registry.ModItems;

import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The tool upgrade system, from Just Dire Things. Craft an upgrade, then put the tool
 * and the upgrade in a smithing table (no template needed) to install it. Sneak-right-click the
 * tool or armor piece to switch abilities on and off or bind them to keys.
 */
public final class ModAbilities {

    private ModAbilities() {
    }

    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Abracadabra.MODID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, Abracadabra.MODID);

    /** The abilities installed on an item and their settings. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Abilities>> ABILITIES =
            COMPONENTS.registerComponentType("abilities",
                    builder -> builder.persistent(Abilities.CODEC).networkSynchronized(Abilities.STREAM_CODEC));

    /** The key bound to each ability in the tool settings screen: a GLFW key code, or {@link #mouseCode} for a mouse button. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Abilities>> ABILITY_KEYS =
            COMPONENTS.registerComponentType("ability_keys",
                    builder -> builder.persistent(Abilities.CODEC).networkSynchronized(Abilities.STREAM_CODEC));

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

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<AbilityUpgradeRecipe>> UPGRADE_RECIPE =
            SERIALIZERS.register("ability_upgrade", () -> AbilityUpgradeRecipe.SERIALIZER);

    /** Crafted into every upgrade. */
    public static final DeferredItem<Item> BLANK = ModItems.ITEMS.registerSimpleItem("upgrade_blank");

    public static final Map<Ability, DeferredItem<Item>> UPGRADES = new EnumMap<>(Ability.class);

    static {
        for (Ability ability : Ability.values()) {
            UPGRADES.put(ability, ModItems.ITEMS.registerSimpleItem("upgrade_" + ability.id()));
        }
    }

    /** Opens the settings screen for the item in a hand. Set by the client; does nothing on a server. */
    public static Consumer<InteractionHand> openSettings = hand -> {
    };

    /** Called once from the Abracadabra constructor. */
    public static void register(IEventBus modEventBus) {
        COMPONENTS.register(modEventBus);
        SERIALIZERS.register(modEventBus);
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

    /** How many upgrades of an ability are installed: 0, 1, or up to 10 for Fortune. */
    public static int upgrades(ItemStack stack, Ability ability) {
        if (!get(stack).has(ability)) return 0;
        return Math.max(1, stack.getOrDefault(ABILITY_LEVELS.get(), Abilities.NONE).setting(ability));
    }

    /** The highest setting an ability can be switched to on this item. */
    public static int maxSetting(ItemStack stack, Ability ability) {
        return ability.maxUpgrades() > 1 ? upgrades(stack, ability) : ability.settings();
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

    /** Mouse buttons are stored as -2, -3, ... so they can't clash with key codes (-1 means unbound). */
    public static int mouseCode(int button) {
        return -2 - button;
    }

    /** The key code bound to each ability on this item. */
    public static Abilities keys(ItemStack stack) {
        return stack.getOrDefault(ABILITY_KEYS.get(), Abilities.NONE);
    }

    /** Whether {@code stack} has {@code ability} installed and switched on. */
    public static boolean isOn(ItemStack stack, Ability ability) {
        return get(stack).isOn(ability);
    }
}
