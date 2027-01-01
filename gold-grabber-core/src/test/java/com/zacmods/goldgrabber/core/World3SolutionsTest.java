package com.zacmods.goldgrabber.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/**
 * World 3, the Stronghold: portals and cobwebs. Every level won against the real guards, and the
 * tempting wrong move shown to fail where there is one.
 */
class World3SolutionsTest {

    private static Route play(String name) {
        return new Route(new BoardState(BuiltInLevels.load(name), Rules.classic(), 1L, new ClassicBrain()));
    }

    /**
     * Follow a route in short steps: gN go to column N, eN walk toward column N until a portal takes
     * you, cN climb to row N, dN dig, uN use the item, wN wait, tN wait until guard N is trapped,
     * k drop, l land.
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
                case 'n' -> {
                    String[] q = arg.split(":");
                    r.waitUntil("guard close", Route.guardWithin(Integer.parseInt(q[0]), Integer.parseInt(q[1])));
                }
                case 'k' -> r.drop();
                case 'l' -> r.land();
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

    // ------------------------------------------------------------------ 3-01 Portals

    @Test
    void portals() {
        wins("w3-01-portals", "g4 e6 g10 e15 l g17 g13 c4 g7 k g0 c0");
    }

    @Test
    void portalsTheGuardsPortalIsNotForYou() {
        fails("walking into the floor portal should land you in the pen, or in the guard's hands",
                "w3-01-portals", "g4 e6 g10 e15 l g17 g9 w100 g0");
    }

    @Test
    void cobweb() {
        wins("w3-02-cobweb", "g3 u1 w120 g22 g24 c0");
    }

    @Test
    void webWeaver() {
        wins("w3-03-web-weaver", "g2 g5 n0:2 u1 w10 g21 g23 l g24 g23 n2:2 u-1 w10 g21 n1:3 d-1 t1 g3 g0 c0");
    }

    @Test
    void webWeaverEveryGuardNeedsHisTool() {
        fails("walking up to the guard on the top floor without webbing him", "w3-03-web-weaver", "g2 g21");
        fails("webbing one of the pair and walking on into the other", "w3-03-web-weaver",
                "g2 g5 n0:2 u1 w10 g21 g23 l g24 g23 n2:2 u-1 w10 g3 g0 c0");
    }

    @Test
    void revolvingDoor() {
        wins("w3-04-revolving-door", "e11 g10 w20 g12 d1 w20 e22 g4 d1 e1 g19 e22 e11 g10 d-1 g18 e22 g6 c0");
    }

    @Test
    void ambush() {
        wins("w3-05-ambush", "g3 u1 g1 g3 w100 g4 u1 g2 w40 g6 g22 g24 c0");
    }

    @Test
    void ambushThrowingFromBesideHimLeavesOneStanding() {
        fails("from outside the snared guard the blast misses the third", "w3-05-ambush",
                "g3 u1 g1 g3 w100 u1 g1 w40 g6 g22");
    }

    @Test
    void crossedWires() {
        wins("w3-06-crossed-wires", "g3 g1 e7 g20 e24 g3 e12 g13 d1 g10 g13 u1 g12 w40 g14 l g11 g20 g25 c0");
    }

    @Test
    void crossedWiresRushingInLeavesYouHoldingTheWrongTool() {
        fails("arriving empty-handed grabs the TNT; by the time you're back with the pickaxe it's gone",
                "w3-06-crossed-wires", "g3 e7 g12 u1 g10 w40 e9 g1 e7 g13 d1 g14 l g20");
    }

    @Test
    void guardDuty() {
        wins("w3-07-guard-duty", "g9 g17 e26 g7 u1 g6 w20 g7 g9 g7 g6 g5 g4 g2 e1 g25 g22 g20 g19 g17 g16 g13"
                + " c9 c7 c9 c6 e26 g7 d1 g6 d1 w60 g7 g4 w20 e1 g13 c0");
    }

    @Test
    void theStronghold() {
        wins("w3-08-the-stronghold",
                "g3 g5 g6 u1 w100 g18 e26 l"        // snare the top guard, walk through him, portal 1
                + " g11 e12 g18 g24 u1"             // carry the cobblestone east and seal the trap portal
                + " g18 e15 g5 e3"                  // the TNT, back west, down portal 2
                + " g25 e26 g4 e3 g25 d1 g24 g22 g21 u-1 g22 w60 g24 g22 w60 w60"   // the pack
                + " g8 g16 g1 c0");
    }

    @Test
    void theStrongholdWithoutTheTntThePackGetsYou() {
        fails("going down without the TNT leaves nothing for the pack", "w3-08-the-stronghold",
                "g3 g5 g6 u1 w100 g18 e26 l g11 g5 e3 g25 d1 g24 w100 g8");
    }
}
