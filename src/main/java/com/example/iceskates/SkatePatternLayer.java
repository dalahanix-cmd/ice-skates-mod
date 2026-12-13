package com.example.iceskates;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public class SkatePatternLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static HumanoidModel<LivingEntity> patternModel;

    public SkatePatternLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        ItemStack boots = player.getInventory().getArmor(0);
        if (!boots.is(IceSkatesMod.ICE_SKATES.get())) return;

        CustomData data = boots.get(DataComponents.CUSTOM_DATA);
        if (data == null) return;

        CompoundTag tag = data.copyTag();
        if (!tag.contains("SkatePattern")) return;

        String patternId = tag.getString("SkatePattern");
        int color = tag.contains("SkatePatternColor") ? (tag.getInt("SkatePatternColor") | 0xFF000000) : 0xFFFFEE00;

        if (patternModel == null) {
            ModelPart part = Minecraft.getInstance().getEntityModels().bakeLayer(IceSkatesClient.SKATES_PATTERN_LAYER);
            patternModel = new HumanoidModel<>(part);
        }

        @SuppressWarnings("unchecked")
        PlayerModel<LivingEntity> parent = (PlayerModel<LivingEntity>) (Object) this.getParentModel();
        parent.copyPropertiesTo(patternModel);
        patternModel.setAllVisible(false);
        patternModel.rightLeg.visible = true;
        patternModel.leftLeg.visible = true;

        ResourceLocation texture = ResourceLocation.fromNamespaceAndPath(IceSkatesMod.MODID, "textures/models/armor/pattern_" + patternId + ".png");
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(texture));
        patternModel.renderToBuffer(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY, color);
    }
}
