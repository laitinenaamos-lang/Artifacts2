package com.artifactdeath;

import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.Trident;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The death ritual of someone who carries the Totem of Life and/or Neptune's Trident and takes a lethal hit.
 * The victim is left at half a heart, slowly rises (up to 1.5 blocks, less under a ceiling) and is frozen in the
 * air. He can still be hit, but hits do no damage. The ritual ends in his death.
 * Everything visual is effect-only: no real explosion, no fire, no block changes.
 */
final class Ritual extends BukkitRunnable {
    private static final Color DEEP_PURPLE = Color.fromRGB(88, 0, 168);
    private static final Color AURA_PURPLE = Color.fromRGB(150, 50, 230);
    private static final Color AURA_YELLOW = Color.YELLOW;
    private static final Vector UP = new Vector(0, 1, 0);
    private static final Vector DOWN = new Vector(0, -1, 0);

    private final ArtifactDeathPlugin plugin;
    private final Cfg cfg;
    private final Player victim;
    private final UUID victimId, creditId;
    private final List<ItemStack> totems, tridents;
    private final boolean hasTotem, hasTrident;
    private final Location base;       // where the victim stood when the ritual began
    private double rise = 0.0;         // how far he may rise (ceiling-aware)
    private World weatherWorld;

    // totem schedule (absolute ticks)
    private final int outEnd, spinEnd, collapseEnd;
    // trident schedule (absolute ticks)
    private final int tr0, trOutEnd, trSpinEnd, rainStart, endTick;

    private final ItemDisplay[] disp = new ItemDisplay[4];
    private ItemDisplay hover;
    private double phi = 0.0;

    private final Trident[] tri = new Trident[4];
    private final Location[] flyPos = new Location[4];
    private final boolean[] launched = new boolean[4];
    private final boolean[] gone = new boolean[4];
    private final double[] rainY = new double[4];
    private double angle = 0.0;

    private int t = 0;
    private boolean finishing = false;

    Ritual(ArtifactDeathPlugin plugin, Player victim, UUID creditId, List<ItemStack> totems, List<ItemStack> tridents) {
        this.plugin = plugin;
        this.cfg = plugin.cfg();
        this.victim = victim;
        this.victimId = victim.getUniqueId();
        this.creditId = creditId;
        this.totems = totems;
        this.tridents = tridents;
        this.hasTotem = !totems.isEmpty();
        this.hasTrident = !tridents.isEmpty();
        this.base = victim.getLocation().clone();

        int fly = (int) Math.ceil(cfg.radius / cfg.ripSpeed * 20.0);
        outEnd = 3 * cfg.ripInterval + fly;
        spinEnd = outEnd + cfg.spinTicks;
        collapseEnd = spinEnd + cfg.collapseTicks;

        tr0 = hasTotem ? collapseEnd + cfg.pauseAfterTotem : 0;
        trOutEnd = tr0 + cfg.tOut;
        trSpinEnd = trOutEnd + cfg.tSpin;
        int lastLaunch = trSpinEnd + 3 * cfg.launchInterval;
        rainStart = lastLaunch + cfg.rainWait;
        int lastRelease = rainStart + cfg.rainPreRelease + 3 * cfg.rainInterval;
        endTick = hasTrident ? lastRelease + 80 : collapseEnd; // trident: normally ends earlier, on the 4th impact
    }

    boolean isFinishing() {
        return finishing;
    }

    /** Freezes the victim at half a heart and starts the animation. */
    void begin() {
        victim.closeInventory();
        victim.leaveVehicle();
        victim.setGravity(false);
        victim.setSprinting(false);
        victim.setHealth(1.0);
        computeRise();
        if (hasTrident) {
            weatherWorld = base.getWorld();
            plugin.weather().acquire(weatherWorld, endTick + 200);
        }
        runTaskTimer(plugin, 0L, 1L);
    }

