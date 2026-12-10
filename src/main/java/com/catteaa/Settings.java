package com.catteaa;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import org.jetbrains.annotations.Nullable;


public final class Settings {

    private static final Settings EMPTY = new Settings(Map.of(), Map.of(), Map.of(), Map.of(), Set.of(), Component.empty(), Map.of(), 0);

    private final Map<Material, Integer> minDistances;
    private final Map<Material, Integer> maxDistances;
    private final Map<Material, ElevatorSound> upSounds;
    private final Map<Material, ElevatorSound> downSounds;
    private final Set<String> disabledWorlds;

    private final Component prefix;
    private final Map<String, Component> messages;
    private final int cooldown;

    public Settings(final Map<Material, Integer> minDistances, final Map<Material, Integer> maxDistances,
                    final Map<Material, ElevatorSound> upSounds, final Map<Material, ElevatorSound> downSounds, final Set<String> disabledWorlds,
                    final Component prefix, final Map<String, Component> messages, final int cooldown) {
        this.minDistances = Map.copyOf(minDistances);
        this.maxDistances = Map.copyOf(maxDistances);
        this.upSounds = Map.copyOf(upSounds);
        this.downSounds = Map.copyOf(downSounds);
        this.disabledWorlds = Set.copyOf(disabledWorlds);

        this.prefix = prefix;
        final Map<String, Component> prefixedMessages = new HashMap<>(messages.size());
        messages.forEach((key, message) -> prefixedMessages.put(key, prefix.append(message)));
        this.messages = Map.copyOf(prefixedMessages);
        this.cooldown = cooldown;
    }

    public static Settings empty() {
        return EMPTY;
    }

    public int getMinDistance(Material mat) {
        return minDistances.getOrDefault(mat, 0);
    }

    public int getMaxDistance(Material mat) {
        return maxDistances.getOrDefault(mat, 0);
    }

    public @Nullable ElevatorSound getUpSound(Material mat) {
        return upSounds.get(mat);
    }

    public @Nullable ElevatorSound getDownSound(Material mat) {
        return downSounds.get(mat);
    }

    public boolean isWorldDisabled(Player player) {
        return !disabledWorlds.isEmpty() && disabledWorlds.contains(player.getWorld().getName().toLowerCase(Locale.ROOT));
    }

    public Component getMessage(String path) {
        return messages.getOrDefault(path, prefix);
    }

    public int getCooldown() {
        return cooldown;
    }

}