package com.servermanager.client.gui;

import com.servermanager.ServerManagerMod;
import com.servermanager.config.ServerInstance;
import com.servermanager.download.PaperAPI;
import com.servermanager.download.PurpurAPI;
import com.servermanager.server.ServerType;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class CreateServerScreen extends Screen {
    private final Screen parent;

    private EditBox nameField;
    private ServerType selectedType = ServerType.PAPER;
    private String selectedVersion = "1.21.11";
    private int selectedRam = 2048;
    private int selectedSlots = 20;
    private List<String> availableVersions;
    private boolean userSelectedVersion = false;

    // Server type buttons
    private Button paperButton;
    private Button purpurButton;
    private Button foliaButton;
    private Button versionButton;

    public CreateServerScreen(Screen parent) {
        super(Component.translatable("servermanager.screen.create_server"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int startY = 50;
        int fieldWidth = 200;
        int spacing = 30;

        // Name field
        this.nameField = new EditBox(this.font, centerX - fieldWidth / 2, startY, fieldWidth, 20, Component.translatable("servermanager.label.name"));
        this.nameField.setValue("My Server");
        this.nameField.setMaxLength(32);
        this.addWidget(this.nameField);

        // Server type buttons (3 buttons side by side)
        int typeButtonWidth = 64;
        int typeButtonSpacing = 4;
        int totalTypeWidth = typeButtonWidth * 3 + typeButtonSpacing * 2;
        int typeStartX = centerX - totalTypeWidth / 2;

        this.paperButton = Button.builder(
                Component.literal("Paper"),
                button -> selectServerType(ServerType.PAPER)
        ).bounds(typeStartX, startY + spacing, typeButtonWidth, 20).build();
        this.addRenderableWidget(this.paperButton);

        this.purpurButton = Button.builder(
                Component.literal("Purpur"),
                button -> selectServerType(ServerType.PURPUR)
        ).bounds(typeStartX + typeButtonWidth + typeButtonSpacing, startY + spacing, typeButtonWidth, 20).build();
        this.addRenderableWidget(this.purpurButton);

        this.foliaButton = Button.builder(
                Component.literal("Folia"),
                button -> selectServerType(ServerType.FOLIA)
        ).bounds(typeStartX + (typeButtonWidth + typeButtonSpacing) * 2, startY + spacing, typeButtonWidth, 20).build();
        this.addRenderableWidget(this.foliaButton);

        // Load versions
        loadVersions();

        // Version selector (click to open version list)
        this.versionButton = Button.builder(
                Component.literal(selectedVersion),
                button -> openVersionSelector()
        ).bounds(centerX - fieldWidth / 2, startY + spacing * 2, fieldWidth, 20).build();
        this.addRenderableWidget(this.versionButton);

        // RAM slider
        this.addRenderableWidget(new AbstractSliderButton(centerX - fieldWidth / 2, startY + spacing * 3, fieldWidth, 20,
                Component.literal("RAM: " + selectedRam + " MB"), (selectedRam - 512) / 7680.0) {
            @Override
            protected void updateMessage() {
                selectedRam = 512 + (int) (this.value * 7680);
                selectedRam = (selectedRam / 256) * 256; // Round to 256MB
                this.setMessage(Component.literal("RAM: " + selectedRam + " MB"));
            }

            @Override
            protected void applyValue() {
                selectedRam = 512 + (int) (this.value * 7680);
                selectedRam = (selectedRam / 256) * 256;
            }
        });

        // Slots slider (1-100 players)
        this.addRenderableWidget(new AbstractSliderButton(centerX - fieldWidth / 2, startY + spacing * 4, fieldWidth, 20,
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

        // Create button
        this.addRenderableWidget(Button.builder(
                Component.translatable("servermanager.button.create"),
                button -> createServer()
        ).bounds(centerX - 105, this.height - 52, 100, 20).build());

        // Cancel button
        this.addRenderableWidget(Button.builder(
                Component.translatable("servermanager.button.back"),
                button -> this.minecraft.gui.setScreen(parent)
        ).bounds(centerX + 5, this.height - 52, 100, 20).build());
    }

    private void loadVersions() {
        CompletableFuture.runAsync(() -> {
            try {
                if (selectedType.hasApi()) {
                    availableVersions = switch (selectedType) {
                        case PAPER, FOLIA -> PaperAPI.getVersions(selectedType);
                        case PURPUR -> PurpurAPI.getVersions();
                        default -> List.of("1.21.11");
                    };
                    if (!availableVersions.isEmpty()) {
                        // Only default to the newest version if the user hasn't
                        // explicitly picked one themselves - otherwise this async
                        // load can finish after the user's choice and silently
                        // revert it back to "latest".
                        if (!userSelectedVersion) {
                            selectedVersion = availableVersions.get(0);
                            // Update button on main thread
                            if (minecraft != null) {
                                minecraft.execute(() -> {
                                    if (versionButton != null) {
                                        versionButton.setMessage(Component.literal(selectedVersion));
                                    }
                                });
                            }
                        }
                    }
                }
            } catch (Exception e) {
                ServerManagerMod.LOGGER.error("Failed to load versions", e);
                availableVersions = List.of("1.21.11", "1.21.10", "1.21.4", "1.21.1");
                selectedVersion = "1.21.11";
            }
        });
    }

    private void selectServerType(ServerType type) {
        if (selectedType != type) {
            selectedType = type;
            userSelectedVersion = false; // available versions differ per type, reset to "latest"
            loadVersions();
        }
    }

    private void openVersionSelector() {
        if (availableVersions != null && !availableVersions.isEmpty()) {
            this.minecraft.gui.setScreen(new VersionSelectScreen(this, availableVersions, selectedVersion,
                version -> {
                    selectedVersion = version;
                    userSelectedVersion = true;
                    versionButton.setMessage(Component.literal(selectedVersion));
                }
            ));
        }
    }

    private void createServer() {
        String name = nameField.getValue().trim();
        if (name.isEmpty()) {
            name = "My Server";
        }

        ServerInstance instance = ServerManagerMod.getInstance().getServerManager()
                .createInstance(name, selectedType, selectedVersion);

        if (instance != null) {
            instance.setRamMB(selectedRam);
            instance.setMaxPlayers(selectedSlots);
            try {
                instance.save();
            } catch (Exception e) {
                ServerManagerMod.LOGGER.error("Failed to save instance", e);
            }

            // Create new ServerSelectScreen and automatically start the server
            Screen grandParent = parent instanceof ServerSelectScreen sss ? sss.getParent() : parent;
            ServerSelectScreen selectScreen = new ServerSelectScreen(grandParent);
            this.minecraft.gui.setScreen(selectScreen);
            selectScreen.startServer(instance);
        } else {
            // Fallback if instance creation failed
            Screen grandParent = parent instanceof ServerSelectScreen sss ? sss.getParent() : parent;
            this.minecraft.gui.setScreen(new ServerSelectScreen(grandParent));
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);

        // Title
        context.centeredText(this.font, this.title, this.width / 2, 15, 0xFFFFFFFF);

        // Labels (positioned to left of fields with proper spacing)
        int centerX = this.width / 2;
        int fieldWidth = 200;
        int labelX = centerX - fieldWidth / 2 - 120;
        int startY = 50;
        int spacing = 30;

        context.text(this.font, Component.translatable("servermanager.label.name"), labelX, startY + 6, 0xFFAAAAAA);
        context.text(this.font, Component.translatable("servermanager.label.type"), labelX, startY + spacing + 6, 0xFFAAAAAA);
        context.text(this.font, Component.translatable("servermanager.label.version"), labelX, startY + spacing * 2 + 6, 0xFFAAAAAA);
        context.text(this.font, Component.translatable("servermanager.label.ram"), labelX, startY + spacing * 3 + 6, 0xFFAAAAAA);
        context.text(this.font, Component.translatable("servermanager.label.slots"), labelX, startY + spacing * 4 + 6, 0xFFAAAAAA);

        // Draw selection indicator around selected server type button
        Button selectedButton = switch (selectedType) {
            case PAPER -> paperButton;
            case PURPUR -> purpurButton;
            case FOLIA -> foliaButton;
            default -> null;
        };

        if (selectedButton != null) {
            int bx = selectedButton.getX() - 2;
            int by = selectedButton.getY() - 2;
            int bw = selectedButton.getWidth() + 4;
            int bh = selectedButton.getHeight() + 4;
            // Draw green border
            context.fill(bx, by, bx + bw, by + 1, 0xFF55FF55);  // Top
            context.fill(bx, by + bh - 1, bx + bw, by + bh, 0xFF55FF55);  // Bottom
            context.fill(bx, by, bx + 1, by + bh, 0xFF55FF55);  // Left
            context.fill(bx + bw - 1, by, bx + bw, by + bh, 0xFF55FF55);  // Right
        }

        // Render name field
        this.nameField.extractRenderState(context, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }
}