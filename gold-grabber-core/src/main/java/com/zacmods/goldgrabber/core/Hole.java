package com.zacmods.goldgrabber.core;

/** A hole dug into a BRICK cell (or into stone with a pickaxe, or blown open by TNT). Lives in {@link BoardState} until it refills. */
public final class Hole {
    public enum Phase {
        /** Being dug. Still solid; aborted if a guard steps onto the cell above. */
        DIGGING,
        /** Fully open: actors fall into it, guards get trapped in it. */
        OPEN,
        /** Refilling. Still open, but anything inside when it finishes is crushed. */
        FILLING
    }

    final int x;
    final int y;
    Phase phase;
    int ticks;
    int phaseLength;
    /** Dug with a pickaxe (into stone); the pickaxe comes back if the dig is stopped. */
    boolean pickaxe;

    Hole(int x, int y, Phase phase, int length) {
        this.x = x;
        this.y = y;
        setPhase(phase, length);
    }

    Hole(Hole o) {
        x = o.x;
        y = o.y;
        phase = o.phase;
        ticks = o.ticks;
        phaseLength = o.phaseLength;
        pickaxe = o.pickaxe;
    }

    void setPhase(Phase phase, int length) {
        this.phase = phase;
        this.ticks = length;
        this.phaseLength = Math.max(1, length);
    }

    public int x() { return x; }
    public int y() { return y; }
    public Phase phase() { return phase; }

    /** 0 at the start of the current phase, 1 at its end. Handy for dig/refill animations. */
    public double progress() {
        return 1.0 - ticks / (double) phaseLength;
    }
}
