package com.zacmods.goldgrabber.core;

/** An enemy. Its movement choices come from a {@link GuardBrain}; everything else is rules. */
public final class Guard extends Actor {
    public enum State {
        /** Walking, climbing or falling under the brain's control. */
        ACTIVE,
        /** Stuck in a hole, waiting. Acts as a floor the runner can walk across. */
        TRAPPED,
        /** Rising out of its hole. */
        CLIMBING,
        /** Stepping sideways off the top of its hole (won't fall back in while doing so). */
        EXITING,
        /** Hanging in a cobweb: harmless and passable, until it breaks free. */
        SNARED,
        /** Frozen by a splash of slowness: harmless and solid (stand on him, can't pass him). */
        FROZEN,
        /** Crushed; reappears at the top after a delay. */
        DEAD
    }

    final int id;
    State state = State.ACTIVE;
    int timer;
    boolean carryingGold;
    long moveAcc;
    int holeX, holeY;
    int exitDir;
    /** The move chosen at the last tile center; kept until the next one. */
    Move plan;
    int blockedSteps;

    Guard(int id, int tileX, int tileY, int sub) {
        super(tileX, tileY, sub);
        this.id = id;
    }

    Guard(Guard o) {
        super(o);
        id = o.id;
        state = o.state;
        timer = o.timer;
        carryingGold = o.carryingGold;
        moveAcc = o.moveAcc;
        holeX = o.holeX;
        holeY = o.holeY;
        exitDir = o.exitDir;
        plan = o.plan;
        blockedSteps = o.blockedSteps;
    }

    public int id() { return id; }
    public State state() { return state; }
    public boolean isCarryingGold() { return carryingGold; }
}
