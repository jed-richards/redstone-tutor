package dev.jedrichards.redstonetutor.session;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** One block of a build: where it goes relative to the anchor, and what goes there. */
public record GhostBlock(BlockPos offset, BlockState state) {
}
