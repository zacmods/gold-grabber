package com.zacmods.goldgrabber.core;

import java.util.*;
import java.util.stream.*;

/**
 * Wide search for the quickest win: every tile-sized move (and dig, use, short wait) from every
 * board position reached so far, in time order, with copies of the real board instead of replays.
 * When it says EXHAUSTED the beam never overflowed, so (at this grain of timing) there is no win.
 *
 *   Search &lt;level&gt; [key=value ...]
 *     beam=40000   positions kept per half second of play (more = more thorough, more memory)
 *     max=3000     give up after this many ticks
 *     ban=CY       never use these items (their map letters); D = never dig
 *     seed=1       respawn seed
 *     wins=1       how many different wins to list (each ends in a different final position)
 *     secs=60      give up after this long
 *     q=10         timers are compared in steps of this many ticks
 *     from="..."   start after this route
 */
public class Search {
    static final class Step { final Step prev; final String act; Step(Step p, String a) { prev = p; act = a; } }
    record Pos(BoardState b, Step step, long key, long group, int score) {}

    static String ban = "";
    static int q = 10;
    static double secs = 60;

    public static void main(String[] a) {
        int beam = 40000, max = 3000, wins = 1; long seed = 1; String from = "";
        for (int i = 1; i < a.length; i++) {
            String[] kv = a[i].split("=", 2);
            switch (kv[0]) {
                case "beam" -> beam = Integer.parseInt(kv[1]);
                case "max" -> max = Integer.parseInt(kv[1]);
                case "ban" -> ban = kv[1];
                case "seed" -> seed = Long.parseLong(kv[1]);
                case "wins" -> wins = Integer.parseInt(kv[1]);
                case "secs" -> secs = Double.parseDouble(kv[1]);
                case "q" -> q = Integer.parseInt(kv[1]);
                case "from" -> from = kv[1];
                default -> throw new IllegalArgumentException(a[i]);
            }
        }
        BoardState start = new BoardState(BuiltInLevels.load(a[0]), Rules.classic(), seed, new ClassicBrain());
        if (!from.isBlank()) Steps.follow(new Route(start), from);
        System.out.println(search(a[0], start, beam, max, wins, from, true));
    }

    static String search(String name, BoardState start, int beam, int max, int wins, String from, boolean chat) {
        TreeMap<Long, List<Pos>> queue = new TreeMap<>();
        Seen seen = new Seen();
        home = wayHome(start);
        queue.computeIfAbsent(start.tickCount(), k -> new ArrayList<>()).add(pos(start, null));
        boolean cut = false;
        long t0 = System.nanoTime(), expanded = 0;
        int bestGold = start.goldLeft(); Step bestStep = null; BoardState bestBoard = start;
        List<String> out = new ArrayList<>();
        Set<String> sigs = new HashSet<>();
        while (!queue.isEmpty()) {
            long t = queue.firstKey();
            if (t > max || System.nanoTime() - t0 > secs * 1e9) { cut = true; break; }
            List<Pos> batch = new ArrayList<>();
            while (!queue.isEmpty() && queue.firstKey() < t + 5) batch.addAll(queue.pollFirstEntry().getValue());
            if (batch.size() > beam) { cut = true; batch = trim(batch, beam); }
            expanded += batch.size();
            List<Pos> next = batch.parallelStream().flatMap(p -> expand(p).stream()).toList();
            for (Pos p : next) {
                if (p.b.status() == BoardState.Status.WON) {
                    String r = route(p.step);
                    String sig = r.replaceAll("w\\d+", "").replaceAll(" +", " ");
                    if (sigs.add(sig)) out.add("WON in " + p.b.tickCount() + ": " + (from + " " + r).trim());
                    if (out.size() >= wins) return String.join("\n", out) + stats(t0, expanded, cut);
                    continue;
                }
                if (!seen.add(p.key)) continue;
                if (p.b.goldLeft() < bestGold) { bestGold = p.b.goldLeft(); bestStep = p.step; bestBoard = p.b; }
                queue.computeIfAbsent(p.b.tickCount(), k -> new ArrayList<>()).add(p);
            }
        }
        if (!out.isEmpty()) return String.join("\n", out) + stats(t0, expanded, cut);
        return (cut ? "no win found" : "EXHAUSTED: no win") + " in " + name + "; least gold left " + bestGold + " via " + route(bestStep)
                + (chat ? "\n" + bestBoard.toAscii() : "") + stats(t0, expanded, cut);
    }

