package com.zacmods.goldgrabber.fabric;

import com.zacmods.goldgrabber.fabric.block.ArcadeBlock;
import com.zacmods.goldgrabber.fabric.block.ModBlocks;

import com.zacmods.goldgrabber.core.Backdrop;
import com.zacmods.goldgrabber.core.BoardLook;
import com.zacmods.goldgrabber.core.BoardState;
import com.zacmods.goldgrabber.core.Theme;
import com.zacmods.goldgrabber.core.BoardEvent;
import com.zacmods.goldgrabber.core.Guard;
import com.zacmods.goldgrabber.core.GuardBrain;
import com.zacmods.goldgrabber.core.Item;
import com.zacmods.goldgrabber.core.Hole;
import com.zacmods.goldgrabber.core.Level;
import com.zacmods.goldgrabber.core.Move;
import com.zacmods.goldgrabber.core.Rules;
import com.zacmods.goldgrabber.core.Runner;
import com.zacmods.goldgrabber.core.Tile;
import com.zacmods.goldgrabber.fabric.game.Arena;
import com.zacmods.goldgrabber.fabric.game.BoardBuildFailed;
import com.zacmods.goldgrabber.fabric.game.BoardGeometry;
import com.zacmods.goldgrabber.fabric.game.BoardSession;
import com.zacmods.goldgrabber.fabric.game.BoardWorld;
import com.zacmods.goldgrabber.fabric.game.Scenery;
import com.zacmods.goldgrabber.fabric.game.Sessions;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * An end-to-end check that runs only when the environment variable GOLDGRABBER_SMOKE_TEST is set (the
 * GitHub build does this with a real dedicated server). It plays a small board with nobody watching,
 * checks every tick that the world matches the game, then shuts the server down.
 */
public final class SmokeTest {
	private static final String PREFIX = "[Gold Grabber smoke test] ";
	private static final int START = 60;
	/** Entities in freshly loaded chunks become visible a little later; count them after this. */
	private static final int COUNT_AT = START + 10;
	private static final int LIMIT = 1400;

	/**
	 * The runner digs a hole and waits. The guard walks in late enough that the hole refills on it
	 * (crushed, respawns at the top), then comes down and catches the runner, so the level restarts.
	 */
	private static final Level TEST_LEVEL = Level.parse("smoke", String.join("\n",
			"            $               ",
			" &             0            ",
			"############################",
			"@@@@@@@@@@@@@@@@@@@@@@@@@@@@"));
	private static final int HOLE_X = 2;
	private static final int HOLE_Y = 2;

	/** Pickaxe, TNT and cobblestone on a little board of their own (see {@link #checkItems}). */
	private static final Level ITEM_LEVEL = Level.parse("smoke-items", String.join("\n",
			"          $ ",
			"&PTC  #     ",
			"@@@@@@@@@@@@",
			"            ",
			"@@@@@@@@@@@@"));
	private static final int ITEM_SLOT = 9;
	/** A portal pair and a cobweb (see {@link #checkPortals}). */
	private static final Level PORTAL_LEVEL = Level.parse("smoke-portals", String.join("\n",
			"          $ ",
			"&W  1@1     ",
			"@@@@@@@@@@@@"));
	private static final int PORTAL_SLOT = 8;
	/** Big TNT and the slowness potion (see {@link #checkBigTnt}). */
	private static final Level BIG_LEVEL = Level.parse("smoke-big", String.join("\n",
			"              $ ",
			"0    G &B       ",
			"@@@@@@@@@@@@@@@@",
			"@@@@@@@@@@@@@@@@",
			"@@@@@@@@@@@@@@@@"));
	private static final int BIG_SLOT = 7;
	/** Honey (see {@link #checkHoney}). */
	private static final Level HONEY_LEVEL = Level.parse("smoke-honey", String.join("\n",
			"         $ ",
			"&Y         ",
			"###########",
			"@@@@@@@@@@@"));
	private static final int HONEY_SLOT = 6;
	private static final int EXIT_SLOT = 5;

	private static int tick;
	private static boolean finished;
	private static BoardSession session;
	private static boolean sawHoleOpen;
	private static boolean sawFilling;
	private static boolean sawClosed;
	private static boolean sawTrapped;
	private static boolean sawCrushed;
	private static boolean sawRestart;
	private static Hole.Phase lastPhase;

