package com.zacmods.goldgrabber.fabric.game;

import net.minecraft.core.PositionAndRotation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.InterpolationTracker;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PositionPath;
import net.minecraft.world.phys.Vec3;

/**
 * Lets the game, not Minecraft's usual smoothing, decide how board characters move on screen.
 *
 * <p>Every client tick Minecraft remembers where an entity was, then calls {@link #interpolate()},
 * and draws the movement between the two over that tick. Once the board starts sending positions
 * ({@link #drive}), this ignores the normal position updates and moves the character straight to
 * the board's position on each tick, so the client can choose how smooth or steppy that looks.
 * Until then (and for any mannequin that isn't on a board) it behaves exactly like the normal handler.
 */
public final class BoardInterpolation implements InterpolationHandler {
	private final Entity entity;
	private final InterpolationHandler normal;
	private boolean driven;
	private boolean pending;
	private double x, y, z;
	private float yaw;

	public BoardInterpolation(Entity entity, InterpolationHandler normal) {
		this.entity = entity;
		this.normal = normal;
	}

	/** Called by the client when the board says where this character is now. */
	public void drive(double x, double y, double z, float yaw) {
		if (!driven) normal.cancel();
		this.driven = true;
		this.pending = true;
		this.x = x;
		this.y = y;
		this.z = z;
		this.yaw = yaw;
	}

	@Override
	public boolean interpolateTo(PositionPath path, float yRot, float xRot, boolean flag) {
		if (driven) return true;     // the board's own updates are in charge
		return normal.interpolateTo(path, yRot, xRot, flag);
	}

	@Override
	public void interpolate() {
		if (!driven) {
			normal.interpolate();
			return;
		}
		if (!pending) return;
		pending = false;
		entity.setPos(x, y, z);
		entity.setYRot(yaw);
		if (entity instanceof LivingEntity living) {
			living.setYHeadRot(yaw);
			living.setYBodyRot(yaw);
		}
	}

	@Override
	public boolean hasActiveInterpolation() {
		return !driven && normal.hasActiveInterpolation();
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
