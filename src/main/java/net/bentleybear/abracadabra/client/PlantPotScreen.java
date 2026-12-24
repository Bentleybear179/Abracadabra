package net.bentleybear.abracadabra.client;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.block.PlantPotMenu;
import net.bentleybear.abracadabra.block.entity.PlantPotBlockEntity;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Plant pot: plant above soil, growth upgrades on the left, the harvest on the right. */
public class PlantPotScreen extends AbstractContainerScreen<PlantPotMenu> {

    private static final Identifier BACKGROUND =
            Identifier.fromNamespaceAndPath(Abracadabra.MODID, "textures/gui/plant_pot.png");

    public PlantPotScreen(PlantPotMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 166);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);
        // Growth bar between the plant and the harvest.
        int filled = Math.round(34 * menu.progress());
        graphics.fill(leftPos + 71, topPos + 38, leftPos + 71 + filled, topPos + 42, 0xFF5FBF3F);
        // Current speed above the upgrade slot.
        int speed = PlantPotBlockEntity.speed(menu.getSlot(2).getItem());
        if (speed > 1) graphics.text(font, speed + "x", leftPos + 9, topPos + 41, 0xFF404040, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        Slot hovered = getHoveredSlot() == null ? null : getHoveredSlot().slot();
        if (hovered != null && !hovered.hasItem() && hovered.index < 3) {
            String key = switch (hovered.index) {
                case 0 -> "screen.abracadabra.pot_plant_slot";
                case 1 -> "screen.abracadabra.pot_soil_slot";
                default -> "screen.abracadabra.pot_upgrade_slot";
            };
            graphics.setTooltipForNextFrame(font, Component.translatable(key), graphics.mouseX(), graphics.mouseY());
        }
    }
}
