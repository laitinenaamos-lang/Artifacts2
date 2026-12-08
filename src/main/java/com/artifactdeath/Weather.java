package com.artifactdeath;

import org.bukkit.World;

import java.util.HashMap;
import java.util.Map;

/** Forces thunder in a world while rituals need it and puts the old weather back afterwards. */
final class Weather {
    private static final class Saved {
        boolean storm, thunder;
        int stormTicks, thunderTicks;
        int users;
    }

    private final Map<World, Saved> saved = new HashMap<>();

    void acquire(World w, int ticks) {
        if (w.getEnvironment() != World.Environment.NORMAL) return;
        Saved s = saved.get(w);
        if (s == null) {
            s = new Saved();
            s.storm = w.hasStorm();
            s.thunder = w.isThundering();
            s.stormTicks = w.getWeatherDuration();
            s.thunderTicks = w.getThunderDuration();
            saved.put(w, s);
        }
        s.users++;
        w.setStorm(true);
        w.setThundering(true);
        w.setWeatherDuration(ticks);
        w.setThunderDuration(ticks);
    }

    void release(World w) {
        Saved s = saved.get(w);
        if (s == null) return;
        if (--s.users > 0) return;
        saved.remove(w);
        w.setStorm(s.storm);
        w.setThundering(s.thunder);
        w.setWeatherDuration(s.stormTicks);
        w.setThunderDuration(s.thunderTicks);
    }
}
