package mod.pbj.client.render.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import mod.pbj.tactical.TacticalEquipmentHandler;
import mod.pbj.tactical.TacticalEquipmentHelper;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.DyeableArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.ForgeHooksClient;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraft.client.renderer.entity.ItemRenderer;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

@OnlyIn(Dist.CLIENT)
public class TacticalEquipmentArmorLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
	private final HumanoidModel<AbstractClientPlayer> innerModel;
	private final HumanoidModel<AbstractClientPlayer> outerModel;

	public TacticalEquipmentArmorLayer(PlayerRenderer parent, EntityRenderersEvent.AddLayers event, boolean slim) {
		super(parent);
		this.innerModel = new HumanoidModel<>(event.getEntityModels().bakeLayer(slim ? ModelLayers.PLAYER_SLIM_INNER_ARMOR : ModelLayers.PLAYER_INNER_ARMOR));
		this.outerModel = new HumanoidModel<>(event.getEntityModels().bakeLayer(slim ? ModelLayers.PLAYER_SLIM_OUTER_ARMOR : ModelLayers.PLAYER_OUTER_ARMOR));
	}

	@Override
	public void render(@Nonnull PoseStack poseStack, @Nonnull MultiBufferSource bufferSource, int packedLight,
					   @Nonnull AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float partialTicks,
					   float ageInTicks, float netHeadYaw, float headPitch) {
		TacticalEquipmentHandler handler = TacticalEquipmentHelper.getHandler(player);
		if (handler == null) {
			return;
		}

		int slots = handler.getSlots();
		for (int i = 0; i < slots; ++i) {
			ItemStack stack = handler.getStackInSlot(i);
			if (!(stack.getItem() instanceof ArmorItem armorItem)) {
				continue;
			}

			EquipmentSlot slot = TacticalEquipmentHelper.toEquipmentSlot(i);
			renderArmorPiece(poseStack, bufferSource, packedLight, player, limbSwing, limbSwingAmount,
				partialTicks, ageInTicks, netHeadYaw, headPitch, stack, armorItem, slot);
		}
	}

	private void renderArmorPiece(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight,
								  AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float partialTicks,
								  float ageInTicks, float netHeadYaw, float headPitch, ItemStack stack,
								  ArmorItem armorItem, EquipmentSlot slot) {
		HumanoidModel<AbstractClientPlayer> baseModel = getModelForSlot(slot);
		this.getParentModel().copyPropertiesTo(baseModel);
		setPartVisibility(baseModel, slot);

		Model resolvedModel = ForgeHooksClient.getArmorModel(player, stack, slot, baseModel);
		HumanoidModel<AbstractClientPlayer> armorModel;
		if (resolvedModel == baseModel) {
			armorModel = baseModel;
		} else if (resolvedModel instanceof HumanoidModel<?>) {
			@SuppressWarnings("unchecked")
			HumanoidModel<AbstractClientPlayer> casted = (HumanoidModel<AbstractClientPlayer>) resolvedModel;
			armorModel = casted;
		} else {
			return;
		}

		if (armorModel != baseModel) {
			ForgeHooksClient.copyModelProperties(baseModel, armorModel);
			setPartVisibility(armorModel, slot);
		}

		boolean glint = stack.hasFoil();
		if (armorItem instanceof DyeableArmorItem dyeable) {
			int color = dyeable.getColor(stack);
			float red = (float)(color >> 16 & 255) / 255.0F;
			float green = (float)(color >> 8 & 255) / 255.0F;
			float blue = (float)(color & 255) / 255.0F;
			renderModel(poseStack, bufferSource, packedLight, glint, armorModel,
				getArmorResource(player, stack, armorItem, slot, null), red, green, blue);
			renderModel(poseStack, bufferSource, packedLight, glint, armorModel,
				getArmorResource(player, stack, armorItem, slot, "overlay"), 1.0F, 1.0F, 1.0F);
		} else {
			renderModel(poseStack, bufferSource, packedLight, glint, armorModel,
				getArmorResource(player, stack, armorItem, slot, null), 1.0F, 1.0F, 1.0F);
		}
	}

	private void renderModel(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight,
							  boolean glint, HumanoidModel<AbstractClientPlayer> model, ResourceLocation texture,
							  float red, float green, float blue) {
		if (texture == null) {
			return;
		}

		VertexConsumer vertexConsumer = ItemRenderer.getArmorFoilBuffer(bufferSource, RenderType.armorCutoutNoCull(texture), false, glint);
		model.renderToBuffer(poseStack, vertexConsumer, packedLight, OverlayTexture.NO_OVERLAY, red, green, blue, 1.0F);
	}

	private ResourceLocation getArmorResource(AbstractClientPlayer player, ItemStack stack, ArmorItem armorItem, EquipmentSlot slot, @Nullable String type) {
		String materialName = armorItem.getMaterial().getName();
		String namespace = "minecraft";
		int colon = materialName.indexOf(':');
		if (colon != -1) {
			namespace = materialName.substring(0, colon);
			materialName = materialName.substring(colon + 1);
		}

		String layer = slot == EquipmentSlot.LEGS ? "2" : "1";
		String basePath = namespace + ":textures/models/armor/" + materialName + "_layer_" + layer + (type == null ? "" : "_" + type) + ".png";
		String resolved = ForgeHooksClient.getArmorTexture(player, stack, basePath, slot, type);
		return resolved != null ? ResourceLocation.tryParse(resolved) : null;
	}

	private HumanoidModel<AbstractClientPlayer> getModelForSlot(EquipmentSlot slot) {
		return slot == EquipmentSlot.LEGS ? this.innerModel : this.outerModel;
	}

	private void setPartVisibility(HumanoidModel<?> model, EquipmentSlot slot) {
		model.setAllVisible(false);
		switch (slot) {
			case HEAD -> {
				model.head.visible = true;
				model.hat.visible = true;
			}
			case CHEST -> {
				model.body.visible = true;
				model.rightArm.visible = true;
				model.leftArm.visible = true;
			}
			case LEGS -> {
				model.body.visible = true;
				model.rightLeg.visible = true;
				model.leftLeg.visible = true;
			}
			case FEET -> {
				model.rightLeg.visible = true;
				model.leftLeg.visible = true;
			}
			default -> {
			}
		}
	}
}