    /** Rises up to the configured height, but only as far as there is free room above his head. */
    private void computeRise() {
        double want = cfg.freezeRise;
        double free = want;
        World w = base.getWorld();
        double h = victim.getHeight();
        double[][] offsets = {{0, 0}, {0.3, 0.3}, {-0.3, 0.3}, {0.3, -0.3}, {-0.3, -0.3}};
        for (double[] o : offsets) {
            Location from = base.clone().add(o[0], h, o[1]);
            RayTraceResult rr = w.rayTraceBlocks(from, UP, want + 0.1, FluidCollisionMode.NEVER, true);
            if (rr != null) free = Math.min(free, Math.max(0.0, rr.getHitPosition().getY() - from.getY() - 0.05));
        }
        rise = Math.max(0.0, Math.min(want, free));
    }

    private static double smooth(double x) {
        double c = Math.max(0.0, Math.min(1.0, x));
        return c * c * (3.0 - 2.0 * c);
    }

    /** The point he is frozen at right now (feet position). */
    private Location curAnchor() {
        Location a = base.clone();
        a.setY(base.getY() + rise * smooth(t / (double) cfg.riseTicks));
        return a;
    }

    private Location center() {
        return curAnchor().add(0, 1.0, 0);
    }

    @Override
    public void run() {
        if (finishing) return;
        if (!victim.isOnline()) {
            finishNow();
            return;
        }
        pin();
        Location c = center();
        if (hasTotem) Fx.aura(c, cfg.radius, AURA_PURPLE, cfg.auraCount);
        if (hasTrident) {
            Fx.aura(c, cfg.radius, AURA_YELLOW, cfg.auraCount);
            thunderTick();
        }
        if (hasTotem && t <= collapseEnd) totemTick();
        if (hasTrident) {
            tridentTick();
            if (finishing) return;
        }
        if (t >= endTick) {
            finishNow();
            return;
        }
        t++;
    }

    /** Frozen in air and time: no movement, no gravity, health pinned to half a heart. */
    private void pin() {
        victim.setVelocity(new Vector(0, 0, 0));
        victim.setFallDistance(0f);
        victim.setFireTicks(0);
        Location target = curAnchor();
        Location l = victim.getLocation();
        if (!l.getWorld().equals(target.getWorld()) || l.distanceSquared(target) > 0.0001) {
            target.setYaw(l.getYaw());
            target.setPitch(l.getPitch());
            victim.teleport(target);
        }
        if (victim.getHealth() != 1.0) victim.setHealth(1.0);
    }

    // ---------------------------------------------------------------- thunder

    /**
     * Forced thunder is on; vanilla lightning chance is 1 in 100000 per chunk per tick, so extra
     * effect-only strikes are added around the victim to reach the configured multiple.
     */
    private void thunderTick() {
        World w = base.getWorld();
        if (w.getEnvironment() != World.Environment.NORMAL) return;
        int r = cfg.thunderRadius;
        double chunks = (2.0 * r + 1.0) * (2.0 * r + 1.0);
        double perTick = chunks * (cfg.thunderMultiplier - 1.0) / 100000.0;
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        if (rnd.nextDouble() >= perTick) return;
        int cx = (base.getBlockX() >> 4) + rnd.nextInt(-r, r + 1);
        int cz = (base.getBlockZ() >> 4) + rnd.nextInt(-r, r + 1);
        if (!w.isChunkLoaded(cx, cz)) return;
        int x = cx * 16 + rnd.nextInt(16);
        int z = cz * 16 + rnd.nextInt(16);
        int y = w.getHighestBlockYAt(x, z) + 1;
        w.strikeLightningEffect(new Location(w, x + 0.5, y, z + 0.5));
    }

    // ---------------------------------------------------------------- totem part

