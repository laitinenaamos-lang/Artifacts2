# ArtifactDeath 1.1.0 (source)

Add-on for **TotemOfLife 2.1.1**, **NeptunesTrident 2.0.0** and **TotemOfHolding 1.0.2**. Nothing in those plugins is
modified: this plugin recognises their items (by the persistent-data keys they write) and takes over death handling.
Paper 1.21.4, Java 21. Build: `mvn package` -> `target/ArtifactDeath-1_1_0.jar`, put it in `plugins/` next to the others.

## What happens
* Artifacts are pulled out at `LOWEST` priority, before TotemOfLife (LOW), NeptunesTrident (HIGH) and TotemOfHolding (HIGH)
  look at the drops, so they never enter a Totem of Holding and never survive keep-inventory.
* A lethal hit on a carrier does 0 damage and starts the ritual: he is left at half a heart, slowly rises up to 1.5 blocks
  (less under a ceiling) and is frozen in the air. He can still be hit (hurt animation) but takes no damage; no chat, commands or actions.
  Exception: holding a usable totem in hand (vanilla totem or a READY Totem of Life) = normal pop, no ritual.
* While frozen a thick particle cloud hangs around him: purple for the totem, yellow for the trident. It is full strength
  out to the orbit distance (3 blocks) and fades out beyond it.
* Totem: 4 totems rip out 1 s apart (pop particles + sound each, deep purple glow, fly out 1 block/s to a 3-block orbit,
  rising with the player) -> spin up to 4 blocks/s -> spiral inward faster and faster -> visual explosion -> victim dies,
  one (gold) totem hovers, then glides slowly to the receiver and goes into his inventory.
* Trident: the world is forced to thunder for the whole ritual and extra lightning (10x vanilla frequency, effect only) strikes
  around him. 4 real Trident entities fly out of him into a 1.5-block orbit pointing up (same as the storm ability's 2nd phase),
  spin up and rise with him, then fly up one by one. 3 seconds after the last one they rain down on him (same as the ability's
  last phase), one every half second; the 4th kills him. The old weather is restored afterwards.
  The dead holder's trident then shoots out of him (looks like the ability's trident but glows yellow), points straight at the
  new holder, flies fast and goes into his inventory.
* Both artifacts: totem part first, then the trident part, one death at the very end.
* Lightning uses `strikeLightningEffect` and the explosion is particles+sound only: no fire, no block damage, no damage.
* Receiver: kill-credit player -> else closest other online player -> else the victim gets it back on respawn.
* The final blow is `damage(1000, killer)` so other plugins (reputation, lives) still see a normal kill with credit.
* Neptune's HoldGuard rejects non-"chosen" holders, so the receiver is marked chosen with `/choosetrident` (config switch).
* Items for an offline receiver / dead victim are parked in `pending.yml` and delivered on join / respawn.
* Deaths without a damage event (`/kill`, `setHealth(0)`) can't be frozen: artifacts are still taken and flown to the receiver.
* Quitting mid-ritual finishes it instantly; stopping the server finishes rituals and parks the items.

All timings/speeds are in `config.yml`.
