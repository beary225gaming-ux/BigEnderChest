package com.bigenderchest.commands;

import com.bigenderchest.BigEnderChest;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class AdminECCommand implements CommandExecutor {

    private final BigEnderChest plugin;

    public AdminECCommand(BigEnderChest plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        // Must be a player
        if (!(sender instanceof Player admin)) {
            sender.sendMessage("\u00A7cOnly players can use this command.");
            return true;
        }

        // Must be op
        if (!admin.isOp()) {
            admin.sendMessage(plugin.getMessage("no-permission"));
            return true;
        }

        if (args.length < 1) {
            admin.sendMessage(plugin.getMessage("usage-adminec"));
            return true;
        }

        String targetName = args[0];

        // Try online player first, then offline
        @SuppressWarnings("deprecation")
        OfflinePlayer target = Bukkit.getOfflinePlayer(targetName);

        if (!target.hasPlayedBefore() && Bukkit.getPlayer(targetName) == null) {
            admin.sendMessage(plugin.getMessage("player-not-found", "{player}", targetName));
            return true;
        }

        admin.sendMessage(plugin.getMessage("admin-ec-opened", "{player}", target.getName() != null ? target.getName() : targetName));
        plugin.getEnderChestManager().openAdminView(admin, target);
        return true;
    }
}
