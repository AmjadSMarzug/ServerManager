package com.servermanager;

import com.servermanager.config.ModConfig;
import com.servermanager.server.ServerManager;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.nio.file.Paths;

public class ServerManagerMod implements ModInitializer {
    public static final String MOD_ID = "servermanager";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static ServerManagerMod instance;
    private ModConfig config;
    private ServerManager serverManager;
    private Path dataPath;

    @Override
    public void onInitialize() {
        instance = this;
        LOGGER.info("ServerManager initializing...");

        // Setup data directory
        dataPath = Paths.get(System.getProperty("user.dir"), "servermanager");

        // Load config
        config = ModConfig.load(dataPath.resolve("config.json"));

        // Initialize server manager
        serverManager = new ServerManager(dataPath.resolve("instances"));

        // Add shutdown hook to stop all servers when game closes
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            LOGGER.info("Shutting down ServerManager...");
            if (serverManager != null) {
                serverManager.stopAllServers();
            }
        }, "ServerManager-Shutdown"));

        LOGGER.info("ServerManager initialized! Data path: {}", dataPath);
    }

    public static ServerManagerMod getInstance() {
        return instance;
    }

    public ModConfig getConfig() {
        return config;
    }

    public ServerManager getServerManager() {
        return serverManager;
    }

    public Path getDataPath() {
        return dataPath;
    }
}
