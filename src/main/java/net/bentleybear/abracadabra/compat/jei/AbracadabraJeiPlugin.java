package net.bentleybear.abracadabra.compat.jei;

import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.handlers.IGuiClickableArea;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.recipe.IFocusFactory;
import mezz.jei.api.recipe.types.IRecipeHolderType;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IAdvancedRegistration;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.api.runtime.IRecipesGui;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.buildinggadgets.client.screen.TemplateManagerGUI;
import net.bentleybear.abracadabra.casting.Casting;
import net.bentleybear.abracadabra.client.ForgerRecipes;
import net.bentleybear.abracadabra.client.FurnaceScreen;
import net.bentleybear.abracadabra.client.MachineScreen;
import net.bentleybear.abracadabra.compat.jei.FurnaceTransfer.Use;
import net.bentleybear.abracadabra.furnace.Augment;
import net.bentleybear.abracadabra.furnace.FurnaceMenu;
import net.bentleybear.abracadabra.furnace.FurnaceTier;
import net.bentleybear.abracadabra.furnace.Furnaces;
import net.bentleybear.abracadabra.furnace.TierFurnaceEntity;
import net.bentleybear.abracadabra.furnace.TierFurnaceEntity.Mode;
import net.bentleybear.abracadabra.machine.ForgingRecipe;
import net.bentleybear.abracadabra.machine.MachineType;
import net.bentleybear.abracadabra.machine.Machines;
import net.bentleybear.abracadabra.spawner.SpawnerModifier;
import net.bentleybear.abracadabra.spawner.Spawners;
import net.bentleybear.abracadabra.worldgen.ArchaeologyLoot;
import net.bentleybear.abracadabra.worldgen.OreGeneration;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.BrushItem;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/** JEI support for the Forger, the Foundry, the furnaces, the Template Manager and ore generation. JEI only loads this class when it is installed. */
@JeiPlugin
public final class AbracadabraJeiPlugin implements IModPlugin {

    static final Supplier<IRecipeHolderType<ForgingRecipe>> FORGING = IRecipeHolderType.createDeferred(Machines.FORGING::get);

    private static final IRecipeType<GeneratorCategory.Fuel> BLASTING_GENERATOR =
            IRecipeType.create(Abracadabra.MODID, "blasting_generator", GeneratorCategory.Fuel.class);
    private static final IRecipeType<GeneratorCategory.Fuel> SMOKING_GENERATOR =
            IRecipeType.create(Abracadabra.MODID, "smoking_generator", GeneratorCategory.Fuel.class);
    private static final IRecipeType<FoundryCategory.Work> MELTING = IRecipeType.create(Abracadabra.MODID, "foundry_melting", FoundryCategory.Work.class);
    private static final IRecipeType<CastingCategory.Cast> TABLE = IRecipeType.create(Abracadabra.MODID, "casting_table", CastingCategory.Cast.class);
    private static final IRecipeType<CastingCategory.Cast> BASIN = IRecipeType.create(Abracadabra.MODID, "casting_basin", CastingCategory.Cast.class);
    private static final IRecipeType<ArchaeologyLoot> ARCHAEOLOGY =
            IRecipeType.create(Abracadabra.MODID, "archaeology", ArchaeologyLoot.class);
    private static final IRecipeType<InWorldCategory.Change> IN_WORLD = IRecipeType.create(Abracadabra.MODID, "in_world", InWorldCategory.Change.class);
    private static final IRecipeType<SpawnerModifier> SPAWNER = IRecipeType.create(Abracadabra.MODID, "spawner", SpawnerModifier.class);
    private static final IRecipeType<OreGeneration> ORE_GENERATION =
            IRecipeType.create(Abracadabra.MODID, "ore_generation", OreGeneration.class);

    @Override
    public Identifier getPluginUid() {
        return Identifier.fromNamespaceAndPath(Abracadabra.MODID, "jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        var gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new ForgingCategory(gui), new GeneratorCategory(BLASTING_GENERATOR, Augment.BLASTING, gui),
                new GeneratorCategory(SMOKING_GENERATOR, Augment.SMOKING, gui), new OreCategory(ORE_GENERATION, gui),
                new ArchaeologyCategory(ARCHAEOLOGY, gui), new InWorldCategory(IN_WORLD, gui), new SpawnerCategory(SPAWNER, gui),
                new FoundryCategory(MELTING, gui), new CastingCategory(TABLE, Casting.TABLE.get(), gui),
                new CastingCategory(BASIN, Casting.BASIN.get(), gui));
    }

