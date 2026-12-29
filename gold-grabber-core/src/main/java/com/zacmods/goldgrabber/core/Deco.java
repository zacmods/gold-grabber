package com.zacmods.goldgrabber.core;

/**
 * The Minecraft blocks the board's look and its backdrops are made of. The names match vanilla block
 * ids (an {@code _X} ending means a log or beam lying along x, {@code _HANGING} a lantern hung from
 * above, {@code _LIT} a lamp turned on). The mod maps each one to a block state; previews map it to a
 * texture.
 */
public enum Deco {
    // Invisible light blocks: the number is the light level.
    LIGHT_2, LIGHT_3, LIGHT_4, LIGHT_6, LIGHT_15,
    STONE, DIRT, GRASS_BLOCK, COARSE_DIRT, ROOTED_DIRT, PODZOL, PACKED_MUD, ANDESITE, DIORITE, GRANITE,
    SNOW_BLOCK, SOUL_SOIL, COAL_ORE, IRON_ORE, COPPER_ORE, DEEPSLATE_COAL_ORE, DEEPSLATE_IRON_ORE,
    DEEPSLATE_COPPER_ORE, DEEPSLATE_DIAMOND_ORE, DEEPSLATE_LAPIS_ORE, STONE_BRICKS, MOSSY_STONE_BRICKS,
    CRACKED_STONE_BRICKS, BOOKSHELF, END_PORTAL_FRAME, SCULK, DEEPSLATE, DEEPSLATE_BRICKS, DEEPSLATE_TILES,
    CRACKED_DEEPSLATE_BRICKS, POLISHED_DEEPSLATE, CHISELED_DEEPSLATE, REINFORCED_DEEPSLATE, TUFF,
    TUFF_BRICKS, CHISELED_TUFF, POLISHED_TUFF, CHISELED_TUFF_BRICKS, CUT_COPPER, EXPOSED_CUT_COPPER,
    WEATHERED_CUT_COPPER, OXIDIZED_CUT_COPPER, COPPER_GRATE, OXIDIZED_COPPER_GRATE, COPPER_BULB_LIT,
    OAK_LOG, OAK_LOG_X, OAK_PLANKS, OAK_LEAVES, OAK_FENCE, BIRCH_LOG, BIRCH_LEAVES, BIRCH_PLANKS,
    DARK_OAK_LOG, DARK_OAK_LOG_X, DARK_OAK_PLANKS, SHORT_GRASS, FERN, POPPY, DANDELION, ALLIUM,
    CORNFLOWER, OXEYE_DAISY, AZURE_BLUET, PINK_PETALS, BEE_NEST, LANTERN_HANGING, SOUL_LANTERN, IRON_CHAIN,
    RAIL, GLASS;

    /** Light level given off (0 for most blocks). */
    public int light() {
        return switch (this) {
            case LIGHT_2 -> 2;
            case LIGHT_3 -> 3;
            case LIGHT_4 -> 4;
            case LIGHT_6 -> 6;
            case LIGHT_15, LANTERN_HANGING, COPPER_BULB_LIT -> 15;
            case SOUL_LANTERN -> 10;
            case END_PORTAL_FRAME -> 1;
            default -> 0;
        };
    }

    /** Small plants, lamps, fittings and invisible lights: they don't fill their block. */
    public boolean thin() {
        return switch (this) {
            case LIGHT_2, LIGHT_3, LIGHT_4, LIGHT_6, LIGHT_15, OAK_FENCE, SHORT_GRASS, FERN, POPPY, DANDELION, ALLIUM, CORNFLOWER,
                 OXEYE_DAISY, AZURE_BLUET, PINK_PETALS, LANTERN_HANGING, SOUL_LANTERN,
                 IRON_CHAIN, RAIL, END_PORTAL_FRAME, GLASS -> true;
            default -> false;
        };
    }
}
