package com.zacmods.goldgrabber.fabric.game;

import com.mojang.serialization.Codec;
import com.zacmods.goldgrabber.core.BuiltInLevels;
import com.zacmods.goldgrabber.fabric.GoldGrabber;
import com.zacmods.goldgrabber.fabric.net.Net;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Which levels each player has cleared, saved with the player (it survives death and restarts).
 * Level 1 is always open; each cleared level opens the next. Creative mode opens them all.
 */
public final class Progress {
	/** Names of the levels this player has cleared. */
	public static final AttachmentType<List<String>> CLEARED = AttachmentRegistry.create(
			GoldGrabber.id("cleared_levels"),
			builder -> builder.persistent(Codec.STRING.listOf()).copyOnDeath().initializer(List::of));

	private Progress() {
	}

	public static void initialize() {
		// Touching the field above registers the attachment.
	}

	public static List<String> cleared(ServerPlayer player) {
		List<String> list = player.getAttached(CLEARED);
		return list == null ? List.of() : list;
	}

	public static void markCleared(ServerPlayer player, String levelName) {
		List<String> now = cleared(player);
		if (now.contains(levelName)) return;
		List<String> next = new ArrayList<>(now);
		next.add(levelName);
		player.setAttached(CLEARED, List.copyOf(next));
	}

	public static boolean canPlay(ServerPlayer player, int index) {
		return player.isCreative() || BuiltInLevels.unlocked(index, cleared(player));
	}

	/** Show the level select (the arcade cabinet calls this). */
	public static void openLevelSelect(ServerPlayer player) {
		if (Sessions.of(player) != null) return;
		if (!ServerPlayNetworking.canSend(player, Net.ArcadePayload.TYPE)) {
			player.sendSystemMessage(Component.literal("Gold Grabber needs the mod installed on your game too."));
			return;
		}
		ServerPlayNetworking.send(player, new Net.ArcadePayload(cleared(player)));
	}

	/** The player picked a level on the level select. */
	public static void play(ServerPlayer player, int index) {
		if (index < 0 || index >= BuiltInLevels.all().size()) return;
		if (!canPlay(player, index)) {
			player.sendSystemMessage(Component.literal("Clear the level before it first."));
			return;
		}
		Component problem = Sessions.enter(player, index);
		if (problem != null) player.sendSystemMessage(problem);
	}
}
