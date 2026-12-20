package dev.jedrichards.redstonetutor.session;

import java.util.List;
import java.util.Map;

import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import dev.jedrichards.redstonetutor.content.CheckSpec;

/**
 * Runs a build's "does it work?" checks in order, one per tick. Think of it as a tiny test
 * runner: each check is "given this trigger, expect this result within N ticks".
 */
public final class CheckRunner {
	private static final int PASS_FLASH_TICKS = 40;
	private final ActiveBuild build;
	private int index;
	private boolean armed;
	private int armedTicks;
	private boolean previousTrigger = true; // Wait for a fresh press, not one already held down.
	private boolean failed;
	private int passFlash;

	public CheckRunner(ActiveBuild build) {
		this.build = build;
	}

	public int index() {
		return this.index;
	}

	public boolean isDone() {
		return this.index >= this.build.spec().checks().size();
	}

	/** True after a miss, until the player tries again. */
	public boolean failed() {
		return this.failed;
	}

	/** True for a moment after a check passes, so the HUD can say so. */
	public boolean justPassed() {
		return this.passFlash > 0;
	}

	public void tick(BlockGetter level) {
		if (this.passFlash > 0) {
			this.passFlash--;
		}
		if (this.isDone()) {
			return;
		}
		CheckSpec check = this.build.spec().checks().get(this.index);

		if (check.triggers().isEmpty()) {
			if (this.allMet(level, check.expect())) {
				this.pass();
			}
			return;
		}

		boolean trigger = this.allMet(level, check.triggers());
		if (trigger && !this.previousTrigger) {
			this.armed = true;
			this.armedTicks = 0;
			this.failed = false;
		}
		this.previousTrigger = trigger;

		if (this.armed) {
			if (this.allMet(level, check.expect())) {
				this.pass();
			} else if (++this.armedTicks > check.timeoutTicks()) {
				this.armed = false;
				this.failed = true;
			}
		}
	}

	private void pass() {
		this.index++;
		this.armed = false;
		this.failed = false;
		this.previousTrigger = true;
		this.passFlash = PASS_FLASH_TICKS;
	}

	private boolean allMet(BlockGetter level, List<CheckSpec.Expect> expects) {
		for (CheckSpec.Expect expect : expects) {
			if (!this.met(level, expect)) {
				return false;
			}
		}
		return true;
	}

	private boolean met(BlockGetter level, CheckSpec.Expect expect) {
		BlockState state = level.getBlockState(this.build.worldPos(expect.pos()));
		if (expect.block() != null && !state.is(expect.block())) {
			return false;
		}
		for (Map.Entry<String, String> prop : expect.props().entrySet()) {
			Property<?> property = state.getBlock().getStateDefinition().getProperty(prop.getKey());
			if (property == null || !valueName(state, property).equals(prop.getValue())) {
				return false;
			}
		}
		return true;
	}

	private static <T extends Comparable<T>> String valueName(BlockState state, Property<T> property) {
		return property.getName(state.getValue(property));
	}
}
