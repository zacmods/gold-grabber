package com.zacmods.goldgrabber.fabric.game;

import com.zacmods.goldgrabber.core.BoardClock;
import com.zacmods.goldgrabber.core.BoardEvent;
import com.zacmods.goldgrabber.core.BoardState;
import com.zacmods.goldgrabber.core.ClassicBrain;
import com.zacmods.goldgrabber.core.Level;
import com.zacmods.goldgrabber.core.Move;
import com.zacmods.goldgrabber.core.Rules;
import com.zacmods.goldgrabber.fabric.net.Net;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * One player's game on one board in the arena: the rules ({@link BoardState}), the speed
 * ({@link BoardClock}), what's shown in the world ({@link BoardWorld}) and the player's keys.
 * {@code player} is null for the server smoke test, which plays without anyone watching.
 */
public final class BoardSession {
	/** Server ticks to show "Cleared!" before the next level loads. */
	private static final int WIN_PAUSE = 60;
	/** Server ticks to show "Caught!" before the level restarts. */
	private static final int LOSE_PAUSE = 40;
	/** How long a level's hint stays on screen (server ticks). */
	private static final int HINT_TICKS = 200;
	/** A dig press is remembered for this many board ticks, so pressing it mid-step still works. */
	private static final int DIG_BUFFER = 4;

	final int slot;
	final ServerPlayer player;
	/** Ticks since the board was built, while its light is still being sent to the player (0 when done). */
	private int lightSync;
	final ReturnPoint returnPoint;
	private final ServerLevel level;
	private final List<Level> levels;
	private final Rules rules = Rules.classic();
	private final BoardClock clock = new BoardClock();
	private final Deque<Move> held = new ArrayDeque<>();
	private Move pendingDig;
	private int digBuffer;

	private int levelIndex;
	private int attempt;
	private BoardState state;
	private BoardWorld world;
	private int endTimer;
	/** Server ticks since this level (re)started; the hint shows for the first {@link #HINT_TICKS}. */
	private int ticksOnLevel;
	private boolean winRecorded;
	/** Like the original: the board stays frozen until the player first presses a key. */
	private boolean started;
	private boolean finished;
	private String lastHud = "";
	private int hudAge;

	BoardSession(int slot, ServerPlayer player, ReturnPoint returnPoint, ServerLevel level, List<Level> levels) {
		this.slot = slot;
		this.levels = levels;
		this.player = player;
		this.returnPoint = returnPoint;
		this.level = level;
	}

	public int levelCount() {
		return levels.size();
	}

	public String levelName(int index) {
		return levels.get(Math.floorMod(index, levels.size())).name();
	}

	/** True once the last level has been cleared; the session should end. */
	public boolean isFinished() {
		return finished;
	}

	public ServerLevel arena() {
		return level;
	}

	public BoardState state() {
		return state;
	}

	public BoardWorld world() {
		return world;
	}

	public int levelIndex() {
		return levelIndex;
	}

	/** Builds (or rebuilds) the board for a level and resets the game on it. */
	public void load(int index) {
		levelIndex = Math.floorMod(index, levels.size());
		Level lv = levels.get(levelIndex);
		if (world != null) world.remove();
		BoardGeometry geo = new BoardGeometry(Arena.slotX(slot), Arena.BOARD_BOTTOM_Y, 0, lv.width(), lv.height());
		state = new BoardState(lv, rules, 1000L * levelIndex + attempt, new ClassicBrain());
		world = new BoardWorld(level, geo, slot);
		try {
			world.build(state, player);
		} catch (RuntimeException e) {
			world.remove();
			throw new BoardBuildFailed(e);
		}
		Scenery.show(level, geo, slot, world.theme(), lv.name().hashCode());
		lightSync = 1;
		held.clear();
		pendingDig = null;
		digBuffer = 0;
		endTimer = 0;
		ticksOnLevel = 0;
		winRecorded = false;
		started = false;
		lastHud = "";
		sendView(true);
	}

	/**
	 * Sends the player the server's light for the board and its scene, a few times after it's built.
	 * The player can be sent the area before the server has worked the new light out, and Minecraft
	 * only sends later light changes to players at the edge of their view, so without this the
	 * player's copy can stay dark: lit block faces, but black guards and gold.
	 */
	private void syncLight() {
		if (lightSync <= 0) return;
		lightSync++;
		if (lightSync == 3 || lightSync == 10 || lightSync == 30 || lightSync == 80) Scenery.sendLight(level, world.geometry(), player);
		if (lightSync >= 80) lightSync = 0;
	}

