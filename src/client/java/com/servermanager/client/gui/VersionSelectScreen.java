package com.servermanager.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class VersionSelectScreen extends Screen {
    private final Screen parent;
    private final List<String> versions;
    private final String currentVersion;
    private final Consumer<String> onSelect;

    private VersionListWidget versionList;

    public VersionSelectScreen(Screen parent, List<String> versions, String currentVersion, Consumer<String> onSelect) {
        super(Component.translatable("servermanager.version.title"));
        this.parent = parent;
        this.versions = versions;
        this.currentVersion = currentVersion;
        this.onSelect = onSelect;
    }

    @Override
    protected void init() {
        int listWidth = this.width - 80;
        int listHeight = this.height - 100;

        this.versionList = new VersionListWidget(this.minecraft, listWidth, listHeight, 40, 20);
        this.versionList.setX(40);
        this.addWidget(this.versionList);

        // Populate list
        if (versions != null) {
            for (String version : versions) {
                VersionListWidget.VersionEntry entry = new VersionListWidget.VersionEntry(version, this);
                versionList.addEntry(entry);

                // Pre-select current version
                if (version.equals(currentVersion)) {
                    versionList.setSelected(entry);
                }
            }
        }

        // Select button
        this.addRenderableWidget(Button.builder(
                Component.translatable("servermanager.version.select"),
                button -> selectVersion()
        ).bounds(this.width / 2 - 105, this.height - 52, 100, 20).build());

        // Cancel button
        this.addRenderableWidget(Button.builder(
                Component.translatable("servermanager.button.cancel"),
                button -> this.minecraft.gui.setScreen(parent)
        ).bounds(this.width / 2 + 5, this.height - 52, 100, 20).build());
    }

    private void selectVersion() {
        VersionListWidget.VersionEntry selected = versionList.getSelected();
        if (selected != null) {
            onSelect.accept(selected.getVersion());
        }
        this.minecraft.gui.setScreen(parent);
    }

    void selectAndClose(String version) {
        onSelect.accept(version);
        this.minecraft.gui.setScreen(parent);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);

        // Title
        context.centeredText(this.font, this.title, this.width / 2, 15, 0xFFFFFFFF);

        // Hint
        context.centeredText(this.font,
                Component.translatable("servermanager.version.hint"),
                this.width / 2, 28, 0xFF888888);

        // Version list
        this.versionList.extractRenderState(context, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }

    public static class VersionListWidget extends ObjectSelectionList<VersionListWidget.VersionEntry> {

        public VersionListWidget(Minecraft client, int width, int height, int y, int itemHeight) {
            super(client, width, height, y, itemHeight);
        }

        @Override
        public int addEntry(VersionEntry entry) {
            return super.addEntry(entry);
        }

        @Override
        public int getRowWidth() {
            return this.width - 20;
        }

        public static class VersionEntry extends ObjectSelectionList.Entry<VersionEntry> {
            private final String version;
            private final VersionSelectScreen parent;
            private long lastClickTime = 0;

            public VersionEntry(String version, VersionSelectScreen parent) {
                this.version = version;
                this.parent = parent;
            }

            public String getVersion() {
                return version;
            }

            @Override
            public boolean mouseClicked(MouseButtonEvent click, boolean handled) {
                if (click.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                    long now = System.currentTimeMillis();
                    if (now - lastClickTime < 250) {
                        // Double click - select and close
                        parent.selectAndClose(version);
                        return true;
                    }
                    lastClickTime = now;
                }
                return super.mouseClicked(click, handled);
            }

            @Override
            public void extractContent(GuiGraphicsExtractor context, int mouseX, int mouseY, boolean hovered, float deltaTicks) {
                Minecraft client = Minecraft.getInstance();

                int x = this.getContentX();
                int y = this.getContentY();

                int color = 0xFFFFFFFF;
                context.text(client.font, version, x + 5, y + 4, color);
            }

            @Override
            public Component getNarration() {
                return Component.literal(version);
            }
        }
    }
}
