package dev.jedrichards.redstonetutor.content;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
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

	/**
	 * One line of the materials list. {@code item} is the suggested item (its icon is shown);
	 * {@code spec} says what else counts, e.g. any button when a build accepts any button.
	 */
	public record Requirement(Item item, String name, @Nullable BlockSpec spec) {
		/** How many items in the inventory would do for this requirement. */
		public int count(Inventory inventory) {
			int total = 0;
			for (int i = 0; i < inventory.getContainerSize(); i++) {
				ItemStack stack = inventory.getItem(i);
				if (this.accepts(stack.getItem())) {
					total += stack.getCount();
				}
			}
			return total;
		}

		public boolean accepts(Item candidate) {
			if (candidate == this.item) {
				return true;
			}
			return this.spec != null && !this.spec.accept().isEmpty()
					&& candidate instanceof BlockItem blockItem && this.spec.accepts(blockItem.getBlock().defaultBlockState());
		}

		@Override
		public boolean equals(Object other) {
			return other instanceof Requirement r && r.item == this.item && r.name.equals(this.name);
		}

		@Override
		public int hashCode() {
			return this.item.hashCode() * 31 + this.name.hashCode();
		}
	}

	/** Items for every block of the build, in the order they first appear. */
	public static Map<Requirement, Integer> of(BuildSpec spec) {
		return of(spec, block -> true);
	}

	/** Items for the blocks that pass {@code include} (e.g. only the ones not placed yet). */
	public static Map<Requirement, Integer> of(BuildSpec spec, Predicate<BlockSpec> include) {
		Map<Requirement, Integer> items = new LinkedHashMap<>();
		for (StepSpec step : spec.steps()) {
			for (BlockSpec block : step.blocks()) {
				if (!include.test(block)) {
					continue;
				}
				Item item = itemFor(block.state());
				if (item != Items.AIR) {
					String name = block.label() != null ? capitalize(block.label()) : new ItemStack(item).getHoverName().getString();
					items.merge(new Requirement(item, name, block), 1, Integer::sum);
				}
			}
		}
		return items;
	}

	private static String capitalize(String text) {
		return text.isEmpty() ? text : Character.toUpperCase(text.charAt(0)) + text.substring(1);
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
}
