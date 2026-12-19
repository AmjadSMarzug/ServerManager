package com.servermanager.client.gui;

import com.servermanager.ServerManagerMod;
import com.servermanager.config.ServerInstance;
import com.mojang.blaze3d.platform.InputConstants;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class FileListScreen extends Screen {
    private final Screen parent;
    private final ServerInstance instance;
    private final Path currentPath;

    private FileListWidget fileList;
    private Button deleteButton;
    private Button editButton;

    // Input mode for creating/renaming files/folders
    private boolean isCreating = false;
    private boolean creatingFolder = false;
    private boolean isRenaming = false;
    private Path renamingPath = null;
    private EditBox nameInput;

    public FileListScreen(Screen parent, ServerInstance instance) {
        this(parent, instance, instance.getInstancePath());
    }

    public FileListScreen(Screen parent, ServerInstance instance, Path currentPath) {
        super(Component.translatable("servermanager.files.title"));
        this.parent = parent;
        this.instance = instance;
        this.currentPath = currentPath;
    }

    @Override
    protected void init() {
        int listWidth = this.width - 40;
        int listHeight = this.height - 95;  // More space for button area

        this.fileList = new FileListWidget(this.minecraft, listWidth, listHeight, 50, 24);
        this.fileList.setX(20);
        this.addWidget(this.fileList);

        refreshFileList();

        // Back button (top-left with arrow)
        Path instanceRoot = instance.getInstancePath();
        boolean canGoUp = !currentPath.equals(instanceRoot) && currentPath.startsWith(instanceRoot);

        this.addRenderableWidget(Button.builder(
                Component.literal("← " + Component.translatable("servermanager.button.back").getString()),
                button -> {
                    if (canGoUp) {
                        // Go to parent folder
                        this.minecraft.gui.setScreen(new FileListScreen(parent, instance, currentPath.getParent()));
                    } else {
                        // At root - go back to parent screen
                        this.minecraft.gui.setScreen(parent);
                    }
                }
        ).bounds(10, 5, 80, 20).build());

        // Button row at bottom
        int buttonY = this.height - 30;
        int buttonWidth = 60;
        int spacing = 4;
        int totalWidth = buttonWidth * 5 + spacing * 4;
        int startX = (this.width - totalWidth) / 2;

        // + File button
        this.addRenderableWidget(Button.builder(
                Component.translatable("servermanager.files.new_file"),
                button -> startCreateFile()
        ).bounds(startX, buttonY, buttonWidth, 20).build());

        // + Folder button
        this.addRenderableWidget(Button.builder(
                Component.translatable("servermanager.files.new_folder"),
                button -> startCreateFolder()
        ).bounds(startX + buttonWidth + spacing, buttonY, buttonWidth, 20).build());

        // Rename button
        this.addRenderableWidget(Button.builder(
                Component.translatable("servermanager.files.rename"),
                button -> startRename()
        ).bounds(startX + (buttonWidth + spacing) * 2, buttonY, buttonWidth, 20).build());

        // Edit button
        this.editButton = Button.builder(
                Component.translatable("servermanager.files.edit"),
                button -> openSelectedFile()
        ).bounds(startX + (buttonWidth + spacing) * 3, buttonY, buttonWidth, 20).build();
        this.addRenderableWidget(this.editButton);

        // Delete button
        this.deleteButton = Button.builder(
                Component.translatable("servermanager.button.delete"),
                button -> deleteSelected()
        ).bounds(startX + (buttonWidth + spacing) * 4, buttonY, buttonWidth, 20).build();
        this.addRenderableWidget(this.deleteButton);

        // Name input field (hidden initially)
        this.nameInput = new EditBox(this.font, this.width / 2 - 100, this.height / 2 - 10, 200, 20, Component.literal("Name"));
        this.nameInput.setMaxLength(64);
        this.nameInput.setVisible(false);
    }

    private void refreshFileList() {
        fileList.clearFileEntries();

        if (!Files.exists(currentPath)) {
            return;
        }

        List<Path> entries = new ArrayList<>();
        try (Stream<Path> stream = Files.list(currentPath)) {
            stream.forEach(entries::add);
        } catch (IOException e) {
            return;
        }

        // Sort: directories first, then files, alphabetically
        entries.sort(Comparator
                .comparing((Path p) -> !Files.isDirectory(p))
                .thenComparing(p -> p.getFileName().toString().toLowerCase()));

        for (Path path : entries) {
            fileList.addEntry(new FileListWidget.FileEntry(path, this));
        }
    }

    private void openSelectedFile() {
        FileListWidget.FileEntry entry = fileList.getSelected();
        if (entry == null) return;
        openEntry(entry);
    }

    void openEntry(FileListWidget.FileEntry entry) {
        Path path = entry.getPath();
        if (Files.isDirectory(path)) {
            // Navigate into directory
            this.minecraft.gui.setScreen(new FileListScreen(parent, instance, path));
        } else if (isEditableFile(path)) {
            // Open in editor
            this.minecraft.gui.setScreen(new ConfigEditorScreen(this, path));
        }
    }

    private void startCreateFile() {
        isCreating = true;
        creatingFolder = false;
        nameInput.setValue("new_file.txt");
        nameInput.setVisible(true);
        nameInput.setFocused(true);
        this.addWidget(nameInput);
    }

    private void startCreateFolder() {
        isCreating = true;
        creatingFolder = true;
        nameInput.setValue("new_folder");
        nameInput.setVisible(true);
        nameInput.setFocused(true);
        this.addWidget(nameInput);
    }

    private void startRename() {
        FileListWidget.FileEntry entry = fileList.getSelected();
        if (entry == null) return;

        isCreating = true;
        isRenaming = true;
        renamingPath = entry.getPath();
        nameInput.setValue(renamingPath.getFileName().toString());
        nameInput.setVisible(true);
        nameInput.setFocused(true);
        this.addWidget(nameInput);
    }

    private void confirmCreate() {
        String name = nameInput.getValue().trim();
        if (name.isEmpty()) {
            cancelCreate();
            return;
        }

        try {
            if (isRenaming && renamingPath != null) {
                // Rename existing file/folder
                Path newPath = renamingPath.getParent().resolve(name);
                Files.move(renamingPath, newPath);
                ServerManagerMod.LOGGER.info("Renamed: {} -> {}", renamingPath, newPath);
            } else if (creatingFolder) {
                Path newPath = currentPath.resolve(name);
                Files.createDirectories(newPath);
                ServerManagerMod.LOGGER.info("Created folder: {}", newPath);
            } else {
                Path newPath = currentPath.resolve(name);
                Files.createFile(newPath);
                ServerManagerMod.LOGGER.info("Created file: {}", newPath);
            }
            refreshFileList();
        } catch (IOException e) {
            ServerManagerMod.LOGGER.error("Failed to complete operation", e);
        }
        cancelCreate();
    }

    private void cancelCreate() {
        isCreating = false;
        isRenaming = false;
        renamingPath = null;
        creatingFolder = false;
        nameInput.setVisible(false);
        this.removeWidget(nameInput);
    }

    private void deleteSelected() {
        FileListWidget.FileEntry entry = fileList.getSelected();
        if (entry == null) return;

        Path path = entry.getPath();
        String name = path.getFileName().toString();
        boolean isDir = Files.isDirectory(path);

        this.minecraft.gui.setScreen(new ConfirmScreen(
            confirmed -> {
                if (confirmed) {
                    try {
                        if (isDir) {
                            deleteDirectoryRecursively(path);
                        } else {
                            Files.delete(path);
                        }
                        ServerManagerMod.LOGGER.info("Deleted: {}", path);
                        refreshFileList();
                    } catch (IOException e) {
                        ServerManagerMod.LOGGER.error("Failed to delete: {}", path, e);
                    }
                }
                this.minecraft.gui.setScreen(this);
            },
            Component.translatable(isDir ? "servermanager.confirm.delete_folder" : "servermanager.confirm.delete_file"),
            Component.translatable("servermanager.confirm.delete_message", name)
        ));
    }

    private void deleteDirectoryRecursively(Path dir) throws IOException {
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder())
                .forEach(path -> {
                    try {
                        Files.delete(path);
                    } catch (IOException e) {
                        ServerManagerMod.LOGGER.error("Failed to delete: {}", path, e);
                    }
                });
        }
    }

    boolean isEditableFile(Path path) {
        String name = path.getFileName().toString().toLowerCase();
        return name.endsWith(".properties") ||
               name.endsWith(".yml") ||
               name.endsWith(".yaml") ||
               name.endsWith(".json") ||
               name.endsWith(".toml") ||
               name.endsWith(".txt") ||
               name.endsWith(".conf") ||
               name.endsWith(".cfg");
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean handled) {
        if (isCreating) {
            // Nur Input-Feld-Klicks verarbeiten wenn Modal offen
            if (nameInput.isMouseOver(click.x(), click.y())) {
                nameInput.setFocused(true);
                return nameInput.mouseClicked(click, handled);
            }
            return true;  // Alle anderen Klicks blockieren
        }
        return super.mouseClicked(click, handled);
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        if (isCreating) {
            if (input.key() == InputConstants.KEY_RETURN || input.key() == InputConstants.KEY_NUMPADENTER) {
                confirmCreate();
                return true;
            }
            if (input.key() == InputConstants.KEY_ESCAPE) {
                cancelCreate();
                return true;
            }
            // Forward all other key events to the text field
            return nameInput.keyPressed(input);
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean charTyped(CharacterEvent input) {
        if (isCreating) {
            return nameInput.charTyped(input);
        }
        return super.charTyped(input);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent click, double deltaX, double deltaY) {
        if (isCreating) {
            return nameInput.mouseDragged(click, deltaX, deltaY);
        }
        return super.mouseDragged(click, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
        if (isCreating) {
            return nameInput.mouseReleased(click);
        }
        return super.mouseReleased(click);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);

        // Title
        context.centeredText(this.font, this.title, this.width / 2, 10, 0xFFFFFFFF);

        // Current path
        Path instanceRoot = instance.getInstancePath();
        String relativePath = instanceRoot.relativize(currentPath).toString();
        if (relativePath.isEmpty()) relativePath = "/";
        context.centeredText(this.font, relativePath, this.width / 2, 25, 0xFFAAAAAA);

        // Render file list
        this.fileList.extractRenderState(context, mouseX, mouseY, delta);

        // Draw create dialog overlay
        if (isCreating) {
            // Dark overlay
            context.fill(0, 0, this.width, this.height, 0xAA000000);

            // Dialog box
            int dialogWidth = 240;
            int dialogHeight = 80;
            int dialogX = (this.width - dialogWidth) / 2;
            int dialogY = (this.height - dialogHeight) / 2;

            context.fill(dialogX, dialogY, dialogX + dialogWidth, dialogY + dialogHeight, 0xFF2A2A2A);
            context.fill(dialogX + 1, dialogY + 1, dialogX + dialogWidth - 1, dialogY + dialogHeight - 1, 0xFF1A1A1A);

            // Title
            String titleKey = isRenaming ? "servermanager.dialog.rename" : (creatingFolder ? "servermanager.dialog.create_folder" : "servermanager.dialog.create_file");
            context.centeredText(this.font, Component.translatable(titleKey), this.width / 2, dialogY + 10, 0xFFFFFFFF);

            // Hint
            context.centeredText(this.font, Component.translatable("servermanager.dialog.hint"),
                    this.width / 2, dialogY + dialogHeight - 15, 0xFF666666);

            // Render input field
            this.nameInput.extractRenderState(context, mouseX, mouseY, delta);
        }
    }

    @Override
    public void onClose() {
        if (isCreating) {
            cancelCreate();
            return;
        }
        this.minecraft.gui.setScreen(parent);
    }

    public static class FileListWidget extends ObjectSelectionList<FileListWidget.FileEntry> {

        public FileListWidget(Minecraft client, int width, int height, int y, int itemHeight) {
            super(client, width, height, y, itemHeight);
        }

        public void clearFileEntries() {
            super.clearEntries();
        }

        @Override
        public int addEntry(FileEntry entry) {
            return super.addEntry(entry);
        }

        @Override
        public int getRowWidth() {
            return this.width - 20;
        }

        public static class FileEntry extends ObjectSelectionList.Entry<FileEntry> {
            private final Path path;
            private final FileListScreen parent;
            private final boolean isDirectory;
            private final String displayName;
            private long lastClickTime = 0;

            public FileEntry(Path path, FileListScreen parent) {
                this.path = path;
                this.parent = parent;
                this.isDirectory = Files.isDirectory(path);
                this.displayName = path.getFileName().toString();
            }

            @Override
            public boolean mouseClicked(MouseButtonEvent click, boolean handled) {
                if (click.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                    long now = System.currentTimeMillis();
                    if (now - lastClickTime < 250) {
                        // Double click - open file/folder
                        parent.openEntry(this);
                    }
                    lastClickTime = now;
                }
                return super.mouseClicked(click, handled);
            }

            public Path getPath() {
                return path;
            }

            @Override
            public void extractContent(GuiGraphicsExtractor context, int mouseX, int mouseY, boolean hovered, float deltaTicks) {
                Minecraft client = Minecraft.getInstance();

                int x = this.getContentX();
                int y = this.getContentY();

                // Icon/prefix
                String prefix = isDirectory ? "[D] " : "    ";
                int color = isDirectory ? 0xFFFFFF55 : 0xFFFFFFFF;

                // Check if editable
                if (!isDirectory && !parent.isEditableFile(path)) {
                    color = 0xFF888888;
                }

                context.text(client.font, prefix + displayName, x, y + 4, color);

                // File size for files
                if (!isDirectory) {
                    try {
                        long size = Files.size(path);
                        String sizeStr = formatFileSize(size);
                        int sizeX = x + parent.fileList.getRowWidth() - client.font.width(sizeStr) - 10;
                        context.text(client.font, sizeStr, sizeX, y + 4, 0xFF888888);
                    } catch (IOException ignored) {}
                }
            }

            private String formatFileSize(long bytes) {
                if (bytes < 1024) return bytes + " B";
                if (bytes < 1024 * 1024) return (bytes / 1024) + " KB";
                return (bytes / (1024 * 1024)) + " MB";
            }

            @Override
            public Component getNarration() {
                return Component.literal(displayName);
            }

            // mouseClicked is handled by the parent list widget
        }
    }
}
