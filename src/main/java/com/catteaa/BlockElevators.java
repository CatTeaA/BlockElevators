package com.catteaa;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bstats.bukkit.Metrics;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class BlockElevators extends JavaPlugin {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();
    private FileConfiguration messages;
    private Component prefix;
    private int cooldown;

    private final Map<Material, Integer> ELEVATOR_DISTANCES = new ConcurrentHashMap<>();
    private final Map<Material, ElevatorSound> UP_SOUNDS = new ConcurrentHashMap<>();
    private final Map<Material, ElevatorSound> DOWN_SOUNDS = new ConcurrentHashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadSettings();
        loadMessages();
        getServer().getPluginManager().registerEvents(new BlockElevatorsListener(this), this);
        new Metrics(this, 35929);
        final PluginCommand blockelevators = getCommand("blockelevators");
        if (blockelevators != null) {
            BlockElevatorsCommand executor = new BlockElevatorsCommand(this);
            blockelevators.setExecutor(executor);
            blockelevators.setTabCompleter(executor);
        }
        getLogger().info("Issue_Feedback: https://github.com/CatTeaA/BlockElevators/issues");
    }

    public void loadSettings() {
        loadElevators();
        cooldown = Math.max(0, getConfig().getInt("Cooldown", 0));
    }

    public void reloadSettings() {
        reloadConfig();
        loadSettings();
        loadMessages();
    }

    public void loadElevators() {
        ELEVATOR_DISTANCES.clear();
        UP_SOUNDS.clear();
        DOWN_SOUNDS.clear();
        final ConfigurationSection section = getConfig().getConfigurationSection("Elevators");
        if (section == null) {
            return;
        }
        for (String key : section.getKeys(false)) {
            final Material mat = Material.matchMaterial(key);
            if (mat == null || !section.getBoolean(key + ".enabled", true)) {
                continue;
            }
            final int distance = Math.max(2, section.getInt(key + ".distance", 16));
            ELEVATOR_DISTANCES.put(mat, distance);
            loadElevatorSound(section.getList(key + ".up-sound"), UP_SOUNDS, mat);
            loadElevatorSound(section.getList(key + ".down-sound"), DOWN_SOUNDS, mat);
        }
    }

    private void loadElevatorSound(List<?> values, @NotNull Map<Material, ElevatorSound> sounds, @NotNull Material mat) {
        if (values == null || values.isEmpty()) {
            return;
        }
        try {
            final Sound sound = Sound.valueOf(values.get(0).toString().toUpperCase(Locale.ROOT));
            float volume = values.size() > 1 ? Float.parseFloat(values.get(1).toString()) : 1.0f;
            float pitch = values.size() > 2 ? Float.parseFloat(values.get(2).toString()) : 1.0f;
            volume = Math.max(0.0f, volume);
            pitch = Math.max(0.0f, Math.min(2.0f, pitch));
            sounds.put(mat, new ElevatorSound(sound, volume, pitch));
        } catch (IllegalArgumentException e) {
            getLogger().warning("Invalid sound configuration for " + mat + ": " + values);
        }
    }

    public void loadMessages() {
        final File file = new File(getDataFolder(), "lang.yml");
        if (!file.exists()) {
            saveResource("lang.yml", false);
        }
        messages = YamlConfiguration.loadConfiguration(file);
        prefix = MINI_MESSAGE.deserialize(messages.getString("Prefix", ""));
    }

    public Component getMessage(String path) {
        return prefix.append(MINI_MESSAGE.deserialize(messages.getString(path, "")));
    }

    public int getDistance(Material mat) {
        return ELEVATOR_DISTANCES.getOrDefault(mat, 0);
    }

    public @Nullable ElevatorSound getUpSound(Material mat) {
        return UP_SOUNDS.get(mat);
    }

    public @Nullable ElevatorSound getDownSound(Material mat) {
        return DOWN_SOUNDS.get(mat);
    }

    public int getCooldown() {
        return cooldown;
    }

}
