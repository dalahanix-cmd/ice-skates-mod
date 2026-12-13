package com.example.iceskates;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

public class SkatePatternRecipe extends CustomRecipe {

    public SkatePatternRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        ItemStack skates = ItemStack.EMPTY;
        ItemStack pattern = ItemStack.EMPTY;

        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;

            if (stack.is(IceSkatesMod.ICE_SKATES.get())) {
                if (!skates.isEmpty()) return false;
                skates = stack;
            } else if (stack.getItem() instanceof SkatePatternItem) {
                if (!pattern.isEmpty()) return false;
                pattern = stack;
            } else {
                return false;
            }
        }
        return !skates.isEmpty() && !pattern.isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack skates = ItemStack.EMPTY;
        ItemStack pattern = ItemStack.EMPTY;

        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.is(IceSkatesMod.ICE_SKATES.get())) skates = stack;
            else if (stack.getItem() instanceof SkatePatternItem) pattern = stack;
        }

        if (skates.isEmpty() || pattern.isEmpty()) return ItemStack.EMPTY;

        ItemStack result = skates.copyWithCount(1);
        SkatePatternItem patternItem = (SkatePatternItem) pattern.getItem();
        int patternColor = DyedItemColor.getOrDefault(pattern, 0xFFFFEE00);

        CompoundTag tag = result.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.putString("SkatePattern", patternItem.getPatternId());
        tag.putInt("SkatePatternColor", patternColor);
        result.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));

        return result;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> remaining = NonNullList.withSize(input.size(), ItemStack.EMPTY);
        for (int i = 0; i < remaining.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.getItem() instanceof SkatePatternItem) {
                remaining.set(i, stack.copyWithCount(1));
            }
        }
        return remaining;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return IceSkatesMod.SKATE_PATTERN_SERIALIZER.get();
    }
}
