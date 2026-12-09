package com.zacmods.goldgrabber.core;

/** The player character. */
public final class Runner extends Actor {
    boolean alive = true;
    int digTicks;

    Runner(int tileX, int tileY, int sub) {
        super(tileX, tileY, sub);
    }

    public boolean isAlive() { return alive; }
    public boolean isDigging() { return digTicks > 0; }
}
