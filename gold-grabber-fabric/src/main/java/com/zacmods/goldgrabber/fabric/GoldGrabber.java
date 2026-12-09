package com.zacmods.goldgrabber.fabric;

import com.zacmods.goldgrabber.fabric.command.GoldGrabberCommands;
import com.zacmods.goldgrabber.fabric.block.ModBlocks;
import com.zacmods.goldgrabber.fabric.game.Progress;
import com.zacmods.goldgrabber.fabric.game.Sessions;
import com.zacmods.goldgrabber.fabric.net.Net;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Runs on both the client and the server when the mod loads. */
public class GoldGrabber implements ModInitializer {
	public static final String MOD_ID = "goldgrabber";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ModBlocks.initialize();
		Progress.initialize();
		Net.initialize();
		Sessions.initialize();
		GoldGrabberCommands.register();
		SmokeTest.registerIfEnabled();
		LOGGER.info("Gold Grabber loaded");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
