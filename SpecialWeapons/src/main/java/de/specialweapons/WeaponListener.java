package de.specialweapons;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.projectiles.ProjectileSource;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

public final class WeaponListener implements Listener {

    private final SpecialWeaponsPlugin plugin;

    public WeaponListener(SpecialWeaponsPlugin plugin) {
        this.plugin = plugin;
    }

    // ================================================================ helpers

    private boolean canUse(Player player, Weapon weapon) {
        if (!player.hasPermission("specialweapons.use")) {
            plugin.bar(player, "no-permission");
            return false;
        }
        if (plugin.freeze().isFrozen(player)) {
            plugin.bar(player, "frozen-cannot-use");
            return false;
        }
        long remaining = plugin.cooldowns().remainingMillis(player, weapon);
        if (remaining > 0L) {
            String seconds = String.format(Locale.ROOT, "%.1f", remaining / 1000.0);
            plugin.bar(player, "on-cooldown", "%seconds%", seconds);
            return false;
        }
        return true;
    }

    /** Targets that weapons may affect: living things, but not armor stands or creative/spectator players. */
    private boolean isValidTarget(Entity entity) {
        if (!(entity instanceof LivingEntity)) {
            return false;
        }
        if (entity instanceof ArmorStand) {
            return false;
        }
        if (entity instanceof Player) {
            GameMode mode = ((Player) entity).getGameMode();
            if (mode == GameMode.CREATIVE || mode == GameMode.SPECTATOR) {
                return false;
            }
        }
        return true;
    }

    // ============================================== right-click: Horn and Blade

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        Weapon weapon = plugin.items().weaponOf(event.getItem());
        if (weapon != Weapon.FROST_HORN && weapon != Weapon.BLINK_BLADE) {
            return;
        }

        Player player = event.getPlayer();

        // Let players open chests, doors and so on normally (sneak to use the weapon instead).
        if (action == Action.RIGHT_CLICK_BLOCK && !player.isSneaking()) {
            Block clicked = event.getClickedBlock();
            if (clicked != null && clicked.getType().isInteractable()) {
                return;
            }
        }

        event.setCancelled(true);

