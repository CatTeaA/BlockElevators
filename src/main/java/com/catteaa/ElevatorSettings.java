package com.catteaa;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class ElevatorSettings {

    private static final ElevatorSettings EMPTY = new ElevatorSettings(Map.of(), Map.of(), Map.of(), Map.of(), Set.of());
    private final Map<Material, Integer> minDistances;
    private final Map<Material, Integer> maxDistances;
    private final Map<Material, ElevatorSound> upSounds;
    private final Map<Material, ElevatorSound> downSounds;
    private final Set<String> disabledWorlds;

    public ElevatorSettings(Map<Material, Integer> minDistances, Map<Material, Integer> maxDistances,
                            Map<Material, ElevatorSound> upSounds, Map<Material, ElevatorSound> downSounds,
                            Set<String> disabledWorlds) {
        this.minDistances = Map.copyOf(minDistances);
        this.maxDistances = Map.copyOf(maxDistances);
        this.upSounds = Map.copyOf(upSounds);
        this.downSounds = Map.copyOf(downSounds);
        this.disabledWorlds = Set.copyOf(disabledWorlds);
    }

    public static ElevatorSettings empty() {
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
}
