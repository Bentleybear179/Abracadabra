package net.bentleybear.abracadabra.client;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.ability.Abilities;
import net.bentleybear.abracadabra.ability.Ability;
import net.bentleybear.abracadabra.ability.ModAbilities;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

/** Icons for active abilities that are cooling down, with the seconds left, at the left of the screen. */
@EventBusSubscriber(modid = Abracadabra.MODID, value = Dist.CLIENT)
public final class AbilityCooldownOverlay {

    private AbilityCooldownOverlay() {
    }

    @SubscribeEvent
    static void registerLayer(RegisterGuiLayersEvent event) {
        event.registerAboveAll(Identifier.fromNamespaceAndPath(Abracadabra.MODID, "ability_cooldowns"),
                (graphics, deltaTracker) -> render(graphics));
    }

    private static void render(GuiGraphicsExtractor graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui) return;
        Inventory inventory = player.getInventory();
        long time = player.level().getGameTime();
        int y = graphics.guiHeight() / 2 - 40;
        for (int slot : new int[] {inventory.getSelectedSlot(), 39, 38, 37, 36, Inventory.SLOT_OFFHAND}) {
            ItemStack stack = inventory.getItem(slot);
            Abilities abilities = ModAbilities.get(stack);
            for (Ability ability : Ability.values()) {
                if (ability.cooldownSeconds() == 0 || !abilities.has(ability)) continue;
                int left = ModAbilities.cooldownLeft(stack, ability, time);
                if (left <= 0) continue;
                Identifier icon = Identifier.fromNamespaceAndPath(Abracadabra.MODID, "textures/gui/ability/" + ability.id() + ".png");
                graphics.blit(RenderPipelines.GUI_TEXTURED, icon, 4, y, 0, 0, 16, 16, 16, 16, 0xFF707070);
                // Darken the part still to go, like an item cooldown.
                int shade = 16 * left / (ability.cooldownSeconds() * 20);
                graphics.fill(4, y + 16 - shade, 20, y + 16, 0x80000000);
                graphics.text(minecraft.font, (left + 19) / 20 + "s", 23, y + 4, 0xFFFFFFFF);
                y += 18;
            }
        }
    }
}
