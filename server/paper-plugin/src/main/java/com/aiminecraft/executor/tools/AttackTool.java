package com.aiminecraft.executor.tools;

import com.aiminecraft.bot.BotPlayer;
import com.google.gson.JsonObject;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * AttackTool — Attack a nearby entity.
 *
 * Parameters:
 *   - target_type: Entity type to attack (e.g. "zombie", "skeleton")
 *   - target: Specific entity name (optional)
 */
public class AttackTool implements Tool {

    private final JavaPlugin plugin;
    private final BotPlayer bot;

    public AttackTool(JavaPlugin plugin, BotPlayer bot) {
        this.plugin = plugin;
        this.bot = bot;
    }

    @Override
    public boolean execute(JsonObject params) {
        String targetType = params.has("target_type")
                ? params.get("target_type").getAsString()
                : null;

        if (targetType == null && params.has("target")) {
            targetType = params.get("target").getAsString();
        }

        plugin.getLogger().info("  → Attacking nearest " +
                (targetType != null ? targetType : "entity"));
        return bot.attackNearest(targetType);
    }
}
