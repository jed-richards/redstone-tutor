package dev.jedrichards.redstonetutor;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;

import dev.jedrichards.redstonetutor.render.GhostRenderer;
import dev.jedrichards.redstonetutor.session.GhostBuild;

public class RedstoneTutorClient implements ClientModInitializer {
	public static final String MOD_ID = "redstonetutor";

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitializeClient() {
		KeyMapping.Category category = KeyMapping.Category.register(id("main"));
		KeyMapping placeGhost = KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.redstonetutor.place_ghost", InputConstants.Type.KEYBOARD, InputConstants.KEY_G, category),
				KeyMappingContext.IN_GAME);

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (placeGhost.consumeClick()) {
				if (GhostBuild.anchor() != null) {
					GhostBuild.clear();
				} else if (client.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
					// The build sits on top of the block you're looking at.
					BlockPos at = hit.getBlockPos().above();
					GhostBuild.place(at);
				}
			}
		});

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> GhostBuild.clear());
		LevelRenderEvents.COLLECT_SUBMITS.register(GhostRenderer::collectSubmits);
	}
}
