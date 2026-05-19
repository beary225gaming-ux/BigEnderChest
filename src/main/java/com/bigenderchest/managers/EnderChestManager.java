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
    private final Map<UUID, UUID> adminViewMap = new HashMap<>();
    private final Map<UUID, Set<UUID>> targetToAdmins = new HashMap<>();
    private final File dataFolder;

    public static final String CHEST_TITLE = ChatColor.DARK_PURPLE + "BigEC:PlayerChest";
    public static final String ADMIN_TITLE_PREFIX = ChatColor.RED + "BigEC:Admin:";

    public EnderChestManager(BigEnderChest plugin) {
        this.plugin = plugin;
        this.rows = Math.max(1, Math.min(6, plugin.getConfig().getInt("enderchest-rows", 6)));
        this.dataFolder = new File(plugin.getDataFolder(), "enderchests");
        if (!dataFolder.exists()) dataFolder.mkdirs();
    }

    public int getRows() {
        return rows;
    }

    public int getSize() {
        return rows * 9;
    }

    private File getDataFile(UUID uuid) {
        return new File(dataFolder, uuid.toString() + ".yml");
    }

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

    public void openEnderChest(Player player) {
        ItemStack[] contents = loadEnderChest(player.getUniqueId());
        Inventory inv = Bukkit.createInventory(null, getSize(), CHEST_TITLE);
        inv.setContents(contents);
        player.openInventory(inv);
    }

    public void openAdminView(Player admin, OfflinePlayer target) {
        ItemStack[] contents = loadEnderChest(target.getUniqueId());
        String title = ADMIN_TITLE_PREFIX + (target.getName() != null ? target.getName() : target.getUniqueId());
        Inventory inv = Bukkit.createInventory(null, getSize(), title);
        inv.setContents(contents);

        adminViewMap.put(admin.getUniqueId(), target.getUniqueId());
        targetToAdmins.computeIfAbsent(target.getUniqueId(), k -> new HashSet<>()).add(admin.getUniqueId());

        admin.openInventory(inv);
    }

    public void handleClose(Player player, Inventory inventory) {
        UUID playerUUID = player.getUniqueId();

        if (adminViewMap.containsKey(playerUUID)) {
            UUID targetUUID = adminViewMap.remove(playerUUID);
            Set<UUID> admins = targetToAdmins.get(targetUUID);
            if (admins != null) admins.remove(playerUUID);

            saveEnderChest(targetUUID, inventory.getContents());

            Player targetPlayer = Bukkit.getPlayer(targetUUID);
            if (targetPlayer != null) {
                String openTitle = targetPlayer.getOpenInventory().getTitle();
                if (openTitle.equals(CHEST_TITLE)) {
                    targetPlayer.getOpenInventory().getTopInventory().setContents(inventory.getContents());
                }
            }

        } else {
            saveEnderChest(playerUUID, inventory.getContents());
        }
    }

    public boolean isInAdminView(UUID adminUUID) {
        return adminViewMap.containsKey(adminUUID);
    }

    public UUID getAdminViewTarget(UUID adminUUID) {
        return adminViewMap.get(adminUUID);
    }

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
