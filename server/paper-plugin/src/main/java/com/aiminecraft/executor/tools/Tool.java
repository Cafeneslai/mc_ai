package com.aiminecraft.executor.tools;

import com.google.gson.JsonObject;

/**
 * Tool — Base interface for all AI tools.
 *
 * Each tool represents an action the AI can perform in the world.
 */
public interface Tool {

    /**
     * Execute the tool with the given parameters.
     *
     * @param parameters JSON parameters from the AI
     * @return true if the action was successful
     */
    boolean execute(JsonObject parameters);
}
