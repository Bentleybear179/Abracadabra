package net.bentleybear.abracadabra.buildinggadgets.client;

import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.sdl.SDLMouse;

import net.bentleybear.abracadabra.Abracadabra;

import net.bentleybear.abracadabra.buildinggadgets.common.items.BaseGadget;
import com.mojang.blaze3d.platform.InputConstants.Type;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.InputEvent.Key;
import net.neoforged.neoforge.client.settings.IKeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(modid = Abracadabra.MODID, value = Dist.CLIENT)
public class KeyBindings {
    private static final Logger LOGGER = LoggerFactory.getLogger(KeyBindings.class);
    private static final KeyBindings.KeyConflictContextGadget CONFLICT_CONTEXT_GADGET = new KeyBindings.KeyConflictContextGadget();
    public static final Category CATEGORY = new Category(Identifier.fromNamespaceAndPath(Abracadabra.MODID, "building_gadgets"));
    private static final List<KeyMapping> keyMappings = new ArrayList<>();
    public static KeyMapping menuSettings = createBinding("settings_menu", InputConstants.KEY_G);
    public static KeyMapping undo = createBinding("undo", InputConstants.KEY_U);
    public static KeyMapping anchor = createBinding("anchor", InputConstants.KEY_H);
    public static KeyMapping range = createBinding("range", InputConstants.KEY_R);

    private static KeyMapping createBinding(String name, int key) {
        KeyMapping keyBinding = new KeyMapping(getKey(name), CONFLICT_CONTEXT_GADGET, Type.KEYBOARD.getOrCreate(key), CATEGORY);
        keyMappings.add(keyBinding);
        return keyBinding;
    }

    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        LOGGER.debug("Registering {} keybinding for {}", keyMappings.size(), Abracadabra.MODID);
        event.registerCategory(CATEGORY);
        keyMappings.forEach(event::register);
    }

    private static String getKey(String name) {
        return String.join(".", "key", Abracadabra.MODID, "gadget", name);
    }

    /** Whether the settings menu's key, which can be a mouse button, is still held. Key mappings themselves are released while a screen is open. */
    public static boolean isMenuKeyHeld() {
        InputConstants.Key key = menuSettings.getKey();
        if (key.getType() == Type.MOUSE) {
            return (SDLMouse.SDL_GetMouseState(null, null) & 1 << key.getValue() - 1) != 0;
        }

        return InputConstants.isKeyDown(key.getValue());
    }

    public static class KeyConflictContextGadget implements IKeyConflictContext {
        @Override
        public boolean isActive() {
            Player player = Minecraft.getInstance().player;
            return !KeyConflictContext.GUI.isActive() && player != null && !BaseGadget.getGadget(player).isEmpty();
        }

        @Override
        public boolean conflicts(IKeyConflictContext other) {
            return other == this || other == KeyConflictContext.IN_GAME;
        }
    }
}
