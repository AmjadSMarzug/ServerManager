package com.servermanager.client.mixin;

import com.servermanager.ServerManagerMod;
import com.servermanager.client.ServerManagerClient;
import com.servermanager.client.gui.ConsoleScreen;
import com.servermanager.client.gui.FileListScreen;
import com.servermanager.config.ServerInstance;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PauseScreen.class)
public abstract class GameMenuScreenMixin extends Screen {

    protected GameMenuScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("RETURN"))
    private void addConsoleButton(CallbackInfo ci) {
        // Only add buttons if a ServerManager server is running
        if (ServerManagerMod.getInstance() != null &&
            ServerManagerMod.getInstance().getServerManager() != null &&
            ServerManagerMod.getInstance().getServerManager().hasRunningServer()) {

            ServerInstance instance = ServerManagerMod.getInstance().getServerManager().getAnyRunningInstance();
            if (instance == null) return;

            int buttonWidth = 120;
            int buttonHeight = 20;

            // Console button with keybind: "Server Konsole (K)"
            KeyMapping keyBinding = ServerManagerClient.getConsoleKeyBinding();
            Component consoleText = Component.translatable("servermanager.button.server_console")
                    .append(" (")
                    .append(keyBinding != null ? keyBinding.getTranslatedKeyMessage() : Component.literal("?"))
                    .append(")");

            this.addRenderableWidget(Button.builder(
                    consoleText,
                    button -> {
                        if (this.minecraft != null) {
                            this.minecraft.gui.setScreen(new ConsoleScreen(this, instance));
                        }
                    }
            ).bounds(5, 5, buttonWidth, buttonHeight).build());

            // Files button
            this.addRenderableWidget(Button.builder(
                    Component.translatable("servermanager.button.files"),
                    button -> {
                        if (this.minecraft != null) {
                            this.minecraft.gui.setScreen(new FileListScreen(this, instance));
                        }
                    }
            ).bounds(5, 28, buttonWidth, buttonHeight).build());
        }
    }
}
