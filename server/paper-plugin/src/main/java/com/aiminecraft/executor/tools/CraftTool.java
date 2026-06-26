package com.aiminecraft.executor.tools;

import com.aiminecraft.bot.BotPlayer;
import com.google.gson.JsonObject;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * CraftTool — Craft an item using recipes.
 *
 * Parameters:
 *   - recipe: Item name to craft (e.g. "oak_planks", "crafting_table", "wooden_pickaxe")
 *   - count: Number of items to craft (default: 1)
 *
 * Phase 1: Uses a simplified crafting system that checks for materials
 * and directly adds the result. Full crafting table simulation in Phase 2.
 */
public class CraftTool implements Tool {

    private final JavaPlugin plugin;
    private final BotPlayer bot;

    // Simple recipe lookup (Phase 1 — hardcoded common recipes)
    private static final Map<String, SimpleRecipe> RECIPES = new HashMap<>();

    static {
        // Wood → Planks
        addRecipe("oak_planks", Material.OAK_PLANKS, 4,
                new Material[]{Material.OAK_LOG}, new int[]{1});
        addRecipe("spruce_planks", Material.SPRUCE_PLANKS, 4,
                new Material[]{Material.SPRUCE_LOG}, new int[]{1});
        addRecipe("birch_planks", Material.BIRCH_PLANKS, 4,
                new Material[]{Material.BIRCH_LOG}, new int[]{1});

        // Planks → Sticks
        addRecipe("stick", Material.STICK, 4,
                new Material[]{Material.OAK_PLANKS}, new int[]{2});

        // Crafting Table
        addRecipe("crafting_table", Material.CRAFTING_TABLE, 1,
                new Material[]{Material.OAK_PLANKS}, new int[]{4});

        // Wooden Tools
        addRecipe("wooden_pickaxe", Material.WOODEN_PICKAXE, 1,
                new Material[]{Material.OAK_PLANKS, Material.STICK}, new int[]{3, 2});
        addRecipe("wooden_axe", Material.WOODEN_AXE, 1,
                new Material[]{Material.OAK_PLANKS, Material.STICK}, new int[]{3, 2});
        addRecipe("wooden_sword", Material.WOODEN_SWORD, 1,
                new Material[]{Material.OAK_PLANKS, Material.STICK}, new int[]{2, 1});
        addRecipe("wooden_shovel", Material.WOODEN_SHOVEL, 1,
                new Material[]{Material.OAK_PLANKS, Material.STICK}, new int[]{1, 2});

        // Stone Tools
        addRecipe("stone_pickaxe", Material.STONE_PICKAXE, 1,
                new Material[]{Material.COBBLESTONE, Material.STICK}, new int[]{3, 2});
        addRecipe("stone_axe", Material.STONE_AXE, 1,
                new Material[]{Material.COBBLESTONE, Material.STICK}, new int[]{3, 2});
        addRecipe("stone_sword", Material.STONE_SWORD, 1,
                new Material[]{Material.COBBLESTONE, Material.STICK}, new int[]{2, 1});

        // Iron Tools
        addRecipe("iron_pickaxe", Material.IRON_PICKAXE, 1,
                new Material[]{Material.IRON_INGOT, Material.STICK}, new int[]{3, 2});
        addRecipe("iron_sword", Material.IRON_SWORD, 1,
                new Material[]{Material.IRON_INGOT, Material.STICK}, new int[]{2, 1});
        addRecipe("iron_axe", Material.IRON_AXE, 1,
                new Material[]{Material.IRON_INGOT, Material.STICK}, new int[]{3, 2});

        // Furnace
        addRecipe("furnace", Material.FURNACE, 1,
                new Material[]{Material.COBBLESTONE}, new int[]{8});

        // Chest
        addRecipe("chest", Material.CHEST, 1,
                new Material[]{Material.OAK_PLANKS}, new int[]{8});

        // Torch
        addRecipe("torch", Material.TORCH, 4,
                new Material[]{Material.COAL, Material.STICK}, new int[]{1, 1});

        // Bed
        addRecipe("bed", Material.WHITE_BED, 1,
                new Material[]{Material.WHITE_WOOL, Material.OAK_PLANKS}, new int[]{3, 3});

        // Door
        addRecipe("oak_door", Material.OAK_DOOR, 3,
                new Material[]{Material.OAK_PLANKS}, new int[]{6});
    }

    private static void addRecipe(String name, Material result, int resultCount,
                                  Material[] ingredients, int[] counts) {
        RECIPES.put(name.toLowerCase(), new SimpleRecipe(result, resultCount, ingredients, counts));
    }

    public CraftTool(JavaPlugin plugin, BotPlayer bot) {
        this.plugin = plugin;
        this.bot = bot;
    }

    @Override
    public boolean execute(JsonObject params) {
        if (!params.has("recipe")) {
            plugin.getLogger().warning("  → CraftTool: missing recipe name");
            return false;
        }

        String recipeName = params.get("recipe").getAsString().toLowerCase();
        int count = params.has("count") ? params.get("count").getAsInt() : 1;

        SimpleRecipe recipe = RECIPES.get(recipeName);
        if (recipe == null) {
            plugin.getLogger().warning("  → Unknown recipe: " + recipeName);
            return false;
        }

        Player player = bot.getBukkitPlayer();
        if (player == null) return false;

        // Check if bot has all ingredients
        for (int i = 0; i < recipe.ingredients.length; i++) {
            ItemStack required = new ItemStack(recipe.ingredients[i], recipe.counts[i] * count);
            if (!player.getInventory().containsAtLeast(required, required.getAmount())) {
                plugin.getLogger().info("  → Missing ingredient: " +
                        recipe.ingredients[i].name() + " x" + required.getAmount());
                return false;
            }
        }

        // Remove ingredients
        for (int i = 0; i < recipe.ingredients.length; i++) {
            ItemStack toRemove = new ItemStack(recipe.ingredients[i], recipe.counts[i] * count);
            player.getInventory().removeItem(toRemove);
        }

        // Add result
        ItemStack result = new ItemStack(recipe.result, recipe.resultCount * count);
        player.getInventory().addItem(result);

        plugin.getLogger().info("  → Crafted " + recipeName + " x" + (recipe.resultCount * count));
        return true;
    }

    /**
     * Simple recipe definition for Phase 1.
     */
    private record SimpleRecipe(
            Material result,
            int resultCount,
            Material[] ingredients,
            int[] counts
    ) {}
}
