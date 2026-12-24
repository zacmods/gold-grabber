package com.zacmods.goldgrabber.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The world themes, hollow stone and the backdrops. */
class LookTest {
    private static BoardState board(String... rows) {
        return new BoardState(Level.parse("look", String.join("\n", rows)), Rules.classic(), 1L, GuardBrain.IDLE);
    }

    @Test
    void eachBuiltInWorldHasItsOwnTheme() {
        assertEquals(Theme.TOPSOIL, Theme.forLevel("w1-01-run-and-climb"));
        assertEquals(Theme.STRONGHOLD, Theme.forLevel("w3-05-web-weaver"));
        assertEquals(Theme.WOODLAND_MANSION, Theme.forLevel("w7-06-the-woodland-mansion"));
        assertEquals(Theme.TOPSOIL, Theme.forLevel("smoke"));
        assertEquals(Theme.TOPSOIL, Theme.forLevel("w99-01-future"));
        assertEquals(Theme.TOPSOIL, Theme.forLevel("wobble"));
        for (BuiltInLevels.World w : BuiltInLevels.worlds()) {
            assertTrue(w.number() <= Theme.values().length, "World " + w.number() + " needs a theme");
        }
    }

    @Test
    void diggableAndSolidNeverLookAlike() {
        for (Theme t : Theme.values()) {
            assertNotEquals(t.dig, t.solid, t.name());
            assertNotEquals(t.digTop, t.solid, t.name());
            assertFalse(t.dig.thin() || t.digTop.thin() || t.solid.thin(), t.name());
        }
    }

    @Test
    void onlyStoneBuriedOnAllEightSidesIsHollow() {
        BoardState s = board(
                "@@@@@@",
                "@@@@@@",
                "@@@@@@",
                "@@@@#@",
                "& $   ",
                "@@@@@@");
        assertTrue(BoardLook.hollow(s, 2, 1));
        assertTrue(BoardLook.hollow(s, 1, 1));
        assertFalse(BoardLook.hollow(s, 0, 1), "the board's edge stays");
        assertFalse(BoardLook.hollow(s, 2, 0), "the board's edge stays");
        assertTrue(BoardLook.hollow(s, 2, 2));
        assertFalse(BoardLook.hollow(s, 3, 2), "next to dirt");
        assertFalse(BoardLook.hollow(s, 4, 3), "dirt is never hollow");
        assertFalse(BoardLook.hollow(s, 1, 3), "next to open space");
    }

    @Test
    void noBuiltInBoardHidesAnythingYouCanReach() {
        for (Level lv : BuiltInLevels.all()) {
            BoardState s = new BoardState(lv, Rules.classic(), 1L, GuardBrain.IDLE);
            boolean[][] h = BoardLook.hollow(s);
            for (int y = 0; y < s.height(); y++) {
                for (int x = 0; x < s.width(); x++) {
                    if (!h[y][x]) continue;
                    for (int dy = -1; dy <= 1; dy++) {
                        for (int dx = -1; dx <= 1; dx++) {
                            int nx = x + dx, ny = y + dy;
                            assertTrue(s.inBounds(nx, ny) && s.tileAt(nx, ny) == Tile.SOLID,
                                    lv.name() + " hides " + x + "," + y + " next to " + nx + "," + ny);
                        }
                    }
                }
            }
        }
    }

    @Test
    void theExitIsTheTopOfEachEscapeClimb() {
        BoardState s = board(
                "   S     ",
                "   S   H ",
                " $ S   H ",
                "@@@@@@ S ",
                "&      S ",
                "@@@@@@@@@");
        List<int[]> exits = BoardLook.exits(s);
        assertEquals(2, exits.size());
        assertEquals("3,0", exits.get(0)[0] + "," + exits.get(0)[1]);
        assertEquals("7,1", exits.get(1)[0] + "," + exits.get(1)[1], "the escape ladder joins an ordinary one");
        for (Level lv : BuiltInLevels.all()) {
            BoardState b = new BoardState(lv, Rules.classic(), 1L, GuardBrain.IDLE);
            List<int[]> e = BoardLook.exits(b);
            assertFalse(e.isEmpty(), lv.name() + " has no exit");
            for (int[] c : e) assertEquals(0, c[1], lv.name() + ": today every exit is on the top row");
        }
    }

    @Test
    void backdropsStayInTheirBoxBehindTheBoard() {
        for (Level lv : BuiltInLevels.all()) {
            Theme t = Theme.forLevel(lv.name());
            Backdrop.Box box = Backdrop.bounds(lv.width(), lv.height());
            List<Backdrop.Block> blocks = Backdrop.build(t, lv.width(), lv.height(), lv.name().hashCode());
            assertTrue(blocks.size() > 300 && blocks.size() < 20000, lv.name() + ": " + blocks.size() + " blocks");
            Set<Long> seen = new HashSet<>();
            for (Backdrop.Block b : blocks) {
                assertTrue(b.x() >= box.x0() && b.x() <= box.x1() && b.y() >= box.y0() && b.y() <= box.y1()
                        && b.z() >= box.z0() && b.z() <= box.z1(), lv.name() + " has a block outside its box: " + b);
                assertTrue(b.z() <= -2, lv.name() + " has a block in the gap behind the board: " + b);
                assertTrue(seen.add(((long) b.x() << 40) ^ ((long) b.y() << 20) ^ (b.z() & 0xFFFFF)), "twice: " + b);
            }
            assertEquals(blocks, Backdrop.build(t, lv.width(), lv.height(), lv.name().hashCode()), "same seed, same scene");
        }
    }

    @Test
    void neighbouringScenesNeverTouch() {
        for (int w = 4; w <= 60; w++) {
            Backdrop.Box b = Backdrop.bounds(w, 10);
            int width = b.x1() - b.x0() + 1;
            assertTrue(width <= 96 - 4, "a " + w + "-wide board's scene is " + width + " wide");
        }
    }

    @Test
    void everyWorldGetsADifferentScene() {
        Set<List<Backdrop.Block>> scenes = new HashSet<>();
        for (Theme t : Theme.values()) scenes.add(Backdrop.build(t, 28, 14, 5));
        assertEquals(Theme.values().length, scenes.size());
        assertNotEquals(Backdrop.build(Theme.TOPSOIL, 28, 14, 1), Backdrop.build(Theme.TOPSOIL, 28, 14, 2),
                "levels of a world vary");
    }
}
