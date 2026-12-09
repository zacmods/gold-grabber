package com.zacmods.goldgrabber.fabric.client;

import com.zacmods.goldgrabber.fabric.net.Net;

/** What the client knows about the board being played: where it is and what the bar shows. */
public final class ClientBoard {
	public static boolean active;
	public static double cx, cy, cz;
	public static int width, height;
	public static Net.HudPayload hud;
	/** Picked with M while playing; kept for the rest of the session. */
	public static MotionStyle motion = MotionStyle.SMOOTH;
	/** What each board character is doing (entity id to ActorPos pose), for drawing raised arms. */
	public static final java.util.Map<Integer, Integer> poses = new java.util.HashMap<>();

	private ClientBoard() {
	}

	static void begin(double x, double y, double z, int w, int h) {
		active = true;
		cx = x;
		cy = y;
		cz = z;
		width = w;
		height = h;
	}

	static void end() {
		active = false;
		hud = null;
		poses.clear();
	}
}
