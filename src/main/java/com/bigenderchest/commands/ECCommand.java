package com.bigenderchest.commands;

import com.bigenderchest.BigEnderChest;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;

public class ECCommand implements CommandExecutor {

    private final BigEnderChest plugin;

    public ECCommand(BigEnderChest plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("\u00A7cOnly players can use this command.");
            return true;
        }

        // OPs can always use /ec
        if (!player.isOp() && !hasAllowedPermission(player)) {
            player.sendMessage(plugin.getMessage("no-permission"));
            return true;
        }

        // Check if locked
        if (plugin.getLockManager().isLocked(player.getUniqueId())) {
            player.sendMessage(plugin.getMessage("chest-locked"));
            return true;
        }

        plugin.getEnderChestManager().openEnderChest(player);
        return true;
    }

    /**
     * Checks if the player has any of the allowed permissions listed in config.
     */
    private boolean hasAllowedPermission(Player player) {
        List<String> allowedPerms = plugin.getConfig().getStringList("ec-command-allowed-permissions");
        for (String perm : allowedPerms) {
            if (player.hasPermission(perm)) {
                return true;
            }
        }
        return false;
    }
}
