package com.webbservermc.wanted;

import com.webbservermc.wanted.commands.BountyCommand;
import com.webbservermc.wanted.database.DataProvider;
import com.webbservermc.wanted.database.MySQLProvider;
import com.webbservermc.wanted.database.YamlProvider;
import com.webbservermc.wanted.hooks.EssentialsXHook;
import com.webbservermc.wanted.hooks.RegionHook;
import com.webbservermc.wanted.hooks.regions.FactionsHook;
import com.webbservermc.wanted.hooks.regions.TownyHook;
import com.webbservermc.wanted.hooks.regions.WorldGuardHook;
import com.webbservermc.wanted.listeners.CombatListener;
import com.webbservermc.wanted.listeners.ConnectionListener;
import com.webbservermc.wanted.listeners.TrackerListener;
import com.webbservermc.wanted.tasks.SurvivalTask;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

public class WantedSystemBounties extends JavaPlugin {

    private Economy econ = null;
    private DataProvider db;
    
    public boolean hasCitizens = false;
    public EssentialsXHook essentialsHook;
    private final List<RegionHook> regionHooks = new ArrayList<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();

        if (!setupEconomy()) {
            getLogger().severe("Vault dependency not found! Disabling plugin.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        if (getServer().getPluginManager().getPlugin("Citizens") != null) hasCitizens = true;
        essentialsHook = new EssentialsXHook(this);

        registerHooks();

        String storageType = getConfig().getString("storage.type", "YAML").toUpperCase();
        
        if (storageType.equals("MYSQL")) {
            try {
                db = new MySQLProvider(this);
                db.connect();
                getLogger().info("Successfully connected to MySQL database.");
            } catch (Exception e) {
                getLogger().severe("=====================================================");
                getLogger().severe("Config is set to MYSQL with no valid database connection.");
                getLogger().severe("Falling back to Flat File. Please modify your config.yml.");
                getLogger().severe("=====================================================");
                db = new YamlProvider(this);
                try { db.connect(); } catch (Exception ignored) {}
            }
        } else {
            db = new YamlProvider(this);
            try { db.connect(); } catch (Exception ignored) {}
            getLogger().info("Using YAML flat-file storage.");
        }

        getCommand("bounty").setExecutor(new BountyCommand(this));
        
        getServer().getPluginManager().registerEvents(new CombatListener(this), this);
        getServer().getPluginManager().registerEvents(new ConnectionListener(this), this);
        getServer().getPluginManager().registerEvents(new TrackerListener(this), this);

        new SurvivalTask(this).runTaskTimer(this, 20L, 20L);
    }

    @Override
    public void onDisable() {
        if (db != null) db.disconnect();
    }

    private boolean setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) return false;
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) return false;
        econ = rsp.getProvider();
        return econ != null;
    }

    private void registerHooks() {
        if (getServer().getPluginManager().getPlugin("Factions") != null) {
            regionHooks.add(new FactionsHook());
            getLogger().info("Hooked into FactionsUUID.");
        }
        if (getServer().getPluginManager().getPlugin("Towny") != null) {
            regionHooks.add(new TownyHook());
            getLogger().info("Hooked into Towny.");
        }
        if (getServer().getPluginManager().getPlugin("WorldGuard") != null) {
            regionHooks.add(new WorldGuardHook());
            getLogger().info("Hooked into WorldGuard.");
        }
    }

    public boolean isSafeZone(org.bukkit.Location loc) {
        for (RegionHook hook : regionHooks) {
            if (hook.isSafeZone(loc)) return true;
        }
        return false;
    }

    public boolean isUnsanctionedKill(org.bukkit.entity.Player killer, org.bukkit.entity.Player victim, org.bukkit.Location loc) {
        if (regionHooks.isEmpty()) return true; 

        for (RegionHook hook : regionHooks) {
            if (!hook.isUnsanctionedKill(killer, victim, loc)) {
                return false; 
            }
        }
        return true;
    }

    public Economy getEconomy() { return econ; }
    public DataProvider getDb() { return db; }
}