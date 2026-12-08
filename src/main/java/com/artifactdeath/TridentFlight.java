package com.artifactdeath;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.entity.Trident;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.List;
import java.util.UUID;

/**
 * Neptune's Trident after its holder died: a real Trident entity (looks exactly like the ones in the storm
 * ability, but glowing yellow) shoots out of the dead holder, points straight at the new holder, flies fast
 * and goes into his inventory.
 */
final class TridentFlight extends Flight {
    private final ArtifactDeathPlugin plugin;
    private final UUID victimId, creditId;
    private final List<ItemStack> items;
    private final Location pos;
    private final Trident tr;
    private UUID targetId;
    private boolean done = false;

    TridentFlight(ArtifactDeathPlugin plugin, UUID victimId, UUID creditId, List<ItemStack> items, Location deathCenter) {
        this.plugin = plugin;
        this.victimId = victimId;
        this.creditId = creditId;
        this.items = items;
        this.pos = deathCenter.clone();
        this.tr = Fx.spawnTrident(pos, new Vector(0, 1, 0));
        GlowTeam.addYellow(tr);
    }

    void begin() {
        plugin.flights().add(this);
        runTaskTimer(plugin, 1L, 1L);
    }

    @Override
    public void run() {
        if (done) return;
        if (!tr.isValid()) {
            toVictim();
            return;
        }
        Player t = target();
        if (t == null) {
            toVictim();
            return;
        }
        if (!t.getWorld().equals(pos.getWorld())) {
            handOver(t);
            return;
        }
        Location goal = t.getLocation().add(0, 1.0, 0);
        double dist = pos.distance(goal);
        if (dist <= 1.2) {
            handOver(t);
            return;
        }
        Vector dir = goal.toVector().subtract(pos.toVector()).normalize();   // always pointing straight at him
        pos.add(dir.clone().multiply(Math.min(plugin.cfg().returnSpeed, dist)));
        Fx.placeTrident(tr, pos, dir);
        Fx.trail(pos, Color.YELLOW);
    }

    /** The target is locked once chosen and only re-chosen if he goes offline. */
    private Player target() {
        Player t = targetId == null ? null : plugin.getServer().getPlayer(targetId);
        if (t == null || !t.isOnline()) {
            t = plugin.delivery().resolve(victimId, creditId, pos);
            targetId = t == null ? null : t.getUniqueId();
        }
        return t;
    }

    private void handOver(Player t) {
        finish();
        t.getWorld().playSound(t.getLocation(), Sound.ITEM_TRIDENT_RETURN, SoundCategory.PLAYERS, 1.0f, 1.2f);
        plugin.delivery().give(t, items);
    }

    private void toVictim() {
        finish();
        plugin.delivery().addPending(victimId, items);
    }

    private void finish() {
        done = true;
        cancel();
        if (tr.isValid()) {
            GlowTeam.remove(tr);
            tr.remove();
        }
        plugin.flights().remove(this);
    }

    @Override
    void flushNow() {
        if (done) return;
        Player t = target();
        finish();
        if (t != null) plugin.delivery().give(t, items);
        else plugin.delivery().addPending(victimId, items);
    }
}
