package com.catteaa;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class BlockElevatorsCommand implements CommandExecutor, TabCompleter {

    private final BlockElevators plugin;

    public BlockElevatorsCommand(BlockElevators plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, @NotNull Command command, @NotNull String label, String [] args) {
        if (!sender.hasPermission("blockelevators.reload")) {
            sender.sendMessage(plugin.getMessage("No-Command-Permission"));
            return true;
        }
        if (args.length != 1 || !args[0].equalsIgnoreCase("reload")) {
            sender.sendMessage(plugin.getMessage("Command-Usage"));
            return true;
        }
        plugin.reloadSettings();
        sender.sendMessage(plugin.getMessage("Reload-Success"));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, @NotNull Command command, @NotNull String alias, String [] args) {
        if (!sender.hasPermission("blockelevators.reload")) {
            return Collections.emptyList();
        }
        if (args.length == 1 && "reload".startsWith(args[0].toLowerCase(Locale.ROOT))) {
            return Collections.singletonList("reload");
        }
        return Collections.emptyList();
    }

}
