package com.bigenderchest.managers;

import com.bigenderchest.BigEnderChest;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class EnderChestManager {

    private final BigEnderChest plugin;
    private final int rows;

    // Maps admin UUID -> target player UUID (for tracking admin views)
    private final Map<UUID, UUID> adminViewMap = new HashMap<>();

    // Maps target player UUID -> Set of admin UUIDs currently viewing
    private final Map<UUID, Set<UUID>> targetToAdmins = new HashMap<>();

    // Storage folder for enderchest data
    private final File dataFolder;

    public EnderChestManager(BigEnderChest plugin) {
        this.plugin = plugin;
        this.rows = Math.max(1, Math.min(6, plugin.getConfig().getInt("enderchest-rows", 6)));
        this.dataFolder = new File(plugin.getDataFolder(), "enderchests");
        if (!dataFolder.exists()) dataFolder.mkdirs();
    }

    // -------------------------------------------------------
    // Inventory size
    // -------------------------------------------------------

    public int getRows() {
        return rows;
    }

    public int getSize() {
        return rows * 9;
    }

    // -------------------------------------------------------
    // Data persistence
    // -------------------------------------------------------

    private File getDataFile(UUID uuid) {
        return new File(dataFolder, uuid.toString() + ".yml");
    }

    /**
     * Load a player's big enderchest contents from disk.
     */
    public ItemStack[] loadEnderChest(UUID uuid) {
        File file = getDataFile(uuid);
        ItemStack[] contents = new ItemStack[getSize()];
        if (!file.exists()) return contents;

        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        for (int i = 0; i < getSize(); i++) {
            if (config.contains("slot." + i)) {
                contents[i] = config.getItemStack("slot." + i);
            }
        }
        return contents;
    }

    /**
     * Save a player's big enderchest contents to disk.
     */
    public void saveEnderChest(UUID uuid, ItemStack[] contents) {
        File file = getDataFile(uuid);
        YamlConfiguration config = new YamlConfiguration();
        for (int i = 0; i < contents.length; i++) {
            if (contents[i] != null && contents[i].getType() != Material.AIR) {
                config.set("slot." + i, contents[i]);
            }
        }
        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to save enderchest for " + uuid + ": " + e.getMessage());
        }
    }

    // -------------------------------------------------------
    // Opening inventories
    // -------------------------------------------------------

    /**
     * Open the big enderchest for the player themselves.
     */
    public void openEnderChest(Player player) {
        ItemStack[] contents = loadEnderChest(player.getUniqueId());
        String title = ChatColor.DARK_PURPLE + "Ender Chest";
        Inventory inv = Bukkit.createInventory(null, getSize(), title);
        inv.setContents(contents);
        player.openInventory(inv);
    }

    /**
     * Open a target player's enderchest for an admin to view/edit.
     */
    public void openAdminView(Player admin, OfflinePlayer target) {
        ItemStack[] contents = loadEnderChest(target.getUniqueId());
        String title = ChatColor.RED + "[Admin] " + ChatColor.YELLOW + target.getName();
        Inventory inv = Bukkit.createInventory(null, getSize(), title);
        inv.setContents(contents);

        // Track admin view
        adminViewMap.put(admin.getUniqueId(), target.getUniqueId());
        targetToAdmins.computeIfAbsent(target.getUniqueId(), k -> new HashSet<>()).add(admin.getUniqueId());

        admin.openInventory(inv);
    }

    // -------------------------------------------------------
    // Inventory close handling
    // -------------------------------------------------------

    /**
     * Called when a player closes an inventory.
     * Saves the contents and cleans up tracking.
     */
    public void handleClose(Player player, Inventory inventory) {
        UUID playerUUID = player.getUniqueId();

        if (adminViewMap.containsKey(playerUUID)) {
            // Admin closed a target's chest view
            UUID targetUUID = adminViewMap.remove(playerUUID);
            Set<UUID> admins = targetToAdmins.get(targetUUID);
            if (admins != null) admins.remove(playerUUID);

            saveEnderChest(targetUUID, inventory.getContents());

            // If the target is online, refresh their open inventory if they have it open
            Player targetPlayer = Bukkit.getPlayer(targetUUID);
            if (targetPlayer != null && isEnderChestInventory(targetPlayer.getOpenInventory().getTopInventory())) {
                targetPlayer.getOpenInventory().getTopInventory().setContents(inventory.getContents());
            }

        } else if (isEnderChestInventory(inventory)) {
            // Regular player closed their own chest
            saveEnderChest(playerUUID, inventory.getContents());
        }
    }

    /**
     * Check if the inventory title belongs to this plugin's enderchest.
     */
    public boolean isEnderChestInventory(Inventory inventory) {
        if (inventory == null) return false;
        String title = inventory.getType().getDefaultTitle();
        // We identify our inventories by size match + not a container type
        // Since Paper uses custom titles, check via holder == null and size
        return inventory.getHolder() == null && inventory.getSize() == getSize();
    }

    /**
     * Check if a player is currently in an admin view session.
     */
    public boolean isInAdminView(UUID adminUUID) {
        return adminViewMap.containsKey(adminUUID);
    }

    /**
     * Get the target UUID an admin is viewing.
     */
    public UUID getAdminViewTarget(UUID adminUUID) {
        return adminViewMap.get(adminUUID);
    }

    /**
     * Close all open admin views (called on plugin disable).
     */
    public void closeAllAdminViews() {
        for (UUID adminUUID : new HashSet<>(adminViewMap.keySet())) {
            Player admin = Bukkit.getPlayer(adminUUID);
            if (admin != null && admin.isOnline()) {
                UUID targetUUID = adminViewMap.get(adminUUID);
                if (targetUUID != null) {
                    saveEnderChest(targetUUID, admin.getOpenInventory().getTopInventory().getContents());
                }
                admin.closeInventory();
            }
        }
        adminViewMap.clear();
        targetToAdmins.clear();
    }
}