    @Override
    public void registerAdvanced(IAdvancedRegistration registration) {
        registration.addSimpleRecipeManagerPlugin(ORE_GENERATION, new OrePages());
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(FORGING.get(), ForgerRecipes.all);
        registration.addRecipes(MELTING, FoundryCategory.all());
        registration.addRecipes(TABLE, CastingCategory.all(false));
        registration.addRecipes(BASIN, CastingCategory.all(true));
        for (var spawner : List.of(net.minecraft.world.item.Items.SPAWNER, Spawners.ITEM.get())) registration.addIngredientInfo(spawner, Component.translatable("jei.abracadabra.spawner.info"));
        registration.addRecipes(SPAWNER, SpawnerCategory.all());
        registration.addRecipes(IN_WORLD, InWorldCategory.all());
        registration.addRecipes(BLASTING_GENERATOR, fuels(stack -> {
            Integer power = stack.typeHolder().getData(Furnaces.BLASTING_POWER);
            return power == null ? 0 : power;
        }));
        registration.addRecipes(SMOKING_GENERATOR, fuels(TierFurnaceEntity::foodPower));
        // A multiplayer server doesn't tell what its loot tables hold.
        var server = Minecraft.getInstance().getSingleplayerServer();
        if (server != null) registration.addRecipes(ARCHAEOLOGY, ArchaeologyLoot.of(server));
        registration.addIngredientInfo(Furnaces.RAINBOW_COAL.get(), Component.translatable("jei.abracadabra.rainbow_coal"));
    }

    /** Everything that makes power, the best first. */
    private static List<GeneratorCategory.Fuel> fuels(ToIntFunction<ItemStack> power) {
        return BuiltInRegistries.ITEM.stream().map(ItemStack::new).map(stack -> new GeneratorCategory.Fuel(stack, power.applyAsInt(stack)))
                .filter(fuel -> fuel.power() > 0).sorted(Comparator.comparingInt(GeneratorCategory.Fuel::power).reversed()).toList();
    }

