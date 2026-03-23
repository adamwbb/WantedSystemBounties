package com.webbservermc.wanted.database;

import java.util.Map;
import java.util.UUID;

public interface DataProvider {
    void connect() throws Exception;
    void disconnect();
    
    double getTotalBountySync(UUID uuid);
    double getPlayerBountySync(UUID uuid);
    void addPlayerBountyAsync(UUID target, UUID setter, double amount);
    void addAutoBountyAsync(UUID target, double amount);
    
    void clearBountyAsync(UUID uuid);
    void clearPlayerBountyAsync(UUID uuid);
    
    String getLastSetterSync(UUID uuid);
    
    Map<UUID, Integer> getActiveSurvivalTicksSync();
    void updateSurvivalTicksAsync(UUID uuid, int ticks);
    
    Map<UUID, Double> getTopBounties(int limit);
}