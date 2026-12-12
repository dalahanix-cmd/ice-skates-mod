package com.example.iceskates;

import net.minecraft.Util;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.Ingredient;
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

@Mod(IceSkatesMod.MODID)
public class IceSkatesMod {
    public static final String MODID = "iceskates";

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, MODID);

    // Материал коньков с поддержкой двух слоёв (окрашиваемый ботинок + стальное лезвие)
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

    // Регистрация самих коньков (слот ботинок)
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

    // Физика катания по льду
    private void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!player.getInventory().getArmor(0).is(ICE_SKATES.get())) {
            return;
        }

        BlockState blockUnder = player.level().getBlockState(player.getBlockPosBelowThatAffectsMyMovement());
        if (blockUnder.is(BlockTags.ICE) && player.onGround()) {
            Vec3 motion = player.getDeltaMovement();
            double speed = Math.hypot(motion.x, motion.z);

            // Ускорение и сохранение инерции при движении по льду
            if (player.zza != 0 || player.xxa != 0) {
                if (speed < 0.75) {
                    player.setDeltaMovement(motion.x * 1.12, motion.y, motion.z * 1.12);
                }
            } else if (speed > 0.02) {
                // Плавное скольжение по инерции, когда клавиши отпущены
                player.setDeltaMovement(motion.x * 0.96, motion.y, motion.z * 0.96);
            }

            // Частицы снежной крошки из-под лезвий на клиентской стороне
            if (player.level().isClientSide && speed > 0.15 && player.getRandom().nextFloat() < 0.45F) {
                player.level().addParticle(
                        ParticleTypes.SNOWFLAKE,
                        player.getX() + (player.getRandom().nextDouble() - 0.5) * 0.4,
                        player.getY() + 0.05,
                        player.getZ() + (player.getRandom().nextDouble() - 0.5) * 0.4,
                        -motion.x * 0.2, 0.05, -motion.z * 0.2
                );
            }
        }
    }
}
