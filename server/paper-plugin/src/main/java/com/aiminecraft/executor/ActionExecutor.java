package com.aiminecraft.executor;

import com.aiminecraft.bot.BotPlayer;
import com.aiminecraft.executor.tools.*;
import com.google.gson.JsonObject;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;

/**
 * ActionExecutor — Dispatches AI actions to the appropriate tool.
 *
 * Receives JSON action commands from the Brain and routes them
 * to individual tool implementations that manipulate the BotPlayer.
 */
public class ActionExecutor {

    private final JavaPlugin plugin;
    private final BotPlayer botPlayer;
    private final Map<String, Tool> tools = new HashMap<>();

    public ActionExecutor(JavaPlugin plugin, BotPlayer botPlayer) {
        this.plugin = plugin;
        this.botPlayer = botPlayer;

        // Register all available tools
        registerTool("move", new MoveTool(plugin, botPlayer));
        registerTool("mine", new MineTool(plugin, botPlayer));
        registerTool("place", new PlaceTool(plugin, botPlayer));
        registerTool("craft", new CraftTool(plugin, botPlayer));
        registerTool("attack", new AttackTool(plugin, botPlayer));
        registerTool("eat", new EatTool(plugin, botPlayer));
        registerTool("look", new LookTool(plugin, botPlayer));
        registerTool("collect", new CollectTool(plugin, botPlayer));

        plugin.getLogger().info("ActionExecutor initialized with " + tools.size() + " tools");
    }

    private void registerTool(String name, Tool tool) {
        tools.put(name.toLowerCase(), tool);
    }

    /**
     * Execute a single action from the Brain.
     *
     * @param action JSON object with "tool" and "parameters" fields
     */
    public void executeAction(JsonObject action) {
        String toolName = action.has("tool") ? action.get("tool").getAsString() : null;

        if (toolName == null) {
            plugin.getLogger().warning("Action missing 'tool' field");
            return;
        }

        Tool tool = tools.get(toolName.toLowerCase());
        if (tool == null) {
            plugin.getLogger().warning("Unknown tool: " + toolName);
            return;
        }

        JsonObject params = action.has("parameters")
                ? action.getAsJsonObject("parameters")
                : new JsonObject();

        try {
            plugin.getLogger().info("Executing: " + toolName + " " + params);
            boolean success = tool.execute(params);
            plugin.getLogger().info("  Result: " + (success ? "✓ success" : "✗ failed"));
        } catch (Exception e) {
            plugin.getLogger().warning("Tool '" + toolName + "' failed: " + e.getMessage());
        }
    }
}
