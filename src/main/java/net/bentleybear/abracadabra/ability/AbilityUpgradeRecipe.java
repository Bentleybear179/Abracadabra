package net.bentleybear.abracadabra.ability;

import java.util.Optional;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleSmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;

/**
 * Smithing table recipe that installs an upgrade: a tool or armor piece, plus an
 * upgrade item, with no template. Gives nothing if the upgrade doesn't fit that
 * gear (see {@link Ability#fits}) or is already installed. One recipe file,
 * data/abracadabra/recipe/ability_upgrade.json, covers every upgrade.
 */
public class AbilityUpgradeRecipe extends SimpleSmithingRecipe {

    public static final MapCodec<AbilityUpgradeRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Recipe.CommonInfo.MAP_CODEC.forGetter(r -> r.commonInfo),
            Ingredient.CODEC.fieldOf("base").forGetter(r -> r.base),
            Ingredient.CODEC.fieldOf("addition").forGetter(r -> r.addition)
    ).apply(i, AbilityUpgradeRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, AbilityUpgradeRecipe> STREAM_CODEC = StreamCodec.composite(
            Recipe.CommonInfo.STREAM_CODEC, r -> r.commonInfo,
            Ingredient.CONTENTS_STREAM_CODEC, r -> r.base,
            Ingredient.CONTENTS_STREAM_CODEC, r -> r.addition,
            AbilityUpgradeRecipe::new);

    public static final RecipeSerializer<AbilityUpgradeRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    private final Ingredient base;
    private final Ingredient addition;

    public AbilityUpgradeRecipe(Recipe.CommonInfo commonInfo, Ingredient base, Ingredient addition) {
        super(commonInfo);
        this.base = base;
        this.addition = addition;
    }

    @Override
    public ItemStack assemble(SmithingRecipeInput input) {
        Ability ability = ModAbilities.abilityOf(input.addition());
        ItemStack gear = input.base();
        if (ability == null || !ability.fits(gear)) return ItemStack.EMPTY;
        int upgrades = ModAbilities.upgrades(gear, ability) + 1;
        if (upgrades > ability.maxUpgrades()) return ItemStack.EMPTY;
        ItemStack result = gear.copyWithCount(1);
        // A new upgrade switches the ability on at its new highest setting (Fortune IV, V, ...).
        result.set(ModAbilities.ABILITIES.get(), ModAbilities.get(gear).set(ability, ability.maxUpgrades() > 1 ? upgrades : 1));
        if (upgrades > 1) {
            Abilities levels = gear.getOrDefault(ModAbilities.ABILITY_LEVELS.get(), Abilities.NONE);
            result.set(ModAbilities.ABILITY_LEVELS.get(), levels.with(ability, upgrades));
        }
        return result;
    }

    @Override
    public Optional<Ingredient> templateIngredient() {
        return Optional.empty();
    }

    @Override
    public Ingredient baseIngredient() {
        return base;
    }

    @Override
    public Optional<Ingredient> additionIngredient() {
        return Optional.of(addition);
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<AbilityUpgradeRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    protected PlacementInfo createPlacementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }
}
