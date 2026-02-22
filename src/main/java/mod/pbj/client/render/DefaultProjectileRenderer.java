package mod.pbj.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import mod.pbj.PbjCommand;
import mod.pbj.entity.ProjectileBulletEntity;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class DefaultProjectileRenderer extends EntityRenderer<ProjectileBulletEntity> {
	private static final ResourceLocation TRACER_TEXTURE =
		ResourceLocation.fromNamespaceAndPath("pointblank", "textures/effect/tracers2.png");
	private static final float TRACER_WIDTH = 0.5f;
	private static final float TRACER_LENGTH = 0.5f;
	private final RenderType renderType;

	public DefaultProjectileRenderer(EntityRendererProvider.Context pContext) {
		super(pContext);
		// Create a render type with additive blending for bright tracers
		this.renderType = RenderTypeProvider.getInstance().getMuzzleFlashRenderType(TRACER_TEXTURE);
	}

	@Override
	public void render(
		ProjectileBulletEntity pEntity,
		float pEntityYaw,
		float pPartialTick,
		PoseStack pPoseStack,
		MultiBufferSource pBuffer,
		int pPackedLight) {
		// Get camera and calculate positions
		Minecraft mc = Minecraft.getInstance();
		Camera camera = mc.gameRenderer.getMainCamera();

		// Get entity velocity to determine direction
		Vec3 velocity = pEntity.getDeltaMovement();
		if (velocity.lengthSqr() < 0.0001) {
			return; // Don't render if not moving
		}

		Vec3 direction = velocity.normalize();

		// Calculate rotation to align tracer with bullet direction
		Quaternionf rotation =
			new Quaternionf().rotateTo(0.0F, 0.0F, -1.0F, (float)direction.x, (float)direction.y, (float)direction.z);

		pPoseStack.pushPose();

		// The PoseStack is already translated to the interpolated position (lerp(xo,
		// x)).
		// But we want to use the passed entity's position and pPartialTick to have it
		// keep moving
		// even between game ticks (extrapolation).
		double lerpX = Mth.lerp(pPartialTick, pEntity.xo, pEntity.getX());
		double lerpY = Mth.lerp(pPartialTick, pEntity.yo, pEntity.getY());
		double lerpZ = Mth.lerp(pPartialTick, pEntity.zo, pEntity.getZ());

		double exactX = pEntity.getX() + velocity.x * pPartialTick;
		double exactY = pEntity.getY() + velocity.y * pPartialTick;
		double exactZ = pEntity.getZ() + velocity.z * pPartialTick;

		pPoseStack.translate(exactX - lerpX, exactY - lerpY, exactZ - lerpZ);

		// Get vertex consumer
		VertexConsumer vertexConsumer = pBuffer.getBuffer(this.renderType);

		// Render EXACTLY like DetachedProjectileEffect
		int numBlades = 2;
		boolean isFaceEnabled = PbjCommand.getBoolean("isFaceEnabled", true);
		int lightColor = 240; // Glow enabled

		Quaternionf faceRotation = new Quaternionf(camera.rotation());
		if (isFaceEnabled) {
			renderFace(pPoseStack, faceRotation, vertexConsumer, lightColor);
		}

		if (numBlades > 0) {
			float bladeStep = 180.0F / (float)numBlades;
			for (int k = 0; k < numBlades; ++k) {
				Quaternionf bladeQuaternion = new Quaternionf(rotation);
				float bladeRoll = (float)k * bladeStep;
				bladeQuaternion.rotateZ(bladeRoll * ((float)Math.PI / 180F));
				renderBlade(pPoseStack, vertexConsumer, bladeQuaternion, lightColor);
			}
		}

		pPoseStack.popPose();
	}

	private void renderFace(PoseStack poseStack, Quaternionf rotation, VertexConsumer vertexConsumer, int lightColor) {
		float halfWidth = TRACER_WIDTH * 0.5F;

		// UV coordinates for the face (0.75 to 1.0)
		float u0 = 0.75F;
		float v0 = 0.0F;
		float u1 = 1.0F;
		float v1 = 1.0F;

		float r = 1.0F;
		float g = 1.0F;
		float b = 1.0F;
		float alpha = 1.0F;

		Vector3f[] avector3f = new Vector3f[] {
			new Vector3f(-halfWidth, -halfWidth, 0.0F),
			new Vector3f(-halfWidth, halfWidth, 0.0F),
			new Vector3f(halfWidth, halfWidth, 0.0F),
			new Vector3f(halfWidth, -halfWidth, 0.0F)};

		for (int i = 0; i < 4; ++i) {
			avector3f[i].rotate(rotation);
		}

		Matrix4f matrix = poseStack.last().pose();
		int faceBrightness = 2;

		for (int k = 0; k < faceBrightness; ++k) {
			vertexConsumer.vertex(matrix, avector3f[0].x(), avector3f[0].y(), avector3f[0].z())
				.color(r, g, b, alpha)
				.uv(u1, v1)
				.uv2(lightColor)
				.endVertex();
			vertexConsumer.vertex(matrix, avector3f[1].x(), avector3f[1].y(), avector3f[1].z())
				.color(r, g, b, alpha)
				.uv(u1, v0)
				.uv2(lightColor)
				.endVertex();
			vertexConsumer.vertex(matrix, avector3f[2].x(), avector3f[2].y(), avector3f[2].z())
				.color(r, g, b, alpha)
				.uv(u0, v0)
				.uv2(lightColor)
				.endVertex();
			vertexConsumer.vertex(matrix, avector3f[3].x(), avector3f[3].y(), avector3f[3].z())
				.color(r, g, b, alpha)
				.uv(u0, v1)
				.uv2(lightColor)
				.endVertex();
		}
	}

	private void renderBlade(PoseStack poseStack, VertexConsumer vertexConsumer, Quaternionf rotation, int lightColor) {
		float beamSegmentWidth = TRACER_WIDTH * 0.5F;
		float beamSegmentLengthHalf = TRACER_LENGTH * 0.5F;

		// UV coordinates for the blade (0.0 to 0.75)
		float u0 = 0.0F;
		float v0 = 0.0F;
		float u1 = 0.75F;
		float v1 = 1.0F;

		float r = 1.0F;
		float g = 1.0F;
		float b = 1.0F;
		float alpha = 1.0F;

		Vector3f[] avector3f = new Vector3f[] {
			new Vector3f(0.0F, beamSegmentWidth, beamSegmentLengthHalf),
			new Vector3f(0.0F, beamSegmentWidth, -beamSegmentLengthHalf),
			new Vector3f(0.0F, -beamSegmentWidth, -beamSegmentLengthHalf),
			new Vector3f(0.0F, -beamSegmentWidth, beamSegmentLengthHalf)};

		for (int i = 0; i < 4; ++i) {
			avector3f[i].rotate(rotation);
		}

		Matrix4f matrix = poseStack.last().pose();
		int bladeBrightness = 2;

		for (int k = 0; k < bladeBrightness; ++k) {
			vertexConsumer.vertex(matrix, avector3f[0].x(), avector3f[0].y(), avector3f[0].z())
				.color(r, g, b, alpha)
				.uv(u1, v1)
				.uv2(lightColor)
				.endVertex();
			vertexConsumer.vertex(matrix, avector3f[1].x(), avector3f[1].y(), avector3f[1].z())
				.color(r, g, b, alpha)
				.uv(u1, v0)
				.uv2(lightColor)
				.endVertex();
			vertexConsumer.vertex(matrix, avector3f[2].x(), avector3f[2].y(), avector3f[2].z())
				.color(r, g, b, alpha)
				.uv(u0, v0)
				.uv2(lightColor)
				.endVertex();
			vertexConsumer.vertex(matrix, avector3f[3].x(), avector3f[3].y(), avector3f[3].z())
				.color(r, g, b, alpha)
				.uv(u0, v1)
				.uv2(lightColor)
				.endVertex();
		}
	}

	@Override
	public ResourceLocation getTextureLocation(ProjectileBulletEntity defaultBulletProjectile) {
		return TRACER_TEXTURE;
	}
}
