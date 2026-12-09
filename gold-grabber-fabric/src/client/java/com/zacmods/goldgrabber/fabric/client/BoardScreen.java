package com.zacmods.goldgrabber.fabric.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.zacmods.goldgrabber.core.Move;
import com.zacmods.goldgrabber.fabric.net.Net;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

/**
 * Up the whole time you're on a board. It's see-through (the world shows behind it) and it takes
 * every key and mouse move, so nothing else in Minecraft reacts while you play: no hotbar, no
 * spectator menu, no looking around with the mouse.
 *
 * <pre>
 *   Arrows / WASD   run and climb        Z or Q   dig left      X or E   dig right
 *   Mouse drag      look around the board          Scroll       zoom      C   reset view
 *   R  restart      N / B  next / previous level   + / -  speed      Esc twice  leave
 *   M  motion style (smooth, quarter steps, half steps, full tiles)
 * </pre>
 */
public class BoardScreen extends Screen {
	private static final int BAR = 0xB0101420;
	private static final int TEXT = 0xFFFFFFFF;
	private static final int DIM = 0xFFA8B0C8;
	private static final int GOLD = 0xFFF2C230;
	private static final long LEAVE_WINDOW_MS = 2500;

	private final boolean[] moveDown = new boolean[Move.values().length];
	private boolean dragging;
	private double lastX, lastY;
	private long leaveArmedAt;
	private long motionShownAt;

	public BoardScreen() {
		super(Component.literal("Gold Grabber"));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	// ------------------------------------------------------------------ keys

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key();
		Move m = moveFor(key);
		if (m != null) {
			if (m == Move.DIG_LEFT || m == Move.DIG_RIGHT || m == Move.USE) {
				send(Net.ControlPayload.MOVE, m.ordinal(), true);
			} else if (!moveDown[m.ordinal()]) {
				moveDown[m.ordinal()] = true;
				send(Net.ControlPayload.MOVE, m.ordinal(), true);
			}
			return true;
		}
		if (key == InputConstants.KEY_ESCAPE) {
			long now = Util.getMillis();
			if (now - leaveArmedAt < LEAVE_WINDOW_MS) {
				send(Net.ControlPayload.ACTION, Net.ControlPayload.LEAVE, true);
			} else {
				leaveArmedAt = now;
			}
		} else if (key == InputConstants.KEY_R) {
			action(Net.ControlPayload.RESTART);
		} else if (key == InputConstants.KEY_N) {
			action(Net.ControlPayload.NEXT);
		} else if (key == InputConstants.KEY_B) {
			action(Net.ControlPayload.PREVIOUS);
		} else if (key == InputConstants.KEY_EQUALS) {
			action(Net.ControlPayload.FASTER);
		} else if (key == InputConstants.KEY_MINUS) {
			action(Net.ControlPayload.SLOWER);
		} else if (key == InputConstants.KEY_C) {
			BoardCamera.reset();
		} else if (key == InputConstants.KEY_M) {
			ClientBoard.motion = ClientBoard.motion.next();
			motionShownAt = Util.getMillis();
		} else {
			return super.keyPressed(event);
		}
		return true;
	}

	@Override
	public boolean keyReleased(KeyEvent event) {
		Move m = moveFor(event.key());
		if (m != null && m != Move.DIG_LEFT && m != Move.DIG_RIGHT && m != Move.USE && moveDown[m.ordinal()]) {
			moveDown[m.ordinal()] = false;
			send(Net.ControlPayload.MOVE, m.ordinal(), false);
			return true;
		}
		return super.keyReleased(event);
	}

	private static Move moveFor(int key) {
		if (key == InputConstants.KEY_LEFT || key == InputConstants.KEY_A) return Move.LEFT;
		if (key == InputConstants.KEY_RIGHT || key == InputConstants.KEY_D) return Move.RIGHT;
		if (key == InputConstants.KEY_UP || key == InputConstants.KEY_W) return Move.UP;
		if (key == InputConstants.KEY_DOWN || key == InputConstants.KEY_S) return Move.DOWN;
		if (key == InputConstants.KEY_Z || key == InputConstants.KEY_Q) return Move.DIG_LEFT;
		if (key == InputConstants.KEY_X || key == InputConstants.KEY_E) return Move.DIG_RIGHT;
		if (key == InputConstants.KEY_SPACE || key == InputConstants.KEY_F) return Move.USE;
		return null;
	}

	private static void action(int code) {
		send(Net.ControlPayload.ACTION, code, true);
	}

	private static void send(int kind, int value, boolean pressed) {
		if (ClientPlayNetworking.canSend(Net.ControlPayload.TYPE)) {
			ClientPlayNetworking.send(new Net.ControlPayload(kind, value, pressed));
		}
	}

	@Override
	public void removed() {
		// Closing (or something else opening on top) must not leave the runner running.
		for (int i = 0; i < moveDown.length; i++) moveDown[i] = false;
		send(Net.ControlPayload.ACTION, Net.ControlPayload.RELEASE_ALL, true);
		super.removed();
	}

	// ------------------------------------------------------------------ mouse: look around

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		dragging = true;
		lastX = event.x();
		lastY = event.y();
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		dragging = false;
		return true;
	}

	@Override
	public void mouseMoved(double x, double y) {
		if (dragging) BoardCamera.orbit(-(x - lastX) * 0.5, (y - lastY) * 0.4);
		lastX = x;
		lastY = y;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		BoardCamera.zoom(scrollY);
		return true;
	}

	// ------------------------------------------------------------------ drawing

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		// Nothing: the board is the background.
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		BoardCamera.apply(Minecraft.getInstance());
		Net.HudPayload hud = ClientBoard.hud;
		int barTop = height - 26;
		graphics.fill(0, barTop, width, height, BAR);
		if (hud != null) {
			String left = "Level " + hud.levelNumber() + "/" + hud.levelCount() + "  " + hud.levelName();
			graphics.text(font, left, 8, barTop + 4, TEXT, true);
			String gold = "Gold left: " + hud.goldLeft();
			graphics.text(font, gold, 8 + font.width(left) + 16, barTop + 4, GOLD, true);
			if (!hud.held().isEmpty()) {
				String held = "Holding: " + hud.held() + " (Space)";
				graphics.text(font, held, 8 + font.width(left) + 16 + font.width(gold) + 16, barTop + 4, TEXT, true);
			}
			String speed = "Speed " + hud.speed() + "%";
			graphics.text(font, speed, width - font.width(speed) - 8, barTop + 4, TEXT, true);
			if (!hud.status().isEmpty()) {
				graphics.centeredText(font, Component.literal(hud.status()), width / 2, 12, GOLD);
			}
		}
		String help = Util.getMillis() - leaveArmedAt < LEAVE_WINDOW_MS
				? "Press Esc again to leave the board"
				: "Arrows/WASD move   Z/X dig   Space use   drag look   scroll zoom   C view   R restart   N next   +/- speed   M motion   Esc leave";
		if (Util.getMillis() - motionShownAt < LEAVE_WINDOW_MS) {
			graphics.centeredText(font, Component.literal("Motion: " + ClientBoard.motion.label), width / 2, 26, TEXT);
		}
		graphics.text(font, help, 8, barTop + 15, DIM, false);
	}
}
