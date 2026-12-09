package com.zacmods.goldgrabber.fabric.block;

import com.zacmods.goldgrabber.fabric.GoldGrabber;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.references.BlockItemId;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Gold Grabber's blocks (registered the same way as Blockfall's). */
public final class ModBlocks {
	public static final BlockItemId ARCADE_ID = blockItemId("arcade");

	/** As tough as an iron block and mined with a pickaxe; its screen glows a little. Drops itself. */
	public static final Block ARCADE = register(ARCADE_ID,
			new ArcadeBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK)
					.lightLevel(state -> 7)
					.setId(ARCADE_ID.block())));

	private ModBlocks() {
	}

	/** Called from the mod initializer, which also forces the fields above to register. */
	public static void initialize() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS)
				.register(tab -> tab.accept(ARCADE.asItem()));
	}

	private static BlockItemId blockItemId(String name) {
		Identifier id = GoldGrabber.id(name);
		return BlockItemId.create(id, id);
	}

	private static Block register(BlockItemId id, Block block) {
		Registry.register(BuiltInRegistries.BLOCK, id.block(), block);
		BlockItem item = new BlockItem(block, new Item.Properties().useBlockDescriptionPrefix().setId(id.item()));
		Registry.register(BuiltInRegistries.ITEM, id.item(), item);
		return block;
	}
}
