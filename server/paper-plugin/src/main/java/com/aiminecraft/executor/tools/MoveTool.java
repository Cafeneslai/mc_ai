package com.aiminecraft.executor.tools;

import com.aiminecraft.bot.BotPlayer;
import com.google.gson.JsonObject;
import org.bukkit.Location;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * MoveTool — Move the bot to a target location or direction.
 *
 * Parameters:
 *   - x, y, z: Target coordinates (absolute)
 *   - direction: NORTH/SOUTH/EAST/WEST/UP/DOWN
 *   - distance: Number of blocks to move in that direction
 */
public class MoveTool implements Tool {

    private final JavaPlugin plugin;
    private final BotPlayer bot;

    public MoveTool(JavaPlugin plugin, BotPlayer bot) {
        this.plugin = plugin;
        this.bot = bot;
    }

    @Override
    public boolean execute(JsonObject params) {
        // Option 1: Move to absolute coordinates
        if (params.has("x") && params.has("y") && params.has("z")) {
            double x = params.get("x").getAsDouble();
            double y = params.get("y").getAsDouble();
            double z = params.get("z").getAsDouble();

            Location target = new Location(
                    bot.getLocation().getWorld(), x, y, z
            );
            bot.moveTo(target);
            plugin.getLogger().info("  → Moving to (" + x + ", " + y + ", " + z + ")");
            return true;
        }

        // Option 2: Move in a direction
        if (params.has("direction")) {
            String direction = params.get("direction").getAsString();
            int distance = params.has("distance") ? params.get("distance").getAsInt() : 5;

            bot.moveDirection(direction, distance);
            plugin.getLogger().info("  → Moving " + direction + " " + distance + " blocks");
            return true;
        }

        plugin.getLogger().warning("  → MoveTool: missing parameters (need x,y,z or direction)");
        return false;
    }
}
