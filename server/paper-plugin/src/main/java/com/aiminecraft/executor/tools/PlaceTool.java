package com.aiminecraft.executor.tools;

import com.aiminecraft.bot.BotPlayer;
import com.google.gson.JsonObject;
import org.bukkit.Material;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * PlaceTool — Place a block from inventory at a position.
 *
 * Parameters:
 *   - x, y, z: Block position to place at
 *   - block_type: Material name (e.g. "OAK_PLANKS", "COBBLESTONE")
 */
public class PlaceTool implements Tool {

    private final JavaPlugin plugin;
    private final BotPlayer bot;

    public PlaceTool(JavaPlugin plugin, BotPlayer bot) {
        this.plugin = plugin;
        this.bot = bot;
    }

    @Override
    public boolean execute(JsonObject params) {
        if (!params.has("x") || !params.has("y") || !params.has("z")) {
            plugin.getLogger().warning("  → PlaceTool: missing x, y, z coordinates");
            return false;
        }

        if (!params.has("block_type")) {
            plugin.getLogger().warning("  → PlaceTool: missing block_type");
            return false;
        }

        int x = params.get("x").getAsInt();
        int y = params.get("y").getAsInt();
        int z = params.get("z").getAsInt();
        String blockType = params.get("block_type").getAsString().toUpperCase();

        try {
            Material material = Material.valueOf(blockType);
            plugin.getLogger().info("  → Placing " + material.name() + " at (" + x + ", " + y + ", " + z + ")");
            return bot.placeBlock(x, y, z, material);
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("  → Unknown material: " + blockType);
            return false;
        }
    }
}
