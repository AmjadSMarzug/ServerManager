package com.servermanager.client.gui;

import com.servermanager.ServerManagerMod;
import com.servermanager.config.ServerInstance;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ServerSettingsScreen extends Screen {
    private final Screen parent;
    private final ServerInstance instance;

    private EditBox nameField;
    private EditBox portField;
    private int selectedRam;
    private int selectedSlots;

    // Shared layout constants so init() and render() always agree on positions.
    private static final int FIELD_WIDTH = 200;
    private static final int COLUMN_GAP = 20;
    private static final int START_Y = 50;
    private static final int ROW_SPACING = 30;

    public ServerSettingsScreen(Screen parent, ServerInstance instance) {
        super(Component.translatable("servermanager.screen.server_settings"));
        this.parent = parent;
        this.instance = instance;
        this.selectedRam = instance.getRamMB();
        this.selectedSlots = instance.getMaxPlayers();
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;

        // Two columns: input fields/sliders on the left, action buttons on the right.
        int totalWidth = FIELD_WIDTH * 2 + COLUMN_GAP;
        int leftX = centerX - totalWidth / 2;
        int rightX = leftX + FIELD_WIDTH + COLUMN_GAP;

        // Name field
        this.nameField = new EditBox(this.font, leftX, START_Y, FIELD_WIDTH, 20, Component.translatable("servermanager.label.name"));
        this.nameField.setValue(instance.getName());
        this.nameField.setMaxLength(32);
        this.addWidget(this.nameField);

        // Port field
        this.portField = new EditBox(this.font, leftX, START_Y + ROW_SPACING, FIELD_WIDTH, 20, Component.translatable("servermanager.label.port"));
        this.portField.setValue(String.valueOf(instance.getPort()));
        this.portField.setMaxLength(5);
        this.addWidget(this.portField);

        // RAM slider
        this.addRenderableWidget(new AbstractSliderButton(leftX, START_Y + ROW_SPACING * 2, FIELD_WIDTH, 20,
                Component.literal("RAM: " + selectedRam + " MB"), (selectedRam - 512) / 7680.0) {
            @Override
            protected void updateMessage() {
                selectedRam = 512 + (int) (this.value * 7680);
                selectedRam = (selectedRam / 256) * 256;
                this.setMessage(Component.literal("RAM: " + selectedRam + " MB"));
            }

            @Override
            protected void applyValue() {
                selectedRam = 512 + (int) (this.value * 7680);
                selectedRam = (selectedRam / 256) * 256;
            }
        });

        // Slots slider (1-100 players)
        this.addRenderableWidget(new AbstractSliderButton(leftX, START_Y + ROW_SPACING * 3, FIELD_WIDTH, 20,
                Component.translatable("servermanager.label.slots_value", selectedSlots), (selectedSlots - 1) / 99.0) {
            @Override
            protected void updateMessage() {
                selectedSlots = 1 + (int) (this.value * 99);
                this.setMessage(Component.translatable("servermanager.label.slots_value", selectedSlots));
            }

            @Override
            protected void applyValue() {
                selectedSlots = 1 + (int) (this.value * 99);
            }
        });

        // Right-hand action column: aligned with the four rows on the left,
        // so the block stays exactly as tall as the fields/sliders next to it.

        // Plugins button
        this.addRenderableWidget(Button.builder(
                Component.translatable("servermanager.button.plugins"),
                button -> this.minecraft.gui.setScreen(new PluginManagerScreen(this, instance))
        ).bounds(rightX, START_Y, FIELD_WIDTH, 20).build());

        // Files button (Config Editor)
        this.addRenderableWidget(Button.builder(
                Component.translatable("servermanager.button.files"),
                button -> this.minecraft.gui.setScreen(new FileListScreen(this, instance))
        ).bounds(rightX, START_Y + ROW_SPACING, FIELD_WIDTH, 20).build());

        // Console button
        this.addRenderableWidget(Button.builder(
                Component.translatable("servermanager.button.console"),
                button -> this.minecraft.gui.setScreen(new ConsoleScreen(this, instance))
        ).bounds(rightX, START_Y + ROW_SPACING * 2, FIELD_WIDTH, 20).build());

        // Delete button
        this.addRenderableWidget(Button.builder(
                Component.translatable("servermanager.button.delete"),
                button -> deleteServer()
        ).bounds(rightX, START_Y + ROW_SPACING * 3, FIELD_WIDTH, 20).build());

        // Save button
        this.addRenderableWidget(Button.builder(
                Component.literal("Save"),
                button -> saveSettings()
        ).bounds(centerX - 105, this.height - 52, 100, 20).build());

        // Back button
        this.addRenderableWidget(Button.builder(
                Component.translatable("servermanager.button.back"),
                button -> this.minecraft.gui.setScreen(parent)
        ).bounds(centerX + 5, this.height - 52, 100, 20).build());
    }

    private void saveSettings() {
        instance.setName(nameField.getValue().trim());

        try {
            int port = Integer.parseInt(portField.getValue().trim());
            if (port > 0 && port < 65536) {
                instance.setPort(port);
            }
        } catch (NumberFormatException ignored) {}

        instance.setRamMB(selectedRam);
        instance.setMaxPlayers(selectedSlots);

        try {
            instance.save();
            ServerManagerMod.LOGGER.info("Saved settings for instance: {}", instance.getName());
        } catch (Exception e) {
            ServerManagerMod.LOGGER.error("Failed to save instance settings", e);
        }

        this.minecraft.gui.setScreen(parent);
    }

    private void deleteServer() {
        if (parent instanceof ServerSelectScreen selectScreen) {
            selectScreen.deleteServer(instance);
        }
        this.minecraft.gui.setScreen(parent);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);

        // Title
        context.centeredText(this.font, this.title, this.width / 2, 15, 0xFFFFFFFF);

        // Server info subtitle
        String info = instance.getType().getDisplayName() + " " + instance.getMcVersion();
        context.centeredText(this.font, info, this.width / 2, 30, 0xFFAAAAAA);

        // Labels sit to the left of the (left-column) input fields.
        int centerX = this.width / 2;
        int totalWidth = FIELD_WIDTH * 2 + COLUMN_GAP;
        int leftX = centerX - totalWidth / 2;
        int labelX = leftX - 90;

        context.text(this.font, Component.translatable("servermanager.label.name"), labelX, START_Y + 6, 0xFFAAAAAA);
        context.text(this.font, Component.translatable("servermanager.label.port"), labelX, START_Y + ROW_SPACING + 6, 0xFFAAAAAA);
        context.text(this.font, Component.translatable("servermanager.label.ram"), labelX, START_Y + ROW_SPACING * 2 + 6, 0xFFAAAAAA);
        context.text(this.font, Component.translatable("servermanager.label.slots"), labelX, START_Y + ROW_SPACING * 3 + 6, 0xFFAAAAAA);

        // Render text fields
        this.nameField.extractRenderState(context, mouseX, mouseY, delta);
        this.portField.extractRenderState(context, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }
}