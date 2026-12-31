package net.bentleybear.abracadabra.compat.jade;

import java.util.List;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.block.TeleportPadBlock;
import net.bentleybear.abracadabra.casting.CastingBlock;
import net.bentleybear.abracadabra.casting.CastingEntity;
import net.bentleybear.abracadabra.registry.ModEquipment;
import net.bentleybear.abracadabra.spawner.ArcaneSpawnerBlock;
import net.bentleybear.abracadabra.spawner.ArcaneSpawnerEntity;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import net.neoforged.neoforge.fluids.FluidStack;

import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.JadeIds;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.harvest.ToolTier;
import snownee.jade.api.harvest.ToolTypeRegistry;
import snownee.jade.api.theme.IThemeHelper;

/**
 * Jade support, from AllTheModium. Jade only loads this class when it is installed.
 * Needs Jade 26.1.12 or newer, the first 26.1 build with the pickaxe tier API.
 *
 * - Jade's harvest icon knows the modium pickaxes: allthemodium, vibranium,
 *   unobtainium, then alloy, each above the one before and netherite.
 * - Casting Tables and Casting Basins show how full they are and how long they still cool.
 * - Teleport pads show how to use them and where they go (can be turned off in Jade's settings).
 */
@WailaPlugin
public final class AbracadabraJadePlugin implements IWailaPlugin {

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(TeleportPadTooltip.INSTANCE, TeleportPadBlock.class);
        registration.registerBlockComponent(CastingTooltip.INSTANCE, CastingBlock.class);
        registration.registerBlockComponent(SpawnerTooltip.INSTANCE, ArcaneSpawnerBlock.class);
        registration.addHarvestPlugin(AbracadabraJadePlugin::registerPickaxes);
    }

    private static void registerPickaxes(ToolTypeRegistry tools) {
        Identifier previous = BuiltInRegistries.ITEM.getKey(Items.NETHERITE_PICKAXE);
        for (String name : List.of("allthemodium", "vibranium", "unobtainium", "alloy")) {
            Item pickaxe = ModEquipment.EQUIPMENT.get(name + "_pickaxe").get();
            tools.insertTierAfter(JadeIds.JADE("pickaxe"), previous, ToolTier.item(pickaxe));
            previous = BuiltInRegistries.ITEM.getKey(pickaxe);
        }
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Abracadabra.MODID, path);
    }

    private enum CastingTooltip implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            if (!(accessor.getBlockEntity() instanceof CastingEntity casting)) return;
            if (!((CastingBlock) accessor.getBlock()).basin) tooltip.add(CastingBlock.cast(accessor.getBlockState()).description());
            FluidStack stored = casting.stored();
            if (stored.isEmpty()) return;
            tooltip.add(Component.translatable("jade.abracadabra.casting.fluid", stored.getHoverName(), String.format("%,d", stored.getAmount()), String.format("%,d", casting.needed())));
            if (casting.coolingLeft() > 0) {
                tooltip.add(Component.translatable("jade.abracadabra.casting.cooling", String.format("%.1f", casting.coolingLeft() / 20.0)).withStyle(ChatFormatting.AQUA));
            }
        }

        @Override
        public Identifier getUid() {
            return id("casting");
        }
    }

    private enum SpawnerTooltip implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            if (!(accessor.getBlockEntity() instanceof ArcaneSpawnerEntity spawner)) return;
            var mob = spawner.getSpawner().getOrCreateDisplayEntity(accessor.getLevel(), accessor.getPosition());
            // As Jade itself does it for vanilla's.
            if (mob != null) tooltip.replace(JadeIds.CORE_OBJECT_NAME, IThemeHelper.get().title(Component.translatable("jade.spawner", accessor.getBlock().getName(), mob.getDisplayName())));
            if (Minecraft.getInstance().hasControlDown()) spawner.describe(tooltip::add);
            else tooltip.add(Component.translatable("jade.abracadabra.arcane_spawner.hold").withStyle(ChatFormatting.DARK_GRAY));
        }

        @Override
        public Identifier getUid() {
            return id("arcane_spawner");
        }
    }

    private enum TeleportPadTooltip implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            tooltip.add(Component.translatable("message.abracadabra.teleport_pad.instructions")
                    .withStyle(ChatFormatting.GRAY));
            ResourceKey<Level> destination = TeleportPadBlock.destination(accessor.getLevel().dimension());
            if (destination != null) {
                Identifier dimension = destination.identifier();
                tooltip.add(Component.translatable("jade.abracadabra.teleport_pad.destination",
                        Component.translatable("dimension." + dimension.getNamespace() + "." + dimension.getPath())));
            }
        }

        @Override
        public Identifier getUid() {
            return id("teleport_pad");
        }
    }
}
