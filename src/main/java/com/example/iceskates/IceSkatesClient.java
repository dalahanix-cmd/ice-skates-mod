package com.example.iceskates;

import net.minecraft.client.Minecraft;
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
import net.minecraft.tags.BlockTags;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = IceSkatesMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class IceSkatesClient {

    public static final ModelLayerLocation SKATES_LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(IceSkatesMod.MODID, "ice_skates"), "main");

    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(SKATES_LAYER, () -> {
            MeshDefinition mesh = HumanoidModel.createMesh(new CubeDeformation(0.25F), 0.0F);
            PartDefinition root = mesh.getRoot();

            // Правый конёк: нижняя точка лезвия ровно на Y = 12.0F (не проваливается в лёд)
            root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                    // 1. Высокое голенище ботинка (окрашиваемое)
                    .texOffs(0, 16).addBox(-2.0F, 5.2F, -2.0F, 4.0F, 4.3F, 4.0F, new CubeDeformation(0.32F))
                    // 2. Выступающий носок ботинка вперёд (окрашиваемый)
                    .texOffs(16, 16).addBox(-1.8F, 7.2F, -3.4F, 3.6F, 2.3F, 1.6F, new CubeDeformation(0.22F))
                    // 3. Подошва и каблук (слой overlay - тёмная кожа/резина)
                    .texOffs(32, 16).addBox(-2.1F, 9.7F, -3.5F, 4.2F, 0.8F, 5.7F)
                    // 4. Передняя и задняя металлические стойки (стаканы)
                    .texOffs(32, 24).addBox(-0.6F, 10.5F, -2.6F, 1.2F, 0.8F, 1.2F)
                    .texOffs(32, 24).addBox(-0.6F, 10.5F, 0.8F, 1.2F, 0.8F, 1.2F)
                    // 5. Тонкое стальное лезвие и загнутый передний носок (ровно по уровню земли Y=12.0)
                    .texOffs(0, 26).addBox(-0.35F, 11.3F, -4.0F, 0.7F, 0.7F, 6.8F)
                    .texOffs(16, 26).addBox(-0.35F, 10.7F, -4.4F, 0.7F, 0.8F, 0.6F),
                    PartPose.offset(-1.9F, 12.0F, 0.0F));

            // Левый конёк (зеркальная копия)
            root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                    .texOffs(0, 16).mirror().addBox(-2.0F, 5.2F, -2.0F, 4.0F, 4.3F, 4.0F, new CubeDeformation(0.32F))
                    .texOffs(16, 16).mirror().addBox(-1.8F, 7.2F, -3.4F, 3.6F, 2.3F, 1.6F, new CubeDeformation(0.22F))
                    .texOffs(32, 16).addBox(-2.1F, 9.7F, -3.5F, 4.2F, 0.8F, 5.7F)
                    .texOffs(32, 24).addBox(-0.6F, 10.5F, -2.6F, 1.2F, 0.8F, 1.2F)
                    .texOffs(32, 24).addBox(-0.6F, 10.5F, 0.8F, 1.2F, 0.8F, 1.2F)
                    .texOffs(0, 26).addBox(-0.35F, 11.3F, -4.0F, 0.7F, 0.7F, 6.8F)
                    .texOffs(16, 26).addBox(-0.35F, 10.7F, -4.4F, 0.7F, 0.8F, 0.6F),
                    PartPose.offset(1.9F, 12.0F, 0.0F));

            return LayerDefinition.create(mesh, 64, 32);
        });
    }

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            private HumanoidModel<LivingEntity> model;

            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
                if (model == null) {
                    ModelPart part = Minecraft.getInstance().getEntityModels().bakeLayer(SKATES_LAYER);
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

    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> {
            if (tintIndex == 0) {
                return DyedItemColor.getOrDefault(stack, FastColor.ARGB32.color(255, 245, 245, 250));
            }
            return 0xFFFFFFFF;
        }, IceSkatesMod.ICE_SKATES.get());
    }

    @net.neoforged.fml.common.EventBusSubscriber(modid = IceSkatesMod.MODID, value = Dist.CLIENT)
    public static class PlayerClientEvents {
        @SubscribeEvent
        public static void onMovementInput(MovementInputUpdateEvent event) {
            Player player = event.getEntity();
            if (player.getInventory().getArmor(0).is(IceSkatesMod.ICE_SKATES.get())) {
                BlockState under = player.level().getBlockState(player.getBlockPosBelowThatAffectsMyMovement());
                if (under.is(BlockTags.ICE) && player.onGround()) {
                    event.getInput().leftImpulse = 0.0F;
                    event.getInput().left = false;
                    event.getInput().right = false;
                    if (event.getInput().forwardImpulse < 0.0F) {
                        event.getInput().forwardImpulse = 0.0F;
                        event.getInput().down = false;
                    }
                }
            }
        }

        @SubscribeEvent
        public static void onClientTickPost(ClientTickEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return;

            for (Player player : mc.level.players()) {
                if (player.getInventory().getArmor(0).is(IceSkatesMod.ICE_SKATES.get())) {
                    BlockState under = player.level().getBlockState(player.getBlockPosBelowThatAffectsMyMovement());
                    if (under.is(BlockTags.ICE) && player.onGround()) {
                        float targetWalkSpeed = player.zza > 0 ? 0.22F : 0.03F;
                        if (player.walkAnimation.speed() > targetWalkSpeed) {
                            player.walkAnimation.setSpeed(targetWalkSpeed);
                        }
                    }
                }
            }
        }
    }
}
