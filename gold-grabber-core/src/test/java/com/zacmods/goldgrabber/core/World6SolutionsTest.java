package com.zacmods.goldgrabber.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/**
 * World 6, the Trial Chambers: nothing new, but every board needs its tools (and its guards) used
 * together. Every level won against the real guards, and the tempting wrong move shown to fail.
 */
class World6SolutionsTest {

    private static Route play(String name) {
        return new Route(new BoardState(BuiltInLevels.load(name), Rules.classic(), 1L, new ClassicBrain()));
    }

    /**
     * Follow a route in short steps: gN go to column N, eN walk toward column N until a portal takes
     * you, cN climb to row N, dN dig, uN use the item, wN wait, tN wait until guard N is trapped,
     * k drop, l land, b wait for the blast, F&lt;guard&gt;:&lt;x&gt;:&lt;y&gt; wait until that guard is in that cell,
     * n&lt;guard&gt;:&lt;tiles&gt; wait until that guard is that close on your row.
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
                case 'F' -> {
                    String[] q = arg.split(":");
                    int id = Integer.parseInt(q[0]), gx = Integer.parseInt(q[1]), gy = Integer.parseInt(q[2]);
                    r.waitUntil("guard " + id + " at " + gx + "," + gy,
                            s -> s.guards().get(id).tileX() == gx && s.guards().get(id).tileY() == gy);
                }
                case 'n' -> {
                    String[] q = arg.split(":");
                    r.waitUntil("guard " + q[0] + " close", Route.guardWithin(Integer.parseInt(q[0]), Integer.parseInt(q[1])));
                }
                default -> throw new IllegalArgumentException(st);
            }
        }
        return r;
    }

    private static void wins(String level, String steps) {
        follow(play(level), steps).won();
    }

    /** Following these steps gets you caught or stuck, or leaves the board unfinished. */
    private static void fails(String why, String level, String steps) {
        try {
            follow(play(level), steps).won();
        } catch (Route.Failed expected) {
            return;
        }
        fail(why);
    }

    @Test
    void headCount() {
        wins("w6-01-head-count", "w100 g10 g9 u-1 g1 g3 g16 u1 g14 g16 u1 g24 c0");
    }

    @Test
    void headCountBothMiddleRocksOnTheRightLeavesTheLeftGapOpen() {
        fails("the left gap is one short, and you fall in", "w6-01-head-count", "w100 g14 g16 u1 g10 g16 u1 g22 g1");
    }

    @Test
    void pileUp() {
        wins("w6-02-pile-up", "g6 n0:4 u1 g2 w200 n0:3 u1 g1 b g28 g1 c0");
    }

    @Test
    void pileUpWithThePotionWastedTheTntOnlyGetsOne() {
        fails("they walk too far apart for one TNT", "w6-02-pile-up", "g6 u-1 g2 n0:3 u1 g1 b g28 g1 c0");
    }

    @Test
    void afterYou() {
        wins("w6-03-after-you", "g11 g14 g16 F1:17:7 e17 g9 u-1 g2 g20 u1 g26 c0");
    }

    @Test
    void afterYouTheOtherPortalPutsYouInTheGap() {
        fails("you're the one who fills the gap", "w6-03-after-you", "g11 e8 l g13");
    }

    @Test
    void afterYouTheFirstRockOnTheRightStrandsTheLeftGold() {
        fails("the left gap has nothing to fill it", "w6-03-after-you", "g11 g14 g16 F1:17:7 e17 g20 u1 g24 g2");
    }

    @Test
    void specialDelivery() {
        wins("w6-04-special-delivery",
                "g8 g12 F0:21:3 d1 t0 g14"                  // the pickaxe, dug early: it fills in on him
                        + " g5 g12 F0:17:6 u1 g7 b g15"     // the TNT
                        + " g17 F0:21:6 u1 g16 F0:18:6 g24 c0");
    }

    @Test
    void specialDeliveryTheCobwebFirstLeavesGoldOnTheLedge() {
        fails("one gold is still up there, and nothing's left to send him back with", "w6-04-special-delivery",
                "g16 g18 F0:21:5 u1 g16 F0:19:6 g20"            // the cobweb
                        + " g8 g12 w20 d1 t0 w150"              // killed, but he had no gold left to drop
                        + " g5 g12 F0:17:6 u1 g7 b g15 g24 c0");
    }

    @Test
    void specialDeliveryALateHoleLetsHimOut() {
        fails("dug late, he climbs out and comes after you", "w6-04-special-delivery", "g8 g12 F0:17:6 d1 t0 g14 g5 w100 g24");
    }

    @Test
    void catchHim() {
        wins("w6-05-catch", "g5 g4 F0:3:7 u-1 g10 b g11 F0:12:5 u1 g25 g3 c8 g1 g9 g3 c4 g1 c0");
    }

    @Test
    void catchWithoutThePotionThereIsNoWayBack() {
        fails("you can cross as he falls past, but not come back", "w6-05-catch", "g5 g4 F0:3:7 u-1 g9 b g11 F0:12:5 g25 g3");
    }

    @Test
    void secondLife() {
        wins("w6-06-second-life", "g9 g11 d-1 g14 g12 u-1 g16 b w60 g18 g23 g1 g25 c0");
    }

    @Test
    void secondLifeOneDeathIsntEnough() {
        fails("the first one's stuck at the top, and the gap's still open", "w6-06-second-life", "g14 n1:4 u-1 g16 b g23");
    }

    @Test
    void bombingRun() {
        wins("w6-07-bombing-run", "g1 g11 w60 w40 g13 k g7 u-1 g3 c2 g8 k g3 c3 w5 c2 g17 k g22 c2 g23 g22 u-1 g20 w10 k g22 c2 g24 c0");
    }

    @Test
    void musicalChairs() {
        wins("w6-08-musical-chairs", "g14 g8 d1 g7 d-1 F1:9:4 g4 u1 g2 c8 g1 g16 w80 g24 c0");
    }

    @Test
    void musicalChairsTwoDeathsLeaveTheGapHalfFull() {
        fails("the gap's two deep", "w6-08-musical-chairs", "g14 g8 d1 g7 d-1 F1:9:4 g6 g4 g2 c8 g1 g16 w80 g24 c0");
    }

    @Test
    void expressDelivery() {
        wins("w6-09-express-delivery",
                "g17 d1 g16 t0 g19"                        // he brings the right one
                        + " g9 g8 u-1 g12 b"               // a nearer way down, through both floors
                        + " g9 g15 g10 g11 u-1 w120 g12 g10 g26 c0");
    }

    @Test
    void expressDeliveryOnTheLeftFirstStrandsTheOtherGold() {
        fails("he never goes right again", "w6-09-express-delivery",
                "g9 g8 u-1 g12 b g9 g15 g10 g11 u-1 F0:10:9 g12 g10 g26 c0");
    }

    @Test
    void theTrialChambers() {
        wins("w6-10-the-trial-chambers",
                "g3 g6 n0:4 u1 g1 g3 w120 n0:3 u1 g1 b"    // freeze, bunch, bomb
                        + " g21 w40 g12 u-1 g1"            // a guard and a rock
                        + " g3 g8 u1 d1 g6 u1 F4:7:10"     // honey for one, the cobweb for the other
                        + " g20 c14 g24 g12 g20 c10 g26 c0");
    }

    @Test
    void theTrialChambersWithoutTheRockYouNeverCrossTheGap() {
        fails("a guard only fills half of it", "w6-10-the-trial-chambers", "g3 g6 n0:4 u1 g1 g3 w120 n0:3 u1 g1 b g21 w40 g1");
    }
}