	private SmokeTest() {
	}

	public static void registerIfEnabled() {
		if (System.getenv("GOLDGRABBER_SMOKE_TEST") == null) return;
		GoldGrabber.LOGGER.info(PREFIX + "enabled");
		ServerTickEvents.END_SERVER_TICK.register(SmokeTest::onTick);
	}

	private static void onTick(MinecraftServer server) {
		if (finished) return;
		tick++;
		try {
			step(server);
		} catch (Throwable t) {
			GoldGrabber.LOGGER.error(PREFIX + "stack trace", t);
			fail(server, "exception at tick " + tick + ": " + t);
		}
	}

	private static void step(MinecraftServer server) {
		ServerLevel arena = Arena.level(server);
		check(arena != null, "the arena dimension goldgrabber:space is missing");
		if (tick == 1) {
			// Load slot 0's chunks early, as they would be with a player standing there.
			for (int cx = -2; cx <= 4; cx++) {
				for (int cz = -2; cz <= 2; cz++) arena.setChunkForced(cx, cz, true);
			}
			// ...and the item test's board, in a slot of its own.
			for (int slot : new int[] {ITEM_SLOT, PORTAL_SLOT, BIG_SLOT, HONEY_SLOT, EXIT_SLOT}) {
				for (int cx = slot * 6 - 1; cx <= slot * 6 + 2; cx++) {
					for (int cz = -1; cz <= 1; cz++) arena.setChunkForced(cx, cz, true);
				}
			}
		}
		if (tick < START) return;

		if (tick == START) {
			GoldGrabber.LOGGER.info(PREFIX + "difficulty " + arena.getDifficulty());
			checkArcade(arena);
			checkItems(arena);
			checkPortals(arena);
			checkBigTnt(arena);
			checkHoney(arena);
			checkBuildFailure(arena);
			checkExitGlow(arena);
			session = Sessions.start(arena, null, null, 0, List.of(TEST_LEVEL));
			checkBoardMatches(arena);
			pass("board built from blocks as the game says");
			checkScenery(arena, true);
			checkHollow();
			pass("the scene behind the board is up, and buried stone is left out");
			return;
		}
		if (tick == COUNT_AT) {
			Guard waiting = session.state().guards().get(0);
			check(!session.started() && waiting.tileX() == 15 && waiting.offX() == 0
					&& session.state().runner().tileX() == 1,
					"the board should stay frozen until the player presses a key");
			pass("board waits for the player's first key");
			check(countTag(arena, BoardWorld.RUNNER_TAG) == 1, "expected 1 runner, found " + countTag(arena, BoardWorld.RUNNER_TAG));
			check(countTag(arena, BoardWorld.GUARD_TAG) == 1, "expected 1 guard, found " + countTag(arena, BoardWorld.GUARD_TAG));
			check(count(arena, Display.BlockDisplay.class) == 1, "expected 1 gold bar, found "
					+ count(arena, Display.BlockDisplay.class));
			pass("runner, guard and gold are in the world");
			BoardGeometry g0 = session.world().geometry();
			BlockPos inCell = g0.cell(session.state().runner().tileX(), session.state().runner().tileY());
			int cellLight = arena.getBrightness(LightLayer.BLOCK, inCell);
			int lampLight = arena.getBrightness(LightLayer.BLOCK, inCell.relative(Direction.SOUTH));
			GoldGrabber.LOGGER.info(PREFIX + "block light: runner's cell " + cellLight + ", the light block in front " + lampLight
					+ ", the block there " + arena.getBlockState(inCell.relative(Direction.SOUTH)));
			check(cellLight >= 13, "the runner's cell should be lit by the light blocks in front of the board: block light "
					+ cellLight + " (the light block itself: " + lampLight + ")");
			pass("the board is lit");
			session.move(Move.DIG_RIGHT, true);
			return;
		}
		if (tick < COUNT_AT) return;

		BoardState s = session.state();
		BoardGeometry geo = session.world().geometry();
		checkActorsMatch(arena, s, geo);

		// The runner's hole: the world must follow its phases exactly.
		Hole h = s.holeAt(HOLE_X, HOLE_Y);
		Hole.Phase phase = h == null ? null : h.phase();
		BlockState block = arena.getBlockState(geo.cell(HOLE_X, HOLE_Y));
		if (phase == Hole.Phase.OPEN || phase == Hole.Phase.FILLING) {
			check(block.isAir(), "hole is " + phase + " but the world has " + block);
			sawHoleOpen = true;
			if (phase == Hole.Phase.FILLING) sawFilling = true;
		} else {
			check(diggable(block), "no open hole, but the world has " + block);
			if (lastPhase == Hole.Phase.FILLING && s.status() == BoardState.Status.PLAYING) sawClosed = true;
		}
		lastPhase = phase;
		for (Guard g : s.guards()) {
			if (g.state() == Guard.State.TRAPPED) sawTrapped = true;
			if (g.state() == Guard.State.DEAD) sawCrushed = true;
		}
		if (s.status() == BoardState.Status.LOST) sawRestart = true;

		if (sawHoleOpen && sawFilling && sawClosed && sawTrapped && sawCrushed && sawRestart && s.status() == BoardState.Status.PLAYING) {
			pass("dig, trapped guard, refill, crushed guard, caught and restart all showed up correctly in the world");
			Sessions.end(session, false);
			check(count(arena, Entity.class) == 0, "entities left after the board closed: " + count(arena, Entity.class));
			for (int y = 0; y < geo.height(); y++) {
				for (int x = 0; x < geo.width(); x++) {
					check(arena.getBlockState(geo.cell(x, y)).isAir(), "block left at " + geo.cell(x, y).toShortString());
				}
			}
			checkScenery(arena, false);
			pass("board removed cleanly");
			GoldGrabber.LOGGER.info(PREFIX + "PASS");
			finish(server);
			return;
		}
		if (tick > LIMIT) {
			fail(server, "timed out: open=" + sawHoleOpen + " filling=" + sawFilling + " closed=" + sawClosed
					+ " trapped=" + sawTrapped + " crushed=" + sawCrushed + " restart=" + sawRestart + "\n" + s.toAscii());
		}
	}

