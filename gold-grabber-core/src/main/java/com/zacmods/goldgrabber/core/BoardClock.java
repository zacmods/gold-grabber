package com.zacmods.goldgrabber.core;

/**
 * Game-speed control, like the speed keys in the original. The rules always run in fixed
 * board ticks; this decides how many board ticks happen for a given amount of real time.
 *
 * <p>Feed it elapsed time: the playtest passes frame time, a Minecraft server passes 50 ms per
 * server tick, and a client can use {@link #partial()} to smooth movement between board ticks.
 * Because speed only changes <em>when</em> ticks happen, never what a tick does, games stay
 * deterministic at every speed.
 */
public final class BoardClock {
    /** Selectable speeds, in percent of the base rate. */
    public static final int[] SPEEDS = {50, 60, 70, 80, 90, 100, 115, 130, 150};
    /** 100% = 20 board ticks per second, the same rate as Minecraft. */
    public static final long BASE_TICK_NANOS = 50_000_000L;
    public static final int DEFAULT_PERCENT = 80;

    private static final int MAX_CATCH_UP = 4;

    private int index;
    private long accum;

    public BoardClock() {
        this(DEFAULT_PERCENT);
    }

    public BoardClock(int percent) {
        setPercent(percent);
    }

    /** Snap to the nearest available speed. */
    public void setPercent(int percent) {
        int best = 0;
        for (int i = 1; i < SPEEDS.length; i++) {
            if (Math.abs(SPEEDS[i] - percent) < Math.abs(SPEEDS[best] - percent)) best = i;
        }
        index = best;
    }

    public int percent() { return SPEEDS[index]; }

    public boolean faster() {
        if (index == SPEEDS.length - 1) return false;
        index++;
        return true;
    }

    public boolean slower() {
        if (index == 0) return false;
        index--;
        return true;
    }

    public long tickNanos() {
        return BASE_TICK_NANOS * 100 / percent();
    }

    /** Add elapsed real time; returns how many board ticks to run now. */
    public int advance(long elapsedNanos) {
        accum += Math.max(0, elapsedNanos);
        long t = tickNanos();
        int n = 0;
        while (accum >= t && n < MAX_CATCH_UP) {
            accum -= t;
            n++;
        }
        if (accum >= t) accum %= t;   // after a long stall, drop time instead of fast-forwarding
        return n;
    }

    /** How far we are toward the next board tick, 0..1, for smooth drawing. */
    public double partial() {
        return Math.min(1.0, accum / (double) tickNanos());
    }
}
