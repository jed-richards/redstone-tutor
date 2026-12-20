package dev.jedrichards.redstonetutor.test;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.state.BlockState;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import dev.jedrichards.redstonetutor.content.BlockSpec;
import dev.jedrichards.redstonetutor.content.Builds;
import dev.jedrichards.redstonetutor.progress.Progress;
import dev.jedrichards.redstonetutor.session.ActiveBuild;
import dev.jedrichards.redstonetutor.session.Session;

/**
 * Walks through the button/plate door build the way a player would: place the ghost, build each
 * step (with one wrong block on the way), and check the step counter and ghosts follow along.
 * Then places it facing east to check rotation. Screenshots land in
 * build/run/clientGameTest/screenshots.
 */
@SuppressWarnings("UnstableApiUsage")
public class RedstoneTutorClientGameTest implements FabricClientGameTest {
	private static final String BUILD = "button_plate_door";

	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(1280, 720);
		context.runOnClient(client -> client.options.guiScale().set(2));

		if (context.computeOnClient(client -> Builds.get(BUILD)) == null) {
			throw new AssertionError("Build " + BUILD + " didn't load; check the log for parse errors");
		}

		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			TestServerContext server = singleplayer.getServer();
			server.runCommand("/time set noon");
			server.runCommand("/weather clear");
			server.runCommand("/gamerule advance_time false");
			// Survival with only some of the materials, so the HUD and picker show what's missing.
			server.runCommand("/gamemode survival @a");
			server.runCommand("/give @a minecraft:iron_door 1");
			server.runCommand("/give @a minecraft:redstone 1");
			server.runCommand("/fill -8 99 -8 8 99 12 minecraft:smooth_stone");
			server.runCommand("/fill -8 100 -8 8 110 12 minecraft:air");
			server.runCommand("/tp @a 3.5 102.5 -3.5 40 30");
			singleplayer.getConnection().waitForChunksRender();
			context.waitTicks(200);

			context.runOnClient(client -> {
				Progress.reset();
				Session.select(BUILD);
				Session.place(new BlockPos(0, 100, 0), Direction.SOUTH);
			});
			context.waitTicks(5);
			assertStep(context, 0);
			context.takeScreenshot("1-step-door");

			server.runCommand("/setblock 0 100 0 minecraft:iron_door[half=lower,facing=south]");
			server.runCommand("/setblock 0 101 0 minecraft:iron_door[half=upper,facing=south]");
			context.waitTicks(5);
			assertStep(context, 1);
			context.takeScreenshot("2-step-plate");

			// The wrong block where the plate goes shows red and doesn't count.
			server.runCommand("/setblock 0 100 -1 minecraft:cobblestone");
			context.waitTicks(5);
			assertStep(context, 1);
			context.takeScreenshot("3-wrong-block");

			server.runCommand("/setblock 0 100 -1 minecraft:stone_pressure_plate");
			context.waitTicks(5);
			assertStep(context, 2);
			context.takeScreenshot("3b-concept-card");

			server.runCommand("/setblock 0 100 1 minecraft:redstone_wire");
			server.runCommand("/setblock 0 100 2 minecraft:redstone_wire");
			context.waitTicks(5);
			assertStep(context, 3);
			context.takeScreenshot("4-step-button");

			// A button on the wall instead of the floor is the wrong placement.
			server.runCommand("/setblock 0 100 3 minecraft:stone_button[face=wall,facing=north]");
			context.waitTicks(5);
			assertStep(context, 3);

			server.runCommand("/setblock 0 100 3 minecraft:stone_button[face=floor,facing=north]");
			context.waitTicks(5);
			assertStep(context, 4);
			assertPhase(context, Session.Phase.CHECKING);
			context.takeScreenshot("5-all-placed");

			// Check 1 with the dust broken: pressing the button does nothing, so the check fails.
			server.runCommand("/setblock 0 100 2 minecraft:air");
			pressButton(server, new BlockPos(0, 100, 3));
			context.waitTicks(30);
			if (!context.computeOnClient(client -> Session.checks().failed())) {
				throw new AssertionError("Check should have failed with the dust missing");
			}
			context.takeScreenshot("5b-check-failed");

			// Fix the dust, wait for the button to pop back up, and press again.
			server.runCommand("/setblock 0 100 2 minecraft:redstone_wire");
			context.waitTicks(10);
			pressButton(server, new BlockPos(0, 100, 3));
			context.waitTicks(5);
			assertCheck(context, 1);
			context.takeScreenshot("5c-check-passed");

			// Check 2: stand on the plate.
			server.runCommand("/tp @a 0.5 100 -0.5");
			context.waitTicks(10);
			assertPhase(context, Session.Phase.DONE);
			if (!context.computeOnClient(client -> Progress.isFinished(BUILD))) {
				throw new AssertionError("Finished build wasn't saved");
			}
			server.runCommand("/tp @a 3.5 102.5 -3.5 40 30");
			context.waitTicks(10);
			context.takeScreenshot("5d-done");

			// Facing east turns the build: the plate (authored at z-1, "outside") ends up west of the door.
			context.runOnClient(client -> Session.place(new BlockPos(-4, 100, 6), Direction.EAST));
			context.waitTicks(5);
			context.runOnClient(client -> {
				ActiveBuild build = Session.active();
				BlockSpec plate = build.spec().steps().get(1).blocks().get(0);
				BlockPos expected = new BlockPos(-5, 100, 6);
				if (!build.worldPos(plate).equals(expected)) {
					throw new AssertionError("Rotated plate at " + build.worldPos(plate) + ", expected " + expected);
				}
			});
			server.runCommand("/tp @a -4.5 102.5 1.5 0 30");
			context.waitTicks(10);
			context.takeScreenshot("6-rotated-east");

			context.runOnClient(client -> Session.clear());

			// Picker (R) with materials, and the handbook.
			context.runOnClient(client -> Session.select(BUILD));
			context.getInput().pressKey(InputConstants.KEY_R);
			context.waitFor(client -> client.gui.screen() != null, 100);
			context.waitTicks(5);
			context.takeScreenshot("7-picker");
			context.clickScreenButton("redstonetutor.handbook.open");
			context.waitTicks(5);
			context.takeScreenshot("8-handbook");
			context.clickScreenButton("redstonetutor.handbook.back");
			context.waitTicks(2);
			context.getInput().pressKey(InputConstants.KEY_ESCAPE);
			context.waitTicks(2);
		}
	}

	private static void pressButton(TestServerContext server, BlockPos pos) {
		server.runOnServer(mc -> {
			ServerLevel level = mc.overworld();
			BlockState state = level.getBlockState(pos);
			((ButtonBlock) state.getBlock()).press(state, level, pos, null);
		});
	}

	private static void assertPhase(ClientGameTestContext context, Session.Phase expected) {
		Session.Phase phase = context.computeOnClient(client -> Session.phase());
		if (phase != expected) {
			throw new AssertionError("Expected phase " + expected + " but was " + phase);
		}
	}

	private static void assertCheck(ClientGameTestContext context, int expected) {
		int index = context.computeOnClient(client -> Session.checks().index());
		if (index != expected) {
			throw new AssertionError("Expected check " + expected + " but was " + index);
		}
	}

	private static void assertStep(ClientGameTestContext context, int expected) {
		int step = context.computeOnClient(client -> Session.step());
		if (step != expected) {
			throw new AssertionError("Expected step " + expected + " but was " + step);
		}
	}
}
