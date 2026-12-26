package net.bentleybear.abracadabra.buildinggadgets.setup;

import net.bentleybear.abracadabra.Abracadabra;

import net.bentleybear.abracadabra.buildinggadgets.common.events.ServerTickHandler;
import net.bentleybear.abracadabra.buildinggadgets.integration.AE2Integration;
import net.bentleybear.abracadabra.buildinggadgets.integration.AE2Methods;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModSetup {
    public static DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Abracadabra.MODID);
    public static DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register(
        "building_gadgets",
        () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.abracadabra.building_gadgets"))
            .icon(() -> new ItemStack(Registration.Building_Gadget.get()))
            .displayItems((featureFlags, output) -> Registration.ITEMS.getEntries().forEach(e -> {
                Item item = e.get();
                output.accept(item);
            }))
            .build()
    );

    public static void init(FMLCommonSetupEvent event) {
        NeoForge.EVENT_BUS.register(ServerTickHandler.class);
        if (AE2Integration.isLoaded()) {
            AE2Methods.registerItems();
        }
    }
}
