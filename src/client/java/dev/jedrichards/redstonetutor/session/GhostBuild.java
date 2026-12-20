package dev.jedrichards.redstonetutor.session;

import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneTorchBlock;
import net.minecraft.world.level.block.RedstoneWallTorchBlock;
import net.minecraft.world.level.block.RepeaterBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;

/**
 * The ghost build currently shown in the world. For the rendering spike this is a hardcoded
 * NOT-gate demo (lever -> dust -> block with a torch on it -> repeater -> lamp); later it comes
 * from a lesson's JSON.
 */
public final class GhostBuild {
	private static final List<GhostBlock> DEMO = List.of(
			new GhostBlock(new BlockPos(0, 0, 0), Blocks.STONE.defaultBlockState()),
			new GhostBlock(new BlockPos(0, 1, 0), Blocks.LEVER.defaultBlockState()
					.setValue(LeverBlock.FACE, AttachFace.FLOOR)
					.setValue(LeverBlock.FACING, Direction.SOUTH)),
			new GhostBlock(new BlockPos(0, 0, 1), Blocks.REDSTONE_WIRE.defaultBlockState()),
			new GhostBlock(new BlockPos(0, 0, 2), Blocks.STONE.defaultBlockState()),
			new GhostBlock(new BlockPos(0, 0, 3), Blocks.REDSTONE_WALL_TORCH.defaultBlockState()
					.setValue(RedstoneWallTorchBlock.FACING, Direction.SOUTH)
					.setValue(RedstoneTorchBlock.LIT, true)),
			new GhostBlock(new BlockPos(0, 0, 4), Blocks.REPEATER.defaultBlockState()
					.setValue(RepeaterBlock.FACING, Direction.NORTH)),
			new GhostBlock(new BlockPos(0, 0, 5), Blocks.REDSTONE_LAMP.defaultBlockState()));

	private static @Nullable BlockPos anchor;

	private GhostBuild() {
	}

	public static @Nullable BlockPos anchor() {
		return anchor;
	}

	public static List<GhostBlock> blocks() {
		return DEMO;
	}

	public static void place(BlockPos at) {
		anchor = at;
	}

	public static void clear() {
		anchor = null;
	}
}
