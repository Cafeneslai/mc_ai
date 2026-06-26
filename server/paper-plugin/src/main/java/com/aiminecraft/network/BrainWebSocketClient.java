package com.aiminecraft.network;

import com.aiminecraft.executor.ActionExecutor;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;

/**
 * BrainWebSocketClient — Connects to the Brain's WebSocket server
 * using Java's built-in java.net.http.WebSocket (no external dependency).
 *
 * Sends world state to the Brain, receives action commands back,
 * and dispatches them to the ActionExecutor on the main server thread.
 */
public class BrainWebSocketClient {

    private final JavaPlugin plugin;
    private final String wsUrl;
    private final ActionExecutor executor;
    private final Gson gson = new Gson();

    private WebSocket webSocket;
    private final AtomicBoolean connected = new AtomicBoolean(false);
    private final AtomicBoolean shouldReconnect = new AtomicBoolean(true);

    // Buffer for fragmented messages
    private final StringBuilder messageBuffer = new StringBuilder();

    public BrainWebSocketClient(JavaPlugin plugin, String wsUrl, ActionExecutor executor) {
        this.plugin = plugin;
        this.wsUrl = wsUrl;
        this.executor = executor;
    }

    /**
     * Connect to the Brain WebSocket server.
     */
    public void connect() {
        shouldReconnect.set(true);

        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                HttpClient client = HttpClient.newHttpClient();
                CompletableFuture<WebSocket> future = client.newWebSocketBuilder()
                        .buildAsync(URI.create(wsUrl), new BrainListener());

                webSocket = future.join();
                connected.set(true);
                plugin.getLogger().info("✓ Connected to Brain at " + wsUrl);

            } catch (Exception e) {
                plugin.getLogger().warning("Failed to connect to Brain: " + e.getMessage());
                connected.set(false);

                // Retry after 5 seconds
                if (shouldReconnect.get()) {
                    plugin.getLogger().info("Retrying connection in 5 seconds...");
                    plugin.getServer().getScheduler().runTaskLaterAsynchronously(plugin,
                            this::connect, 100L); // 5 seconds
                }
            }
        });
    }

    /**
     * Disconnect from the Brain.
     */
    public void disconnect() {
        shouldReconnect.set(false);
        connected.set(false);

        if (webSocket != null) {
            try {
                webSocket.sendClose(WebSocket.NORMAL_CLOSURE, "Plugin shutting down");
            } catch (Exception e) {
                // Ignore close errors
            }
            webSocket = null;
        }

        plugin.getLogger().info("Disconnected from Brain");
    }

    /**
     * Send world state JSON to the Brain.
     */
    public void sendWorldState(JsonObject worldState) {
        if (!connected.get() || webSocket == null) return;

        try {
            String json = gson.toJson(worldState);
            webSocket.sendText(json, true);
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to send world state: " + e.getMessage());
            connected.set(false);
        }
    }

    public boolean isConnected() {
        return connected.get();
    }

    /**
     * WebSocket listener that handles incoming messages from the Brain.
     */
    private class BrainListener implements WebSocket.Listener {

        @Override
        public void onOpen(WebSocket webSocket) {
            plugin.getLogger().info("WebSocket connection opened");
            WebSocket.Listener.super.onOpen(webSocket);
        }

        @Override
        public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
            messageBuffer.append(data);

            if (last) {
                String message = messageBuffer.toString();
                messageBuffer.setLength(0);
                handleMessage(message);
            }

            return WebSocket.Listener.super.onText(webSocket, data, last);
        }

        @Override
        public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
            plugin.getLogger().info("Brain connection closed: " + reason);
            connected.set(false);

            // Auto-reconnect
            if (shouldReconnect.get()) {
                plugin.getLogger().info("Reconnecting in 5 seconds...");
                plugin.getServer().getScheduler().runTaskLaterAsynchronously(plugin,
                        BrainWebSocketClient.this::connect, 100L);
            }

            return WebSocket.Listener.super.onClose(webSocket, statusCode, reason);
        }

        @Override
        public void onError(WebSocket webSocket, Throwable error) {
            plugin.getLogger().log(Level.WARNING, "WebSocket error", error);
            connected.set(false);

            // Auto-reconnect
            if (shouldReconnect.get()) {
                plugin.getServer().getScheduler().runTaskLaterAsynchronously(plugin,
                        BrainWebSocketClient.this::connect, 100L);
            }
        }

        @Override
        public CompletionStage<?> onPing(WebSocket webSocket, ByteBuffer message) {
            return WebSocket.Listener.super.onPing(webSocket, message);
        }
    }

    /**
     * Handle an incoming JSON message from the Brain.
     * Actions must be executed on the main server thread.
     */
    private void handleMessage(String message) {
        try {
            JsonObject response = gson.fromJson(message, JsonObject.class);
            String type = response.has("type") ? response.get("type").getAsString() : "actions";

            if ("pong".equals(type)) return;

            if ("actions".equals(type)) {
                // Log AI thinking
                String thought = response.has("thought") ? response.get("thought").getAsString() : "";
                String goal = response.has("goal") ? response.get("goal").getAsString() : "";
                String emotion = response.has("emotion") ? response.get("emotion").getAsString() : "";

                plugin.getLogger().info("─── AI Brain ───");
                plugin.getLogger().info("  Thought: " + thought);
                plugin.getLogger().info("  Goal:    " + goal);
                plugin.getLogger().info("  Emotion: " + emotion);

                // Broadcast to chat so players can see AI thoughts
                Bukkit.broadcastMessage("§6[AI §e" + emotion + "§6] §f" +
                        (thought.length() > 80 ? thought.substring(0, 80) + "..." : thought));

                // Execute actions on the main thread
                if (response.has("actions")) {
                    JsonArray actions = response.getAsJsonArray("actions");
                    Bukkit.getScheduler().runTask(plugin, () -> {
                        for (JsonElement actionElement : actions) {
                            JsonObject action = actionElement.getAsJsonObject();
                            executor.executeAction(action);
                        }
                    });
                }
            }

        } catch (Exception e) {
            plugin.getLogger().warning("Failed to process brain response: " + e.getMessage());
        }
    }
}