	private static void checkBoardMatches(ServerLevel arena) {
		BoardState s = session.state();
		BoardGeometry geo = session.world().geometry();
		for (int y = 0; y < s.height(); y++) {
			for (int x = 0; x < s.width(); x++) {
				Tile t = s.tileAt(x, y);
				BlockState b = arena.getBlockState(geo.cell(x, y));
				boolean ok = switch (t) {
					case BRICK, TRAP -> diggable(b);
					case SOLID -> session.world().hidden(x, y) ? b.isAir() : b.is(Blocks.STONE);
					case LADDER -> b.is(Blocks.LADDER);
					case BAR -> b.isAir();   // drawn by a display
					case EMPTY, HIDDEN_LADDER -> b.isAir();
				};
				check(ok, "cell " + x + "," + y + " is " + t + " but the world has " + b);
			}
		}
	}

	/** The backdrop behind slot 0: standing while the board is, and gone without a trace after. */
	private static void checkScenery(ServerLevel arena, boolean up) {
		BoardGeometry geo = new BoardGeometry(Arena.slotX(0), Arena.BOARD_BOTTOM_Y, 0, TEST_LEVEL.width(), TEST_LEVEL.height());
		Backdrop.Box box = Backdrop.bounds(geo.width(), geo.height());
		int blocks = 0;
		for (int x = box.x0(); x <= box.x1(); x++) {
			for (int y = box.y0(); y <= box.y1(); y++) {
				for (int z = box.z0(); z <= box.z1(); z++) {
					if (!arena.getBlockState(new BlockPos(geo.left() + x, geo.bottom() + y, geo.z() + z)).isAir()) blocks++;
				}
			}
		}
		int expected = Backdrop.build(Theme.TOPSOIL, geo.width(), geo.height(), TEST_LEVEL.name().hashCode()).size();
		int lights = 0, expectedLights = Backdrop.boardLights(geo.width(), geo.height()).size();
		for (int x = -1; x <= geo.width(); x++) {
			for (int y = -1; y <= geo.height(); y++) {
				BlockState b = arena.getBlockState(new BlockPos(geo.left() + x, geo.bottom() + y, geo.z() + 1));
				if (b.is(Blocks.LIGHT) && b.getValue(LightBlock.LEVEL) == 15) lights++;
			}
		}
		if (up) {
			check(Scenery.blocksIn(0) == expected + expectedLights && blocks == expected,
					"the scene should have " + expected + " blocks; placed " + Scenery.blocksIn(0) + ", found " + blocks);
			check(lights == expectedLights, "the board should be lit by " + expectedLights + " light blocks, found " + lights);
		} else {
			check(Scenery.blocksIn(0) == 0 && blocks == 0, "blocks of the scene left after the board closed: " + blocks);
			check(lights == 0, "light blocks left in front of the board: " + lights);
		}
		// Nothing of the scene may stand in the board's own layer or the gap just behind it.
		for (int x = -Backdrop.SIDE; x < geo.width() + Backdrop.SIDE; x++) {
			for (int y = -Backdrop.BELOW; y < geo.height() + Backdrop.ABOVE; y++) {
				BlockPos p = new BlockPos(geo.left() + x, geo.bottom() + y, geo.z() - 1);
				check(arena.getBlockState(p).isAir(), "the scene reached the gap behind the board at " + p.toShortString());
			}
		}
	}

