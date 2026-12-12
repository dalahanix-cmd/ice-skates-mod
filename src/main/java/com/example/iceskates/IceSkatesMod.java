package com.example.iceskates;

import net.minecraft.Util;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

@Mod(IceSkatesMod.MODID)
public class IceSkatesMod {
    public static final String MODID = "iceskates";

    // Храним реальную скорость наката для каждого игрока, чтобы Minecraft не гасил её своим трением
    private static final Map<Player, Double> SKATE_SPEED = new WeakHashMap<>();

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, MODID);

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> SKATES_MATERIAL = ARMOR_MATERIALS.register("skates",
            () -> new ArmorMaterial(
                    Util.make(new EnumMap<>(ArmorItem.Type.class), map -> {
                        map.put(ArmorItem.Type.BOOTS, 2);
                        map.put(ArmorItem.Type.LEGGINGS, 0);
                        map.put(ArmorItem.Type.CHESTPLATE, 0);
                        map.put(ArmorItem.Type.HELMET, 0);
                        map.put(ArmorItem.Type.BODY, 0);
                    }),
                    15,
                    SoundEvents.ARMOR_EQUIP_LEATHER,
                    () -> Ingredient.of(Items.IRON_INGOT),
                    List.of(
                            new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(MODID, "skates"), "", true),
                            new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(MODID, "skates"), "_overlay", false)
                    ),
                    0.0F,
                    0.0F
            ));

    public static final DeferredItem<ArmorItem> ICE_SKATES = ITEMS.register("ice_skates",
            () -> new ArmorItem(SKATES_MATERIAL, ArmorItem.Type.BOOTS, new Item.Properties().durability(ArmorItem.Type.BOOTS.getDurability(15))));

    public IceSkatesMod(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
        ARMOR_MATERIALS.register(modEventBus);

        modEventBus.addListener(this::addCreative);
        NeoForge.EVENT_BUS.addListener(this::onPlayerTick);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT || event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ICE_SKATES);
        }
    }

    private void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!player.getInventory().getArmor(0).is(ICE_SKATES.get())) {
            SKATE_SPEED.remove(player);
            return;
        }

        BlockState blockUnder = player.level().getBlockState(player.getBlockPosBelowThatAffectsMyMovement());
        if (!blockUnder.is(BlockTags.ICE) || !player.onGround()) {
            SKATE_SPEED.remove(player);
            return;
        }

        Vec3 motion = player.getDeltaMovement();
        double actualSpeed = Math.hypot(motion.x, motion.z);

        // Если игрок врезался в стену или блок — сбрасываем накопленную скорость
        if (player.horizontalCollision) {
            SKATE_SPEED.put(player, actualSpeed);
        }

        double currentSpeed = SKATE_SPEED.getOrDefault(player, actualSpeed);

        double maxSpeed = blockUnder.is(Blocks.BLUE_ICE) ? 0.90 : (blockUnder.is(Blocks.PACKED_ICE) ? 0.76 : 0.66);
        double pushForce = blockUnder.is(Blocks.BLUE_ICE) ? 0.032 : 0.025;

        float yawRad = (float) Math.toRadians(player.getYHeadRot());
        Vec3 lookDir = new Vec3(-Math.sin(yawRad), 0, Math.cos(yawRad)).normalize();

        // 1. Торможение на Shift
        if (player.isShiftKeyDown()) {
            if (currentSpeed > 0.02) {
                double brakeSpeed = currentSpeed * 0.91;
                SKATE_SPEED.put(player, brakeSpeed);

                Vec3 dir = actualSpeed > 0.005 ? new Vec3(motion.x / actualSpeed, 0, motion.z / actualSpeed) : lookDir;
                player.setDeltaMovement(dir.x * brakeSpeed, motion.y, dir.z * brakeSpeed);

                if (player.level().isClientSide && brakeSpeed > 0.08) {
                    for (int i = 0; i < 2; i++) {
                        player.level().addParticle(
                                ParticleTypes.SNOWFLAKE,
                                player.getX() + (player.getRandom().nextDouble() - 0.5) * 0.45,
                                player.getY() + 0.05,
                                player.getZ() + (player.getRandom().nextDouble() - 0.5) * 0.45,
                                motion.x * 0.35 + (player.getRandom().nextDouble() - 0.5) * 0.12,
                                0.06,
                                motion.z * 0.35 + (player.getRandom().nextDouble() - 0.5) * 0.12
                        );
                    }
                    if (player.tickCount % 5 == 0) {
                        player.level().playLocalSound(player.getX(), player.getY(), player.getZ(),
                                SoundEvents.SNOW_STEP, SoundSource.PLAYERS, 0.4F, 1.35F, false);
                    }
                }
            } else {
                SKATE_SPEED.put(player, 0.0);
                player.setDeltaMovement(0, motion.y, 0);
            }
            return;
        }

        // 2. Разгон на W + тяжёлые широкие повороты мышью
        if (player.zza > 0) {
            double newSpeed = Math.min(maxSpeed, currentSpeed + pushForce);
            SKATE_SPEED.put(player, newSpeed);

            Vec3 currentDir = actualSpeed > 0.005 ? new Vec3(motion.x / actualSpeed, 0, motion.z / actualSpeed) : lookDir;
            double turnWeight = Math.max(0.026, 0.065 - newSpeed * 0.045);
            Vec3 blendedDir = currentDir.scale(1.0 - turnWeight).add(lookDir.scale(turnWeight)).normalize();

            player.setDeltaMovement(blendedDir.x * newSpeed, motion.y, blendedDir.z * newSpeed);
        } else if (currentSpeed > 0.015) {
            // 3. Настоящий долгий накат по инерции после отпускания W
            double friction = blockUnder.is(Blocks.BLUE_ICE) ? 0.996 : 0.993;
            double glideSpeed = currentSpeed * friction;
            SKATE_SPEED.put(player, glideSpeed);

            Vec3 currentDir = actualSpeed > 0.005 ? new Vec3(motion.x / actualSpeed, 0, motion.z / actualSpeed) : lookDir;
            double turnWeight = Math.max(0.022, 0.055 - glideSpeed * 0.038);
            Vec3 glideDir = currentDir.scale(1.0 - turnWeight).add(lookDir.scale(turnWeight)).normalize();

            player.setDeltaMovement(glideDir.x * glideSpeed, motion.y, glideDir.z * glideSpeed);
        } else {
            SKATE_SPEED.put(player, 0.0);
        }

        // Лёгкая снежная пыль при скольжении
        if (player.level().isClientSide && currentSpeed > 0.25 && player.getRandom().nextFloat() < 0.35F) {
            player.level().addParticle(
                    ParticleTypes.SNOWFLAKE,
                    player.getX() + (player.getRandom().nextDouble() - 0.5) * 0.3,
                    player.getY() + 0.03,
                    player.getZ() + (player.getRandom().nextDouble() - 0.5) * 0.3,
                    -motion.x * 0.15, 0.03, -motion.z * 0.15
            );
        }
    }
}
