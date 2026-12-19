package com.servermanager.client.mixin;

import com.servermanager.client.gui.ServerSelectScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen {

    protected TitleScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("RETURN"))
    private void addPluginButton(CallbackInfo ci) {
        // Add "Singleplayer with Plugins" button above the normal singleplayer button
        int buttonWidth = 200;
        int buttonHeight = 20;
        int centerX = this.width / 2;
        int y = this.height / 4 + 48 - 24; // Above "Singleplayer" button

        this.addRenderableWidget(Button.builder(
                Component.translatable("servermanager.button.singleplayer_plugins"),
                button -> {
                    if (this.minecraft != null) {
                        this.minecraft.gui.setScreen(new ServerSelectScreen(this));
                    }
                }
        ).bounds(centerX - buttonWidth / 2, y, buttonWidth, buttonHeight).build());
    }
}
