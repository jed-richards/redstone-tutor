package dev.jedrichards.redstonetutor.content;

import java.util.List;

/** A whole guided build, loaded from {@code assets/<namespace>/builds/<id>.json}. */
public record BuildSpec(String id, String title, String summary, int order, String tier,
		List<StepSpec> steps, List<CheckSpec> checks) {
}
