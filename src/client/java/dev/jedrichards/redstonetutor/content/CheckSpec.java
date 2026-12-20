package dev.jedrichards.redstonetutor.content;

import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;

/**
 * A "does it work?" check. The player is asked to do something ({@code text}). If the check has
 * triggers (e.g. "the button is powered"), it waits for them to switch on, then expects the
 * result (e.g. "the door is open") within {@code timeoutTicks}; otherwise it just waits for the
 * result. On a miss, {@code hint} is shown and the player can try again.
 */
public record CheckSpec(String text, String hint, List<Expect> triggers, List<Expect> expect, int timeoutTicks) {
	/**
	 * A condition on one block of the build. {@code block} (optional) must match; {@code props}
	 * are compared by name and value. Use direction-free props (powered, open, extended, lit)
	 * since builds can be rotated.
	 */
	public record Expect(BlockPos pos, @Nullable Block block, Map<String, String> props) {
	}
}
