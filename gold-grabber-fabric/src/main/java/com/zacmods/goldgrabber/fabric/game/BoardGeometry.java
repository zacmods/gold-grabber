package com.zacmods.goldgrabber.fabric.game;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * Maps board coordinates (x to the right, y down from the top row) onto the world. The board stands
 * upright in the x/y plane at {@code z}, facing south (+z), where the camera starts.
 */
public record BoardGeometry(int left, int bottom, int z, int width, int height) {

	public BlockPos cell(int x, int y) {
		return new BlockPos(left + x, bottom + (height - 1 - y), z);
	}

	/** World x of an actor whose position is {@code tx} tiles (tile centers are whole numbers). */
	public double worldX(double tx) {
		return left + tx + 0.5;
	}

	/** World y of an actor's feet: the bottom of the cell it stands in. */
	public double worldY(double ty) {
		return bottom + (height - 1 - ty);
	}

	public double worldZ() {
		return z + 0.5;
	}

	public Vec3 center() {
		return new Vec3(left + width / 2.0, bottom + height / 2.0, z + 0.5);
	}

	public boolean contains(BlockPos p) {
		return p.getZ() == z && p.getX() >= left && p.getX() < left + width
				&& p.getY() >= bottom && p.getY() < bottom + height;
	}
}
