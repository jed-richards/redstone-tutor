package dev.jedrichards.redstonetutor.session;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import dev.jedrichards.redstonetutor.content.BlockSpec;
import dev.jedrichards.redstonetutor.content.BuildSpec;
import dev.jedrichards.redstonetutor.content.StepSpec;

/**
 * A build placed in the world: which build, where its anchor is, and how it's turned. Builds are
 * authored facing south; the rotation turns them to face the way the player was looking.
 */
public record ActiveBuild(BuildSpec spec, BlockPos anchor, Rotation rotation) {
	public enum Status { PLACED, MISSING, WRONG }

	/** Rotation that turns a south-facing build to face {@code facing}. */
	public static Rotation rotationFor(Direction facing) {
		return switch (facing) {
			case WEST -> Rotation.CLOCKWISE_90;
			case NORTH -> Rotation.CLOCKWISE_180;
			case EAST -> Rotation.COUNTERCLOCKWISE_90;
			default -> Rotation.NONE;
		};
	}

	public BlockPos worldPos(BlockSpec block) {
		return worldPos(block.pos());
	}

	public BlockPos worldPos(BlockPos offset) {
		return anchor.offset(offset.rotate(rotation));
	}

	public BlockState expectedState(BlockSpec block) {
		return block.state().rotate(rotation);
	}

	public Status status(BlockGetter level, BlockSpec block) {
		BlockState actual = level.getBlockState(worldPos(block));
		BlockState expected = expectedState(block);
		if (!block.accepts(actual)) {
			// Air, grass, snow layers and the like are just "not built yet".
			return actual.isAir() || actual.canBeReplaced() ? Status.MISSING : Status.WRONG;
		}
		for (String name : block.matchProps()) {
			Property<?> expectedProperty = expected.getBlock().getStateDefinition().getProperty(name);
			Property<?> actualProperty = actual.getBlock().getStateDefinition().getProperty(name);
			// An accepted alternative may not have the property at all (a plank has no facing); that's fine.
			if (expectedProperty != null && actualProperty != null
					&& !valueName(actual, actualProperty).equals(valueName(expected, expectedProperty))) {
				return Status.WRONG;
			}
		}
		return Status.PLACED;
	}

	private static <T extends Comparable<T>> String valueName(BlockState state, Property<T> property) {
		return property.getName(state.getValue(property));
	}

	public boolean isComplete(BlockGetter level, StepSpec step) {
		for (BlockSpec block : step.blocks()) {
			if (status(level, block) != Status.PLACED) {
				return false;
			}
		}
		return true;
	}

	/** Index of the first step that isn't fully placed, or {@code steps().size()} when all are done. */
	public int currentStep(BlockGetter level) {
		List<StepSpec> steps = spec.steps();
		for (int i = 0; i < steps.size(); i++) {
			if (!isComplete(level, steps.get(i))) {
				return i;
			}
		}
		return steps.size();
	}
}
