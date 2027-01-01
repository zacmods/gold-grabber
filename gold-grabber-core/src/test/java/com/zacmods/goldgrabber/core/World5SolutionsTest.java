package com.zacmods.goldgrabber.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/**
 * World 5, the Hive: honey. Every level won against the
 * real guards, and the tempting wrong move shown to fail where there is one.
 */
class World5SolutionsTest {

    private static Route play(String name) {
        return new Route(new BoardState(BuiltInLevels.load(name), Rules.classic(), 1L, new ClassicBrain()));
    }

    /**
     * Follow a route in short steps: gN go to column N, eN walk toward column N until a portal takes
     * you, cN climb to row N, dN dig, uN use the item, wN wait, tN wait until guard N is trapped,
     * k drop, l land, b wait for the blast, F&lt;guard&gt;:&lt;x&gt;:&lt;y&gt; wait until that guard is in that cell.
     */
    private static Route follow(Route r, String steps) {
        for (String st : steps.trim().split("\\s+")) {
            String arg = st.substring(1);
            switch (st.charAt(0)) {
                case 'g' -> r.go(Integer.parseInt(arg));
                case 'e' -> r.enter(Integer.parseInt(arg));
                case 'c' -> r.climb(Integer.parseInt(arg));
                case 'd' -> r.dig(Integer.parseInt(arg));
                case 'u' -> r.use(Integer.parseInt(arg));
                case 'w' -> r.waitTicks(Integer.parseInt(arg));
                case 't' -> r.waitUntil("guard " + arg + " trapped", Route.guardTrapped(Integer.parseInt(arg)));
                case 'k' -> r.drop();
                case 'l' -> r.land();
                case 'b' -> r.waitUntil("the blast", s -> s.bombs().isEmpty());
                case 'n' -> {
                    // n<guard>:<tiles>  wait until that guard is that close on your row
                    String[] q = arg.split(":");
                    r.waitUntil("guard close", Route.guardWithin(Integer.parseInt(q[0]), Integer.parseInt(q[1])));
                }
                case 'F' -> {
                    // F<guard>:<x>:<y>  wait until that guard is in that cell
                    String[] q = arg.split(":");
                    int id = Integer.parseInt(q[0]), gx = Integer.parseInt(q[1]), gy = Integer.parseInt(q[2]);
                    r.waitUntil("guard " + id + " at " + gx + "," + gy,
                            s -> s.guards().get(id).tileX() == gx && s.guards().get(id).tileY() == gy);
                }
                default -> throw new IllegalArgumentException(st);
            }
        }
        return r;
    }

    private static void wins(String level, String steps) {
        follow(play(level), steps).won();
    }

    private static void fails(String why, String level, String steps) {
        try {
            follow(play(level), steps);
        } catch (Route.Failed expected) {
            return;
        }
        fail(why);
    }

    // ------------------------------------------------------------------ 5-01 Honey

    @Test
    void honey() {
        wins("w5-01-honey", "g3 g5 u1 n0:3 d1 t0 g8 g10 n1:3 d1 t1 g13 g12 u-1 g32 g1 c0");
    }

    @Test
    void honeyAPlainHoleDoesntHoldTheFirstGuard() {
        fails("without the honey under him, the first guard climbs out and corners you",
                "w5-01-honey", "g3 g4 u-1 g5 n0:3 d1 t0 g8 g10 n1:3 d1 t1 g13 g12 u-1 g32 g1 c0");
    }

    @Test
    void honeyTheSecondGuardNeedsTheSecondJar() {
        fails("a plain pickaxe hole lets the second guard out", "w5-01-honey",
                "g3 g5 u1 n0:3 d1 t0 g8 g10 n1:3 d1 t1 g32 g1 c0");
    }

    @Test
    void beeLine() {
        wins("w5-02-bee-line", "g15 u-1 d-1 g16 d-1 g20 w100 w100 g22 g12 c6 g22 g1 g12 c2 g1 c0");
    }

    @Test
    void beeLineTwoPlainHolesDontDoIt() {
        fails("the first guard climbs out", "w5-02-bee-line", "g15 d-1 g16 d-1 g20 w100 w100 g22 g12 c6 g22 g1 g12 c2 g1 c0");
    }

    @Test
    void slowLane() {
        wins("w5-03-slow-lane", "g11 g10 g11 g12 d1 g9 g10 d1 t1 g22 g19 c6 g22 g1 g4 c2 g1 c0");
    }

    @Test
    void theHive() {
        wins("w5-04-the-hive", "g19 g16 d1 g13 g9 g7 g26 g23 c6 g26 g25 g17 g16 g15 g16 d-1 g17 g22 g23 c5 c4 c3 c2 g22 g21 g20 g19 g18 g17 g16 g15 g14 g13 g12 g11 u-1 d-1 t0 g4 c6 g1 g13 c10 g1 g13 c6 g9 d1 g4 c2 g23 c6 g13 c10 g26 g13 c6 g4 c2 g1 c0");
    }

    @Test
    void theHiveWithoutPouringTheHoneyFails() {
        fails("the guard climbs back out", "w5-04-the-hive", "g19 g16 d1 g13 g9 g7 g26 g23 c6 g26 g25 g17 g16 g15 g16 d-1 g17 g22 g23 c5 c4 c3 c2 g22 g21 g20 g19 g18 g17 g16 g15 g14 g13 g12 g11 d-1 t0 g4 c6 g1 g13 c10 g1 g13 c6 g9 d1 g4 c2 g23 c6 g13 c10 g26 g13 c6 g4 c2 g1 c0");
    }
}
