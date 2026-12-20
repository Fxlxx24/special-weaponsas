# SpecialWeapons

Paper plugin (1.21.x, Java 21) that adds four special weapons. Everything is in English.

| Weapon | Item | How it works |
|---|---|---|
| **Frost Horn** | Goat Horn | Right-click: everyone within 8 blocks is frozen in place for 3-5 seconds (cooldown 20s) |
| **Stormcaller Bow** | Bow | Arrows call down lightning where they land and damage everything near the impact (cooldown 4s) |
| **Seismic Mace** | Mace | Your hit sends a shockwave: nearby enemies take damage and are launched (cooldown 8s) |
| **Blink Blade** | Netherite Sword | Right-click: teleports you up to 10 blocks forward in the direction you look (cooldown 5s) |

Frozen players cannot walk, jump or use weapons. They can still look around and fall.
Mobs are frozen by switching their AI off for the duration. Creative and spectator players are never affected.

## Install
1. Put `SpecialWeapons.jar` into the `plugins/` folder and restart the server.
2. `plugins/SpecialWeapons/config.yml` is created automatically. After editing it, run `/sw reload`.

## Commands (admin only, permission `specialweapons.admin`, default OP)
- `/sw list` - shows all weapon ids
- `/sw give <player> <weapon> [amount]` - gives a weapon (`frost_horn`, `storm_bow`, `seismic_mace`, `blink_blade`)
- `/sw reload` - reloads the config

Aliases: `/sw`, `/weapons`.

## Permissions
- `specialweapons.use` (default: everyone) - allows using the weapons
- `specialweapons.admin` (default: OP) - give and reload

## Selling the weapons with Shopkeepers
The weapons carry a hidden marker. Put the real item into the shop trade:
1. `/sw give YOURNAME frost_horn`
2. Open the Shopkeepers editor of an admin shop and place the item as the trade result.
3. Set the price and close the editor.

## Build
`mvn package` creates `target/SpecialWeapons.jar`. On GitHub the included workflow builds it for you.
