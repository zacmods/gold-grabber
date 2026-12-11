package com.zacmods.goldgrabber.core;

import java.util.List;
import java.util.function.Predicate;

/**
 * Plays a level from a written-down solution, with the real guards, so we know the level can be
 * won the way it was designed. Steps read like directions: "walk to column 9, climb to row 2,
 * dig right, wait until the guard is trapped". Coordinates are board tiles (column x from the
 * left, row y from the top). Any step that can't finish (caught, stuck, takes too long) throws
 * {@link Failed} with a picture of the board.
 *
 * <pre>
 * new Route(board).go(8).dig(1).waitUntil("guard trapped", b -> ...).go(18).climb(0).won();
 * </pre>
 */
public final class Route {
    public static final class Failed extends RuntimeException {
        Failed(String message) {
            super(message);
        }
    }

    private static final int STEP_LIMIT = 3000;
    private static final int STUCK_LIMIT = 80;

    private final BoardState b;
    private int ticks;
    private int step;

    public Route(BoardState board) {
        this.b = board;
    }

    public BoardState board() {
        return b;
    }

    public int ticks() {
        return ticks;
    }

    /** Run left or right until standing centered in column x. */
    public Route go(int x) {
        step++;
        int stuck = 0;
        int lastPx = Integer.MIN_VALUE, lastPy = Integer.MIN_VALUE;
        for (int i = 0; ; i++) {
            Runner r = b.runner();
            if (r.tileX() == x && r.offX() == 0 && !b.runnerFalling()) return this;
            Move m = x < r.tileX() || (x == r.tileX() && r.offX() > 0) ? Move.LEFT : Move.RIGHT;
            tick(m);
            if (r.px == lastPx && r.py == lastPy) {
                if (++stuck > STUCK_LIMIT) fail("stuck going to column " + x);
            } else {
                stuck = 0;
            }
            lastPx = r.px;
            lastPy = r.py;
            if (i > STEP_LIMIT) fail("took too long going to column " + x);
        }
    }

    /**
     * Walk toward column x until a portal sends you somewhere (the portal is usually at x itself).
     * Then stop, centered in the far portal.
     */
    public Route enter(int x) {
        step++;
        for (int i = 0; ; i++) {
            Runner r = b.runner();
            Move m = x < r.tileX() || (x == r.tileX() && r.offX() > 0) ? Move.LEFT : Move.RIGHT;
            if (r.tileX() == x && r.offX() == 0) fail("no portal at column " + x);
            for (BoardEvent e : tick(m)) {
                if (e.type() == BoardEvent.Type.RUNNER_TELEPORTED) return this;
            }
            if (i > STEP_LIMIT) fail("never reached a portal going to column " + x);
        }
    }

    /** Climb up or down (ladder, or off the bottom of a ladder) until centered on row y. */
    public Route climb(int y) {
        step++;
        int stuck = 0;
        int lastPy = Integer.MIN_VALUE;
        for (int i = 0; ; i++) {
            Runner r = b.runner();
            if (b.status() == BoardState.Status.WON) return this;
            if (r.tileY() == y && r.offY() == 0 && !b.runnerFalling()) return this;
            tick(y < r.tileY() || (y == r.tileY() && r.offY() > 0) ? Move.UP : Move.DOWN);
            if (r.py == lastPy) {
                if (++stuck > STUCK_LIMIT) fail("stuck climbing to row " + y);
            } else {
                stuck = 0;
            }
            lastPy = r.py;
            if (i > STEP_LIMIT) fail("took too long climbing to row " + y);
        }
    }

    /** Let go of a bar (or step off the bottom of a ladder) and wait to land. */
    public Route drop() {
        step++;
        tick(Move.DOWN);
        return land();
    }

    /** Wait until the runner is standing still on something. */
    public Route land() {
        for (int i = 0; b.runnerFalling() || b.runner().offY() != 0; i++) {
            tick(Move.NONE);
            if (i > STEP_LIMIT) fail("never landed");
        }
        return this;
    }

