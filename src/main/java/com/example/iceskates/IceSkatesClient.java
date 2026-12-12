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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = IceSkatesMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class IceSkatesClient {

    public static final ModelLayerLocation SKATES_LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(IceSkatesMod.MODID, "ice_skates"), "main");

    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(SKATES_LAYER, () -> {
            MeshDefinition mesh = HumanoidModel.createMesh(new CubeDeformation(0.5F), 0.0F);
            PartDefinition root = mesh.getRoot();

            root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                    .texOffs(0, 16).addBox(-2.0F, 6.0F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.55F))
                    .texOffs(16, 16).addBox(-0.5F, 12.5F, -2.2F, 1.0F, 1.5F, 1.0F)
                    .texOffs(16, 16).addBox(-0.5F, 12.5F, 1.2F, 1.0F, 1.5F, 1.0F)
                    .texOffs(0, 26).addBox(-0.5F, 14.0F, -3.5F, 1.0F, 1.0F, 7.0F),
                    PartPose.offset(-1.9F, 12.0F, 0.0F));

            root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                    .texOffs(0, 16).mirror().addBox(-2.0F, 6.0F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.55F))
                    .texOffs(16, 16).addBox(-0.5F, 12.5F, -2.2F, 1.0F, 1.5F, 1.0F)
                    .texOffs(16, 16).addBox(-0.5F, 12.5F, 1.2F, 1.0F, 1.5F, 1.0F)
                    .texOffs(0, 26).addBox(-0.5F, 14.0F, -3.5F, 1.0F, 1.0F, 7.0F),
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
                    model = new HumanoidModel<LivingEntity>(part) {
                        @Override
                        public void setupAnim(LivingEntity living, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
                            super.setupAnim(living, limbSwing * 0.25F, limbSwingAmount * 0.45F, ageInTicks, netHeadYaw, headPitch);

                            if (living instanceof Player p && p.onGround()) {
                                BlockState under = p.level().getBlockState(p.getBlockPosBelowThatAffectsMyMovement());
                                if (under.is(BlockTags.ICE)) {
                                    if (p.zza > 0) {
                                        float slowWave = Mth.sin(ageInTicks * 0.14F) * 0.32F;
                                        this.rightLeg.xRot = slowWave;
                                        this.leftLeg.xRot = -slowWave;
                                        this.rightLeg.zRot = Math.max(0.0F, -slowWave * 0.35F);
                                        this.leftLeg.zRot = Math.min(0.0F, -slowWave * 0.35F);
                                    } else {
                                        this.rightLeg.xRot = -0.08F;
                                        this.leftLeg.xRot = 0.08F;
                                        this.rightLeg.zRot = 0.04F;
                                        this.leftLeg.zRot = -0.04F;
                                    }
                                }
                            }
                        }
                    };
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
        // Полностью отключаем клавиши влево (A), вправо (D) и назад (S), когда игрок в коньках на льду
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

        // Замедляем анимацию самих ног скина игрока
        @SubscribeEvent
        public static void onRenderLivingPre(RenderLivingEvent.Pre<?, ?> event) {
            if (event.getEntity() instanceof Player player && player.getInventory().getArmor(0).is(IceSkatesMod.ICE_SKATES.get())) {
                BlockState under = player.level().getBlockState(player.getBlockPosBelowThatAffectsMyMovement());
                if (under.is(BlockTags.ICE) && player.onGround()) {
                    if (event.getRenderer().getModel() instanceof HumanoidModel<?> playerModel) {
                        float age = player.tickCount + event.getPartialTick();
                        if (player.zza > 0) {
                            float slowWave = Mth.sin(age * 0.14F) * 0.32F;
                            playerModel.rightLeg.xRot = slowWave;
                            playerModel.leftLeg.xRot = -slowWave;
                            playerModel.rightPants.xRot = slowWave;
                            playerModel.leftPants.xRot = -slowWave;
                        } else {
                            playerModel.rightLeg.xRot = -0.08F;
                            playerModel.leftLeg.xRot = 0.08F;
                            playerModel.rightPants.xRot = -0.08F;
                            playerModel.leftPants.xRot = 0.08F;
                        }
                    }
                }
            }
        }
    }
}