	/** Stone with stone all round is left out of the world; stone next to anything else stays. */
	private static void checkHollow() {
		Level lv = Level.parse("smoke-hollow", String.join("\n",
				"@@@@@",
				"@@@@@",
				"@@@@@",
				"& $  ",
				"@@@@@"));
		BoardState s = new BoardState(lv, Rules.classic(), 1L, GuardBrain.IDLE);
		check(BoardLook.hollow(s, 2, 1) && !BoardLook.hollow(s, 2, 2) && !BoardLook.hollow(s, 0, 1) && !BoardLook.hollow(s, 2, 0),
				"only stone buried on all eight sides should be left out");
	}

	private static void checkActorsMatch(ServerLevel arena, BoardState s, BoardGeometry geo) {
		Runner r = s.runner();
		for (Entity e : tagged(arena)) {
			if (e instanceof Mannequin m && e.entityTags().contains(BoardWorld.RUNNER_TAG) && r.isAlive()) {
				check(Math.abs(m.getX() - geo.worldX(r.x(1))) < 0.01 && Math.abs(m.getY() - geo.worldY(r.y(1))) < 0.01,
						"runner entity at " + m.position() + ", game has " + r.x(1) + "," + r.y(1));
			}
		}
		List<Entity> zombies = new ArrayList<>();
		for (Entity e : tagged(arena)) {
			if (e.entityTags().contains(BoardWorld.GUARD_TAG)) zombies.add(e);
		}
		List<Guard> gs = s.guards();
		check(zombies.size() == gs.size(), "guard entities " + zombies.size() + " vs " + gs.size());
		for (Guard g : gs) {
			if (g.state() == Guard.State.DEAD) continue;
			boolean found = false;
			for (Entity z : zombies) {
				if (Math.abs(z.getX() - geo.worldX(g.x(1))) < 0.01 && Math.abs(z.getY() - geo.worldY(g.y(1))) < 0.01) {
					found = true;
				}
			}
			check(found, "no guard entity where the game has guard " + g.id());
		}
	}

