package com.webbservermc.wanted.listeners;

import com.webbservermc.wanted.WantedSystemBounties;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public class ConnectionListener implements Listener {
    private final WantedSystemBounties plugin;

    public ConnectionListener(WantedSystemBounties plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            double totalBounty = plugin.getDb().getTotalBountySync(player.getUniqueId());
            
            if (totalBounty > 0) {
                String formatted = String.format("%.2f", totalBounty);
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    Bukkit.broadcastMessage(ChatColor.DARK_RED + "[Wanted] " + ChatColor.RED + player.getName() + 
                            " has joined with a $" + formatted + " bounty on their head. Go hunt them down and restore peace to the kingdom!");
                });
            }
        });
    }
}