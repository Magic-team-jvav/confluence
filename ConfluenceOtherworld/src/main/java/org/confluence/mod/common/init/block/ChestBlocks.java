package org.confluence.mod.common.init.block;

import com.mojang.datafixers.DSL;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.block.common.BaseChestBlock;
import org.confluence.mod.common.block.common.BiomeChestBlock;
import org.confluence.mod.common.block.functional.DeathChestBlock;
import org.confluence.mod.common.init.item.ModItems;
import org.confluence.mod.common.init.item.ToolItems;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.function.Predicate;
import java.util.function.Supplier;

import static org.confluence.mod.common.init.block.ModBlocks.BLOCK_ENTITIES;

public class ChestBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Confluence.MODID);
    public static final ArrayList<DeferredBlock<BaseChestBlock>> NORMAL_CHESTS = new ArrayList<>();
    public static final ArrayList<DeferredBlock<DeathChestBlock>> DEATH_CHESTS = new ArrayList<>();

    public static final DeferredBlock<BaseChestBlock> GOLDEN_CHEST = registerNormal("golden_chest", "金宝箱", stack -> {
        if (stack.is(ToolItems.GOLDEN_KEY)) {
            stack.shrink(1);
            return true;
        }
        return false;
    });
    public static final DeferredBlock<DeathChestBlock> DEATH_GOLDEN_CHEST = registerDeath("death_golden_chest", "死人金箱");
    public static final DeferredBlock<BaseChestBlock> SHADOW_CHEST = registerNormal("shadow_chest", "暗影箱", stack -> stack.is(ToolItems.SHADOW_KEY));
    public static final DeferredBlock<BaseChestBlock> FROZEN_CHEST = registerNormal("frozen_chest", "冰冻箱", null);
    public static final DeferredBlock<BaseChestBlock> IVY_CHEST = registerNormal("ivy_chest", "常春藤箱", null);
    public static final DeferredBlock<BaseChestBlock> RICH_MAHOGANY_CHEST = registerNormal("rich_mahogany_chest", "红木箱", null);
    public static final DeferredBlock<BaseChestBlock> MARBLE_CHEST = registerNormal("marble_chest", "大理石箱", null);
    public static final DeferredBlock<BaseChestBlock> GRANITE_CHEST = registerNormal("granite_chest", "花岗岩箱", null);
    public static final DeferredBlock<BaseChestBlock> WATER_CHEST = registerNormal("water_chest", "水中箱", null);
    public static final DeferredBlock<BaseChestBlock> SKYWARE_CHEST = registerNormal("skyware_chest", "天域箱", null);
    public static final DeferredBlock<DeathChestBlock> DEATH_WOODEN_CHEST = registerDeath("death_wooden_chest", "死人木箱");
    public static final DeferredBlock<BaseChestBlock> SANDSTONE_CHEST = registerNormal("sandstone_chest", "沙岩箱", null);
    public static final DeferredBlock<BaseChestBlock> LIVING_WOOD_CHEST = registerNormal("living_wood_chest", "生命木箱", null);
    public static final DeferredBlock<BaseChestBlock> DUNGEON_CHEST = registerNormal("dungeon_chest", "地牢箱", stack -> {
        if (stack.is(ToolItems.GOLDEN_DUNGEON_KEY)) {
            stack.shrink(1);
            return true;
        }
        return false;
    });
    public static final DeferredBlock<BaseChestBlock> LIHZAHRD_CHEST = registerNormal("lihzahrd_chest", "丛林蜥蜴箱", null);
    public static final Supplier<BlockEntityType<BaseChestBlock.BEntity>> BASE_CHEST_ENTITY = ModBlocks.BLOCK_ENTITIES.register("base_chest_entity", () -> BlockEntityType.Builder.of(BaseChestBlock.BEntity::new, NORMAL_CHESTS.stream().map(DeferredBlock::get).toArray(Block[]::new)).build(DSL.remainderType()));
    public static final Supplier<BlockEntityType<DeathChestBlock.BEntity>> DEATH_CHEST_ENTITY = ModBlocks.BLOCK_ENTITIES.register("death_chest_entity", () -> BlockEntityType.Builder.of(DeathChestBlock.BEntity::new, DEATH_CHESTS.stream().map(DeferredBlock::get).toArray(Block[]::new)).build(DSL.remainderType()));

    public static final DeferredBlock<BiomeChestBlock> JUNGLE_CHEST = registerWithItem("jungle_chest", "丛林箱", () -> new BiomeChestBlock(stack -> stack.is(ToolItems.JUNGLE_KEY)));
    public static final DeferredBlock<BiomeChestBlock> CORRUPTION_CHEST = registerWithItem("corruption_chest", "腐化箱", () -> new BiomeChestBlock(stack -> stack.is(ToolItems.CORRUPTION_KEY)));
    public static final DeferredBlock<BiomeChestBlock> CRIMSON_CHEST = registerWithItem("crimson_chest", "猩红箱", () -> new BiomeChestBlock(stack -> stack.is(ToolItems.CRIMSON_KEY)));
    public static final DeferredBlock<BiomeChestBlock> HALLOWED_CHEST = registerWithItem("hallowed_chest", "神圣箱", () -> new BiomeChestBlock(stack -> stack.is(ToolItems.HALLOWED_KEY)));
    public static final DeferredBlock<BiomeChestBlock> ICE_CHEST = registerWithItem("ice_chest", "冰雪箱", () -> new BiomeChestBlock(stack -> stack.is(ToolItems.FROZEN_KEY)));
    public static final DeferredBlock<BiomeChestBlock> DESERT_CHEST = registerWithItem("desert_chest", "沙漠箱", () -> new BiomeChestBlock(stack -> stack.is(ToolItems.DESERT_KEY)));
    public static final DeferredBlock<BiomeChestBlock> OCEAN_CHEST = registerWithItem("ocean_chest", "海洋箱", () -> new BiomeChestBlock(stack -> stack.is(ToolItems.OCEAN_KEY)));
    public static final DeferredBlock<BiomeChestBlock> UNIVERSE_CHEST = registerWithItem("universe_chest", "太空箱", () -> new BiomeChestBlock(stack -> stack.is(ToolItems.UNIVERSE_KEY)));
    public static final DeferredBlock<BiomeChestBlock> MECHANIC_SAFE_CHEST = registerWithItem("mechanic_safe_chest", "机械保险箱", () -> new BiomeChestBlock(stack -> stack.is(ToolItems.MECHANIC_SAFE_KEY)));
    public static final Supplier<BlockEntityType<BiomeChestBlock.BEntity>> BIOME_CHEST_ENTITY = BLOCK_ENTITIES.register("biome_chest_entity", () -> BlockEntityType.Builder.of(BiomeChestBlock.BEntity::new, JUNGLE_CHEST.get(), CORRUPTION_CHEST.get(), CRIMSON_CHEST.get(), HALLOWED_CHEST.get(), ICE_CHEST.get(), DESERT_CHEST.get(), OCEAN_CHEST.get(), UNIVERSE_CHEST.get(), MECHANIC_SAFE_CHEST.get()).build(DSL.remainderType()));

    private static DeferredBlock<BaseChestBlock> registerNormal(String id, @Nullable Predicate<ItemStack> predicate) {
        DeferredBlock<BaseChestBlock> block = BLOCKS.register(id, () -> new BaseChestBlock(predicate == null ? null : (stack, state, level, pos, player, hand, hitResult) -> {
            if (predicate.test(stack)) {
                Direction relativeDir = ChestBlock.getConnectedDirection(state);
                boolean isDouble = state.getValue(ChestBlock.TYPE) != ChestType.SINGLE;
                if (level instanceof ServerLevel serverLevel) {
                    serverLevel.playSound(null, pos, SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS);
                    double posX = pos.getX() + 0.5;
                    double posZ = pos.getZ() + 0.5;
                    if (isDouble) {
                        posX += relativeDir.getStepX() * 0.5;
                        posZ += relativeDir.getStepZ() * 0.5;
                    }
                    serverLevel.sendParticles(
                            new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CHAIN.defaultBlockState()),
                            posX, pos.getY() + 0.5, posZ, 200, 0.0625, 0.0625, 0.0625, 0.15
                    );
                    level.setBlockAndUpdate(pos, state.setValue(BaseChestBlock.UNLOCKED, true));
                }
                return true;
            }
            return false;
        }));
        ModItems.BLOCK_ITEMS.register(id, () -> new BaseChestBlock.BItem(block.get(), new Item.Properties()));
        NORMAL_CHESTS.add(block);
        return block;
    }

    private static DeferredBlock<DeathChestBlock> registerDeath(String id) {
        DeferredBlock<DeathChestBlock> block = registerWithItem(id, DeathChestBlock::new);
        DEATH_CHESTS.add(block);
        return block;
    }

    private static <B extends Block> DeferredBlock<B> registerWithItem(String id, Supplier<B> supplier) {
        DeferredBlock<B> block = BLOCKS.register(id, supplier);
        ModItems.BLOCK_ITEMS.registerSimpleBlockItem(block);
        return block;
    }

    private static DeferredBlock<BaseChestBlock> registerNormal(String registryId, String chineseName, @Nullable Predicate<ItemStack> predicate) {
        DeferredBlock<BaseChestBlock> entry = registerNormal(registryId, predicate);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), chineseName));
        return entry;
    }

    private static DeferredBlock<DeathChestBlock> registerDeath(String registryId, String chineseName) {
        DeferredBlock<DeathChestBlock> entry = registerDeath(registryId);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), chineseName));
        return entry;
    }

    private static <B extends Block> DeferredBlock<B> registerWithItem(String registryId, String chineseName, Supplier<B> supplier) {
        DeferredBlock<B> entry = registerWithItem(registryId, supplier);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), chineseName));
        return entry;
    }
}
