package com.zacmods.goldgrabber.core;

/**
 * Devices lying on the board. Walk over one with empty hands to pick it up; you carry one at a
 * time, and using it uses it up. Guards ignore them.
 */
public enum Item {
    /**
     * The jackhammer: digs one stone cell (or cobblestone) the way the shovel digs dirt, down to
     * your left or right. The hole fills back in like any other.
     */
    PICKAXE('P'),
    /**
     * A small bomb: tossed into the cell in front of you, where it drops to the ground and goes off
     * after a short fuse. The blast opens every dirt cell around it (they fill back in), destroys
     * cobblestone, and kills anyone caught in it, you included. Stone shrugs it off.
     */
    TNT('T'),
    /**
     * A rock pile: dropped into the cell in front of you, it falls to the ground and stays there as
     * a wall, or as a block to walk on. Dropped into an open hole, it plugs the hole. Only TNT
     * or a pickaxe gets rid of it.
     */
    COBBLESTONE('C'),
    /**
     * A snare: laid in the cell in front of you, it drops to the ground and waits. The first guard
     * to walk (or fall) into it hangs there for a while: harmless, and you can walk right through
     * him, but other guards can't get past. A guard carrying gold drops it.
     */
    COBWEB('W'),
    /**
     * Big TNT (TNT with redstone): like TNT, with a longer fuse and a bigger blast, five cells
     * across. It breaks dirt, stone and cobblestone for good: nothing grows back.
     */
    BIG_TNT('B'),
    /**
     * A splash potion of slowness: thrown along your row, it freezes the first guard it reaches
     * (within four cells, or just below your row where there's a gap) for a while. A frozen guard is harmless and solid: nobody can pass him,
     * but you (and other guards) can stand on him.
     */
    SLOWNESS('G'),
    /**
     * A honey block: laid in the cell in front, it drops to the ground and stays. Everyone moving
     * through honey (you too) goes at a third of their speed, and a guard in a hole with honey in
     * it can't climb out, so he's still there when it fills in.
     */
    HONEY('Y');

    public final char symbol;

    Item(char symbol) {
        this.symbol = symbol;
    }

    public static Item bySymbol(char c) {
        for (Item i : values()) if (i.symbol == c) return i;
        return null;
    }
}
