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

import dev.jedrichards.redstonetutor.content.BlockSpec;
import dev.jedrichards.redstonetutor.session.ActiveBuild;
import dev.jedrichards.redstonetutor.session.Session;

/**
 * Draws the ghost build up to the current step: each missing block as its real model plus a
 * light-blue translucent box and outline, so you can tell a torch from a repeater and still see
 * it isn't real. A block that's there but wrong (wrong block, or facing the wrong way) gets a red
 * box. Blocks placed correctly are skipped; later steps stay hidden until you get to them.
 */
public final class GhostRenderer {
	private static final BlockDisplayContext DISPLAY_CONTEXT = BlockDisplayContext.create();
	private static final int TINT = ARGB.colorFromFloat(0.25f, 0.4f, 0.8f, 1.0f);
	private static final int OUTLINE = ARGB.colorFromFloat(0.9f, 0.4f, 0.8f, 1.0f);
	private static final int WRONG_TINT = ARGB.colorFromFloat(0.35f, 1.0f, 0.2f, 0.2f);
	private static final int WRONG_OUTLINE = ARGB.colorFromFloat(1.0f, 1.0f, 0.2f, 0.2f);
	private static final Map<BlockState, BlockModelRenderState> MODELS = new HashMap<>();
	private static BlockModelResolver resolver;

	private GhostRenderer() {
	}

	public static void collectSubmits(LevelSubmitContext context) {
		ActiveBuild build = Session.active();
		Minecraft minecraft = Minecraft.getInstance();
		if (build == null || minecraft.level == null || Session.phase() != Session.Phase.BUILDING) {
			return;
		}

		if (resolver == null) {
			resolver = new BlockModelResolver(minecraft.getModelManager());
		}

		Vec3 camera = context.levelState().cameraRenderState.pos;
		PoseStack poseStack = context.poseStack();
		SubmitNodeCollector collector = context.submitNodeCollector();
		int lastStep = Math.min(Session.step(), build.spec().steps().size() - 1);

		for (int i = 0; i <= lastStep; i++) {
			for (BlockSpec block : build.spec().steps().get(i).blocks()) {
				ActiveBuild.Status status = build.status(minecraft.level, block);
				if (status == ActiveBuild.Status.PLACED) {
					continue;
				}
				boolean wrong = status == ActiveBuild.Status.WRONG;
				BlockPos pos = build.worldPos(block);
				BlockState state = build.expectedState(block);

				poseStack.pushPose();
				poseStack.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);

				if (!wrong) {
					// Drawing the model inside the wrong block would just z-fight with it.
					BlockModelRenderState model = MODELS.computeIfAbsent(state, s -> {
						BlockModelRenderState renderState = new BlockModelRenderState();
						resolver.update(renderState, s, DISPLAY_CONTEXT);
						return renderState;
					});
					model.submit(poseStack, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
				}

				VoxelShape shape = wrong ? Shapes.block() : state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
				if (shape.isEmpty()) {
					shape = Shapes.block();
				}
				AABB box = shape.bounds().inflate(0.005);
				int tint = wrong ? WRONG_TINT : TINT;
				collector.submitCustomGeometry(poseStack, RenderTypes.debugFilledBox(),
						(pose, buffer) -> drawFilledBox(pose, buffer, box, tint));
				collector.submitShapeOutline(poseStack, shape, RenderTypes.linesDepthBias(), wrong ? WRONG_OUTLINE : OUTLINE, 2.0f, true);

				poseStack.popPose();
			}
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
