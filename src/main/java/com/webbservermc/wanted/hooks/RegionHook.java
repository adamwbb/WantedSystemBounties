package com.webbservermc.wanted.hooks;

import org.bukkit.Location;
import org.bukkit.entity.Player;

public interface RegionHook {
    String getPluginName();

    boolean isSafeZone(Location loc);

    boolean isUnsanctionedKill(Player killer, Player victim, Location loc);
}