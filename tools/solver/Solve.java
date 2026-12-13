import com.zacmods.goldgrabber.core.*;
import java.util.*;

/**
 * Beam search for a winning route on a level, over Route-sized steps, replaying each candidate
 * against the real guards. Prints the best step list (in Try's notation) it finds.
 */
public class Solve {
    record Cand(List<String> steps, int gold, int ticks, boolean won, String key) {}
    static int bonus(BoardState b) {
        int n = 0;
        for (Guard g : b.guards()) {
            if (g.isCarryingGold() && g.state() == Guard.State.TRAPPED) n++;
            if (System.getenv("HONEYBONUS") != null) {
                if (g.state() == Guard.State.TRAPPED && b.honeyAt(g.tileX(), g.tileY())) n += 2;
                else if (g.state() == Guard.State.DEAD || (g.tileY() == 0 && g.state() == Guard.State.ACTIVE)) n += 2;
            }
        }
        return n;
    }

    static String level;
    static List<String> actions = new ArrayList<>();

    public static void main(String[] a) {
        level = a[0];
        int beam = Integer.parseInt(a[1]), depth = Integer.parseInt(a[2]);
        Level lv = BuiltInLevels.load(level);
        BoardState probe = new BoardState(lv, Rules.classic(), 1L, GuardBrain.IDLE);
        Set<Integer> cols = new TreeSet<>(), rows = new TreeSet<>();
        for (int y = 0; y < lv.height(); y++) for (int x = 0; x < lv.width(); x++) {
            if (lv.gold(x, y) || lv.item(x, y) != null) { cols.add(x); }
            Tile t = lv.tile(x, y);
            if (t == Tile.LADDER || t == Tile.HIDDEN_LADDER) { cols.add(x); rows.add(y); }
            if (lv.portal(x, y) != 0) { actions.add("e" + x); cols.add(x - 1); cols.add(x + 1); }
        }
        int stepCols = System.getenv("ALLCOLS") != null ? 1 : 3;
        for (int x = 1; x < lv.width() - 1; x += stepCols) cols.add(x);
        if (System.getenv("ALLCOLS") != null) for (int i = 0; i < lv.guardStarts().size(); i++) actions.add("t" + i);
        for (int y = 0; y < lv.height(); y++) rows.add(y);
        for (int x : cols) actions.add("g" + x);
        for (int y : rows) actions.add("c" + y);
        actions.addAll(List.of("d1", "d-1", "w20", "w60", "k", "u1", "u-1"));
        if (a.length > 3 && a[3].equals("nouse")) actions.removeAll(List.of("u1", "u-1"));
        else if (a.length > 3) actions.addAll(Arrays.asList(a[3].split(" ")));
        List<Cand> frontier = List.of(new Cand(List.of(), 0, 0, false, ""));
        String pre = System.getenv("PREFIX");
        if (pre != null && !pre.isBlank()) frontier = List.of(run(Arrays.asList(pre.trim().split(" "))));
        Cand best = frontier.get(0);
        for (int d = 0; d < depth; d++) {
            List<List<String>> tries = new ArrayList<>();
            Map<List<String>, Integer> parentTicks = new HashMap<>();
            for (Cand c : frontier) {
                for (String act : actions) {
                    List<String> steps = new ArrayList<>(c.steps());
                    steps.add(act);
                    tries.add(steps);
                    parentTicks.put(steps, c.ticks());
                }
            }
            List<Cand> results = tries.parallelStream().map(Solve::run)
                    .filter(r -> r != null && r.ticks() > parentTicks.get(r.steps())).toList();
            for (Cand r : results) {
                if (r.won()) {
                    System.out.println("WON in " + r.ticks() + " ticks: " + String.join(" ", r.steps()));
                    return;
                }
            }
            Map<String, Cand> next = new HashMap<>();
            for (Cand r : results) {
                Cand old = next.get(r.key());
                if (old == null || old.ticks() > r.ticks()) next.put(r.key(), r);
            }
            List<Cand> all = new ArrayList<>(next.values());
            all.sort(Comparator.comparingInt((Cand c) -> -c.gold()).thenComparingInt(Cand::ticks));
            // at most a few per runner spot, so the beam doesn't fill with near-copies
            Map<String, Integer> per = new HashMap<>();
            List<Cand> kept = new ArrayList<>();
            for (Cand c : all) {
                String spot = c.key().substring(0, c.key().indexOf('['));
                if (per.merge(spot, 1, Integer::sum) <= 3) kept.add(c);
                if (kept.size() >= beam) break;
            }
            frontier = kept;
            if (frontier.isEmpty()) break;
            if (frontier.get(0).gold() > best.gold()) best = frontier.get(0);
            System.out.println("depth " + (d + 1) + " frontier " + frontier.size() + " best gold " + frontier.get(0).gold()
                    + " : " + String.join(" ", frontier.get(0).steps()));
        }
        System.out.println("no win; best: " + String.join(" ", best.steps()));
    }

