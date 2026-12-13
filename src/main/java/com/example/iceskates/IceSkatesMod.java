package com.example.iceskates;

import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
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

    private static final Map<Player, Double> SKATE_SPEED = new WeakHashMap<>();

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, MODID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, MODID);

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

    // Коньки с отображением названия и цвета нанесённого узора в описании
    public static final DeferredItem<ArmorItem> ICE_SKATES = ITEMS.register("ice_skates",
            () -> new ArmorItem(SKATES_MATERIAL, ArmorItem.Type.BOOTS, new Item.Properties().durability(ArmorItem.Type.BOOTS.getDurability(15))) {
                @Override
                public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
                    super.appendHoverText(stack, context, tooltip, flag);
                    CustomData data = stack.get(DataComponents.CUSTOM_DATA);
                    if (data != null) {
                        CompoundTag tag = data.copyTag();
                        if (tag.contains("SkatePattern")) {
                            String patternId = tag.getString("SkatePattern");
                            int color = tag.contains("SkatePatternColor") ? (tag.getInt("SkatePatternColor") & 0xFFFFFF) : 0xFFEE00;
                            Component patternName = Component.translatable("pattern.iceskates." + patternId)
                                    .withStyle(Style.EMPTY.withColor(color));
                            tooltip.add(Component.translatable("tooltip.iceskates.pattern", patternName)
                                    .withStyle(ChatFormatting.GRAY));
                        }
                    }
                }
            });

    // 8 трафаретов-узоров
    public static final DeferredItem<SkatePatternItem> PATTERN_LIGHTNING = registerPattern("lightning");
    public static final DeferredItem<SkatePatternItem> PATTERN_STAR = registerPattern("star");
    public static final DeferredItem<SkatePatternItem> PATTERN_STRIPES = registerPattern("stripes");
    public static final DeferredItem<SkatePatternItem> PATTERN_SKULL = registerPattern("skull");
    public static final DeferredItem<SkatePatternItem> PATTERN_HEART = registerPattern("heart");
    public static final DeferredItem<SkatePatternItem> PATTERN_FEATHER = registerPattern("feather");
    public static final DeferredItem<SkatePatternItem> PATTERN_CREEPER = registerPattern("creeper");
    public static final DeferredItem<SkatePatternItem> PATTERN_PUMPKIN = registerPattern("pumpkin");

    public static final List<DeferredItem<SkatePatternItem>> ALL_PATTERNS = List.of(
            PATTERN_LIGHTNING, PATTERN_STAR, PATTERN_STRIPES, PATTERN_SKULL,
            PATTERN_HEART, PATTERN_FEATHER, PATTERN_CREEPER, PATTERN_PUMPKIN
    );

    private static DeferredItem<SkatePatternItem> registerPattern(String name) {
        return ITEMS.register("pattern_" + name, () -> new SkatePatternItem(name, new Item.Properties().stacksTo(16)));
    }

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<SkatePatternRecipe>> SKATE_PATTERN_SERIALIZER =
            RECIPE_SERIALIZERS.register("skate_pattern", () -> new SimpleCraftingRecipeSerializer<>(SkatePatternRecipe::new));

    public IceSkatesMod(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
        ARMOR_MATERIALS.register(modEventBus);
        RECIPE_SERIALIZERS.register(modEventBus);

        modEventBus.addListener(this::addCreative);
        NeoForge.EVENT_BUS.addListener(this::onPlayerTick);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT || event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ICE_SKATES);
            for (DeferredItem<SkatePatternItem> pattern : ALL_PATTERNS) {
                event.accept(pattern);
            }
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

        if (player.horizontalCollision) {
            SKATE_SPEED.put(player, actualSpeed);
        }

        double currentSpeed = SKATE_SPEED.getOrDefault(player, actualSpeed);

        double maxSpeed = blockUnder.is(Blocks.BLUE_ICE) ? 0.90 : (blockUnder.is(Blocks.PACKED_ICE) ? 0.76 : 0.66);
        double pushForce = blockUnder.is(Blocks.BLUE_ICE) ? 0.032 : 0.025;

        float yawRad = (float) Math.toRadians(player.getYHeadRot());
        Vec3 lookDir = new Vec3(-Math.sin(yawRad), 0, Math.cos(yawRad)).normalize();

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

        if (player.zza > 0) {
            double newSpeed = Math.min(maxSpeed, currentSpeed + pushForce);
            SKATE_SPEED.put(player, newSpeed);

