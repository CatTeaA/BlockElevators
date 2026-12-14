package com.catteaa;

import java.io.File;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.bstats.bukkit.Metrics;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class BlockElevators extends JavaPlugin {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    private static volatile Settings settings = Settings.empty();

    private static final boolean isPaper = isPaper();

    private static boolean isPaper() {
        try {
            Class.forName("com.destroystokyo.paper.event.player.PlayerJumpEvent", false,  BlockElevators.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException ignored) {
            return false;
        }
    }

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadSettings();
        PluginManager pm = getServer().getPluginManager();
        pm.registerEvents(new BlockElevatorsListener(this), this);
//        if (isPaper) {
//            pm.registerEvents(new PaperListener(), this);
//        } else {
            pm.registerEvents(new SpigotListener(), this);
//        }
        new Metrics(this, 35929);
        final PluginCommand blockelevators = getCommand("blockelevators");
        if (blockelevators != null) {
            final BlockElevatorsCommand executor = new BlockElevatorsCommand(this);
            blockelevators.setExecutor(executor);
            blockelevators.setTabCompleter(executor);
        }
        final ConsoleCommandSender sender = getServer().getConsoleSender();
        sender.sendMessage(MINI_MESSAGE.deserialize("<green>BlockElevators has been enabled!"));
        sender.sendMessage(MINI_MESSAGE.deserialize("<yellow>Issue_Feedback: <white>https://github.com/CatTeaA/BlockElevators/issues"));
    }

    public void reloadSettings() {
        saveDefaultConfig();
        reloadConfig();
        loadSettings();
    }

    private void loadSettings() {
        final Map<Material, Integer> minDistances = new HashMap<>();
        final Map<Material, Integer> maxDistances = new HashMap<>();
        final Map<Material, ElevatorSound> upSounds = new HashMap<>();
        final Map<Material, ElevatorSound> downSounds = new HashMap<>();
        final Set<String> disabledWorlds = new HashSet<>();
        final FileConfiguration config = getConfig();
        final ConfigurationSection section = config.getConfigurationSection("Elevators");
        if (section != null) {
            for (String key : section.getKeys(false)) {
                final Material mat = Material.matchMaterial(key);
                if (mat == null) {
                    getLogger().warning("Invalid elevator material: " + key);
                    continue;
                }
                if (!mat.isBlock()) {
                    getLogger().warning("Elevator material is not a block: " + key);
                    continue;
                }
                if (!section.getBoolean(key + ".enabled", true)) {
                    continue;
                }
                final int minDistance = Math.min(1024, Math.max(2, section.getInt(key + ".min-distance", 2)));
                final int maxDistance = Math.min(1024, Math.max(minDistance, section.getInt(key + ".max-distance", 16)));
                minDistances.put(mat, minDistance);
                maxDistances.put(mat, maxDistance);
                loadElevatorSound(section.getList(key + ".up-sound"), upSounds, mat);
                loadElevatorSound(section.getList(key + ".down-sound"), downSounds, mat);
            }
        }
        for (String world : config.getStringList("Disabled-Worlds")) {
            disabledWorlds.add(world.toLowerCase(Locale.ROOT));
        }
        final File file = new File(getDataFolder(), "lang.yml");
        if (!file.exists()) {
            saveResource("lang.yml", false);
        }
        final FileConfiguration lang = YamlConfiguration.loadConfiguration(file);
        final Component prefix = MINI_MESSAGE.deserialize(lang.getString("Prefix", ""));
        final Map<String, Component> messages = new HashMap<>();
        for (String key : lang.getKeys(false)) {
            if (!key.equals("Prefix")) {
                messages.put(key, MINI_MESSAGE.deserialize(lang.getString(key, "")));
            }
        }
        final int cooldown = Math.max(0, getConfig().getInt("Cooldown", 0));
        settings = new Settings(minDistances, maxDistances, upSounds, downSounds, disabledWorlds, prefix, messages, cooldown);
    }

    private void loadElevatorSound(@Nullable List<?> values, @NotNull Map<Material, ElevatorSound> sounds, @NotNull Material mat) {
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

    public static @NotNull Settings getSettings() {
        return settings;
    }

}
