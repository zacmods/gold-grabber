package com.zacmods.goldgrabber.core;

/**
 * Decides where an ACTIVE, non-falling guard wants to go this step. The board enforces the
 * movement rules, so a brain can only ask, never cheat. Dig moves are ignored for guards.
 */
@FunctionalInterface
public interface GuardBrain {
    Move choose(BoardState board, Guard guard);

    /** A brain that stands still. Useful in tests. */
    GuardBrain IDLE = (board, guard) -> Move.NONE;
}