    static Cand run(List<String> steps) {
        BoardState b = new BoardState(BuiltInLevels.load(level), Rules.classic(), 1L, new ClassicBrain());
        int start = b.goldLeft();
        Route r = new Route(b);
        try {
            for (String st : steps) {
                if (st.equals("k") && !(b.isBar(b.runner().tileX(), b.runner().tileY()) && b.runner().offY() == 0)) return null;
                apply(r, st);
            }
        } catch (Route.Failed f) {
            return null;
        }
        if (b.status() == BoardState.Status.LOST || !b.runner().isAlive()) return null;
        boolean won = b.status() == BoardState.Status.WON;
        String key = b.runner().tileX() + "," + b.runner().tileY() + "," + b.goldLeft() + "," + b.runner().item()
                + "," + b.guards().stream().map(g -> g.tileX() / 3 + ":" + g.tileY() + g.state().name().charAt(0)).toList();
        int carried = 0;
        for (Guard g : b.guards()) if (g.isCarryingGold()) carried++;
        // gold scaled by 2; a trapped carrier is half a gold (his gold is about to drop)
        int score = 2 * (start - b.goldLeft() - carried) + bonus(b);
        if (b.goldLeft() == 0) score += 2 * (b.height() - b.runner().tileY());   // all gold: head for the top
        StringBuilder hk = new StringBuilder();
        for (int y = 0; y < b.height(); y++) for (int x = 0; x < b.width(); x++) if (b.honeyAt(x, y)) hk.append(x).append('.').append(y).append(';');
        return new Cand(steps, score, r.ticks(), won, key + "c" + carried + "h" + hk);
    }

    static void apply(Route r, String st) {
        char c = st.charAt(0); String arg = st.substring(1);
        switch (c) {
            case 'g' -> r.go(Integer.parseInt(arg));
            case 'c' -> r.climb(Integer.parseInt(arg));
            case 'l' -> r.land();
            case 'd' -> r.dig(Integer.parseInt(arg));
            case 'u' -> r.use(Integer.parseInt(arg));
            case 'w' -> r.waitTicks(Integer.parseInt(arg));
            case 'k' -> r.drop();
            case 't' -> r.waitUntil("trapped", Route.guardTrapped(Integer.parseInt(arg)));
            case 'e' -> r.enter(Integer.parseInt(arg));
            case 'b' -> r.waitUntil("blast", s -> s.bombs().isEmpty());
            case 'F' -> { String[] q = arg.split(":"); int id = Integer.parseInt(q[0]), gx = Integer.parseInt(q[1]), gy = Integer.parseInt(q[2]);
                r.waitUntil("guard at", s -> s.guards().get(id).tileX() == gx && s.guards().get(id).tileY() == gy); }
            default -> throw new IllegalArgumentException(st);
        }
    }
}
