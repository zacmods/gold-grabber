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
    private final long seed;
    /** Respawn draws made so far, so a {@link #copy} can pick up the same random sequence. */
    private int draws;
    private final List<BoardEvent> events = new ArrayList<>();
    private final Item[][] items;
    private final boolean[][] rock;
    private final List<Bomb> bombs = new ArrayList<>();
    private final boolean[][] webs;
    /** Honey on the ground. */
    private final boolean[][] honey;
    /** In honey, only one move chance in this many moves you. */
    public static final int HONEY_SLOW = 3;
    /** For each portal cell, its partner's x and y (or -1). */
    private final int[][] portalToX, portalToY;

    /** How long a cobweb holds a guard (a little over ten seconds at the default speed). */
    public static final int SNARE_TICKS = 170;
    /** How long a splash of slowness freezes a guard. */
    public static final int FREEZE_TICKS = 200;
    /** How far along your row a thrown potion reaches. */
    public static final int POTION_RANGE = 4;
    /** Big TNT: a longer fuse for a bigger blast. */
    public static final int BIG_TNT_FUSE = 48;
    public static final int BIG_BLAST_RADIUS = 2;
    /** Terrain a big blast has broken for good. */
    private final boolean[][] gone;

    /** Ticks from lighting a TNT to the blast (a bit over two seconds at the default speed). */
    public static final int TNT_FUSE = 36;
    /** How far the blast reaches from the TNT, in every direction (1 = the 3x3 around it). */
    public static final int BLAST_RADIUS = 1;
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
        this.seed = seed;
        this.rng = new Random(seed);
        this.gold = new boolean[height][width];
        this.holeGrid = new Hole[height][width];
        this.items = new Item[height][width];
        this.rock = new boolean[height][width];
        this.webs = new boolean[height][width];
        this.honey = new boolean[height][width];
        this.gone = new boolean[height][width];
        this.portalToX = new int[height][width];
        this.portalToY = new int[height][width];
        for (int[] row : portalToX) java.util.Arrays.fill(row, -1);
        for (int[] row : portalToY) java.util.Arrays.fill(row, -1);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int p = level.portal(x, y);
                if (p == 0) continue;
                for (int y2 = 0; y2 < height; y2++) {
                    for (int x2 = 0; x2 < width; x2++) {
                        if ((x2 != x || y2 != y) && level.portal(x2, y2) == p) {
                            portalToX[y][x] = x2;
                            portalToY[y][x] = y2;
                        }
                    }
                }
            }
        }
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                items[y][x] = level.item(x, y);
                honey[y][x] = level.honey(x, y);
                gold[y][x] = level.gold(x, y);
                if (gold[y][x]) goldLeft++;
            }
        }
        runner = new Runner(level.runnerStart().x(), level.runnerStart().y(), sub);
        int id = 0;
        for (Level.Point p : level.guardStarts()) guards.add(new Guard(id++, p.x(), p.y(), sub));
        if (goldLeft == 0) laddersRevealed = true;
    }

    private BoardState(BoardState o) {
        level = o.level;
        rules = o.rules;
        sub = o.sub;
        width = o.width;
        height = o.height;
        brain = o.brain;
        seed = o.seed;
        rng = new Random(seed);
        for (draws = 0; draws < o.draws; draws++) rng.nextInt(width);
        portalToX = o.portalToX;
        portalToY = o.portalToY;
        gold = copyOf(o.gold);
        rock = copyOf(o.rock);
        webs = copyOf(o.webs);
        honey = copyOf(o.honey);
        gone = copyOf(o.gone);
        items = new Item[height][];
        for (int y = 0; y < height; y++) items[y] = o.items[y].clone();
        holeGrid = new Hole[height][width];
        for (Hole h : o.holes) {
            Hole c = new Hole(h);
            holes.add(c);
            holeGrid[c.y][c.x] = c;
        }
        for (Bomb b : o.bombs) bombs.add(new Bomb(b));
        runner = new Runner(o.runner);
        for (Guard g : o.guards) guards.add(new Guard(g));
        goldLeft = o.goldLeft;
        laddersRevealed = o.laddersRevealed;
        tickCount = o.tickCount;
        status = o.status;
    }

    private static boolean[][] copyOf(boolean[][] grid) {
        boolean[][] out = new boolean[grid.length][];
        for (int y = 0; y < grid.length; y++) out[y] = grid[y].clone();
        return out;
    }

    /** An independent copy that plays on exactly as this board would (for the level solver). */
    BoardState copy() {
        return new BoardState(this);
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
        updateBombs();
        settleHoney();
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
        boolean moving = isFalling(r) || in == Move.LEFT || in == Move.RIGHT || in == Move.UP || in == Move.DOWN;
        if (moving && stuckInHoney(r)) {
            // Wading through honey: this tick goes nowhere.
        } else if (isFalling(r)) {
            fallStep(r);
        } else {
            applyMove(r, in);
        }
        teleport(r);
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
        if (r.alive && r.item == null && items[ty][tx] != null && Math.abs(r.offX()) <= 1 && Math.abs(r.offY()) <= 1) {
            r.item = items[ty][tx];
            items[ty][tx] = null;
            emit(BoardEvent.Type.ITEM_PICKED_UP, tx, ty);
        }
    }

    // ------------------------------------------------------------------ items

    private void useItem() {
        Runner r = runner;
        if (r.item == null) return;
        switch (r.item) {
            case PICKAXE -> tryDig(r.facing);
            case TNT -> placeTnt();
            case COBBLESTONE -> placeRock();
            case COBWEB -> layWeb();
            case BIG_TNT -> placeTnt();
            case SLOWNESS -> throwPotion();
            case HONEY -> layHoney();
        }
    }

    /** Lay the honey in the cell in front (or at your feet against a wall); it drops to the ground. */
    private void layHoney() {
        Runner r = runner;
        int tx = r.tileX(), ty = r.tileY();
        int hx = canEnter(tx + r.facing, ty) ? tx + r.facing : tx;
        int hy = ty;
        while (honeyFalls(hx, hy)) hy++;
        if (honey[hy][hx]) return;
        honey[hy][hx] = true;
        r.item = null;
        emit(BoardEvent.Type.HONEY_LAID, hx, hy);
    }

    /** Honey with nothing under it to rest on sinks: into a fresh hole, or down a broken gap. */
    private boolean honeyFalls(int x, int y) {
        return y + 1 < height && canEnter(x, y + 1) && !isFloor(x, y + 1) && !isLadder(x, y) && !isBar(x, y);
    }

    /** Let any honey whose ground has gone (a hole dug or blasted under it) drop. */
    private void settleHoney() {
        for (int y = height - 2; y >= 0; y--) {
            for (int x = 0; x < width; x++) {
                if (!honey[y][x] || !honeyFalls(x, y)) continue;
                int ny = y;
                while (honeyFalls(x, ny)) ny++;
                honey[y][x] = false;
                honey[ny][x] = true;
            }
        }
    }

    /**
     * Honey slows whoever is in it: true when this move chance is lost to the honey (only every
     * third one gets through).
     */
    private boolean stuckInHoney(Actor a) {
        if (!honey[a.tileY()][a.tileX()]) {
            a.honeyAcc = 0;
            return false;
        }
        return ++a.honeyAcc % HONEY_SLOW != 0;
    }

    /** Throw the potion along the row: the first guard within reach is frozen solid. */
    private void throwPotion() {
        Runner r = runner;
        int tx = r.tileX(), ty = r.tileY();
        int x = tx;
        Guard hit = null;
        for (int i = 1; i <= POTION_RANGE; i++) {
            int cx = tx + r.facing * i;
            if (!canEnter(cx, ty)) break;
            x = cx;
            hit = firstGuardNear(cx, ty);
            // It also splashes down into a gap in front of you: a guard there (or falling through)
            // freezes where he is, and his head makes a bridge.
            if (hit == null && !isFloor(cx, ty + 1)) hit = firstGuardNear(cx, ty + 1);
            if (hit != null) break;
        }
        r.item = null;
        emit(BoardEvent.Type.POTION_THROWN, x, ty);
        if (hit == null) return;
        hit.state = Guard.State.FROZEN;
        hit.timer = FREEZE_TICKS;
        hit.plan = null;
        hit.px = hit.tileX() * sub;     // he sets solid where he stands
        hit.py = hit.tileY() * sub;
        emit(BoardEvent.Type.GUARD_FROZEN, hit.tileX(), hit.tileY());
    }

    /** A guard that can be frozen at this cell (walking, climbing or falling through it). */
    private Guard firstGuardNear(int x, int y) {
        for (Guard g : guards) {
            if ((g.state == Guard.State.ACTIVE || g.state == Guard.State.EXITING || g.state == Guard.State.CLIMBING)
                    && g.tileX() == x && g.tileY() == y) return g;
        }
        return null;
    }

    /** Lay the cobweb in the cell in front (or at your feet against a wall); it drops to the ground. */
    private void layWeb() {
        Runner r = runner;
        int tx = r.tileX(), ty = r.tileY();
        int wx = canEnter(tx + r.facing, ty) ? tx + r.facing : tx;
        int wy = ty;
        while (canEnter(wx, wy + 1) && !isFloor(wx, wy + 1) && !isLadder(wx, wy) && !isBar(wx, wy) && wy + 1 < height) wy++;
        if (webs[wy][wx]) return;
        webs[wy][wx] = true;
        r.item = null;
        emit(BoardEvent.Type.WEB_LAID, wx, wy);
    }

    /** A guard at the middle of a cell with a cobweb in it is caught. */
    private void checkSnare(Guard g) {
        int tx = g.tileX(), ty = g.tileY();
        if (!webs[ty][tx] || Math.abs(g.offX()) > 1 || g.offY() != 0) return;
        webs[ty][tx] = false;
        g.px = tx * sub;
        g.py = ty * sub;
        g.state = Guard.State.SNARED;
        g.plan = null;
        g.timer = SNARE_TICKS;
        emit(BoardEvent.Type.GUARD_SNARED, tx, ty);
        if (g.carryingGold && !gold[ty][tx]) {
            gold[ty][tx] = true;          // shaken loose: it's in his cell, for you to take
            g.carryingGold = false;
            emit(BoardEvent.Type.GUARD_DROPPED_GOLD, tx, ty);
        }
    }

    /**
     * Reaching the very middle of a portal cell sends you (or a guard) out of its partner, still
     * heading the same way. You can't go straight back in: step off the far portal first. A guard
     * waits if another guard is standing in the far portal.
     */
    private void teleport(Actor a) {
        int tx = a.tileX(), ty = a.tileY();
        if (a.portalLockX >= 0 && (tx != a.portalLockX || ty != a.portalLockY)) {
            a.portalLockX = -1;
            a.portalLockY = -1;
        }
        if (!inBounds(tx, ty) || portalToX[ty][tx] < 0 || a.offX() != 0 || a.offY() != 0) return;
        if (tx == a.portalLockX && ty == a.portalLockY) return;
        int ox = portalToX[ty][tx], oy = portalToY[ty][tx];
        if (a instanceof Guard g && guardAt(ox, oy, g) != null) return;
        a.px = ox * sub;
        a.py = oy * sub;
        a.portalLockX = ox;
        a.portalLockY = oy;
        if (a instanceof Guard g) {
            g.plan = null;
            emit(BoardEvent.Type.GUARD_TELEPORTED, ox, oy);
        } else {
            emit(BoardEvent.Type.RUNNER_TELEPORTED, ox, oy);
        }
    }

    /** Toss the TNT into the cell in front (or drop it at your feet against a wall); it falls to the ground. */
    private void placeTnt() {
        Runner r = runner;
        int tx = r.tileX(), ty = r.tileY();
        int bx = canEnter(tx + r.facing, ty) ? tx + r.facing : tx;
        int by = ty;
        while (canEnter(bx, by + 1) && !isFloor(bx, by + 1) && !isLadder(bx, by) && by + 1 < height) by++;
        if (bombAt(bx, by) != null) return;
        boolean big = r.item == Item.BIG_TNT;
        bombs.add(new Bomb(bx, by, big ? BIG_TNT_FUSE : TNT_FUSE, big));
        r.item = null;
        emit(big ? BoardEvent.Type.BIG_TNT_LIT : BoardEvent.Type.TNT_LIT, bx, by);
    }

    /** Drop the cobblestone into the empty cell in front; it falls until something stops it. */
    private void placeRock() {
        Runner r = runner;
        int x = r.tileX() + r.facing, y = r.tileY();
        if (!rockCanFill(x, y)) return;
        while (true) {
            if (rockCanFill(x, y + 1)) {
                y++;
                continue;
            }
            Hole h = holeAt(x, y + 1);
            if (h != null && h.phase != Hole.Phase.DIGGING && guardAt(x, y + 1, null) == null
                    && bombAt(x, y + 1) == null && !(runner.tileX() == x && runner.tileY() == y + 1)) {
                // Into an open hole: the rock plugs it, and the cell is solid again straight away.
                holes.remove(h);
                holeGrid[y + 1][x] = null;
                honey[y + 1][x] = false;
                r.item = null;
                emit(BoardEvent.Type.ROCK_PLUGGED_HOLE, x, y + 1);
                emit(BoardEvent.Type.HOLE_CLOSED, x, y + 1);
                return;
            }
            break;
        }
        rock[y][x] = true;
        honey[y][x] = false;
        r.item = null;
        emit(BoardEvent.Type.ROCK_PLACED, x, y);
    }

    /** Plain empty air with nothing in it: where a falling rock can go. */
    private boolean rockCanFill(int x, int y) {
        return inBounds(x, y) && tileAt(x, y) == Tile.EMPTY && !gold[y][x] && items[y][x] == null
                && bombAt(x, y) == null && guardAt(x, y, null) == null
                && !(runner.tileX() == x && runner.tileY() == y);
    }

    private void updateBombs() {
        for (Bomb b : bombs) b.fuse--;
        while (true) {
            Bomb due = null;
            for (Bomb b : bombs) if (b.fuse <= 0) { due = b; break; }
            if (due == null) return;
            bombs.remove(due);
            explode(due);    // a blast sets off any TNT it reaches on the next tick
        }
    }

    private void explode(Bomb b) {
        emit(b.big ? BoardEvent.Type.BIG_TNT_EXPLODED : BoardEvent.Type.TNT_EXPLODED, b.x, b.y);
        int radius = b.big ? BIG_BLAST_RADIUS : BLAST_RADIUS;
        for (int y = b.y - radius; y <= b.y + radius; y++) {
            for (int x = b.x - radius; x <= b.x + radius; x++) {
                if (!inBounds(x, y)) continue;
                honey[y][x] = false;        // the blast throws the honey about: it's gone
                if (b.big) {
                    Tile t = level.tile(x, y);
                    boolean breakable = rock[y][x] || (!gone[y][x] && (t == Tile.BRICK || t == Tile.SOLID || t == Tile.TRAP));
                    if (breakable) {
                        rock[y][x] = false;
                        gone[y][x] = true;
                        Hole h = holeGrid[y][x];
                        if (h != null) {
                            holes.remove(h);
                            holeGrid[y][x] = null;
                            if (h.phase == Hole.Phase.DIGGING) runner.digTicks = 0;
                        }
                        emit(BoardEvent.Type.TERRAIN_DESTROYED, x, y);
                    }
                    for (Bomb other : bombs) {
                        if (other.x == x && other.y == y) other.fuse = Math.min(other.fuse, 1);
                    }
                    continue;
                }
                if (rock[y][x]) {
                    rock[y][x] = false;
                    Hole h = holeGrid[y][x];
                    if (h != null) {
                        holes.remove(h);
                        holeGrid[y][x] = null;
                    }
                    emit(BoardEvent.Type.ROCK_DESTROYED, x, y);
                } else if (level.tile(x, y) == Tile.BRICK) {
                    Hole h = holeGrid[y][x];
                    if (h == null) {
                        h = new Hole(x, y, Hole.Phase.OPEN, rules.holeOpenTicks());
                        holeGrid[y][x] = h;
                        holes.add(h);
                        emit(BoardEvent.Type.HOLE_OPENED, x, y);
                    } else {
                        if (h.phase == Hole.Phase.DIGGING) {
                            runner.digTicks = 0;
                            emit(BoardEvent.Type.HOLE_OPENED, x, y);
                        }
                        h.setPhase(Hole.Phase.OPEN, rules.holeOpenTicks());
                    }
                }
                for (Bomb other : bombs) {
                    if (other.x == x && other.y == y) other.fuse = Math.min(other.fuse, 1);
                }
            }
        }
        // Anyone within reach of the blast is caught in it.
        for (Guard g : guards) {
            if (g.state != Guard.State.DEAD && inBlast(b, g)) killGuard(g);
        }
        if (runner.alive && inBlast(b, runner)) killRunner();
    }

    private static boolean inBlast(Bomb b, Actor a) {
        int radius = b.big ? BIG_BLAST_RADIUS : BLAST_RADIUS;
        return Math.abs(a.tileX() - b.x) <= radius && Math.abs(a.tileY() - b.y) <= radius;
    }

    private void tryDig(int dir) {
        Runner r = runner;
        r.facing = dir;
        int tx = r.tileX(), ty = r.tileY();
        int sx = tx + dir;
        // The cell beside you must be open (air, or a hole you've already dug) with nothing in it...
        // Digging beside an open hole is what makes the classic "double dig" through two layers work.
        if (!(isOpenAir(sx, ty) || isHole(sx, ty)) || hasGold(sx, ty) || guardAt(sx, ty, null) != null) return;
        // ...and the cell below that must be intact brick (or stone, with a pickaxe in hand).
        Tile target = tileAt(sx, ty + 1);
        boolean stone = target == Tile.SOLID && inBounds(sx, ty + 1) && r.item == Item.PICKAXE;
        if (!(target == Tile.BRICK || stone) || holeGrid[ty + 1][sx] != null) return;

        r.px = tx * sub;                 // snap to the tile center, like the original
        r.digTicks = rules.digTicks() - 1;   // this tick counts; the lock ends as the hole opens
        Hole h = new Hole(sx, ty + 1, Hole.Phase.DIGGING, rules.digTicks());
        holeGrid[ty + 1][sx] = h;
        holes.add(h);
        emit(BoardEvent.Type.DIG_STARTED, sx, ty + 1);
        if (stone) {
            h.pickaxe = true;
            r.item = null;
            emit(BoardEvent.Type.PICKAXE_USED, sx, ty + 1);
        }
    }

    // ------------------------------------------------------------------ guards

    private void updateGuard(Guard g) {
        switch (g.state) {
            case DEAD -> {
                if (--g.timer <= 0) respawn(g);
            }
            case TRAPPED -> {
                // Stuck fast in a honeyed hole, he never climbs out: the refill gets him.
                if (--g.timer <= 0) {
                    if (honey[g.holeY][g.holeX]) g.timer = 1;
                    else g.state = Guard.State.CLIMBING;
                }
            }
            case SNARED -> {
                if (--g.timer <= 0) {
                    g.state = Guard.State.ACTIVE;
                    emit(BoardEvent.Type.GUARD_FREED, g.tileX(), g.tileY());
                }
            }
            case FROZEN -> {
                if (--g.timer <= 0) {
                    g.state = Guard.State.ACTIVE;
                    emit(BoardEvent.Type.GUARD_THAWED, g.tileX(), g.tileY());
                }
            }
            case CLIMBING -> {
                if (!guardMovesThisTick(g) || stuckInHoney(g)) return;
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
                if (!guardMovesThisTick(g) || stuckInHoney(g)) return;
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
                if (guardMovesThisTick(g) && !stuckInHoney(g)) {
                    if (isFalling(g)) {
                        fallStep(g);
                        g.plan = null;
                    } else if (!isHole(g.tileX(), g.tileY())) {
                        stepGuard(g);
                    }
                    teleport(g);
                    checkSnare(g);
                    // Guards stop in a hole even if there's more open space below it.
                    if (g.state == Guard.State.ACTIVE && g.offY() == 0 && isHole(g.tileX(), g.tileY())) trap(g);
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

    /** Guards pick up gold they walk over and keep it until they're trapped (see {@link #trap}). */
    private void guardGold(Guard g) {
        if (g.carryingGold) return;
        int tx = g.tileX(), ty = g.tileY();
        if (gold[ty][tx] && Math.abs(g.offX()) <= 1 && Math.abs(g.offY()) <= 1) {
            gold[ty][tx] = false;
            g.carryingGold = true;
            emit(BoardEvent.Type.GUARD_TOOK_GOLD, tx, ty);
        }
    }

    private void killGuard(Guard g) {
        if (g.carryingGold) {
            // Don't let the gold vanish with him: it lands in the nearest open cell at or above him.
            for (int y = g.tileY(); y >= 0; y--) {
                int x = g.tileX();
                if (isOpenAir(x, y) && !gold[y][x]) {
                    gold[y][x] = true;
                    emit(BoardEvent.Type.GUARD_DROPPED_GOLD, x, y);
                    break;
                }
            }
            g.carryingGold = false;
        }
        g.state = Guard.State.DEAD;
        g.timer = rules.guardRespawnTicks();
        emit(BoardEvent.Type.GUARD_KILLED, g.tileX(), g.tileY());
    }

    /** Reappear on the highest row that has a free open cell, at a random column. */
    private void respawn(Guard g) {
        for (int y = 0; y < height; y++) {
            int start = rng.nextInt(width);
            draws++;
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
                        if (h.pickaxe && runner.item == null) runner.item = Item.PICKAXE;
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
                        honey[h.y][h.x] = false;        // buried
                        emit(BoardEvent.Type.HOLE_CLOSED, h.x, h.y);
                        crush(h.x, h.y);
                    }
                }
            }
        }
    }

    private void crush(int x, int y) {
        bombs.removeIf(b -> b.x == x && b.y == y);   // a TNT buried in a refilled hole is a dud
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
            case USE -> { if (a == runner) useItem(); }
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
        if (a instanceof Runner && blockedByFrozen(a, nx, ny)) return false;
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

    /** Nobody walks through a frozen guard. */
    private boolean blockedByFrozen(Actor a, int nx, int ny) {
        for (Guard h : guards) {
            if (h.state != Guard.State.FROZEN) continue;
            int ndx = Math.abs(nx - h.px), ndy = Math.abs(ny - h.py);
            if (ndx < sub && ndy < sub) {
                int odx = Math.abs(a.px - h.px), ody = Math.abs(a.py - h.py);
                if (ndx + ndy < odx + ody) return true;
            }
        }
        return false;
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
            if (g.state == Guard.State.DEAD || g.state == Guard.State.SNARED || g.state == Guard.State.FROZEN) continue;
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
        if (!inBounds(x, y)) return Tile.SOLID;
        if (rock[y][x]) return Tile.SOLID;
        if (gone[y][x]) return Tile.EMPTY;
        return level.tile(x, y);
    }

    /** A cobblestone rock pile dropped during play (it counts as SOLID in {@link #tileAt}). */
    public boolean isRock(int x, int y) {
        return inBounds(x, y) && rock[y][x];
    }

    /** Has a big blast broken the terrain at (x, y) for good? */
    public boolean isGone(int x, int y) {
        return inBounds(x, y) && gone[y][x];
    }

    /** Is there a cobweb waiting at (x, y)? */
    public boolean webAt(int x, int y) {
        return inBounds(x, y) && webs[y][x];
    }

    /** Is there honey at (x, y)? */
    public boolean honeyAt(int x, int y) {
        return inBounds(x, y) && honey[y][x];
    }

    /** The portal pair at (x, y): its digit 1..9, or 0. */
    public int portalAt(int x, int y) {
        return inBounds(x, y) ? level.portal(x, y) : 0;
    }

    /** The item lying at (x, y), or null. */
    public Item itemAt(int x, int y) {
        return inBounds(x, y) ? items[y][x] : null;
    }

    /** The lit TNT at (x, y), or null. */
    public Bomb bombAt(int x, int y) {
        for (Bomb b : bombs) if (b.x == x && b.y == y) return b;
        return null;
    }

    public List<Bomb> bombs() { return Collections.unmodifiableList(bombs); }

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
        if (t == Tile.SOLID || t == Tile.BRICK) return isHole(x, y);
        return true;
    }

    /** Can an actor stand on top of this cell? */
    public boolean isFloor(int x, int y) {
        Tile t = tileAt(x, y);
        if (t == Tile.SOLID || t == Tile.BRICK) return !isHole(x, y);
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

    /** Is this guard in the air right now? */
    public boolean guardFalling(Guard g) {
        return g.state == Guard.State.ACTIVE && isFalling((Actor) g);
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
                else if (g != null) c = switch (g.state) {
                    case TRAPPED -> 'x';
                    case SNARED -> 'z';
                    case FROZEN -> 'f';
                    default -> '0';
                };
                else if (h != null && h.phase != Hole.Phase.DIGGING) c = 'o';
                else if (bombAt(x, y) != null) c = '*';
                else if (gold[y][x]) c = '$';
                else if (items[y][x] != null) c = items[y][x].symbol;
                else if (rock[y][x]) c = 'R';
                else if (webs[y][x]) c = 'w';
                else if (honey[y][x]) c = '~';
                else if (level.portal(x, y) != 0) c = (char) ('0' + level.portal(x, y));
                else if (tileAt(x, y) == Tile.HIDDEN_LADDER) c = laddersRevealed ? 'H' : ' ';
                else c = tileAt(x, y).symbol;
                sb.append(c);
            }
            sb.append('\n');
        }
        return sb.toString();
    }
}
