package com.servermanager.client.gui;

import com.servermanager.ServerManagerMod;
import com.servermanager.config.ServerInstance;
import com.servermanager.download.DownloadManager;
import com.servermanager.server.ServerManager;
import java.nio.file.Files;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ServerSelectScreen extends Screen {
    private final Screen parent;
    private ServerListWidget serverList;

    public ServerSelectScreen(Screen parent) {
        super(Component.translatable("servermanager.screen.server_select"));
        this.parent = parent;
    }

    public Screen getParent() {
        return parent;
    }

    public ServerListWidget getServerList() {
        return serverList;
    }

    @Override
    protected void init() {
        int listWidth = this.width - 50;
        int listHeight = this.height - 100;

        // Server list (increased item height for action buttons)
        this.serverList = new ServerListWidget(this.minecraft, listWidth, listHeight, 32, 42, this);
        this.serverList.setX(25);
        this.addWidget(this.serverList);

        // Refresh list
        refreshServerList();

        // Buttons at bottom (only Create and Back - other actions are in server entries)
        int buttonY = this.height - 52;
        int buttonWidth = 100;
        int spacing = 10;
        int totalWidth = buttonWidth * 2 + spacing;
        int startX = (this.width - totalWidth) / 2;

        // Create new server button
        this.addRenderableWidget(Button.builder(
                Component.translatable("servermanager.button.create"),
                button -> this.minecraft.gui.setScreen(new CreateServerScreen(this))
        ).bounds(startX, buttonY, buttonWidth, 20).build());

        // Back button
        this.addRenderableWidget(Button.builder(
                Component.translatable("servermanager.button.back"),
                button -> this.minecraft.gui.setScreen(parent)
        ).bounds(startX + buttonWidth + spacing, buttonY, buttonWidth, 20).build());
    }

    public void refreshServerList() {
        // Save current selection
        String selectedId = null;
        ServerListWidget.ServerEntry currentSelected = serverList.getSelected();
        if (currentSelected != null) {
            selectedId = currentSelected.getInstance().getId();
        }

        serverList.clear();
        List<ServerInstance> instances = ServerManagerMod.getInstance().getServerManager().getInstances();
        int index = 0;
        for (ServerInstance instance : instances) {
            ServerListWidget.ServerEntry entry = new ServerListWidget.ServerEntry(instance, this);
            entry.setIndex(index);
            serverList.addEntry(entry);

            // Restore selection
            if (selectedId != null && instance.getId().equals(selectedId)) {
                serverList.setSelected(entry);
            }
            index++;
        }
    }

    public void startServer(ServerInstance instance) {
        ServerManager manager = ServerManagerMod.getInstance().getServerManager();

        // If already starting, ignore click
        if (instance.getStatus() == ServerInstance.ServerStatus.STARTING) {
            return;
        }

        if (manager.isRunning(instance.getId())) {
            // Already running, just connect
            connectToServer(instance);
            return;
        }

        // Check if server JAR exists
        if (!Files.exists(instance.getServerJar())) {
            // Need to download first - after download user can start manually
            this.minecraft.gui.setScreen(new DownloadProgressScreen(this, instance));
            return;
        }

        startAndConnect(instance);
    }

    private void startAndConnect(ServerInstance instance) {
        ServerManager manager = ServerManagerMod.getInstance().getServerManager();

        instance.setStatus(ServerInstance.ServerStatus.STARTING);
        refreshServerList();

        manager.startServer(instance.getId(), () -> {
            // Server is ready, connect
            if (this.minecraft != null) {
                this.minecraft.execute(() -> connectToServer(instance));
            }
        });

        // Check if start failed immediately (port in use, etc.)
        if (instance.getStatus() == ServerInstance.ServerStatus.ERROR) {
            refreshServerList();
        }
    }

    private void connectToServer(ServerInstance instance) {
        if (this.minecraft != null) {
            // Connect to localhost:port
            net.minecraft.client.multiplayer.ServerData serverInfo = new net.minecraft.client.multiplayer.ServerData(
                    instance.getName(),
                    "localhost:" + instance.getPort(),
                    net.minecraft.client.multiplayer.ServerData.Type.OTHER
            );
            net.minecraft.client.gui.screens.ConnectScreen.startConnecting(
                    this,
                    this.minecraft,
                    net.minecraft.client.multiplayer.resolver.ServerAddress.parseString(serverInfo.ip),
                    serverInfo,
                    false,
                    null
            );
        }
    }

    public void stopServer(ServerInstance instance) {
        ServerManager manager = ServerManagerMod.getInstance().getServerManager();

        if (manager.isRunning(instance.getId())) {
            manager.stopServer(instance.getId());
            refreshServerList();
        }
    }

    public void joinServer(ServerInstance instance) {
        connectToServer(instance);
    }

    public void openSettings(ServerInstance instance) {
        this.minecraft.gui.setScreen(new ServerSettingsScreen(this, instance));
    }

    public void deleteServer(ServerInstance instance) {
        ServerManagerMod.getInstance().getServerManager().deleteInstance(instance.getId());
        refreshServerList();
    }

    private int tickCounter = 0;

    @Override
    public void tick() {
        super.tick();

        // Refresh status every 60 ticks (3 seconds) to update status indicators
        tickCounter++;
        if (tickCounter >= 60) {
            tickCounter = 0;
            refreshServerList();
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);

        // Title
        context.centeredText(this.font, this.title, this.width / 2, 15, 0xFFFFFFFF);

        // Render server list
        this.serverList.extractRenderState(context, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }
}
