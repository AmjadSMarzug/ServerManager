package com.servermanager.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.servermanager.ServerManagerMod;
import com.servermanager.client.gui.ConsoleScreen;
import com.servermanager.client.gui.TitleScreenButton;
import com.servermanager.config.ServerInstance;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import com.mojang.blaze3d.platform.InputConstants;

@Environment(EnvType.CLIENT)
public class ServerManagerClient implements ClientModInitializer {

    private static ServerManagerClient instance;
    private static KeyMapping consoleKeyBinding;

    // Custom keybind category for ServerManager (appears at top of keybinds list)
    private static final KeyMapping.Category SERVERMANAGER_CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("servermanager", "category"));

    @Override
    public void onInitializeClient() {
        instance = this;
        ServerManagerMod.LOGGER.info("ServerManager client initialized!");

        TitleScreenButton.register();

        // Register console keybinding (K key) in our custom category
        consoleKeyBinding = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.servermanager.console",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_K,
                SERVERMANAGER_CATEGORY
        ));

        // Register tick handler for keybinding
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (consoleKeyBinding.consumeClick()) {
                openConsole(client);
            }
        });
    }

    private void openConsole(Minecraft client) {
        // Only open if a server is running and we're in-game
        if (client.player == null) return;

        if (ServerManagerMod.getInstance() != null &&
            ServerManagerMod.getInstance().getServerManager() != null &&
            ServerManagerMod.getInstance().getServerManager().hasRunningServer()) {

            ServerInstance instance = ServerManagerMod.getInstance().getServerManager().getAnyRunningInstance();
            if (instance != null) {
                client.gui.setScreen(new ConsoleScreen(null, instance));
            }
        }
    }

    public static ServerManagerClient getInstance() {
        return instance;
    }

    public static KeyMapping getConsoleKeyBinding() {
        return consoleKeyBinding;
    }
}
