package com.webbservermc.wanted.hooks.regions;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.regions.RegionContainer;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import com.webbservermc.wanted.hooks.RegionHook;
import org.bukkit.Location;
import org.bukkit.entity.Player;

public class WorldGuardHook implements RegionHook {

    @Override
    public String getPluginName() {
        return "WorldGuard";
    }

    @Override
    public boolean isSafeZone(Location loc) {
        RegionContainer container = WorldGuard.getInstance().getPlatform().getRegionContainer();
        RegionQuery query = container.createQuery();
        com.sk89q.worldedit.util.Location weLoc = BukkitAdapter.adapt(loc);
        
        return query.testState(weLoc, null, Flags.PVP) == false;
    }

    @Override
    public boolean isUnsanctionedKill(Player killer, Player victim, Location loc) {
        RegionContainer container = WorldGuard.getInstance().getPlatform().getRegionContainer();
        RegionQuery query = container.createQuery();
        com.sk89q.worldedit.util.Location weLoc = BukkitAdapter.adapt(loc);
        
        if (query.testState(weLoc, null, Flags.PVP) == true) {
            return false;
        }
        return true;
    }
}