	/** Diggable ground shows as dirt, or grass where it's open to the sky. */
	/**
	 * Plays a little item board straight through, checking the world after each step: the pickaxe
	 * breaks stone (and it comes back), TNT blows open a dirt wall, cobblestone becomes a block.
	 */
	private static void checkItems(ServerLevel arena) {
		BoardState s = new BoardState(ITEM_LEVEL, Rules.classic(), 1L, GuardBrain.IDLE);
		BoardGeometry geo = new BoardGeometry(Arena.slotX(ITEM_SLOT), Arena.BOARD_BOTTOM_Y, 0, s.width(), s.height());
		BoardWorld w = new BoardWorld(arena, geo, ITEM_SLOT);
		w.build(s, null);
		try {
			String slotTag = BoardWorld.TAG + "_" + ITEM_SLOT;
			check(countIn(arena, slotTag, Display.ItemDisplay.class) == 1, "expected the pickaxe on the ground");
			check(countIn(arena, slotTag, Display.BlockDisplay.class) == 3, "expected TNT, cobblestone and gold on the ground, found "
					+ countIn(arena, slotTag, Display.BlockDisplay.class));

			drive(s, w, Move.RIGHT, 20, b -> b.runner().item() == Item.PICKAXE);
			drive(s, w, Move.NONE, 1, b -> true);
			check(countIn(arena, slotTag, Display.ItemDisplay.class) == 0, "the pickaxe is still on the ground");
			Mannequin runner = null;
			for (Entity e : tagged(arena)) {
				if (e instanceof Mannequin m && e.entityTags().contains(slotTag) && e.entityTags().contains(BoardWorld.RUNNER_TAG)) runner = m;
			}
			check(runner != null && runner.getItemBySlot(EquipmentSlot.OFFHAND).is(Items.IRON_PICKAXE),
					"the runner should be carrying the pickaxe");

			drive(s, w, Move.USE, 1, b -> true);
			drive(s, w, Move.NONE, 30, b -> b.isHole(2, 2));
			check(arena.getBlockState(geo.cell(2, 2)).isAir(), "the pickaxe hole in stone isn't open in the world");
			drive(s, w, Move.NONE, 400, b -> !b.isHole(2, 2));
			check(arena.getBlockState(geo.cell(2, 2)).is(Blocks.STONE), "the stone didn't come back: " + arena.getBlockState(geo.cell(2, 2)));
			pass("pickaxe breaks stone and it fills back in");

			drive(s, w, Move.RIGHT, 40, b -> b.runner().item() == Item.TNT && b.runner().tileX() == 4 && b.runner().offX() == 0);
			drive(s, w, Move.USE, 1, b -> true);
			check(s.bombAt(5, 1) != null, "the TNT wasn't lit\n" + s.toAscii());
			check(countIn(arena, slotTag, Display.BlockDisplay.class) == 3, "expected the lit TNT, cobblestone and gold");
			drive(s, w, Move.LEFT, 10, b -> b.runner().tileX() == 3 && b.runner().offX() == 0);
			drive(s, w, Move.NONE, 60, b -> b.bombs().isEmpty());
			check(s.runner().isAlive(), "the runner was caught in the blast");
			check(arena.getBlockState(geo.cell(6, 1)).isAir(), "the blast didn't open the dirt wall");
			check(countIn(arena, slotTag, Display.BlockDisplay.class) == 1, "expected only the gold left on the ground, found "
					+ countIn(arena, slotTag, Display.BlockDisplay.class));
			pass("TNT goes off and opens dirt");

			check(s.runner().item() == Item.COBBLESTONE, "expected to be carrying the cobblestone");
			drive(s, w, Move.RIGHT, 1, b -> true);
			drive(s, w, Move.USE, 1, b -> true);
			check(s.isRock(4, 1), "the cobblestone wasn't placed\n" + s.toAscii());
			check(arena.getBlockState(geo.cell(4, 1)).is(Blocks.COBBLESTONE), "no cobblestone block in the world");
			pass("cobblestone becomes a block");
		} finally {
			w.remove();
		}
	}

	/** A cobweb is laid and shows; walking into a portal brings the runner out of its twin, in the world too. */
	private static void checkPortals(ServerLevel arena) {
		BoardState s = new BoardState(PORTAL_LEVEL, Rules.classic(), 1L, GuardBrain.IDLE);
		BoardGeometry geo = new BoardGeometry(Arena.slotX(PORTAL_SLOT), Arena.BOARD_BOTTOM_Y, 0, s.width(), s.height());
		BoardWorld w = new BoardWorld(arena, geo, PORTAL_SLOT);
		w.build(s, null);
		try {
			String slotTag = BoardWorld.TAG + "_" + PORTAL_SLOT;
			// two portal sheets, the cobweb on the ground, the gold
			check(countIn(arena, slotTag, Display.BlockDisplay.class) == 4, "expected 2 portals, a cobweb and gold, found "
					+ countIn(arena, slotTag, Display.BlockDisplay.class));
			drive(s, w, Move.RIGHT, 20, b -> b.runner().item() == Item.COBWEB);
			drive(s, w, Move.USE, 1, b -> true);
			check(s.webAt(2, 1), "the cobweb wasn't laid\n" + s.toAscii());
			check(countIn(arena, slotTag, Display.BlockDisplay.class) == 4, "the laid cobweb should show (2 portals, web, gold)");
			drive(s, w, Move.RIGHT, 40, b -> b.runner().tileX() == 6);
			Mannequin runner = null;
			for (Entity e : tagged(arena)) {
				if (e instanceof Mannequin m && e.entityTags().contains(slotTag) && e.entityTags().contains(BoardWorld.RUNNER_TAG)) runner = m;
			}
			drive(s, w, Move.NONE, 2, b -> false || true);
			check(runner != null && Math.abs(runner.getX() - (geo.cell(6, 1).getX() + 0.5)) < 1.0,
					"the runner should be standing at the far portal, is at " + (runner == null ? "nowhere" : runner.getX()));
			pass("cobweb laid, portal crossed");
		} finally {
			w.remove();
		}
	}

