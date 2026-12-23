package com.minecraftunrestricted.network;

/** Spawner settings, sent as JSON in both directions (open screen / save settings). */
public class SpawnerState {
    public int x;
    public int y;
    public int z;
    public boolean hasEgg;
    public String eggName = "";
    public int delaySeconds = 30;
    public boolean repeat;
    public int repeatSeconds = 120;
    public int activationRange;
    public boolean waitForDeath = true;
    public boolean armed;
    /** Seconds until the next spawn, -1 when not running. */
    public int secondsLeft = -1;
    /** Client -> server only: hand the egg back to the player. */
    public boolean takeEgg;
}
