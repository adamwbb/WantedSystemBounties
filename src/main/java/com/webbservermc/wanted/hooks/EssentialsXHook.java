package com.webbservermc.wanted.hooks;

import com.earth2me.essentials.Essentials;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public class EssentialsXHook {
    private Essentials ess;
    private boolean enabled = false;

    public EssentialsXHook(Plugin plugin) {
        Plugin p = plugin.getServer().getPluginManager().getPlugin("Essentials");
        if (p != null) {
            ess = (Essentials) p;
            enabled = true;
            plugin.getLogger().info("EssentialsX hook established. AFK tracking enabled.");
        }
    }

    public boolean isAfk(Player player) {
        if (!enabled) return false;
        return ess.getUser(player).isAfk();
    }
}