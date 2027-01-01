package com.zacmods.goldgrabber.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/**
 * World 4, the Ancient City: big TNT and the splash potion of slowness. Every level won against the
 * real guards, and the tempting wrong move shown to fail where there is one.
 */
class World4SolutionsTest {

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

    // ------------------------------------------------------------------ 4-01 Freeze, Then Blast

    @Test
    void freezeThenBlast() {
        wins("w4-01-freeze-then-blast", "g2 g8 u1 c4 g12 u-1 w5 g17 g12 l g22 c0");
    }

    @Test
    void freezeThenBlastWithoutThePotionHeFollowsYou() {
        fails("unfrozen, the guard follows you down and into the vault", "w4-01-freeze-then-blast",
                "g2 g8 c4 g12 u-1 w5 g17 g12 l g22 c0");
    }

    @Test
    void freezeThenBlastStandingByTheBigTntIsFatal() {
        fails("the crater takes you with it", "w4-01-freeze-then-blast", "g2 g8 u1 c4 g12 u-1 w60");
    }

    @Test
    void twoVaults() {
        wins("w4-02-two-vaults", "g9 g11 g2 g5 u1 g1 b g6 l g4 l c5 g2 g4 c3 g8 l g11 g13 c0");
    }

    @Test
    void twoVaultsTheRightVaultFirstStrandsYou() {
        fails("the right vault has no way back up", "w4-02-two-vaults", "g9 g11 g2 g5 u1 g1 b g6 l g8 l g11 g4");
    }

    @Test
    void twoVaultsACraterOverOneVaultMissesTheOther() {
        fails("a crater over the right vault leaves the left sealed", "w4-02-two-vaults", "g9 g11 g2 g8 u1 g4 b g9 l g11 g5");
    }

    @Test
    void frozenBridge() {
        wins("w4-03-frozen-bridge", "g10 F0:7:5 u-1 g12 F1:15:5 u1 g5 g2 g19 g23 g25 c0");
    }

    @Test
    void frozenBridgeWithoutFreezingTheShaftsAreTooDeep() {
        fails("a shaft with nobody frozen in it should swallow you", "w4-03-frozen-bridge", "w200 g5 g2");
    }

    @Test
    void coldStorage() {
        wins("w4-04-cold-storage", "d-1 g20 g2 c8 w20 c1 g19 d1 w60 g20 g22 g23 c3 c5 g24 g23 u1 g23 g22 g20 g19 g20"
                + " g19 g18 g16 d-1 w60 g13 c5 c6 c5 c6 c5 c6 c5 u-1 g1 g2 c0");
    }

    @Test
    void shockwave() {
        wins("w4-05-shockwave", "g11 g10 g11 d1 d-1 w20 u-1 g3 g9 g18 g22 g23 d1 w20 g24 g25 g26 c5 c2 g23 g22 g23"
                + " g24 g23 g22 g23 g22 g23 g22 g19 g18 g16 g13 g11 g10 g9 g7 u-1 g4 g3 d1 d-1 w20 g1 c0");
    }

    @Test
    void theAncientCity() {
        wins("w4-06-the-ancient-city",
                "g8 g11 u1 g4 g7 b"             // big TNT at column 12: the crater's edge is over the shaft
                + " g10 l g11 g12 F0:14:10 u1"  // he follows you down, into the shaft: freeze him
                + " g4 g18 g21 g22 g23 c10 c11 c10 c11 c12 c13 c14 g22 g21 g25 d-1 g26 g25 g26 w20"
                + " g2 g12 d1 w20 g26 c0");
    }

    @Test
    void theAncientCityACraterInTheWrongPlaceLeavesNoBridge() {
        fails("blasting further left, he lands in the hall instead of the shaft", "w4-06-the-ancient-city",
                "g8 u1 g3 b g6 l g11 g12 w100 g18");
    }
}
