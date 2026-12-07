package org.confluence.mod.common.init.block;

import com.mojang.datafixers.DSL;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.confluence.lib.ConfluenceMagicLib;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.lib.util.MobEffectInstanceData;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.block.common.EnchantedFragileBricksBlock;
import org.confluence.mod.common.block.functional.*;
import org.confluence.mod.common.block.functional.boulder.BoulderBlock;
import org.confluence.mod.common.block.functional.boulder.ContactEffectBoulderBlock;
import org.confluence.mod.common.block.functional.boulder.FullCollisionBoulderBlock;
import org.confluence.mod.common.block.functional.boulder.GeoBoulderBlock;
import org.confluence.mod.common.block.functional.crafting.*;
import org.confluence.mod.common.block.functional.crafting.LoomBlock;
import org.confluence.mod.common.block.functional.network.INetworkBlock;
import org.confluence.mod.common.block.functional.terraform.EnvironmentalMachineBlock;
import org.confluence.mod.common.block.natural.MagicMailBox;
import org.confluence.mod.common.block.natural.TreeHolesBlock;
import org.confluence.mod.common.entity.projectile.boulder.*;
import org.confluence.mod.common.init.ModEffects;
import org.confluence.mod.common.init.item.MaterialItems;
import org.confluence.mod.common.init.item.ModItems;
import org.confluence.mod.mixin.world.level.block.AnvilBlockMixin;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

import static net.minecraft.world.level.block.Blocks.LANTERN;
import static net.minecraft.world.level.block.Blocks.TUFF_BRICKS;
import static org.confluence.mod.common.init.block.ModBlocks.BLOCK_ENTITIES;