	/** Honey is laid as a block display, sinks into a hole dug under it, and is gone once it fills. */
	private static void checkHoney(ServerLevel arena) {
		BoardState s = new BoardState(HONEY_LEVEL, Rules.classic(), 1L, GuardBrain.IDLE);
		BoardGeometry geo = new BoardGeometry(Arena.slotX(HONEY_SLOT), Arena.BOARD_BOTTOM_Y, 0, s.width(), s.height());
		BoardWorld w = new BoardWorld(arena, geo, HONEY_SLOT);
		w.build(s, null);
		try {
			String slotTag = BoardWorld.TAG + "_" + HONEY_SLOT;
			drive(s, w, Move.RIGHT, 20, b -> b.runner().item() == Item.HONEY);
			drive(s, w, Move.USE, 1, b -> true);
			check(s.honeyAt(2, 1), "the honey wasn't laid\n" + s.toAscii());
			check(displayAt(arena, slotTag, geo.cell(2, 1)), "no honey shown where it was laid");
			drive(s, w, Move.DIG_RIGHT, 1, b -> true);
			drive(s, w, Move.NONE, 20, b -> b.honeyAt(2, 2));
			check(s.honeyAt(2, 2), "the honey didn't sink into the hole\n" + s.toAscii());
			check(displayAt(arena, slotTag, geo.cell(2, 2)) && !displayAt(arena, slotTag, geo.cell(2, 1)),
					"the honey shown didn't sink with it");
			drive(s, w, Move.NONE, 300, b -> b.holeAt(2, 2) == null);
			check(!s.honeyAt(2, 2) && !displayAt(arena, slotTag, geo.cell(2, 2)), "the honey wasn't buried by the refill");
			pass("honey laid, sank into a hole, buried");
		} finally {
			w.remove();
		}
	}

	/** Is there a block display of this board standing exactly in this cell? */
	private static boolean displayAt(ServerLevel arena, String slotTag, net.minecraft.core.BlockPos p) {
		for (Entity e : tagged(arena)) {
			if (e instanceof Display.BlockDisplay && e.entityTags().contains(slotTag)
					&& Math.abs(e.getX() - p.getX()) < 0.01 && Math.abs(e.getY() - p.getY()) < 0.01) return true;
		}
		return false;
	}

	/** Big TNT breaks stone two deep for good; the potion freezes a guard in a block of ice. */
	private static void checkBigTnt(ServerLevel arena) {
		BoardState s = new BoardState(BIG_LEVEL, Rules.classic(), 1L, new com.zacmods.goldgrabber.core.ClassicBrain());
		BoardGeometry geo = new BoardGeometry(Arena.slotX(BIG_SLOT), Arena.BOARD_BOTTOM_Y, 0, s.width(), s.height());
		BoardWorld w = new BoardWorld(arena, geo, BIG_SLOT);
		w.build(s, null);
		try {
			String slotTag = BoardWorld.TAG + "_" + BIG_SLOT;
			drive(s, w, Move.RIGHT, 20, b -> b.runner().item() == Item.BIG_TNT);
			drive(s, w, Move.USE, 1, b -> true);
			check(s.bombAt(9, 1) != null, "the big TNT wasn't lit\n" + s.toAscii());
			drive(s, w, Move.LEFT, 30, b -> b.runner().item() == Item.SLOWNESS);
			drive(s, w, Move.USE, 1, b -> true);
			check(s.guards().get(0).state() == Guard.State.FROZEN, "the potion didn't freeze the guard\n" + s.toAscii());
			int ice = 0;
			for (Entity e : tagged(arena)) {
				if (e instanceof Display.BlockDisplay d && e.entityTags().contains(slotTag)
						&& ((com.zacmods.goldgrabber.fabric.mixin.DisplayAccessor) d) != null
						&& Math.abs(e.getX() - geo.cell(s.guards().get(0).tileX(), 1).getX()) < 0.5
						&& Math.abs(e.getY() - geo.cell(0, 1).getY()) < 0.5) ice++;
			}
			check(ice >= 1, "no ice round the frozen guard");
			drive(s, w, Move.NONE, 80, b -> b.bombs().isEmpty());
			check(s.runner().isAlive(), "the runner was caught in the big blast");
			check(arena.getBlockState(geo.cell(9, 2)).isAir() && arena.getBlockState(geo.cell(9, 3)).isAir()
					&& arena.getBlockState(geo.cell(7, 3)).isAir(), "the big blast didn't break the stone two deep");
			check(arena.getBlockState(geo.cell(9, 4)).is(Blocks.STONE), "the big blast reached too deep");
			drive(s, w, Move.NONE, 300, b -> false || b.guards().get(0).state() != Guard.State.FROZEN);
			check(arena.getBlockState(geo.cell(9, 2)).isAir(), "broken stone grew back");
			pass("big TNT breaks stone for good; the potion freezes a guard");
		} finally {
			w.remove();
		}
	}

