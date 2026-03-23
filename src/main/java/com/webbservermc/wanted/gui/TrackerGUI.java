package com.webbservermc.wanted.gui;

import com.webbservermc.wanted.WantedSystemBounties;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class TrackerGUI {

    public static void openTracker(WantedSystemBounties plugin, Player player) {
        Inventory inv = Bukkit.createInventory(null, 54, ChatColor.DARK_BLUE + "Select Target to Track");

        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            Map<UUID, Double> topBounties = plugin.getDb().getTopBounties(200);

            plugin.getServer().getScheduler().runTask(plugin, () -> {
                for (Map.Entry<UUID, Double> entry : topBounties.entrySet()) {
                    if (entry.getValue() <= 0) continue;

                    Player target = Bukkit.getPlayer(entry.getKey());
                    if (target == null || !target.isOnline()) continue;

                    ItemStack skull = new ItemStack(Material.PLAYER_HEAD);
                    SkullMeta meta = (SkullMeta) skull.getItemMeta();
                    
                    if (meta != null) {
                        meta.setOwningPlayer(target);
                        meta.setDisplayName(ChatColor.RED + target.getName());
                        
                        List<String> lore = new ArrayList<>();
                        lore.add(ChatColor.GRAY + "Reward: " + ChatColor.GOLD + "$" + entry.getValue());
                        lore.add(ChatColor.DARK_GRAY + "UUID: " + target.getUniqueId().toString()); 
                        lore.add("");
                        lore.add(ChatColor.YELLOW + "Click to receive Tracking Compass.");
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