package com.zacmods.goldgrabber.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * The whole game, as a deterministic tick-based simulation with no Minecraft code in it.
 * Same level + same seed + same inputs = same game, which is what replays, server-side
 * multiplayer and unit tests rely on.
 *
 * <p>Coordinates: x grows to the right, y grows downward, row 0 is the top. Call
 * {@link #tick(Move)} 20 times a second and read the state back to draw it.
 */
public final class BoardState {
    public enum Status { PLAYING, WON, LOST }

    private final Level level;
    private final Rules rules;
    private final int sub;
    private final int width;
    private final int height;
    private final boolean[][] gold;
    private final Hole[][] holeGrid;
    private final List<Hole> holes = new ArrayList<>();
    private final Runner runner;
    private final List<Guard> guards = new ArrayList<>();
    private final GuardBrain brain;
    private final Random rng;
    private final List<BoardEvent> events = new ArrayList<>();
    /** The guard that stopped the last step, if one did. */
    private Guard lastBlocker;

    private int goldLeft;
    private boolean laddersRevealed;
    private long tickCount;
    private Status status = Status.PLAYING;

    public BoardState(Level level, Rules rules, long seed, GuardBrain brain) {
        this.level = level;
        this.rules = rules;
        this.sub = rules.sub();
        this.width = level.width();
        this.height = level.height();
        this.brain = brain;
        this.rng = new Random(seed);
        this.gold = new boolean[height][width];
        this.holeGrid = new Hole[height][width];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                gold[y][x] = level.gold(x, y);
                if (gold[y][x]) goldLeft++;
            }
        }
        runner = new Runner(level.runnerStart().x(), level.runnerStart().y(), sub);
        int id = 0;
        for (Level.Point p : level.guardStarts()) guards.add(new Guard(id++, p.x(), p.y(), sub));
        if (goldLeft == 0) laddersRevealed = true;
    }

    // ------------------------------------------------------------------ tick

    /** Advance one game tick. Returns what happened, for sounds/particles/block updates. */
    public List<BoardEvent> tick(Move input) {
        events.clear();
        if (status != Status.PLAYING) return List.of();
        tickCount++;

        runner.prevPx = runner.px;
        runner.prevPy = runner.py;
        for (Guard g : guards) {
            g.prevPx = g.px;
            g.prevPy = g.py;
        }

        updateRunner(input == null ? Move.NONE : input);
        for (Guard g : guards) updateGuard(g);
        updateHoles();
        checkCollisions();

        if (status == Status.PLAYING && runner.alive && goldLeft == 0
                && runner.tileY() == 0 && runner.offY() == 0) {
            status = Status.WON;
            emit(BoardEvent.Type.LEVEL_COMPLETE, runner.tileX(), 0);
        }
        return List.copyOf(events);
    }

    // ------------------------------------------------------------------ runner

    private void updateRunner(Move in) {
        Runner r = runner;
        if (!r.alive) return;
        if (r.digTicks > 0) {           // locked in place while digging
            r.digTicks--;
            return;
        }
        if (isFalling(r)) {
            fallStep(r);
        } else {
            applyMove(r, in);
        }
        int tx = r.tileX(), ty = r.tileY();
        if (gold[ty][tx] && Math.abs(r.offX()) <= 1 && Math.abs(r.offY()) <= 1) {
            gold[ty][tx] = false;
            goldLeft--;
            emit(BoardEvent.Type.GOLD_COLLECTED, tx, ty);
            if (goldLeft == 0 && !laddersRevealed) {
                laddersRevealed = true;
                emit(BoardEvent.Type.LADDERS_REVEALED, tx, ty);
            }
        }
    }

    private void tryDig(int dir) {
        Runner r = runner;
        r.facing = dir;
        int tx = r.tileX(), ty = r.tileY();
        int sx = tx + dir;
        // The cell beside you must be open (air, or a hole you've already dug) with nothing in it...
        // Digging beside an open hole is what makes the classic "double dig" through two layers work.
        if (!(isOpenAir(sx, ty) || isHole(sx, ty)) || hasGold(sx, ty) || guardAt(sx, ty, null) != null) return;
        // ...and the cell below that must be intact brick.
        if (tileAt(sx, ty + 1) != Tile.BRICK || holeGrid[ty + 1][sx] != null) return;

        r.px = tx * sub;                 // snap to the tile center, like the original
        r.digTicks = rules.digTicks() - 1;   // this tick counts; the lock ends as the hole opens
        Hole h = new Hole(sx, ty + 1, Hole.Phase.DIGGING, rules.digTicks());
        holeGrid[ty + 1][sx] = h;
        holes.add(h);
        emit(BoardEvent.Type.DIG_STARTED, sx, ty + 1);
    }

    // ------------------------------------------------------------------ guards

    private void updateGuard(Guard g) {
        switch (g.state) {
            case DEAD -> {
                if (--g.timer <= 0) respawn(g);
            }
            case TRAPPED -> {
                if (--g.timer <= 0) g.state = Guard.State.CLIMBING;
            }
            case CLIMBING -> {
                if (!guardMovesThisTick(g)) return;
                int targetPy = (g.holeY - 1) * sub;
                if (g.py > targetPy) {
                    if (!canEnter(g.holeX, g.holeY - 1)) return;
                    if (blockedByGuard(g, g.px, g.py - 1) != null) return;   // someone standing on the lid
                    g.py--;
                }
                if (g.py == targetPy) {
                    g.state = Guard.State.EXITING;
                    g.exitDir = chooseExitDir(g);
                    emit(BoardEvent.Type.GUARD_ESCAPED, g.holeX, g.holeY);
                }
            }
            case EXITING -> {
                if (!guardMovesThisTick(g)) return;
                if (!tryStep(g, g.exitDir, 0)) {
                    g.exitDir = -g.exitDir;
                    if (!tryStep(g, g.exitDir, 0)) {
                        g.state = Guard.State.ACTIVE;   // boxed in: drop back into the hole
                        return;
                    }
                }
                g.facing = g.exitDir;
                if (g.tileX() != g.holeX) g.state = Guard.State.ACTIVE;
            }
            case ACTIVE -> {
                if (guardMovesThisTick(g)) {
                    if (isFalling(g)) {
                        fallStep(g);
                        g.plan = null;
                    } else if (!isHole(g.tileX(), g.tileY())) {
                        stepGuard(g);
                    }
                    // Guards stop in a hole even if there's more open space below it.
                    if (g.offY() == 0 && isHole(g.tileX(), g.tileY())) trap(g);
                }
                if (g.state == Guard.State.ACTIVE) guardGold(g);
            }
        }
    }

    /**
     * Like the original, a guard decides only when it stands at the center of a tile, then keeps
     * going that way until it reaches the next center. Deciding mid-step made guards dither on
     * tile boundaries.
     */
    private void stepGuard(Guard g) {
        if (g.plan == null || (g.offX() == 0 && g.offY() == 0)) {
            g.plan = brain.choose(this, g);
        }
        int beforeX = g.px, beforeY = g.py;
        lastBlocker = null;
        applyMove(g, g.plan);
        if (g.px != beforeX || g.py != beforeY) {
            g.blockedSteps = 0;
            return;
        }
        if (lastBlocker != null) {
            // Two guards in each other's way (say, one going up a ladder, one coming down):
            // after a moment the higher-numbered one backs off and lets the other through.
            if (++g.blockedSteps >= 2 && g.id > lastBlocker.id) {
                g.plan = opposite(g.plan);
                g.blockedSteps = 0;
            }
        } else {
            g.plan = null;      // a wall or the floor stopped it: decide again
        }
    }

    private static Move opposite(Move m) {
        return switch (m) {
            case LEFT -> Move.RIGHT;
            case RIGHT -> Move.LEFT;
            case UP -> Move.DOWN;
            case DOWN -> Move.UP;
            default -> Move.NONE;
        };
    }

    /**
     * The original's guard pacing: all guards share a pool of moves per tick that grows with their
     * number (about (n + 1) / 3 moves per tick, but 1/2 for a lone guard), so each guard is slower
     * than the runner and gets slower still in a crowd. Counted here in sixths of a move.
     */
    private boolean guardMovesThisTick(Guard g) {
        int n = guards.size();
        long poolSixths = n == 1 ? 3 : 2L * (n + 1);
        g.moveAcc += poolSixths * rules.guardPacePercent();
        long perGuard = 6L * n * 100;
        if (g.moveAcc >= perGuard) {
            g.moveAcc -= perGuard;
            return true;
        }
        return false;
    }

    private int chooseExitDir(Guard g) {
        int dir = Integer.signum(runner.px - g.px);
        if (dir == 0) dir = g.facing;
        if (!canEnter(g.holeX + dir, g.holeY - 1)) dir = -dir;
        return dir;
    }

    private void trap(Guard g) {
        int tx = g.tileX(), ty = g.tileY();
        g.px = tx * sub;
        g.py = ty * sub;
        g.state = Guard.State.TRAPPED;
        g.plan = null;
        g.timer = rules.guardTrapTicks();
        g.holeX = tx;
        g.holeY = ty;
        emit(BoardEvent.Type.GUARD_TRAPPED, tx, ty);
        if (g.carryingGold && isOpenAir(tx, ty - 1) && !hasGold(tx, ty - 1)) {
            gold[ty - 1][tx] = true;     // gold pops out on top of the hole
            g.carryingGold = false;
            emit(BoardEvent.Type.GUARD_DROPPED_GOLD, tx, ty - 1);
        }
    }

    private void guardGold(Guard g) {
        int tx = g.tileX(), ty = g.tileY();
        if (!g.carryingGold) {
            if (gold[ty][tx] && Math.abs(g.offX()) <= 1 && Math.abs(g.offY()) <= 1) {
                gold[ty][tx] = false;
                g.carryingGold = true;
                g.carryTimer = rules.guardCarryMin()
                        + rng.nextInt(rules.guardCarryMax() - rules.guardCarryMin() + 1);
                emit(BoardEvent.Type.GUARD_TOOK_GOLD, tx, ty);
            }
        } else if (g.carryTimer > 0) {
            g.carryTimer--;
        } else if (g.offX() == 0 && g.offY() == 0 && !isFalling(g)
                && tileAt(tx, ty) == Tile.EMPTY && !gold[ty][tx]) {
            gold[ty][tx] = true;
            g.carryingGold = false;
            emit(BoardEvent.Type.GUARD_DROPPED_GOLD, tx, ty);
        }
    }

    private void killGuard(Guard g) {
        g.state = Guard.State.DEAD;
        g.timer = rules.guardRespawnTicks();
        emit(BoardEvent.Type.GUARD_KILLED, g.tileX(), g.tileY());
    }

    /** Reappear on the highest row that has a free open cell, at a random column. */
    private void respawn(Guard g) {
        for (int y = 0; y < height; y++) {
            int start = rng.nextInt(width);
            for (int i = 0; i < width; i++) {
                int x = (start + i) % width;
                if (tileAt(x, y) == Tile.EMPTY && !gold[y][x] && guardAt(x, y, g) == null
                        && !(runner.tileX() == x && Math.abs(runner.tileY() - y) <= 1)) {
                    g.teleport(x, y);
                    g.state = Guard.State.ACTIVE;
                    g.plan = null;
                    g.moveAcc = 0;
                    emit(BoardEvent.Type.GUARD_RESPAWNED, x, y);
                    return;
                }
            }
        }
        g.timer = 1; // nowhere free right now; try again next tick
    }

    // ------------------------------------------------------------------ holes

    private void updateHoles() {
        Iterator<Hole> it = holes.iterator();
        while (it.hasNext()) {
            Hole h = it.next();
            switch (h.phase) {
                case DIGGING -> {
                    if (guardAt(h.x, h.y - 1, null) != null) {   // a guard stepped over it: dig fails
                        it.remove();
                        holeGrid[h.y][h.x] = null;
                        runner.digTicks = 0;
                        emit(BoardEvent.Type.DIG_ABORTED, h.x, h.y);
                    } else if (--h.ticks <= 0) {
                        h.setPhase(Hole.Phase.OPEN, rules.holeOpenTicks());
                        emit(BoardEvent.Type.HOLE_OPENED, h.x, h.y);
                    }
                }
                case OPEN -> {
                    if (--h.ticks <= 0) {
                        h.setPhase(Hole.Phase.FILLING, rules.holeFillTicks());
                        emit(BoardEvent.Type.HOLE_FILLING, h.x, h.y);
                    }
                }
                case FILLING -> {
                    if (--h.ticks <= 0) {
                        it.remove();
                        holeGrid[h.y][h.x] = null;
                        emit(BoardEvent.Type.HOLE_CLOSED, h.x, h.y);
                        crush(h.x, h.y);
                    }
                }
            }
        }
    }

    private void crush(int x, int y) {
        if (runner.alive && runner.tileX() == x && runner.tileY() == y) killRunner();
        for (Guard g : guards) {
            if (g.state != Guard.State.DEAD && g.tileX() == x && g.tileY() == y) killGuard(g);
        }
    }

    // ------------------------------------------------------------------ shared movement

    private void applyMove(Actor a, Move m) {
        switch (m) {
            case LEFT -> moveHorizontal(a, -1);
            case RIGHT -> moveHorizontal(a, 1);
            case UP -> climb(a, -1);
            case DOWN -> climb(a, 1);
            case DIG_LEFT -> { if (a == runner) tryDig(-1); }
            case DIG_RIGHT -> { if (a == runner) tryDig(1); }
            case NONE -> { }
        }
    }

    private void moveHorizontal(Actor a, int dir) {
        a.facing = dir;
        int oy = a.offY();
        if (oy != 0) tryStep(a, 0, -Integer.signum(oy));   // drift onto the row's center line
        tryStep(a, dir, 0);
    }

    private void climb(Actor a, int dir) {
        int tx = a.tileX(), ty = a.tileY(), oy = a.offY();
        boolean allowed;
        if (dir < 0) {
            allowed = isLadder(tx, ty) || (oy > 0 && isLadder(tx, ty + 1));
        } else {
            allowed = isLadder(tx, ty) || isLadder(tx, ty + 1)
                    || (isBar(tx, ty) && oy == 0 && !supportBelow(a, tx, ty));
        }
        if (!allowed) return;
        int ox = a.offX();
        if (ox != 0) tryStep(a, -Integer.signum(ox), 0);    // drift onto the ladder's center line
        tryStep(a, 0, dir);
    }

    private void fallStep(Actor a) {
        int ox = a.offX();
        if (ox != 0) a.px -= Integer.signum(ox);
        tryStep(a, 0, 1);
    }

    /**
     * Move one sub-step. You can always move toward your tile's center; moving past it
     * requires the neighboring tile in that direction to be enterable.
     */
    private boolean tryStep(Actor a, int dx, int dy) {
        int tx = a.tileX(), ty = a.tileY(), ox = a.offX(), oy = a.offY();
        if (dx != 0) {
            boolean leaving = dx < 0 ? ox <= 0 : ox >= 0;
            if (leaving && !canEnter(tx + dx, ty)) return false;
        }
        if (dy != 0) {
            boolean leaving = dy < 0 ? oy <= 0 : oy >= 0;
            if (leaving && !canEnter(tx, ty + dy)) return false;
        }
        int nx = a.px + dx, ny = a.py + dy;
        if (a instanceof Guard g) {
            Guard blocker = blockedByGuard(g, nx, ny);
            if (blocker != null) {
                lastBlocker = blocker;
                return false;
            }
        }
        a.px = nx;
        a.py = ny;
        return true;
    }

    /** Guards can't walk through each other (they can stand on each other's heads). */
    private Guard blockedByGuard(Guard g, int nx, int ny) {
        for (Guard h : guards) {
            if (h == g || h.state == Guard.State.DEAD) continue;
            int ndx = Math.abs(nx - h.px), ndy = Math.abs(ny - h.py);
            if (ndx < sub && ndy < sub) {
                int odx = Math.abs(g.px - h.px), ody = Math.abs(g.py - h.py);
                if (ndx + ndy < odx + ody) return h;
            }
        }
        return null;
    }

    private boolean isFalling(Actor a) {
        int tx = a.tileX(), ty = a.tileY(), oy = a.offY();
        if (isLadder(tx, ty)) return false;
        if (isBar(tx, ty) && oy == 0) return false;
        if (oy < 0) return true;
        return !supportBelow(a, tx, ty);
    }

    private boolean supportBelow(Actor a, int tx, int ty) {
        return isFloor(tx, ty + 1) || guardAt(tx, ty + 1, a) != null;
    }

    private void checkCollisions() {
        if (!runner.alive) return;
        int reach = sub - 1;
        for (Guard g : guards) {
            if (g.state == Guard.State.DEAD) continue;
            if (Math.abs(runner.px - g.px) < reach && Math.abs(runner.py - g.py) < reach) {
                killRunner();
                return;
            }
        }
    }

    private void killRunner() {
        runner.alive = false;
        status = Status.LOST;
        emit(BoardEvent.Type.RUNNER_DIED, runner.tileX(), runner.tileY());
    }

    private void emit(BoardEvent.Type type, int x, int y) {
        events.add(new BoardEvent(type, x, y));
    }

    // ------------------------------------------------------------------ queries (used by brains & renderers)

    public boolean inBounds(int x, int y) {
        return x >= 0 && y >= 0 && x < width && y < height;
    }

    /** Terrain at a cell. Anything outside the board counts as SOLID. */
    public Tile tileAt(int x, int y) {
        return inBounds(x, y) ? level.tile(x, y) : Tile.SOLID;
    }

    public boolean isLadder(int x, int y) {
        Tile t = tileAt(x, y);
        return t == Tile.LADDER || (t == Tile.HIDDEN_LADDER && laddersRevealed);
    }

    public boolean isBar(int x, int y) {
        return tileAt(x, y) == Tile.BAR;
    }

    /** True for open air (including a hidden ladder that hasn't appeared yet). */
    public boolean isOpenAir(int x, int y) {
        Tile t = tileAt(x, y);
        return t == Tile.EMPTY || (t == Tile.HIDDEN_LADDER && !laddersRevealed);
    }

    /** True if this brick cell currently has an open (or refilling) hole in it. */
    public boolean isHole(int x, int y) {
        Hole h = holeAt(x, y);
        return h != null && h.phase != Hole.Phase.DIGGING;
    }

    /** Can an actor move into this cell? */
    public boolean canEnter(int x, int y) {
        Tile t = tileAt(x, y);
        if (t == Tile.SOLID) return false;
        if (t == Tile.BRICK) return isHole(x, y);
        return true;
    }

    /** Can an actor stand on top of this cell? */
    public boolean isFloor(int x, int y) {
        Tile t = tileAt(x, y);
        if (t == Tile.SOLID) return true;
        if (t == Tile.BRICK) return !isHole(x, y);
        return isLadder(x, y);
    }

    /** Could an actor stay put at the center of (x, y) without falling? */
    public boolean isStandable(int x, int y) {
        return isLadder(x, y) || isBar(x, y) || isFloor(x, y + 1) || guardAt(x, y + 1, null) != null;
    }

    public boolean hasGold(int x, int y) {
        return inBounds(x, y) && gold[y][x];
    }

    public Hole holeAt(int x, int y) {
        return inBounds(x, y) ? holeGrid[y][x] : null;
    }

    /** A living guard whose tile is (x, y), ignoring {@code exclude}; or null. */
    public Guard guardAt(int x, int y, Actor exclude) {
        for (Guard g : guards) {
            if (g != exclude && g.state != Guard.State.DEAD && g.tileX() == x && g.tileY() == y) return g;
        }
        return null;
    }

    /** Is the runner in the air right now? */
    public boolean runnerFalling() {
        return runner.alive && isFalling(runner);
    }

    public Level level() { return level; }
    public Rules rules() { return rules; }
    public int width() { return width; }
    public int height() { return height; }
    public Runner runner() { return runner; }
    public List<Guard> guards() { return Collections.unmodifiableList(guards); }
    public List<Hole> holes() { return Collections.unmodifiableList(holes); }
    public int goldLeft() { return goldLeft; }
    public boolean laddersRevealed() { return laddersRevealed; }
    public long tickCount() { return tickCount; }
    public Status status() { return status; }

    /** Text picture of the board, for tests and debugging. */
    public String toAscii() {
        StringBuilder sb = new StringBuilder();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                char c;
                Guard g = guardAt(x, y, null);
                Hole h = holeAt(x, y);
                if (runner.alive && runner.tileX() == x && runner.tileY() == y) c = '&';
                else if (g != null) c = g.state == Guard.State.TRAPPED ? 'x' : '0';
                else if (h != null && h.phase != Hole.Phase.DIGGING) c = 'o';
                else if (gold[y][x]) c = '$';
                else if (tileAt(x, y) == Tile.HIDDEN_LADDER) c = laddersRevealed ? 'H' : ' ';
                else c = tileAt(x, y).symbol;
                sb.append(c);
            }
            sb.append('\n');
        }
        return sb.toString();
    }
}