    static String stats(long t0, long n, boolean cut) {
        return "  [" + n + " positions, " + (System.nanoTime() - t0) / 1_000_000 + " ms" + (cut ? ", beam overflowed" : "") + "]";
    }

    /** Keep the beam varied: a few of every kind of position first, the most gold first. */
    static List<Pos> trim(List<Pos> batch, int beam) {
        Map<Long, List<Pos>> groups = new HashMap<>();
        for (Pos p : batch) groups.computeIfAbsent(p.group, k -> new ArrayList<>()).add(p);
        List<long[]> order = new ArrayList<>();
        List<Pos> all = new ArrayList<>(batch.size());
        List<Integer> rank = new ArrayList<>();
        for (List<Pos> g : groups.values()) {
            for (int i = 0; i < g.size(); i++) { all.add(g.get(i)); rank.add(i / 2 * 2 - g.get(i).score * 3); }
        }
        Integer[] idx = new Integer[all.size()];
        for (int i = 0; i < idx.length; i++) idx[i] = i;
        // Half the beam goes to the most promising positions, half to variety for its own sake.
        Arrays.sort(idx, Comparator.comparingInt(rank::get));
        List<Pos> out = new ArrayList<>(beam);
        for (int i = 0; i < beam / 2; i++) out.add(all.get(idx[i]));
        List<Integer> rest = new ArrayList<>(Arrays.asList(idx).subList(beam / 2, idx.length));
        Collections.shuffle(rest, new Random(all.size()));
        for (int i = 0; i < beam - beam / 2; i++) out.add(all.get(rest.get(i)));
        return out;
    }

    /** Roughly how far each cell is from the way out once the ladders are there (ignoring guards and tools). */
    static int[][] home;

    static int[][] wayHome(BoardState b) {
        Level lv = b.level();
        int w = lv.width(), h = lv.height();
        int[][] d = new int[h][w];
        for (int[] row : d) Arrays.fill(row, 80);
        ArrayDeque<int[]> todo = new ArrayDeque<>();
        for (int x = 0; x < w; x++) if (open(lv, x, 0)) { d[0][x] = 0; todo.add(new int[] {x, 0}); }
        while (!todo.isEmpty()) {
            int[] c = todo.poll();
            int x = c[0], y = c[1];
            // who can step into (x, y)?
            for (int[] f : new int[][] {{x - 1, y}, {x + 1, y}, {x, y - 1}, {x, y + 1}}) {
                if (!open(lv, f[0], f[1]) || d[f[1]][f[0]] < 80) continue;
                if (f[1] == y + 1 && !climbs(lv, f[0], f[1])) continue;                      // up: needs a ladder
                if (f[1] == y && !(climbs(lv, f[0], y) || lv.tile(f[0], y) == Tile.BAR
                        || !open(lv, f[0], y + 1) || climbs(lv, f[0], y + 1))) continue;       // along: needs a footing
                d[f[1]][f[0]] = d[y][x] + 1;
                todo.add(f);
            }
        }
        return d;
    }

    static boolean open(Level lv, int x, int y) {
        return x >= 0 && y >= 0 && x < lv.width() && y < lv.height() && lv.tile(x, y) != Tile.SOLID && lv.tile(x, y) != Tile.BRICK;
    }

    static boolean climbs(Level lv, int x, int y) {
        return y < lv.height() && (lv.tile(x, y) == Tile.LADDER || lv.tile(x, y) == Tile.HIDDEN_LADDER);
    }

