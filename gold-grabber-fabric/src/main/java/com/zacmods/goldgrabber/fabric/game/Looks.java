package com.zacmods.goldgrabber.fabric.game;

import com.zacmods.goldgrabber.core.Deco;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The block state for each {@link Deco}. Everything that could change by itself is fixed here:
 * leaves are persistent (no decay) and copper is waxed (no weathering).
 */
public final class Looks {
	private Looks() {
	}

	public static BlockState of(Deco d) {
		return switch (d) {
			case LIGHT_2, LIGHT_3, LIGHT_4, LIGHT_6, LIGHT_15 -> Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, d.light());
			case STONE -> plain(Blocks.STONE);
			case DIRT -> plain(Blocks.DIRT);
			case GRASS_BLOCK -> plain(Blocks.GRASS_BLOCK);
			case COARSE_DIRT -> plain(Blocks.COARSE_DIRT);
			case ROOTED_DIRT -> plain(Blocks.ROOTED_DIRT);
			case PODZOL -> plain(Blocks.PODZOL);
			case PACKED_MUD -> plain(Blocks.PACKED_MUD);
			case ANDESITE -> plain(Blocks.ANDESITE);
			case DIORITE -> plain(Blocks.DIORITE);
			case GRANITE -> plain(Blocks.GRANITE);
			case SNOW_BLOCK -> plain(Blocks.SNOW_BLOCK);
			case SOUL_SOIL -> plain(Blocks.SOUL_SOIL);
			case COAL_ORE -> plain(Blocks.COAL_ORE);
			case IRON_ORE -> plain(Blocks.IRON_ORE);
			case COPPER_ORE -> plain(Blocks.COPPER_ORE);
			case DEEPSLATE_COAL_ORE -> plain(Blocks.DEEPSLATE_COAL_ORE);
			case DEEPSLATE_IRON_ORE -> plain(Blocks.DEEPSLATE_IRON_ORE);
			case DEEPSLATE_COPPER_ORE -> plain(Blocks.DEEPSLATE_COPPER_ORE);
			case DEEPSLATE_DIAMOND_ORE -> plain(Blocks.DEEPSLATE_DIAMOND_ORE);
			case DEEPSLATE_LAPIS_ORE -> plain(Blocks.DEEPSLATE_LAPIS_ORE);
			case STONE_BRICKS -> plain(Blocks.STONE_BRICKS);
			case MOSSY_STONE_BRICKS -> plain(Blocks.MOSSY_STONE_BRICKS);
			case CRACKED_STONE_BRICKS -> plain(Blocks.CRACKED_STONE_BRICKS);
			case BOOKSHELF -> plain(Blocks.BOOKSHELF);
			case END_PORTAL_FRAME -> Blocks.END_PORTAL_FRAME.defaultBlockState()
					.setValue(EndPortalFrameBlock.FACING, Direction.SOUTH)
					.setValue(EndPortalFrameBlock.HAS_EYE, true);
			case SCULK -> plain(Blocks.SCULK);
			case DEEPSLATE -> plain(Blocks.DEEPSLATE);
			case DEEPSLATE_BRICKS -> plain(Blocks.DEEPSLATE_BRICKS);
			case DEEPSLATE_TILES -> plain(Blocks.DEEPSLATE_TILES);
			case CRACKED_DEEPSLATE_BRICKS -> plain(Blocks.CRACKED_DEEPSLATE_BRICKS);
			case POLISHED_DEEPSLATE -> plain(Blocks.POLISHED_DEEPSLATE);
			case CHISELED_DEEPSLATE -> plain(Blocks.CHISELED_DEEPSLATE);
			case REINFORCED_DEEPSLATE -> plain(Blocks.REINFORCED_DEEPSLATE);
			case TUFF -> plain(Blocks.TUFF);
			case TUFF_BRICKS -> plain(Blocks.TUFF_BRICKS);
			case CHISELED_TUFF -> plain(Blocks.CHISELED_TUFF);
			case POLISHED_TUFF -> plain(Blocks.POLISHED_TUFF);
			case CHISELED_TUFF_BRICKS -> plain(Blocks.CHISELED_TUFF_BRICKS);
			case CUT_COPPER -> plain(Blocks.CUT_COPPER.waxed().unaffected());
			case EXPOSED_CUT_COPPER -> plain(Blocks.CUT_COPPER.waxed().exposed());
			case WEATHERED_CUT_COPPER -> plain(Blocks.CUT_COPPER.waxed().weathered());
			case OXIDIZED_CUT_COPPER -> plain(Blocks.CUT_COPPER.waxed().oxidized());
			case COPPER_GRATE -> plain(Blocks.COPPER_GRATE.waxed().unaffected());
			case OXIDIZED_COPPER_GRATE -> plain(Blocks.COPPER_GRATE.waxed().oxidized());
			case COPPER_BULB_LIT -> Blocks.COPPER_BULB.waxed().unaffected().defaultBlockState()
					.setValue(BlockStateProperties.LIT, true);
			case OAK_LOG -> plain(Blocks.OAK_LOG);
			case OAK_LOG_X -> Blocks.OAK_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X);
			case OAK_PLANKS -> plain(Blocks.OAK_PLANKS);
			case OAK_LEAVES -> leaves(Blocks.OAK_LEAVES);
			case OAK_FENCE -> plain(Blocks.OAK_FENCE);
			case BIRCH_LOG -> plain(Blocks.BIRCH_LOG);
			case BIRCH_LEAVES -> leaves(Blocks.BIRCH_LEAVES);
			case BIRCH_PLANKS -> plain(Blocks.BIRCH_PLANKS);
			case DARK_OAK_LOG -> plain(Blocks.DARK_OAK_LOG);
			case DARK_OAK_LOG_X -> Blocks.DARK_OAK_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X);
			case DARK_OAK_PLANKS -> plain(Blocks.DARK_OAK_PLANKS);
			case SHORT_GRASS -> plain(Blocks.SHORT_GRASS);
			case FERN -> plain(Blocks.FERN);
			case POPPY -> plain(Blocks.POPPY);
			case DANDELION -> plain(Blocks.DANDELION);
			case ALLIUM -> plain(Blocks.ALLIUM);
			case CORNFLOWER -> plain(Blocks.CORNFLOWER);
			case OXEYE_DAISY -> plain(Blocks.OXEYE_DAISY);
			case AZURE_BLUET -> plain(Blocks.AZURE_BLUET);
			case PINK_PETALS -> plain(Blocks.PINK_PETALS);
			case BEE_NEST -> Blocks.BEE_NEST.defaultBlockState().setValue(BeehiveBlock.FACING, Direction.SOUTH);
			case LANTERN_HANGING -> Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true);
			case SOUL_LANTERN -> plain(Blocks.SOUL_LANTERN);
			case IRON_CHAIN -> plain(Blocks.IRON_CHAIN);
			case RAIL -> plain(Blocks.RAIL);
			case GLASS -> plain(Blocks.GLASS);
		};
	}

	private static BlockState plain(Block b) {
		return b.defaultBlockState();
	}

	private static BlockState leaves(Block b) {
		return b.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
	}
}
