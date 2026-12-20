package dev.jedrichards.redstonetutor.content;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Predicate;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Works out the items a build needs from its blocks, and how many of them you're carrying. */
public final class Materials {
	private Materials() {
	}

	/** Items for every block of the build, in the order they first appear. */
	public static Map<Item, Integer> of(BuildSpec spec) {
		return of(spec, block -> true);
	}

	/** Items for the blocks that pass {@code include} (e.g. only the ones not placed yet). */
	public static Map<Item, Integer> of(BuildSpec spec, Predicate<BlockSpec> include) {
		Map<Item, Integer> items = new LinkedHashMap<>();
		for (StepSpec step : spec.steps()) {
			for (BlockSpec block : step.blocks()) {
				if (!include.test(block)) {
					continue;
				}
				Item item = itemFor(block.state());
				if (item != Items.AIR) {
					items.merge(item, 1, Integer::sum);
				}
			}
		}
		return items;
	}

	/** The item you place to get this block, or AIR if it doesn't take one of its own. */
	public static Item itemFor(BlockState state) {
		// The top half of a door comes with the bottom half.
		if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
				&& state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER) {
			return Items.AIR;
		}
		if (state.is(Blocks.WATER)) {
			return Items.WATER_BUCKET;
		}
		if (state.is(Blocks.LAVA)) {
			return Items.LAVA_BUCKET;
		}
		if (state.is(Blocks.PISTON_HEAD) || state.is(Blocks.MOVING_PISTON)) {
			return Items.AIR;
		}
		return state.getBlock().asItem();
	}

	public static int count(Inventory inventory, Item item) {
		int total = 0;
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			ItemStack stack = inventory.getItem(i);
			if (stack.is(item)) {
				total += stack.getCount();
			}
		}
		return total;
	}
}
