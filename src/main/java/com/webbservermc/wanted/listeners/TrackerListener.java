package com.webbservermc.wanted.listeners;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.CompassMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.UUID;

public class TrackerListener implements Listener {

    private final Plugin plugin;
    private final NamespacedKey targetKey;

    public TrackerListener(Plugin plugin) {
        this.plugin = plugin;
        this.targetKey = new NamespacedKey(plugin, "bounty_target_uuid");
    }

    @EventHandler
    public void onTrackerGUIClick(InventoryClickEvent event) {
        if (event.getView().getTitle().equals(ChatColor.DARK_BLUE + "Select Target to Track")) {
            event.setCancelled(true);

            if (event.getCurrentItem() == null || event.getCurrentItem().getType() != Material.PLAYER_HEAD) return;

            Player clicker = (Player) event.getWhoClicked();
            
            String rawLore = event.getCurrentItem().getItemMeta().getLore().get(1);
            String uuidString = ChatColor.stripColor(rawLore).replace("UUID: ", "");
            
            Player target = Bukkit.getPlayer(UUID.fromString(uuidString));
            if (target == null) {
                clicker.sendMessage(ChatColor.RED + "That player is no longer online.");
                clicker.closeInventory();
                return;
            }

            ItemStack compass = new ItemStack(Material.COMPASS);
            CompassMeta meta = (CompassMeta) compass.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(ChatColor.DARK_RED + "Bounty Tracker: " + ChatColor.RED + target.getName());
                meta.getPersistentDataContainer().set(targetKey, PersistentDataType.STRING, target.getUniqueId().toString());
                compass.setItemMeta(meta);
            }
            
            clicker.getInventory().addItem(compass);
            clicker.closeInventory();
            clicker.sendMessage(ChatColor.GREEN + "You are now tracking " + target.getName() + ". Right-click the compass to update their location.");
        }
    }

    @EventHandler
    public void onCompassUse(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        
        ItemStack item = event.getItem();
        if (item == null || item.getType() != Material.COMPASS) return;

        ItemMeta rawMeta = item.getItemMeta();
        if (rawMeta == null || !rawMeta.getPersistentDataContainer().has(targetKey, PersistentDataType.STRING)) return;

        Player player = event.getPlayer();
        String targetUUID = rawMeta.getPersistentDataContainer().get(targetKey, PersistentDataType.STRING);
        Player target = Bukkit.getPlayer(UUID.fromString(targetUUID));

        if (target == null || !target.isOnline()) {
            player.sendMessage(ChatColor.RED + "The signal is lost. The target is offline or in hiding.");
            return;
        }

        if (!target.getWorld().equals(player.getWorld())) {
            player.sendMessage(ChatColor.RED + "The target is in another dimension. The compass spins wildly.");
            return;
        }

        CompassMeta compassMeta = (CompassMeta) rawMeta;
        compassMeta.setLodestone(target.getLocation());
        compassMeta.setLodestoneTracked(false); 
        item.setItemMeta(compassMeta);

        int distance = (int) player.getLocation().distance(target.getLocation());
        player.sendMessage(ChatColor.GREEN + "Compass updated! Target is " + distance + " blocks away.");
    }
}