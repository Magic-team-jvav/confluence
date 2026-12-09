package org.confluence.mod.common.menu;

import com.google.common.collect.ImmutableList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import org.confluence.lib.common.menu.EitherAmountContainerMenu4x;
import org.confluence.lib.common.menu.ToggleAmountResultSlot;
import org.confluence.lib.common.recipe.EnvironmentLevelAccess;
import org.confluence.lib.common.recipe.EnvironmentRecipeInput;
import org.confluence.lib.common.recipe.MenuRecipeInput;
import org.confluence.mod.common.init.ModMenuTypes;
import org.confluence.mod.common.init.ModRecipes;
import org.confluence.mod.common.init.block.FunctionalBlocks;
import org.confluence.mod.common.recipe.HeavyWorkBenchRecipe;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class HeavyWorkBenchMenu extends EitherAmountContainerMenu4x<EnvironmentRecipeInput, HeavyWorkBenchRecipe, HeavyWorkBenchMenu.ResultSlot, EnvironmentLevelAccess> {
    private List<RecipeHolder<CraftingRecipe>> craftingRecipes = List.of(); // 仅服务端

    public HeavyWorkBenchMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, EnvironmentLevelAccess.empty());
    }

    public HeavyWorkBenchMenu(int containerId, Inventory inventory, EnvironmentLevelAccess access) {
        super(ModMenuTypes.HEAVY_WORK_BENCH.get(), ModRecipes.HEAVY_WORK_BENCH_TYPE.get(), containerId, inventory, access,
                (menu, size) -> {
                    access.initializeIfNeeded(inventory.player);
                    return new EnvironmentRecipeInput(menu, size, access);
                },
                ResultSlot::new);
    }

    @SuppressWarnings("unchecked")
    @Override
    public void setRecipes(List<? extends RecipeHolder<?>> recipes) {
        ImmutableList.Builder<RecipeHolder<CraftingRecipe>> cr = ImmutableList.builder();
        ImmutableList.Builder<RecipeHolder<HeavyWorkBenchRecipe>> hr = ImmutableList.builder();
        for (RecipeHolder<?> recipe : recipes) {
            if (recipe.value() instanceof CraftingRecipe) {
                cr.add((RecipeHolder<CraftingRecipe>) recipe);
            } else if (recipe.value() instanceof HeavyWorkBenchRecipe) {
                hr.add((RecipeHolder<HeavyWorkBenchRecipe>) recipe);
            }
        }
        this.craftingRecipes = cr.build();
        this.recipes = hr.build();
    }

    @Override
    public int getRecipesAmount() {
        return recipes.size() + craftingRecipes.size();
    }

    @Override
    public void slotsChanged(Container container) {
        access.execute((level, pos) -> {
            if (player instanceof ServerPlayer serverPlayer) {
                CraftingInput craftingInput = input.asCraftingInput(true);
                // Filter before matching: special mod recipes may assume a fixed 3x3 grid.
                this.craftingRecipes = craftingInput.isEmpty() ? List.of() : player.level().getRecipeManager()
                        .getAllRecipesFor(RecipeType.CRAFTING).stream()
                        .filter(holder -> holder.value().getClass() == ShapedRecipe.class || holder.value().getClass() == ShapelessRecipe.class)
                        .filter(holder -> holder.value().matches(craftingInput, player.level()))
                        .sorted(Comparator.comparing(holder -> holder.value().getResultItem(player.registryAccess()).getDescriptionId()))
                        .toList();
                this.recipes = player.level().getRecipeManager().getRecipesFor(recipeType, input, player.level());
                if (selectedRecipeIndex.get() >= getRecipesAmount()) {
                    selectedRecipeIndex.set(Math.max(getRecipesAmount() - 1, 0));
                }
                ItemStack stack = ItemStack.EMPTY;
                if (getRecipesAmount() > 0) {
                    int index = selectedRecipeIndex.get();
                    if (index >= recipes.size()) {
                        CraftingRecipe recipe = craftingRecipes.get(index - recipes.size()).value();
                        stack = recipe.getResultItem(player.registryAccess()).copy();
                        resultSlot.setAltRecipe(recipe);
                    } else {
                        HeavyWorkBenchRecipe recipe = recipes.get(index).value();
                        stack = recipe.getResult().copy();
                        resultSlot.setCurrentRecipe(recipe);
                    }
                } else {
                    resultSlot.setCurrentRecipe(null);
                }
                result.setItem(0, stack);
                setRemoteSlot(0, stack);
                List<ResourceLocation> toSync = new ArrayList<>();
                for (RecipeHolder<HeavyWorkBenchRecipe> recipe : recipes) {
                    toSync.add(recipe.id());
                }
                for (RecipeHolder<CraftingRecipe> recipe : craftingRecipes) {
                    toSync.add(recipe.id());
                }
                syncMultiRecipe(serverPlayer, stack, toSync);
            }
        });
    }

    @Override
    public void setupResultSlot() {
        inner:
        {
            int index = selectedRecipeIndex.get();
            if (isValidRecipeIndex(index)) {
                int recipesSize = recipes.size();
                ItemStack itemStack;
                if (index < recipesSize) {
                    HeavyWorkBenchRecipe recipe = recipes.get(index).value();
                    itemStack = recipe.getResult();
                    if (!itemStack.isItemEnabled(player.level().enabledFeatures())) break inner;
                    resultSlot.setCurrentRecipe(recipe);
                } else {
                    CraftingRecipe recipe = craftingRecipes.get(index - recipesSize).value();
                    itemStack = recipe.getResultItem(player.registryAccess());
                    if (!itemStack.isItemEnabled(player.level().enabledFeatures())) break inner;
                    resultSlot.setAltRecipe(recipe);
                }
                result.setItem(0, itemStack.copy());
                broadcastChanges();
                return;
            }
        }
        result.setItem(0, ItemStack.EMPTY);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, FunctionalBlocks.HEAVY_WORK_BENCH.get());
    }

    public static class ResultSlot extends ToggleAmountResultSlot.For4x<HeavyWorkBenchRecipe> {
        private CraftingRecipe altRecipe;

        public ResultSlot(MenuRecipeInput input, Container container, int slot, int x, int y, Runnable setup) {
            super(input, container, slot, x, y, setup);
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            super.onTake(player, stack);
            if (altRecipe != null && (altRecipe.getClass() == ShapedRecipe.class || altRecipe.getClass() == ShapelessRecipe.class)) {
                for (ItemStack itemStack : input.getItems()) {
                    itemStack.shrink(1);
                }
                input.setChanged();
                updateMenu();
            }
        }

        @Override
        public void setCurrentRecipe(@Nullable HeavyWorkBenchRecipe recipe) {
            super.setCurrentRecipe(recipe);
            this.altRecipe = null;
        }

        public void setAltRecipe(CraftingRecipe recipe) {
            this.altRecipe = recipe;
            this.recipe = null;
        }
    }
}
