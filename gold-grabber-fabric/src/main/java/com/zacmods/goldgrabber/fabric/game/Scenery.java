package com.zacmods.goldgrabber.fabric.game;

import com.zacmods.goldgrabber.core.Backdrop;
import com.zacmods.goldgrabber.core.Theme;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The scene behind each player's board ({@link Backdrop}) and the invisible lights in front of it
 * that show the board. It stays up while the player restarts a level, and is only rebuilt when the
 * next level wants a different one.
 */
public final class Scenery {
	/** Like the board: no neighbour or shape updates, so nothing hangs on anything or falls. */
	private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
	/** Biggest board the clean-up sweep allows for (it must stop short of the next slot's scene). */
	private static final int SWEEP_WIDTH = 40, SWEEP_HEIGHT = 30;

	private static final Map<Integer, Scenery> BY_SLOT = new HashMap<>();

	private final ServerLevel level;
	private final String key;
	private final List<BlockPos> placed = new ArrayList<>();

	private Scenery(ServerLevel level, String key) {
		this.level = level;
		this.key = key;
	}

	/** Puts up the scene for this board, unless it is already standing. */
	public static synchronized void show(ServerLevel level, BoardGeometry geo, int slot, Theme theme, long seed) {
		String key = theme + "/" + geo.left() + "," + geo.bottom() + "," + geo.z() + "/" + geo.width() + "x" + geo.height() + "/" + seed;
		Scenery old = BY_SLOT.get(slot);
		if (old != null && old.level == level && old.key.equals(key)) return;
		if (old != null && old.level == level) {
			old.take();
		} else {
			sweep(level, geo);     // first scene in this slot since the server started: clear anything left from a crash
		}
		Scenery s = new Scenery(level, key);
		List<Backdrop.Block> blocks = new ArrayList<>(Backdrop.build(theme, geo.width(), geo.height(), seed));
		blocks.addAll(Backdrop.boardLights(geo.width(), geo.height()));
		for (Backdrop.Block b : blocks) {
			BlockPos p = new BlockPos(geo.left() + b.x(), geo.bottom() + b.y(), geo.z() + b.z());
			BlockState state = Looks.of(b.deco());
			level.setBlock(p, state, FLAGS);
			s.placed.add(p);
		}
		BY_SLOT.put(slot, s);
	}

	/** Takes the slot's scene down. */
	public static synchronized void clear(ServerLevel level, int slot) {
		Scenery old = BY_SLOT.remove(slot);
		if (old != null && old.level == level) old.take();
	}

	private void take() {
		BlockState air = Blocks.AIR.defaultBlockState();
		for (BlockPos p : placed) level.setBlock(p, air, FLAGS);
		placed.clear();
	}

	/** Clears the whole space a scene in this slot could ever use. */
	private static void sweep(ServerLevel level, BoardGeometry geo) {
		BlockState air = Blocks.AIR.defaultBlockState();
		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		for (int x = -Backdrop.SIDE; x < SWEEP_WIDTH + Backdrop.SIDE; x++) {
			for (int y = -Backdrop.BELOW; y < SWEEP_HEIGHT + Backdrop.ABOVE; y++) {
				for (int z = Backdrop.BACK; z <= 1; z++) {
					if (z > Backdrop.NEAREST && z != 1) continue;     // never the board's own layer or the gap behind it
					p.set(geo.left() + x, geo.bottom() + y, geo.z() + z);
					if (!level.getBlockState(p).isAir()) level.setBlock(p, air, FLAGS);
				}
			}
		}
	}

	/** Sends the player the server's block and sky light for every chunk the board and its scene touch. */
	public static void sendLight(ServerLevel level, BoardGeometry geo, ServerPlayer player) {
		if (player == null) return;
		int x0 = (geo.left() - Backdrop.SIDE) >> 4, x1 = (geo.left() + geo.width() + Backdrop.SIDE) >> 4;
		int z0 = (geo.z() + Backdrop.BACK) >> 4, z1 = (geo.z() + 2) >> 4;
		for (int cx = x0; cx <= x1; cx++) {
			for (int cz = z0; cz <= z1; cz++) {
				player.connection.send(new ClientboundLightUpdatePacket(new ChunkPos(cx, cz),
						level.getChunkSource().getLightEngine(), null, null));
			}
		}
	}

	/** How many blocks the slot's scene has (for the smoke test). */
	public static synchronized int blocksIn(int slot) {
		Scenery s = BY_SLOT.get(slot);
		return s == null ? 0 : s.placed.size();
	}
}