    /** Dig left (dir -1) or right (dir +1); fails if the dig couldn't start. Waits for the hole. */
    public Route dig(int dir) {
        step++;
        List<BoardEvent> events = tick(dir < 0 ? Move.DIG_LEFT : Move.DIG_RIGHT);
        boolean started = events.stream().anyMatch(e -> e.type() == BoardEvent.Type.DIG_STARTED);
        if (!started) fail("couldn't dig " + (dir < 0 ? "left" : "right"));
        for (int i = 0; b.runner().isDigging(); i++) {
            tick(Move.NONE);
            if (i > STEP_LIMIT) fail("dig never finished");
        }
        return this;
    }

    /**
     * Use the item in hand toward {@code dir} (-1 left, +1 right), turning that way first if needed.
     * Fails if nothing happened. A pickaxe dig waits for the hole, like {@link #dig}.
     */
    public Route use(int dir) {
        step++;
        if (b.runner().item() == null) fail("nothing in hand to use");
        if (b.runner().facing() != dir) tick(dir < 0 ? Move.LEFT : Move.RIGHT);
        List<BoardEvent> events = tick(Move.USE);
        boolean used = events.stream().anyMatch(e -> switch (e.type()) {
            case TNT_LIT, BIG_TNT_LIT, ROCK_PLACED, ROCK_PLUGGED_HOLE, PICKAXE_USED, WEB_LAID, POTION_THROWN, HONEY_LAID -> true;
            default -> false;
        });
        if (!used) fail("couldn't use the " + b.runner().item() + " toward " + (dir < 0 ? "the left" : "the right"));
        for (int i = 0; b.runner().isDigging(); i++) {
            tick(Move.NONE);
            if (i > STEP_LIMIT) fail("dig never finished");
        }
        return this;
    }

    /** The runner must be carrying {@code item} (or nothing, for null). */
    public Route holding(Item item) {
        step++;
        if (b.runner().item() != item) fail("expected to be holding " + item + " but holding " + b.runner().item());
        return this;
    }

    public Route waitTicks(int n) {
        step++;
        for (int i = 0; i < n; i++) tick(Move.NONE);
        return this;
    }

    /** Stand still until something is true (a guard is trapped, a guard is close, ...). */
    public Route waitUntil(String what, Predicate<BoardState> condition) {
        step++;
        for (int i = 0; !condition.test(b); i++) {
            tick(Move.NONE);
            if (i > STEP_LIMIT) fail("waited too long for: " + what);
        }
        return this;
    }

    /** The route must have won the level. */
    public Route won() {
        if (b.status() != BoardState.Status.WON) fail("the route ended without winning (gold left: " + b.goldLeft() + ")");
        return this;
    }

    // ------------------------------------------------------------------ helpers for conditions

    public static Predicate<BoardState> guardTrapped(int id) {
        return s -> s.guards().get(id).state() == Guard.State.TRAPPED;
    }

    /** Guard {@code id} is within {@code tiles} columns of the runner, on the runner's row. */
    public static Predicate<BoardState> guardWithin(int id, int tiles) {
        return s -> {
            Guard g = s.guards().get(id);
            Runner r = s.runner();
            return g.tileY() == r.tileY() && Math.abs(g.tileX() - r.tileX()) <= tiles;
        };
    }

    // ------------------------------------------------------------------ internals

    private List<BoardEvent> tick(Move m) {
        if (b.status() == BoardState.Status.LOST) fail("caught");
        if (b.status() == BoardState.Status.WON) return List.of();
        List<BoardEvent> events = b.tick(m);
        ticks++;
        if (b.status() == BoardState.Status.LOST) fail("caught");
        return events;
    }

    private void fail(String why) {
        throw new Failed(b.level().name() + ", step " + step + " (tick " + ticks + "): " + why + "\n" + b.toAscii());
    }
}
