# WantedSystemBounties
![Version](https://img.shields.io/badge/version-1.0.0-red)
![API](https://img.shields.io/badge/api-1.13-green)

Medieval bounty system featuring 10-day survival scaling and "Crimes Against the Kingdom" automation.

### Why it was created
Most bounty plugins rely solely on player-to-player interaction. **WantedSystemBounties** was built to enforce world laws. By integrating with **Citizens** and **Sentinel**, the system automatically flags players for "Crimes Against the Kingdom" (NPC/Villager murder), creating a dynamic environment where the world reacts to player actions.

### What it does
* **10-Day Survival Scaling:** Outlaws must survive 10 Minecraft days to clear their "Wanted" status without being caught.
* **Automated Bounties:** Configurable chances for bounties to be placed automatically following player, villager, or guard murders.
* **Multi-Plugin Hooks:** Native support for **Factions**, **Towny**, **WorldGuard**, and **Citizens**.
* **Dual Storage:** Supports high-speed **MySQL** for WebUI sync or **FlatFile** for standalone servers.

### Installation
1. Download the latest `WantedSystemBounties.jar` from [Releases](https://github.com/adamwbb/WantedSystemBounties/releases).
2. **Requirements:** Ensure **Vault** is installed. (Optional: Citizens, Sentinel, Towny, Factions).
3. Place the jar in your `/plugins` folder and restart.
4. Configure your MySQL credentials in `config.yml` to sync with the **MCStatsPlusWeb** board.

### Commands & Permissions
* `/bounty board` — View active bounties. (`bounty.player`)
* `/bounty track` — Purchase tracking tools. (`bounty.player`)
* `/bounty set <player> <amount>` — Set a manual bounty. (`bounty.admin`)
* `/bounty reload|sync` — Administrative management. (`bounty.admin`)

### Configuration
```yaml
# Wanted System Bounties - Main Configuration
storage:
  type: MYSQL 
  mysql:
    host: "127.0.0.1"
    database: "bounty"

settings:
  survival-time-minecraft-days: 10 
  bounty-tax-percent: 10.0 

# Automated System Bounties (Crimes Against the Kingdom)
auto-bounties:
  chances:
    player-murder: 10.0
    villager-murder: 50.0
    guard-murder: 100.0 # Requires Citizens/Sentinel NPC named "guard"