	/** Tick the item board with one input until {@code done} holds (or {@code limit} ticks pass). */
	private static void drive(BoardState s, BoardWorld w, Move m, int limit,
			java.util.function.Predicate<BoardState> done) {
		for (int i = 0; i < limit; i++) {
			List<BoardEvent> events = s.tick(m);
			w.apply(s, events, 10);
			w.tick(s);
			if (done.test(s)) return;
		}
		check(done.test(s), "item board stuck after " + m + "\n" + s.toAscii());
	}

	private static int countIn(ServerLevel arena, String slotTag, Class<? extends Entity> type) {
		int n = 0;
		for (Entity e : tagged(arena)) {
			if (type.isInstance(e) && e.entityTags().contains(slotTag) && !e.entityTags().contains(BoardWorld.GLOW_TAG)) n++;
		}
		return n;
	}

	/** The cabinet registers with an item, places facing a direction, and comes off again. */
	/** With no gold left the way out shows: a glow at the top of the escape ladder, gone with the board. */
	private static void checkExitGlow(ServerLevel arena) {
		Level lv = Level.parse("smoke-exit", String.join("\n",
				"    S",
				"&   S",
				"@@@@@"));
		BoardState s = new BoardState(lv, Rules.classic(), 1L, GuardBrain.IDLE);
		BoardGeometry geo = new BoardGeometry(Arena.slotX(EXIT_SLOT), Arena.BOARD_BOTTOM_Y, 0, s.width(), s.height());
		BoardWorld w = new BoardWorld(arena, geo, EXIT_SLOT);
		w.build(s, null);
		try {
			w.tick(s);
			List<Entity> glows = new ArrayList<>();
			for (Entity e : tagged(arena)) {
				if (e.entityTags().contains(BoardWorld.GLOW_TAG) && e.entityTags().contains(BoardWorld.TAG + "_" + EXIT_SLOT)) glows.add(e);
			}
			int anyGlow = 0, inSlot = 0;
			for (Entity e : arena.getAllEntities()) {
				if (e.entityTags().contains(BoardWorld.GLOW_TAG)) anyGlow++;
				if (e.entityTags().contains(BoardWorld.TAG + "_" + EXIT_SLOT)) inSlot++;
			}
			check(glows.size() == 1, "expected one exit glow, found " + glows.size() + " (revealed " + s.laddersRevealed()
					+ ", exits " + BoardLook.exits(s).size() + ", glow entities anywhere " + anyGlow + ", in the slot " + inSlot
					+ ", spawned " + w.glowCount() + ")");
			Entity g = glows.get(0);
			BlockPos top = geo.cell(4, 0);
			check(Math.abs(g.getX() - (top.getX() + 0.5)) < 0.01 && g.getY() > top.getY() + 0.5,
					"the glow should sit at the top of the escape ladder, not at " + g.position());
			check(g instanceof Display.ItemDisplay, "the glow should be an item display");
			for (int i = 0; i < 40; i++) w.tick(s);
		} finally {
			w.remove();
		}
		int left = 0;
		for (Entity e : tagged(arena)) if (e.entityTags().contains(BoardWorld.GLOW_TAG)) left++;
		check(left == 0, "exit glows left after the board closed: " + left);
		pass("the way out glows at the top of the escape ladder");
	}

