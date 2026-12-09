package com.zacmods.goldgrabber.fabric.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;

/**
 * The orbiting camera, like the N64 board view. The player is a spectator, so the camera simply moves
 * the player's own body every frame (the trick Light vs. Blight's commander view uses). Orbit and
 * zoom glide toward their targets, which also keeps every step small enough for the server.
 */
public final class BoardCamera {
	private static final double MAX_YAW = 75;
	private static final double MIN_PITCH = -25;
	private static final double MAX_PITCH = 60;
	private static final double MIN_ZOOM = 0.45;
	private static final double MAX_ZOOM = 2.5;
	private static final double DEFAULT_PITCH = 8;

	private static double targetYaw, targetPitch = DEFAULT_PITCH, targetZoom = 1;
	private static double yaw, pitch = DEFAULT_PITCH, zoom = 1;
	private static long lastMs;

	private BoardCamera() {
	}

	public static void reset() {
		targetYaw = 0;
		targetPitch = DEFAULT_PITCH;
		targetZoom = 1;
	}

	public static void snapToTarget() {
		yaw = targetYaw;
		pitch = targetPitch;
		zoom = targetZoom;
	}

	public static void orbit(double dYaw, double dPitch) {
		targetYaw = Math.clamp(targetYaw + dYaw, -MAX_YAW, MAX_YAW);
		targetPitch = Math.clamp(targetPitch + dPitch, MIN_PITCH, MAX_PITCH);
	}

	public static void zoom(double scroll) {
		targetZoom = Math.clamp(targetZoom * Math.pow(0.88, scroll), MIN_ZOOM, MAX_ZOOM);
	}

	/** Distance at which the whole board fits on screen, with room for the bar at the bottom. */
	private static double fitDistance(Minecraft mc) {
		double vfov = Math.toRadians(mc.options.fov().get());
		double tanHalf = Math.tan(vfov / 2);
		double aspect = Math.max(0.5, mc.getWindow().getWidth() / (double) Math.max(1, mc.getWindow().getHeight()));
		double byHeight = (ClientBoard.height / 2.0 + 1.5) / tanHalf;
		double byWidth = (ClientBoard.width / 2.0 + 1.0) / (tanHalf * aspect);
		return Math.max(byHeight, byWidth);
	}

	/** Called every frame while the board screen is up. */
	public static void apply(Minecraft mc) {
		LocalPlayer player = mc.player;
		if (player == null || !ClientBoard.active) return;
		long now = Util.getMillis();
		double dt = lastMs == 0 ? 0.016 : Math.min(0.1, (now - lastMs) / 1000.0);
		lastMs = now;
		double k = 1 - Math.exp(-dt * 9);
		yaw += (targetYaw - yaw) * k;
		pitch += (targetPitch - pitch) * k;
		zoom += (targetZoom - zoom) * k;

		Vec3 center = new Vec3(ClientBoard.cx, ClientBoard.cy, ClientBoard.cz);
		double dist = fitDistance(mc) * zoom;
		double ry = Math.toRadians(yaw), rp = Math.toRadians(pitch);
		Vec3 eye = center.add(Math.sin(ry) * Math.cos(rp) * dist, Math.sin(rp) * dist, Math.cos(ry) * Math.cos(rp) * dist);
		Vec3 d = center.subtract(eye);
		float lookYaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
		float lookPitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));

		player.setDeltaMovement(Vec3.ZERO);
		player.setPos(eye.x, eye.y - player.getEyeHeight(), eye.z);
		player.setYRot(lookYaw);
		player.setXRot(lookPitch);
		player.setYHeadRot(lookYaw);
		player.setOldPosAndRot();
	}
}
