package com.servermanager.client.mixin;

import com.servermanager.client.gui.ServerSelectScreen;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen {

    protected TitleScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("RETURN"))
    private void addPluginButton(CallbackInfo ci) {
        int buttonWidth = 200;
        int buttonHeight = 20;
        int rowHeight = 24;
        int x = this.width / 2 - buttonWidth / 2;
        int y = this.height / 4 + 48;

        // put our button where singleplayer is and push the menu below it down a row
        AbstractWidget singleplayer = findButton("menu.singleplayer");
        if (singleplayer != null) {
            y = singleplayer.getY();
            List<AbstractWidget> toMove = new ArrayList<>();
            for (GuiEventListener child : this.children()) {
                if (child instanceof AbstractWidget w
                        && w.getY() >= y
                        && w.getY() < this.height - 30) {
                    toMove.add(w);
                }
            }
            for (AbstractWidget w : toMove) {
                w.setY(w.getY() + rowHeight);
            }
        }

        this.addRenderableWidget(Button.builder(
                Component.translatable("servermanager.button.singleplayer_plugins"),
                button -> {
                    if (this.minecraft != null) {
                        this.minecraft.gui.setScreen(new ServerSelectScreen(this));
                    }
                }
        ).bounds(x, y, buttonWidth, buttonHeight).build());
    }

    private AbstractWidget findButton(String key) {
        for (GuiEventListener child : this.children()) {
            if (child instanceof AbstractWidget w
                    && w.getMessage().getContents() instanceof TranslatableContents t
                    && key.equals(t.getKey())) {
                return w;
            }
        }
        return null;
    }
}
