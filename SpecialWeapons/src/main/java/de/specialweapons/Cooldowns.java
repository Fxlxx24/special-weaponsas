package de.specialweapons;

import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;

/** Per-player, per-weapon cooldowns. */
public final class Cooldowns {

    private final Map<String, Long> expiry = new HashMap<>();

    private String key(Player player, Weapon weapon) {
        return player.getUniqueId() + ":" + weapon.id();
    }

    /** Milliseconds left on the cooldown, or 0 if the weapon is ready. */
    public long remainingMillis(Player player, Weapon weapon) {
        String key = key(player, weapon);
        Long until = expiry.get(key);
        if (until == null) {
            return 0L;
        }
        long remaining = until - System.currentTimeMillis();
        if (remaining <= 0L) {
            expiry.remove(key);
            return 0L;
        }
        return remaining;
    }

    public void start(Player player, Weapon weapon, double seconds) {
        if (seconds <= 0.0) {
            return;
        }
        expiry.put(key(player, weapon), System.currentTimeMillis() + (long) (seconds * 1000.0));
    }
}
