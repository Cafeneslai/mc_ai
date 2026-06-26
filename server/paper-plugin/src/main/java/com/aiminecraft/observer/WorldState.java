package com.aiminecraft.observer;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffect;

import java.util.Collection;

/**
 * WorldState — Captures a complete snapshot of the bot's world perception.
 *
 * Serialized to JSON and sent to the Brain for AI reasoning.
 */
public class WorldState {

    /**
     * Build a complete world state JSON from the bot player.
     */
    public static JsonObject capture(Player botPlayer, int entityRadius, int blockRadius) {
        JsonObject state = new JsonObject();
        state.addProperty("type", "world_state");

        // ── Vitals ──────────────────────────────
        state.addProperty("health", round(botPlayer.getHealth()));
        state.addProperty("max_health", round(botPlayer.getMaxHealth()));
        state.addProperty("hunger", botPlayer.getFoodLevel());
        state.addProperty("saturation", round(botPlayer.getSaturation()));

        // ── Position ────────────────────────────
        Location loc = botPlayer.getLocation();
        JsonObject position = new JsonObject();
        position.addProperty("x", round(loc.getX()));
        position.addProperty("y", round(loc.getY()));
        position.addProperty("z", round(loc.getZ()));
        state.add("position", position);

        // ── Environment ─────────────────────────
        World world = botPlayer.getWorld();
        Block standingBlock = loc.getBlock();
        Biome biome = standingBlock.getBiome();

        state.addProperty("biome", biome.name());
        state.addProperty("dimension", world.getEnvironment().name());

        // Time
        long time = world.getTime();
        state.addProperty("time", time);
        state.addProperty("time_of_day", getTimeOfDay(time));

        // Weather
        String weather = "CLEAR";
        if (world.isThundering()) weather = "THUNDER";
        else if (world.hasStorm()) weather = "RAIN";
        state.addProperty("weather", weather);

        // ── Inventory ───────────────────────────
        state.add("inventory", serializeInventory(botPlayer.getInventory()));

        // Main hand item
        ItemStack mainHand = botPlayer.getInventory().getItemInMainHand();
        state.addProperty("main_hand",
                mainHand.getType() != Material.AIR ? mainHand.getType().name() : null);

        // Armor
        JsonArray armor = new JsonArray();
        for (ItemStack armorPiece : botPlayer.getInventory().getArmorContents()) {
            if (armorPiece != null && armorPiece.getType() != Material.AIR) {
                armor.add(armorPiece.getType().name());
            }
        }
        state.add("armor", armor);

        // ── Experience ──────────────────────────
        state.addProperty("level", botPlayer.getLevel());
        state.addProperty("experience", round(botPlayer.getExp()));

        // ── Status Effects ──────────────────────
        JsonArray effects = new JsonArray();
        for (PotionEffect effect : botPlayer.getActivePotionEffects()) {
            effects.add(effect.getType().getName() + " " + (effect.getAmplifier() + 1));
        }
        state.add("effects", effects);

        // ── Nearby Entities ─────────────────────
        state.add("nearby_entities", scanNearbyEntities(botPlayer, entityRadius));

        // ── Nearby Blocks ───────────────────────
        state.add("nearby_blocks", scanNearbyBlocks(botPlayer, blockRadius));

        // ── Recent Events ───────────────────────
        state.add("recent_events", new JsonArray()); // Populated by event listener

        return state;
    }

    /**
     * Serialize player inventory to JSON array.
     */
    private static JsonArray serializeInventory(PlayerInventory inventory) {
        JsonArray items = new JsonArray();
        ItemStack[] contents = inventory.getContents();

        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack item = contents[slot];
            if (item == null || item.getType() == Material.AIR) continue;

            JsonObject itemObj = new JsonObject();
            itemObj.addProperty("slot", slot);
            itemObj.addProperty("item", item.getType().name());
            itemObj.addProperty("count", item.getAmount());

            // Add durability for tools/armor
            if (item.getType().getMaxDurability() > 0) {
                int maxDurability = item.getType().getMaxDurability();
                int damage = ((org.bukkit.inventory.meta.Damageable) item.getItemMeta()).getDamage();
                itemObj.addProperty("durability", maxDurability - damage);
                itemObj.addProperty("max_durability", maxDurability);
            }

            items.add(itemObj);
        }