        if (!canUse(player, weapon)) {
            return;
        }
        if (weapon == Weapon.FROST_HORN) {
            useHorn(player);
        } else {
            useBlink(player);
        }
    }

    // ===================================================================== Horn

    private void useHorn(Player player) {
        FileConfiguration config = plugin.getConfig();
        double radius = Math.max(1.0, config.getDouble("weapons.frost_horn.radius", 8.0));
        int minSeconds = Math.max(1, config.getInt("weapons.frost_horn.min-seconds", 3));
        int maxSeconds = Math.max(minSeconds, config.getInt("weapons.frost_horn.max-seconds", 5));
        double cooldown = config.getDouble("weapons.frost_horn.cooldown-seconds", 20.0);

        plugin.cooldowns().start(player, Weapon.FROST_HORN, cooldown);

        World world = player.getWorld();
        Location center = player.getLocation();

        world.playSound(center, Sound.EVENT_RAID_HORN, 3.0f, 1.0f);
        for (int i = 0; i < 36; i++) {
            double angle = Math.toRadians(i * 10.0);
            Location point = center.clone().add(Math.cos(angle) * radius, 0.2, Math.sin(angle) * radius);
            world.spawnParticle(Particle.SNOWFLAKE, point, 3, 0.1, 0.1, 0.1, 0.0);
        }

        int hit = 0;
        for (Entity entity : player.getNearbyEntities(radius, radius, radius)) {
            if (!isValidTarget(entity)) {
                continue;
            }
            LivingEntity target = (LivingEntity) entity;
            if (target.getLocation().distanceSquared(center) > radius * radius) {
                continue;
            }
            long millis = ThreadLocalRandom.current().nextLong(minSeconds * 1000L, maxSeconds * 1000L + 1L);
            plugin.freeze().freeze(target, millis);
            hit++;
        }

        plugin.bar(player, "horn-used", "%count%", String.valueOf(hit));
    }

    /** Frozen players cannot move sideways or jump (they can still fall and look around). */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (!plugin.freeze().isFrozen(player)) {
            return;
        }
        Location from = event.getFrom();
        Location to = event.getTo();
        if (to == null) {
            return;
        }
        boolean movedSideways = from.getX() != to.getX() || from.getZ() != to.getZ();
        boolean movedUp = to.getY() > from.getY();
        if (!movedSideways && !movedUp) {
            return;
        }
        Location fixed = to.clone();
        fixed.setX(from.getX());
        fixed.setZ(from.getZ());
        if (movedUp) {
            fixed.setY(from.getY());
        }
        event.setTo(fixed);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        plugin.freeze().clear(event.getEntity().getUniqueId());
    }

    @EventHandler
    public void onEntitiesLoad(EntitiesLoadEvent event) {
        for (Entity entity : event.getEntities()) {
            plugin.freeze().restoreStale(entity);
        }
    }

    // ===================================================================== Bow

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            return;
        }
        Player player = (Player) event.getEntity();
        Weapon weapon = plugin.items().weaponOf(event.getBow());
        if (weapon != Weapon.STORM_BOW) {
            return;
        }
        if (!canUse(player, weapon)) {
            event.setCancelled(true);
            return;
        }
        double cooldown = plugin.getConfig().getDouble("weapons.storm_bow.cooldown-seconds", 4.0);
        plugin.cooldowns().start(player, weapon, cooldown);
        plugin.items().markStormArrow(event.getProjectile());
    }

    @EventHandler(ignoreCancelled = true)
    public void onProjectileHit(ProjectileHitEvent event) {
        Projectile projectile = event.getEntity();
        if (!plugin.items().isStormArrow(projectile)) {
            return;
        }
        // Only strike once per arrow
        plugin.items().unmarkStormArrow(projectile);

        Location impact;
        if (event.getHitEntity() != null) {
            impact = event.getHitEntity().getLocation();
        } else {
            impact = projectile.getLocation();
        }
        World world = impact.getWorld();
        if (world == null) {
            return;
        }

        double radius = Math.max(0.5, plugin.getConfig().getDouble("weapons.storm_bow.radius", 3.0));
        double damage = plugin.getConfig().getDouble("weapons.storm_bow.damage", 6.0);

        ProjectileSource source = projectile.getShooter();
        Player shooter = null;
        if (source instanceof Player) {
            shooter = (Player) source;
        }

        // Visual and sound only: the damage below is dealt by the plugin, no fire is started.
        world.strikeLightningEffect(impact);

        for (Entity entity : world.getNearbyEntities(impact, radius, radius, radius)) {
            if (!isValidTarget(entity)) {
                continue;
            }
            if (shooter != null && entity.getUniqueId().equals(shooter.getUniqueId())) {
                continue;
            }
            LivingEntity target = (LivingEntity) entity;
            if (target.getLocation().distanceSquared(impact) > radius * radius) {
                continue;
            }
            if (shooter != null) {
                target.damage(damage, shooter);
            } else {
                target.damage(damage);
            }
        }

        // Arrows stuck in a block are removed, arrows that hit something are handled by the game.
        if (event.getHitBlock() != null) {
            projectile.remove();
        }
    }

    // ==================================================================== Mace

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMaceHit(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player)) {
            return;
        }
        if (event.getCause() != DamageCause.ENTITY_ATTACK) {
            return;
        }
        if (!isValidTarget(event.getEntity())) {
            return;
        }

        Player attacker = (Player) event.getDamager();
        LivingEntity victim = (LivingEntity) event.getEntity();

        Weapon weapon = plugin.items().weaponOf(attacker.getInventory().getItemInMainHand());
        if (weapon != Weapon.SEISMIC_MACE) {
            return;
        }
        if (!attacker.hasPermission("specialweapons.use") || plugin.freeze().isFrozen(attacker)) {
            return;
        }
        if (plugin.cooldowns().remainingMillis(attacker, weapon) > 0L) {
            return;
        }

        FileConfiguration config = plugin.getConfig();
        double radius = Math.max(1.0, config.getDouble("weapons.seismic_mace.radius", 4.0));
        double damage = config.getDouble("weapons.seismic_mace.damage", 4.0);
        double launch = config.getDouble("weapons.seismic_mace.launch-strength", 0.9);
        double cooldown = config.getDouble("weapons.seismic_mace.cooldown-seconds", 8.0);

        // Start the cooldown first: the shockwave damage below would otherwise trigger this handler again.
        plugin.cooldowns().start(attacker, weapon, cooldown);

        Location center = victim.getLocation();
        World world = center.getWorld();
        if (world == null) {
            return;
        }
        world.playSound(center, Sound.BLOCK_ANVIL_LAND, 1.5f, 0.6f);
        world.spawnParticle(Particle.CLOUD, center, 40, radius / 2.0, 0.2, radius / 2.0, 0.05);

        List<LivingEntity> affected = new ArrayList<>();
        affected.add(victim);
        for (Entity entity : victim.getNearbyEntities(radius, radius, radius)) {
            if (!isValidTarget(entity)) {
                continue;
            }
            if (entity.getUniqueId().equals(attacker.getUniqueId())) {
                continue;
            }
            LivingEntity target = (LivingEntity) entity;
            if (target.getLocation().distanceSquared(center) > radius * radius) {
                continue;
            }
            target.damage(damage, attacker);
            affected.add(target);
        }

        // Launch one tick later, otherwise the knockback of the hit overwrites it.
        Bukkit.getScheduler().runTask(plugin, () -> {
            for (LivingEntity target : affected) {
                if (!target.isValid()) {
                    continue;
                }
                Vector outward = target.getLocation().toVector().subtract(center.toVector());
                outward.setY(0.0);
                if (outward.lengthSquared() > 0.0001) {
                    outward.normalize().multiply(0.35);
                }
                target.setVelocity(new Vector(outward.getX(), launch, outward.getZ()));
            }
        });
    }

    // ==================================================================== Blade

    private void useBlink(Player player) {
        FileConfiguration config = plugin.getConfig();
        double maxDistance = Math.max(1.0, config.getDouble("weapons.blink_blade.max-distance", 10.0));
        double cooldown = config.getDouble("weapons.blink_blade.cooldown-seconds", 5.0);

        Location origin = player.getLocation();
        Vector direction = player.getEyeLocation().getDirection().normalize();

        Location best = null;
        for (double distance = 1.0; distance <= maxDistance; distance += 0.5) {
            Location candidate = origin.clone().add(direction.clone().multiply(distance));
            if (!isClear(candidate)) {
                break;
            }
            best = candidate;
        }

        if (best == null) {
            plugin.bar(player, "blink-blocked");
            return;
        }

        World world = origin.getWorld();
        if (world == null) {
            return;
        }

        plugin.cooldowns().start(player, Weapon.BLINK_BLADE, cooldown);

        world.spawnParticle(Particle.PORTAL, origin.clone().add(0.0, 1.0, 0.0), 40, 0.3, 0.6, 0.3, 0.2);
        world.playSound(origin, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.0f);

        player.teleport(best);
        player.setFallDistance(0.0f);

        world.spawnParticle(Particle.PORTAL, best.clone().add(0.0, 1.0, 0.0), 40, 0.3, 0.6, 0.3, 0.2);
        world.playSound(best, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.2f);
    }

    /** True if a player standing at this location would not be inside a block or liquid. */
    private boolean isClear(Location location) {
        World world = location.getWorld();
        if (world == null || !world.getWorldBorder().isInside(location)) {
            return false;
        }
        double[] sideOffsets = {-0.3, 0.0, 0.3};
        double[] heights = {0.0, 0.9, 1.79};
        for (double dx : sideOffsets) {
            for (double dz : sideOffsets) {
                for (double dy : heights) {
                    Location point = new Location(
                            world,
                            location.getX() + dx,
                            location.getY() + dy,
                            location.getZ() + dz);
                    Block block = world.getBlockAt(point);
                    if (!block.isPassable() || block.isLiquid()) {
                        return false;
                    }
                }
            }
        }
        return true;
    }
}
