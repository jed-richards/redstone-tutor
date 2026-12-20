package dev.jedrichards.redstonetutor.test;

import net.minecraft.core.BlockPos;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import dev.jedrichards.redstonetutor.session.GhostBuild;

/**
 * Rendering spike: place the demo ghost build on a stone platform, screenshot it, then place
 * some of the real blocks and check those ghosts disappear. Also screenshots with improved
 * transparency on, since that draws translucent geometry in a different pass.
 * Screenshots land in build/run/clientGameTest/screenshots.
 */
@SuppressWarnings("UnstableApiUsage")
public class RedstoneTutorClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(1280, 720);
		context.runOnClient(client -> client.options.guiScale().set(2));

		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			var server = singleplayer.getServer();
			server.runCommand("/time set noon");
			server.runCommand("/weather clear");
			server.runCommand("/fill -6 99 -6 6 99 10 minecraft:smooth_stone");
			server.runCommand("/fill -6 100 -6 6 110 10 minecraft:air");
			server.runCommand("/tp @a 3.5 102 -2.5 34 25");
			singleplayer.getConnection().waitForChunksRender();
			context.waitTicks(200);

			context.runOnClient(client -> GhostBuild.place(new BlockPos(0, 100, 0)));
			context.waitTicks(5);
			context.takeScreenshot("1-ghost-build");

			// Placing the real blocks makes their ghosts go away.
			server.runCommand("/setblock 0 100 0 minecraft:stone");
			server.runCommand("/setblock 0 100 1 minecraft:redstone_wire");
			server.runCommand("/setblock 0 100 2 minecraft:stone");
			context.waitTicks(10);
			context.takeScreenshot("2-partly-built");

			context.runOnClient(client -> client.options.improvedTransparency().set(true));
			context.waitTicks(20);
			context.takeScreenshot("3-improved-transparency");
			context.runOnClient(client -> client.options.improvedTransparency().set(false));

			context.runOnClient(client -> GhostBuild.clear());
			context.waitTicks(5);
			context.takeScreenshot("4-cleared");
		}
	}
}
