package dev.jedrichards.redstonetutor.test;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BasePressurePlateBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import dev.jedrichards.redstonetutor.content.BlockSpec;
import dev.jedrichards.redstonetutor.content.BuildSpec;
import dev.jedrichards.redstonetutor.content.Builds;
import dev.jedrichards.redstonetutor.content.CheckSpec;
import dev.jedrichards.redstonetutor.content.StepSpec;
import dev.jedrichards.redstonetutor.progress.Progress;
import dev.jedrichards.redstonetutor.session.ActiveBuild;
import dev.jedrichards.redstonetutor.session.Session;

/**
 * Plays through the mod in a real world:
 * <ol>
 * <li>The first build by hand, step by step, with a wrong block and a turned-around build, and
 * the materials HUD in survival.</li>
 * <li>Every build: place each step's blocks exactly as the JSON says, then work the inputs the
 * checks ask for (pull levers, press buttons, stand on plates) and wait for each check to pass.
 * This proves the circuits in the JSON actually work.</li>
 * <li>A failed check (wrong lever combination), then the picker and handbook screens.</li>
 * </ol>
 * Screenshots land in build/run/clientGameTest/screenshots.
 */
@SuppressWarnings("UnstableApiUsage")
public class RedstoneTutorClientGameTest implements FabricClientGameTest {
	private static final List<String> BUILDS = List.of("button_plate_door", "combination_lock", "piston_door", "sugar_cane_clock");
	private static final int SPACING = 16;

	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(1280, 720);
		context.runOnClient(client -> client.options.guiScale().set(2));

		for (String id : BUILDS) {
			if (context.computeOnClient(client -> Builds.get(id)) == null) {
				throw new AssertionError("Build " + id + " didn't load; check the log for parse errors");
			}
		}

		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			TestServerContext server = singleplayer.getServer();
			server.runCommand("/time set noon");
			server.runCommand("/weather clear");
			server.runCommand("/gamerule advance_time false");
			server.runCommand("/gamerule spawn_mobs false");
			int maxX = SPACING * BUILDS.size();
			server.runCommand("/fill -10 99 -40 " + maxX + " 99 10 minecraft:smooth_stone");
			server.runCommand("/fill -10 100 -40 " + maxX + " 106 10 minecraft:air");
			context.runOnClient(client -> Progress.reset());

			walkThroughFirstBuild(context, singleplayer, server);

			server.runCommand("/gamemode creative @a");
			for (int i = 0; i < BUILDS.size(); i++) {
				buildAndCheck(context, singleplayer, server, BUILDS.get(i), new BlockPos(i * SPACING, 100, -30));
			}