    static final Move[] WAYS = {Move.LEFT, Move.RIGHT, Move.UP, Move.DOWN};

    static List<Pos> expand(Pos p) {
        List<Pos> out = new ArrayList<>(9);
        for (Move m : WAYS) {
            if (p.b.runnerFalling()) break;
            BoardState b = p.b.copy();
            int x0 = b.runner().px, y0 = b.runner().py, still = 0, guard = 0;
            boolean moved = false, tele = false;
            int tx = b.runner().tileX(), ty = b.runner().tileY(), fromCol = tx;
            while (b.status() == BoardState.Status.PLAYING) {
                int px = b.runner().px, py = b.runner().py;
                int colBefore = b.runner().tileX();
                for (BoardEvent e : b.tick(m)) if (e.type() == BoardEvent.Type.RUNNER_TELEPORTED) { tele = true; fromCol = m == Move.LEFT && x0 / 5 == colBefore ? colBefore - (Math.floorMod(px, 5) == 0 ? 1 : 0) : colBefore; }
                Runner r = b.runner();
                if (r.px != px || r.py != py) { moved = true; still = 0; } else if (++still > 3) break;
                if (++guard > 400) break;
                if (tele) break;
                if (r.offX() == 0 && r.offY() == 0 && !b.runnerFalling() && (r.tileX() != tx || r.tileY() != ty)) break;
            }
            if (b.status() == BoardState.Status.LOST || !moved) continue;
            if (b.status() == BoardState.Status.PLAYING && b.runnerFalling() && !tele) continue;
            Runner r = b.runner();
            String act = tele ? "e" + (fromCol) : m == Move.LEFT || m == Move.RIGHT ? "g" + r.tileX() : "c" + r.tileY();
            if (!tele) act += "<>^v".charAt(m.ordinal() - 1);
            if (m == Move.DOWN && p.b.isBar(tx, ty)) act = "k";
            out.add(pos(b, new Step(p.step, act)));
        }
        if (p.b.runnerFalling()) {
            BoardState b = p.b.copy();
            int n = 0;
            while (b.status() == BoardState.Status.PLAYING && (b.runnerFalling() || b.runner().offY() != 0) && n++ < 400) b.tick(Move.NONE);
            if (b.status() == BoardState.Status.PLAYING) out.add(pos(b, new Step(p.step, "l")));
            return out;
        }
        for (int d = -1; d <= 1; d += 2) {
            if (ban.indexOf('D') < 0) {
                BoardState b = p.b.copy();
                boolean ok = b.tick(d < 0 ? Move.DIG_LEFT : Move.DIG_RIGHT).stream().anyMatch(e -> e.type() == BoardEvent.Type.DIG_STARTED);
                if (ok && !(ban.indexOf('P') >= 0 && b.runner().item() != p.b.runner().item())) {
                    while (b.status() == BoardState.Status.PLAYING && b.runner().isDigging()) b.tick(Move.NONE);
                    if (b.status() == BoardState.Status.PLAYING) out.add(pos(b, new Step(p.step, "d" + d)));
                }
            }
            Item it = p.b.runner().item();
            if (it != null && it != Item.PICKAXE && ban.indexOf(it.symbol) < 0) {
                BoardState b = p.b.copy();
                if (b.runner().facing() != d) b.tick(d < 0 ? Move.LEFT : Move.RIGHT);
                if (b.status() == BoardState.Status.PLAYING && b.runner().item() != null) {
                    b.tick(Move.USE);
                    if (b.status() == BoardState.Status.PLAYING && b.runner().item() == null) out.add(pos(b, new Step(p.step, "u" + d)));
                }
            }
        }
        BoardState b = p.b.copy();
        for (int i = 0; i < 5 && b.status() == BoardState.Status.PLAYING; i++) b.tick(Move.NONE);
        if (b.status() == BoardState.Status.PLAYING) out.add(pos(b, new Step(p.step, "w5")));
        return out;
    }

