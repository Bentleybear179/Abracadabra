package net.bentleybear.abracadabra.mixin;

import net.bentleybear.abracadabra.item.PermanentTemplateItem;

import net.minecraft.world.inventory.SmithingMenu;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A smithing table doesn't use up this mod's templates. It doesn't ask items what they leave behind, as crafting does. */
@Mixin(SmithingMenu.class)
public abstract class SmithingMenuMixin {

    @Inject(method = "shrinkStackInSlot", at = @At("HEAD"), cancellable = true)
    private void abracadabra$keepTemplate(int slot, CallbackInfo info) {
        SmithingMenu menu = (SmithingMenu) (Object) this;
        if (slot == SmithingMenu.TEMPLATE_SLOT && menu.getSlot(slot).getItem().getItem() instanceof PermanentTemplateItem) info.cancel();
    }
}
