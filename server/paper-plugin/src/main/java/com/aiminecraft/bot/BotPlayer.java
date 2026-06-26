package com.aiminecraft.bot;

import com.mojang.authlib.GameProfile;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.craftbukkit.v1_20_R1.CraftServer;
import org.bukkit.craftbukkit.v1_20_R1.CraftWorld;
import org.bukkit.craftbukkit.v1_20_R1.entity.CraftPlayer;
import org.bukkit.craftbukkit.v1_20_R1.inventory.CraftItemStack;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Field;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;

/**
 * BotPlayer — A server-side fake player that acts like a real Minecraft player.
 *
 * Uses NMS (Mojang Mappings via paperweight-userdev) to create a ServerPlayer
 * entity that appears as a real player to all other players.
 *
 * The bot:
 * - Shows up in the tab list
 * - Has a player model
 * - Can move, mine, place blocks, attack, eat, and craft
 * - Takes damage and can die
 */
public class BotPlayer {

    private final JavaPlugin plugin;
    private final String name;
    private ServerPlayer handle;
    private boolean isSpawned = false;

    public BotPlayer(JavaPlugin plugin, String name, Location spawnLocation) {
        this.plugin = plugin;
        this.name = name;
        createServerPlayer(spawnLocation);
    }

    /**
     * Create the NMS ServerPlayer with a fake network connection.
     */
    private void createServerPlayer(Location spawnLocation) {
        try {
            MinecraftServer server = ((CraftServer) Bukkit.getServer()).getServer();
            ServerLevel level = ((CraftWorld) spawnLocation.getWorld()).getHandle();

            // Create a unique game profile for the bot
            UUID botUUID = UUID.nameUUIDFromBytes(("AIBot:" + name).getBytes());
            GameProfile profile = new GameProfile(botUUID, name);

            // Create the ServerPlayer
            this.handle = new ServerPlayer(server, level, profile);

            // Set initial position
            handle.moveTo(
                    spawnLocation.getX(),
                    spawnLocation.getY(),
                    spawnLocation.getZ(),
                    spawnLocation.getYaw(),
                    spawnLocation.getPitch()
            );

            // Setup fake network connection
            setupFakeConnection(server);

            plugin.getLogger().info("BotPlayer created: " + name + " UUID=" + botUUID);

        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to create BotPlayer", e);
            throw new RuntimeException("Failed to create bot player", e);
        }
    }

    /**
     * Setup a fake network connection so the ServerPlayer can exist without a real client.
     */
    private void setupFakeConnection(MinecraftServer server) throws Exception {
        // Create a connection with fake channel
        Connection connection = new Connection(PacketFlow.SERVERBOUND);

        // Create embedded channel (Netty)
        EmbeddedChannel channel = new EmbeddedChannel(new ChannelInboundHandlerAdapter());

        // Set the channel via reflection
        Field channelField = Connection.class.getDeclaredField("channel");
        channelField.setAccessible(true);
        channelField.set(connection, channel);

        // Mark as connected
        channel.attr(Connection.ATTRIBUTE_SERVERBOUND_PROTOCOL).set(null);

        // Create a custom packet listener that silently discards all outgoing packets
        handle.connection = new NoOpPacketListener(server, connection, handle);
    }

