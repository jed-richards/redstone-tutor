package dev.jedrichards.redstonetutor.content;

import java.util.List;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One block in a build, as authored (facing south, relative to the anchor).
 *
 * @param pos        offset from the anchor
 * @param state      the block with its listed properties applied (drawn as the ghost)
 * @param matchProps property names that must match for the block to count as placed; anything
 *                   else (like {@code powered}) is ignored
 * @param accept     other blocks that work just as well (e.g. any button), see {@link Accept}
 * @param label      what to call the block when alternatives are accepted ("any button"), or null
 */
public record BlockSpec(BlockPos pos, BlockState state, Set<String> matchProps, List<Accept> accept, @Nullable String label) {
	/** Whether {@code actual} is the block asked for or one of the accepted alternatives (props aside). */
	public boolean accepts(BlockState actual) {
		if (actual.is(this.state.getBlock())) {
			return true;
		}
		for (Accept accept : this.accept) {
			if (accept.matches(actual)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * An accepted alternative, written in JSON as a block id ({@code "minecraft:oak_button"}), a
	 * block tag ({@code "#minecraft:buttons"}), or {@code "solid"} for any full block that carries
	 * redstone power (stone, planks, bricks...).
	 */
	public sealed interface Accept {
		boolean matches(BlockState state);

		/** Text for labels: "button" for #minecraft:buttons, "solid block" for solid. */
		String describe();

		static Accept parse(String text) {
			if (text.equals("solid")) {
				return new Solid();
			}
			if (text.startsWith("#")) {
				return new Tag(TagKey.create(Registries.BLOCK, Identifier.parse(text.substring(1))));
			}
			return new One(Identifier.parse(text));
		}

		record Solid() implements Accept {
			@Override
			public boolean matches(BlockState state) {
				return state.isRedstoneConductor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
			}

			@Override
			public String describe() {
				return "solid block";
			}
		}

		record Tag(TagKey<Block> tag) implements Accept {
			@Override
			public boolean matches(BlockState state) {
				return state.is(this.tag);
			}

			@Override
			public String describe() {
				// "#minecraft:wooden_pressure_plates" -> "wooden pressure plate"
				String name = this.tag.location().getPath().replace('_', ' ');
				return name.endsWith("s") ? name.substring(0, name.length() - 1) : name;
			}
		}

		record One(Identifier id) implements Accept {
			@Override
			public boolean matches(BlockState state) {
				return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(this.id);
			}

			@Override
			public String describe() {
				return this.id.getPath().replace('_', ' ');
			}
		}
	}
}
