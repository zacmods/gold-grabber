package com.zacmods.goldgrabber.fabric.game;

import net.minecraft.core.PositionAndRotation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.InterpolationTracker;
import net.minecraft.world.entity.PositionPath;
import net.minecraft.world.phys.Vec3;

/**
 * Board characters hop from tile to tile, like the 8-bit originals, instead of gliding. Normally the
 * client smooths every position update over a few ticks; in the Gold Grabber arena this jumps
 * straight to the new spot. Anywhere else it does exactly what the normal handler does.
 */
public final class SnapInterpolation implements InterpolationHandler {
	private final Entity entity;
	private final InterpolationHandler normal;

	public SnapInterpolation(Entity entity, InterpolationHandler normal) {
		this.entity = entity;
		this.normal = normal;
	}

	private boolean snapping() {
		var level = entity.level();
		return level != null && level.isClientSide() && level.dimension().equals(Arena.SPACE);
	}

	@Override
	public boolean interpolateTo(PositionPath path, float yRot, float xRot, boolean flag) {
		if (!snapping()) return normal.interpolateTo(path, yRot, xRot, flag);
		normal.cancel();
		// A turn-only update (the server sends these when only the facing changes) has no path.
		Vec3 end = path != null ? path.endPosition() : entity.position();
		entity.snapTo(end, yRot, xRot);
		return true;
	}

	@Override
	public void interpolate() {
		if (!snapping()) normal.interpolate();
	}

	@Override
	public boolean hasActiveInterpolation() {
		return !snapping() && normal.hasActiveInterpolation();
	}

	@Override
	public PositionAndRotation target() {
		return normal.target();
	}

	@Override
	public void applyPredictedMovement(Vec3 movement) {
		normal.applyPredictedMovement(movement);
	}

	@Override
	public void cancel() {
		normal.cancel();
	}

	@Override
	public InterpolationTracker interpolationTracker() {
		return normal.interpolationTracker();
	}
}
