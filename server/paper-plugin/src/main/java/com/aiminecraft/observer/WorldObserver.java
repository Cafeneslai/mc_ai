package com.aiminecraft.observer;

import com.aiminecraft.bot.BotPlayer;
import com.aiminecraft.network.BrainWebSocketClient;
import com.google.gson.JsonObject;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

/**
 * WorldObserver — Periodically captures the world state and sends it to the Brain.
 *
 * Runs on Bukkit's synchronous scheduler (main thread) since most
 * Bukkit API calls require the main thread.
 */
public class WorldObserver {

    private final JavaPlugin plugin;
    private final BotPlayer botPlayer;
    private BukkitTask observeTask;

    // Observation radius (configurable)
    private int entityRadius = 16;
    private int blockRadius = 8;

    public WorldObserver(JavaPlugin plugin, BotPlayer botPlayer) {
        this.plugin = plugin;
        this.botPlayer = botPlayer;
    }

    /**
     * Start observing the world at the given interval.
     *
     * @param intervalTicks Ticks between observations (20 ticks = 1 second)
     * @param wsClient      WebSocket client to send world state to
     */
    public void start(int intervalTicks, BrainWebSocketClient wsClient) {
        if (observeTask != null) {
            plugin.getLogger().warning("Observer already running!");
            return;
        }

        observeTask = plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            try {
                if (!botPlayer.isSpawned()) return;
                if (!wsClient.isConnected()) return;

                Player bukkitPlayer = botPlayer.getBukkitPlayer();
                if (bukkitPlayer == null) return;

                // Capture world state on the main thread
                JsonObject worldState = WorldState.capture(bukkitPlayer, entityRadius, blockRadius);

                // Send to brain asynchronously
                plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
                    wsClient.sendWorldState(worldState);
                });

            } catch (Exception e) {
                plugin.getLogger().warning("Observer error: " + e.getMessage());
            }
        }, 40L, intervalTicks); // 40 tick initial delay (2 seconds)

        plugin.getLogger().info("Observer started — interval: " + (intervalTicks / 20) + "s, " +
                "entity radius: " + entityRadius + ", block radius: " + blockRadius);
    }

    /**
     * Stop observing.
     */
    public void stop() {
        if (observeTask != null) {
            observeTask.cancel();
            observeTask = null;
            plugin.getLogger().info("Observer stopped");
        }
    }

    public void setEntityRadius(int radius) {
        this.entityRadius = radius;
    }

    public void setBlockRadius(int radius) {
        this.blockRadius = radius;
    }
}
