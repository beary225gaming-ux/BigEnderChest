package com.bigenderchest.commands;

import com.bigenderchest.BigEnderChest;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ECLockCommand implements CommandExecutor {

    private final BigEnderChest plugin;

    public ECLockCommand(BigEnderChest plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player admin)) {
            sender.sendMessage("\u00A7cOnly players can use this command.");
            return true;
        }

        if (!admin.isOp()) {
            admin.sendMessage(plugin.getMessage("no-permission"));
            return true;
        }

        if (args.length < 1) {
            admin.sendMessage(plugin.getMessage("usage-eclock"));
            return true;
        }

        String targetName = args[0];

        @SuppressWarnings("deprecation")
        OfflinePlayer target = Bukkit.getOfflinePlayer(targetName);

        if (!target.hasPlayedBefore() && Bukkit.getPlayer(targetName) == null) {
            admin.sendMessage(plugin.getMessage("player-not-found", "{player}", targetName));
            return true;
        }

        String displayName = target.getName() != null ? target.getName() : targetName;

        if (plugin.getLockManager().isLocked(target.getUniqueId())) {
            admin.sendMessage(plugin.getMessage("chest-already-locked", "{player}", displayName));
            return true;
        }

        plugin.getLockManager().lock(target.getUniqueId());
        admin.sendMessage(plugin.getMessage("chest-locked-admin", "{player}", displayName));

        // Force close if they have the chest open
        Player onlineTarget = Bukkit.getPlayer(target.getUniqueId());
        if (onlineTarget != null && onlineTarget.isOnline()) {
            onlineTarget.closeInventory();
            onlineTarget.sendMessage(plugin.getMessage("chest-locked"));
        }

        return true;
    }
}