public class FunctionalBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Confluence.MODID);
    static List<DeferredBlock<? extends Block>> MECHANICAL_BLOCKS = new ArrayList<>();

    public static final DeferredBlock<EnvironmentalMachineBlock> CLENTAMINATOR = registerWithItem("clentaminator", "环境改造器", () -> new EnvironmentalMachineBlock(false), EnvironmentalMachineBlock.BItem::new);
    public static final DeferredBlock<EnvironmentalMachineBlock> TERRAFORMER = registerWithItem("terraformer", "世界改造器", () -> new EnvironmentalMachineBlock(true), EnvironmentalMachineBlock.BItem::new);
    public static final Supplier<BlockEntityType<EnvironmentalMachineBlock.BEntity>> ENVIRONMENTAL_MACHINE_ENTITY = BLOCK_ENTITIES.register("environmental_machine", () -> BlockEntityType.Builder.of(EnvironmentalMachineBlock.BEntity::new, CLENTAMINATOR.get(), TERRAFORMER.get()).build(DSL.remainderType()));


    public static final DeferredBlock<ExtractinatorBlock> EXTRACTINATOR = registerWithItem("extractinator", "提炼机", () -> new ExtractinatorBlock(BlockBehaviour.Properties.of().strength(2.2F, 5.0F).requiresCorrectToolForDrops()), ExtractinatorBlock.BItem::new);
    public static final Supplier<BlockEntityType<ExtractinatorBlock.BEntity>> EXTRACTINATOR_ENTITY = BLOCK_ENTITIES.register("extractinator_entity", () -> BlockEntityType.Builder.of(ExtractinatorBlock.BEntity::new, EXTRACTINATOR.get()).build(DSL.remainderType()));

    public static final DeferredBlock<AltarBlock> DEMON_ALTAR = registerWithItem("demon_altar", "恶魔祭坛", () -> new AltarBlock(BlockBehaviour.Properties.of().strength(3.0F, 18000.0F).lightLevel(state -> 5), AltarBlock.Variant.DEMON), AltarBlock.BItem::new);
    public static final DeferredBlock<AltarBlock> CRIMSON_ALTAR = registerWithItem("crimson_altar", "猩红祭坛", () -> new AltarBlock(BlockBehaviour.Properties.of().strength(3.0F, 18000.0F).lightLevel(state -> 5), AltarBlock.Variant.CRIMSON), AltarBlock.BItem::new);
    public static final Supplier<BlockEntityType<AltarBlock.BEntity>> ALTAR_BLOCK_ENTITY = BLOCK_ENTITIES.register("altar_block_entity", () -> BlockEntityType.Builder.of(AltarBlock.BEntity::new, DEMON_ALTAR.get(), CRIMSON_ALTAR.get()).build(DSL.remainderType()));

    public static final DeferredBlock<SkyMillBlock> SKY_MILL = registerWithItem("sky_mill", "天磨", () -> new SkyMillBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.GRINDSTONE)), SkyMillBlock.BItem::new);
    public static final Supplier<BlockEntityType<SkyMillBlock.BEntity>> SKY_MILL_ENTITY = BLOCK_ENTITIES.register("sky_mill_entity", () -> BlockEntityType.Builder.of(SkyMillBlock.BEntity::new, SKY_MILL.get()).build(DSL.remainderType()));
    public static final DeferredBlock<HeavyWorkBenchBlock> HEAVY_WORK_BENCH = registerWithItem("heavy_work_bench", "重型工作台", () -> new HeavyWorkBenchBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_BRICKS)), block -> new BlockItem(block, new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, ModRarity.WHITE)));
    public static final DeferredBlock<SawmillBlock> SAWMILL = registerWithItem("sawmill", "锯木机", () -> new SawmillBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_WOOD)), block -> new BlockItem(block, new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, ModRarity.WHITE)));
    public static final DeferredBlock<HellforgeBlock> HELLFORGE = registerWithItem("hellforge", "地狱熔炉", () -> new HellforgeBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.MAGMA_BLOCK).lightLevel(state -> state.getValue(BlockStateProperties.LIT) ? 15 : 7).noOcclusion()), block -> new BlockItem(block, new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, ModRarity.WHITE)));
    public static final Supplier<BlockEntityType<HellforgeBlock.BEntity>> HELLFORGE_ENTITY = BLOCK_ENTITIES.register("hellforge_entity", () -> BlockEntityType.Builder.of(HellforgeBlock.BEntity::new, HELLFORGE.get()).build(DSL.remainderType()));
    public static final DeferredBlock<CookingPotBlock> COOKING_POT = registerWithItem("cooking_pot", "烹饪锅", () -> new CookingPotBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CAULDRON)), block -> new CookingPotBlock.BItem(block, new Item.Properties()));
    public static final Supplier<BlockEntityType<CookingPotBlock.BEntity>> COOKING_POT_ENTITY = BLOCK_ENTITIES.register("cooking_pot_entity", () -> BlockEntityType.Builder.of(CookingPotBlock.BEntity::new, COOKING_POT.get()).build(DSL.remainderType()));
    public static final DeferredBlock<BaseCauldronBlock> CAULDRON = registerWithItem("cauldron", "大锅", () -> new BaseCauldronBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CAULDRON)));
    public static final Supplier<BlockEntityType<BaseCauldronBlock.BEntity>> CAULDRON_ENTITY = BLOCK_ENTITIES.register("cauldron_entity", () -> BlockEntityType.Builder.of(BaseCauldronBlock.BEntity::new, CAULDRON.get()).build(DSL.remainderType()));
    public static final DeferredBlock<AlchemyTableBlock> ALCHEMY_TABLE = registerWithItem("alchemy_table", "炼药桌", () -> new AlchemyTableBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.ENCHANTING_TABLE).lightLevel(state -> 0)), block -> new BlockItem(block, new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, ModRarity.BLUE)));
    /// 炼药瓶：可放置的炼药工作方块，右键打开炼药桌界面（配方复用），但没有概率保留材料的效果
    public static final DeferredBlock<BrewingVialBlock> BREWING_VIAL = registerWithItem("brewing_vial", "炼药瓶", () -> new BrewingVialBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS).strength(0.05F).noOcclusion()), block -> new BlockItem(block, new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, ModRarity.WHITE)));
    public static final DeferredBlock<SolidifierBlock> SOLIDIFIER = registerWithItem("solidifier", "固化机", () -> new SolidifierBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BARREL)), block -> new BlockItem(block, new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, ModRarity.WHITE)));
    public static final DeferredBlock<WeatherVaneBlock> WEATHER_VANE = registerWithItem("weather_vane", "风向标", () -> new WeatherVaneBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BARS)), block -> new BlockItem(block, new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, ModRarity.BLUE)));
    public static final Supplier<BlockEntityType<WeatherVaneBlock.BEntity>> WEATHER_VANE_ENTITY = BLOCK_ENTITIES.register("weather_vane_entity", () -> BlockEntityType.Builder.of(WeatherVaneBlock.BEntity::new, WEATHER_VANE.get()).build(DSL.remainderType()));
    // 机械 Boss 召唤装置：夜间自动预热 20 秒后召唤，潜行右键立即召唤并消耗自身。
    public static final DeferredBlock<BossConjuringBlock> EARTHSHAKER_DEVICE = registerWithItem("earthshaker_device", "地震锤", () -> new BossConjuringBlock(BlockBehaviour.Properties.of().strength(3.0F, 6.0F).sound(SoundType.METAL).noOcclusion(), BossConjuringBlock.Variant.DESTROYER, BossConjuringBlock.EARTHSHAKER_SHAPE), block -> new BossConjuringBlock.BItem(block, ModRarity.PINK));
    public static final DeferredBlock<BossConjuringBlock> DUAL_FLASH_LIGHTHOUSE = registerWithItem("dual_flash_lighthouse", "“灯塔”装置", () -> new BossConjuringBlock(BlockBehaviour.Properties.of().strength(3.0F, 6.0F).sound(SoundType.METAL).noOcclusion().lightLevel(state -> state.getValue(BossConjuringBlock.ACTIVE) ? 13 : 4), BossConjuringBlock.Variant.TWINS, BossConjuringBlock.LIGHTHOUSE_SHAPE), block -> new BossConjuringBlock.BItem(block, ModRarity.PINK));
    // TODO 暂时禁用机械骷髅王基站（phantom_base_station），恢复时连同 BossConjuringBlock.Variant.SKELETON_PRIME 一起放出来
    // public static final DeferredBlock<BossConjuringBlock> PHANTOM_BASE_STATION = registerWithItem("phantom_base_station", "“屠杀”广播基站-66.6MHz", () -> new BossConjuringBlock(BlockBehaviour.Properties.of().strength(3.0F, 6.0F).sound(SoundType.METAL).noOcclusion().lightLevel(state -> state.getValue(BossConjuringBlock.ACTIVE) ? 6 : 0), BossConjuringBlock.Variant.SKELETON_PRIME, BossConjuringBlock.BASE_STATION_SHAPE), block -> new BossConjuringBlock.BItem(block, ModRarity.PINK));
    public static final Supplier<BlockEntityType<BossConjuringBlock.BEntity>> BOSS_CONJURING_ENTITY = BLOCK_ENTITIES.register("boss_conjuring_entity", () -> BlockEntityType.Builder.of(BossConjuringBlock.BEntity::new, EARTHSHAKER_DEVICE.get(), DUAL_FLASH_LIGHTHOUSE.get()).build(DSL.remainderType()));

    public static final DeferredBlock<TuffBoothBlock> TUFF_BOOTH = registerWithItem("tuff_booth", "凝灰岩展台", () -> new TuffBoothBlock(BlockBehaviour.Properties.ofFullCopy(TUFF_BRICKS)), block -> new BlockItem(block, new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, ModRarity.WHITE)));
    public static final Supplier<BlockEntityType<TuffBoothBlock.TuffBoothBlockEntity>> TUFF_BOOTH_ENTITY =
            BLOCK_ENTITIES.register("tuff_booth_entity", () ->
                    BlockEntityType.Builder.of(TuffBoothBlock.TuffBoothBlockEntity::new, TUFF_BOOTH.get()).build(DSL.remainderType())
            );

    /// [AnvilBlockMixin]
    public static final DeferredBlock<AnvilBlock> LEAD_ANVIL = registerWithItem("lead_anvil", "铅砧", () -> new AnvilBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.ANVIL)));
    public static final DeferredBlock<AnvilBlock> CHIPPED_LEAD_ANVIL = registerWithItem("chipped_lead_anvil", "开裂的铅砧", () -> new AnvilBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CHIPPED_ANVIL)));
    public static final DeferredBlock<AnvilBlock> DAMAGED_LEAD_ANVIL = registerWithItem("damaged_lead_anvil", "损坏的铅砧", () -> new AnvilBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.DAMAGED_ANVIL)));
    public static final DeferredBlock<SharpeningStationBlock> SHARPENING_STATION = registerWithItem("sharpening_station", "利器站", () -> new SharpeningStationBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONECUTTER)), block -> new BlockItem(block, new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, ModRarity.BLUE)));
    public static final DeferredBlock<AmmoBoxBlock> AMMO_BOX = registerWithItem("ammo_box", "弹药箱", () -> new AmmoBoxBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CHEST)), block -> new BlockItem(block, new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, ModRarity.LIGHT_PURPLE)));
    public static final DeferredBlock<BewitchingTableBlock> BEWITCHING_TABLE = registerWithItem("bewitching_table", "施法桌", () -> new BewitchingTableBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.ENCHANTING_TABLE).lightLevel(state -> 0)), block -> new BlockItem(block, new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, ModRarity.BLUE)));
    public static final Supplier<BlockEntityType<BewitchingTableBlock.BEntity>> BEWITCHING_TABLE_ENTITY = BLOCK_ENTITIES.register("bewitching_table_entity", () -> BlockEntityType.Builder.of(BewitchingTableBlock.BEntity::new, BEWITCHING_TABLE.get()).build(DSL.remainderType()));
    public static final DeferredBlock<KegBlock> KEG = registerWithItem("keg", "酒桶", () -> new KegBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BARREL)), block -> new BlockItem(block, new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, ModRarity.WHITE)));
    public static final DeferredBlock<CrystalBallBlock> CRYSTAL_BALL = registerWithItem("crystal_ball", "水晶球", () -> new CrystalBallBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BEACON).sound(SoundType.AMETHYST)), block -> new BlockItem(block, new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, ModRarity.ORANGE)));
    public static final DeferredBlock<HardmodeAnvilBlock> MYTHRIL_ANVIL = registerWithItem("mythril_anvil", "秘银砧", () -> new HardmodeAnvilBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.ANVIL)), block -> new BlockItem(block, new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, ModRarity.ORANGE)));
    public static final DeferredBlock<HardmodeAnvilBlock> ORICHALCUM_ANVIL = registerWithItem("orichalcum_anvil", "山铜砧", () -> new HardmodeAnvilBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.ANVIL)), block -> new BlockItem(block, new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, ModRarity.ORANGE)));
    public static final DeferredBlock<ChlorophyteExtractinatorBlock> CHLOROPHYTE_EXTRACTINATOR = registerWithItem("chlorophyte_extractinator", "叶绿提炼机", () -> new ChlorophyteExtractinatorBlock(BlockBehaviour.Properties.of().strength(4.4F, 10.0F).requiresCorrectToolForDrops()), block -> new BlockItem(block, new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, ModRarity.LIME)));
    public static final DeferredBlock<SingleItemStackSwapperBlock> BLEND_O_MATIC = registerWithItemWithEnglishName("blend_o_matic", "搅拌机", "Blend-O-Matic", () -> new SingleItemStackSwapperBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CAULDRON), 1, itemStack -> itemStack.is(MaterialItems.RAW_ASPHALT) ? DecorativeBlocks.ASPHALT_BLOCK.toStack() : ItemStack.EMPTY), block -> new BlockItem(block, new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, ModRarity.WHITE)));
    public static final DeferredBlock<SingleItemStackSwapperBlock> MEAT_GRINDER = registerWithItem("meat_grinder", "绞肉机", () -> new SingleItemStackSwapperBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CAULDRON), 2, itemStack -> {
        if (itemStack.is(NatureBlocks.COBBLED_CRIMSTONE.asItem())) {
            return DecorativeBlocks.FLESH_BLOCK.toStack();
        } else if (itemStack.is(NatureBlocks.COBBLED_EBONSTONE.asItem())) {
            return DecorativeBlocks.LESION_BLOCK.toStack();
        }
        return ItemStack.EMPTY;
    }), block -> new BlockItem(block, new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, ModRarity.WHITE)));
    public static final DeferredBlock<AdamantiteForgeBlock> ADAMANTITE_FORGE = registerWithItem("adamantite_forge", "精金熔炉", AdamantiteForgeBlock::new, block -> new BlockItem(block, new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, ModRarity.ORANGE)));
    public static final DeferredBlock<TitaniumForgeBlock> TITANIUM_FORGE = registerWithItem("titanium_forge", "钛金熔炉", TitaniumForgeBlock::new, block -> new BlockItem(block, new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, ModRarity.ORANGE)));
    public static final Supplier<BlockEntityType<HardmodeForgeBlock.BEntity>> HARDMODE_FORGE_ENTITY = BLOCK_ENTITIES.register("hardmode_forge_entity", () -> BlockEntityType.Builder.of(HardmodeForgeBlock.BEntity::new, ADAMANTITE_FORGE.get(), TITANIUM_FORGE.get()).build(DSL.remainderType()));
    public static final DeferredBlock<LoomBlock> LOOM = registerWithItem("loom", "织布机", LoomBlock::new, block -> new BlockItem(block, new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, ModRarity.WHITE)));
    public static final Supplier<BlockEntityType<LoomBlock.BEntity>> LOOM_ENTITY = BLOCK_ENTITIES.register("loom_entity", () -> BlockEntityType.Builder.of(LoomBlock.BEntity::new, LOOM.get()).build(DSL.remainderType()));
    public static final DeferredBlock<DyeVatBlock> DYE_VAT = registerWithItem("dye_vat", "染缸", DyeVatBlock::new, block -> new BlockItem(block, new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, ModRarity.WHITE)));

    public static final DeferredBlock<LifeCampfireBlock> LIFE_CAMPFIRE = registerWithItem("life_campfire", "生命篝火", () -> new LifeCampfireBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CAMPFIRE)), block -> new BlockItem(block, new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, ModRarity.WHITE)));
    public static final DeferredBlock<PiggyBankBlock> PIGGY_BANK = registerWithItem("piggy_bank", "猪猪存钱罐", () -> new PiggyBankBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.DECORATED_POT)), block -> new BlockItem(block, new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, ModRarity.WHITE)));
    public static final Supplier<BlockEntityType<PiggyBankBlock.BEntity>> PIGGY_BANK_ENTITY = BLOCK_ENTITIES.register("piggy_bank_entity", () -> BlockEntityType.Builder.of(PiggyBankBlock.BEntity::new, PIGGY_BANK.get()).build(DSL.remainderType()));
    public static final DeferredBlock<VoidVaultBlock> VOID_VAULT = registerWithItem("void_vault", "虚空保险库", () -> new VoidVaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion().lightLevel(state -> 5)), VoidVaultBlock.BItem::new);
    public static final Supplier<BlockEntityType<VoidVaultBlock.BEntity>> VOID_VAULT_ENTITY = BLOCK_ENTITIES.register("void_vault_entity", () -> BlockEntityType.Builder.of(VoidVaultBlock.BEntity::new, VOID_VAULT.get()).build(DSL.remainderType()));
    public static final DeferredBlock<SafeBlock> SAFE = registerWithItem("safe", "保险箱", () -> new SafeBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK)), block -> new BlockItem(block, new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, ModRarity.WHITE)));
    public static final Supplier<BlockEntityType<SafeBlock.BEntity>> SAFE_ENTITY = BLOCK_ENTITIES.register("safe_entity", () -> BlockEntityType.Builder.of(SafeBlock.BEntity::new, SAFE.get()).build(DSL.remainderType()));

    public static final DeferredBlock<EchoBlock> ECHO_BLOCK = registerWithItem("echo_block", "回声块", EchoBlock::new, block -> new BlockItem(block, new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, ModRarity.BLUE)));
    public static final DeferredBlock<EverPoweredRailBlock> EVER_POWERED_RAIL = registerWithItem("ever_powered_rail", "永久动力铁轨", () -> new EverPoweredRailBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.ACTIVATOR_RAIL)));
    public static final DeferredBlock<StepOnTrapBlock> SHIMMER_TRAP = registerWithItem("shimmer_trap", "微光陷阱", () -> new StepOnTrapBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.DISPENSER), StepOnTrapBlock.SHIMMER));
    public static final DeferredBlock<StepOnTrapBlock> GRAVITATION_TRAP = registerWithItem("gravitation_trap", "重力陷阱", () -> new StepOnTrapBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.DISPENSER), StepOnTrapBlock.GRAVITATION));
    public static final DeferredBlock<StepOnTrapBlock> PNEUMATIC_TRAP = registerWithItem("pneumatic_trap", "气压陷阱", () -> new StepOnTrapBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.DISPENSER), StepOnTrapBlock.PNEUMATIC));
    public static final DeferredBlock<SpikeBlock> SPIKE = registerWithItem("spike", "尖刺", () -> new SpikeBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BARS), 12));
    public static final DeferredBlock<SpikeBlock> WOODEN_SPIKE = registerWithItem("wooden_spike", "木尖刺", () -> new SpikeBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.JUNGLE_PLANKS), 16));
    public static final DeferredBlock<FragileBlock> FRAGILE_SANDSTONE = registerWithItem("fragile_sandstone", "易碎砂岩", () -> new FragileBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SANDSTONE), Blocks.SANDSTONE::defaultBlockState));
    public static final DeferredBlock<FragileBlock> FRAGILE_BLUE_BRICKS = registerWithItem("fragile_blue_bricks", "易碎蓝色地牢砖", () -> new FragileBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICKS), () -> DecorativeBlocks.BLUE_BRICKS.FULL.get().defaultBlockState()));
    public static final DeferredBlock<FragileBlock> FRAGILE_GREEN_BRICKS = registerWithItem("fragile_green_bricks", "易碎绿色地牢砖", () -> new FragileBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICKS), () -> DecorativeBlocks.GREEN_BRICKS.FULL.get().defaultBlockState()));
    public static final DeferredBlock<FragileBlock> FRAGILE_PINK_BRICKS = registerWithItem("fragile_pink_bricks", "易碎粉色地牢砖", () -> new FragileBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICKS), () -> DecorativeBlocks.PINK_BRICKS.FULL.get().defaultBlockState()));
    public static final DeferredBlock<EnchantedFragileBricksBlock> ENCHANTED_FRAGILE_BLUE_BRICKS = registerWithItem("enchanted_fragile_blue_bricks", "蕴魔易碎蓝色地牢砖", () -> new EnchantedFragileBricksBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICKS), () -> DecorativeBlocks.ENCHANTED_BLUE_BRICKS.get().defaultBlockState()));
    public static final DeferredBlock<EnchantedFragileBricksBlock> ENCHANTED_FRAGILE_GREEN_BRICKS = registerWithItem("enchanted_fragile_green_bricks", "蕴魔易碎绿色地牢砖", () -> new EnchantedFragileBricksBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICKS), () -> DecorativeBlocks.ENCHANTED_GREEN_BRICKS.get().defaultBlockState()));
    public static final DeferredBlock<EnchantedFragileBricksBlock> ENCHANTED_FRAGILE_PINK_BRICKS = registerWithItem("enchanted_fragile_pink_bricks", "蕴魔易碎粉色地牢砖", () -> new EnchantedFragileBricksBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICKS), () -> DecorativeBlocks.ENCHANTED_PINK_BRICKS.get().defaultBlockState()));
    public static final DeferredBlock<SculkTrapBlock> SCULK_TRAP = registerWithItem("sculk_trap", "幽匿陷阱", () -> new SculkTrapBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SCULK_SENSOR)));

    public static final DeferredBlock<SillyBalloonMachineBlock> SILLY_BALLOON_MACHINE = registerWithItem("silly_balloon_machine", "呆萌气球机", () -> new SillyBalloonMachineBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK)));
    public static final Supplier<BlockEntityType<SillyBalloonMachineBlock.BEntity>> SILLY_BALLOON_MACHINE_ENTITY = BLOCK_ENTITIES.register("silly_balloon_machine_entity", () -> BlockEntityType.Builder.of(SillyBalloonMachineBlock.BEntity::new, SILLY_BALLOON_MACHINE.get()).build(DSL.remainderType()));

    public static final DeferredBlock<BehaviourPressurePlateBlock> PLAYER_PRESSURE_PLATE = registerWithEntity("player_pressure_plate", "玩家压力板", () -> new BehaviourPressurePlateBlock(BehaviourPressurePlateBlock.PLAYER, BlockBehaviour.Properties.ofFullCopy(Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE), BlockSetType.IRON));
    public static final DeferredBlock<SignalPressurePlateBlock> STONE_PRESSURE_PLATE = registerWithEntity("stone_pressure_plate", "石头压力板", () -> new SignalPressurePlateBlock(BlockSetType.STONE, BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_PRESSURE_PLATE)));
    public static final DeferredBlock<SignalPressurePlateBlock> DEEPSLATE_PRESSURE_PLATE = registerWithEntity("deepslate_pressure_plate", "深板岩压力板", () -> new SignalPressurePlateBlock(BlockSetType.STONE, BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_PRESSURE_PLATE).mapColor(MapColor.DEEPSLATE)));
    public static final DeferredBlock<FragilePressureBlock> STONE_PRESSURE_BLOCK = registerWithEntity("stone_pressure_block", "石头压力块", () -> new FragilePressureBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE), BlockSetType.STONE, Blocks.STONE::defaultBlockState));
    public static final DeferredBlock<FragilePressureBlock> DEEPSLATE_PRESSURE_BLOCK = registerWithEntity("deepslate_pressure_block", "深板岩压力块", () -> new FragilePressureBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE), BlockSetType.STONE, Blocks.DEEPSLATE::defaultBlockState));
    public static final DeferredBlock<InstantExplosionBlock> INSTANTANEOUS_EXPLOSION_TNT = registerWithEntity("instantaneous_explosion_tnt", "瞬爆TNT", InstantExplosionBlock::new);
    public static final DeferredBlock<SwitchBlock> SWITCH = registerWithEntity("switch", "开关", SwitchBlock::new);
    public static final DeferredBlock<SwitchBlock> LEVER = registerWithEntity("lever", "控制杆", SwitchBlock::new);
    public static final DeferredBlock<SignalAdapterBlock> SIGNAL_ADAPTER = registerWithEntity("signal_adapter", "信号适配器", SignalAdapterBlock::new);
    public static final DeferredBlock<DartTrapBlock> DART_TRAP = registerWithEntity("dart_trap", "毒镖陷阱", () -> new DartTrapBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.DISPENSER)));
    public static final DeferredBlock<DartTrapBlock> STONE_DART_TRAP = registerWithEntity("stone_dart_trap", "石头毒镖陷阱", () -> new DartTrapBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.DISPENSER)));
    public static final DeferredBlock<DartTrapBlock> DEEPSLATE_DART_TRAP = registerWithEntity("deepslate_dart_trap", "深板岩毒镖陷阱", () -> new DartTrapBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.DISPENSER)));
    public static final DeferredBlock<TimersBlock> TIMERS_BLOCK_1_1 = registerWithEntityWithEnglishName("timers_1_1", "1秒计时器", "1 Second Timer", () -> new TimersBlock(20)); // 1s
    public static final DeferredBlock<TimersBlock> TIMERS_BLOCK_3_1 = registerWithEntityWithEnglishName("timers_3_1", "3秒计时器", "3 Second Timer", () -> new TimersBlock(60)); // 3s
    public static final DeferredBlock<TimersBlock> TIMERS_BLOCK_5_1 = registerWithEntityWithEnglishName("timers_5_1", "5秒计时器", "5 Second Timer", () -> new TimersBlock(100)); // 5s
    public static final DeferredBlock<TimersBlock> TIMERS_BLOCK_1_2 = registerWithEntityWithEnglishName("timers_1_2", "1/2秒计时器", "1/2 Second Timer", () -> new TimersBlock(10)); // 1/2s
    public static final DeferredBlock<TimersBlock> TIMERS_BLOCK_1_4 = registerWithEntityWithEnglishName("timers_1_4", "1/4秒计时器", "1/4 Second Timer", () -> new TimersBlock(5)); // 1/4s
    public static final DeferredBlock<GeyserBlock> GEYSER_BLOCK = registerWithEntity("geyser_block", "热喷泉", GeyserBlock::new);
    public static final DeferredBlock<BoulderBlock> NORMAL_BOULDER = registerWithEntity("normal_boulder", "巨石", BoulderBlock::new);
    public static final DeferredBlock<FullCollisionBoulderBlock> OAK_LOG_BOULDER = registerWithEntity("oak_log_boulder", "橡木原木巨石", FullCollisionBoulderBlock::new);
    public static final DeferredBlock<BoulderBlock> FOLLOWER_BOULDER = registerWithEntity("follower_boulder", "跟踪巨石", () -> new BoulderBlock(FollowerBoulderEntity::new));
    public static final DeferredBlock<BoulderBlock> EXPLODE_BOULDER = registerWithEntity("explode_boulder", "爆炸巨石", () -> new BoulderBlock(ExplodeBoulderEntity::new));
    public static final DeferredBlock<BoulderBlock> ROLLING_CACTUS_BOULDER = registerWithEntity("rolling_cactus_boulder", "仙人球", () -> new ContactEffectBoulderBlock(RollingCactusBoulderEntity::new, ContactEffectBoulderBlock.ContactEffect.createHurt((entity) -> entity instanceof Player ? 19.0F : 1.5F, (level) -> level.damageSources().cactus())));
    public static final DeferredBlock<BoulderBlock> BOUNCY_BOULDER = registerWithEntity("bouncy_boulder", "弹力巨石", () -> new BoulderBlock(BouncyBoulderEntity::new));
    public static final DeferredBlock<BoulderBlock> GHOULDER = registerWithEntity("ghoulder", "鬼石", () -> new BoulderBlock(GhoulderEntity::new));
    public static final DeferredBlock<BoulderBlock> LAVA_BOULDER = registerWithEntity("lava_boulder", "熔岩巨石", () -> new BoulderBlock(LavaBoulderEntity::new));
    public static final DeferredBlock<BoulderBlock> POO_BOULDER = registerWithEntity("poo_boulder", "臭臭巨石", () -> new ContactEffectBoulderBlock(PooBoulderEntity::new, ContactEffectBoulderBlock.ContactEffect.createEffect(new MobEffectInstanceData(ModEffects.STINKY, 20 * 3))));
    public static final DeferredBlock<BoulderBlock> SPIDER_BOULDER = registerWithEntity("spider_boulder", "蜘蛛巨石", () -> new BoulderBlock(SpiderBoulderEntity::new));
    public static final DeferredBlock<BoulderBlock> RAINBOW_BOULDER = registerWithEntity("rainbow_boulder", "彩虹巨石", () -> new BoulderBlock(RainbowBoulderEntity::new));
    public static final DeferredBlock<GeoBoulderBlock> LIFECRYSTAL_BOULDER = registerGeoBoulderWithEnglishName("lifecrystal_boulder", "生命水晶巨石", "Life Crystal Boulder", () -> new GeoBoulderBlock(LifecrystalBoulderEntity::new), GeoBoulderBlock.BItem::new);
    public static final Supplier<BlockEntityType<GeoBoulderBlock.BEntity>> LIFECRYSTAL_BOULDER_ENTITY = BLOCK_ENTITIES.register("lifecrystal_boulder_entity", () -> BlockEntityType.Builder.of(GeoBoulderBlock.BEntity::new, LIFECRYSTAL_BOULDER.get()).build(DSL.remainderType()));
    public static final DeferredBlock<DetonatorBlock> DETONATOR = registerWithEntity("detonator", "引爆器", () -> new DetonatorBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_TRAPDOOR)));
    public static final DeferredBlock<MechanicalFragileBlock> MECHANICAL_FRAGILE_SANDSTONE = registerWithEntity("mechanical_fragile_sandstone", "机械易碎砂岩", () -> new MechanicalFragileBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SANDSTONE), Blocks.SANDSTONE::defaultBlockState));
    public static final DeferredBlock<MechanicalFragileBlock> MECHANICAL_FRAGILE_OBSIDIAN_BRICKS = registerWithEntity("mechanical_fragile_obsidian_bricks", "机械易碎黑曜石砖", () -> new MechanicalFragileBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BRICKS), DecorativeBlocks.OBSIDIAN_BRICKS.FULL.get()::defaultBlockState));
    public static final DeferredBlock<LandMineBlock> LAND_MINE = registerWithEntity("land_mine", "地雷", () -> new LandMineBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.TNT)));
    public static final DeferredBlock<SuperDartTrapBlock> SUPER_DART_TRAP = registerWithEntity("super_dart_trap", "超级飞镖机关", () -> new SuperDartTrapBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).requiresCorrectToolForDrops().strength(100.0F, ModBlocks.getObsidianBasedExplosionResistance(1000.0F))));
    public static final DeferredBlock<FlameTrapBlock> FLAME_TRAP = registerWithEntity("flame_trap", "烈焰机关", () -> new FlameTrapBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).requiresCorrectToolForDrops().strength(100.0F, ModBlocks.getObsidianBasedExplosionResistance(1000.0F))));
    public static final DeferredBlock<SpikyBallTrapBlock> SPIKY_BALL_TRAP = registerWithEntity("spiky_ball_trap", "尖球机关", () -> new SpikyBallTrapBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).requiresCorrectToolForDrops().strength(100.0F, ModBlocks.getObsidianBasedExplosionResistance(1000.0F))));
    public static final DeferredBlock<SpearTrapBlock> SPEAR_TRAP = registerWithEntity("spear_trap", "长矛机关", () -> new SpearTrapBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).requiresCorrectToolForDrops().strength(100.0F, ModBlocks.getObsidianBasedExplosionResistance(1000.0F))));

    // 有效果的蜡烛
    public static final DeferredBlock<EffectiveCandleBlock> WATER_CANDLE = registerCandle("water_candle", "水蜡烛", new MobEffectInstanceData(ModEffects.WATER_CANDLE, 100));
    public static final DeferredBlock<EffectiveCandleBlock> PEACE_CANDLE = registerCandle("peace_candle", "和平蜡烛", new MobEffectInstanceData(ModEffects.PEACE_CANDLE, 100));
    public static final DeferredBlock<EffectiveCandleBlock> SHADOW_CANDLE = registerCandle("shadow_candle", "暗影蜡烛", new MobEffectInstanceData(ModEffects.SHADOW_CANDLE, 100));

    public static final DeferredBlock<AnnouncementBoxBlock> ANNOUNCEMENT_BOX = registerBlock("announcement_box", "广播盒", () -> new AnnouncementBoxBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(5.0F).noCollission().noOcclusion().sound(SoundType.METAL).isValidSpawn(Blocks::never)));
    public static final DeferredBlock<AnnouncementBoxBlock.Wall> WALL_ANNOUNCEMENT_BOX = BLOCKS.register("wall_announcement_box", () -> new AnnouncementBoxBlock.Wall(BlockBehaviour.Properties.ofFullCopy(ANNOUNCEMENT_BOX.get())));
    public static final DeferredItem<SignItem> ANNOUNCEMENT_BOX_ITEM = ModItems.BLOCK_ITEMS.register("announcement_box", () -> new SignItem(new Item.Properties(), ANNOUNCEMENT_BOX.get(), WALL_ANNOUNCEMENT_BOX.get()));
    public static final Supplier<BlockEntityType<AnnouncementBoxBlock.BEntity>> ANNOUNCEMENT_BOX_ENTITY = BLOCK_ENTITIES.register("announcement_box_entity", () -> BlockEntityType.Builder.of(AnnouncementBoxBlock.BEntity::new, ANNOUNCEMENT_BOX.get(), WALL_ANNOUNCEMENT_BOX.get()).build(DSL.remainderType()));
    public static final Supplier<BlockEntityType<AbstractMechanicalBlock.BEntity>> MECHANICAL_BLOCK_ENTITY = BLOCK_ENTITIES.register("mechanical_block_entity", () -> {
        Block[] validBlocks = MECHANICAL_BLOCKS.stream().map(DeferredBlock::get).toArray(Block[]::new);
        MECHANICAL_BLOCKS = null;
        return BlockEntityType.Builder.of(AbstractMechanicalBlock.BEntity::new, validBlocks).build(DSL.remainderType());
    });

    public static final DeferredBlock<TreeHolesBlock> TREE_HOLES_BLOCK = registerWithItem("tree_holes", "树洞", () -> new TreeHolesBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BARREL)));
    public static final Supplier<BlockEntityType<TreeHolesBlock.BEntity>> TREE_HOLES_ENTITY = BLOCK_ENTITIES.register("tree_holes", () -> BlockEntityType.Builder.of(TreeHolesBlock.BEntity::new, TREE_HOLES_BLOCK.get()).build(DSL.remainderType()));
    public static final DeferredBlock<MagicMailBox> MAGIC_MAIL_BOX = registerWithItem("magic_mail_box", "魔法邮箱", MagicMailBox::new);

    public static final DeferredBlock<LockBlock> LOCK_BLOCK = registerWithItem("lock_block", "门锁方块", () -> new LockBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BEDROCK)));
    public static final Supplier<BlockEntityType<LockBlock.BEntity>> LOCK_BLOCK_ENTITY = BLOCK_ENTITIES.register("lock_block_entity", () -> BlockEntityType.Builder.of(LockBlock.BEntity::new, LOCK_BLOCK.get()).build(DSL.remainderType()));

    // 心灯，星星瓶
    public static final DeferredBlock<HeartLanternBlock> HEART_LANTERN = registerWithItem("heart_lantern", "红心灯笼", () -> new HeartLanternBlock(BlockBehaviour.Properties.ofFullCopy(LANTERN).lightLevel(state -> 7).mapColor(MapColor.COLOR_RED)), block -> new BlockItem(block, new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, ModRarity.WHITE)));
    public static final Supplier<BlockEntityType<HeartLanternBlock.BEntity>> HEART_LANTERN_ENTITY = ModBlocks.BLOCK_ENTITIES.register("heart_lantern_entity", () -> BlockEntityType.Builder.of(HeartLanternBlock.BEntity::new, HEART_LANTERN.get()).build(DSL.remainderType()));

    public static final DeferredBlock<StarInABottleBlock> STAR_IN_A_BOTTLE = registerWithItemWithEnglishName("star_in_a_bottle", "星星瓶", "Star in a Bottle", () -> new StarInABottleBlock(BlockBehaviour.Properties.ofFullCopy(LANTERN).lightLevel(state -> 7).mapColor(MapColor.COLOR_YELLOW)), block -> new BlockItem(block, new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, ModRarity.WHITE)));
    public static final Supplier<BlockEntityType<StarInABottleBlock.BEntity>> STAR_IN_A_BOTTLE_ENTITY = ModBlocks.BLOCK_ENTITIES.register("star_in_a_bottle_entity", () -> BlockEntityType.Builder.of(StarInABottleBlock.BEntity::new, STAR_IN_A_BOTTLE.get()).build(DSL.remainderType()));

    public static final DeferredBlock<BaseSoulInABottleBlock> SOUL_OF_FLIGHT_IN_A_BOTTLE = registerWithItemWithEnglishName("soul_of_flight_in_a_bottle", "飞翔之魂瓶", "Soul of Flight in a Bottle", () -> new BaseSoulInABottleBlock(BlockBehaviour.Properties.ofFullCopy(LANTERN).lightLevel(state -> 7).mapColor(MapColor.COLOR_CYAN)));
    public static final DeferredBlock<BaseSoulInABottleBlock> SOUL_OF_LIGHT_IN_A_BOTTLE = registerWithItemWithEnglishName("soul_of_light_in_a_bottle", "光明之魂瓶", "Soul of Light in a Bottle", () -> new BaseSoulInABottleBlock(BlockBehaviour.Properties.ofFullCopy(LANTERN).lightLevel(state -> 7).mapColor(MapColor.COLOR_PINK)));
    public static final DeferredBlock<BaseSoulInABottleBlock> SOUL_OF_FRIGHT_IN_A_BOTTLE = registerWithItemWithEnglishName("soul_of_fright_in_a_bottle", "恐惧之魂瓶", "Soul of Fright in a Bottle", () -> new BaseSoulInABottleBlock(BlockBehaviour.Properties.ofFullCopy(LANTERN).lightLevel(state -> 7).mapColor(MapColor.COLOR_RED)));
    public static final DeferredBlock<BaseSoulInABottleBlock> SOUL_OF_NIGHT_IN_A_BOTTLE = registerWithItemWithEnglishName("soul_of_night_in_a_bottle", "暗影之魂瓶", "Soul of Night in a Bottle", () -> new BaseSoulInABottleBlock(BlockBehaviour.Properties.ofFullCopy(LANTERN).lightLevel(state -> 7).mapColor(MapColor.COLOR_PURPLE)));
    public static final DeferredBlock<BaseSoulInABottleBlock> SOUL_OF_MIGHT_IN_A_BOTTLE = registerWithItemWithEnglishName("soul_of_might_in_a_bottle", "力量之魂瓶", "Soul of Might in a Bottle", () -> new BaseSoulInABottleBlock(BlockBehaviour.Properties.ofFullCopy(LANTERN).lightLevel(state -> 7).mapColor(MapColor.COLOR_BLUE)));
    public static final DeferredBlock<BaseSoulInABottleBlock> SOUL_OF_SIGHT_IN_A_BOTTLE = registerWithItemWithEnglishName("soul_of_sight_in_a_bottle", "视域之魂瓶", "Soul of Sight in a Bottle", () -> new BaseSoulInABottleBlock(BlockBehaviour.Properties.ofFullCopy(LANTERN).lightLevel(state -> 7).mapColor(MapColor.COLOR_LIGHT_GREEN)));
    public static final DeferredBlock<BaseSoulInABottleBlock> SOUL_OF_BRIGHT_IN_A_BOTTLE = registerWithItem("soul_of_bright_in_a_bottle", "启迪之魂瓶", () -> new BaseSoulInABottleBlock(BlockBehaviour.Properties.ofFullCopy(LANTERN).lightLevel(state -> 7).mapColor(MapColor.COLOR_YELLOW)));
    public static final DeferredBlock<BaseSoulInABottleBlock> SOUL_OF_VOIGHT_IN_A_BOTTLE = registerWithItem("soul_of_voight_in_a_bottle", "虚空之魂瓶", () -> new BaseSoulInABottleBlock(BlockBehaviour.Properties.ofFullCopy(LANTERN).lightLevel(state -> 7).mapColor(MapColor.COLOR_PURPLE)));
    /// 魂瓶：灵魂条状态下用玻璃瓶消耗 20 灵魂装填得到，配方里的通用灵魂材料。
    public static final DeferredBlock<BaseSoulInABottleBlock> SOUL_BOTTLE = registerWithItem("soul_bottle", "魂瓶", () -> new BaseSoulInABottleBlock(BlockBehaviour.Properties.ofFullCopy(LANTERN).lightLevel(state -> 7).mapColor(MapColor.COLOR_LIGHT_BLUE)));
    public static final Supplier<BlockEntityType<BaseSoulInABottleBlock.BEntity>> SOUL_BOTTLE_ENTITY = BLOCK_ENTITIES.register("soul_bottle_entity", () ->
            BlockEntityType.Builder.of(BaseSoulInABottleBlock.BEntity::new,
                    SOUL_BOTTLE.get(),
                    SOUL_OF_FLIGHT_IN_A_BOTTLE.get(),
                    SOUL_OF_LIGHT_IN_A_BOTTLE.get(),
                    SOUL_OF_FRIGHT_IN_A_BOTTLE.get(),
                    SOUL_OF_NIGHT_IN_A_BOTTLE.get(),
                    SOUL_OF_MIGHT_IN_A_BOTTLE.get(),
                    SOUL_OF_SIGHT_IN_A_BOTTLE.get(),
                    SOUL_OF_VOIGHT_IN_A_BOTTLE.get(),
                    SOUL_OF_BRIGHT_IN_A_BOTTLE.get()
            ).build(DSL.remainderType())
    );

    public static final DeferredBlock<TemplePortalFrameBlock> TEMPLE_PORTAL_FRAME = registerWithItemWithEnglishName("temple_portal_frame", "丛林蜥蜴传送门框架", "Lihzahrd Portal Frame", () -> new TemplePortalFrameBlock(BlockBehaviour.Properties.ofFullCopy(DecorativeBlocks.LIHZAHRD_BRICKS.FULL.get()).explosionResistance(3600000).pushReaction(PushReaction.BLOCK)));
    public static final DeferredBlock<TemplePortalBlock> TEMPLE_PORTAL = registerWithItemWithEnglishName("temple_portal", "丛林蜥蜴传送门", "Lihzahrd Portal", () -> new TemplePortalBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.END_PORTAL).lightLevel(state -> 0).noOcclusion()));
    public static final DeferredBlock<SturdyTempleBricksBlock> STURDY_TEMPLE_BRICKS = registerWithItemWithEnglishName("sturdy_temple_bricks", "丛林蜥蜴坚固砖", "Sturdy Lihzahrd Bricks", () -> new SturdyTempleBricksBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BEDROCK)));

    private static <B extends Block> DeferredBlock<B> registerWithItem(String id, Supplier<B> supplier) {
        DeferredBlock<B> block = BLOCKS.register(id, supplier);
        ModItems.BLOCK_ITEMS.registerSimpleBlockItem(block);
        return block;
    }

    private static <B extends Block> DeferredBlock<B> registerWithItem(String id, Supplier<B> supplier, Function<B, BlockItem> function) {
        DeferredBlock<B> block = BLOCKS.register(id, supplier);
        ModItems.BLOCK_ITEMS.register(id, () -> function.apply(block.get()));
        return block;
    }

    private static <B extends Block & EntityBlock & INetworkBlock> DeferredBlock<B> registerWithEntity(String id, Supplier<B> supplier) {
        DeferredBlock<B> holder = registerWithItem(id, supplier, block -> new BlockItem(block, new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, ModRarity.WHITE)));
        MECHANICAL_BLOCKS.add(holder);
        return holder;
    }

    private static <B extends Block & EntityBlock & INetworkBlock> DeferredBlock<B> registerWithEntity(String id, Supplier<B> supplier, Function<B, BlockItem> function) {
        DeferredBlock<B> holder = registerWithItem(id, supplier, function);
        MECHANICAL_BLOCKS.add(holder);
        return holder;
    }

    private static <B extends Block & EntityBlock> DeferredBlock<B> registerGeoBoulder(String id, Supplier<B> supplier) {
        DeferredBlock<B> holder = registerWithItem(id, supplier);
        return holder;
    }

    private static <B extends Block & EntityBlock> DeferredBlock<B> registerGeoBoulder(String id, Supplier<B> supplier, Function<B, BlockItem> function) {
        DeferredBlock<B> holder = registerWithItem(id, supplier, function);
        return holder;
    }

    private static DeferredBlock<EffectiveCandleBlock> registerCandle(String id, MobEffectInstanceData... effectData) {
        return registerWithEntity(id,
                () -> new EffectiveCandleBlock(BlockBehaviour.Properties.of()
                        .mapColor(DyeColor.WHITE)
                        .noOcclusion()
                        .strength(0.1F)
                        .sound(SoundType.CANDLE)
                        .lightLevel(state -> state.getValue(EffectiveCandleBlock.LIT) ? 15 : 0)
                        .pushReaction(PushReaction.DESTROY), (float) 50, effectData),
                block -> new EffectiveCandleBlock.BItem(block, ModRarity.BLUE, effectData)
        );
    }

    private static <B extends Block> DeferredBlock<B> registerWithItem(String registryId, String chineseName, Supplier<B> supplier) {
        DeferredBlock<B> entry = registerWithItem(registryId, supplier);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), chineseName));
        return entry;
    }

    private static <B extends Block> DeferredBlock<B> registerWithItem(String registryId, String chineseName, Supplier<B> supplier, Function<B, BlockItem> function) {
        DeferredBlock<B> entry = registerWithItem(registryId, supplier, function);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), chineseName));
        return entry;
    }

    private static <B extends Block & EntityBlock & INetworkBlock> DeferredBlock<B> registerWithEntity(String registryId, String chineseName, Supplier<B> supplier) {
        DeferredBlock<B> entry = registerWithEntity(registryId, supplier);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), chineseName));
        return entry;
    }

    private static <B extends Block & EntityBlock & INetworkBlock> DeferredBlock<B> registerWithEntity(String registryId, String chineseName, Supplier<B> supplier, Function<B, BlockItem> function) {
        DeferredBlock<B> entry = registerWithEntity(registryId, supplier, function);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), chineseName));
        return entry;
    }

    private static <B extends Block & EntityBlock> DeferredBlock<B> registerGeoBoulder(String registryId, String chineseName, Supplier<B> supplier) {
        DeferredBlock<B> entry = registerGeoBoulder(registryId, supplier);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), chineseName));
        return entry;
    }

    private static <B extends Block & EntityBlock> DeferredBlock<B> registerGeoBoulder(String registryId, String chineseName, Supplier<B> supplier, Function<B, BlockItem> function) {
        DeferredBlock<B> entry = registerGeoBoulder(registryId, supplier, function);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), chineseName));
        return entry;
    }

    private static DeferredBlock<EffectiveCandleBlock> registerCandle(String registryId, String chineseName, MobEffectInstanceData... effectData) {
        DeferredBlock<EffectiveCandleBlock> entry = registerWithEntity(registryId,
                () -> new EffectiveCandleBlock(BlockBehaviour.Properties.of()
                        .mapColor(DyeColor.WHITE)
                        .noOcclusion()
                        .strength(0.1F)
                        .sound(SoundType.CANDLE)
                        .lightLevel(state -> state.getValue(EffectiveCandleBlock.LIT) ? 15 : 0)
                        .pushReaction(PushReaction.DESTROY), (float) 50, effectData),
                block -> new EffectiveCandleBlock.BItem(block, ModRarity.BLUE, effectData)
        );
        Confluence.addLanguageProvider(language -> language.add(entry.get(), chineseName));
        return entry;
    }

    private static <T extends Block> DeferredBlock<T> registerBlock(String registryId, String chineseName, Supplier<T> factory) {
        DeferredBlock<T> entry = BLOCKS.register(registryId, factory);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), chineseName));
        return entry;
    }

    private static <B extends Block> DeferredBlock<B> registerWithItemWithEnglishName(String registryId, String chineseName, String englishName, Supplier<B> supplier) {
        DeferredBlock<B> entry = registerWithItem(registryId, supplier);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), englishName, chineseName));
        return entry;
    }

    private static <B extends Block> DeferredBlock<B> registerWithItemWithEnglishName(String registryId, String chineseName, String englishName, Supplier<B> supplier, Function<B, BlockItem> function) {
        DeferredBlock<B> entry = registerWithItem(registryId, supplier, function);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), englishName, chineseName));
        return entry;
    }

    private static <B extends Block & EntityBlock & INetworkBlock> DeferredBlock<B> registerWithEntityWithEnglishName(String registryId, String chineseName, String englishName, Supplier<B> supplier) {
        DeferredBlock<B> entry = registerWithEntity(registryId, supplier);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), englishName, chineseName));
        return entry;
    }

    private static <B extends Block & EntityBlock & INetworkBlock> DeferredBlock<B> registerWithEntityWithEnglishName(String registryId, String chineseName, String englishName, Supplier<B> supplier, Function<B, BlockItem> function) {
        DeferredBlock<B> entry = registerWithEntity(registryId, supplier, function);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), englishName, chineseName));
        return entry;
    }

    private static <B extends Block & EntityBlock> DeferredBlock<B> registerGeoBoulderWithEnglishName(String registryId, String chineseName, String englishName, Supplier<B> supplier) {
        DeferredBlock<B> entry = registerGeoBoulder(registryId, supplier);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), englishName, chineseName));
        return entry;
    }

    private static <B extends Block & EntityBlock> DeferredBlock<B> registerGeoBoulderWithEnglishName(String registryId, String chineseName, String englishName, Supplier<B> supplier, Function<B, BlockItem> function) {
        DeferredBlock<B> entry = registerGeoBoulder(registryId, supplier, function);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), englishName, chineseName));
        return entry;
    }
}