	/** A build that throws halfway (as another mod's hook can): cleaned up, and a message to show instead. */
	private static void checkBuildFailure(ServerLevel arena) {
		BoardBuildFailed failed = null;
		BoardWorld.failAfterRunnerForTest = true;
		try {
			Sessions.start(arena, null, null, 0, List.of(TEST_LEVEL));
		} catch (BoardBuildFailed f) {
			failed = f;
		} finally {
			BoardWorld.failAfterRunnerForTest = false;
		}
		check(failed != null, "a board whose build throws should end in BoardBuildFailed");
		check(countTag(arena, BoardWorld.RUNNER_TAG) == 0 && countTag(arena, BoardWorld.GUARD_TAG) == 0,
				"a board that failed to build left its characters in the world");
		check(failed.explain().getString().startsWith("Gold Grabber couldn't start this board"),
				"unexpected message: " + failed.explain().getString());
		RuntimeException fake = new RuntimeException("fake");
		fake.setStackTrace(new StackTraceElement[] {
				new StackTraceElement("com.example.guns.compat.AnimationHook", "lambda$register$3", "AnimationHook.java", 18),
				new StackTraceElement("net.minecraft.world.entity.Avatar", "<init>", "Avatar.java", 46),
				new StackTraceElement("com.zacmods.goldgrabber.fabric.game.BoardWorld", "build", "BoardWorld.java", 134)});
		check("com.example.guns".equals(BoardBuildFailed.culprit(fake)),
				"the culprit of a fake crash should be com.example.guns, got " + BoardBuildFailed.culprit(fake));
		pass("a board that fails to build is cleaned up and explained, naming the mod at fault");
	}

	private static void checkArcade(ServerLevel arena) {
		check(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(ModBlocks.ARCADE).equals(GoldGrabber.id("arcade")),
				"the arcade block is not registered as goldgrabber:arcade");
		check(ModBlocks.ARCADE.asItem() != net.minecraft.world.item.Items.AIR, "the arcade block has no item");
		net.minecraft.core.BlockPos pos = new net.minecraft.core.BlockPos(8, 40, -20);
		arena.setBlock(pos, ModBlocks.ARCADE.defaultBlockState()
				.setValue(ArcadeBlock.FACING, net.minecraft.core.Direction.EAST), 3);
		BlockState placed = arena.getBlockState(pos);
		check(placed.is(ModBlocks.ARCADE) && placed.getValue(ArcadeBlock.FACING) == net.minecraft.core.Direction.EAST,
				"the arcade block did not place: " + placed);
		arena.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
		check(com.zacmods.goldgrabber.core.BuiltInLevels.unlocked(0, List.of())
				&& !com.zacmods.goldgrabber.core.BuiltInLevels.unlocked(1, List.of()),
				"level unlocking is wrong");
		pass("arcade cabinet registers and places");
	}

	private static boolean diggable(BlockState b) {
		return b.is(Blocks.DIRT) || b.is(Blocks.GRASS_BLOCK);
	}

	private static List<Entity> tagged(ServerLevel arena) {
		List<Entity> out = new ArrayList<>();
		for (Entity e : arena.getAllEntities()) {
			if (e.entityTags().contains(BoardWorld.TAG) && !e.isRemoved()) out.add(e);
		}
		return out;
	}

	private static int countTag(ServerLevel arena, String tag) {
		int n = 0;
		for (Entity e : tagged(arena)) {
			if (e.entityTags().contains(tag)) n++;
		}
		return n;
	}

	private static int count(ServerLevel arena, Class<? extends Entity> type) {
		int n = 0;
		for (Entity e : tagged(arena)) {
			if (type.isInstance(e)) n++;
		}
		return n;
	}

	private static void pass(String what) {
		GoldGrabber.LOGGER.info(PREFIX + "ok: " + what);
	}

	private static void check(boolean condition, String message) {
		if (!condition) throw new IllegalStateException(message);
	}

	private static void fail(MinecraftServer server, String message) {
		GoldGrabber.LOGGER.error(PREFIX + "FAIL: " + message);
		finish(server);
	}

	private static void finish(MinecraftServer server) {
		finished = true;
		server.halt(false);
	}
}
