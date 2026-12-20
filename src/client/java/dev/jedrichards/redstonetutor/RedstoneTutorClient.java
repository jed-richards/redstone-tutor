package dev.jedrichards.redstonetutor;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;

import dev.jedrichards.redstonetutor.content.Builds;
import dev.jedrichards.redstonetutor.content.Concepts;
import dev.jedrichards.redstonetutor.render.GhostRenderer;
import dev.jedrichards.redstonetutor.session.ActiveBuild;
import dev.jedrichards.redstonetutor.session.Session;
import dev.jedrichards.redstonetutor.ui.BuildPickerScreen;
import dev.jedrichards.redstonetutor.ui.StepHud;
import dev.jedrichards.redstonetutor.ui.TutorCommands;

public class RedstoneTutorClient implements ClientModInitializer {
	public static final String MOD_ID = "redstonetutor";

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitializeClient() {
		ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(id("builds"), new Builds.ReloadListener());
		ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(id("concepts"), new Concepts.ReloadListener());

		KeyMapping.Category category = KeyMapping.Category.register(id("main"));
		KeyMapping placeGhost = KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.redstonetutor.place_ghost", InputConstants.Type.KEYBOARD, InputConstants.KEY_G, category),
				KeyMappingContext.IN_GAME);
		KeyMapping openPicker = KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.redstonetutor.open_picker", InputConstants.Type.KEYBOARD, InputConstants.KEY_R, category),
				KeyMappingContext.IN_GAME);

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (placeGhost.consumeClick()) {
				if (Session.active() != null) {
					Session.clear();
				} else if (client.player != null && client.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
					// The build sits on top of the block you're looking at, facing the way you face.
					ActiveBuild placed = Session.place(hit.getBlockPos().above(), client.player.getDirection());
					if (placed == null) {
						client.player.sendSystemMessage(Component.literal("Redstone Tutor: no builds loaded"));
					}
				}
			}
			while (openPicker.consumeClick()) {
				if (client.player != null) {
					client.gui.setScreen(new BuildPickerScreen());
				}
			}
			Session.tick(client);
		});

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> Session.clear());
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> TutorCommands.register(dispatcher));
		LevelRenderEvents.COLLECT_SUBMITS.register(GhostRenderer::collectSubmits);
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id("step"), StepHud::extractHud);
	}
}
