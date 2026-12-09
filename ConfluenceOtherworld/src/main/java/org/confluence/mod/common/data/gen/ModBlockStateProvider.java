package org.confluence.mod.common.data.gen;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.level.block.*;
import net.minecraftforge.client.model.generators.BlockStateProvider;
import net.minecraftforge.client.model.generators.ConfiguredModel;
import net.minecraftforge.client.model.generators.ModelFile;
import net.minecraftforge.common.data.ExistingFileHelper;
import net.minecraftforge.registries.ForgeRegistries;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.block.natural.LogBlockSet;
import org.confluence.mod.common.block.palettes.DecoBlockSet;
import org.confluence.mod.common.init.block.*;

import java.io.FileNotFoundException;
import java.util.function.Supplier;

import static org.confluence.mod.Confluence.MODID;

/// 生成结构固定、能够由注册信息完整推导的方块状态和模型。
///
/// 主资源目录中的手写 JSON 始终拥有优先权。随机变体、特殊旋转、自定义几何等复杂资源
/// 不在这里重新描述，避免每增加一种复杂方块都继续扩充专用名单和分支。
public final class ModBlockStateProvider extends BlockStateProvider {
    private final ExistingFileHelper existingFileHelper;

    public ModBlockStateProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
        super(output, MODID, existingFileHelper);
        this.existingFileHelper = existingFileHelper;
    }

    @Override
    protected void registerStatesAndModels() {
        OreBlocks.BLOCKS.getEntries().forEach(entry -> simpleBlockIfAbsent(entry.get(), oreTexture(entry.getId().getPath())));
        DecorativeBlocks.BLOCKS.getEntries().forEach(entry -> simpleBlockIfAbsent(entry.get(), decorationTexture(entry.getId().getPath())));
        simpleBlockIfAbsent(NatureBlocks.SPIDER_NEST_STONE.get(), Confluence.asResource("block/spider_nest/spider_nest_stone"));
        simpleBlockIfAbsent(FunctionalBlocks.VOID_VAULT.get(), Confluence.asResource("block/functional/storage/void_vault"));

        for (LogBlockSet blockSet : LogBlockSet.LOG_BLOCK_SETS) {
            registerLogSet(blockSet);
        }
        for (DecoBlockSet blockSet : DecoBlockSet.DECO_BLOCK_SETS) {
            registerDecorationSet(blockSet);
        }
        TorchBlocks.BLOCKS.getEntries().forEach(entry -> {
            Block block = entry.get();
            String path = entry.getId().getPath();
            /// WallTorchBlock 是 TorchBlock 的子类，必须先判断墙挂形态。
            if (block instanceof WallTorchBlock) {
                registerWallTorch(block, path, torchTexture(path));
            } else if (block instanceof TorchBlock) {
                registerTorch(block, path, torchTexture(path));
            }
        });
    }

    private void registerLogSet(LogBlockSet blockSet) {
        String id = blockSet.id;
        String textureFolder = "block/wood/" + id + "/";
        ResourceLocation planks = Confluence.asResource(textureFolder + id + "_planks");
        simpleBlockIfAbsent(blockSet.PLANKS.get(), planks);

        ResourceLocation logSide = Confluence.asResource(textureFolder + id + "_log");
        ResourceLocation logTop = Confluence.asResource(textureFolder + id + "_log_top");
        if (blockSet.LOG.isBound() && hasTexture(logSide) && hasTexture(logTop)) {
            if (shouldGenerate(blockSet.LOG.get())) {
                axisBlock(blockSet.LOG.get(), logSide, logTop);
            } else {
                ensureLogModels(id + "_log", logSide, logTop);
            }
        }
        ResourceLocation strippedLogSide = Confluence.asResource(textureFolder + "stripped_" + id + "_log");
        ResourceLocation strippedLogTop = Confluence.asResource(textureFolder + "stripped_" + id + "_log_top");
        if (blockSet.STRIPPED_LOG.isBound() && hasTexture(strippedLogSide) && hasTexture(strippedLogTop)) {
            if (shouldGenerate(blockSet.STRIPPED_LOG.get())) {
                axisBlock(blockSet.STRIPPED_LOG.get(), strippedLogSide, strippedLogTop);
            } else {
                ensureLogModels("stripped_" + id + "_log", strippedLogSide, strippedLogTop);
            }
        }
        ResourceLocation leavesTexture = Confluence.asResource(textureFolder + id + "_leaves");
        if (blockSet.LEAVES.isBound() && hasTexture(leavesTexture)) {
            ResourceLocation leavesModel = Confluence.asResource("block/" + id + "_leaves");
            ModelFile leaves = hasHandwrittenModel(leavesModel)
                    ? models().getExistingFile(leavesModel)
                    : models().withExistingParent(id + "_leaves", "block/leaves").texture("all", leavesTexture);
            if (shouldGenerate(blockSet.LEAVES.get())) {
                getVariantBuilder(blockSet.LEAVES.get()).partialState()
                        .setModels(new ConfiguredModel(leaves));
            }
        }
        if (blockSet.WOOD.isBound() && shouldGenerate(blockSet.WOOD.get()) && hasTexture(logSide)) {
            ModelFile model = models().cubeColumn(id + "_wood", logSide, logSide);
            axisBlock(blockSet.WOOD.get(), model, model);
        }
        if (blockSet.STRIPPED_WOOD.isBound() && shouldGenerate(blockSet.STRIPPED_WOOD.get()) && hasTexture(strippedLogSide)) {
            ModelFile model = models().cubeColumn("stripped_" + id + "_wood", strippedLogSide, strippedLogSide);
            axisBlock(blockSet.STRIPPED_WOOD.get(), model, model);
        }

        if (blockSet.BUTTON.isBound() && shouldGenerate(blockSet.BUTTON.get())) {
            buttonBlock(blockSet.BUTTON.get(), planks);
            models().withExistingParent(id + "_button_inventory", "block/button_inventory")
                    .texture("texture", planks);
        }
        if (blockSet.FENCE.isBound() && shouldGenerate(blockSet.FENCE.get())) {
            fenceBlock(blockSet.FENCE.get(), planks);
            models().withExistingParent(id + "_fence_inventory", "block/fence_inventory")
                    .texture("texture", planks);
        }
        if (blockSet.FENCE_GATE.isBound() && shouldGenerate(blockSet.FENCE_GATE.get())) {
            fenceGateBlock(blockSet.FENCE_GATE.get(), planks);
        }
        if (blockSet.PRESSURE_PLATE.isBound() && shouldGenerate(blockSet.PRESSURE_PLATE.get())) {
            pressurePlateBlock(blockSet.PRESSURE_PLATE.get(), planks);
        }
        if (blockSet.SLAB.isBound() && shouldGenerate(blockSet.SLAB.get())) {
            slabBlock(blockSet.SLAB.get(), Confluence.asResource("block/" + id + "_planks"), planks);
        }
        if (blockSet.STAIRS.isBound() && shouldGenerate(blockSet.STAIRS.get())) {
            stairsBlock(blockSet.STAIRS.get(), planks);
        }
        if (blockSet.SIGN.isBound() && shouldGenerate(blockSet.SIGN.get()) && shouldGenerate(blockSet.WALL_SIGN.get())) {
            signBlock(blockSet.SIGN.get(), blockSet.WALL_SIGN.get(), planks);
        }
        ResourceLocation trapdoor = Confluence.asResource(textureFolder + id + "_trapdoor");
        if (blockSet.TRAPDOOR.isBound() && shouldGenerate(blockSet.TRAPDOOR.get()) && hasTexture(trapdoor)) {
            trapdoorBlockWithRenderType(blockSet.TRAPDOOR.get(), trapdoor, true, "cutout");
        }
        ResourceLocation doorBottom = Confluence.asResource(textureFolder + id + "_door_bottom");
        ResourceLocation doorTop = Confluence.asResource(textureFolder + id + "_door_top");
        if (blockSet.DOOR.isBound() && shouldGenerate(blockSet.DOOR.get()) && hasTexture(doorBottom) && hasTexture(doorTop)) {
            doorBlockWithRenderType(blockSet.DOOR.get(), doorBottom, doorTop, "cutout");
        }
        if (blockSet.HANGING_SIGN.isBound() && shouldGenerate(blockSet.HANGING_SIGN.get()) && shouldGenerate(blockSet.WALL_HANGING_SIGN.get())) {
            hangingSignBlock(blockSet.HANGING_SIGN.get(), blockSet.WALL_HANGING_SIGN.get(), planks);
        }
        if (blockSet.CHISELED_PLANKS.isBound()) {
            simpleBlockIfAbsent(blockSet.CHISELED_PLANKS.get(), Confluence.asResource(textureFolder + "chiseled_" + id + "_planks"));
        }
        ResourceLocation saplingModel = Confluence.asResource("block/" + id + "_sapling");
        ResourceLocation saplingTexture = Confluence.asResource(textureFolder + id + "_sapling");
        if (blockSet.SAPLING.isBound() && !hasHandwrittenModel(saplingModel) && hasTexture(saplingTexture)) {
            models().withExistingParent(id + "_sapling", "block/cross")
                    .texture("cross", saplingTexture);
        }
    }

    private void registerDecorationSet(DecoBlockSet blockSet) {
        ResourceLocation texture = decorationTexture(blockSet.id);
        if (!hasTexture(texture)) {
            return;
        }

        ModelFile full = modelOrGenerate(blockSet.id, () -> models().cubeAll(blockSet.id, texture));
        ModelFile stairs = modelOrGenerate(blockSet.id + "_stairs", () -> models().stairs(blockSet.id + "_stairs", texture, texture, texture));
        ModelFile stairsInner = modelOrGenerate(blockSet.id + "_stairs_inner", () -> models().stairsInner(blockSet.id + "_stairs_inner", texture, texture, texture));
        ModelFile stairsOuter = modelOrGenerate(blockSet.id + "_stairs_outer", () -> models().stairsOuter(blockSet.id + "_stairs_outer", texture, texture, texture));
        ModelFile slab = modelOrGenerate(blockSet.id + "_slab", () -> models().slab(blockSet.id + "_slab", texture, texture, texture));
        ModelFile slabTop = modelOrGenerate(blockSet.id + "_slab_top", () -> models().slabTop(blockSet.id + "_slab_top", texture, texture, texture));
        ModelFile slabFull = modelOrGenerate(blockSet.id + "_slab_full", () -> models().cubeAll(blockSet.id + "_slab_full", texture));
        ModelFile wallPost = modelOrGenerate(blockSet.id + "_wall_post", () -> models().wallPost(blockSet.id + "_wall_post", texture));
        ModelFile wallSide = modelOrGenerate(blockSet.id + "_wall_side", () -> models().wallSide(blockSet.id + "_wall_side", texture));
        ModelFile wallSideTall = modelOrGenerate(blockSet.id + "_wall_side_tall", () -> models().wallSideTall(blockSet.id + "_wall_side_tall", texture));
        modelOrGenerate(
                blockSet.id + "_wall_inventory",
                () -> models().withExistingParent(
                                blockSet.id + "_wall_inventory", "block/wall_inventory")
                        .texture("wall", texture));

        if (shouldGenerate(blockSet.FULL.get())) {
            simpleBlock(blockSet.FULL.get(), full);
        }
        if (shouldGenerate(blockSet.STAIRS.get())) {
            stairsBlock(blockSet.STAIRS.get(), stairs, stairsInner, stairsOuter);
        }
        if (shouldGenerate(blockSet.SLAB.get())) {
            slabBlock(blockSet.SLAB.get(), slab, slabTop, slabFull);
        }
        if (shouldGenerate(blockSet.WALL.get())) {
            wallBlock(blockSet.WALL.get(), wallPost, wallSide, wallSideTall);
        }
    }

    /// 获取已有手写模型，或生成一个结构可由方块组定义完整推导的常规模型。
    /// 方块状态和模型分别判断所有权，部分手写时不会再把同组的其他模型一起跳过。
    private ModelFile modelOrGenerate(String path, Supplier<ModelFile> factory) {
        ResourceLocation location = Confluence.asResource("block/" + path);
        return hasHandwrittenModel(location)
                ? models().getExistingFile(location)
                : factory.get();
    }

    private void ensureLogModels(String path, ResourceLocation side, ResourceLocation end) {
        ResourceLocation vertical = Confluence.asResource("block/" + path);
        if (!hasHandwrittenModel(vertical)) {
            models().cubeColumn(path, side, end);
        }
        ResourceLocation horizontal = Confluence.asResource("block/" + path + "_horizontal");
        if (!hasHandwrittenModel(horizontal)) {
            models().withExistingParent(path + "_horizontal", "block/cube_column_horizontal")
                    .texture("side", side)
                    .texture("end", end);
        }
    }

    private static ResourceLocation decorationTexture(String path) {
        if (path.endsWith("_bricks"))
            return Confluence.asResource("block/decorative/bricks/" + path);
        if (path.endsWith("pure_glass") || path.equals("soul_glass"))
            return Confluence.asResource("block/decorative/glass/" + path);
        if (path.endsWith("_paper_pane") || path.endsWith("_paper_pane_lamp"))
            return Confluence.asResource("block/decorative/paper/" + path);
        if (path.equals("sun_plate") || path.equals("moon_plate") || path.equals("disc_block"))
            return Confluence.asResource("block/decorative/plate/" + path);
        String folder = switch (path) {
            case "asphalt_block", "copper_tiles", "tin_tiles" -> "decorative/building/";
            case "flinx_fur_block", "poo_block", "rainbow_wool" -> "decorative/novelty/";
            case "mural_block" -> "decorative/art/";
            case "rainbow_gel_block" -> "decorative/gel/";
            case "star_cloud_block", "fallen_star_block" -> "cloud/";
            case "lihzahrd_tiles", "polished_lihzahrd", "lihzahrd_stone", "lihzahrd_cobblestone" ->
                    "lihzahrd/";
            default -> "";
        };
        return Confluence.asResource("block/" + folder + path);
    }

    private static ResourceLocation oreTexture(String path) {
        if (path.startsWith("corruption_"))
            return Confluence.asResource("block/ore/corruption/" + path);
        if (path.startsWith("fleshification_"))
            return Confluence.asResource("block/ore/crimson/" + path);
        if (path.startsWith("sanctification_"))
            return Confluence.asResource("block/ore/hallow/" + path);
        if (path.startsWith("deepslate_") && path.endsWith("_ore"))
            return Confluence.asResource("block/ore/deepslate/" + path);
        if (path.endsWith("_ore")) return Confluence.asResource("block/ore/" + path);
        if (path.startsWith("raw_") && path.endsWith("_block"))
            return Confluence.asResource("block/ore/raw/" + path);
        String folder = switch (path) {
            case "cold_crystal_block", "gelstone_block", "meteorite_block", "opal_block" ->
                    "ore/storage/";
            default -> "";
        };
        return Confluence.asResource("block/" + folder + path);
    }

    private void simpleBlockIfAbsent(Block block) {
        simpleBlockIfAbsent(block, Confluence.asResource("block/" + BuiltInRegistries.BLOCK.getKey(block).getPath()));
    }

    private void simpleBlockIfAbsent(Block block, ResourceLocation texture) {
        if (!shouldGenerate(block)) {
            return;
        }
        ResourceLocation model = Confluence.asResource("block/" + BuiltInRegistries.BLOCK.getKey(block).getPath());
        if (hasHandwrittenModel(model)) {
            simpleBlock(block, models().getExistingFile(model));
        } else if (hasTexture(texture)) {
            /// 只有存在同名纹理时才能从注册名完整推导 cube_all 模型。
            /// 没有同名纹理的方块通常复用其他纹理或需要复杂状态，应继续保留手写资源，
            /// 不能让通用生成规则猜测模型并阻断整个 DataGen。
            simpleBlock(block, models().cubeAll(BuiltInRegistries.BLOCK.getKey(block).getPath(), texture));
        }
    }

    public void hangingSignBlock(CeilingHangingSignBlock hangingSign, WallHangingSignBlock wallHangingSign, ResourceLocation texture) {
        ModelFile model = models().sign(ForgeRegistries.BLOCKS.getKey(hangingSign).getPath(), texture);
        simpleBlock(hangingSign, model);
        simpleBlock(wallHangingSign, model);
    }

    /// 火把没有可随机化的属性，模型只是继承原版模板并引用同一张纹理，因此整组资源都能由注册
    /// 信息完整推导：直立形态只有一个状态，墙挂形态只有朝向。
    private void registerTorch(Block block, String path, ResourceLocation texture) {
        if (!shouldGenerate(block) || !hasTexture(texture)) {
            return;
        }
        getVariantBuilder(block).partialState()
                .setModels(new ConfiguredModel(torchModel(path, "block/template_torch", texture)));
    }

    private void registerWallTorch(Block block, String path, ResourceLocation texture) {
        if (!shouldGenerate(block) || !hasTexture(texture)) {
            return;
        }
        ModelFile model = torchModel(path, "block/template_torch_wall", texture);
        /// 原版墙挂火把以朝东为 0 度（east 0 / south 90 / west 180 / north 270），而 Forge 的
        /// horizontalBlock 会在此基础上再多转 180 度，故这里按原版映射显式给出角度。
        getVariantBuilder(block).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(model)
                .rotationY(switch (state.getValue(WallTorchBlock.FACING)) {
                    case EAST -> 0;
                    case SOUTH -> 90;
                    case WEST -> 180;
                    default -> 270;
                })
                .build());
    }

    private ModelFile torchModel(String path, String parent, ResourceLocation texture) {
        ResourceLocation location = Confluence.asResource("block/" + path);
        return hasHandwrittenModel(location)
                ? models().getExistingFile(location)
                : models().withExistingParent(path, parent).renderType("cutout").texture("torch", texture);
    }

    /// 火把纹理统一放在 `textures/block/torch/` 下，墙挂形态与直立形态共用同一张图。
    private ResourceLocation torchTexture(String path) {
        return Confluence.asResource("block/torch/" + path.replace("_wall_torch", "_torch"));
    }

    private boolean shouldGenerate(Block block) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        try {
            existingFileHelper.getResource(id, PackType.CLIENT_RESOURCES, ".json", "blockstates");
            return false;
        } catch (FileNotFoundException ignored) {
            return true;
        }
    }

    private boolean hasHandwrittenModel(ResourceLocation model) {
        try {
            existingFileHelper.getResource(model, PackType.CLIENT_RESOURCES, ".json", "models");
            return true;
        } catch (FileNotFoundException ignored) {
            return false;
        }
    }

    private boolean hasTexture(ResourceLocation model) {
        try {
            existingFileHelper.getResource(model, PackType.CLIENT_RESOURCES, ".png", "textures");
            return true;
        } catch (FileNotFoundException ignored) {
            return false;
        }
    }
}
