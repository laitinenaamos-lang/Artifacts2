package com.artifactdeath;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Entities (unlike item displays) can only glow in a team colour. The team is created on the main
 * scoreboard AND on every online player's own scoreboard, because scoreboard plugins often give each
 * player a private one and the glow colour is read from the viewer's scoreboard.
 */
final class GlowTeam {
    private static final String NAME = "ad_yellow";

    private GlowTeam() {
    }

    private static Set<Scoreboard> boards() {
        Set<Scoreboard> set = new LinkedHashSet<>();
        set.add(Bukkit.getScoreboardManager().getMainScoreboard());
        for (Player p : Bukkit.getOnlinePlayers()) set.add(p.getScoreboard());
        return set;
    }

    static void addYellow(Entity e) {
        e.setGlowing(true);
        for (Scoreboard sb : boards()) {
            Team t = sb.getTeam(NAME);
            if (t == null) t = sb.registerNewTeam(NAME);
            t.color(NamedTextColor.YELLOW);
            t.addEntry(e.getUniqueId().toString());
        }
    }

    static void remove(Entity e) {
        for (Scoreboard sb : boards()) {
            Team t = sb.getTeam(NAME);
            if (t != null) t.removeEntry(e.getUniqueId().toString());
        }
    }
}