	public void tick() {
		syncLight();
		if (!started && state.status() == BoardState.Status.PLAYING) {
			if (digBuffer > 0 || !held.isEmpty()) {
				started = true;
			} else {
				world.tick(state);
				sendActors();
				sendHud();
				return;
			}
		}
		ticksOnLevel++;
		if (state.status() == BoardState.Status.WON && !winRecorded) {
			winRecorded = true;
			if (player != null) Progress.markCleared(player, state.level().name());
		}
		if (state.status() != BoardState.Status.PLAYING) {
			if (++endTimer >= (state.status() == BoardState.Status.WON ? WIN_PAUSE : LOSE_PAUSE)) {
				if (state.status() == BoardState.Status.WON) {
					attempt = 0;
					if (levelIndex == levels.size() - 1) {
						// The last level of the world: the run is over, back to the cabinet.
						finished = true;
						if (player != null) {
							player.sendSystemMessage(Component.literal("You cleared every level. Well grabbed!"));
						}
						return;
					}
					load(levelIndex + 1);
				} else {
					attempt++;
					load(levelIndex);
				}
			}
			world.tick(state);
			sendActors();
			sendHud();
			return;
		}
		int steps = clock.advance(BoardClock.BASE_TICK_NANOS);
		for (int i = 0; i < steps; i++) {
			List<BoardEvent> events = state.tick(nextInput());
			for (BoardEvent ev : events) {
				switch (ev.type()) {
					case DIG_STARTED, TNT_LIT, ROCK_PLACED, ROCK_PLUGGED_HOLE -> digBuffer = 0;
					default -> { }
				}
			}
			world.apply(state, events, fillServerTicks());
		}
		world.tick(state);
		sendActors();
		sendHud();
	}

	private void sendActors() {
		if (player == null || !ServerPlayNetworking.canSend(player, Net.ActorsPayload.TYPE)) return;
		ServerPlayNetworking.send(player, new Net.ActorsPayload(world.actorPositions()));
	}

	/** How long the refill takes in server ticks at the current speed. */
	private int fillServerTicks() {
		return Math.max(1, rules.holeFillTicks() * 100 / clock.percent());
	}

	private Move nextInput() {
		if (digBuffer > 0) {
			digBuffer--;
			return pendingDig;
		}
		return held.isEmpty() ? Move.NONE : held.peek();
	}

	// ------------------------------------------------------------------ controls

	public void move(Move m, boolean pressed) {
		switch (m) {
			case LEFT, RIGHT, UP, DOWN -> {
				held.remove(m);
				if (pressed) held.push(m);   // the most recent key wins
			}
			case DIG_LEFT, DIG_RIGHT, USE -> {
				if (pressed) {
					pendingDig = m;
					digBuffer = DIG_BUFFER;
				}
			}
			case NONE -> { }
		}
	}

	public void releaseAll() {
		held.clear();
	}

	public void restart() {
		attempt++;
		load(levelIndex);
	}

	public void faster() {
		clock.faster();
	}

	public void slower() {
		clock.slower();
	}

	// ------------------------------------------------------------------ messages to the player

	void sendView(boolean active) {
		if (player == null || !ServerPlayNetworking.canSend(player, Net.ViewPayload.TYPE)) return;
		BoardGeometry geo = world.geometry();
		var c = geo.center();
		ServerPlayNetworking.send(player, new Net.ViewPayload(active, c.x, c.y, c.z, geo.width(), geo.height()));
	}

	private void sendHud() {
		if (player == null || !ServerPlayNetworking.canSend(player, Net.HudPayload.TYPE)) return;
		String status = switch (state.status()) {
			case WON -> "Cleared!";
			case LOST -> "Caught!";
			case PLAYING -> !started ? waitingMessage()
					: state.laddersRevealed() ? "All the gold! Climb to the top!"
					: ticksOnLevel < HINT_TICKS ? state.level().hint() : "";
		};
		int count = levels.size();
		var item = state.runner().item();
		String held = item == null ? "" : switch (item) {
			case PICKAXE -> "Pickaxe";
			case TNT -> "TNT";
			case COBBLESTONE -> "Cobblestone";
			case COBWEB -> "Cobweb";
			case BIG_TNT -> "Big TNT";
			case SLOWNESS -> "Slowness potion";
			case HONEY -> "Honey";
		};
		Net.HudPayload hud = new Net.HudPayload(state.level().title(), levelIndex + 1, count,
				state.goldLeft(), clock.percent(), status, held);
		String key = hud.toString();
		if (key.equals(lastHud) && ++hudAge < 40) return;
		lastHud = key;
		hudAge = 0;
		ServerPlayNetworking.send(player, hud);
	}

	private String waitingMessage() {
		String hint = state.level().hint();
		return (hint == null || hint.isEmpty() ? "" : hint + "  ") + "(Press a key to start.)";
	}

	/** Has the player pressed anything yet on this attempt? */
	public boolean started() {
		return started;
	}

	void end() {
		if (world != null) world.remove();
		Scenery.clear(level, slot);
		sendView(false);
	}
}
