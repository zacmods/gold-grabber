package com.zacmods.goldgrabber.core;

/**
 * Anything that moves on the board. Position is kept in integer sub-steps: tile (tx, ty)
 * has its center at (tx * sub, ty * sub), and an actor belongs to whichever tile center it is
 * nearest. Offsets therefore run from -sub/2 to +sub/2 inside a tile.
 */
public abstract class Actor {
    protected final int sub;
    protected final int half;
    int px, py;
    /** The portal cell this actor just came out of; it can't go back in until it has stepped off. */
    int portalLockX = -1, portalLockY = -1;
    int prevPx, prevPy;
    int facing = 1;
    /** Counts move chances spent in honey: only every third one moves. */
    int honeyAcc;

    protected Actor(int tileX, int tileY, int sub) {
        this.sub = sub;
        this.half = sub / 2;
        teleport(tileX, tileY);
    }

    /** A copy of another actor, mid-step and all. */
    Actor(Actor o) {
        sub = o.sub;
        half = o.half;
        px = o.px;
        py = o.py;
        portalLockX = o.portalLockX;
        portalLockY = o.portalLockY;
        prevPx = o.prevPx;
        prevPy = o.prevPy;
        facing = o.facing;
        honeyAcc = o.honeyAcc;
    }

    final void teleport(int tileX, int tileY) {
        px = tileX * sub;
        py = tileY * sub;
        prevPx = px;
        prevPy = py;
    }

    public int tileX() { return Math.floorDiv(px + half, sub); }
    public int tileY() { return Math.floorDiv(py + half, sub); }
    public int offX() { return px - tileX() * sub; }
    public int offY() { return py - tileY() * sub; }
    /** -1 facing left, +1 facing right. */
    public int facing() { return facing; }

    /** Position in tiles, blended between last tick and this one (partial in [0, 1]). */
    public double x(double partial) { return (prevPx + (px - prevPx) * partial) / sub; }
    public double y(double partial) { return (prevPy + (py - prevPy) * partial) / sub; }
}
