package com.bigenderchest.listeners;

import com.bigenderchest.BigEnderChest;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerInteractEvent;

public class EnderChestListener implements Listener {

    private final BigEnderChest plugin;

    public EnderChestListener(BigEnderChest plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEnderChestOpen(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Block block = event.getClickedBlock();
        if (block == null || block.getType() != Material.ENDER_CHEST) return;

        Player player = event.getPlayer();

        if (plugin.getLockManager().isLocked(player.getUniqueId())) {
            event.setCancelled(true);
            player.sendMessage(plugin.getMessage("chest-locked"));
            return;
        }

        event.setCancelled(true);
        plugin.getEnderChestManager().openEnderChest(player);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;

        // Skip vanilla ender chests entirely
        if (event.getInventory().getType() == InventoryType.ENDER_CHEST) return;

        // Only save if this inventory was opened by our plugin
        if (plugin.getEnderChestManager().isOurInventory(player.getUniqueId())
                || plugin.getEnderChestManager().isInAdminView(player.getUniqueId())) {
            plugin.getEnderChestManager().handleClose(player, event.getInventory());
        }
    }
}
