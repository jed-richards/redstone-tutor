package dev.jedrichards.redstonetutor.content;

import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One block in a build, as authored (facing south, relative to the anchor).
 *
 * @param pos        offset from the anchor
 * @param state      the block with its listed properties applied (used for drawing the ghost)
 * @param matchProps property names that must match for the block to count as placed; anything
 *                   else (like {@code powered}) is ignored
 */
public record BlockSpec(BlockPos pos, BlockState state, Set<String> matchProps) {
}
