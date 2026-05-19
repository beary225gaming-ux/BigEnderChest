package com.bigenderchest.managers;

import com.bigenderchest.BigEnderChest;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class EnderChestManager {

    private final BigEnderChest plugin;
    private final int rows;
    private final Map<UUID, UUID> adminViewMap = new HashMap<>();
    private final Map<UUID, Set<UUID>> targetToAdmins = new HashMap<>();
    private final File dataFolder;

    // Internal identifiers used to track which inventories belong to us
    public static final String CHEST_KEY = "BigEC:PlayerChest";
    public static final String ADMIN_KEY = "BigEC:Admin:";

    // Track open inventory IDs per player so we can verify on close
    private final Map<UUID, String> openInventoryKey = new HashMap<>();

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

        Component title = Component.text("Ender Chest", NamedTextColor.LIGHT_PURPLE)
                .decoration(TextDecoration.ITALIC, false);

        Inventory inv = Bukkit.createInventory(null, getSize(), title);
        inv.setContents(contents);

        openInventoryKey.put(player.getUniqueId(), CHEST_KEY);
        player.openInventory(inv);
    }

    public void openAdminView(Player admin, OfflinePlayer target) {
        ItemStack[] contents = loadEnderChest(target.getUniqueId());
        String targetName = target.getName() != null ? target.getName() : target.getUniqueId().toString();

        Component title = Component.text("[Admin] ", NamedTextColor.RED)
                .decoration(TextDecoration.ITALIC, false)
                .append(Component.text(targetName, NamedTextColor.YELLOW)
                        .decoration(TextDecoration.ITALIC, false));

        Inventory inv = Bukkit.createInventory(null, getSize(), title);
        inv.setContents(contents);

        adminViewMap.put(admin.getUniqueId(), target.getUniqueId());
        targetToAdmins.computeIfAbsent(target.getUniqueId(), k -> new HashSet<>()).add(admin.getUniqueId());
        openInventoryKey.put(admin.getUniqueId(), ADMIN_KEY + targetName);

        admin.openInventory(inv);
    }

    public boolean isOurInventory(UUID playerUUID) {
        return openInventoryKey.containsKey(playerUUID);
    }

    public void handleClose(Player player, Inventory inventory) {
        UUID playerUUID = player.getUniqueId();

        // Remove the tracking entry regardless
        openInventoryKey.remove(playerUUID);

        if (adminViewMap.containsKey(playerUUID)) {
            UUID targetUUID = adminViewMap.remove(playerUUID);
            Set<UUID> admins = targetToAdmins.get(targetUUID);
            if (admins != null) admins.remove(playerUUID);

            saveEnderChest(targetUUID, inventory.getContents());

            // If target is online and has their chest open, refresh it live
            Player targetPlayer = Bukkit.getPlayer(targetUUID);
            if (targetPlayer != null && isOurInventory(targetUUID)) {
                targetPlayer.getOpenInventory().getTopInventory().setContents(inventory.getContents());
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
        openInventoryKey.clear();
    }
}
