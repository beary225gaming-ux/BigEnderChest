package com.bigenderchest.managers;

import com.bigenderchest.BigEnderChest;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class LockManager {

    private final BigEnderChest plugin;
    private final File lockFile;
    private final Set<UUID> lockedPlayers = new HashSet<>();

    public LockManager(BigEnderChest plugin) {
        this.plugin = plugin;
        this.lockFile = new File(plugin.getDataFolder(), "locked.yml");
        load();
    }

    public boolean isLocked(UUID uuid) {
        return lockedPlayers.contains(uuid);
    }

    public void lock(UUID uuid) {
        lockedPlayers.add(uuid);
        save();
    }

    public void unlock(UUID uuid) {
        lockedPlayers.remove(uuid);
        save();
    }

    private void load() {
        if (!lockFile.exists()) return;
        YamlConfiguration config = YamlConfiguration.loadConfiguration(lockFile);
        var list = config.getStringList("locked");
        for (String s : list) {
            try {
                lockedPlayers.add(UUID.fromString(s));
            } catch (IllegalArgumentException ignored) {}
        }
    }

    private void save() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("locked", lockedPlayers.stream().map(UUID::toString).toList());
        try {
            config.save(lockFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to save lock data: " + e.getMessage());
        }
    }
}
