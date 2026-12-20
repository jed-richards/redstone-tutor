package dev.jedrichards.redstonetutor.session;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;

import dev.jedrichards.redstonetutor.content.BuildSpec;
import dev.jedrichards.redstonetutor.content.Builds;
import dev.jedrichards.redstonetutor.progress.Progress;
import dev.jedrichards.redstonetutor.ui.ConceptCard;

/**
 * What the player is doing right now: which build is selected and, once placed, where it is and
 * how far along it is. A placed build goes BUILDING (steps) → CHECKING ("does it work?") → DONE.
 * Once every block is in, steps freeze, because working redstone moves things around (pistons,
 * doors) and that shouldn't count as "unbuilt".
 */
public final class Session {
	public enum Phase { BUILDING, CHECKING, DONE }

	private static @Nullable String selectedId;
	private static @Nullable ActiveBuild active;
	private static Phase phase = Phase.BUILDING;
	private static @Nullable CheckRunner checks;
	private static int step;
	private static int furthestStep = -1;

	private Session() {
	}

	public static @Nullable ActiveBuild active() {
		return active;
	}

	public static Phase phase() {
		return phase;
	}

	public static @Nullable CheckRunner checks() {
		return checks;
	}

	/** The current step index; equals the step count once everything is placed. */
	public static int step() {
		return step;
	}

	/** The selected build, or the first unfinished one (or the first one) if nothing was picked yet. */
	public static @Nullable BuildSpec selected() {
		if (selectedId != null) {
			BuildSpec spec = Builds.get(selectedId);
			if (spec != null) {
				return spec;
			}
		}
		return Builds.all().stream().filter(b -> !Progress.isFinished(b.id())).findFirst()
				.orElse(Builds.all().stream().findFirst().orElse(null));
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
		clear();
		active = new ActiveBuild(spec, anchor, ActiveBuild.rotationFor(facing));
		return active;
	}

	public static void clear() {
		active = null;
		phase = Phase.BUILDING;
		checks = null;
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
			if (checks != null) {
				checks = new CheckRunner(active);
			}
		}

		switch (phase) {
			case BUILDING -> {
				step = active.currentStep(client.level);
				// Each new step may introduce a concept (once: going back and forth doesn't re-show it).
				while (furthestStep < step && furthestStep + 1 < fresh.steps().size()) {
					furthestStep++;
					ConceptCard.offer(fresh.steps().get(furthestStep).concept());
				}
				if (step >= fresh.steps().size()) {
					phase = Phase.CHECKING;
					checks = new CheckRunner(active);
				}
			}
			case CHECKING -> {
				checks.tick(client.level);
				if (checks.isDone()) {
					phase = Phase.DONE;
					Progress.markFinished(fresh.id());
					if (client.player != null) {
						client.player.sendSystemMessage(Component.translatable("redstonetutor.done", fresh.title()));
					}
				}
			}
			case DONE -> {
				if (checks != null) {
					checks.tick(client.level);
				}
			}
		}
	}
}
