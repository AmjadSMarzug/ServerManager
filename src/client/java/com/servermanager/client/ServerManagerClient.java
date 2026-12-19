package com.servermanager.client;

import com.servermanager.ServerManagerMod;
import com.servermanager.client.gui.ConsoleScreen;
import com.servermanager.config.ServerInstance;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

@Environment(EnvType.CLIENT)
public class ServerManagerClient implements ClientModInitializer {

    private static ServerManagerClient instance;
    private static KeyBinding consoleKeyBinding;

    // Custom keybind category for ServerManager (appears at top of keybinds list)
    private static final KeyBinding.Category SERVERMANAGER_CATEGORY =
            KeyBinding.Category.create(Identifier.of("servermanager", "category"));

    @Override
    public void onInitializeClient() {
        instance = this;
        ServerManagerMod.LOGGER.info("ServerManager client initialized!");

        // Register console keybinding (K key) in our custom category
        consoleKeyBinding = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.servermanager.console",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_K,
                SERVERMANAGER_CATEGORY
        ));

        // Register tick handler for keybinding
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (consoleKeyBinding.wasPressed()) {
                openConsole(client);
            }
        });
    }

    private void openConsole(MinecraftClient client) {
        // Only open if a server is running and we're in-game
        if (client.player == null) return;

        if (ServerManagerMod.getInstance() != null &&
            ServerManagerMod.getInstance().getServerManager() != null &&
            ServerManagerMod.getInstance().getServerManager().hasRunningServer()) {

            ServerInstance instance = ServerManagerMod.getInstance().getServerManager().getAnyRunningInstance();
            if (instance != null) {
                client.setScreen(new ConsoleScreen(null, instance));
            }
        }
    }

    public static ServerManagerClient getInstance() {
        return instance;
    }

    public static KeyBinding getConsoleKeyBinding() {
        return consoleKeyBinding;
    }
}