			wrongCombination(context, server);
			screens(context, server);
		}
	}

	/** Build 1 by hand in survival: ghosts, the materials HUD, a wrong block, rotation. */
	private static void walkThroughFirstBuild(ClientGameTestContext context, TestSingleplayerContext singleplayer, TestServerContext server) {
		server.runCommand("/gamemode survival @a");
		server.runCommand("/give @a minecraft:iron_door 1");
		server.runCommand("/give @a minecraft:stone_bricks 4");
		look(server, new BlockPos(0, 100, 0));
		singleplayer.getConnection().waitForChunksRender();
		context.waitTicks(200);

		context.runOnClient(client -> {
			Session.select("button_plate_door");
			Session.place(new BlockPos(0, 100, 0), Direction.SOUTH);
		});
		context.waitTicks(5);
		assertStep(context, 0);
		context.takeScreenshot("01-first-step");

		server.runCommand("/setblock 0 100 0 minecraft:iron_door[half=lower,facing=south]");
		server.runCommand("/setblock 0 101 0 minecraft:iron_door[half=upper,facing=south]");
		context.waitTicks(5);
		assertStep(context, 1);
		context.takeScreenshot("02-wall-step-card");

		// A wrong block in the wall shows red and doesn't count (glass doesn't carry power).
		server.runCommand("/setblock -1 100 0 minecraft:glass");
		context.waitTicks(5);
		assertStep(context, 1);
		context.takeScreenshot("03-wrong-block");
		// Any solid block works for the wall, any plate and any button for the inputs (issue #2).
		server.runCommand("/setblock -1 100 0 minecraft:cobblestone");
		server.runCommand("/setblock -1 101 0 minecraft:oak_planks");
		server.runCommand("/setblock 1 100 0 minecraft:stone_bricks");
		server.runCommand("/setblock 1 101 0 minecraft:stone_bricks");
		context.waitTicks(5);
		assertStep(context, 2);
		context.takeScreenshot("04-plate-step-missing");
		server.runCommand("/setblock 0 100 -1 minecraft:oak_pressure_plate");
		context.waitTicks(5);
		assertStep(context, 3);
		server.runCommand("/setblock 1 101 1 minecraft:oak_button[face=wall,facing=south]");
		context.waitTicks(5);
		if (context.computeOnClient(client -> Session.phase()) != Session.Phase.CHECKING) {
			throw new AssertionError("An oak button should count for 'any button'");
		}
		server.runOnServer(mc -> {
			ServerLevel level = mc.overworld();
			BlockPos button = new BlockPos(1, 101, 1);
			((ButtonBlock) level.getBlockState(button).getBlock()).press(level.getBlockState(button), level, button, null);
		});
		context.waitFor(client -> Session.checks().index() == 1, 40);
		context.takeScreenshot("04b-oak-button-works");

		// Facing east turns the build: the plate (authored at z-1, "outside") ends up west of the door.
		context.runOnClient(client -> {
			ActiveBuild build = Session.place(new BlockPos(-4, 100, 6), Direction.EAST);
			BlockSpec plate = build.spec().steps().get(2).blocks().get(0);
			BlockPos expected = new BlockPos(-5, 100, 6);
			if (!build.worldPos(plate).equals(expected)) {
				throw new AssertionError("Rotated plate at " + build.worldPos(plate) + ", expected " + expected);
			}
		});
		context.runOnClient(client -> Session.clear());
	}

	/** Places every block of a build from its JSON, then works its inputs until every check passes. */
	private static void buildAndCheck(ClientGameTestContext context, TestSingleplayerContext singleplayer, TestServerContext server,
			String id, BlockPos anchor) {
		look(server, anchor);
		singleplayer.getConnection().waitForChunksRender();
		context.waitTicks(20);

		ActiveBuild build = context.computeOnClient(client -> {
			Session.select(id);
			return Session.place(anchor, Direction.SOUTH);
		});
		BuildSpec spec = build.spec();
		for (int i = 0; i < spec.steps().size(); i++) {
			StepSpec step = spec.steps().get(i);
			List<BlockPos> positions = new ArrayList<>();
			List<BlockState> states = new ArrayList<>();
			for (BlockSpec block : step.blocks()) {
				positions.add(build.worldPos(block));
				states.add(build.expectedState(block));
			}
			server.runOnServer(mc -> {
				ServerLevel level = mc.overworld();
				for (int j = 0; j < positions.size(); j++) {
					level.setBlock(positions.get(j), states.get(j), 3);
				}
			});
			context.waitTicks(4);
			if (i == 1) {
				context.takeScreenshot(id + "-building");
			}
			int expectedStep = i + 1;
			if (context.computeOnClient(client -> Session.phase() == Session.Phase.BUILDING && Session.step() < expectedStep)) {
				context.takeScreenshot(id + "-step-" + expectedStep + "-not-done");
				throw new AssertionError(id + ": step " + expectedStep + " placed from its own JSON but didn't count as done");
			}
		}
		context.waitFor(client -> Session.phase() != Session.Phase.BUILDING, 20);

		for (int i = 0; i < spec.checks().size(); i++) {
			CheckSpec check = spec.checks().get(i);
			int index = i;
			actuate(server, build, check, true);
			try {
				context.waitFor(client -> Session.phase() == Session.Phase.DONE || Session.checks().index() > index, 200);
			} catch (AssertionError e) {
				context.takeScreenshot(id + "-check-" + (i + 1) + "-failed");
				throw new AssertionError(id + ": check " + (i + 1) + " (" + check.text() + ") didn't pass", e);
			}
			actuate(server, build, check, false);
			context.waitTicks(5);
		}
		if (context.computeOnClient(client -> Session.phase()) != Session.Phase.DONE || !context.computeOnClient(client -> Progress.isFinished(id))) {
			throw new AssertionError(id + ": not marked done after all checks passed");
		}
		look(server, anchor);
		context.waitTicks(10);
		context.takeScreenshot(id + "-done");
		context.runOnClient(client -> Session.clear());
	}

	/**
	 * Does what a check's trigger asks, like a player would: levers are pulled to the wanted
	 * state, buttons pressed, and the player stands on plates ({@code start}) then steps off.
	 */
	private static void actuate(TestServerContext server, ActiveBuild build, CheckSpec check, boolean start) {
		for (CheckSpec.Expect trigger : check.triggers()) {
			BlockPos pos = build.worldPos(trigger.pos());
			String wanted = trigger.props().get("powered");
			Block block = server.computeOnServer(mc -> mc.overworld().getBlockState(pos).getBlock());
			if (block instanceof BasePressurePlateBlock) {
				if (start) {
					server.runCommand("/tp @a " + (pos.getX() + 0.5) + " " + pos.getY() + " " + (pos.getZ() + 0.5));
				} else {
					look(server, build.anchor());
				}
			} else if (block instanceof LeverBlock) {
				if (start && wanted != null) {
					setLever(server, pos, Boolean.parseBoolean(wanted));
				}
			} else if (block instanceof ButtonBlock button) {
				if (start) {
					server.runOnServer(mc -> {
						ServerLevel level = mc.overworld();
						button.press(level.getBlockState(pos), level, pos, null);
					});
				}
			} else {
				throw new AssertionError("Don't know how to trigger " + block + " at " + pos);
			}
		}
	}

	/** The wrong combination (B on, then A) fails the lock's first check and shows the hint. */
	private static void wrongCombination(ClientGameTestContext context, TestServerContext server) {
		BlockPos anchor = new BlockPos(SPACING, 100, -30);
		look(server, anchor);
		context.waitTicks(10);
		ActiveBuild build = context.computeOnClient(client -> {
			Session.select("combination_lock");
			return Session.place(anchor, Direction.SOUTH);
		});
		BlockPos leverA = build.worldPos(new BlockPos(4, 1, -3));
		BlockPos leverB = build.worldPos(new BlockPos(2, 1, -3));
		setLever(server, leverA, false);
		setLever(server, leverB, false);
		// The lock from the previous run is still standing, so it goes straight to checking.
		context.waitFor(client -> Session.phase() == Session.Phase.CHECKING, 20);
		setLever(server, leverB, true);
		context.waitTicks(5);
		setLever(server, leverA, true);
		context.waitTicks(40);
		if (!context.computeOnClient(client -> Session.checks().failed())) {
			throw new AssertionError("Lock should fail with lever B on");
		}
		context.takeScreenshot("lock-wrong-combination");

		// Right combination: B off, then A off and on again.
		setLever(server, leverB, false);
		setLever(server, leverA, false);
		context.waitTicks(5);
		setLever(server, leverA, true);
		context.waitFor(client -> Session.checks().index() == 1, 40);
		context.runOnClient(client -> Session.clear());
	}

	private static void screens(ClientGameTestContext context, TestServerContext server) {
		context.getInput().pressKey(InputConstants.KEY_R);
		context.waitFor(client -> client.gui.screen() != null, 100);
		context.waitTicks(5);
		context.takeScreenshot("picker");
		context.clickScreenButton("redstonetutor.handbook.open");
		context.waitTicks(5);
		context.takeScreenshot("handbook");
		context.clickScreenButton("redstonetutor.handbook.back");
		context.waitTicks(2);
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(2);

		// Creative "Build this" fills the hotbar (issue #3); a sword in slot 1 gets moved, not lost.
		context.runOnClient(client -> {
			client.player.getInventory().clearContent();
			Session.select("sugar_cane_clock");
		});
		server.runCommand("/clear @a");
		server.runCommand("/item replace entity @a hotbar.0 with minecraft:diamond_sword");
		context.waitTicks(10);
		context.getInput().pressKey(InputConstants.KEY_R);
		context.waitFor(client -> client.gui.screen() != null, 100);
		context.clickScreenButton("redstonetutor.picker.build");
		context.waitTicks(10);
		context.runOnClient(client -> {
			var inventory = client.player.getInventory();
			List<net.minecraft.world.item.Item> expected = List.of(Items.STONE, Items.WATER_BUCKET, Items.DIRT, Items.SUGAR_CANE,
					Items.REDSTONE_TORCH, Items.REPEATER, Items.REDSTONE, Items.PISTON);
			for (int i = 0; i < expected.size(); i++) {
				if (!inventory.getItem(i).is(expected.get(i))) {
					throw new AssertionError("Hotbar slot " + i + " is " + inventory.getItem(i) + ", expected " + expected.get(i));
				}
			}
			boolean swordKept = false;
			for (int i = 9; i < 36; i++) {
				swordKept |= inventory.getItem(i).is(Items.DIAMOND_SWORD);
			}
			if (!swordKept) {
				throw new AssertionError("The sword from hotbar slot 1 should have moved into the inventory");
			}
		});
		context.waitTicks(10);
		// The server has to agree (creative slot packets), not just the client.
		int serverStone = server.computeOnServer(mc ->
				mc.getPlayerList().getPlayers().get(0).getInventory().getItem(0).getCount());
		if (serverStone != 5) {
			throw new AssertionError("Server sees " + serverStone + " stone in slot 1, expected 5");
		}
		context.takeScreenshot("creative-kit-hotbar");

		// 1920x1080 with auto GUI scale (issue #1): everything has to fit or scroll.
		context.getInput().resizeWindow(1920, 1080);
		context.runOnClient(client -> client.options.guiScale().set(0));
		context.waitTicks(5);
		context.getInput().pressKey(InputConstants.KEY_R);
		context.waitFor(client -> client.gui.screen() != null, 100);
		context.waitTicks(5);
		context.takeScreenshot("picker-1080p-auto");
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(2);
		context.getInput().resizeWindow(1280, 720);
		context.runOnClient(client -> client.options.guiScale().set(2));
	}

	private static void setLever(TestServerContext server, BlockPos pos, boolean on) {
		server.runOnServer(mc -> {
			ServerLevel level = mc.overworld();
			BlockState state = level.getBlockState(pos);
			if (state.getValue(BlockStateProperties.POWERED) != on) {
				((LeverBlock) state.getBlock()).pull(state, level, pos, null);
			}
		});
	}

	/** Stands south-west of the anchor, outside the build, looking at it. */
	private static void look(TestServerContext server, BlockPos anchor) {
		server.runCommand("/tp @a " + (anchor.getX() + 5.5) + " " + (anchor.getY() + 3) + " " + (anchor.getZ() - 6.5) + " 40 25");
	}

	private static void assertStep(ClientGameTestContext context, int expected) {
		int step = context.computeOnClient(client -> Session.step());
		if (step != expected) {
			throw new AssertionError("Expected step " + expected + " but was " + step);
		}
	}
}
