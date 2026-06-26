package com.aiminecraft.executor.tools;

import com.aiminecraft.bot.BotPlayer;
import com.google.gson.JsonObject;
import org.bukkit.Location;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * MineTool — Break a block at a specific position.
 *
 * Parameters:
 *   - x, y, z: Block position to mine
 */
public class MineTool implements Tool {

    private final JavaPlugin plugin;
    private final BotPlayer bot;

    public MineTool(JavaPlugin plugin, BotPlayer bot) {
        this.plugin = plugin;
        this.bot = bot;
    }

    @Override
    public boolean execute(JsonObject params) {
        if (!params.has("x") || !params.has("y") || !params.has("z")) {
            // If no coordinates, mine the block the bot is looking at
            Location loc = bot.getLocation();
            // Mine block in front of bot at eye level
            Location target = loc.clone().add(loc.getDirection().multiply(2));
            int x = target.getBlockX();
            int y = target.getBlockY();
            int z = target.getBlockZ();

            plugin.getLogger().info("  → Mining block at (" + x + ", " + y + ", " + z + ")");
            return bot.breakBlock(x, y, z);
        }

        int x = params.get("x").getAsInt();
        int y = params.get("y").getAsInt();
        int z = params.get("z").getAsInt();

        plugin.getLogger().info("  → Mining block at (" + x + ", " + y + ", " + z + ")");
        return bot.breakBlock(x, y, z);
    }
}
