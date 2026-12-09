package com.zacmods.goldgrabber.core;

/** A lit TNT on the board. */
public final class Bomb {
    final int x;
    final int y;
    int fuse;
    final int length;

    Bomb(int x, int y, int fuse) {
        this.x = x;
        this.y = y;
        this.fuse = fuse;
        this.length = fuse;
    }

    public int x() { return x; }
    public int y() { return y; }
    public int fuse() { return fuse; }
    /** 0 when lit, 1 when it goes off. */
    public double progress() { return 1.0 - fuse / (double) length; }
}
