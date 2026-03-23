package com.webbservermc.wanted.database;

import com.webbservermc.wanted.WantedSystemBounties;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.bukkit.Bukkit;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class MySQLProvider implements DataProvider {

    private final WantedSystemBounties plugin;
    private HikariDataSource dataSource;

    public MySQLProvider(WantedSystemBounties plugin) {
        this.plugin = plugin;
    }

    @Override
    public void connect() throws Exception {
        String host = plugin.getConfig().getString("storage.mysql.host", "localhost");
        int port = plugin.getConfig().getInt("storage.mysql.port", 3306);
        String user = plugin.getConfig().getString("storage.mysql.username", "root");
        String pass = plugin.getConfig().getString("storage.mysql.password", "password");

        String setupUrl = "jdbc:mysql://" + host + ":" + port + "/?useSSL=false&allowPublicKeyRetrieval=true";
        try (Connection setupConn = DriverManager.getConnection(setupUrl, user, pass);
             Statement stmt = setupConn.createStatement()) {
            stmt.executeUpdate("CREATE DATABASE IF NOT EXISTS Bounty;");
            plugin.getLogger().info("Database 'Bounty' checked/created successfully.");
        }

        HikariConfig config = new HikariConfig();
        config.setJdbcUrl("jdbc:mysql://" + host + ":" + port + "/Bounty?useSSL=false&allowPublicKeyRetrieval=true");
        config.setUsername(user);
        config.setPassword(pass);
        config.setMaximumPoolSize(10);
        config.setMinimumIdle(2);
        config.setMaxLifetime(1800000); 
        config.setConnectionTimeout(10000); 

        dataSource = new HikariDataSource(config);
        createTable();
    }

    private void createTable() {
        String sql = "CREATE TABLE IF NOT EXISTS wanted_bounties (" +
                "uuid VARCHAR(36) PRIMARY KEY, " +
                "player_name VARCHAR(16), " +
                "player_bounty DECIMAL(10,2) DEFAULT 0.00, " +
                "auto_bounty DECIMAL(10,2) DEFAULT 0.00, " +
                "survival_ticks INT DEFAULT 0, " +
                "last_setter VARCHAR(36), " +
                "last_updated TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP" +
                ");";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.execute();
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to create wanted_bounties table: " + e.getMessage());
        }
    }

    @Override
    public void disconnect() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }

    @Override
    public double getTotalBountySync(UUID uuid) {
        String sql = "SELECT (player_bounty + auto_bounty) AS total FROM wanted_bounties WHERE uuid = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getDouble("total");
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return 0.0;
    }

    @Override
    public double getPlayerBountySync(UUID uuid) {
        String sql = "SELECT player_bounty FROM wanted_bounties WHERE uuid = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getDouble("player_bounty");
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return 0.0;
    }

    @Override
    public void addPlayerBountyAsync(UUID target, UUID setter, double amount) {
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            String sql = "INSERT INTO wanted_bounties (uuid, player_name, player_bounty, survival_ticks, last_setter) " +
                         "VALUES (?, ?, ?, ?, ?) " +
                         "ON DUPLICATE KEY UPDATE player_bounty = player_bounty + ?, survival_ticks = ?, last_setter = ?";
            
            String playerName = Bukkit.getOfflinePlayer(target).getName();
            
            int mcDays = plugin.getConfig().getInt("settings.survival-time-minecraft-days", 10);
            int survivalSeconds = mcDays * 1200; 
            
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                
                ps.setString(1, target.toString());
                ps.setString(2, playerName != null ? playerName : "Unknown");
                ps.setDouble(3, amount);
                ps.setInt(4, survivalSeconds);
                ps.setString(5, setter.toString());
                
                ps.setDouble(6, amount);
                ps.setInt(7, survivalSeconds);
                ps.setString(8, setter.toString());
                
                ps.executeUpdate();
            } catch (SQLException e) { e.printStackTrace(); }
        });
    }

    @Override
    public void addAutoBountyAsync(UUID target, double amount) {
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            String sql = "INSERT INTO wanted_bounties (uuid, player_name, auto_bounty) " +
                         "VALUES (?, ?, ?) " +
                         "ON DUPLICATE KEY UPDATE auto_bounty = auto_bounty + ?";
            
            String playerName = Bukkit.getOfflinePlayer(target).getName();
            
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, target.toString());
                ps.setString(2, playerName != null ? playerName : "Unknown");
                ps.setDouble(3, amount);
                ps.setDouble(4, amount);
                ps.executeUpdate();
            } catch (SQLException e) { e.printStackTrace(); }
        });
    }

    @Override
    public void clearBountyAsync(UUID uuid) {
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            String sql = "DELETE FROM wanted_bounties WHERE uuid = ?";
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, uuid.toString());
                ps.executeUpdate();
            } catch (SQLException e) { e.printStackTrace(); }
        });
    }

    @Override
    public void clearPlayerBountyAsync(UUID uuid) {
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            String sql = "UPDATE wanted_bounties SET player_bounty = 0.00, survival_ticks = 0 WHERE uuid = ?";
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, uuid.toString());
                ps.executeUpdate();
                cleanupEmptyRow(uuid);
            } catch (SQLException e) { e.printStackTrace(); }
        });
    }
    
    private void cleanupEmptyRow(UUID uuid) {
        String sql = "DELETE FROM wanted_bounties WHERE uuid = ? AND player_bounty <= 0 AND auto_bounty <= 0";
        // FIX: Added the missing "conn." below so it asks the database for the prepared statement.
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) { 
            ps.setString(1, uuid.toString());
            ps.executeUpdate();
        } catch (SQLException ignored) {}
    }

    @Override
    public String getLastSetterSync(UUID uuid) {
        String sql = "SELECT last_setter FROM wanted_bounties WHERE uuid = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getString("last_setter");
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return "";
    }

    @Override
    public Map<UUID, Integer> getActiveSurvivalTicksSync() {
        Map<UUID, Integer> active = new HashMap<>();
        String sql = "SELECT uuid, survival_ticks FROM wanted_bounties WHERE survival_ticks > 0";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                active.put(UUID.fromString(rs.getString("uuid")), rs.getInt("survival_ticks"));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return active;
    }

    @Override
    public void updateSurvivalTicksAsync(UUID uuid, int ticks) {
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            String sql = "UPDATE wanted_bounties SET survival_ticks = ? WHERE uuid = ?";
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, ticks);
                ps.setString(2, uuid.toString());
                ps.executeUpdate();
            } catch (SQLException e) { e.printStackTrace(); }
        });
    }

    @Override
    public Map<UUID, Double> getTopBounties(int limit) {
        Map<UUID, Double> tops = new HashMap<>();
        String sql = "SELECT uuid, (player_bounty + auto_bounty) AS total FROM wanted_bounties " +
                     "WHERE (player_bounty + auto_bounty) > 0 " +
                     "ORDER BY total DESC LIMIT ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    tops.put(UUID.fromString(rs.getString("uuid")), rs.getDouble("total"));
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return tops;
    }
}