package org.confluence.mod.common.data.gen.recipe;

import com.mojang.datafixers.util.Either;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.ItemLike;
import org.confluence.lib.common.data.gen.AbstractRecipeProvider;
import org.confluence.lib.common.recipe.AmountIngredient;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.data.gen.ModDataGenerator;
import org.confluence.mod.common.init.ModTags;
import org.confluence.mod.common.init.block.FunctionalBlocks;
import org.confluence.mod.common.init.block.NatureBlocks;
import org.confluence.mod.common.init.item.*;
import org.confluence.mod.common.recipe.HardmodeAnvilRecipe;
import org.confluence.terra_curio.common.init.TCItems;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class HardmodeAnvilRecipeProvider extends AbstractRecipeProvider {
    public HardmodeAnvilRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup) {
        super(output, lookup);
    }

    @Override
    protected void buildRecipes(RecipeOutput recipeOutput, HolderLookup.Provider holderLookup) {

        hardmodeAnvil(recipeOutput, SummonItems.SPIDER_STAFF.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, MaterialItems.SPIDER_FANG)
        ), List.of(
                "aaa",
                "aaa",
                " a ",
                " a "
        )));
        hardmodeAnvil(recipeOutput, SummonItems.OPTIC_STAFF.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, MaterialItems.LENS),
                'b', Ingredient.of(MaterialItems.BLACK_LENS),
                'c', AmountIngredient.of(6, ModTags.Items.INGOTS_HALLOWED),
                'd', AmountIngredient.of(20, MaterialItems.SOUL_OF_SIGHT)
        ), List.of(
                "adb",
                " c ",
                " c "
        )));
        hardmodeAnvil(recipeOutput, SummonItems.MINI_EARTH_SHAKER.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(20, MaterialItems.SOUL_OF_MIGHT),
                'b', AmountIngredient.of(3, ModTags.Items.INGOTS_HALLOWED),
                'c', AmountIngredient.of(5, ModDataGenerator.INGOTS_EVIL)
        ), List.of(
                "bc",
                "ba",
                "bb",
                "c "
        )));
        hardmodeAnvil(recipeOutput, DrillItems.DRAX.toStack(), ShapedRecipePattern.of(Map.of(
                'H', AmountIngredient.of(3, MaterialItems.HALLOWED_INGOT),
                'F', Ingredient.of(MaterialItems.SOUL_OF_FRIGHT),
                'M', Ingredient.of(MaterialItems.SOUL_OF_MIGHT),
                'S', Ingredient.of(MaterialItems.SOUL_OF_SIGHT)
        ), List.of(
                "HHF ",
                "H HM",
                "HHS "
        )));
        hardmodeAnvil(recipeOutput, FunctionalBlocks.CHLOROPHYTE_EXTRACTINATOR.toStack(), AmountIngredient.of(18, MaterialItems.CHLOROPHYTE_INGOT), Ingredient.of(FunctionalBlocks.EXTRACTINATOR));
        hardmodeAnvil(recipeOutput, FunctionalBlocks.TITANIUM_FORGE.toStack(), ShapedRecipePattern.of(Map.of(
                'H', AmountIngredient.of(5, MaterialItems.RAW_TITANIUM),
                'F', Ingredient.of(FunctionalBlocks.HELLFORGE),
                'p', Ingredient.of(NatureBlocks.PEARL_LOG_BLOCKS.PLANKS.get())
        ), List.of(
                " H ",
                "HFH",
                "HHH",
                "ppp"
        )));
        hardmodeAnvil(recipeOutput, FunctionalBlocks.ADAMANTITE_FORGE.toStack(), ShapedRecipePattern.of(Map.of(
                'H', AmountIngredient.of(5, MaterialItems.RAW_ADAMANTITE),
                'F', Ingredient.of(FunctionalBlocks.HELLFORGE),
                'p', Ingredient.of(NatureBlocks.PEARL_LOG_BLOCKS.PLANKS.get())
        ), List.of(
                " H ",
                "HFH",
                "HHH",
                "ppp"
        )));
        hardmodeAnvil(recipeOutput, GunItems.CHLOROPHYTE_BULLET.toStack(60), AmountIngredient.of(60, GunItems.MUSKET_BULLET), Ingredient.of(MaterialItems.CHLOROPHYTE_INGOT));
        hardmodeAnvil(recipeOutput, GunItems.CRYSTAL_BULLET.toStack(100), AmountIngredient.of(100, GunItems.MUSKET_BULLET), Ingredient.of(MaterialItems.CRYSTAL_SHARDS));
        hardmodeAnvil(recipeOutput, GunItems.ICHOR_BULLET.toStack(150), AmountIngredient.of(150, GunItems.MUSKET_BULLET), Ingredient.of(MaterialItems.ICHOR));
        hardmodeAnvil(recipeOutput, GunItems.CURSED_BULLET.toStack(150), AmountIngredient.of(150, GunItems.MUSKET_BULLET), Ingredient.of(MaterialItems.CURSED_FLAME));
        // 秘银套
        hardmodeAnvil(recipeOutput, ArmorItems.MYTHRIL_HAT.toStack(), ShapedRecipePattern.of(Map.of(
                '#', Ingredient.of(ModTags.Items.INGOTS_MYTHRIL),
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_MYTHRIL),
                'b', AmountIngredient.of(3, ModTags.Items.INGOTS_MYTHRIL)
        ), List.of(
                "bab",
                "# #"
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.MYTHRIL_HELMET.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_MYTHRIL)
        ), List.of(
                "aaa",
                "a a"
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.MYTHRIL_HOOD.toStack(), ShapedRecipePattern.of(Map.of(
                '#', Ingredient.of(ModTags.Items.INGOTS_MYTHRIL),
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_MYTHRIL)
        ), List.of(
                " a ",
                "aaa",
                "# #"
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.MYTHRIL_CHESTPLATE.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_MYTHRIL),
                'b', AmountIngredient.of(3, ModTags.Items.INGOTS_MYTHRIL)
        ), List.of(
                "a a",
                "bab",
                "bab"
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.MYTHRIL_LEGGINGS.toStack(), ShapedRecipePattern.of(Map.of(
                '#', Ingredient.of(ModTags.Items.INGOTS_MYTHRIL),
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_MYTHRIL)
        ), List.of(
                "a#a",
                "# #",
                "# #"
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.MYTHRIL_BOOTS.toStack(), ShapedRecipePattern.of(Map.of(
                '#', Ingredient.of(ModTags.Items.INGOTS_MYTHRIL),
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_MYTHRIL)
        ), List.of(
                "a a",
                "# #"
        )));

        // 秘银武器工具
        hardmodeAnvil(recipeOutput, SwordItems.MYTHRIL_SWORD.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_MYTHRIL),
                '/', Ingredient.of(MaterialItems.PEARLWOOD_STICK)
        ), List.of(
                "   a",
                "  a ",
                "a/a ",
                "/   "
        )));
        hardmodeAnvil(recipeOutput, SpearItems.MYTHRIL_HALBERD.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_MYTHRIL),
                'b', AmountIngredient.of(3, ModTags.Items.INGOTS_MYTHRIL),
                '/', Ingredient.of(MaterialItems.PEARLWOOD_STICK)
        ), List.of(
                "   b",
                "  ab",
                " /  ",
                "a   "
        )));
        hardmodeAnvil(recipeOutput, PickaxeItems.MYTHRIL_PICKAXE.toStack(), ShapedRecipePattern.of(Map.of(
                'b', AmountIngredient.of(3, ModTags.Items.INGOTS_MYTHRIL),
                '/', Ingredient.of(MaterialItems.PEARLWOOD_STICK)
        ), List.of(
                " bbb",
                "  /b",
                " / b",
                "/   "
        )));
        hardmodeAnvil(recipeOutput, AxeItems.MYTHRIL_WARAXE.toStack(), ShapedRecipePattern.of(Map.of(
                '#', Ingredient.of(ModTags.Items.INGOTS_MYTHRIL),
                'b', AmountIngredient.of(2, ModTags.Items.INGOTS_MYTHRIL),
                '/', Ingredient.of(MaterialItems.PEARLWOOD_STICK)
        ), List.of(
                " bbb",
                " #/b",
                " /# ",
                "/   "
        )));
        hardmodeAnvil(recipeOutput, DrillItems.MYTHRIL_DRILL.toStack(), ShapedRecipePattern.of(Map.of(
                '#', Ingredient.of(ModTags.Items.INGOTS_MYTHRIL),
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_MYTHRIL)
        ), List.of(
                "##a ",
                "# #a",
                "##a "
        )));
        hardmodeAnvil(recipeOutput, ChainsawItems.MYTHRIL_CHAINSAW.toStack(), ShapedRecipePattern.of(Map.of(
                '#', Ingredient.of(ModTags.Items.INGOTS_MYTHRIL),
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_MYTHRIL)
        ), List.of(
                "##a ",
                "##aa"
        )));
        hardmodeAnvil(recipeOutput, HoeShovelItems.MYTHRIL_HOE_SHOVEL.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_MYTHRIL),
                '/', Ingredient.of(MaterialItems.PEARLWOOD_STICK)
        ), List.of(
                " aaa",
                "  /a",
                " /  ",
                "/   "
        )));

        // 山铜套
        hardmodeAnvil(recipeOutput, ArmorItems.ORICHALCUM_HEADGEAR.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_ORICHALCUM),
                'b', AmountIngredient.of(3, ModTags.Items.INGOTS_ORICHALCUM)
        ), List.of(
                "bab",
                "a a"
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.ORICHALCUM_HELMET.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_ORICHALCUM),
                'b', AmountIngredient.of(3, ModTags.Items.INGOTS_ORICHALCUM)
        ), List.of(
                "aaa",
                "b b"
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.ORICHALCUM_MASK.toStack(), ShapedRecipePattern.of(Map.of(
                '#', Ingredient.of(ModTags.Items.INGOTS_ORICHALCUM),
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_ORICHALCUM)
        ), List.of(
                "aaa",
                "#a#",
                " a "
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.ORICHALCUM_CHESTPLATE.toStack(), ShapedRecipePattern.of(Map.of(
                'b', AmountIngredient.of(3, ModTags.Items.INGOTS_ORICHALCUM)
        ), List.of(
                "b b",
                "bbb",
                "bbb"
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.ORICHALCUM_LEGGINGS.toStack(), ShapedRecipePattern.of(Map.of(
                '#', Ingredient.of(ModTags.Items.INGOTS_ORICHALCUM),
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_ORICHALCUM)
        ), List.of(
                "aaa",
                "# #",
                "# #"
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.ORICHALCUM_BOOTS.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_ORICHALCUM)
        ), List.of(
                "a a",
                "a a"
        )));

        // 山铜武器工具
        hardmodeAnvil(recipeOutput, SwordItems.ORICHALCUM_SWORD.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_ORICHALCUM),
                '/', Ingredient.of(MaterialItems.PEARLWOOD_STICK)
        ), List.of(
                "   a",
                "  aa",
                "a/a ",
                "/   "
        )));
        hardmodeAnvil(recipeOutput, SpearItems.ORICHALCUM_HALBERD.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_ORICHALCUM),
                'b', AmountIngredient.of(3, ModTags.Items.INGOTS_ORICHALCUM),
                '/', Ingredient.of(MaterialItems.PEARLWOOD_STICK)
        ), List.of(
                "   b",
                "  /a",
                " a a",
                "b   "
        )));
        hardmodeAnvil(recipeOutput, PickaxeItems.ORICHALCUM_PICKAXE.toStack(), ShapedRecipePattern.of(Map.of(
                'b', AmountIngredient.of(3, ModTags.Items.INGOTS_ORICHALCUM),
                'c', AmountIngredient.of(4, ModTags.Items.INGOTS_ORICHALCUM),
                '/', Ingredient.of(MaterialItems.PEARLWOOD_STICK)
        ), List.of(
                " bcc",
                "  /c",
                " / b",
                "/   "
        )));
        hardmodeAnvil(recipeOutput, AxeItems.ORICHALCUM_WARAXE.toStack(), ShapedRecipePattern.of(Map.of(
                '#', Ingredient.of(ModTags.Items.INGOTS_ORICHALCUM),
                'b', AmountIngredient.of(2, ModTags.Items.INGOTS_ORICHALCUM),
                '/', Ingredient.of(MaterialItems.PEARLWOOD_STICK)
        ), List.of(
                " bbb",
                " #/b",
                " /# ",
                "/   "
        )));
        hardmodeAnvil(recipeOutput, DrillItems.ORICHALCUM_DRILL.toStack(), ShapedRecipePattern.of(Map.of(
                '#', Ingredient.of(ModTags.Items.INGOTS_ORICHALCUM),
                'a', AmountIngredient.of(4, ModTags.Items.INGOTS_ORICHALCUM)
        ), List.of(
                "##a ",
                "# #a",
                "##a "
        )));
        hardmodeAnvil(recipeOutput, ChainsawItems.ORICHALCUM_CHAINSAW.toStack(), ShapedRecipePattern.of(Map.of(
                '#', Ingredient.of(ModTags.Items.INGOTS_ORICHALCUM),
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_ORICHALCUM)
        ), List.of(
                "#aa ",
                "#aaa"
        )));
        hardmodeAnvil(recipeOutput, HoeShovelItems.ORICHALCUM_HOE_SHOVEL.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_ORICHALCUM),
                '/', Ingredient.of(MaterialItems.PEARLWOOD_STICK)
        ), List.of(
                " aaa",
                "  /a",
                " /  ",
                "/   "
        )));

        // 钛金套
        hardmodeAnvil(recipeOutput, ArmorItems.TITANIUM_HEADGEAR.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_TITANIUM),
                'b', AmountIngredient.of(3, ModTags.Items.INGOTS_TITANIUM)
        ), List.of(
                "aba",
                "b b"
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.TITANIUM_HELMET.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_TITANIUM),
                'b', AmountIngredient.of(3, ModTags.Items.INGOTS_TITANIUM)
        ), List.of(
                "bbb",
                "a a"
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.TITANIUM_MASK.toStack(), ShapedRecipePattern.of(Map.of(
                '#', Ingredient.of(ModTags.Items.INGOTS_TITANIUM),
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_TITANIUM),
                'b', AmountIngredient.of(3, ModTags.Items.INGOTS_TITANIUM)
        ), List.of(
                "b#b",
                "#a#",
                " a "
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.TITANIUM_CHESTPLATE.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_TITANIUM),
                'b', AmountIngredient.of(3, ModTags.Items.INGOTS_TITANIUM),
                'c', AmountIngredient.of(4, ModTags.Items.INGOTS_TITANIUM)
        ), List.of(
                "c c",
                "bcb",
                "bab"
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.TITANIUM_LEGGINGS.toStack(), ShapedRecipePattern.of(Map.of(
                '#', Ingredient.of(ModTags.Items.INGOTS_TITANIUM),
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_TITANIUM)
        ), List.of(
                "aaa",
                "a a",
                "# #"
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.TITANIUM_BOOTS.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_TITANIUM)
        ), List.of(
                "a a",
                "a a"
        )));

        // 钛金武器工具
        hardmodeAnvil(recipeOutput, SwordItems.TITANIUM_SWORD.toStack(), ShapedRecipePattern.of(Map.of(
                'c', Ingredient.of(ModTags.Items.INGOTS_TITANIUM),
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_TITANIUM),
                '/', Ingredient.of(MaterialItems.PEARLWOOD_STICK)
        ), List.of(
                "  cc",
                " cac",
                "a/c ",
                "/a  "
        )));
        hardmodeAnvil(recipeOutput, SpearItems.TITANIUM_TRIDENT.toStack(), ShapedRecipePattern.of(Map.of(
                '#', Ingredient.of(ModTags.Items.INGOTS_TITANIUM),
                'b', AmountIngredient.of(3, ModTags.Items.INGOTS_TITANIUM),
                '/', Ingredient.of(MaterialItems.PEARLWOOD_STICK)
        ), List.of(
                "  #b",
                " #b#",
                " /# ",
                "b   "
        )));
        hardmodeAnvil(recipeOutput, PickaxeItems.TITANIUM_PICKAXE.toStack(), ShapedRecipePattern.of(Map.of(
                'b', AmountIngredient.of(4, ModTags.Items.INGOTS_TITANIUM),
                '/', Ingredient.of(MaterialItems.PEARLWOOD_STICK)
        ), List.of(
                " bbb",
                "  /b",
                " / b",
                "/   "
        )));
        hardmodeAnvil(recipeOutput, AxeItems.TITANIUM_WARAXE.toStack(), ShapedRecipePattern.of(Map.of(
                'b', AmountIngredient.of(2, ModTags.Items.INGOTS_TITANIUM),
                'c', AmountIngredient.of(3, ModTags.Items.INGOTS_TITANIUM),
                '/', Ingredient.of(MaterialItems.PEARLWOOD_STICK)
        ), List.of(
                " bbc",
                " b/b",
                " /b ",
                "/   "
        )));
        hardmodeAnvil(recipeOutput, DrillItems.TITANIUM_DRILL.toStack(), ShapedRecipePattern.of(Map.of(
                '#', Ingredient.of(ModTags.Items.INGOTS_TITANIUM),
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_TITANIUM),
                'b', AmountIngredient.of(3, ModTags.Items.INGOTS_TITANIUM)
        ), List.of(
                "aab ",
                "# ab",
                "aab "
        )));
        hardmodeAnvil(recipeOutput, ChainsawItems.TITANIUM_CHAINSAW.toStack(), ShapedRecipePattern.of(Map.of(
                '#', Ingredient.of(ModTags.Items.INGOTS_TITANIUM),
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_TITANIUM)
        ), List.of(
                "aaa ",
                "#aaa"
        )));
        hardmodeAnvil(recipeOutput, HoeShovelItems.TITANIUM_HOE_SHOVEL.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_TITANIUM),
                '/', Ingredient.of(MaterialItems.PEARLWOOD_STICK)
        ), List.of(
                " aaa",
                "  /a",
                " /  ",
                "/   "
        )));
        // 精金套
        hardmodeAnvil(recipeOutput, ArmorItems.ADAMANTITE_HEADGEAR.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_ADAMANTITE),
                'b', AmountIngredient.of(3, ModTags.Items.INGOTS_ADAMANTITE)
        ), List.of(
                "bab",
                "a a"
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.ADAMANTITE_HELMET.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_ADAMANTITE),
                'b', AmountIngredient.of(3, ModTags.Items.INGOTS_ADAMANTITE)
        ), List.of(
                "aaa",
                "b b"
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.ADAMANTITE_MASK.toStack(), ShapedRecipePattern.of(Map.of(
                '#', Ingredient.of(ModTags.Items.INGOTS_ADAMANTITE),
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_ADAMANTITE)
        ), List.of(
                "aaa",
                "#a#",
                " a "
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.ADAMANTITE_CHESTPLATE.toStack(), ShapedRecipePattern.of(Map.of(
                'b', AmountIngredient.of(3, ModTags.Items.INGOTS_ADAMANTITE)
        ), List.of(
                "b b",
                "bbb",
                "bbb"
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.ADAMANTITE_LEGGINGS.toStack(), ShapedRecipePattern.of(Map.of(
                '#', Ingredient.of(ModTags.Items.INGOTS_ADAMANTITE),
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_ADAMANTITE)
        ), List.of(
                "aaa",
                "# #",
                "# #"
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.ADAMANTITE_BOOTS.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_ADAMANTITE)
        ), List.of(
                "a a",
                "a a"
        )));

        // 精金武器工具
        hardmodeAnvil(recipeOutput, SwordItems.ADAMANTITE_SWORD.toStack(), ShapedRecipePattern.of(Map.of(
                'c', Ingredient.of(ModTags.Items.INGOTS_ADAMANTITE),
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_ADAMANTITE),
                '/', Ingredient.of(MaterialItems.PEARLWOOD_STICK)
        ), List.of(
                "  c ",
                " cac",
                "aac ",
                "/a  "
        )));
        hardmodeAnvil(recipeOutput, SpearItems.ADAMANTITE_GLAIVE.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_ADAMANTITE),
                'b', AmountIngredient.of(3, ModTags.Items.INGOTS_ADAMANTITE),
                '/', Ingredient.of(MaterialItems.PEARLWOOD_STICK)
        ), List.of(
                "  bb",
                " aa ",
                " /  ",
                "a   "
        )));
        hardmodeAnvil(recipeOutput, PickaxeItems.ADAMANTITE_PICKAXE.toStack(), ShapedRecipePattern.of(Map.of(
                'b', AmountIngredient.of(3, ModTags.Items.INGOTS_ADAMANTITE),
                'c', AmountIngredient.of(4, ModTags.Items.INGOTS_ADAMANTITE),
                '/', Ingredient.of(MaterialItems.PEARLWOOD_STICK)
        ), List.of(
                " bcc",
                "  /c",
                " / b",
                "/   "
        )));
        hardmodeAnvil(recipeOutput, AxeItems.ADAMANTITE_WARAXE.toStack(), ShapedRecipePattern.of(Map.of(
                '#', Ingredient.of(ModTags.Items.INGOTS_ADAMANTITE),
                'b', AmountIngredient.of(2, ModTags.Items.INGOTS_ADAMANTITE),
                '/', Ingredient.of(MaterialItems.PEARLWOOD_STICK)
        ), List.of(
                " bbb",
                " #/b",
                " /# ",
                "/   "
        )));
        hardmodeAnvil(recipeOutput, DrillItems.ADAMANTITE_DRILL.toStack(), ShapedRecipePattern.of(Map.of(
                '#', Ingredient.of(ModTags.Items.INGOTS_ADAMANTITE),
                'a', AmountIngredient.of(4, ModTags.Items.INGOTS_ADAMANTITE)
        ), List.of(
                "##a ",
                "# #a",
                "##a "
        )));
        hardmodeAnvil(recipeOutput, ChainsawItems.ADAMANTITE_CHAINSAW.toStack(), ShapedRecipePattern.of(Map.of(
                '#', Ingredient.of(ModTags.Items.INGOTS_ADAMANTITE),
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_ADAMANTITE)
        ), List.of(
                "#aa ",
                "#aaa"
        )));
        hardmodeAnvil(recipeOutput, HoeShovelItems.ADAMANTITE_HOE_SHOVEL.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_ADAMANTITE),
                '/', Ingredient.of(MaterialItems.PEARLWOOD_STICK)
        ), List.of(
                " aaa",
                "  /a",
                " /  ",
                "/   "
        )));
        // 矿车升级包
        hardmodeAnvil(recipeOutput, ConsumableItems.MINECART_UPGRADE_KIT.toStack(), ShapedRecipePattern.of(Map.of(
                'a', Ingredient.of(MaterialItems.MECHANICAL_WHEEL_PIECE),
                'b', Ingredient.of(MaterialItems.MECHANICAL_WAGON_PIECE),
                'c', Ingredient.of(MaterialItems.MECHANICAL_BATTERY_PIECE)
        ), List.of(
                "abc"
        )));
        // 翅膀
        hardmodeAnvil(recipeOutput, TCItems.FAIRY_WINGS.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(10, MaterialItems.SOUL_OF_FLIGHT),
                'b', AmountIngredient.of(14, MaterialItems.PIXIE_DUST),
                'c', AmountIngredient.of(8, MaterialItems.PIXIE_DUST)
        ), List.of(
                "b  b",
                "baab",
                "b  b",
                "c  c"
        )));
        hardmodeAnvil(recipeOutput, TCItems.HARPY_WINGS.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(10, MaterialItems.SOUL_OF_FLIGHT),
                'b', Ingredient.of(MaterialItems.GIANT_HARPY_FEATHER)
        ), List.of(
                "aba"
        )));
        hardmodeAnvil(recipeOutput, TCItems.ANGEL_WINGS.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(10, MaterialItems.SOUL_OF_FLIGHT),
                'b', AmountIngredient.of(4, MaterialItems.SOUL_OF_LIGHT),
                'c', AmountIngredient.of(5, MaterialItems.HARPY_FEATHER)
        ), List.of(
                "b  b",
                "caac",
                "b  b"
        )));
        hardmodeAnvil(recipeOutput, TCItems.DEMON_WINGS.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(10, MaterialItems.SOUL_OF_FLIGHT),
                'b', AmountIngredient.of(4, MaterialItems.SOUL_OF_NIGHT),
                'c', AmountIngredient.of(5, MaterialItems.HARPY_FEATHER)
        ), List.of(
                "b  b",
                "caac",
                "b  b"
        )));
        // 连弩
        hardmodeAnvil(recipeOutput, CrossbowItems.MYTHRIL_REPEATER.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(6, ModTags.Items.INGOTS_MYTHRIL),
                'b', AmountIngredient.of(2, ModTags.Items.INGOTS_MYTHRIL),
                'c', Ingredient.of(Items.TRIPWIRE_HOOK),
                'd', Ingredient.of(MaterialItems.PEARLWOOD_STICK)
        ), List.of(
                "dad",
                "bcb",
                " d "
        )));
        hardmodeAnvil(recipeOutput, CrossbowItems.ORICHALCUM_REPEATER.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(6, ModTags.Items.INGOTS_ORICHALCUM),
                'b', AmountIngredient.of(3, ModTags.Items.INGOTS_ORICHALCUM),
                'c', Ingredient.of(Items.TRIPWIRE_HOOK),
                'd', Ingredient.of(MaterialItems.PEARLWOOD_STICK)
        ), List.of(
                "dad",
                "bcb",
                " d "
        )));
        hardmodeAnvil(recipeOutput, CrossbowItems.ADAMANTITE_REPEATER.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(6, ModTags.Items.INGOTS_ADAMANTITE),
                'b', AmountIngredient.of(3, ModTags.Items.INGOTS_ADAMANTITE),
                'c', Ingredient.of(Items.TRIPWIRE_HOOK),
                'd', Ingredient.of(MaterialItems.PEARLWOOD_STICK)
        ), List.of(
                "dad",
                "bcb",
                " d "
        )));
        hardmodeAnvil(recipeOutput, CrossbowItems.TITANIUM_REPEATER.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(7, ModTags.Items.INGOTS_TITANIUM),
                'b', AmountIngredient.of(3, ModTags.Items.INGOTS_TITANIUM),
                'c', Ingredient.of(Items.TRIPWIRE_HOOK),
                'd', Ingredient.of(MaterialItems.PEARLWOOD_STICK)
        ), List.of(
                "dad",
                "bcb",
                " d "
        )));
        hardmodeAnvil(recipeOutput, CrossbowItems.HALLOWED_REPEATER.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(6, ModTags.Items.INGOTS_HALLOWED),
                'b', AmountIngredient.of(3, ModTags.Items.INGOTS_HALLOWED),
                'c', Ingredient.of(Items.TRIPWIRE_HOOK),
                'd', Ingredient.of(MaterialItems.PEARLWOOD_STICK)
        ), List.of(
                "dad",
                "bcb",
                " d "
        )));
        hardmodeAnvil(recipeOutput, CrossbowItems.CHLOROPHYTE_REPEATER.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(6, ModTags.Items.INGOTS_CHLOROPHYTE),
                'b', AmountIngredient.of(3, ModTags.Items.INGOTS_CHLOROPHYTE),
                'c', Ingredient.of(Items.TRIPWIRE_HOOK),
                'd', Ingredient.of(MaterialItems.PEARLWOOD_STICK)
        ), List.of(
                "dad",
                "bcb",
                " d "
        )));
        // 神圣
        hardmodeAnvil(recipeOutput, HoeShovelItems.HALLOWED_HOE_SHOVEL.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_HALLOWED),
                '/', Ingredient.of(MaterialItems.PEARLWOOD_STICK)
        ), List.of(
                " aaa",
                "  /a",
                " /  ",
                "/   "
        )));
        // 镐斧
        hardmodeAnvil(recipeOutput, PickaxeAxeItems.PICKAXE_AXE.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_HALLOWED),
                'e', AmountIngredient.of(3, ModTags.Items.INGOTS_HALLOWED),
                'b', Ingredient.of(MaterialItems.SOUL_OF_SIGHT),
                'c', Ingredient.of(MaterialItems.SOUL_OF_MIGHT),
                'd', Ingredient.of(MaterialItems.SOUL_OF_FRIGHT)
        ), List.of(
                "eebc",
                "  ed",
                " a a",
                "a   "
        )));
        // 神圣套（a=神圣锭x1，b=神圣锭x2，c=神圣锭x3，各部件总计 12/12/12/12/24/10/8）
        hardmodeAnvil(recipeOutput, ArmorItems.HALLOWED_HEADGEAR.toStack(), ShapedRecipePattern.of(Map.of(
                'c', AmountIngredient.of(3, ModTags.Items.INGOTS_HALLOWED)
        ), List.of(
                "  c",
                "ccc"
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.HALLOWED_HELMET.toStack(), ShapedRecipePattern.of(Map.of(
                'b', AmountIngredient.of(2, ModTags.Items.INGOTS_HALLOWED),
                'c', AmountIngredient.of(3, ModTags.Items.INGOTS_HALLOWED)
        ), List.of(
                " cbc",
                "b  b"
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.HALLOWED_MASK.toStack(), ShapedRecipePattern.of(Map.of(
                'b', AmountIngredient.of(2, ModTags.Items.INGOTS_HALLOWED)
        ), List.of(
                " bbb",
                "b  b",
                "   b"
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.HALLOWED_HOOD.toStack(), ShapedRecipePattern.of(Map.of(
                'b', AmountIngredient.of(2, ModTags.Items.INGOTS_HALLOWED)
        ), List.of(
                "  b ",
                " bbb",
                "b  b"
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.HALLOWED_CHESTPLATE.toStack(), ShapedRecipePattern.of(Map.of(
                'c', AmountIngredient.of(3, ModTags.Items.INGOTS_HALLOWED)
        ), List.of(
                "c  c",
                "ccc ",
                "ccc "
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.HALLOWED_LEGGINGS.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(1, ModTags.Items.INGOTS_HALLOWED),
                'b', AmountIngredient.of(2, ModTags.Items.INGOTS_HALLOWED)
        ), List.of(
                "aba ",
                "a  a",
                "b  b"
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.HALLOWED_BOOTS.toStack(), ShapedRecipePattern.of(Map.of(
                'b', AmountIngredient.of(2, ModTags.Items.INGOTS_HALLOWED)
        ), List.of(
                "b  b",
                "b  b"
        )));
        // 叶绿
        // 叶绿套（与神圣套同模板，召唤头对应神圣兜帽）
        hardmodeAnvil(recipeOutput, ArmorItems.CHLOROPHYTE_HEADGEAR.toStack(), ShapedRecipePattern.of(Map.of(
                'c', AmountIngredient.of(3, ModTags.Items.INGOTS_CHLOROPHYTE)
        ), List.of(
                "  c",
                "ccc"
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.CHLOROPHYTE_HELMET.toStack(), ShapedRecipePattern.of(Map.of(
                'b', AmountIngredient.of(2, ModTags.Items.INGOTS_CHLOROPHYTE),
                'c', AmountIngredient.of(3, ModTags.Items.INGOTS_CHLOROPHYTE)
        ), List.of(
                " cbc",
                "b  b"
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.CHLOROPHYTE_MASK.toStack(), ShapedRecipePattern.of(Map.of(
                'b', AmountIngredient.of(2, ModTags.Items.INGOTS_CHLOROPHYTE)
        ), List.of(
                " bbb",
                "b  b",
                "   b"
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.CHLOROPHYTE_VISOR.toStack(), ShapedRecipePattern.of(Map.of(
                'b', AmountIngredient.of(2, ModTags.Items.INGOTS_CHLOROPHYTE)
        ), List.of(
                "  b ",
                " bbb",
                "b  b"
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.CHLOROPHYTE_CHESTPLATE.toStack(), ShapedRecipePattern.of(Map.of(
                'c', AmountIngredient.of(3, ModTags.Items.INGOTS_CHLOROPHYTE)
        ), List.of(
                "c  c",
                "ccc ",
                "ccc "
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.CHLOROPHYTE_LEGGINGS.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(1, ModTags.Items.INGOTS_CHLOROPHYTE),
                'b', AmountIngredient.of(2, ModTags.Items.INGOTS_CHLOROPHYTE)
        ), List.of(
                "aba ",
                "a  a",
                "b  b"
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.CHLOROPHYTE_BOOTS.toStack(), ShapedRecipePattern.of(Map.of(
                'b', AmountIngredient.of(2, ModTags.Items.INGOTS_CHLOROPHYTE)
        ), List.of(
                "b  b",
                "b  b"
        )));
        hardmodeAnvil(recipeOutput, HoeShovelItems.CHLOROPHYTE_HOE_SHOVEL.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_CHLOROPHYTE),
                '/', Ingredient.of(MaterialItems.PEARLWOOD_STICK)
        ), List.of(
                " aaa",
                "  /a",
                " /  ",
                "/   "
        )));
        // 神圣王冠
        hardmodeAnvil(recipeOutput, VanityArmorItems.HALLOWED_CROWN.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_HALLOWED)
        ), List.of(
                " a ",
                "aaa",
                "a a"
        )));
        // 裂天剑
        hardmodeAnvil(recipeOutput, ManaWeaponItems.SKY_FRACTURE.toStack(), ShapedRecipePattern.of(Map.of(
                'a', Ingredient.of(MaterialItems.LIGHT_SHARD),
                'b', AmountIngredient.of(8, MaterialItems.SOUL_OF_LIGHT),
                'c', Ingredient.of(ManaWeaponItems.MAGIC_MISSILE)
        ), List.of(
                " b ",
                "aca",
                " b "
        )));
        // 彩虹魔杖
        hardmodeAnvil(recipeOutput, ManaWeaponItems.RAINBOW_ROD.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(10, MaterialItems.PIXIE_DUST),
                'd', AmountIngredient.of(15, MaterialItems.SOUL_OF_SIGHT),
                'c', AmountIngredient.of(10, MaterialItems.CRYSTAL_SHARDS),
                'b', AmountIngredient.of(4, MaterialItems.SOUL_OF_LIGHT),
                'e', AmountIngredient.of(2, MaterialItems.UNICORN_HORN)
        ), List.of(
                " a ",
                "bdb",
                " c ",
                " e "
        )));
        // 太极连枷
        hardmodeAnvil(recipeOutput, FlailItems.DAO_OF_POW.toStack(), ShapedRecipePattern.of(Map.of(
                'a', Ingredient.of(MaterialItems.LIGHT_SHARD),
                'b', Ingredient.of(MaterialItems.DARK_SHARD),
                'c', AmountIngredient.of(7, MaterialItems.SOUL_OF_LIGHT),
                'd', AmountIngredient.of(7, MaterialItems.SOUL_OF_NIGHT)
        ), List.of(
                "ac",
                "db"
        )));
        // 机械三王召唤装置
        // 灯塔装置：晶状体 x3、铁锭/铅锭 x5、光明之魂 x6
        hardmodeAnvil(recipeOutput, FunctionalBlocks.DUAL_FLASH_LIGHTHOUSE.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(3, MaterialItems.LENS),
                'b', Ingredient.of(Items.IRON_INGOT, MaterialItems.LEAD_INGOT),
                'c', AmountIngredient.of(6, MaterialItems.SOUL_OF_LIGHT)
        ), List.of(
                " a ",
                "bcb",
                " b ",
                "b b"
        )));
        // 基站：地牢魔骨 x30、铁锭/铅锭 x5、光明之魂 x3、暗影之魂 x3
        hardmodeAnvil(recipeOutput, FunctionalBlocks.PHANTOM_BASE_STATION.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(3, ConsumableItems.DUNGEON_DEMON_BONE),
                'b', AmountIngredient.of(5, Items.IRON_INGOT, MaterialItems.LEAD_INGOT),
                'c', AmountIngredient.of(3, MaterialItems.SOUL_OF_LIGHT),
                'd', AmountIngredient.of(3, MaterialItems.SOUL_OF_NIGHT)
        ), List.of(
                "   b",
                "aaaa",
                "acda",
                "aaaa"
        )));
        // 禁戒面具：精金/钛金锭 x2 × 5 + 禁戒碎片
        hardmodeAnvil(recipeOutput, ArmorItems.FORBIDDEN_MASK.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, ModDataGenerator.INGOTS_ADAMANTITE_AND_TITANIUM),
                'b', Ingredient.of(MaterialItems.FORBIDDEN_FRAGMENT)
        ), List.of(
                "aaa",
                "aba"
        )));
        // 禁戒长袍：精金/钛金锭 x2 × 6 + 禁戒碎片
        hardmodeAnvil(recipeOutput, ArmorItems.FORBIDDEN_ROBE.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, ModDataGenerator.INGOTS_ADAMANTITE_AND_TITANIUM),
                'b', Ingredient.of(MaterialItems.FORBIDDEN_FRAGMENT)
        ), List.of(
                "a a",
                "aba",
                "a a"
        )));
        // 禁戒裤：精金/钛金锭 x2 × 6 + 禁戒碎片
        hardmodeAnvil(recipeOutput, ArmorItems.FORBIDDEN_TROUSERS.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, ModDataGenerator.INGOTS_ADAMANTITE_AND_TITANIUM),
                'b', Ingredient.of(MaterialItems.FORBIDDEN_FRAGMENT)
        ), List.of(
                "aba",
                "a a",
                "a a"
        )));
        // 禁戒鞋：精金/钛金锭 x3 × 4 + 禁戒碎片
        hardmodeAnvil(recipeOutput, ArmorItems.FORBIDDEN_BOOTS.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(3, ModDataGenerator.INGOTS_ADAMANTITE_AND_TITANIUM),
                'b', Ingredient.of(MaterialItems.FORBIDDEN_FRAGMENT)
        ), List.of(
                "aba",
                "a a"
        )));
        // 震地锤：腐肉/椎骨 x6、铁锭/铅锭 x5、暗影之魂 x6
        hardmodeAnvil(recipeOutput, FunctionalBlocks.EARTHSHAKER_DEVICE.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(3, MaterialItems.ROTTEN_CHUNK, MaterialItems.VERTEBRA),
                'b', Ingredient.of(Items.IRON_INGOT, MaterialItems.LEAD_INGOT),
                'c', AmountIngredient.of(6, MaterialItems.SOUL_OF_NIGHT)
        ), List.of(
                "bcb",
                "aba",
                " b ",
                " b "
        )));
        // 蜘蛛盔甲：a=蜘蛛牙x2，b=蜘蛛牙x1（x1 不填参）
        hardmodeAnvil(recipeOutput, ArmorItems.SPIDER_HELMET.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, MaterialItems.SPIDER_FANG),
                'b', Ingredient.of(MaterialItems.SPIDER_FANG)
        ), List.of(
                "a a",
                "aba",
                " b "
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.SPIDER_CHESTPLATE.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, MaterialItems.SPIDER_FANG)
        ), List.of(
                "a a",
                "aaa",
                "aaa"
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.SPIDER_LEGGINGS.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, MaterialItems.SPIDER_FANG),
                'b', Ingredient.of(MaterialItems.SPIDER_FANG)
        ), List.of(
                "bab",
                "b b",
                "b b"
        )));
        hardmodeAnvil(recipeOutput, ArmorItems.SPIDER_BOOTS.toStack(), ShapedRecipePattern.of(Map.of(
                'b', Ingredient.of(MaterialItems.SPIDER_FANG)
        ), List.of(
                "b b",
                "b b"
        )));

        // 困难模式箭矢
        hardmodeArrowRecipes(recipeOutput);
        // 晶光刃：对应颜色的陨石光剑 + 25 水晶碎块（困难模式砧 / 无序）
        phasesaber(recipeOutput, SwordItems.WHITE_PHASESABER.toStack(), SwordItems.WHITE_PHASEBLADE);
        phasesaber(recipeOutput, SwordItems.RED_PHASESABER.toStack(), SwordItems.RED_PHASEBLADE);
        phasesaber(recipeOutput, SwordItems.ORANGE_PHASESABER.toStack(), SwordItems.ORANGE_PHASEBLADE);
        phasesaber(recipeOutput, SwordItems.YELLOW_PHASESABER.toStack(), SwordItems.YELLOW_PHASEBLADE);
        phasesaber(recipeOutput, SwordItems.GREEN_PHASESABER.toStack(), SwordItems.GREEN_PHASEBLADE);
        phasesaber(recipeOutput, SwordItems.BLUE_PHASESABER.toStack(), SwordItems.BLUE_PHASEBLADE);
        phasesaber(recipeOutput, SwordItems.PURPLE_PHASESABER.toStack(), SwordItems.PURPLE_PHASEBLADE);
        phasesaber(recipeOutput, SwordItems.PINK_PHASESABER.toStack(), SwordItems.PINK_PHASEBLADE);

        // 光辉飞盘：12 神圣锭 + 16 光明之魂 + 16 力量之魂
        hardmodeAnvil(recipeOutput, BoomerangItems.LIGHT_DISC.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(12, ModTags.Items.INGOTS_HALLOWED),
                'b', AmountIngredient.of(4, MaterialItems.SOUL_OF_LIGHT),
                'c', AmountIngredient.of(4, MaterialItems.SOUL_OF_MIGHT)
        ), List.of(
                "cbc",
                "bab",
                "cbc"
        )));
        // 真永夜刃：20 恐惧之魂 + 20 力量之魂 + 20 视域之魂 + 永夜刃
        hardmodeAnvil(recipeOutput, SwordItems.TRUE_NIGHTS_EDGE.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(20, MaterialItems.SOUL_OF_FRIGHT),
                'b', AmountIngredient.of(20, MaterialItems.SOUL_OF_MIGHT),
                'c', AmountIngredient.of(20, MaterialItems.SOUL_OF_SIGHT),
                'd', Ingredient.of(SwordItems.NIGHTS_EDGE)
        ), List.of(
                " b ",
                "adc"
        )));
        // 断钢剑：12 神圣锭
        hardmodeAnvil(recipeOutput, SwordItems.EXCALIBUR.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_HALLOWED)
        ), List.of(
                " a ",
                " a ",
                "aaa",
                " a "
        )));
        // 真断钢剑：断钢剑 + 24 叶绿锭
        hardmodeAnvil(recipeOutput, SwordItems.TRUE_EXCALIBUR.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(4, ModTags.Items.INGOTS_CHLOROPHYTE),
                'b', AmountIngredient.of(5, ModTags.Items.INGOTS_CHLOROPHYTE),
                'c', Ingredient.of(SwordItems.EXCALIBUR)
        ), List.of(
                " a ",
                " b ",
                "bcb",
                " b "
        )));
        // 泰拉刃：真断钢剑 + 真永夜刃 + 断裂英雄剑，无序合成
        hardmodeAnvil(recipeOutput, SwordItems.TERRA_BLADE.toStack(), Ingredient.of(SwordItems.TRUE_EXCALIBUR), Ingredient.of(SwordItems.TRUE_NIGHTS_EDGE), Ingredient.of(MaterialItems.BROKEN_HERO_SWORD));
        hardmodeAnvil(recipeOutput, SwordItems.ZENITH.toStack(),
                Ingredient.of(SwordItems.TERRA_BLADE),
                Ingredient.of(SwordItems.MEOWMERE),
                Ingredient.of(SwordItems.STAR_WRATH),
                Ingredient.of(SwordItems.INFLUX_WAVER),
                Ingredient.of(SwordItems.THE_HORSEMANS_BLADE),
                Ingredient.of(SwordItems.SEEDLER),
                Ingredient.of(SwordItems.STARFURY),
                Ingredient.of(SwordItems.BEE_KEEPER),
                Ingredient.of(SwordItems.ENCHANTED_SWORD),
                Ingredient.of(SwordItems.COPPER_SHORT_SWORD)
        );
        // 冷鞭：光明之魂 ×8 + 暗影之魂 ×8 + 寒霜核 ×1
        hardmodeAnvil(recipeOutput, WhipItems.COOL_WHIP.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, MaterialItems.SOUL_OF_LIGHT),
                'b', AmountIngredient.of(8, MaterialItems.SOUL_OF_NIGHT),
                'c', Ingredient.of(MaterialItems.FROST_CORE)
        ), List.of(
                "  a ",
                " a a",
                "b  a",
                "c   "
        )));
        // 迪朗达尔：神圣锭 ×12
        hardmodeAnvil(recipeOutput, WhipItems.DURENDAL.toStack(), ShapedRecipePattern.of(Map.of(
                'a', AmountIngredient.of(2, ModTags.Items.INGOTS_HALLOWED)
        ), List.of(
                "  a ",
                " a a",
                "a  a",
                "a   "
        )));
    }

    /// 困难模式箭矢：叶绿箭 1 锭 → 150；圣箭 / 诅咒箭 / 灵液箭 / 毒液箭 用木箭做底料。
    protected void hardmodeArrowRecipes(RecipeOutput recipeOutput) {
        hardmodeAnvil(recipeOutput, ArrowItems.CHLOROPHYTE_ARROW.toStack(150),
                Ingredient.of(MaterialItems.CHLOROPHYTE_INGOT));
        hardmodeAnvil(recipeOutput, ArrowItems.HOLY_ARROW.toStack(150),
                AmountIngredient.of(200, Items.ARROW),
                AmountIngredient.of(3, MaterialItems.PIXIE_DUST),
                Ingredient.of(MaterialItems.UNICORN_HORN));
        hardmodeAnvil(recipeOutput, ArrowItems.CURSED_ARROW.toStack(150),
                AmountIngredient.of(150, Items.ARROW),
                Ingredient.of(MaterialItems.CURSED_FLAME));
        hardmodeAnvil(recipeOutput, ArrowItems.ICHOR_ARROW.toStack(150),
                AmountIngredient.of(150, Items.ARROW),
                Ingredient.of(MaterialItems.ICHOR));
        hardmodeAnvil(recipeOutput, ArrowItems.VENOM_ARROW.toStack(35),
                AmountIngredient.of(35, Items.ARROW),
                Ingredient.of(MaterialItems.VIAL_OF_VENOM));
    }

    /// 晶光刃：同色陨石光剑 + 25 水晶碎块，无序合成。
    protected void phasesaber(RecipeOutput recipeOutput, ItemStack result, ItemLike phaseblade) {
        hardmodeAnvil(recipeOutput, result,
                AmountIngredient.of(25, MaterialItems.CRYSTAL_SHARDS),
                Ingredient.of(phaseblade));
    }

    protected void hardmodeAnvil(RecipeOutput recipeOutput, ItemStack result, ShapedRecipePattern pattern) {
        ResourceLocation id = Confluence.asResource("hardmode_anvil/" + getItemName(result.getItem()));
        recipeOutput.accept(id, new HardmodeAnvilRecipe(result, Either.left(pattern)), null);
    }

    protected void hardmodeAnvil(RecipeOutput recipeOutput, ItemStack result, Ingredient... ingredients) {
        ResourceLocation id = Confluence.asResource("hardmode_anvil/" + getItemName(result.getItem()));
        NonNullList<Ingredient> zingredients = NonNullList.of(Ingredient.EMPTY, ingredients);
        recipeOutput.accept(id, new HardmodeAnvilRecipe(result, Either.right(zingredients)), null);
    }
}
