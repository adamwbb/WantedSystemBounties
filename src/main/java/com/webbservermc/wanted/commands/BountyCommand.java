package com.webbservermc.wanted.commands;

import com.webbservermc.wanted.WantedSystemBounties;
import com.webbservermc.wanted.gui.BountyGUI;
import com.webbservermc.wanted.gui.TrackerGUI;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.UUID;

public class BountyCommand implements CommandExecutor {

    private final WantedSystemBounties plugin;
    private final HashMap<UUID, Long> cooldowns = new HashMap<>();

    public BountyCommand(WantedSystemBounties plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            sendHelpMenu(sender);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "reload":
                if (sender.hasPermission("bounty.admin")) {
                    plugin.reloadConfig();
                    sender.sendMessage(ChatColor.GREEN + "WantedSystemBounties config reloaded.");
                } else {
                    sender.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
                }
                return true;

            case "sync":
                if (sender.hasPermission("bounty.admin")) {
                    plugin.getDb().disconnect();
                    try { plugin.getDb().connect(); } catch (Exception ignored) {}
                    sender.sendMessage(ChatColor.GREEN + "Database connections forcefully synced/re-established.");
                } else {
                    sender.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
                }
                return true;

            case "remove":
                if (sender.hasPermission("bounty.admin")) {
                    if (args.length < 2) {
                        sender.sendMessage(ChatColor.RED + "Usage: /bounty remove <player>");
                        return true;
                    }
                    OfflinePlayer removeTarget = Bukkit.getOfflinePlayer(args[1]);
                    plugin.getDb().clearBountyAsync(removeTarget.getUniqueId());
                    sender.sendMessage(ChatColor.GREEN + "Cleared all bounties for " + removeTarget.getName());
                } else {
                    sender.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
                }
                return true;

            case "set":
                if (sender.hasPermission("bounty.admin")) {
                    if (args.length < 3) {
                        sender.sendMessage(ChatColor.RED + "Usage: /bounty set <player> <amount>");
                        return true;
                    }
                    OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
                    double amount;
                    try { amount = Double.parseDouble(args[2]); } catch (NumberFormatException e) {
                        sender.sendMessage(ChatColor.RED + "Invalid amount.");
                        return true;
                    }

                    plugin.getDb().addAutoBountyAsync(target.getUniqueId(), amount);
                    sender.sendMessage(ChatColor.GREEN + "System bounty of $" + amount + " set on " + target.getName());
                    Bukkit.broadcastMessage(ChatColor.DARK_RED + "[Wanted] " + ChatColor.RED + "The Kingdom has placed a system bounty of $" + amount + " on " + target.getName() + "!");
                } else {
                    sender.sendMessage(ChatColor.RED + "You do not have permission to use /bounty set. To place a bounty, use /bounty <player> <amount>.");
                }
                return true;

            case "board":
                if (sender instanceof Player && sender.hasPermission("bounty.player")) {
                    BountyGUI.openBoard(plugin, (Player) sender);
                } else {
                    sender.sendMessage(ChatColor.RED + "You do not have permission, or this command is player-only.");
                }
                return true;

            case "track":
                if (sender instanceof Player && sender.hasPermission("bounty.player")) {
                    TrackerGUI.openTracker(plugin, (Player) sender);
                } else {
                    sender.sendMessage(ChatColor.RED + "You do not have permission, or this command is player-only.");
                }
                return true;

            default:
                if (args.length == 2 && sender instanceof Player && sender.hasPermission("bounty.player")) {
                    Player player = (Player) sender;
                    OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
                    
                    if (player.getUniqueId().equals(target.getUniqueId())) {
                        player.sendMessage(ChatColor.RED + "You cannot place a bounty on yourself.");
                        return true;
                    }

                    double amount;
                    try { amount = Double.parseDouble(args[1]); } catch (NumberFormatException e) {
                        sender.sendMessage(ChatColor.RED + "Invalid amount.");
                        return true;
                    }

                    int cdMinutes = plugin.getConfig().getInt("settings.bounty-cooldown-minutes", 10);
                    int cdSeconds = cdMinutes * 60;

                    if (cooldowns.containsKey(player.getUniqueId())) {
                        long secondsLeft = ((cooldowns.get(player.getUniqueId()) / 1000) + cdSeconds) - (System.currentTimeMillis() / 1000);
                        if (secondsLeft > 0) {
                            player.sendMessage(ChatColor.RED + "You must wait " + secondsLeft + " seconds before placing another bounty.");
                            return true;
                        }
                    }

                    if (!plugin.getEconomy().has(player, amount)) {
                        player.sendMessage(ChatColor.RED + "You do not have enough funds to place this bounty.");
                        return true;
                    }

                    double taxPercent = plugin.getConfig().getDouble("settings.bounty-tax-percent", 0.0);
                    double taxAmount = amount * (taxPercent / 100.0);
                    double finalBounty = amount - taxAmount;

                    plugin.getEconomy().withdrawPlayer(player, amount);
                    plugin.getDb().addPlayerBountyAsync(target.getUniqueId(), player.getUniqueId(), finalBounty);
                    cooldowns.put(player.getUniqueId(), System.currentTimeMillis());

                    String formattedFinal = String.format("%.2f", finalBounty);
                    String formattedAmount = String.format("%.2f", amount);

                    if (taxPercent > 0) {
                        player.sendMessage(ChatColor.GREEN + "You paid $" + formattedAmount + " to place a bounty. After a " + taxPercent + "% tax, a $" + formattedFinal + " bounty was placed on " + target.getName() + ".");
                    } else {
                        player.sendMessage(ChatColor.GREEN + "You placed a $" + formattedFinal + " bounty on " + target.getName() + ".");
                    }
                    
                    if (target.isOnline()) {
                        target.getPlayer().sendMessage(ChatColor.DARK_RED + "There has been a bounty placed on your head. Try to survive.");
                    }
                } else {
                    sendHelpMenu(sender);
                }
                return true;
        }
    }

    private void sendHelpMenu(CommandSender sender) {
        sender.sendMessage(ChatColor.DARK_RED + "--- Wanted System Bounties ---");
        if (sender.hasPermission("bounty.player")) {
            sender.sendMessage(ChatColor.RED + "/bounty <player> <amount>" + ChatColor.WHITE + " - Place a bounty on a player.");
            sender.sendMessage(ChatColor.RED + "/bounty board" + ChatColor.WHITE + " - View active bounties.");
            sender.sendMessage(ChatColor.RED + "/bounty track" + ChatColor.WHITE + " - Get a compass to track an online bounty.");
        }
        if (sender.hasPermission("bounty.admin")) {
            sender.sendMessage(ChatColor.DARK_GRAY + "/bounty set <player> <amount>" + ChatColor.GRAY + " - Admin: Set an auto-bounty.");
            sender.sendMessage(ChatColor.DARK_GRAY + "/bounty remove <player>" + ChatColor.GRAY + " - Admin: Remove all bounties from a player.");
            sender.sendMessage(ChatColor.DARK_GRAY + "/bounty sync" + ChatColor.GRAY + " - Force database sync.");
            sender.sendMessage(ChatColor.DARK_GRAY + "/bounty reload" + ChatColor.GRAY + " - Reload config files.");
        }
    }
}