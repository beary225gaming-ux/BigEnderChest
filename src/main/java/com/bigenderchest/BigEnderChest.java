package com.bigenderchest;

import com.bigenderchest.commands.AdminECCommand;
import com.bigenderchest.commands.ECCommand;
import com.bigenderchest.commands.ECLockCommand;
import com.bigenderchest.commands.ECUnlockCommand;
import com.bigenderchest.listeners.EnderChestListener;
import com.bigenderchest.managers.EnderChestManager;
import com.bigenderchest.managers.LockManager;
import org.bukkit.plugin.java.JavaPlugin;

public class BigEnderChest extends JavaPlugin {

    private EnderChestManager enderChestManager;
    private LockManager lockManager;

    @Override
    public void onEnable() {
        // Save default config
        saveDefaultConfig();

        // Init managers
        enderChestManager = new EnderChestManager(this);
        lockManager = new LockManager(this);

        // Register listeners
        getServer().getPluginManager().registerEvents(new EnderChestListener(this), this);

        // Register commands
        getCommand("adminec").setExecutor(new AdminECCommand(this));
        getCommand("eclock").setExecutor(new ECLockCommand(this));
        getCommand("ecunlock").setExecutor(new ECUnlockCommand(this));
        getCommand("ec").setExecutor(new ECCommand(this));

        getLogger().info("BigEnderChest enabled! Enderchest rows: " + getConfig().getInt("enderchest-rows", 6));
    }

    @Override
    public void onDisable() {
        if (enderChestManager != null) {
            enderChestManager.closeAllAdminViews();
        }
        getLogger().info("BigEnderChest disabled.");
    }

    public EnderChestManager getEnderChestManager() {
        return enderChestManager;
    }

    public LockManager getLockManager() {
        return lockManager;
    }

    /**
     * Returns a config message with placeholders replaced.
     */
    public String getMessage(String key, String... replacements) {
        String msg = getConfig().getString("messages." + key, "&cMessage not found: " + key);
        msg = msg.replace("&", "\u00A7");
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            msg = msg.replace(replacements[i], replacements[i + 1]);
        }
        return msg;
    }
}