    static long mix(long h, long v) {
        h ^= v + 0x9E3779B97F4A7C15L + (h << 6) + (h >>> 2);
        h *= 0xBF58476D1CE4E5B9L;
        return h ^ (h >>> 29);
    }

    static Pos pos(BoardState b, Step step) {
        Runner r = b.runner();
        long world = 17;
        for (int y = 0; y < b.height(); y++) for (int x = 0; x < b.width(); x++) {
            int c = (b.hasGold(x, y) ? 1 : 0) | (b.itemAt(x, y) != null ? 2 : 0) | (b.isRock(x, y) ? 4 : 0)
                    | (b.webAt(x, y) ? 8 : 0) | (b.honeyAt(x, y) ? 16 : 0) | (b.isGone(x, y) ? 32 : 0);
            if (c != 0) world = mix(world, (long) (y * 64 + x) * 64 + c);
        }
        long group = mix(mix(world, r.tileY() * 64L + r.tileX()), r.item == null ? 0 : 1 + r.item.ordinal());
        long key = mix(mix(group, r.px * 4096L + r.py), r.facing + 2 + (r.portalLockX >= 0 ? 8 : 0));
        for (Hole h : b.holes()) key = mix(key, ((h.x * 64L + h.y) * 4 + h.phase.ordinal()) * 64 + h.ticks / q);
        for (Bomb m : b.bombs()) key = mix(key, (m.x * 64L + m.y) * 64 + m.fuse / 5);
        int carried = 0, helped = 0;
        for (Guard g : b.guards()) {
            boolean timed = g.state != Guard.State.ACTIVE;
            key = mix(key, ((g.px * 4096L + g.py) * 8 + g.state.ordinal()) * 128 + (timed ? g.timer / q * 2 : 0) + (g.carryingGold ? 1 : 0));
            group = mix(group, (g.tileX() / 4 * 64L + g.tileY()) * 8 + g.state.ordinal());
            if (g.carryingGold) carried++;
            if (g.state != Guard.State.ACTIVE || g.tileY() == 0) helped++;
        }
        int score = -2 * b.goldLeft() - carried + (b.goldLeft() == 0 ? 8 - home[r.tileY()][r.tileX()] / 10 : 0);
        return new Pos(b, step, key, group, score);
    }

    /** The steps taken, run together the way Route counts them. */
    static String route(Step s) {
        ArrayDeque<String> st = new ArrayDeque<>();
        for (; s != null; s = s.prev) st.push(s.act);
        List<String> out = new ArrayList<>();
        char way = 0;      // the way the last step was heading
        for (String a : st) {
            char w = 0;
            if ("<>^v".indexOf(a.charAt(a.length() - 1)) >= 0) {
                w = a.charAt(a.length() - 1);
                a = a.substring(0, a.length() - 1);
            }
            String last = out.isEmpty() ? "" : out.get(out.size() - 1);
            if (a.charAt(0) == 'w' && last.startsWith("w")) {
                out.set(out.size() - 1, "w" + (Integer.parseInt(last.substring(1)) + Integer.parseInt(a.substring(1))));
            } else if (w != 0 && w == way && last.charAt(0) == a.charAt(0)) {
                out.set(out.size() - 1, a);
            } else {
                out.add(a);
            }
            way = w;
        }
        return String.join(" ", out);
    }

    /** A set of longs. */
    static final class Seen {
        long[] t = new long[1 << 20]; int n;
        boolean add(long k) {
            if (k == 0) k = 1;
            if (n * 2 > t.length) {
                long[] o = t; t = new long[o.length * 2];
                for (long v : o) if (v != 0) put(v);
            }
            if (!put(k)) return false;
            n++;
            return true;
        }
        boolean put(long k) {
            int i = (int) (mix(k, 7) & (t.length - 1));
            while (t[i] != 0) { if (t[i] == k) return false; i = (i + 1) & (t.length - 1); }
            t[i] = k;
            return true;
        }
    }
}
