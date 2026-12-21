package dev.glitchmace.trims;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemArmorTrim;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

/** Detects worn glitch trims and runs their abilities. */
public final class AbilityManager {

    private final GlitchTrimsPlugin plugin;
    private BukkitTask task;
    private long seconds;

    /** Per player: second at which each timed ability rolls next. Cleared when the trim is taken off. */
    private final Map<UUID, Map<GlitchTrim, Long>> nextRoll = new HashMap<>();
    /** Error 404 cooldown, as epoch millis. */
    private final Map<UUID, Long> errorCooldownUntil = new HashMap<>();

    public AbilityManager(GlitchTrimsPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        this.task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
        }
        nextRoll.clear();
        errorCooldownUntil.clear();
    }

    public void forget(UUID id) {
        nextRoll.remove(id);
        errorCooldownUntil.remove(id);
    }

    // ------------------------------------------------------------------ config helpers

    private int i(GlitchTrim t, String key, int def) {
        return plugin.getConfig().getInt(t.configKey + "." + key, def);
    }

    private boolean roll(int percent) {
        return ThreadLocalRandom.current().nextInt(100) < percent;
    }

    private static int ticks(int seconds) {
        return Math.max(1, seconds) * 20;
    }

    // ------------------------------------------------------------------ detection

    /** Trims for which the player wears at least the configured number of pieces. */
    public Set<GlitchTrim> activeTrims(Player player) {
        int required = Math.max(1, Math.min(4, plugin.getConfig().getInt("required-pieces", 4)));
        Map<GlitchTrim, Integer> counts = new EnumMap<>(GlitchTrim.class);
        for (ItemStack piece : player.getInventory().getArmorContents()) {
            if (piece == null || piece.isEmpty()) {
                continue;
            }
            ItemArmorTrim data = piece.getData(DataComponentTypes.TRIM);
            if (data == null) {
                continue;
            }
            GlitchTrim.fromKey(data.armorTrim().getPattern().key())
                    .ifPresent(t -> counts.merge(t, 1, Integer::sum));
        }
        Set<GlitchTrim> active = EnumSet.noneOf(GlitchTrim.class);
        counts.forEach((t, n) -> {
            if (n >= required) {
                active.add(t);
            }
        });
        return active;
    }

    public boolean isActive(Player player, GlitchTrim trim) {
        return activeTrims(player).contains(trim);
    }

    // ------------------------------------------------------------------ timed abilities

    private void tick() {
        seconds++;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.isDead() || player.getGameMode() == GameMode.SPECTATOR) {
                nextRoll.remove(player.getUniqueId());
                continue;
            }
            Set<GlitchTrim> active = activeTrims(player);
            Map<GlitchTrim, Long> state = nextRoll.get(player.getUniqueId());
            if (active.isEmpty()) {
                if (state != null) {
                    nextRoll.remove(player.getUniqueId());
                }
                continue;
            }
            if (state == null) {
                state = new EnumMap<>(GlitchTrim.class);
                nextRoll.put(player.getUniqueId(), state);
            }
            state.keySet().removeIf(t -> !active.contains(t));
            for (GlitchTrim trim : active) {
                if (trim == GlitchTrim.ERROR_404) {
                    continue; // damage driven
                }
                int interval = Math.max(1, i(trim, "interval-seconds", 10));
                long due = state.computeIfAbsent(trim, k -> seconds + interval);
                if (seconds >= due) {
                    state.put(trim, seconds + interval);
                    fire(player, trim);
                }
            }
        }
    }

    private void fire(Player p, GlitchTrim trim) {
        switch (trim) {
            case REALITY_DESYNC -> realityDesync(p);
            case CORRUPTED_CODE -> corruptedCode(p);
            case SYSTEM_OVERLOAD -> systemOverload(p);
            default -> { }
        }
    }

    private void realityDesync(Player p) {
        GlitchTrim t = GlitchTrim.REALITY_DESYNC;
        if (roll(i(t, "chance-percent", 15))) {
            p.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, ticks(i(t, "invisibility-seconds", 2)), 0));
            p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, ticks(i(t, "speed-seconds", 3)), i(t, "speed-amplifier", 1)));
            fx(p, Particle.ELECTRIC_SPARK);
            message(p, t, "Desync!");
        }
        if (roll(i(t, "drawback-chance-percent", 5))) {
            p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS,
                    ticks(i(t, "drawback-slowness-seconds", 2)), i(t, "drawback-slowness-amplifier", 1)));
            message(p, t, "Lag spike...");
        }
    }

    private void corruptedCode(Player p) {
        GlitchTrim t = GlitchTrim.CORRUPTED_CODE;
        if (!roll(i(t, "chance-percent", 20))) {
            return;
        }
        double r = Math.max(1, i(t, "radius", 8));
        boolean players = plugin.getConfig().getBoolean(t.configKey + ".affect-players", true);
        int dur = ticks(i(t, "duration-seconds", 4));
        for (Entity e : p.getNearbyEntities(r, r, r)) {
            if (!(e instanceof LivingEntity living) || living.equals(p)) {
                continue;
            }
            boolean enemy = living instanceof Enemy
                    || (players && living instanceof Player other && other.getGameMode() != GameMode.SPECTATOR);
            if (!enemy) {
                continue;
            }
            living.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, dur, i(t, "weakness-amplifier", 1)));
            living.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, dur, i(t, "slowness-amplifier", 0)));
            living.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, living.getLocation().add(0, 1, 0), 12, 0.3, 0.5, 0.3, 0.05);
        }
        p.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS,
                ticks(i(t, "drawback-weakness-seconds", 2)), i(t, "drawback-weakness-amplifier", 0)));
        fx(p, Particle.ELECTRIC_SPARK);
        message(p, t, "Corruption spreads!");
    }

    private void systemOverload(Player p) {
        GlitchTrim t = GlitchTrim.SYSTEM_OVERLOAD;
        int dur = ticks(i(t, "duration-seconds", 5));
        p.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, dur, i(t, "strength-amplifier", 1)));
        p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, dur, i(t, "resistance-amplifier", 0)));
        fx(p, Particle.ELECTRIC_SPARK);
        message(p, t, "Overload!");
        int slowTicks = ticks(i(t, "drawback-slowness-seconds", 4));
        int slowAmp = i(t, "drawback-slowness-amplifier", 1);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (p.isOnline() && !p.isDead()) {
                p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, slowTicks, slowAmp));
                message(p, t, "System crash...");
            }
        }, dur);
    }

    // ------------------------------------------------------------------ Error 404 (damage driven)

    public void onDamaged(Player p, double finalDamage) {
        GlitchTrim t = GlitchTrim.ERROR_404;
        if (p.getGameMode() == GameMode.SPECTATOR || p.getHealth() - finalDamage <= 0) {
            return;
        }
        if (!isActive(p, t)) {
            return;
        }
        long now = System.currentTimeMillis();
        if (errorCooldownUntil.getOrDefault(p.getUniqueId(), 0L) > now) {
            return;
        }
        if (!roll(i(t, "chance-percent", 15))) {
            return;
        }
        // Teleport next tick so we are not moving the player in the middle of damage handling.
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!p.isOnline() || p.isDead()) {
                return;
            }
            Location dest = findSafeSpot(p, Math.max(2, i(t, "max-distance", 5)));
            if (dest == null) {
                return; // nowhere safe: no teleport, no cooldown
            }
            Location from = p.getLocation();
            p.teleport(dest, PlayerTeleportEvent.TeleportCause.PLUGIN);
            errorCooldownUntil.put(p.getUniqueId(),
                    System.currentTimeMillis() + i(t, "cooldown-seconds", 20) * 1000L);
            p.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, ticks(i(t, "nausea-seconds", 3)), 0));
            from.getWorld().spawnParticle(Particle.REVERSE_PORTAL, from.add(0, 1, 0), 30, 0.3, 0.6, 0.3, 0.1);
            from.getWorld().playSound(from, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1.6f);
            fx(p, Particle.REVERSE_PORTAL);
            message(p, t, "404: player not found");
        });
    }

    private Location findSafeSpot(Player p, int maxDistance) {
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        World world = p.getWorld();
        Location base = p.getLocation();
        for (int attempt = 0; attempt < 24; attempt++) {
            double angle = rnd.nextDouble(Math.PI * 2);
            double dist = 2 + rnd.nextDouble(Math.max(0.1, maxDistance - 2));
            int x = (int) Math.floor(base.getX() + Math.cos(angle) * dist);
            int z = (int) Math.floor(base.getZ() + Math.sin(angle) * dist);
            if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                continue;
            }
            for (int y = base.getBlockY() + 2; y >= base.getBlockY() - 3; y--) {
                Block feet = world.getBlockAt(x, y, z);
                Block head = feet.getRelative(0, 1, 0);
                Block floor = feet.getRelative(0, -1, 0);
                if (feet.isPassable() && !feet.isLiquid() && head.isPassable() && !head.isLiquid()
                        && floor.getType().isSolid() && isHarmless(floor.getType()) && isHarmless(feet.getType())) {
                    Location dest = new Location(world, x + 0.5, y, z + 0.5, base.getYaw(), base.getPitch());
                    if (dest.distance(base) <= maxDistance + 0.5) {
                        return dest;
                    }
                }
            }
        }
        return null;
    }

    private static boolean isHarmless(Material m) {
        return switch (m) {
            case MAGMA_BLOCK, CACTUS, CAMPFIRE, SOUL_CAMPFIRE, FIRE, SOUL_FIRE, SWEET_BERRY_BUSH,
                 WITHER_ROSE, POWDER_SNOW, COBWEB, LAVA, CAULDRON -> false;
            default -> true;
        };
    }

    // ------------------------------------------------------------------ feedback

    private void fx(Player p, Particle particle) {
        p.getWorld().spawnParticle(particle, p.getLocation().add(0, 1, 0), 20, 0.4, 0.6, 0.4, 0.08);
    }

    private void message(Player p, GlitchTrim t, String text) {
        if (plugin.getConfig().getBoolean("action-bar-messages", true)) {
            p.sendActionBar(Component.text("[" + t.displayName + "] " + text, t.color()));
        }
    }
}