    /**
     * Spawn the bot in the world, making it visible to all online players.
     */
    public void spawn() {
        if (isSpawned) return;

        try {
            MinecraftServer server = ((CraftServer) Bukkit.getServer()).getServer();
            ServerLevel level = handle.serverLevel();

            // Add to the world
            level.addNewPlayer(handle);

            // Send spawn packets to all online players
            for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                showToPlayer(onlinePlayer);
            }

            isSpawned = true;
            plugin.getLogger().info("Bot '" + name + "' spawned in world");

        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to spawn bot", e);
        }
    }

    /**
     * Remove the bot from the world.
     */
    public void despawn() {
        if (!isSpawned) return;

        try {
            // Remove from all players' view
            for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                hideFromPlayer(onlinePlayer);
            }

            // Remove from world
            handle.serverLevel().removePlayerImmediately(handle, Entity.RemovalReason.DISCARDED);

            isSpawned = false;
            plugin.getLogger().info("Bot '" + name + "' despawned");

        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to despawn bot", e);
        }
    }

    /**
     * Show the bot to a specific player (used when new players join).
     */
    public void showToPlayer(Player player) {
        ServerPlayer receiver = ((CraftPlayer) player).getHandle();

        // Add to tab list
        receiver.connection.send(new ClientboundPlayerInfoUpdatePacket(
                EnumSet.of(ClientboundPlayerInfoUpdatePacket.Action.ADD_PLAYER),
                List.of(handle)
        ));

        // Spawn player entity
        receiver.connection.send(new ClientboundAddPlayerPacket(handle));

        // Send equipment
        sendEquipment(receiver);

        // Send head rotation
        receiver.connection.send(new ClientboundRotateHeadPacket(
                handle, (byte) ((handle.getYRot() * 256) / 360)
        ));
    }

    /**
     * Hide the bot from a specific player.
     */
    public void hideFromPlayer(Player player) {
        ServerPlayer receiver = ((CraftPlayer) player).getHandle();

        // Remove from tab list
        receiver.connection.send(new ClientboundPlayerInfoRemovePacket(List.of(handle.getUUID())));

        // Remove entity
        receiver.connection.send(new ClientboundRemoveEntitiesPacket(handle.getId()));
    }

    // ═══════════════════════════════════════════════════
    // Movement
    // ═══════════════════════════════════════════════════

    /**
     * Move the bot to a target location (teleport for Phase 1).
     * TODO: Implement pathfinding in Phase 2.
     */
    public void moveTo(Location target) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            handle.moveTo(target.getX(), target.getY(), target.getZ(),
                    target.getYaw(), target.getPitch());

            // Broadcast movement to all players
            broadcastPacket(new ClientboundTeleportEntityPacket(handle));
            broadcastPacket(new ClientboundRotateHeadPacket(
                    handle, (byte) ((handle.getYRot() * 256) / 360)));
        });
    }

    /**
     * Move the bot in a direction by a number of blocks.
     */
    public void moveDirection(String direction, int distance) {
        Location current = getLocation();
        Location target = current.clone();

        switch (direction.toUpperCase()) {
            case "NORTH" -> target.add(0, 0, -distance);
            case "SOUTH" -> target.add(0, 0, distance);
            case "EAST" -> target.add(distance, 0, 0);
            case "WEST" -> target.add(-distance, 0, 0);
            case "UP" -> target.add(0, distance, 0);
            case "DOWN" -> target.add(0, -distance, 0);
        }

        moveTo(target);
    }

    // ═══════════════════════════════════════════════════
    // Mining
    // ═══════════════════════════════════════════════════

    /**
     * Break a block at the given position.
     */
    public boolean breakBlock(int x, int y, int z) {
        try {
            var blockPos = new net.minecraft.core.BlockPos(x, y, z);
            ServerLevel level = handle.serverLevel();
            BlockState state = level.getBlockState(blockPos);

            if (state.isAir()) return false;

            // Simulate block break animation
            broadcastPacket(new ClientboundBlockDestructionPacket(
                    handle.getId(), blockPos, 9 // 9 = fully broken
            ));

            // Actually break the block
            level.destroyBlock(blockPos, true, handle);

            // Swing arm animation
            broadcastPacket(new ClientboundAnimatePacket(handle, 0));

            return true;
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to break block: " + e.getMessage());
            return false;
        }
    }

    // ═══════════════════════════════════════════════════
    // Placing
    // ═══════════════════════════════════════════════════

    /**
     * Place a block at the given position.
     */
    public boolean placeBlock(int x, int y, int z, org.bukkit.Material material) {
        try {
            var blockPos = new net.minecraft.core.BlockPos(x, y, z);
            ServerLevel level = handle.serverLevel();

            // Check if position is valid
            if (!level.getBlockState(blockPos).isAir()) return false;

            // Check if bot has the material in inventory
            org.bukkit.inventory.ItemStack bukkitItem = new org.bukkit.inventory.ItemStack(material);
            if (!getBukkitPlayer().getInventory().containsAtLeast(bukkitItem, 1)) {
                return false;
            }

            // Place the block
            net.minecraft.world.level.block.Block nmsBlock =
                    org.bukkit.craftbukkit.v1_20_R1.util.CraftMagicNumbers.getBlock(material);
            level.setBlock(blockPos, nmsBlock.defaultBlockState(), 3);

            // Remove from inventory
            getBukkitPlayer().getInventory().removeItem(bukkitItem);

            // Swing arm animation
            broadcastPacket(new ClientboundAnimatePacket(handle, 0));

            return true;
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to place block: " + e.getMessage());
            return false;
        }
    }

    // ═══════════════════════════════════════════════════
    // Combat
    // ═══════════════════════════════════════════════════

    /**
     * Attack the nearest entity of the given type.
     */
    public boolean attackNearest(String entityType) {
        try {
            double radius = 4.0; // Attack range
            var entities = handle.serverLevel().getEntitiesOfClass(
                    LivingEntity.class,
                    handle.getBoundingBox().inflate(radius),
                    e -> e != handle && e.isAlive()
            );

            if (entityType != null && !entityType.isEmpty()) {
                entities.removeIf(e -> !e.getType().toShortString()
                        .equalsIgnoreCase(entityType));
            }

            if (entities.isEmpty()) return false;

            // Find closest
            LivingEntity target = entities.stream()
                    .min((a, b) -> Double.compare(
                            a.distanceToSqr(handle),
                            b.distanceToSqr(handle)))
                    .orElse(null);

            if (target == null) return false;

            // Look at target
            handle.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                    target.position());

            // Attack
            handle.attack(target);

            // Swing arm animation
            broadcastPacket(new ClientboundAnimatePacket(handle, 0));

            return true;
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to attack: " + e.getMessage());
            return false;
        }
    }

    // ═══════════════════════════════════════════════════
    // Eating
    // ═══════════════════════════════════════════════════

    /**
     * Eat food from inventory.
     */
    public boolean eat(String foodName) {
        try {
            Player bukkit = getBukkitPlayer();
            if (bukkit == null) return false;

            for (org.bukkit.inventory.ItemStack item : bukkit.getInventory().getContents()) {
                if (item == null) continue;
                if (item.getType().isEdible() &&
                        (foodName == null || item.getType().name().toLowerCase().contains(foodName.toLowerCase()))) {

                    // Set in main hand and eat
                    ItemStack nmsItem = CraftItemStack.asNMSCopy(item);
                    handle.getInventory().setItem(handle.getInventory().selected, nmsItem);

                    // Simulate eating (restore food level)
                    int foodValue = getFoodValue(item.getType());
                    handle.getFoodData().eat(foodValue, 0.5f);

                    // Remove one from inventory
                    item.setAmount(item.getAmount() - 1);

                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to eat: " + e.getMessage());
            return false;
        }
    }

    private int getFoodValue(org.bukkit.Material material) {
        return switch (material) {
            case BREAD -> 5;
            case COOKED_BEEF, COOKED_PORKCHOP -> 8;
            case COOKED_CHICKEN, COOKED_MUTTON -> 6;
            case APPLE, GOLDEN_APPLE -> 4;
            case COOKED_COD, COOKED_SALMON -> 6;
            case BAKED_POTATO -> 5;
            case CARROT -> 3;
            case MELON_SLICE -> 2;
            default -> 2;
        };
    }

    // ═══════════════════════════════════════════════════
    // Look / Scan
    // ═══════════════════════════════════════════════════

    /**
     * Make the bot look in a specific direction.
     */
    public void look(String direction) {
        float yaw = switch (direction.toUpperCase()) {
            case "NORTH" -> 180f;
            case "SOUTH" -> 0f;
            case "EAST" -> -90f;
            case "WEST" -> 90f;
            default -> handle.getYRot();
        };

        float pitch = switch (direction.toUpperCase()) {
            case "UP" -> -90f;
            case "DOWN" -> 90f;
            default -> 0f;
        };

        handle.setYRot(yaw);
        handle.setXRot(pitch);
        broadcastPacket(new ClientboundRotateHeadPacket(
                handle, (byte) ((yaw * 256) / 360)));
    }

    // ═══════════════════════════════════════════════════
    // Utility methods
    // ═══════════════════════════════════════════════════

    public Location getLocation() {
        return new Location(
                handle.serverLevel().getWorld(),
                handle.getX(), handle.getY(), handle.getZ(),
                handle.getYRot(), handle.getXRot()
        );
    }

    public double getHealth() {
        return handle.getHealth();
    }

    public int getFoodLevel() {
        return handle.getFoodData().getFoodLevel();
    }

    public float getSaturationLevel() {
        return handle.getFoodData().getSaturationLevel();
    }

    public ServerPlayer getHandle() {
        return handle;
    }

    public Player getBukkitPlayer() {
        return handle.getBukkitEntity();
    }

    public String getName() {
        return name;
    }

    public boolean isSpawned() {
        return isSpawned;
    }

    /**
     * Send equipment data to a player.
     */
    private void sendEquipment(ServerPlayer receiver) {
        List<com.mojang.datafixers.util.Pair<net.minecraft.world.entity.EquipmentSlot, ItemStack>> equipment =
                List.of(
                        new com.mojang.datafixers.util.Pair<>(
                                net.minecraft.world.entity.EquipmentSlot.MAINHAND,
                                handle.getMainHandItem()),
                        new com.mojang.datafixers.util.Pair<>(
                                net.minecraft.world.entity.EquipmentSlot.OFFHAND,
                                handle.getOffhandItem())
                );

        receiver.connection.send(new ClientboundSetEquipmentPacket(handle.getId(), equipment));
    }

    /**
     * Broadcast a packet to all online players.
     */
    private void broadcastPacket(Packet<?> packet) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            ((CraftPlayer) player).getHandle().connection.send(packet);
        }
    }

    // ═══════════════════════════════════════════════════
    // No-op Packet Listener (swallows all outgoing packets)
    // ═══════════════════════════════════════════════════

    /**
     * A ServerGamePacketListenerImpl that does nothing.
     * Required because ServerPlayer expects a valid connection.
     */
    private static class NoOpPacketListener extends ServerGamePacketListenerImpl {

        public NoOpPacketListener(MinecraftServer server, Connection connection, ServerPlayer player) {
            super(server, connection, player);
        }

        @Override
        public void send(Packet<?> packet) {
            // Silently discard — no real client to send to
        }

        @Override
        public void send(Packet<?> packet, PacketSendListener listener) {
            // Silently discard
        }
    }
}
