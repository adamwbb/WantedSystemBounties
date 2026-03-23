package com.webbservermc.wanted.tasks;

import com.webbservermc.wanted.WantedSystemBounties;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Map;
import java.util.UUID;

public class SurvivalTask extends BukkitRunnable {
    private final WantedSystemBounties plugin;

    public SurvivalTask(WantedSystemBounties plugin) {
        this.plugin = plugin;
    }

    @Override
    public void run() {
        Map<UUID, Integer> activeBounties = plugin.getDb().getActiveSurvivalTicksSync();

        for (Map.Entry<UUID, Integer> entry : activeBounties.entrySet()) {
            Player player = Bukkit.getPlayer(entry.getKey());
            
            if (player != null && player.isOnline()) {
                if (plugin.essentialsHook.isAfk(player)) continue;
                if (plugin.isSafeZone(player.getLocation())) continue;

                int remainingTicks = entry.getValue() - 1;

                if (remainingTicks <= 0) {
                    double bountyAmount = plugin.getDb().getPlayerBountySync(player.getUniqueId());
                    plugin.getEconomy().depositPlayer(player, bountyAmount);
                    plugin.getDb().clearPlayerBountyAsync(player.getUniqueId());
                    
                    Bukkit.broadcastMessage(ChatColor.GREEN + player.getName() + " survived their bounty and kept the $" + bountyAmount + "!");
                } else {
                    plugin.getDb().updateSurvivalTicksAsync(player.getUniqueId(), remainingTicks);
                }
            }
        }
    }
}