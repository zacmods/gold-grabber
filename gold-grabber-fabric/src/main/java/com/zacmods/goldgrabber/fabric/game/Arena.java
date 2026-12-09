package com.zacmods.goldgrabber.fabric.game;

import com.zacmods.goldgrabber.fabric.GoldGrabber;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/**
 * The "space" dimension where boards float: empty void, nothing generated (see
 * data/goldgrabber/dimension/space.json). Each player gets their own slot along the x axis, far
 * enough apart that boards never see each other.
 */
public final class Arena {
	public static final ResourceKey<Level> SPACE = ResourceKey.create(Registries.DIMENSION, GoldGrabber.id("space"));

	/** World y of the bottom row of every board. */
	public static final int BOARD_BOTTOM_Y = 96;
	/** Blocks between neighbouring boards' left edges. */
	public static final int SLOT_SPACING = 96;

	private Arena() {
	}

	public static ServerLevel level(MinecraftServer server) {
		return server.getLevel(SPACE);
	}

	/** Left edge (world x) of a slot's board. */
	public static int slotX(int slot) {
		return slot * SLOT_SPACING;
	}
}
