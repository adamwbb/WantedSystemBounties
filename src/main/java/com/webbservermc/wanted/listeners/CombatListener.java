package com.webbservermc.wanted.listeners;

import com.webbservermc.wanted.WantedSystemBounties;
import net.citizensnpcs.api.CitizensAPI;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.concurrent.ThreadLocalRandom;

public class CombatListener implements Listener {
    private final WantedSystemBounties plugin;

    public CombatListener(WantedSystemBounties plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();

        if (killer == null) return;
        if (plugin.hasCitizens && CitizensAPI.getNPCRegistry().isNPC(killer)) return;

        double totalBounty = plugin.getDb().getTotalBountySync(victim.getUniqueId());

        if (totalBounty > 0) {
            String setterUUID = plugin.getDb().getLastSetterSync(victim.getUniqueId());
            if (killer.getUniqueId().toString().equals(setterUUID)) {
                killer.sendMessage(ChatColor.RED + "You cannot claim a bounty you placed yourself!");
                return;
            }

            plugin.getEconomy().depositPlayer(killer, totalBounty);
            plugin.getDb().clearBountyAsync(victim.getUniqueId());

            Bukkit.broadcastMessage(ChatColor.GOLD + killer.getName() + " has claimed the $" + totalBounty + " bounty on " + victim.getName() + "!");

            ItemStack skull = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) skull.getItemMeta();
            if (meta != null) {
                meta.setOwningPlayer(victim);
                skull.setItemMeta(meta);
            }
            event.getDrops().add(skull);

        } else {
            if (plugin.isUnsanctionedKill(killer, victim, killer.getLocation())) {
                double chance = plugin.getConfig().getDouble("auto-bounties.chances.player-murder", 10.0);
                if (ThreadLocalRandom.current().nextDouble(100) < chance) {
                    double amount = plugin.getConfig().getDouble("auto-bounties.amounts.player-murder", 500.0);
                    addAutoBounty(killer, amount);
                }
            }
        }
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        Player killer = event.getEntity().getKiller();
        if (killer == null) return;

        if (plugin.hasCitizens && CitizensAPI.getNPCRegistry().isNPC(event.getEntity())) {
            String npcName = ChatColor.stripColor(event.getEntity().getCustomName());
            if (npcName != null && npcName.toLowerCase().contains("guard")) {
                double chance = plugin.getConfig().getDouble("auto-bounties.chances.guard-murder", 100.0);
                if (ThreadLocalRandom.current().nextDouble(100) < chance) {
                    double amount = plugin.getConfig().getDouble("auto-bounties.amounts.guard-murder", 1000.0);
                    addAutoBounty(killer, amount);
                }
            }
            return;
        }

        if (event.getEntityType() == EntityType.VILLAGER) {
            double chance = plugin.getConfig().getDouble("auto-bounties.chances.villager-murder", 50.0);
            if (ThreadLocalRandom.current().nextDouble(100) < chance) {
                double amount = plugin.getConfig().getDouble("auto-bounties.amounts.villager-murder", 250.0);
                addAutoBounty(killer, amount);
            }
        }
    }

    private void addAutoBounty(Player killer, double amount) {
        plugin.getDb().addAutoBountyAsync(killer.getUniqueId(), amount);
        killer.sendMessage(ChatColor.RED + "An automated bounty of $" + amount + " has been placed on your head for your crimes!");
    }
}