    private void totemTick() {
        double r = cfg.radius;
        if (t <= outEnd) {
            for (int i = 0; i < 4; i++) {
                int s = i * cfg.ripInterval;
                if (t == s) {
                    disp[i] = Fx.spawn(center(), totems.get(0).clone(), DEEP_PURPLE, true, 1.0f);
                    Fx.pop(center());
                }
                if (t >= s && disp[i] != null) {
                    double d = Math.min(r, cfg.ripSpeed * (t - s) / 20.0);
                    place(i, d);
                }
            }
        } else if (t <= spinEnd) {
            double p = (double) (t - outEnd) / cfg.spinTicks;
            double v = cfg.maxOrbitSpeed * p;
            phi += v / r / 20.0;
            for (int i = 0; i < 4; i++) place(i, r);
        } else if (t < collapseEnd) {
            double p = (double) (t - spinEnd) / cfg.collapseTicks;
            double radius = r - (r - cfg.minRadius) * p * p;
            double w0 = cfg.maxOrbitSpeed / r;
            double w = w0 + (cfg.collapseMaxOmega - w0) * p;
            phi += w / 20.0;
            for (int i = 0; i < 4; i++) place(i, radius);
        } else if (t == collapseEnd) {
            explode();
        }
    }

    private void place(int i, double dist) {
        if (disp[i] == null || !disp[i].isValid()) return;
        double a = i * (Math.PI / 2.0) + phi;
        Location c = center().add(Math.cos(a) * dist, 0, Math.sin(a) * dist);
        disp[i].teleport(c);
        Fx.trail(c, AURA_PURPLE);
    }

