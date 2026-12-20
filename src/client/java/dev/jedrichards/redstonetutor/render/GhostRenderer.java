package dev.jedrichards.redstonetutor.render;

import java.util.HashMap;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;

import dev.jedrichards.redstonetutor.session.GhostBlock;
import dev.jedrichards.redstonetutor.session.GhostBuild;

/**
 * Draws the ghost build: each missing block as its real model plus a light-blue translucent
 * box and outline, so you can tell a torch from a repeater and still see it isn't real.
 * Blocks that are already placed correctly are skipped.
 */
public final class GhostRenderer {
	private static final BlockDisplayContext DISPLAY_CONTEXT = BlockDisplayContext.create();
	private static final int TINT = ARGB.colorFromFloat(0.25f, 0.4f, 0.8f, 1.0f);
	private static final int OUTLINE = ARGB.colorFromFloat(0.9f, 0.4f, 0.8f, 1.0f);
	private static final Map<BlockState, BlockModelRenderState> MODELS = new HashMap<>();
	private static BlockModelResolver resolver;

	private GhostRenderer() {
	}

	public static void collectSubmits(LevelSubmitContext context) {
		BlockPos anchor = GhostBuild.anchor();
		Minecraft minecraft = Minecraft.getInstance();
		if (anchor == null || minecraft.level == null) {
			return;
		}

		if (resolver == null) {
			resolver = new BlockModelResolver(minecraft.getModelManager());
		}

		Vec3 camera = context.levelState().cameraRenderState.pos;
		PoseStack poseStack = context.poseStack();
		SubmitNodeCollector collector = context.submitNodeCollector();

		for (GhostBlock ghost : GhostBuild.blocks()) {
			BlockPos pos = anchor.offset(ghost.offset());
			if (minecraft.level.getBlockState(pos).is(ghost.state().getBlock())) {
				continue;
			}

			poseStack.pushPose();
			poseStack.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);

			BlockModelRenderState model = MODELS.computeIfAbsent(ghost.state(), state -> {
				BlockModelRenderState renderState = new BlockModelRenderState();
				resolver.update(renderState, state, DISPLAY_CONTEXT);
				return renderState;
			});
			model.submit(poseStack, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);

			VoxelShape shape = ghost.state().getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
			if (shape.isEmpty()) {
				shape = Shapes.block();
			}
			AABB box = shape.bounds().inflate(0.005);
			collector.submitCustomGeometry(poseStack, RenderTypes.debugFilledBox(),
					(pose, buffer) -> drawFilledBox(pose, buffer, box, TINT));
			collector.submitShapeOutline(poseStack, shape, RenderTypes.linesDepthBias(), OUTLINE, 2.0f, true);

			poseStack.popPose();
		}
	}

	/** Model render states hold resolved models; drop them when resources reload. */
	public static void invalidate() {
		MODELS.clear();
		resolver = null;
	}

	private static void drawFilledBox(PoseStack.Pose pose, VertexConsumer buffer, AABB box, int color) {
		float x0 = (float) box.minX, y0 = (float) box.minY, z0 = (float) box.minZ;
		float x1 = (float) box.maxX, y1 = (float) box.maxY, z1 = (float) box.maxZ;
		quad(pose, buffer, color, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0);
		quad(pose, buffer, color, x1, y0, z1, x0, y0, z1, x0, y1, z1, x1, y1, z1);
		quad(pose, buffer, color, x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1);
		quad(pose, buffer, color, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0);
		quad(pose, buffer, color, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1);
		quad(pose, buffer, color, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0);
	}

	private static void quad(PoseStack.Pose pose, VertexConsumer buffer, int color,
			float ax, float ay, float az, float bx, float by, float bz,
			float cx, float cy, float cz, float dx, float dy, float dz) {
		buffer.addVertex(pose, ax, ay, az).setColor(color);
		buffer.addVertex(pose, bx, by, bz).setColor(color);
		buffer.addVertex(pose, cx, cy, cz).setColor(color);
		buffer.addVertex(pose, dx, dy, dz).setColor(color);
	}
}