    /** The furnaces come after the augment they need. */
    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(FORGING.get(), Machines.block(MachineType.FORGER));
        registration.addCraftingStation(MELTING, Machines.block(MachineType.FOUNDRY));
        registration.addCraftingStation(SPAWNER, net.minecraft.world.item.Items.SPAWNER);
        registration.addCraftingStation(TABLE, Casting.TABLE.get(), Machines.block(MachineType.FOUNDRY));
        registration.addCraftingStation(BASIN, Casting.BASIN.get(), Machines.block(MachineType.FOUNDRY));
        registration.addCraftingStation(ARCHAEOLOGY, BuiltInRegistries.ITEM.stream().filter(item -> item instanceof BrushItem).toArray(ItemLike[]::new));
        ItemLike blasting = Furnaces.augment(Augment.BLASTING);
        ItemLike smoking = Furnaces.augment(Augment.SMOKING);
        ItemLike generator = Furnaces.augment(Augment.GENERATOR);
        registration.addCraftingStation(RecipeTypes.BLASTING, blasting);
        registration.addCraftingStation(RecipeTypes.SMOKING, smoking);
        registration.addCraftingStation(BLASTING_GENERATOR, generator, blasting);
        registration.addCraftingStation(SMOKING_GENERATOR, generator, smoking);
        ItemLike[] furnaces = Arrays.stream(FurnaceTier.values()).map(Furnaces::block).toArray(ItemLike[]::new);
        for (IRecipeType<?> type : List.of(RecipeTypes.SMELTING, RecipeTypes.SMELTING_FUEL, RecipeTypes.BLASTING, RecipeTypes.SMOKING,
                BLASTING_GENERATOR, SMOKING_GENERATOR)) {
            registration.addCraftingStation(type, furnaces);
        }
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        var helper = registration.getTransferHelper();
        registration.addRecipeTransferHandler(new ForgerTransfer(helper));
        registration.addRecipeTransferHandler(new FurnaceTransfer<>(helper, RecipeTypes.SMELTING, Use.SMELT, null));
        registration.addRecipeTransferHandler(new FurnaceTransfer<>(helper, RecipeTypes.BLASTING, Use.SMELT, Augment.BLASTING));
        registration.addRecipeTransferHandler(new FurnaceTransfer<>(helper, RecipeTypes.SMOKING, Use.SMELT, Augment.SMOKING));
        registration.addRecipeTransferHandler(new FurnaceTransfer<>(helper, RecipeTypes.SMELTING_FUEL, Use.FUEL, null));
        registration.addRecipeTransferHandler(new FurnaceTransfer<>(helper, RecipeTypes.BLASTING_FUEL, Use.FUEL, Augment.BLASTING));
        registration.addRecipeTransferHandler(new FurnaceTransfer<>(helper, RecipeTypes.SMOKING_FUEL, Use.FUEL, Augment.SMOKING));
        registration.addRecipeTransferHandler(new FurnaceTransfer<>(helper, BLASTING_GENERATOR, Use.GENERATOR, Augment.BLASTING));
        registration.addRecipeTransferHandler(new FurnaceTransfer<>(helper, SMOKING_GENERATOR, Use.GENERATOR, Augment.SMOKING));
    }

    /** JEI's own areas only take a left-click, which the Foundry's tank uses to choose what pours next. */
    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        MachineScreen.foundryRecipes = () -> runtime.getGuiRuntime().getRecipesGui().showTypes(List.of(MELTING, TABLE, BASIN));
    }

    @Override
    public void onRuntimeUnavailable() {
        MachineScreen.foundryRecipes = null;
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(MachineScreen.class, new IGuiContainerHandler<>() {
            @Override
            public Collection<IGuiClickableArea> getGuiClickableAreas(MachineScreen screen, double mouseX, double mouseY) {
                return switch (screen.getMenu().type) {
                    case FORGER -> List.of(new Area(screen.recipesArea(), false, List.of(FORGING.get())));
                    default -> List.of();
                };
            }
        });
        registration.addGuiContainerHandler(TemplateManagerGUI.class, new IGuiContainerHandler<>() {
            @Override
            public List<Rect2i> getGuiExtraAreas(TemplateManagerGUI screen) {
                return List.of(screen.buttonsArea());
            }
        });
        registration.addGuiContainerHandler(FurnaceScreen.class, new IGuiContainerHandler<>() {
            @Override
            public List<Rect2i> getGuiExtraAreas(FurnaceScreen screen) {
                return List.of(screen.settingsArea());
            }

            @Override
            public Collection<IGuiClickableArea> getGuiClickableAreas(FurnaceScreen screen, double mouseX, double mouseY) {
                // A generator's flame has no tooltip of its own.
                boolean tooltip = screen.getMenu().mode() == Mode.GENERATOR;
                return screen.recipeAreas().stream().<IGuiClickableArea>map(area -> new Area(area, tooltip, recipes(screen.getMenu()))).toList();
            }
        });
    }

    /** What a furnace does with the augments it has now. */
    private static List<IRecipeType<?>> recipes(FurnaceMenu menu) {
        Augment augment = menu.recipes();
        if (menu.mode() == Mode.GENERATOR) {
            return List.of(augment == Augment.BLASTING ? BLASTING_GENERATOR : augment == Augment.SMOKING ? SMOKING_GENERATOR : RecipeTypes.SMELTING_FUEL);
        }
        return List.of(augment == Augment.BLASTING ? RecipeTypes.BLASTING : augment == Augment.SMOKING ? RecipeTypes.SMOKING : RecipeTypes.SMELTING);
    }

    /** Opens recipes when clicked. */
    private record Area(Rect2i getArea, boolean isTooltipEnabled, List<IRecipeType<?>> types) implements IGuiClickableArea {
        @Override
        public void onClick(IFocusFactory focusFactory, IRecipesGui recipes) {
            recipes.showTypes(types);
        }
    }
}
