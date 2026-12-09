package com.zacmods.goldgrabber.fabric.client;

import com.zacmods.goldgrabber.core.BuiltInLevels;
import com.zacmods.goldgrabber.core.Level;
import com.zacmods.goldgrabber.fabric.net.Net;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * The arcade cabinet's screen: World 1's levels in two columns. Cleared levels are ticked, the next
 * one is open, the rest are locked until you get there. Creative players can pick any level.
 */
public final class LevelSelectScreen extends Screen {
	private static final int BUTTON_WIDTH = 170;
	private static final int ROW = 22;
	private static final int GAP = 8;
	private static final int GOLD = 0xFFFFD23F;
	private static final int TEXT = 0xFFFFFFFF;
	private static final int DIM = 0xFFA0A0A0;

	private final List<String> cleared;
	private int top;

	public LevelSelectScreen(List<String> cleared) {
		super(Component.literal("Gold Grabber"));
		this.cleared = cleared;
	}

	@Override
	protected void init() {
		List<Level> levels = BuiltInLevels.all();
		boolean creative = Minecraft.getInstance().player != null && Minecraft.getInstance().player.isCreative();
		int perColumn = (levels.size() + 1) / 2;
		int left = width / 2 - BUTTON_WIDTH - GAP / 2;
		top = Math.max(44, height / 2 - (perColumn * ROW) / 2 - 6);
		for (int i = 0; i < levels.size(); i++) {
			Level lv = levels.get(i);
			boolean done = cleared.contains(lv.name());
			boolean open = creative || BuiltInLevels.unlocked(i, cleared);
			String label = (done ? "✔ " : open ? "" : "✖ ") + (i + 1) + ". " + lv.title();
			int index = i;
			Button b = Button.builder(Component.literal(label), btn -> pick(index))
					.bounds(left + (i / perColumn) * (BUTTON_WIDTH + GAP), top + (i % perColumn) * ROW, BUTTON_WIDTH, 20)
					.build();
			b.active = open;
			addRenderableWidget(b);
		}
		addRenderableWidget(Button.builder(Component.literal("Close"), btn -> onClose())
				.bounds(width / 2 - 50, top + perColumn * ROW + 8, 100, 20).build());
	}

	private void pick(int index) {
		if (ClientPlayNetworking.canSend(Net.PlayPayload.TYPE)) {
			ClientPlayNetworking.send(new Net.PlayPayload(index));
		}
		onClose();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		graphics.centeredText(font, Component.literal("GOLD GRABBER"), width / 2, top - 34, GOLD);
		int total = BuiltInLevels.all().size();
		long done = BuiltInLevels.NAMES.stream().filter(cleared::contains).count();
		graphics.centeredText(font, Component.literal("World 1  ·  " + done + " of " + total + " cleared"),
				width / 2, top - 20, done == total ? GOLD : TEXT);
		graphics.centeredText(font, Component.literal("Clear a level to open the next one."),
				width / 2, height - 14, DIM);
	}
}
