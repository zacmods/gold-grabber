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
 * The arcade cabinet's screen: one world at a time, its levels in two columns. Cleared levels are
 * ticked, the next one is open, the rest are locked until you get there. Creative players can pick
 * any level. It opens on the world you're up to.
 */
public final class LevelSelectScreen extends Screen {
	private static final int ROW = 22;
	private static final int GAP = 8;
	private static final int GOLD = 0xFFFFD23F;
	private static final int TEXT = 0xFFFFFFFF;
	private static final int DIM = 0xFFA0A0A0;

	private final List<String> cleared;
	private final List<BuiltInLevels.World> worlds = BuiltInLevels.worlds();
	private int page;
	private int top;

	public LevelSelectScreen(List<String> cleared) {
		super(Component.literal("Gold Grabber"));
		this.cleared = cleared;
		// Start on the world holding the first level not yet cleared.
		page = worlds.size() - 1;
		for (int w = 0; w < worlds.size(); w++) {
			if (!cleared.containsAll(worlds.get(w).names())) {
				page = w;
				break;
			}
		}
	}

	@Override
	protected void init() {
		BuiltInLevels.World world = worlds.get(page);
		List<Level> levels = BuiltInLevels.all();
		boolean creative = Minecraft.getInstance().player != null && Minecraft.getInstance().player.isCreative();
		// Two columns for a short world, three for a long one.
		int columns = world.count() > 12 ? 3 : 2;
		int buttonWidth = columns == 3 ? 132 : 170;
		int perColumn = (world.count() + columns - 1) / columns;
		int left = width / 2 - (columns * buttonWidth + (columns - 1) * GAP) / 2;
		top = Math.max(52, height / 2 - (perColumn * ROW) / 2 - 6);
		for (int k = 0; k < world.count(); k++) {
			int i = world.first() + k;
			Level lv = levels.get(i);
			boolean done = cleared.contains(lv.name());
			boolean open = creative || BuiltInLevels.unlocked(i, cleared);
			String label = (done ? "✔ " : open ? "" : "✖ ") + (k + 1) + ". " + lv.title();
			Button b = Button.builder(Component.literal(label), btn -> pick(i))
					.bounds(left + (k / perColumn) * (buttonWidth + GAP), top + (k % perColumn) * ROW, buttonWidth, 20)
					.build();
			b.active = open;
			addRenderableWidget(b);
		}
		int bottom = top + perColumn * ROW + 8;
		Button prev = Button.builder(Component.literal("< World " + page), btn -> turn(-1))
				.bounds(width / 2 - 160, bottom, 100, 20).build();
		if (page > 0) addRenderableWidget(prev);
		addRenderableWidget(Button.builder(Component.literal("Close"), btn -> onClose())
				.bounds(width / 2 - 50, bottom, 100, 20).build());
		Button next = Button.builder(Component.literal("World " + (page + 2) + " >"), btn -> turn(1))
				.bounds(width / 2 + 60, bottom, 100, 20).build();
		if (page < worlds.size() - 1) addRenderableWidget(next);
	}

	private void turn(int by) {
		LevelSelectScreen other = new LevelSelectScreen(cleared);
		other.page = Math.max(0, Math.min(worlds.size() - 1, page + by));
		Minecraft.getInstance().gui.setScreen(other);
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
		BuiltInLevels.World world = worlds.get(page);
		graphics.centeredText(font, Component.literal("GOLD GRABBER"), width / 2, top - 42, GOLD);
		long done = world.names().stream().filter(cleared::contains).count();
		graphics.centeredText(font, Component.literal("World " + world.number() + ": " + world.title()),
				width / 2, top - 28, TEXT);
		graphics.centeredText(font, Component.literal(done + " of " + world.count() + " cleared"),
				width / 2, top - 16, done == world.count() ? GOLD : DIM);
		graphics.centeredText(font, Component.literal("Clear a level to open the next one."),
				width / 2, height - 14, DIM);
	}
}
