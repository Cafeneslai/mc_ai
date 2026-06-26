package com.aiminecraft.executor.tools;

import com.aiminecraft.bot.BotPlayer;
import com.google.gson.JsonObject;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * EatTool — Eat food from inventory.
 *
 * Parameters:
 *   - item: Food item name (e.g. "bread", "cooked_beef")
 *           If not specified, eats any available food.
 */
public class EatTool implements Tool {

    private final JavaPlugin plugin;
    private final BotPlayer bot;

    public EatTool(JavaPlugin plugin, BotPlayer bot) {
        this.plugin = plugin;
        this.bot = bot;
    }

    @Override
    public boolean execute(JsonObject params) {
        String foodName = params.has("item")
                ? params.get("item").getAsString()
                : null;

        plugin.getLogger().info("  → Eating " + (foodName != null ? foodName : "any food"));
        return bot.eat(foodName);
    }
}
