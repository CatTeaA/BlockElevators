package com.catteaa;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.GameMode;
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
import org.bukkit.util.BoundingBox;

import com.destroystokyo.paper.event.player.PlayerJumpEvent;

import net.kyori.adventure.text.TextReplacementConfig;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class BlockElevatorsListener implements Listener {

    private static final long NANOS_PER_500_MILLIS = 500_000_000L;
    private static final long NANOS_PER_SECOND = 1_000_000_000L;

    private final BlockElevators plugin;

    private final Map<UUID, Long> elevatorsCooldowns = new ConcurrentHashMap<>();
    private final Map<UUID, Long> messagesCooldown = new ConcurrentHashMap<>();

    public BlockElevatorsListener(BlockElevators plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        final UUID uuid = event.getPlayer().getUniqueId();
        elevatorsCooldowns.remove(uuid);
        messagesCooldown.remove(uuid);
    }

    @EventHandler
    public void onPlayerJump(PlayerJumpEvent event) {
        final Settings set = plugin.getSettings();
        final Player player = event.getPlayer();
        if (set.isWorldDisabled(player)) {
            return;
        }
        // Prioritize the block below the player's feet, then check the block at their legs.
        final Block elevator;
        final Block playerBlock = event.getFrom().getBlock();
        final Block belowBlock = playerBlock.getRelative(BlockFace.DOWN);
        Material mat = belowBlock.getType();
        int minDistance = set.getMinDistance(mat);
        if (minDistance >= 2) {
            elevator = belowBlock;
        } else {
            mat = playerBlock.getType();
            minDistance = set.getMinDistance(mat);
            if (minDistance < 2) {
                return;
            }
            elevator = playerBlock;
        }
        final int maxDistance = set.getMaxDistance(mat);
        final World world = elevator.getWorld();
        final int x = elevator.getX();
        final int y = elevator.getY();
        final int z = elevator.getZ();
        final int worldMaxHeight = world.getMaxHeight();
        for (int i = minDistance + 1; i <= maxDistance + 1 && y + i < worldMaxHeight; i++) {
            final Block target = world.getBlockAt(x, y + i, z);
            if (tryTeleportPlayer(set, player, target, mat, true)) {
                return;
            }
        }
    }

    @EventHandler
    public void onPlayerToggleSneak(PlayerToggleSneakEvent event) {
        if (!event.isSneaking()) {
            return;
        }
        final Settings set = plugin.getSettings();
        final Player player = event.getPlayer();
        if (set.isWorldDisabled(player)) {
            return;
        }
        if (player.getGameMode() == GameMode.SPECTATOR) {
            return;
        }
        // Prioritize the block below the player's feet, then check the block at their legs.
        final Block elevator;
        final Block playerBlock = player.getLocation().getBlock();
        final Block belowBlock = playerBlock.getRelative(BlockFace.DOWN);
        Material mat = belowBlock.getType();
        int minDistance = set.getMinDistance(mat);
        if (minDistance >= 2) {
            elevator = belowBlock;
        } else {
            mat = playerBlock.getType();
            minDistance = set.getMinDistance(mat);
            if (minDistance < 2) {
                return;
            }
            elevator = playerBlock;
        }
        final int maxDistance = set.getMaxDistance(mat);
        final World world = elevator.getWorld();
        final int x = elevator.getX();
        final int y = elevator.getY();
        final int z = elevator.getZ();
        final int worldMinHeight = world.getMinHeight();
        for (int i = minDistance + 1; i <= maxDistance + 1 && y - i >= worldMinHeight; i++) {
            final Block target = world.getBlockAt(x, y - i, z);
            if (tryTeleportPlayer(set, player, target, mat, false)) {
                return;
            }
        }
    }

    private boolean tryTeleportPlayer(@NotNull Settings set, @NotNull Player player, @NotNull Block target, @NotNull Material elevator, boolean isUp) {
        final Material targetType = target.getType();
        if (targetType != elevator) {
            return false;
        }
        final Block feet = target.getRelative(BlockFace.UP);
        final Material feetType = feet.getType();
        // Skip if the block above the target elevator block is another elevator block or unsafe.
        if (targetType == feetType || isUnsafe(feetType)) {
            return false;
        }
        final BoundingBox feetBlockBox = feet.getBoundingBox();
        // Reject elevators with a full-block collision box above them.
        if (feetBlockBox.getHeight() >= 1 && feetBlockBox.getWidthX() >= 1 && feetBlockBox.getWidthZ() >= 1) {
            return false;
        }
        // Only check the head block's material since the feet block is already safe.
        final Block head = feet.getRelative(BlockFace.UP);
        if (isUnsafe(head.getType())) {
            return false;
        }
        handleTeleportPlayer(set, player, target, elevator, feet, feetBlockBox, isUp);
        return true;
    }

    private static boolean isUnsafe(@NotNull Material mat) {
        return mat == Material.LAVA || mat.isOccluding();
    }

    private void handleTeleportPlayer(@NotNull Settings set, @NotNull Player player, @NotNull Block target, @NotNull Material elevator,
                                      @NotNull Block feet, @NotNull BoundingBox feetBlockBox, boolean isUp) {
        if (!player.hasPermission("blockelevators.use")) {
            if (canSendMessages(player.getUniqueId())) {
                player.sendActionBar(set.getMessage("No-Use-Permission"));
            }
            return;
        }
        if (isElevatorsCooldown(set, player)) {
            return;
        }
        // Start - Better supports all non-standard block heights.
        final double targetY = target.getY();
        double destY = targetY;
        // The feet block is above the target.
        // Use its collision box first to determine the teleport height.
        // If the feet block has no relevant collision box, check the target block.
        if (!feet.isPassable() && containsCenter(feet, feetBlockBox)) {
            destY = Math.max(destY, feetBlockBox.getMaxY());
        } else if (!target.isPassable()) {
            final BoundingBox targetBox = target.getBoundingBox();
            if (containsCenter(target, targetBox)) {
                destY = Math.max(destY, targetBox.getMaxY());
            }
        }
        destY = destY - targetY;
        // End - Better supports all non-standard block heights.
        final Location dest = target.getLocation().add(0.5, destY, 0.5);
        dest.setYaw(player.getYaw());
        dest.setPitch(player.getPitch());
        player.teleportAsync(dest).thenAccept(success -> {
            if (success) {
                final ElevatorSound sound = isUp ? set.getUpSound(elevator) : set.getDownSound(elevator);
                playElevatorSound(player, sound);
            }
        });
    }

    // Ignore collision boxes that do not obstruct the block center.
    // Only consider collision boxes that overlap the player's feet position.
    private static boolean containsCenter(@NotNull Block block, @NotNull BoundingBox box) {
        final double centerX = block.getX() + 0.5;
        final double centerZ = block.getZ() + 0.5;
        final double epsilon = 0.1;
        return box.getHeight() > 0
                && centerX + epsilon >= box.getMinX()
                && centerX - epsilon < box.getMaxX()
                && centerZ + epsilon >= box.getMinZ()
                && centerZ - epsilon < box.getMaxZ();
    }

    private void playElevatorSound(@NotNull Player player, @Nullable ElevatorSound sound) {
        if (sound == null) {
            return;
        }
        player.getScheduler().run(plugin, task -> player.playSound(
                player.getLocation(),
                sound.sound(),
                SoundCategory.MASTER,
                sound.volume(),
                sound.pitch()
        ), null);
    }

    private boolean isElevatorsCooldown(@NotNull Settings set, @NotNull Player player) {
        final int cooldown = set.getCooldown();
        if (cooldown <= 0) {
            return false;
        }
        final UUID uuid = player.getUniqueId();
        final long now = System.nanoTime();
        final Long expireTime = elevatorsCooldowns.get(uuid);
        if (expireTime != null && (now - expireTime) < 0L) {
            if (canSendMessages(uuid)) {
                final double remaining = (expireTime - now) / (double) NANOS_PER_SECOND;
                final double displayRemaining = Math.ceil(remaining * 10) / 10.0;
                player.sendActionBar(set.getMessage("Cooldown").replaceText(TextReplacementConfig.builder()
                        .matchLiteral("<seconds>")
                        .replacement(String.format(Locale.ROOT, "%.1f", displayRemaining)).build())
                );
            }
            return true;
        }
        elevatorsCooldowns.put(uuid, now + (cooldown * NANOS_PER_SECOND));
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
