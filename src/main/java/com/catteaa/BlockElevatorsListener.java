package com.catteaa;

import com.destroystokyo.paper.event.player.PlayerJumpEvent;

import net.kyori.adventure.text.TextReplacementConfig;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class BlockElevatorsListener implements Listener {

    private final BlockElevators plugin;

    public BlockElevatorsListener(BlockElevators plugin) {
        this.plugin = plugin;
    }

    private static final long NANOS_PER_500_MILLIS = 500_000_000L;
    private static final long NANOS_PER_SECOND = 1_000_000_000L;

    private final Map<UUID, Long> elevatorsCooldowns = new ConcurrentHashMap<>();
    private final Map<UUID, Long> messagesCooldown = new ConcurrentHashMap<>();

    @EventHandler
    public void onPlayerJump(PlayerJumpEvent event) {
        final Block block = event.getFrom().getBlock().getRelative(BlockFace.DOWN);
        final Material mat = block.getType();
        final int distance = plugin.getDistance(mat);
        if (distance < 2) {
            return;
        }
        final Player player = event.getPlayer();
        final World world = block.getWorld();
        final int x = block.getX();
        final int y = block.getY();
        final int z = block.getZ();
        final int worldMaxHeight = world.getMaxHeight();
        // Search for the next elevator
        for (int i = 3; i <= distance + 1 && y + i < worldMaxHeight; i++) {
            final Block target = world.getBlockAt(x, y + i, z);
            if (target.getType() != mat) {
                continue;
            }
            // Check whether the destination is safe
            final Block feet = target.getRelative(BlockFace.UP);
            // Blocks above the world height cannot suffocate the player
            if (feet.getY() < worldMaxHeight && !feet.isPassable()) {
                continue;
            }
            final Block head = feet.getRelative(BlockFace.UP);
            if (head.getY() < worldMaxHeight && !head.isPassable()) {
                continue;
            }
            if (!player.hasPermission("blockelevators.use")) {
                if (canSendMessages(player.getUniqueId())) {
                    player.sendActionBar(plugin.getMessage("No-Use-Permission"));
                }
                return;
            }
            if (plugin.getCooldown() > 0 && isElevatorsCooldown(player)) {
                return;
            }
            final Location destination = target.getLocation().add(0.5, 1, 0.5);
            destination.setYaw(player.getYaw());
            destination.setPitch(player.getPitch());
            handleTeleportPlayer(player, destination, plugin.getUpSound(mat));
            return;
        }
    }

    @EventHandler
    public void onPlayerToggleSneak(PlayerToggleSneakEvent event) {
        if (!event.isSneaking()) {
            return;
        }
        final Player player = event.getPlayer();
        final Block block = player.getLocation().getBlock().getRelative(BlockFace.DOWN);
        final Material mat = block.getType();
        final int distance = plugin.getDistance(mat);
        if (distance < 2) {
            return;
        }
        final World world = block.getWorld();
        final int x = block.getX();
        final int y = block.getY();
        final int z = block.getZ();
        // Search for the next elevator
        for (int i = 3; i <= distance + 1 && y - i >= world.getMinHeight(); i++) {
            final Block target = world.getBlockAt(x, y - i, z);
            if (target.getType() != mat) {
                continue;
            }
            // Check whether the destination is safe
            final Block feet = target.getRelative(BlockFace.UP);
            if (!feet.isPassable()) {
                continue;
            }
            final Block head = feet.getRelative(BlockFace.UP);
            if (!head.isPassable()) {
                continue;
            }
            if (!player.hasPermission("blockelevators.use")) {
                if (canSendMessages(player.getUniqueId())) {
                    player.sendActionBar(plugin.getMessage("No-Use-Permission"));
                }
                return;
            }
            if (plugin.getCooldown() > 0 && isElevatorsCooldown(player)) {
                return;
            }
            final Location destination = target.getLocation().add(0.5, 1, 0.5);
            destination.setYaw(player.getYaw());
            destination.setPitch(player.getPitch());
            handleTeleportPlayer(player, destination, plugin.getDownSound(mat));
            return;
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        final UUID uuid = event.getPlayer().getUniqueId();
        elevatorsCooldowns.remove(uuid);
        messagesCooldown.remove(uuid);
    }

    private void handleTeleportPlayer(@NotNull Player player, @NotNull Location destination, @Nullable ElevatorSound sound) {
        if (player.teleport(destination) && sound != null) {
            player.playSound(player.getLocation(), sound.sound(), SoundCategory.MASTER, sound.volume(), sound.pitch());
        }
    }

    private boolean isElevatorsCooldown(@NotNull Player player) {
        final UUID uuid = player.getUniqueId();
        final long now = System.nanoTime();
        final Long expireTime = elevatorsCooldowns.get(uuid);
        if (expireTime != null && (now - expireTime) < 0L) {
            final double remaining = (expireTime - now) / (double) NANOS_PER_SECOND;
            final double displayRemaining = Math.ceil(remaining * 10) / 10.0;
            if (canSendMessages(uuid)) {
                player.sendActionBar(plugin.getMessage("Cooldown").replaceText(TextReplacementConfig.builder()
                        .matchLiteral("<seconds>")
                        .replacement(String.format(Locale.ROOT, "%.1f", displayRemaining)).build())
                );
            }
            return true;
        }
        elevatorsCooldowns.put(uuid, now + (plugin.getCooldown() * NANOS_PER_SECOND));
        return false;
    }

    private boolean canSendMessages(@NotNull UUID uuid) {
        final long now = System.nanoTime();
        final Long expireTime = messagesCooldown.get(uuid);
        if (expireTime != null && (now - expireTime) < 0L) {
            return false;
        }
        messagesCooldown.put(uuid, now + NANOS_PER_500_MILLIS);
        return true;
    }

}