    /** Visual only - a particle explosion and sound, no real explosion. */
    private void explode() {
        for (int i = 0; i < 4; i++) {
            if (disp[i] != null && disp[i].isValid()) disp[i].remove();
            disp[i] = null;
        }
        Location c = center();
        c.getWorld().spawnParticle(Particle.EXPLOSION_EMITTER, c, 1);
        c.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, c, 120, 0.6, 0.8, 0.6, 0.6);
        c.getWorld().playSound(c, Sound.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 4.0f, 1.0f);
        hover = Fx.spawn(c, totems.get(0).clone(), Color.fromRGB(255, 215, 0), true, 1.0f);
    }

    // ---------------------------------------------------------------- trident part (copy of the storm ability's last phases)

    /**
     * 4 tridents fly out of the player into a 1.5-block orbit pointing up, spin up and rise with him, then fly up
     * one by one; 3 seconds after the last one they rain down on him, one every half second. The 4th kills him.
     */
    private void tridentTick() {
        if (t < tr0) return;
        Location c = center();                       // chest height, follows the rising player
        World w = c.getWorld();
        double maxY = w.getMaxHeight() - 2.0;
        double feetY = c.getY() - 1.0;

        if (t == tr0) {
            for (int i = 0; i < 4; i++) tri[i] = Fx.spawnTrident(c, UP);
        }

        double deg;
        if (t < trOutEnd) deg = cfg.spinStart;
        else if (t < trSpinEnd) deg = cfg.spinStart + (cfg.spinEnd - cfg.spinStart) * ((double) (t - trOutEnd) / cfg.tSpin);
        else deg = cfg.spinEnd;
        angle += Math.toRadians(deg);

        for (int i = 0; i < 4; i++) {
            if (gone[i] || tri[i] == null) continue;
            double a = angle + i * (Math.PI / 2.0);
            Location spot = c.clone().add(Math.sin(a) * cfg.orbitRadius, 0, -Math.cos(a) * cfg.orbitRadius);

            if (t < trOutEnd) {                      // flying out of the player into the orbit
                double s = smooth((double) (t - tr0) / cfg.tOut);
                Location p = c.clone().add(spot.clone().subtract(c).toVector().multiply(s));
                Fx.placeTrident(tri[i], p, UP);
                continue;
            }
            if (!launched[i] && t >= trSpinEnd + i * cfg.launchInterval) {
                launched[i] = true;
                flyPos[i] = spot.clone();
            }
            if (!launched[i]) {                      // spinning in the orbit, rising with the player
                Fx.placeTrident(tri[i], spot, UP);
                continue;
            }
            if (t < rainStart) {                     // flying up to the ceiling
                double ceiling = Math.min(base.getY() + cfg.ceiling, maxY);
                flyPos[i].add(0, cfg.launchSpeed, 0);
                if (flyPos[i].getY() > ceiling) flyPos[i].setY(ceiling);
                Fx.placeTrident(tri[i], flyPos[i], UP);
                continue;
            }
            // rain: waiting above the player, then falling one after another
            double ang = i * (Math.PI / 2.0);
            Location rs = new Location(w, c.getX() + Math.cos(ang) * cfg.rainSpread,
                    Math.min(feetY + cfg.rainHeight, maxY), c.getZ() + Math.sin(ang) * cfg.rainSpread);
            int releaseAt = rainStart + cfg.rainPreRelease + i * cfg.rainInterval;
            if (t < releaseAt) {
                rainY[i] = rs.getY();
                Fx.placeTrident(tri[i], rs, DOWN);
                continue;
            }
            rainY[i] -= cfg.rainSpeed;
            rs.setY(rainY[i]);
            if (rainY[i] <= c.getY() + 0.9) {
                impact(i);
                continue;
            }
            Fx.placeTrident(tri[i], rs, DOWN);
        }
        if (allGone()) finishNow();
    }

    private boolean allGone() {
        for (boolean g : gone) if (!g) return false;
        return true;
    }

    /** A falling trident reaches the victim: hit effects only (he takes no damage). */
    private void impact(int i) {
        gone[i] = true;
        if (tri[i] != null && tri[i].isValid()) tri[i].remove();
        Location at = center();
        at.getWorld().playSound(at, Sound.ITEM_TRIDENT_HIT, SoundCategory.PLAYERS, 1.5f, 1.0f);
        at.getWorld().spawnParticle(Particle.CRIT, at, 30, 0.3, 0.4, 0.3, 0.6);
        victim.playHurtAnimation(0f);
    }

    // ---------------------------------------------------------------- the end

    /** Ends the ritual (also used when the victim quits or the server stops): he dies, the artifacts move on. */
    void finishNow() {
        if (finishing) return;
        finishing = true;
        cancel();
        for (ItemDisplay d : disp) {
            if (d != null && d.isValid()) d.remove();
        }
        for (Trident tr : tri) {
            if (tr != null && tr.isValid()) tr.remove();
        }
        if (weatherWorld != null) {
            plugin.weather().release(weatherWorld);
            weatherWorld = null;
        }
        Location deathCenter = victim.isOnline() ? victim.getLocation().add(0, 1.0, 0) : center();

        victim.setGravity(true);
        if (victim.isOnline()) {
            victim.removePotionEffect(PotionEffectType.RESISTANCE);
            victim.setAbsorptionAmount(0.0);
            Player killer = creditId == null ? null : plugin.getServer().getPlayer(creditId);
            // damage(..., killer) keeps the kill credit for the other plugins (reputation, lives, ...)
                        org.bukkit.damage.DamageSource.Builder src = org.bukkit.damage.DamageSource.builder(org.bukkit.damage.DamageType.GENERIC_KILL);
            if (killer != null && killer.isOnline() && !killer.equals(victim)) {
                src.withCausingEntity(killer).withDirectEntity(killer);
            }
            victim.damage(1000.0, src.build());
            if (!victim.isDead()) victim.setHealth(0.0);
        }
        plugin.rituals().remove(victimId);

        if (hasTotem) new TotemFlight(plugin, victimId, creditId, totems, hover, deathCenter).begin();
        else if (hover != null && hover.isValid()) hover.remove();
        if (hasTrident) new TridentFlight(plugin, victimId, creditId, tridents, deathCenter).begin();
    }
}
