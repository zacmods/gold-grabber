package com.zacmods.goldgrabber.fabric.game;

import com.zacmods.goldgrabber.core.BuiltInLevels;
import com.zacmods.goldgrabber.core.Level;
import com.zacmods.goldgrabber.core.Move;
import com.zacmods.goldgrabber.fabric.GoldGrabber;
import com.zacmods.goldgrabber.fabric.net.Net;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

/**
 * Every board being played on the server. Entering sends the player to the arena as a spectator
 * (their client then flies the camera around the board); leaving puts them back where they were,
 * in the game mode they had.
 */
public final class Sessions {
	private static final Map<UUID, BoardSession> byPlayer = new HashMap<>();
	private static final List<BoardSession> all = new ArrayList<>();
	private static final BitSet usedSlots = new BitSet();
	private static boolean cleanedStrays;

	private Sessions() {
	}

	public static void initialize() {
		ServerTickEvents.END_SERVER_TICK.register(Sessions::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> leave(handler.player));
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> rescue(handler.player));
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			for (BoardSession s : new ArrayList<>(all)) end(s, true);
			cleanedStrays = false;
		});
	}

	public static BoardSession of(ServerPlayer player) {
		return byPlayer.get(player.getUUID());
	}

	/** Puts a player on a board (or switches their board to another level). */
	public static Component enter(ServerPlayer player, int levelIndex) {
		BoardSession existing = byPlayer.get(player.getUUID());
		if (existing != null) {
			try {
				existing.load(levelIndex);
			} catch (BoardBuildFailed f) {
				GoldGrabber.LOGGER.error("Couldn't build level " + (levelIndex + 1) + "; closing the board", f.getCause());
				end(existing, true);
				return f.explain();
			}
			return null;
		}
		MinecraftServer server = ((ServerLevel) player.level()).getServer();
		ServerLevel arena = Arena.level(server);
		if (arena == null) {
			return Component.literal("The Gold Grabber arena dimension didn't load; check the server log.");
		}
		ReturnPoint back = new ReturnPoint(player.level().dimension(), player.position(), player.getYRot(),
				player.getXRot(), player.gameMode());
		BoardSession s;
		try {
			s = start(arena, player, back, levelIndex, BuiltInLevels.all());
		} catch (BoardBuildFailed f) {
			GoldGrabber.LOGGER.error("Couldn't build level " + (levelIndex + 1), f.getCause());
			return f.explain();
		}

		player.setGameMode(GameType.SPECTATOR);
		// No night vision: the board is lit by light blocks in front of it, and the scene behind
		// stays in shadow so the board stands out. (Night vision is still taken away on the way out,
		// for anyone who played an older version.)
		player.removeEffect(MobEffects.NIGHT_VISION);
		Vec3 c = s.world().geometry().center();
		player.teleport(new TeleportTransition(arena, new Vec3(c.x, c.y, c.z + 16), Vec3.ZERO, 180f, 0f,
				TeleportTransition.DO_NOTHING));
		s.sendView(true);
		return null;
	}

	/** Starts a board in the arena; also used by the smoke test with no player. */
	public static BoardSession start(ServerLevel arena, ServerPlayer player, ReturnPoint back, int levelIndex,
			List<Level> levels) {
		int slot = usedSlots.nextClearBit(0);
		usedSlots.set(slot);
		int cx = Arena.slotX(slot) >> 4;
		for (int dx = -1; dx <= 3; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				arena.setChunkForced(cx + dx, dz, true);
			}
		}
		BoardSession s = new BoardSession(slot, player, back, arena, levels);
		try {
			s.load(levelIndex);
		} catch (RuntimeException e) {
			end(s, false);      // free the slot and its chunks; nothing else was set up yet
			throw e;
		}
		all.add(s);
		if (player != null) byPlayer.put(player.getUUID(), s);
		return s;
	}

	/** Takes a player off their board and sends them home. Safe to call when they aren't playing. */
	public static void leave(ServerPlayer player) {
		BoardSession s = byPlayer.get(player.getUUID());
		if (s != null) end(s, true);
	}

	public static void end(BoardSession s, boolean sendHome) {
		s.end();
		all.remove(s);
		usedSlots.clear(s.slot);
		ServerPlayer player = s.player;
		if (player != null) {
			byPlayer.remove(player.getUUID());
			if (sendHome) sendHome(player, s.returnPoint);
		}
		ServerLevel arena = s.arena();
		int cx = Arena.slotX(s.slot) >> 4;
		for (int dx = -1; dx <= 3; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				arena.setChunkForced(cx + dx, dz, false);
			}
		}
	}

	private static void sendHome(ServerPlayer player, ReturnPoint back) {
		MinecraftServer server = ((ServerLevel) player.level()).getServer();
		ServerLevel home = back != null ? server.getLevel(back.dimension()) : null;
		player.removeEffect(MobEffects.NIGHT_VISION);
		if (home == null) {
			home = server.overworld();
			player.setGameMode(GameType.SURVIVAL);
			home.getChunk(0, 0);
			int y = home.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 0, 0);
			player.teleport(new TeleportTransition(home, new Vec3(0.5, y, 0.5), Vec3.ZERO, 0f, 0f,
					TeleportTransition.DO_NOTHING));
			return;
		}
		player.setGameMode(back.gameMode());
		player.teleport(new TeleportTransition(home, back.position(), Vec3.ZERO, back.yaw(), back.pitch(),
				TeleportTransition.DO_NOTHING));
	}

	/** Someone who logged out mid-game (or crashed) comes back in the arena with no board: send them home. */
	private static void rescue(ServerPlayer player) {
		if (player.level().dimension().equals(Arena.SPACE) && !byPlayer.containsKey(player.getUUID())) {
			sendHome(player, null);
		}
	}

	public static void control(ServerPlayer player, Net.ControlPayload p) {
		BoardSession s = byPlayer.get(player.getUUID());
		if (s == null) return;
		if (p.kind() == Net.ControlPayload.MOVE) {
			Move[] moves = Move.values();
			if (p.value() >= 0 && p.value() < moves.length) s.move(moves[p.value()], p.pressed());
			return;
		}
		if (!p.pressed()) return;
		try {
			action(player, s, p.value());
		} catch (BoardBuildFailed f) {
			GoldGrabber.LOGGER.error("Couldn't build the board; closing it", f.getCause());
			end(s, true);
			player.sendSystemMessage(f.explain());
		}
	}

	private static void action(ServerPlayer player, BoardSession s, int value) {
		switch (value) {
			case Net.ControlPayload.LEAVE -> end(s, true);
			case Net.ControlPayload.RESTART -> s.restart();
			case Net.ControlPayload.NEXT -> {
				int next = Math.floorMod(s.levelIndex() + 1, s.levelCount());
				List<String> cleared = Progress.cleared(player);
				if (next == 0 || player.isCreative() || cleared.contains(s.levelName(s.levelIndex()))
						|| cleared.contains(s.levelName(next))) {
					s.load(next);
				} else {
					player.sendSystemMessage(Component.literal("Clear this level to open the next one."));
				}
			}
			case Net.ControlPayload.PREVIOUS -> s.load(s.levelIndex() - 1);
			case Net.ControlPayload.FASTER -> s.faster();
			case Net.ControlPayload.SLOWER -> s.slower();
			case Net.ControlPayload.RELEASE_ALL -> s.releaseAll();
			default -> { }
		}
	}

	private static void tick(MinecraftServer server) {
		if (!cleanedStrays) {
			cleanedStrays = true;
			removeStrays(server);
		}
		for (BoardSession s : new ArrayList<>(all)) {
			if (s.player != null && (s.player.isRemoved() || !s.player.level().dimension().equals(Arena.SPACE))) {
				// Left the arena some other way (a command, death): just tidy up the board.
				end(s, false);
				if (!s.player.isRemoved() && s.player.isSpectator() && s.returnPoint != null) {
					s.player.setGameMode(s.returnPoint.gameMode());
					s.player.removeEffect(MobEffects.NIGHT_VISION);
				}
				continue;
			}
			try {
				s.tick();
				if (s.isFinished()) end(s, true);
			} catch (RuntimeException e) {
				GoldGrabber.LOGGER.error("Board in slot " + s.slot + " failed; closing it", e);
				end(s, true);
				if (e instanceof BoardBuildFailed f && s.player != null) s.player.sendSystemMessage(f.explain());
			}
		}
	}

	/** Boards left in the arena by a crash: their tagged entities would otherwise linger. */
	private static void removeStrays(MinecraftServer server) {
		ServerLevel arena = Arena.level(server);
		if (arena == null) return;
		List<Entity> strays = new ArrayList<>();
		for (Entity e : arena.getAllEntities()) {
			if (e.entityTags().contains(BoardWorld.TAG)) strays.add(e);
		}
		strays.forEach(Entity::discard);
	}

	public static int activeCount() {
		return all.size();
	}
}
