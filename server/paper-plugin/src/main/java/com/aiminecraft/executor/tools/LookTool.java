package com.aiminecraft.executor.tools;

import com.aiminecraft.bot.BotPlayer;
import com.google.gson.JsonObject;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * LookTool — Make the bot look in a direction or at a position.
 *
 * Parameters:
 *   - direction: NORTH/SOUTH/EAST/WEST/UP/DOWN
 */
public class LookTool implements Tool {

    private final JavaPlugin plugin;
    private final BotPlayer bot;

    public LookTool(JavaPlugin plugin, BotPlayer bot) {
        this.plugin = plugin;
        this.bot = bot;
    }

    @Override
    public boolean execute(JsonObject params) {
        if (!params.has("direction")) {
            plugin.getLogger().warning("  → LookTool: missing direction");
            return false;
        }

        String direction = params.get("direction").getAsString();
        plugin.getLogger().info("  → Looking " + direction);
        bot.look(direction);
        return true;
    }
}
