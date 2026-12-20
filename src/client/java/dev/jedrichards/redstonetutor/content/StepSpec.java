package dev.jedrichards.redstonetutor.content;

import java.util.List;

import org.jspecify.annotations.Nullable;

/** One step of a build: a short instruction, the concept it introduces, and the blocks to place. */
public record StepSpec(String text, @Nullable String concept, List<BlockSpec> blocks) {
}
