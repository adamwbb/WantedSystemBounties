package com.webbservermc.wanted.hooks.regions;

import dev.kitteh.factions.FPlayers;
import dev.kitteh.factions.FPlayer;
import dev.kitteh.factions.Factions;
import dev.kitteh.factions.Faction;
import com.webbservermc.wanted.hooks.RegionHook;
import org.bukkit.Location;
import org.bukkit.entity.Player;

public class FactionsHook implements RegionHook {

    @Override
    public String getPluginName() {
        return "Factions";
    }

    @Override
    public boolean isSafeZone(Location loc) {
        Faction faction = Factions.factions().getAt(loc);
        return faction != null && faction.isSafeZone();
    }

    @Override
    public boolean isUnsanctionedKill(Player killer, Player victim, Location loc) {
        Faction locFaction = Factions.factions().getAt(loc);
        FPlayer fKiller = FPlayers.fPlayers().get(killer);

        if (locFaction.isWarZone()) {
            return false; 
        }

        if (locFaction.isWilderness()) {
            return true; 
        }

        if (locFaction.isSafeZone()) {
            return true;
        }

        // FIX: Removed the broken Relation import entirely and converted the output to a string
        if (fKiller.faction().relationTo(locFaction).toString().toUpperCase().contains("ENEMY")) {
            return false;
        }

        return true;
    }
}