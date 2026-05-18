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
import org.bukkit.inventory.Inventory;

public class EnderChestListener implements Listener {

    private final BigEnderChest plugin;

    public EnderChestListener(BigEnderChest plugin) {
        this.plugin = plugin;
    }

    /**
     * Intercept right-clicking an ender chest block to open the big version instead.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEnderChestOpen(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Block block = event.getClickedBlock();
        if (block == null || block.getType() != Material.ENDER_CHEST) return;

        Player player = event.getPlayer();

        // Check if locked
        if (plugin.getLockManager().isLocked(player.getUniqueId())) {
            event.setCancelled(true);
            player.sendMessage(plugin.getMessage("chest-locked"));
            return;
        }

        // Cancel vanilla open and open big chest
        event.setCancelled(true);
        plugin.getEnderChestManager().openEnderChest(player);
    }

    /**
     * Save inventory when closed.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;

        Inventory inventory = event.getInventory();

        // Only handle our custom-sized inventories (not vanilla ender chest which is 27)
        if (inventory.getType() == InventoryType.ENDER_CHEST) return;
        if (inventory.getSize() != plugin.getEnderChestManager().getSize()
                && !plugin.getEnderChestManager().isInAdminView(player.getUniqueId())) return;

        plugin.getEnderChestManager().handleClose(player, inventory);
    }
}
