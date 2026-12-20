package dev.jedrichards.redstonetutor.session;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import dev.jedrichards.redstonetutor.content.BuildSpec;
import dev.jedrichards.redstonetutor.content.Builds;
import dev.jedrichards.redstonetutor.ui.ConceptCard;

/**
 * What the player is doing right now: which build is selected and, once placed, where it is and
 * which step they're on. In memory; learned concepts and finished builds are saved by
 * {@link dev.jedrichards.redstonetutor.progress.Progress}.
 */
public final class Session {
	private static @Nullable String selectedId;
	private static @Nullable ActiveBuild active;
	private static int step;
	private static int furthestStep = -1;

	private Session() {
	}

	public static @Nullable ActiveBuild active() {
		return active;
	}

	/** The step index computed on the last tick; equals the step count when the build is done. */
	public static int step() {
		return step;
	}

	/** The selected build, or the first one if nothing was picked yet. */
	public static @Nullable BuildSpec selected() {
		if (selectedId != null) {
			BuildSpec spec = Builds.get(selectedId);
			if (spec != null) {
				return spec;
			}
		}
		return Builds.all().stream().findFirst().orElse(null);
	}

	public static boolean select(String id) {
		if (Builds.get(id) == null) {
			return false;
		}
		selectedId = id;
		clear();
		return true;
	}

	/** Shows the selected build with its anchor at {@code anchor}, facing {@code facing}. */
	public static @Nullable ActiveBuild place(BlockPos anchor, Direction facing) {
		BuildSpec spec = selected();
		if (spec == null) {
			return null;
		}
		active = new ActiveBuild(spec, anchor, ActiveBuild.rotationFor(facing));
		step = 0;
		furthestStep = -1;
		return active;
	}

	public static void clear() {
		active = null;
		step = 0;
		furthestStep = -1;
	}

	public static void tick(Minecraft client) {
		ConceptCard.tick();
		if (active == null || client.level == null) {
			return;
		}
		// Builds reload with resource packs; keep the placed one pointing at the fresh copy.
		BuildSpec fresh = Builds.get(active.spec().id());
		if (fresh == null) {
			clear();
			return;
		}
		if (fresh != active.spec()) {
			active = new ActiveBuild(fresh, active.anchor(), active.rotation());
		}
		step = active.currentStep(client.level);
		// Each new step may introduce a concept (only once: going back and forth doesn't re-show it).
		while (furthestStep < step && furthestStep + 1 < fresh.steps().size()) {
			furthestStep++;
			if (furthestStep <= step) {
				ConceptCard.offer(fresh.steps().get(furthestStep).concept());
			}
		}
	}
}
