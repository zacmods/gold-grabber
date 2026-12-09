package com.zacmods.goldgrabber.fabric.game;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Where a player was, and in which game mode, before entering a board; restored when they leave. */
public record ReturnPoint(ResourceKey<Level> dimension, Vec3 position, float yaw, float pitch, GameType gameMode) {
}
