package com.webbservermc.wanted.gui;

import com.webbservermc.wanted.WantedSystemBounties;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class BountyGUI {

    public static void openBoard(WantedSystemBounties plugin, Player player) {
        Inventory inv = Bukkit.createInventory(null, 54, ChatColor.DARK_RED + "Wanted: Dead or Alive");

        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            Map<UUID, Double> topBounties = plugin.getDb().getTopBounties(54);

            plugin.getServer().getScheduler().runTask(plugin, () -> {
                for (Map.Entry<UUID, Double> entry : topBounties.entrySet()) {
                    if (entry.getValue() <= 0) continue;

                    OfflinePlayer target = Bukkit.getOfflinePlayer(entry.getKey());
                    ItemStack skull = new ItemStack(Material.PLAYER_HEAD);
                    SkullMeta meta = (SkullMeta) skull.getItemMeta();
                    
                    if (meta != null) {
                        meta.setOwningPlayer(target);
                        meta.setDisplayName(ChatColor.RED + "Wanted: " + ChatColor.WHITE + (target.getName() != null ? target.getName() : "Unknown"));
                        
                        List<String> lore = new ArrayList<>();
                        lore.add(ChatColor.GRAY + "Reward: " + ChatColor.GOLD + "$" + entry.getValue());
                        lore.add("");
                        lore.add(ChatColor.YELLOW + "Click to track this outlaw.");
                        meta.setLore(lore);
                        
                        skull.setItemMeta(meta);
                    }
                    inv.addItem(skull);
                }
                player.openInventory(inv);
            });
        });
    }
}