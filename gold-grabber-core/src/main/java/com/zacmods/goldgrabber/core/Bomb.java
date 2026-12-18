package com.zacmods.goldgrabber.core;

/** A lit TNT on the board. */
public final class Bomb {
    final int x;
    final int y;
    int fuse;
    final int length;
    final boolean big;

    Bomb(int x, int y, int fuse, boolean big) {
        this.x = x;
        this.y = y;
        this.fuse = fuse;
        this.length = fuse;
        this.big = big;
    }

    Bomb(Bomb o) {
        x = o.x;
        y = o.y;
        fuse = o.fuse;
        length = o.length;
        big = o.big;
    }

    /** Big TNT: wider blast, and what it breaks stays broken. */
    public boolean big() { return big; }

    public int x() { return x; }
    public int y() { return y; }
    public int fuse() { return fuse; }
    /** 0 when lit, 1 when it goes off. */
    public double progress() { return 1.0 - fuse / (double) length; }
}
