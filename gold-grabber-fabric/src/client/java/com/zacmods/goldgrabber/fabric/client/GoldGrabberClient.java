package com.zacmods.goldgrabber.fabric.client;

import com.zacmods.goldgrabber.fabric.net.Net;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import com.zacmods.goldgrabber.fabric.game.BoardInterpolation;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

/** Runs on the client only: enters and leaves the board view when the server says so. */
public class GoldGrabberClient implements ClientModInitializer {
	/** Blocks to lower a hanging half-size character so its hands are at the bar. */
	private static final double HANG_DROP = 0.25;

	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(Net.ViewPayload.TYPE, (payload, context) -> {
			Minecraft mc = context.client();
			if (payload.active()) {
				boolean wasActive = ClientBoard.active;
				ClientBoard.begin(payload.cx(), payload.cy(), payload.cz(), payload.width(), payload.height());
				if (!wasActive) BoardCamera.reset();
				if (!(mc.gui.screen() instanceof BoardScreen)) mc.gui.setScreen(new BoardScreen());
			} else {
				stop(mc);
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(Net.ArcadePayload.TYPE,
				(payload, context) -> context.client().gui.setScreen(new LevelSelectScreen(payload.cleared())));
		ClientPlayNetworking.registerGlobalReceiver(Net.HudPayload.TYPE, (payload, context) -> ClientBoard.hud = payload);
		ClientPlayNetworking.registerGlobalReceiver(Net.ActorsPayload.TYPE, (payload, context) -> moveActors(context.client(), payload));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> stop(client));
		ClientTickEvents.END_CLIENT_TICK.register(GoldGrabberClient::tick);
	}

	/** Hand each character's new position to its handler, rounded to the chosen motion style. */
	private static void moveActors(Minecraft mc, Net.ActorsPayload payload) {
		if (mc.level == null) return;
		MotionStyle style = ClientBoard.motion;
		for (Net.ActorPos a : payload.actors()) {
			Entity e = mc.level.getEntity(a.id());
			if (e != null && e.getInterpolation() instanceof BoardInterpolation board) {
				// Hanging: drop the body a little so the raised hands meet the bar at the top of the cell.
				double y = style.roundY(a.y()) - (a.pose() == Net.ActorPos.POSE_HANG ? HANG_DROP : 0);
				board.drive(style.roundX(a.x()), y, a.z(), a.yaw());
				ClientBoard.poses.put(a.id(), a.pose());
			}
		}
	}

	private static void tick(Minecraft mc) {
		if (!ClientBoard.active || mc.player == null) return;
		// Keep the board screen up: it is what reads the keys while playing.
		if (mc.gui.screen() == null) mc.gui.setScreen(new BoardScreen());
	}

	private static void stop(Minecraft mc) {
		if (!ClientBoard.active) return;
		ClientBoard.end();
		if (mc.gui.screen() instanceof BoardScreen) mc.gui.setScreen(null);
	}
}
