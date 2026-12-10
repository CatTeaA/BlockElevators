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
        final Block block = event.getFrom().getBlock().getRelative(BlockFace.DOWN);
        final Material mat = block.getType();
        final int minDistance = set.getMinDistance(mat);
        if (minDistance < 2) {
            return;
        }
        final int maxDistance = set.getMaxDistance(mat);
        final World world = block.getWorld();
        final int x = block.getX();
        final int y = block.getY();
        final int z = block.getZ();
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
        final Block block = player.getLocation().getBlock().getRelative(BlockFace.DOWN);
        final Material mat = block.getType();
        final int minDistance = set.getMinDistance(mat);
        if (minDistance < 2) {
            return;
        }
        final int maxDistance = set.getMaxDistance(mat);
        final World world = block.getWorld();
        final int x = block.getX();
        final int y = block.getY();
        final int z = block.getZ();
        final int worldMinHeight = world.getMinHeight();
        for (int i = minDistance + 1; i <= maxDistance + 1 && y - i >= worldMinHeight; i++) {
            final Block target = world.getBlockAt(x, y - i, z);
            if (tryTeleportPlayer(set, player, target, mat, false)) {
                return;
            }
        }
    }

    private boolean tryTeleportPlayer(@NotNull Settings set, @NotNull Player player, @NotNull Block target, @NotNull Material mat, boolean isUp) {
        final Material targetType = target.getType();
        if (targetType != mat) {
            return false;
        }
        final Block feet = target.getRelative(BlockFace.UP);
        final Material feetType = feet.getType();
        if (targetType == feetType || isUnsafe(feetType)) {
            return false;
        }
        final BoundingBox feetBlockBox = feet.getBoundingBox();
        if (feetBlockBox.getHeight() >= 1 && feetBlockBox.getWidthX() >= 1 && feetBlockBox.getWidthZ() >= 1) {
            return false;
        }
        final Block head = feet.getRelative(BlockFace.UP);
        if (isUnsafe(head.getType())) {
            return false;
        }
        final double feetBlockBoxMaxY = feetBlockBox.getMaxY();
        handleTeleportPlayer(set, player, target, mat, feetBlockBoxMaxY, isUp);
        return true;
    }

    private boolean isUnsafe(@NotNull Material mat) {
        return mat == Material.LAVA || mat.isOccluding();
    }

    private void handleTeleportPlayer(@NotNull Settings set, @NotNull Player player, @NotNull Block target, @NotNull Material mat, double feetBlockBoxMaxY, boolean isUp) {
        if (!player.hasPermission("blockelevators.use")) {
            if (canSendMessages(player.getUniqueId())) {
                player.sendActionBar(set.getMessage("No-Use-Permission"));
            }
            return;
        }
        if (isElevatorsCooldown(set, player)) {
            return;
        }
        final double destY = 1 + (feetBlockBoxMaxY - Math.floor(feetBlockBoxMaxY));
        final Location dest = target.getLocation().add(0.5, destY, 0.5);
        dest.setYaw(player.getYaw());
        dest.setPitch(player.getPitch());
        player.teleportAsync(dest).thenAccept(success -> {
            if (success) {
                final ElevatorSound sound = isUp ? set.getUpSound(mat) : set.getDownSound(mat);
                playElevatorSound(player, sound);
            }
        });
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
