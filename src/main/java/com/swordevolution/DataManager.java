package com.swordevolution;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class DataManager {

    private final SwordEvolution plugin;
    private final File file;
    private final FileConfiguration config;

    private final Map<UUID, Integer> kills = new HashMap<>();
    private final Map<UUID, Long> bannedUntil = new HashMap<>();

    public DataManager(SwordEvolution plugin) {
        this.plugin = plugin;
        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }
        this.file = new File(plugin.getDataFolder(), "data.yml");
        this.config = YamlConfiguration.loadConfiguration(file);
        load();
    }

    public void load() {
        kills.clear();
        bannedUntil.clear();

        if (config.contains("kills")) {
            for (String key : config.getConfigurationSection("kills").getKeys(false)) {
                try {
                    kills.put(UUID.fromString(key), config.getInt("kills." + key, 0));
                } catch (IllegalArgumentException ignored) {
                }
            }
        }

        if (config.contains("banned-until")) {
            for (String key : config.getConfigurationSection("banned-until").getKeys(false)) {
                try {
                    long expire = config.getLong("banned-until." + key, 0L);
                    if (expire > System.currentTimeMillis()) {
                        bannedUntil.put(UUID.fromString(key), expire);
                    }
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
    }

    public void save() {
        config.set("kills", null);
        for (Map.Entry<UUID, Integer> entry : kills.entrySet()) {
            config.set("kills." + entry.getKey(), entry.getValue());
        }

        config.set("banned-until", null);
        for (Map.Entry<UUID, Long> entry : bannedUntil.entrySet()) {
            if (entry.getValue() > System.currentTimeMillis()) {
                config.set("banned-until." + entry.getKey(), entry.getValue());
            }
        }

        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to save data.yml: " + e.getMessage());
        }
    }

    public int getKills(UUID uuid) {
        return kills.getOrDefault(uuid, 0);
    }

    public void setKills(UUID uuid, int amount) {
        kills.put(uuid, Math.max(0, amount));
        save();
    }

    public boolean isBanned(UUID uuid) {
        Long expire = bannedUntil.get(uuid);
        if (expire == null) {
            return false;
        }
        if (System.currentTimeMillis() >= expire) {
            bannedUntil.remove(uuid);
            save();
            return false;
        }
        return true;
    }

    public long getRemainingBanMinutes(UUID uuid) {
        Long expire = bannedUntil.get(uuid);
        if (expire == null) {
            return 0L;
        }
        long remainingMs = expire - System.currentTimeMillis();
        return Math.max(1L, (remainingMs + 59999L) / 60000L);
    }

    public void banForOneHour(UUID uuid) {
        long oneHourLater = System.currentTimeMillis() + (60L * 60L * 1000L);
        bannedUntil.put(uuid, oneHourLater);
        save();
    }
}
