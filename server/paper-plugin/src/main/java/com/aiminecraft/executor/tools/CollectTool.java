package com.aiminecraft.executor.tools;

import com.aiminecraft.bot.BotPlayer;
import com.google.gson.JsonObject;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Collection;
import java.util.Comparator;

/**
 * CollectTool — Pick up nearby dropped items on the ground.
 *
 * Parameters:
 *   - item: Specific item to collect (optional — collects nearest if empty)
 */
public class CollectTool implements Tool {

    private final JavaPlugin plugin;
    private final BotPlayer bot;

    public CollectTool(JavaPlugin plugin, BotPlayer bot) {
        this.plugin = plugin;
        this.bot = bot;
    }

    @Override
    public boolean execute(JsonObject params) {
        String targetItem = params.has("item")
                ? params.get("item").getAsString().toUpperCase()
                : null;

        Player player = bot.getBukkitPlayer();
        if (player == null) return false;

        Location botLoc = bot.getLocation();
        double pickupRadius = 5.0;

        // Find nearby dropped items
        Collection<Entity> nearby = botLoc.getWorld().getNearbyEntities(
                botLoc, pickupRadius, pickupRadius, pickupRadius);

        Item nearestItem = nearby.stream()
                .filter(e -> e instanceof Item)
                .map(e -> (Item) e)
                .filter(item -> {
                    if (targetItem == null) return true;
                    return item.getItemStack().getType().name().contains(targetItem);
                })
                .min(Comparator.comparingDouble(item ->
                        item.getLocation().distanceSquared(botLoc)))
                .orElse(null);

        if (nearestItem == null) {
            plugin.getLogger().info("  → No items found nearby");
            return false;
        }

        // Move to the item and pick it up
        bot.moveTo(nearestItem.getLocation());

        // Add to inventory
        player.getInventory().addItem(nearestItem.getItemStack());
        nearestItem.remove();

        plugin.getLogger().info("  → Collected " +
                nearestItem.getItemStack().getType().name() + " x" +
                nearestItem.getItemStack().getAmount());
        return true;
    }
}
