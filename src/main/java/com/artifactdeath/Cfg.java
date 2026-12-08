package com.artifactdeath;

import org.bukkit.configuration.file.FileConfiguration;

/** Snapshot of config.yml values used by the rituals. */
final class Cfg {
    // freeze
    final double freezeRise;
    final int riseTicks, auraCount;
    // totem
    final int ripInterval, spinTicks, collapseTicks, hoverTicks;
    final double ripSpeed, radius, minRadius, maxOrbitSpeed, collapseMaxOmega, glideSpeed, glideMaxSeconds;
    // trident
    final int pauseAfterTotem, tOut, tSpin, launchInterval, rainWait, rainPreRelease, rainInterval;
    final double spinStart, spinEnd, orbitRadius, launchSpeed, ceiling, rainHeight, rainSpread, rainSpeed, returnSpeed;
    // thunder
    final double thunderMultiplier;
    final int thunderRadius;

    final boolean autoChoose, fallbackAnimations;

    Cfg(FileConfiguration c) {
        freezeRise = Math.max(0.0, c.getDouble("freeze.rise-blocks", 1.5));
        riseTicks = Math.max(1, c.getInt("freeze.rise-ticks", 40));
        auraCount = Math.max(0, c.getInt("freeze.aura-particles-per-tick", 45));

        ripInterval = Math.max(1, c.getInt("totem.rip-interval-ticks", 20));
        ripSpeed = Math.max(0.1, c.getDouble("totem.rip-speed", 1.0));
        radius = Math.max(0.5, c.getDouble("totem.orbit-radius", 3.0));
        spinTicks = Math.max(1, c.getInt("totem.spin-up-ticks", 100));
        maxOrbitSpeed = Math.max(0.1, c.getDouble("totem.max-orbit-speed", 4.0));
        collapseTicks = Math.max(1, c.getInt("totem.collapse-ticks", 100));
        minRadius = Math.max(0.0, c.getDouble("totem.collapse-min-radius", 0.3));
        collapseMaxOmega = Math.max(0.1, c.getDouble("totem.collapse-max-omega", 18.0));
        hoverTicks = Math.max(0, c.getInt("totem.hover-ticks", 30));
        glideSpeed = Math.max(0.1, c.getDouble("totem.glide-speed", 2.0));
        glideMaxSeconds = Math.max(1.0, c.getDouble("totem.glide-max-seconds", 30));

        pauseAfterTotem = Math.max(0, c.getInt("trident.pause-after-totem-ticks", 30));
        tOut = Math.max(1, c.getInt("trident.out-ticks", 20));
        tSpin = Math.max(1, c.getInt("trident.spin-ticks", 80));
        spinStart = c.getDouble("trident.spin-start-degrees", 6.0);
        spinEnd = c.getDouble("trident.spin-end-degrees", 72.0);
        orbitRadius = Math.max(0.3, c.getDouble("trident.orbit-radius", 1.5));
        launchInterval = Math.max(1, c.getInt("trident.launch-interval-ticks", 10));
        launchSpeed = Math.max(0.1, c.getDouble("trident.launch-speed", 2.5));
        ceiling = Math.max(5.0, c.getDouble("trident.ceiling-blocks", 55));
        rainWait = Math.max(0, c.getInt("trident.rain-wait-ticks", 60));
        rainHeight = Math.max(5.0, c.getDouble("trident.rain-height", 50));
        rainSpread = Math.max(0.0, c.getDouble("trident.rain-spread", 0.8));
        rainPreRelease = Math.max(0, c.getInt("trident.rain-pre-release-ticks", 20));
        rainInterval = Math.max(1, c.getInt("trident.rain-interval-ticks", 10));
        rainSpeed = Math.max(0.1, c.getDouble("trident.rain-speed", 2.5));
        returnSpeed = Math.max(0.1, c.getDouble("trident.return-speed", 2.5));

        thunderMultiplier = Math.max(1.0, c.getDouble("thunder.frequency-multiplier", 10));
        thunderRadius = Math.max(1, c.getInt("thunder.radius-chunks", 6));

        autoChoose = c.getBoolean("auto-choose-trident-receiver", true);
        fallbackAnimations = c.getBoolean("fallback-use-animations", true);
    }
}
