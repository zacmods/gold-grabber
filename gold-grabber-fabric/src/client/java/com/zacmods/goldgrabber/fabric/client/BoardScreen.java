package com.zacmods.goldgrabber.fabric.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.zacmods.goldgrabber.core.Move;
import com.zacmods.goldgrabber.core.TextWrap;
import com.zacmods.goldgrabber.fabric.net.Net;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import java.util.ArrayList;
import java.util.List;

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
	private static final int PIECE_GAP = 16;
	/** The keys, packed into as many lines as the screen needs. */
	private static final List<String> HELP = List.of("Arrows/WASD move", "Z/X dig", "Space use", "drag look",
			"scroll zoom", "C view", "R restart", "N next", "+/- speed", "M motion", "Esc leave");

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
		int max = Math.max(60, width - 16);

		// The bottom bar: level, gold and held item (wrapping if the screen is narrow), then the keys.
		List<String> pieces = new ArrayList<>();
		List<Integer> colours = new ArrayList<>();
		String speed = null;
		if (hud != null) {
			pieces.add("Level " + hud.levelNumber() + "/" + hud.levelCount() + "  " + hud.levelName());
			colours.add(TEXT);
			pieces.add("Gold left: " + hud.goldLeft());
			colours.add(GOLD);
			if (!hud.held().isEmpty()) {
				pieces.add("Holding: " + hud.held() + " (Space)");
				colours.add(TEXT);
			}
			speed = "Speed " + hud.speed() + "%";
		}
		List<List<Integer>> rows = new ArrayList<>();
		int x = 0;
		for (int i = 0; i < pieces.size(); i++) {
			int w = font.width(pieces.get(i));
			if (rows.isEmpty() || (x > 0 && x + PIECE_GAP + w > max)) {
				rows.add(new ArrayList<>());
				x = 0;
			}
			x += (x > 0 ? PIECE_GAP : 0) + w;
			rows.get(rows.size() - 1).add(i);
		}
		boolean speedOnFirstRow = speed != null && !rows.isEmpty()
				&& rowWidth(pieces, rows.get(0)) + PIECE_GAP + font.width(speed) <= max;
		if (speed != null && !speedOnFirstRow) {
			pieces.add(speed);
			colours.add(TEXT);
			rows.add(new ArrayList<>(List.of(pieces.size() - 1)));
		}

		String helpText = Util.getMillis() - leaveArmedAt < LEAVE_WINDOW_MS
				? "Press Esc again to leave the board" : null;
		List<String> help = helpText != null ? List.of(helpText) : TextWrap.pack(HELP, "   ", max, font::width);

		int barHeight = 4 + rows.size() * 11 + help.size() * 10 + 2;
		int barTop = height - barHeight;
		graphics.fill(0, barTop, width, height, BAR);
		int y = barTop + 4;
		for (List<Integer> row : rows) {
			int rx = 8;
			for (int i : row) {
				graphics.text(font, pieces.get(i), rx, y, colours.get(i), true);
				rx += font.width(pieces.get(i)) + PIECE_GAP;
			}
			y += 11;
		}
		if (speedOnFirstRow) graphics.text(font, speed, width - font.width(speed) - 8, barTop + 4, TEXT, true);
		for (String line : help) {
			graphics.text(font, line, 8, y, DIM, false);
			y += 10;
		}

		// Messages at the top (the level's hint, "Cleared!", ...), wrapped to the screen.
		int top = 8;
		if (hud != null && !hud.status().isEmpty()) {
			for (String line : TextWrap.wrap(hud.status(), Math.min(max, 420), font::width)) {
				graphics.text(font, line, (width - font.width(line)) / 2, top, GOLD, true);
				top += 11;
			}
		}
		if (Util.getMillis() - motionShownAt < LEAVE_WINDOW_MS) {
			String motion = "Motion: " + ClientBoard.motion.label;
			graphics.text(font, motion, (width - font.width(motion)) / 2, top + 3, TEXT, true);
		}
	}

	private int rowWidth(List<String> pieces, List<Integer> row) {
		int w = 0;
		for (int i : row) w += (w > 0 ? PIECE_GAP : 0) + font.width(pieces.get(i));
		return w;
	}

}
