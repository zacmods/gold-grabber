package com.zacmods.goldgrabber.core;

/** The player character. */
public final class Runner extends Actor {
    boolean alive = true;
    int digTicks;
    Item item;

    Runner(int tileX, int tileY, int sub) {
        super(tileX, tileY, sub);
    }

    Runner(Runner o) {
        super(o);
        alive = o.alive;
        digTicks = o.digTicks;
        item = o.item;
    }

    public boolean isAlive() { return alive; }
    public boolean isDigging() { return digTicks > 0; }
    /** What the runner is carrying, or null. */
    public Item item() { return item; }
}
