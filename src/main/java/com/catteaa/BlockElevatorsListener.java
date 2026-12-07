package com.catteaa;

import com.destroystokyo.paper.event.player.PlayerJumpEvent;

import net.kyori.adventure.text.TextReplacementConfig;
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
    public void onPlayerQuit(PlayerQuitEvent event) {
        final UUID uuid = event.getPlayer().getUniqueId();
        elevatorsCooldowns.remove(uuid);
        messagesCooldown.remove(uuid);
    }

    @EventHandler
    public void onPlayerJump(PlayerJumpEvent event) {
        final ElevatorSettings settings = plugin.getElevatorSettings();
        final Player player = event.getPlayer();
        if (settings.isWorldDisabled(player)) {
            return;
        }
        final Block block = event.getFrom().getBlock().getRelative(BlockFace.DOWN);
        final Material mat = block.getType();
        final int minDistance = settings.getMinDistance(mat);
        if (minDistance < 2) {
            return;
        }
        final World world = block.getWorld();
        final int x = block.getX();
        final int y = block.getY();
        final int z = block.getZ();
        final int worldMaxHeight = world.getMaxHeight();
        final int maxDistance = settings.getMaxDistance(mat);
        for (int i = minDistance + 1; i <= maxDistance + 1 && y + i < worldMaxHeight; i++) {
            final Block target = world.getBlockAt(x, y + i, z);
            if (target.getType() != mat) {
                continue;
            }
            final Block feet = target.getRelative(BlockFace.UP);
            if (isUnsafe(feet.getType())) {
                continue;
            }
            final BoundingBox feetBlockBox = feet.getBoundingBox();
            if (feetBlockBox.getHeight() >= 1 && feetBlockBox.getWidthX() >= 1 && feetBlockBox.getWidthZ() >= 1) {
                continue;
            }
            if (isUnsafe(feet.getRelative(BlockFace.UP).getType())) {
                continue;
            }
            handleTeleportPlayer(player, target, mat, feetBlockBox.getMaxY(), true);
            return;
        }
    }

    @EventHandler
    public void onPlayerToggleSneak(PlayerToggleSneakEvent event) {
        if (!event.isSneaking()) {
            return;
        }
        final ElevatorSettings settings = plugin.getElevatorSettings();
        final Player player = event.getPlayer();
        if (settings.isWorldDisabled(player)) {
            return;
        }
        if (player.getGameMode() == GameMode.SPECTATOR) {
            return;
        }
        final Block block = player.getLocation().getBlock().getRelative(BlockFace.DOWN);
        final Material mat = block.getType();
        final int minDistance = settings.getMinDistance(mat);
        if (minDistance < 2) {
            return;
        }
        final World world = block.getWorld();
        final int x = block.getX();
        final int y = block.getY();
        final int z = block.getZ();
        final int maxDistance = settings.getMaxDistance(mat);
        for (int i = minDistance + 1; i <= maxDistance + 1 && y - i >= world.getMinHeight(); i++) {
            final Block target = world.getBlockAt(x, y - i, z);
            if (target.getType() != mat) {
                continue;
            }
            final Block feet = target.getRelative(BlockFace.UP);
            if (isUnsafe(feet.getType())) {
                continue;
            }
            final BoundingBox feetBlockBox = feet.getBoundingBox();
            if (feetBlockBox.getHeight() >= 1 && feetBlockBox.getWidthX() >= 1 && feetBlockBox.getWidthZ() >= 1) {
                continue;
            }
            if (isUnsafe(feet.getRelative(BlockFace.UP).getType())) {
                continue;
            }
            handleTeleportPlayer(player, target, mat, feetBlockBox.getMaxY(), false);
            return;
        }
    }

    private boolean isUnsafe(@NotNull Material mat) {
        return mat == Material.LAVA || mat.isOccluding();
    }

    private void handleTeleportPlayer(@NotNull Player player, @NotNull Block target, @NotNull Material mat, double feetBlockBoxMaxY, boolean isUp) {
        if (!player.hasPermission("blockelevators.use")) {
            if (canSendMessages(player.getUniqueId())) {
                player.sendActionBar(plugin.getMessage("No-Use-Permission"));
            }
            return;
        }
        final int cooldown = plugin.getCooldown();
        if (cooldown > 0 && isElevatorsCooldown(player, cooldown)) {
            return;
        }
        final double destY = 1 + (feetBlockBoxMaxY - Math.floor(feetBlockBoxMaxY));
        final Location dest = target.getLocation().add(0.5, destY, 0.5);
        dest.setYaw(player.getYaw());
        dest.setPitch(player.getPitch());
        player.teleportAsync(dest).thenAccept(success -> {
            if (success) {
                final ElevatorSound sound = isUp ? plugin.getUpSound(mat) : plugin.getDownSound(mat);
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

    private boolean isElevatorsCooldown(@NotNull Player player, int cooldown) {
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
