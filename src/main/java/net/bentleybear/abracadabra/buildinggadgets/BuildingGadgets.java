package net.bentleybear.abracadabra.buildinggadgets;

import net.bentleybear.abracadabra.Abracadabra;

import net.bentleybear.abracadabra.buildinggadgets.common.blockentities.TemplateManagerBE;
import net.bentleybear.abracadabra.buildinggadgets.common.commands.BuildingGadgetsCommands;
import net.bentleybear.abracadabra.buildinggadgets.common.items.BaseGadget;
import net.bentleybear.abracadabra.buildinggadgets.common.network.PacketHandler;
import net.bentleybear.abracadabra.buildinggadgets.setup.GadgetDataComponents;
import net.bentleybear.abracadabra.buildinggadgets.setup.Config;
import net.bentleybear.abracadabra.buildinggadgets.setup.ModSetup;
import net.bentleybear.abracadabra.buildinggadgets.setup.Registration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.capabilities.Capabilities.Energy;
import net.neoforged.neoforge.capabilities.Capabilities.Item;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.ItemAccessEnergyHandler;

/** Building Gadgets 2, by Direwolf20, as a part of this mod. See META-INF/THIRD_PARTY_NOTICES.txt. */
public class BuildingGadgets {
    public static void register(IEventBus eventBus, ModContainer container) {
        Registration.init(eventBus);
        Config.register(container);
        eventBus.addListener(ModSetup::init);
        ModSetup.TABS.register(eventBus);
        eventBus.addListener(BuildingGadgets::registerCapabilities);
        eventBus.addListener(PacketHandler::registerNetworking);
        NeoForge.EVENT_BUS.addListener(BuildingGadgetsCommands::registerCommands);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerItem(
            Energy.ITEM,
            (itemStack, itemAccess) -> new ItemAccessEnergyHandler(
                itemAccess != null ? itemAccess : ItemAccess.forStack(itemStack),
                GadgetDataComponents.FORGE_ENERGY.get(),
                ((BaseGadget)itemStack.getItem()).getEnergyMax()
            ),
            Registration.Building_Gadget.get(),
            Registration.Exchanging_Gadget.get(),
            Registration.CopyPaste_Gadget.get(),
            Registration.CutPaste_Gadget.get(),
            Registration.Destruction_Gadget.get()
        );
        event.registerBlock(Item.BLOCK, (level, pos, state, be, side) -> ((TemplateManagerBE)be).itemHandler, Registration.TemplateManager.get());
    }
}
