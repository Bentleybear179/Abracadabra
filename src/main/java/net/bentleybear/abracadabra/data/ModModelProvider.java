
package net.bentleybear.abracadabra.data;

import java.util.stream.Stream;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.registry.ModItems;
import net.bentleybear.abracadabra.registry.ModBlocks;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Holder;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public class ModModelProvider extends ModelProvider {

    public ModModelProvider(PackOutput output) {
        super(output, Abracadabra.MODID);
    }

    @Override
    protected void registerModels(
            BlockModelGenerators blockModels,
            ItemModelGenerators itemModels
    ) {

        // Smithing template models
        registerTemplateModel(itemModels,
                ModItems.ALLTHEMODIUM_UPGRADE_SMITHING_TEMPLATE.get(),
                "allthemodium_upgrade_smithing_template");

        registerTemplateModel(itemModels,
                ModItems.NETHERITE_UPGRADE_SMITHING_TEMPLATE.get(),
                "netherite_upgrade_smithing_template");

        registerTemplateModel(itemModels,
                ModItems.UNOBTAINIUM_UPGRADE_SMITHING_TEMPLATE.get(),
                "unobtainium_upgrade_smithing_template");

        registerTemplateModel(itemModels,
                ModItems.VIBRANIUM_UPGRADE_SMITHING_TEMPLATE.get(),
                "vibranium_upgrade_smithing_template");


        // Custom dust models
        registerDustModel(itemModels,
                ModItems.COAL_DUST.get(), "coal_dust");

        registerDustModel(itemModels,
                ModItems.QUARTZ_DUST.get(), "quartz_dust");

        registerDustModel(itemModels,
                ModItems.ENDER_PEARL_DUST.get(), "ender_pearl_dust");


        // Dynamically registered material item models
        // Uses the item's registry name as its texture name.
        for (var deferredItem : ModItems.MATERIAL_ITEMS.values()) {

            Item item = deferredItem.get();

            itemModels.generateFlatItem(
                    item,
                    ModelTemplates.FLAT_ITEM
            );
        }


        // Material block models and block item models
        for (var deferredBlock : ModBlocks.BLOCKS.getEntries()) {

            Block block = deferredBlock.get();

            // Generates blockstate and cube model
            blockModels.createTrivialCube(block);

            // Generates the inventory model for the block item
            blockModels.registerSimpleItemModel(
                    block,
                    ModelLocationUtils.getModelLocation(block)
            );
        }
    }


    // Smithing template models
    private void registerTemplateModel(
            ItemModelGenerators itemModels,
            Item item,
            String textureName
    ) {

        Identifier texture = Identifier.fromNamespaceAndPath(
                Abracadabra.MODID,
                "item/smithing_templates/" + textureName
        );

        Identifier model = ModelTemplates.FLAT_ITEM.create(
                item,
                TextureMapping.layer0(new Material(texture)),
                itemModels.modelOutput
        );

        itemModels.itemModelOutput.accept(
                item,
                ItemModelUtils.plainModel(model)
        );
    }


    // Custom dust models
    private void registerDustModel(
            ItemModelGenerators itemModels,
            Item item,
            String textureName
    ) {

        Identifier texture = Identifier.fromNamespaceAndPath(
                Abracadabra.MODID,
                "item/dusts/" + textureName
        );

        Identifier model = ModelTemplates.FLAT_ITEM.create(
                item,
                TextureMapping.layer0(new Material(texture)),
                itemModels.modelOutput
        );

        itemModels.itemModelOutput.accept(
                item,
                ItemModelUtils.plainModel(model)
        );
    }


    // All registered material blocks
    @Override
    protected Stream<? extends Holder<Block>> getKnownBlocks() {

        return ModBlocks.BLOCKS.getEntries().stream();
    }


    // All items requiring generated models
    @Override
    protected Stream<? extends Holder<Item>> getKnownItems() {

        return Stream.concat(
                Stream.of(
                        ModItems.ALLTHEMODIUM_UPGRADE_SMITHING_TEMPLATE,
                        ModItems.NETHERITE_UPGRADE_SMITHING_TEMPLATE,
                        ModItems.UNOBTAINIUM_UPGRADE_SMITHING_TEMPLATE,
                        ModItems.VIBRANIUM_UPGRADE_SMITHING_TEMPLATE,

                        ModItems.COAL_DUST,
                        ModItems.QUARTZ_DUST,
                        ModItems.ENDER_PEARL_DUST
                ),
                ModItems.MATERIAL_ITEMS.values().stream()
        );
    }
}
