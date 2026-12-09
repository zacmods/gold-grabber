package com.zacmods.goldgrabber.core;

/**
 * Static terrain of a board cell. Gold, holes and actors are tracked separately
 * by {@link BoardState}, so a cell's Tile never changes during play.
 */
public enum Tile {
    /** Open air. */
    EMPTY(' '),
    /** Diggable brick. Holes dug into it refill after a while. */
    BRICK('#'),
    /** Undiggable stone/concrete. */
    SOLID('@'),
    /** Climbable ladder. You can also stand on top of one. */
    LADDER('H'),
    /** Hand-over-hand bar. Actors hang from it and can drop off with DOWN. */
    BAR('-'),
    /** False brick: drawn like brick, but everything falls (and walks) through it. */
    TRAP('X'),
    /** Escape ladder: behaves as EMPTY until every piece of gold is collected. */
    HIDDEN_LADDER('S');

    public final char symbol;

    Tile(char symbol) {
        this.symbol = symbol;
    }
}