        return items;
    }

    /**
     * Scan nearby entities within radius.
     */
    private static JsonArray scanNearbyEntities(Player player, int radius) {
        JsonArray entities = new JsonArray();
        Collection<Entity> nearby = player.getNearbyEntities(radius, radius, radius);

        for (Entity entity : nearby) {
            JsonObject entityObj = new JsonObject();
            entityObj.addProperty("type", entity.getType().name());
            entityObj.addProperty("distance", round(entity.getLocation().distance(player.getLocation())));
            entityObj.addProperty("direction", getDirection(player.getLocation(), entity.getLocation()));

            if (entity instanceof LivingEntity living) {
                entityObj.addProperty("health", round(living.getHealth()));
                entityObj.addProperty("max_health", round(living.getMaxHealth()));
            }

            if (entity instanceof Player p) {
                entityObj.addProperty("name", p.getName());
            }

            if (entity.getCustomName() != null) {
                entityObj.addProperty("name", entity.getCustomName());
            }

            entities.add(entityObj);
        }

        return entities;
    }

    /**
     * Scan notable nearby blocks (resources, dangers, structures).
     */
    private static JsonArray scanNearbyBlocks(Player player, int radius) {
        JsonArray blocks = new JsonArray();
        Location center = player.getLocation();
        World world = player.getWorld();

        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    Block block = world.getBlockAt(
                            center.getBlockX() + x,
                            center.getBlockY() + y,
                            center.getBlockZ() + z
                    );

                    // Only report interesting blocks
                    if (isInteresting(block.getType())) {
                        JsonObject blockObj = new JsonObject();
                        blockObj.addProperty("type", block.getType().name());

                        Location blockLoc = block.getLocation();
                        blockObj.addProperty("distance",
                                round(blockLoc.distance(center)));

                        JsonObject pos = new JsonObject();
                        pos.addProperty("x", block.getX());
                        pos.addProperty("y", block.getY());
                        pos.addProperty("z", block.getZ());
                        blockObj.add("position", pos);

                        blocks.add(blockObj);
                    }
                }
            }
        }

        return blocks;
    }

    /**
     * Check if a block type is worth reporting to the AI.
     */
    private static boolean isInteresting(Material material) {
        return switch (material) {
            // Ores
            case COAL_ORE, DEEPSLATE_COAL_ORE,
                 IRON_ORE, DEEPSLATE_IRON_ORE,
                 GOLD_ORE, DEEPSLATE_GOLD_ORE,
                 DIAMOND_ORE, DEEPSLATE_DIAMOND_ORE,
                 EMERALD_ORE, DEEPSLATE_EMERALD_ORE,
                 LAPIS_ORE, DEEPSLATE_LAPIS_ORE,
                 REDSTONE_ORE, DEEPSLATE_REDSTONE_ORE,
                 COPPER_ORE, DEEPSLATE_COPPER_ORE -> true;

            // Resources
            case OAK_LOG, SPRUCE_LOG, BIRCH_LOG, JUNGLE_LOG, ACACIA_LOG, DARK_OAK_LOG -> true;

            // Crafting
            case CRAFTING_TABLE, FURNACE, BLAST_FURNACE, SMOKER, ANVIL -> true;

            // Storage
            case CHEST, BARREL, ENDER_CHEST -> true;

            // Danger
            case LAVA, FIRE, MAGMA_BLOCK, CACTUS, SWEET_BERRY_BUSH -> true;

            // Water (useful)
            case WATER -> true;

            // Structures
            case SPAWNER, TNT, ENCHANTING_TABLE, BREWING_STAND -> true;

            default -> false;
        };
    }

    /**
     * Get compass direction from one location to another.
     */
    private static String getDirection(Location from, Location to) {
        double dx = to.getX() - from.getX();
        double dz = to.getZ() - from.getZ();
        double angle = Math.toDegrees(Math.atan2(-dx, dz));
        if (angle < 0) angle += 360;

        if (angle >= 337.5 || angle < 22.5) return "SOUTH";
        if (angle < 67.5) return "SOUTHWEST";
        if (angle < 112.5) return "WEST";
        if (angle < 157.5) return "NORTHWEST";
        if (angle < 202.5) return "NORTH";
        if (angle < 247.5) return "NORTHEAST";
        if (angle < 292.5) return "EAST";
        return "SOUTHEAST";
    }

    /**
     * Convert Minecraft time to time of day string.
     */
    private static String getTimeOfDay(long time) {
        if (time < 6000) return "MORNING";
        if (time < 12000) return "NOON";
        if (time < 13000) return "SUNSET";
        if (time < 23000) return "NIGHT";
        return "SUNRISE";
    }

    private static double round(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
