package de.specialweapons;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Freezes players and mobs in place for a short time.
 * Players are held by cancelling their movement (see WeaponListener).
 * Mobs get their AI switched off and switched back on afterwards. A hidden marker on the mob
 * makes sure the AI is restored even if the mob was unloaded or the server restarted meanwhile.
 */
public final class FreezeManager {

    private final SpecialWeaponsPlugin plugin;
    private final NamespacedKey frozenKey;
    private final Map<UUID, Long> frozenUntil = new HashMap<>();
    private BukkitTask task;

    public FreezeManager(SpecialWeaponsPlugin plugin) {
        this.plugin = plugin;
        this.frozenKey = new NamespacedKey(plugin, "frozen");
    }

    public void start() {
        restoreAllLoaded();
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 2L, 2L);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        List<UUID> ids = new ArrayList<>(frozenUntil.keySet());
        frozenUntil.clear();
        for (UUID id : ids) {
            Entity entity = Bukkit.getEntity(id);
            if (entity != null) {
                release(entity);
            }
        }
    }

    public boolean isFrozen(Entity entity) {
        Long until = frozenUntil.get(entity.getUniqueId());
        return until != null && until > System.currentTimeMillis();
    }

    /** Freezes the target for the given time. Freezing an already frozen target only extends it. */
    public void freeze(LivingEntity target, long millis) {
        UUID id = target.getUniqueId();
        long until = System.currentTimeMillis() + millis;

        Long existing = frozenUntil.get(id);
        if (existing != null) {
            if (until > existing) {
                frozenUntil.put(id, until);
            }
            return;
        }

        if (target instanceof Player) {
            Player player = (Player) target;
            Vector velocity = player.getVelocity();
            player.setVelocity(new Vector(0.0, Math.min(0.0, velocity.getY()), 0.0));
            plugin.bar(player, "frozen");
        } else {
            // Mobs that already have no AI are immobile anyway: leave them alone.
            if (!target.hasAI()) {
                return;
            }
            target.setAI(false);
            target.getPersistentDataContainer().set(frozenKey, PersistentDataType.BYTE, (byte) 1);
        }
        frozenUntil.put(id, until);
    }

    /** Forgets a frozen entry without any message (used when a player dies). */
    public void clear(UUID id) {
        frozenUntil.remove(id);
    }

    /** Called for entities that just loaded: restores mobs that were left frozen. */
    public void restoreStale(Entity entity) {
        if (entity instanceof Player || !(entity instanceof LivingEntity)) {
            return;
        }
        if (frozenUntil.containsKey(entity.getUniqueId())) {
            return;
        }
        restore((LivingEntity) entity);
    }

    private void restoreAllLoaded() {
        for (World world : Bukkit.getWorlds()) {
            for (LivingEntity entity : world.getLivingEntities()) {
                restoreStale(entity);
            }
        }
    }

    private void tick() {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<UUID, Long>> iterator = frozenUntil.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Long> entry = iterator.next();
            Entity entity = Bukkit.getEntity(entry.getKey());

            if (entity == null || !entity.isValid()) {
                // Gone, dead or unloaded. A frozen mob gets fixed when it loads again.
                iterator.remove();
                continue;
            }
            if (now >= entry.getValue()) {
                iterator.remove();
                release(entity);
                continue;
            }

            Location center = entity.getLocation().add(0.0, entity.getHeight() / 2.0, 0.0);
            entity.getWorld().spawnParticle(Particle.SNOWFLAKE, center, 4, 0.3, 0.4, 0.3, 0.0);
        }
    }

    private void release(Entity entity) {
        if (entity instanceof Player) {
            plugin.bar((Player) entity, "released");
        } else if (entity instanceof LivingEntity) {
            restore((LivingEntity) entity);
        }
    }

    private void restore(LivingEntity entity) {
        PersistentDataContainer container = entity.getPersistentDataContainer();
        if (container.has(frozenKey, PersistentDataType.BYTE)) {
            entity.setAI(true);
            container.remove(frozenKey);
        }
    }
}
