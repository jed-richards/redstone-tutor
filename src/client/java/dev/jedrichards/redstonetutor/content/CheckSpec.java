package dev.jedrichards.redstonetutor.content;

import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;

/** A "does it work?" check: ask the player to do something, then expect some block properties. */
public record CheckSpec(String text, List<Expect> expect, int timeoutTicks) {
	public record Expect(BlockPos pos, Map<String, String> props) {
	}
}
