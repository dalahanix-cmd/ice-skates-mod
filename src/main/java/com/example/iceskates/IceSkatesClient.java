package com.example.iceskates;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = IceSkatesMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class IceSkatesClient {

    public static final ModelLayerLocation SKATES_LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(IceSkatesMod.MODID, "ice_skates"), "main");

    // Регистрация 3D-геометрии ботинка с металлическими стойками и лезвием
    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(SKATES_LAYER, () -> {
            MeshDefinition mesh = HumanoidModel.createMesh(new CubeDeformation(0.5F), 0.0F);
            PartDefinition root = mesh.getRoot();

            // Правый конёк: ботинок + две стойки + лезвие
            PartDefinition rightLeg = root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                    .texOffs(0, 16).addBox(-2.0F, 6.0F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.55F))
                    .texOffs(16, 16).addBox(-0.5F, 12.5F, -2.2F, 1.0F, 1.5F, 1.0F)
                    .texOffs(16, 16).addBox(-0.5F, 12.5F, 1.2F, 1.0F, 1.5F, 1.0F)
                    .texOffs(0, 26).addBox(-0.5F, 14.0F, -3.5F, 1.0F, 1.0F, 7.0F),
                    PartPose.offset(-1.9F, 12.0F, 0.0F));

            // Левый конёк: ботинок + две стойки + лезвие
            PartDefinition leftLeg = root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                    .texOffs(0, 16).mirror().addBox(-2.0F, 6.0F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.55F))
                    .texOffs(16, 16).addBox(-0.5F, 12.5F, -2.2F, 1.0F, 1.5F, 1.0F)
                    .texOffs(16, 16).addBox(-0.5F, 12.5F, 1.2F, 1.0F, 1.5F, 1.0F)
                    .texOffs(0, 26).addBox(-0.5F, 14.0F, -3.5F, 1.0F, 1.0F, 7.0F),
                    PartPose.offset(1.9F, 12.0F, 0.0F));

            return LayerDefinition.create(mesh, 64, 32);
        });
    }

    // Привязка нашей 3D-модели к предмету коньков
    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            private HumanoidModel<?> model;

            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
                if (model == null) {
                    ModelPart part = net.minecraft.client.Minecraft.getInstance().getEntityModels().bakeLayer(SKATES_LAYER);
                    model = new HumanoidModel<>(part);
                }
                return model;
            }

            @Override
            public int getArmorLayerTintColor(ItemStack stack, LivingEntity entity, net.minecraft.world.item.ArmorMaterial.Layer layer, int layerIdx, int fallbackColor) {
                if (layer.dyeable()) {
                    return DyedItemColor.getOrDefault(stack, FastColor.ARGB32.color(255, 245, 245, 250));
                }
                return 0xFFFFFFFF;
            }
        }, IceSkatesMod.ICE_SKATES.get());
    }

    // Окрашивание иконки коньков в инвентаре (слой 0 — ботинок, слой 1 — стальное лезвие)
    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> {
            if (tintIndex == 0) {
                return DyedItemColor.getOrDefault(stack, FastColor.ARGB32.color(255, 245, 245, 250));
            }
            return 0xFFFFFFFF;
        }, IceSkatesMod.ICE_SKATES.get());
    }
}
