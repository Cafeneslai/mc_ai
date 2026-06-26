package com.aiminecraft;

import com.aiminecraft.bot.BotPlayer;
import com.aiminecraft.executor.ActionExecutor;
import com.aiminecraft.network.BrainWebSocketClient;
import com.aiminecraft.observer.WorldObserver;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.logging.Level;

/**
 * Minecraft Autonomous AI — Main Plugin
 *
 * This plugin creates an AI player that lives inside Minecraft.
 * It observes the world, thinks through a local LLM (Ollama),
 * and acts autonomously — like a real player.
 */
public class AIMinecraftPlugin extends JavaPlugin {

    private BotPlayer botPlayer;
    private WorldObserver observer;
    private ActionExecutor executor;
    private BrainWebSocketClient wsClient;

    private boolean isRunning = false;

    // Configuration
    private String brainHost;
    private int brainPort;
    private String botName;
    private int observeIntervalTicks;

    @Override
    public void onEnable() {
        // Save default config
        saveDefaultConfig();

        // Load configuration
        loadPluginConfig();

        getLogger().info("=========================================");
        getLogger().info("  Minecraft Autonomous AI — Plugin");
        getLogger().info("=========================================");
        getLogger().info("  Bot Name: " + botName);
        getLogger().info("  Brain:    ws://" + brainHost + ":" + brainPort + "/ws");
        getLogger().info("=========================================");
        getLogger().info("Use /ai spawn to create the AI player");
    }

    @Override
    public void onDisable() {
        stopAI();
        if (botPlayer != null) {
            botPlayer.despawn();
            botPlayer = null;
        }
        getLogger().info("AI Plugin disabled");
    }

    private void loadPluginConfig() {
        brainHost = getConfig().getString("brain.host", "localhost");
        brainPort = getConfig().getInt("brain.port", 8765);
        botName = getConfig().getString("bot.name", "AIBot");
        int observeIntervalSeconds = getConfig().getInt("bot.observe-interval", 2);
        observeIntervalTicks = observeIntervalSeconds * 20; // Convert to ticks
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("ai")) {
            return false;
        }

        if (args.length == 0) {
            sender.sendMessage("§6[AI] §fUsage: /ai <spawn|despawn|start|stop|status>");
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "spawn" -> handleSpawn(sender);
            case "despawn" -> handleDespawn(sender);
            case "start" -> handleStart(sender);
            case "stop" -> handleStop(sender);
            case "status" -> handleStatus(sender);
            default -> sender.sendMessage("§6[AI] §cUnknown subcommand: " + args[0]);
        }

        return true;
    }

    private void handleSpawn(CommandSender sender) {
        if (botPlayer != null) {
            sender.sendMessage("§6[AI] §eBot already spawned! Use /ai despawn first.");
            return;
        }

        // Determine spawn location
        Location spawnLoc;
        if (sender instanceof Player player) {
            spawnLoc = player.getLocation();
        } else {
            spawnLoc = Bukkit.getWorlds().get(0).getSpawnLocation();
        }

        try {
            botPlayer = new BotPlayer(this, botName, spawnLoc);
            botPlayer.spawn();
            sender.sendMessage("§6[AI] §a✓ Bot '" + botName + "' spawned at " +
                    String.format("(%.0f, %.0f, %.0f)", spawnLoc.getX(), spawnLoc.getY(), spawnLoc.getZ()));
        } catch (Exception e) {
            sender.sendMessage("§6[AI] §cFailed to spawn bot: " + e.getMessage());
            getLogger().log(Level.SEVERE, "Failed to spawn bot", e);
        }
    }

    private void handleDespawn(CommandSender sender) {
        if (botPlayer == null) {
            sender.sendMessage("§6[AI] §eNo bot is spawned.");
            return;
        }

        stopAI();
        botPlayer.despawn();
        botPlayer = null;
        sender.sendMessage("§6[AI] §a✓ Bot despawned.");
    }

    private void handleStart(CommandSender sender) {
        if (botPlayer == null) {
            sender.sendMessage("§6[AI] §eSpawn the bot first! Use /ai spawn");
            return;
        }

        if (isRunning) {
            sender.sendMessage("§6[AI] §eAI is already running.");
            return;
        }

        startAI();
        sender.sendMessage("§6[AI] §a✓ AI brain started — connecting to ws://" + brainHost + ":" + brainPort + "/ws");
    }

    private void handleStop(CommandSender sender) {
        if (!isRunning) {
            sender.sendMessage("§6[AI] §eAI is not running.");
            return;
        }

        stopAI();
        sender.sendMessage("§6[AI] §a✓ AI brain stopped.");
    }

    private void handleStatus(CommandSender sender) {
        sender.sendMessage("§6[AI] §f=== Status ===");
        sender.sendMessage("§6[AI] §fBot spawned: " + (botPlayer != null ? "§aYes" : "§cNo"));
        sender.sendMessage("§6[AI] §fAI running: " + (isRunning ? "§aYes" : "§cNo"));

        if (botPlayer != null) {
            Location loc = botPlayer.getLocation();
            sender.sendMessage("§6[AI] §fPosition: " +
                    String.format("§b(%.0f, %.0f, %.0f)", loc.getX(), loc.getY(), loc.getZ()));
            sender.sendMessage("§6[AI] §fHealth: §c" + String.format("%.1f", botPlayer.getHealth()));
            sender.sendMessage("§6[AI] §fHunger: §e" + botPlayer.getFoodLevel());
        }

        if (wsClient != null) {
            sender.sendMessage("§6[AI] §fBrain connected: " + (wsClient.isConnected() ? "§aYes" : "§cNo"));
        }
    }

    private void startAI() {
        // Create components
        observer = new WorldObserver(this, botPlayer);
        executor = new ActionExecutor(this, botPlayer);

        // Connect to brain
        String wsUrl = "ws://" + brainHost + ":" + brainPort + "/ws";
        wsClient = new BrainWebSocketClient(this, wsUrl, executor);
        wsClient.connect();

        // Start observation loop
        observer.start(observeIntervalTicks, wsClient);

        isRunning = true;
        getLogger().info("AI started — observing every " + (observeIntervalTicks / 20) + " seconds");
    }

    private void stopAI() {
        if (observer != null) {
            observer.stop();
            observer = null;
        }

        if (wsClient != null) {
            wsClient.disconnect();
            wsClient = null;
        }

        executor = null;
        isRunning = false;
        getLogger().info("AI stopped");
    }
}
