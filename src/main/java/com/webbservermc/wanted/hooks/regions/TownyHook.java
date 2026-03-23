package com.webbservermc.wanted.hooks.regions;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.TownyWorld;
import com.webbservermc.wanted.hooks.RegionHook;
import org.bukkit.Location;
import org.bukkit.entity.Player;

public class TownyHook implements RegionHook {

    @Override
    public String getPluginName() {
        return "Towny";
    }

    @Override
    public boolean isSafeZone(Location loc) {
        return TownyAPI.getInstance().isPVP(loc) == false;
    }

    @Override
    public boolean isUnsanctionedKill(Player killer, Player victim, Location loc) {
        TownyWorld world = TownyAPI.getInstance().getTownyWorld(loc.getWorld().getName());
        if (world != null && world.isForcePVP()) {
            return false; 
        }
        return true;
    }
}