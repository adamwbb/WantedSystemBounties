package com.webbservermc.wanted.database;

import com.webbservermc.wanted.WantedSystemBounties;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class YamlProvider implements DataProvider {
    private final WantedSystemBounties plugin;
    private File file;
    private FileConfiguration data;

    public YamlProvider(WantedSystemBounties plugin) {
        this.plugin = plugin;
    }

    @Override
    public void connect() {
        file = new File(plugin.getDataFolder(), "bounties.yml");
        if (!file.exists()) {
            try { file.createNewFile(); } catch (IOException e) { e.printStackTrace(); }
        }
        data = YamlConfiguration.loadConfiguration(file);
    }

    @Override
    public void disconnect() { saveData(); }

    private void saveData() {
        try { data.save(file); } catch (IOException e) { e.printStackTrace(); }
    }

    @Override
    public double getTotalBountySync(UUID uuid) {
        String path = uuid.toString();
        return data.getDouble(path + ".player_bounty", 0.0) + data.getDouble(path + ".auto_bounty", 0.0);
    }

    @Override
    public double getPlayerBountySync(UUID uuid) {
        return data.getDouble(uuid.toString() + ".player_bounty", 0.0);
    }

    @Override
    public void addPlayerBountyAsync(UUID target, UUID setter, double amount) {
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            String path = target.toString();
            double current = data.getDouble(path + ".player_bounty", 0.0);
            
            int mcDays = plugin.getConfig().getInt("settings.survival-time-minecraft-days", 10);
            int survivalSeconds = mcDays * 1200;
            
            data.set(path + ".player_bounty", current + amount);
            data.set(path + ".last_setter", setter.toString());
            data.set(path + ".survival_ticks", survivalSeconds);
            saveData();
        });
    }

    @Override
    public void addAutoBountyAsync(UUID target, double amount) {
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            String path = target.toString();
            double current = data.getDouble(path + ".auto_bounty", 0.0);
            data.set(path + ".auto_bounty", current + amount);
            saveData();
        });
    }

    @Override
    public void clearBountyAsync(UUID uuid) {
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            data.set(uuid.toString(), null);
            saveData();
        });
    }

    @Override
    public void clearPlayerBountyAsync(UUID uuid) {
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            data.set(uuid.toString() + ".player_bounty", 0.0);
            data.set(uuid.toString() + ".survival_ticks", 0);
            saveData();
        });
    }

    @Override
    public String getLastSetterSync(UUID uuid) {
        return data.getString(uuid.toString() + ".last_setter", "");
    }

    @Override
    public Map<UUID, Integer> getActiveSurvivalTicksSync() {
        Map<UUID, Integer> active = new HashMap<>();
        for (String key : data.getKeys(false)) {
            int ticks = data.getInt(key + ".survival_ticks", 0);
            if (ticks > 0) active.put(UUID.fromString(key), ticks);
        }
        return active;
    }

    @Override
    public void updateSurvivalTicksAsync(UUID uuid, int ticks) {
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            data.set(uuid.toString() + ".survival_ticks", ticks);
            saveData();
        });
    }

    @Override
    public Map<UUID, Double> getTopBounties(int limit) {
        Map<UUID, Double> tops = new HashMap<>();
        for (String key : data.getKeys(false)) {
            tops.put(UUID.fromString(key), getTotalBountySync(UUID.fromString(key)));
        }
        return tops; 
    }
}