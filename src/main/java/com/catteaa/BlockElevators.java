package com.catteaa;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bstats.bukkit.Metrics;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class BlockElevators extends JavaPlugin {

    private volatile ElevatorSettings elevatorSettings = ElevatorSettings.empty();
    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();
    private FileConfiguration messages;
    private Component prefix;
    private volatile int cooldown;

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
        ConsoleCommandSender sender = getServer().getConsoleSender();
        sender.sendMessage(MINI_MESSAGE.deserialize("<green>BlockElevators has been enabled!"));
        sender.sendMessage(MINI_MESSAGE.deserialize("<yellow>Issue_Feedback: <white>https://github.com/CatTeaA/BlockElevators/issues"));
    }

    public void loadSettings() {
        loadElevators();
        cooldown = Math.max(0, getConfig().getInt("Cooldown", 0));
    }

    public void reloadSettings() {
        if (!new File(getDataFolder(), "config.yml").exists()) {
            saveDefaultConfig();
        }
        reloadConfig();
        loadSettings();
        loadMessages();
    }

    public void loadElevators() {
        final Map<Material, Integer> minDistances = new HashMap<>();
        final Map<Material, Integer> maxDistances = new HashMap<>();
        final Map<Material, ElevatorSound> upSounds = new HashMap<>();
        final Map<Material, ElevatorSound> downSounds = new HashMap<>();
        final Set<String> disabledWorlds = new HashSet<>();
        for (String world : getConfig().getStringList("Disabled-Worlds")) {
            disabledWorlds.add(world.toLowerCase(Locale.ROOT));
        }
        final ConfigurationSection section = getConfig().getConfigurationSection("Elevators");
        if (section != null) {
            for (String key : section.getKeys(false)) {
                final Material mat = Material.matchMaterial(key);
                if (mat == null || !section.getBoolean(key + ".enabled", true)) {
                    continue;
                }
                final int minDistance = Math.max(2, section.getInt(key + ".min-distance", 2));
                final int maxDistance = Math.max(minDistance, section.getInt(key + ".max-distance", 16));
                minDistances.put(mat, minDistance);
                maxDistances.put(mat, maxDistance);
                loadElevatorSound(section.getList(key + ".up-sound"), upSounds, mat);
                loadElevatorSound(section.getList(key + ".down-sound"), downSounds, mat);
            }
        }
        elevatorSettings = new ElevatorSettings(minDistances, maxDistances, upSounds, downSounds, disabledWorlds);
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

    public @Nullable ElevatorSound getUpSound(Material mat) {
        return elevatorSettings.getUpSound(mat);
    }

    public @Nullable ElevatorSound getDownSound(Material mat) {
        return elevatorSettings.getDownSound(mat);
    }

    public ElevatorSettings getElevatorSettings() {
        return elevatorSettings;
    }

    public int getCooldown() {
        return cooldown;
    }

}
