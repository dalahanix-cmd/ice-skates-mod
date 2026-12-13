package com.example.iceskates;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Map;
import java.util.WeakHashMap;

public class SkatePhysics {
    private static final Map<Player, Double> SKATE_SPEED = new WeakHashMap<>();

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!player.getInventory().getArmor(0).is(IceSkatesMod.ICE_SKATES.get())) {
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
        if (player.horizontalCollision) SKATE_SPEED.put(player, actualSpeed);

        double currentSpeed = SKATE_SPEED.getOrDefault(player, actualSpeed);
        double maxSpeed = blockUnder.is(Blocks.BLUE_ICE) ? 0.90 : (blockUnder.is(Blocks.PACKED_ICE) ? 0.76 : 0.66);
        double pushForce = blockUnder.is(Blocks.BLUE_ICE) ? 0.032 : 0.025;

        float yawRad = (float) Math.toRadians(player.getYHeadRot());
        Vec3 lookDir = new Vec3(-Math.sin(yawRad), 0, Math.cos(yawRad)).normalize();

        // 1. Торможение на Shift (количество снежинок прямо пропорционально скорости)
        if (player.isShiftKeyDown()) {
            if (currentSpeed > 0.02) {
                double brakeSpeed = currentSpeed * 0.91;
                SKATE_SPEED.put(player, brakeSpeed);
                Vec3 dir = actualSpeed > 0.005 ? new Vec3(motion.x / actualSpeed, 0, motion.z / actualSpeed) : lookDir;
                player.setDeltaMovement(dir.x * brakeSpeed, motion.y, dir.z * brakeSpeed);

                if (player.level().isClientSide && brakeSpeed > 0.05) {
                    // От 1 снежинки на малой скорости до 10 снежинок за тик при торможении с максималки
                    int count = Math.max(1, (int) Math.round((brakeSpeed / maxSpeed) * 10.0));
                    double sprayPower = 0.08 + (brakeSpeed / maxSpeed) * 0.22;

                    for (int i = 0; i < count; i++) {
                        player.level().addParticle(ParticleTypes.SNOWFLAKE,
                                player.getX() + (player.getRandom().nextDouble() - 0.5) * 0.55,
                                player.getY() + 0.05,
                                player.getZ() + (player.getRandom().nextDouble() - 0.5) * 0.55,
                                dir.x * (brakeSpeed * 0.45) + (player.getRandom().nextDouble() - 0.5) * sprayPower,
                                0.05 + (brakeSpeed / maxSpeed) * 0.09,
                                dir.z * (brakeSpeed * 0.45) + (player.getRandom().nextDouble() - 0.5) * sprayPower);
                    }
                    if (player.tickCount % 4 == 0) {
                        player.level().playLocalSound(player.getX(), player.getY(), player.getZ(),
                                SoundEvents.SNOW_STEP, SoundSource.PLAYERS, 0.45F, 1.35F, false);
                    }
                }
            } else {
                SKATE_SPEED.put(player, 0.0);
                player.setDeltaMovement(0, motion.y, 0);
            }
            return;
        }

        // 2. Разгон на W
        if (player.zza > 0) {
            double newSpeed = Math.min(maxSpeed, currentSpeed + pushForce);
            SKATE_SPEED.put(player, newSpeed);
            Vec3 currentDir = actualSpeed > 0.005 ? new Vec3(motion.x / actualSpeed, 0, motion.z / actualSpeed) : lookDir;
            double turnWeight = Math.max(0.026, 0.065 - newSpeed * 0.045);
            Vec3 blendedDir = currentDir.scale(1.0 - turnWeight).add(lookDir.scale(turnWeight)).normalize();
            player.setDeltaMovement(blendedDir.x * newSpeed, motion.y, blendedDir.z * newSpeed);
        } else if (currentSpeed > 0.015) {
            // 3. Долгий накат по инерции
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

        // 4. Шлейф снежинок при обычном катании (чем быстрее едешь, тем больше частиц)
        double activeSpeed = SKATE_SPEED.getOrDefault(player, 0.0);
        if (player.level().isClientSide && activeSpeed > 0.12) {
            double speedRatio = Math.min(1.0, activeSpeed / maxSpeed);
            // На максимальной скорости спавнит 3-4 снежинки каждый тик, на средней — 1, на низкой — с вероятностью
            int trailCount = (int) (speedRatio * 3.5);
            if (trailCount == 0 && player.getRandom().nextFloat() < speedRatio * 1.5F) {
                trailCount = 1;
            }
            for (int i = 0; i < trailCount; i++) {
                player.level().addParticle(ParticleTypes.SNOWFLAKE,
                        player.getX() + (player.getRandom().nextDouble() - 0.5) * 0.4,
                        player.getY() + 0.03,
                        player.getZ() + (player.getRandom().nextDouble() - 0.5) * 0.4,
                        -motion.x * 0.2 + (player.getRandom().nextDouble() - 0.5) * 0.06,
                        0.03 + speedRatio * 0.04,
                        -motion.z * 0.2 + (player.getRandom().nextDouble() - 0.5) * 0.06);
            }
        }
    }
}
