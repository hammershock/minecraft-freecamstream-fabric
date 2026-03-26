package ai.openclaw.demo.freecamstream;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public final class FreecamStreamClientMod implements ClientModInitializer {
    private static final KeyMapping OPEN_CONFIG_KEY = KeyBindingHelper.registerKeyBinding(
            new KeyMapping(
                    "key.freecamstream.open_config",
                    InputConstants.Type.KEYSYM,
                    GLFW.GLFW_KEY_O,
                    KeyMapping.Category.register(Identifier.parse("freecamstream:category"))
            )
    );

    @Override
    public void onInitializeClient() {
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> FreecamStreamRuntime.get().initialize());
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (OPEN_CONFIG_KEY.consumeClick()) {
                Screen current = client.screen;
                client.setScreen(new SimpleFreecamConfigScreen(current));
            }
        });
    }
}
