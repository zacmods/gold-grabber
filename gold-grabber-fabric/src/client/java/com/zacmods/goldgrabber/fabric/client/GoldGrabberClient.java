package com.zacmods.goldgrabber.fabric.client;

import com.zacmods.goldgrabber.fabric.net.Net;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;

/** Runs on the client only: enters and leaves the board view when the server says so. */
public class GoldGrabberClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(Net.ViewPayload.TYPE, (payload, context) -> {
			Minecraft mc = context.client();
			if (payload.active()) {
				boolean wasActive = ClientBoard.active;
				ClientBoard.begin(payload.cx(), payload.cy(), payload.cz(), payload.width(), payload.height());
				if (!wasActive) BoardCamera.reset();
				if (!(mc.gui.screen() instanceof BoardScreen)) mc.gui.setScreen(new BoardScreen());
				mc.options.hideGui = true;
			} else {
				stop(mc);
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(Net.HudPayload.TYPE, (payload, context) -> ClientBoard.hud = payload);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> stop(client));
		ClientTickEvents.END_CLIENT_TICK.register(GoldGrabberClient::tick);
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
		mc.options.hideGui = false;
	}
}
