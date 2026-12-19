package com.servermanager.client.gui;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;

import java.util.List;

// runs after modmenu etc so they dont move their buttons back on top of ours
public final class TitleScreenButton {

    private static final Identifier LATE = Identifier.fromNamespaceAndPath("servermanager", "late");
    private static final int ROW = 24;

    private TitleScreenButton() {}

    public static void register() {
        ScreenEvents.AFTER_INIT.addPhaseOrdering(Event.DEFAULT_PHASE, LATE);
        ScreenEvents.AFTER_INIT.register(LATE, (client, screen, width, height) -> {
            if (screen instanceof TitleScreen) {
                add(client, screen, width, height);
            }
        });
    }

    private static void add(Minecraft client, Screen screen, int width, int height) {
        List<AbstractWidget> buttons = Screens.getWidgets(screen);
        int w = 200;
        int x = width / 2 - w / 2;
        int y = height / 4 + 48;

        AbstractWidget singleplayer = find(buttons, "menu.singleplayer");
        if (singleplayer != null) {
            y = singleplayer.getY();
            // push everything from singleplayer down by one row, leave the bottom bar alone
            for (AbstractWidget b : buttons) {
                if (b.getY() >= y && b.getY() < height - 30) {
                    b.setY(b.getY() + ROW);
                }
            }
        }

        buttons.add(Button.builder(
                Component.translatable("servermanager.button.singleplayer_plugins"),
                button -> client.gui.setScreen(new ServerSelectScreen(screen))
        ).bounds(x, y, w, 20).build());
    }

    private static AbstractWidget find(List<AbstractWidget> buttons, String key) {
        for (AbstractWidget b : buttons) {
            if (b.getMessage().getContents() instanceof TranslatableContents t && key.equals(t.getKey())) {
                return b;
            }
        }
        return null;
    }
}
