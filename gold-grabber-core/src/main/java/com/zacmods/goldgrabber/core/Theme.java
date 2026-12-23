package com.zacmods.goldgrabber.core;

/**
 * How each world looks: the blocks its boards are built from and the scene behind them. Within a
 * world the rule never changes: one block you can dig, one you can't. Cobblestone is never used,
 * because a cobblestone block on a board is always a rock someone dropped.
 */
public enum Theme {
    //            dig (covered)      dig (open above)   solid
    TOPSOIL(Deco.DIRT, Deco.GRASS_BLOCK, Deco.STONE),
    MINESHAFT(Deco.COARSE_DIRT, Deco.COARSE_DIRT, Deco.ANDESITE),
    STRONGHOLD(Deco.PACKED_MUD, Deco.PACKED_MUD, Deco.STONE_BRICKS),
    ANCIENT_CITY(Deco.SOUL_SOIL, Deco.SOUL_SOIL, Deco.DEEPSLATE_BRICKS),
    HIVE(Deco.ROOTED_DIRT, Deco.GRASS_BLOCK, Deco.MOSSY_STONE_BRICKS),
    TRIAL_CHAMBERS(Deco.PACKED_MUD, Deco.PACKED_MUD, Deco.TUFF_BRICKS),
    WOODLAND_MANSION(Deco.DIRT, Deco.PODZOL, Deco.DARK_OAK_PLANKS);

    public final Deco dig;
    public final Deco digTop;
    public final Deco solid;

    Theme(Deco dig, Deco digTop, Deco solid) {
        this.dig = dig;
        this.digTop = digTop;
        this.solid = solid;
    }

    /**
     * The theme for a level: built-in level names start with their world ({@code w3-05-...} is World 3).
     * Anything else (your own levels, the regular set) uses Topsoil.
     */
    public static Theme forLevel(String name) {
        if (name != null && name.length() > 2 && name.charAt(0) == 'w') {
            int dash = name.indexOf('-');
            if (dash > 1) {
                try {
                    int world = Integer.parseInt(name.substring(1, dash));
                    if (world >= 1 && world <= values().length) return values()[world - 1];
                } catch (NumberFormatException ignored) {
                    // not a built-in name
                }
            }
        }
        return TOPSOIL;
    }
}
