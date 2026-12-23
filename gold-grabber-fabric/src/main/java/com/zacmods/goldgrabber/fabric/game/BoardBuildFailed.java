package com.zacmods.goldgrabber.fabric.game;

import java.nio.file.Path;
import java.security.CodeSource;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModOrigin;
import net.minecraft.network.chat.Component;

/**
 * Building a board in the world threw. So far that has always been another mod: TACZ, for one, hooks
 * the creation of every player-shaped entity and assumes it's a real player, so the board's
 * mannequins crash it. The board is cleaned up and the player told, instead of being disconnected
 * with "Network Protocol Error".
 */
public final class BoardBuildFailed extends RuntimeException {
	/** Packages that aren't "another mod": the game, the loader, the JDK and Gold Grabber itself. */
	private static final String[] NOT_A_MOD = {"java.", "javax.", "jdk.", "sun.", "com.sun.", "net.minecraft.",
			"com.mojang.", "net.fabricmc.", "org.spongepowered.", "com.llamalad7.", "com.zacmods.goldgrabber."};

	BoardBuildFailed(Throwable cause) {
		super("building the board failed", cause);
	}

	/** What to tell the player. */
	public Component explain() {
		String who = culprit(getCause());
		String start = "Gold Grabber couldn't start this board";
		if (who == null) {
			return Component.literal(start + ": something went wrong while building it. The details are in the game log.");
		}
		return Component.literal(start + ": another mod, " + who + ", crashed while the board's runner and guards"
				+ " were being made. Turn that mod off to play Gold Grabber. The details are in the game log.");
	}

	/**
	 * The first frame in the stack trace (causes included) that belongs to some other mod: that mod's
	 * name if the loader can tell, else the first three parts of its package. Null if there's none.
	 */
	public static String culprit(Throwable t) {
		for (Throwable c = t; c != null; c = c.getCause() == c ? null : c.getCause()) {
			for (StackTraceElement frame : c.getStackTrace()) {
				String cls = frame.getClassName();
				if (notAMod(cls)) continue;
				String name = modName(cls);
				if (name != null) return name;
				String[] parts = cls.split("\\.");
				return parts.length > 3 ? String.join(".", parts[0], parts[1], parts[2]) : cls;
			}
		}
		return null;
	}

	private static boolean notAMod(String cls) {
		for (String p : NOT_A_MOD) {
			if (cls.startsWith(p)) return true;
		}
		return false;
	}

	/** The name of the mod whose jar holds this class, or null. */
	private static String modName(String cls) {
		try {
			Class<?> k = Class.forName(cls, false, BoardBuildFailed.class.getClassLoader());
			CodeSource src = k.getProtectionDomain().getCodeSource();
			if (src == null || src.getLocation() == null) return null;
			String where = src.getLocation().toString().replace("%20", " ");
			for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
				if (mod.getOrigin().getKind() != ModOrigin.Kind.PATH) continue;
				for (Path p : mod.getOrigin().getPaths()) {
					Path file = p.getFileName();
					if (file != null && file.toString().endsWith(".jar") && where.contains(file.toString())) {
						return mod.getMetadata().getName();
					}
				}
			}
		} catch (Throwable ignored) {
			// Any trouble here just means falling back to the package name.
		}
		return null;
	}
}
