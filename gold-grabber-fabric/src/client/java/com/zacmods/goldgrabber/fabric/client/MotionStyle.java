package com.zacmods.goldgrabber.fabric.client;

/**
 * How the board's characters move on screen. The game underneath always runs the same; this only
 * rounds where the characters are drawn, then slides them there over one tick (1/20 s).
 * M cycles through these while playing.
 */
public enum MotionStyle {
	SMOOTH("Smooth", 0),
	QUARTER("Quarter steps", 4),
	HALF("Half steps", 2),
	TILE("Full tiles", 1);

	public final String label;
	/** Drawn positions per block; 0 = exact. */
	private final int perBlock;

	MotionStyle(String label, int perBlock) {
		this.label = label;
		this.perBlock = perBlock;
	}

	/** Round a horizontal world coordinate (tile centers sit at .5). */
	public double roundX(double x) {
		if (perBlock == 0) return x;
		return Math.round((x - 0.5) * perBlock) / (double) perBlock + 0.5;
	}

	/** Round a vertical world coordinate (feet sit on whole numbers at tile centers). */
	public double roundY(double y) {
		if (perBlock == 0) return y;
		return Math.round(y * perBlock) / (double) perBlock;
	}

	public MotionStyle next() {
		return values()[(ordinal() + 1) % values().length];
	}
}
