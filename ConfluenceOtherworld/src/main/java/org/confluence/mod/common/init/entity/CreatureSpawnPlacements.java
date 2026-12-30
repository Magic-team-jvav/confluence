package org.confluence.mod.common.init.entity;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.Reference2ObjectLinkedOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraftforge.common.world.BiomeModifier;
import net.minecraftforge.common.world.ForgeBiomeModifiers;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.holdersets.OrHolderSet;
import org.confluence.lib.common.worldgen.biome.MiniBiomeType;
import org.confluence.lib.util.LibDateUtils;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.block.natural.spreadable.ISpreadable;
import org.confluence.mod.common.data.MoonPhase;
import org.confluence.mod.common.entity.monster.LibrarianSkeleton;
import org.confluence.mod.common.entity.monster.WaterBoltMimic;
import org.confluence.mod.common.entity.spawn.SpawnConditions;
import org.confluence.mod.common.init.ModBiomes;
import org.confluence.mod.common.init.ModDynamicBiomes;
import org.confluence.mod.common.init.ModStructures;
import org.confluence.mod.common.init.ModTags;
import org.confluence.mod.common.init.block.NatureBlocks;
import org.confluence.mod.common.init.item.ArmorItems;
import org.confluence.mod.common.worldgen.secret_seed.Skyblock;
import org.confluence.mod.util.OverworldUtils;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.event.entity.PortRegisterSpawnPlacementsEvent;
import org.mesdag.portlib.event.level.PortLevelEvent;
import org.mesdag.portlib.wrapper.common.PortTags;
import org.mesdag.portlib.wrapper.world.entity.PortSpawnPlacementType;
import org.mesdag.portlib.wrapper.world.entity.PortSpawnPlacementTypes;

import java.util.*;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

/// 放置注册与数据生成共享这一份声明，仅在实体注册完成后构造。
public final class CreatureSpawnPlacements {
    public static final CreatureSpawnPlacements INSTANCE = new CreatureSpawnPlacements();

    private final Map<EntityType<?>, Entry> entries = new IdentityHashMap<>();
    private final Map<String, Modifier> modifiers = new LinkedHashMap<>();
    private final Map<ResourceKey<Biome>, Map<MobCategory, List<SpawnerData>>> biomes = new Reference2ObjectLinkedOpenHashMap<>();
    private final Map<MobCategory, Map<MiniBiomeType, List<SpawnerData>>> environments = new EnumMap<>(MobCategory.class);
    private final Map<ResourceKey<Structure>, List<SpawnerData>> structures = new HashMap<>();
    private final Map<String, List<SpawnerData>> pools = new HashMap<>();

    private CreatureSpawnPlacements() {
        add(CritterEntities.GOLDFISH, unrestricted(context ->
                context.isSurface()
                        && (context.waterDepth(2) || (context.isRaining() && context.canSeeSky() && context.checkMobSpawnRules()))
        ).modifier("common_overworld", PortTags.Biomes.IS_OVERWORLD, 15, 2, 3)
                .modifier("rain_goldfish", PortTags.Biomes.IS_OVERWORLD, 600, 2, 2));
        add(CritterEntities.PENGUIN, onGround(context ->
                context.isSurface()
                        && context.canSeeSky()
                        && context.checkMobSpawnRules()
        ).modifier("common_icy", List.of(PortTags.Biomes.IS_SNOWY, PortTags.Biomes.IS_ICY), 10, 1, 3));
        add(CritterEntities.GLOWING_MOOSHROOM, onGround(SpawnConditions::checkMobSpawnRules)
                .modifier("mushroom_animals", ModBiomes.GLOWING_MUSHROOM, 5, 2, 3));
        add(CritterEntities.GLOWING_CLUCKSHROOM, onGround(SpawnConditions::checkMobSpawnRules)
                .modifier("mushroom_animals", ModBiomes.GLOWING_MUSHROOM, 5, 2, 4));
        add(CritterEntities.CLUCKSHROOM, onGround(context ->
                context.isSurface()
                        && context.canSeeSky()
                        && context.checkMobSpawnRules()
        ).modifier("cluckshroom", Biomes.MUSHROOM_FIELDS, 8, 2, 4));
        add(CritterEntities.CLOUD_SHEEP, unrestricted(context ->
                context.structure(ModStructures.Keys.SKY_VILLAGE)
                        && context.hasTwoAirBlocks()
                        && context.hasSturdyGround()
        ));
        add(CritterEntities.FIREFLY, onGroundAfterGeneration(context ->
                context.ground(Blocks.GRASS_BLOCK)
                        && !context.isBelowSurface()
                        && context.canSeeSky()
                        && !context.environment(ModDynamicBiomes.GRAVEYARD)
                        && context.checkMobSpawnRules()
        ).when(context ->
                context.isNight()
                        && context.isDry()
                        && !context.isWindy()
        ).modifier("night_glow_bugs", PortTags.Biomes.IS_OVERWORLD, 5, 1, 5));
        add(CritterEntities.LIGHTNING_BUG, onGroundAfterGeneration(context ->
                context.ground(NatureBlocks.HALLOW_GRASS_BLOCK.get())
                        && !context.isBelowSurface()
                        && context.canSeeSky()
                        && !context.environment(ModDynamicBiomes.GRAVEYARD)
                        && context.checkMobSpawnRules()
        ).when(context ->
                context.isNight()
                        && context.isDry()
                        && !context.isWindy()
        ).modifier("night_glow_bugs", PortTags.Biomes.IS_OVERWORLD, 5, 1, 5));
        add(CritterEntities.TRUFFLE_WORM, onGround(context ->
                context.biome(ModBiomes.GLOWING_MUSHROOM)
                        && context.isBelowSurface()
                        && !context.canSeeSky()
                        && context.checkMobSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .modifier("truffle_worm", ModBiomes.GLOWING_MUSHROOM, 2, 1, 1));
        add(CritterEntities.EXPLOSIVE_BUNNY, onGround(SpawnConditions::checkAnimalSpawnRules));
        add(CritterEntities.HOSTILE_BUNNY, onGround(SpawnConditions::checkAnimalSpawnRules));
        // TODO 丛林鸟类有猩红金刚鹦鹉、蓝金刚鹦鹉、巨嘴鸟、黄玄凤鹦鹉、灰玄凤鹦鹉。
        // 金鸟、金兔、金松鼠、金老鼠、金蝴蝶、金蜻蜓、金瓢虫、金蛙、金鱼和金蠕虫走原种幸运替换。
        add(CritterEntities.BIRD, onGround(SpawnConditions::checkAnimalSpawnRules)
                .modifier("only_forest", PortTags.Biomes.IS_FOREST, 10, 1, 2)
                .modifier("common_forest", ModTags.Biomes.IS_FOREST, 10, 1, 2));
        add(CritterEntities.BLUE_JAY, onGround(SpawnConditions::checkAnimalSpawnRules)
                .modifier("only_forest", PortTags.Biomes.IS_FOREST, 10, 1, 2)
                .modifier("common_forest", ModTags.Biomes.IS_FOREST, 10, 1, 2));
        add(CritterEntities.CARDINAL, onGround(SpawnConditions::checkAnimalSpawnRules)
                .modifier("only_forest", PortTags.Biomes.IS_FOREST, 10, 1, 2)
                .modifier("common_forest", ModTags.Biomes.IS_FOREST, 10, 1, 2));
        add(CritterEntities.DUCK, onGround(SpawnConditions::checkAnimalSpawnRules)
                .modifier("only_forest", PortTags.Biomes.IS_FOREST, 10, 1, 2)
                .modifier("common_forest", ModTags.Biomes.IS_FOREST, 10, 1, 2));
        add(CritterEntities.GLOWING_SNAIL, onGround(SpawnConditions::checkAnimalSpawnRules)
                .biome(ModBiomes.GLOWING_MUSHROOM, MobCategory.CREATURE, 10, 1, 2));
        add(CritterEntities.GRUBBY, onGround(SpawnConditions::checkAnimalSpawnRules));
        add(CritterEntities.MAGGOT, onGround(SpawnConditions::checkAnimalSpawnRules));
        add(CritterEntities.SLUGGY, onGround(SpawnConditions::checkAnimalSpawnRules));
        add(CritterEntities.SNAIL, onGround(SpawnConditions::checkAnimalSpawnRules)
                .modifier("common_forest", ModTags.Biomes.IS_FOREST, 10, 1, 1));
        add(CritterEntities.SCORPION, onGround(SpawnConditions::checkAnimalSpawnRules)
                .modifier("common_desert", List.of(PortTags.Biomes.IS_DESERT, PortTags.Biomes.IS_BADLANDS), 15, 1, 1));
        add(CritterEntities.GRASSHOPPER, onGround(SpawnConditions::checkAnimalSpawnRules));
        add(CritterEntities.CRAB, onGround(SpawnConditions::checkMobSpawnRules)
                .modifier("common_beach", PortTags.Biomes.IS_BEACH, 7, 1, 1));
        add(CritterEntities.BUNNY, onGround(context ->
                ((context.isCavern() && context.checkMobSpawnRules()) || (!context.isCavern() && context.checkAnimalSpawnRules()))
        ).modifier("common_overworld", PortTags.Biomes.IS_OVERWORLD, 2, 1, 1)
                .modifier("only_forest", PortTags.Biomes.IS_FOREST, 10, 1, 2)
                .modifier("common_forest", ModTags.Biomes.IS_FOREST, 10, 1, 2));
        add(CritterEntities.SQUIRREL, onGround(context ->
                ((context.isCavern() && context.checkMobSpawnRules()) || (!context.isCavern() && context.checkAnimalSpawnRules()))
        ).modifier("common_overworld", PortTags.Biomes.IS_OVERWORLD, 2, 1, 1)
                .modifier("only_forest", PortTags.Biomes.IS_FOREST, 20, 1, 2)
                .modifier("common_forest", ModTags.Biomes.IS_FOREST, 10, 1, 2));
        add(CritterEntities.DRAGONFLY, onGroundAfterGeneration(context ->
                context.isSurface()
                        && context.checkAnimalSpawnRules()
        ).when(SpawnConditions::isDay)
                .modifier("common_desert", List.of(PortTags.Biomes.IS_DESERT, PortTags.Biomes.IS_BADLANDS), 5, 1, 2)
                .modifier("only_forest", PortTags.Biomes.IS_FOREST, 5, 1, 2));
        add(CritterEntities.BUTTERFLY, onGroundAfterGeneration(context ->
                context.isSurface()
                        && context.checkAnimalSpawnRules()
                        && !context.environment(ModDynamicBiomes.GRAVEYARD)
        ).when(context ->
                !context.dayCycle(3, 0)
                        && context.isDry()
                        && context.isDay()
                        && !context.isWindy()
        ).modifier("flower_forest", PortTags.Biomes.IS_FLOWER_FOREST, 30, 1, 3));
        add(CritterEntities.STINKBUG, onGroundAfterGeneration(context ->
                context.isSurface()
                        && context.checkAnimalSpawnRules()
                        && !context.environment(ModDynamicBiomes.GRAVEYARD)
        ).when(context ->
                context.dayCycle(3, 0)
                        && context.isDry()
                        && context.isDay()
                        && !context.isWindy()
        ).modifier("only_forest", PortTags.Biomes.IS_FOREST, 5, 1, 3));
        add(CritterEntities.FAIRY, unrestricted(context ->
                context.isCavern()
                        && !context.canSeeSky()
                        && context.checkMobSpawnRules()
        ).modifier("common_overworld", PortTags.Biomes.IS_OVERWORLD, 3, 1, 1));
        add(CritterEntities.FEALING, unrestricted(SpawnConditions::checkMobSpawnRules)
                .structure(ModStructures.Keys.SHIMMER_LAKE, ModDynamicBiomes.SHIMMER, 30, 1, 2));
        add(CritterEntities.HELL_BUTTERFLY, onGroundAfterGeneration(SpawnConditions::checkMobSpawnRules).when(SpawnConditions::isDay)
                .modifier("common_nether_wastes", PortTags.Biomes.IS_NETHER, 4, 1, 2));
        add(CritterEntities.MAGMA_SNAIL, onGroundAfterGeneration(SpawnConditions::checkMobSpawnRules).when(SpawnConditions::isDay)
                .modifier("common_nether_wastes", PortTags.Biomes.IS_NETHER, 4, 1, 2));
        add(CritterEntities.LADYBUG, onGroundAfterGeneration(context ->
                context.isSurface()
                        && context.checkAnimalSpawnRules()
        ).when(context ->
                context.isWindy()
                        && context.isDay()
        ).modifier("only_forest", PortTags.Biomes.IS_FOREST, 4, 1, 2));
        add(CritterEntities.PRISMATIC_LACEWING, onGroundAfterGeneration(context ->
                !context.isBelowSurface()
                        && context.localLimit(1, 96, 48)
                        && context.checkAnimalSpawnRules()
        ).when(context ->
                context.after(BossEntities.PLANTERA.get())
                        && context.time(LibDateUtils._19$30, LibDateUtils._00$00)
        ).modifier("hallow_critters", ModTags.Biomes.THE_HALLOW, 2, 1, 1));
        add(CritterEntities.WORM, onGroundAfterGeneration(context ->
                ((context.isSurface() && context.isRainingHere()) || context.isUnderground())
        ).modifier("common_forest", ModTags.Biomes.IS_FOREST, 15, 1, 1));
        add(MonsterEntities.VULTURE, onGround(context ->
                context.isSurface()
                        && context.checkMobSpawnRules()
        ).when(SpawnConditions::isDay)
                .modifier("common_desert", List.of(PortTags.Biomes.IS_DESERT, PortTags.Biomes.IS_BADLANDS), 25, 1, 1));
        add(MonsterEntities.UMBRELLA_SLIME, onGround(context ->
                context.canSeeSky()
                        && context.isSurface()
                        && context.checkMobSpawnRules()
        ).when(context ->
                context.isRainingHere()
                        && context.isDay()
        ).modifier("common_forest", ModTags.Biomes.IS_FOREST, 20, 1, 1));
        add(MonsterEntities.RAINBOW_SLIME, onGround(context ->
                (context.below().getBlock() instanceof ISpreadable block && block.getSpreadType() == ISpreadable.Type.HALLOW)
                        && context.isSurface()
                        && context.checkMobSpawnRules()
        ).when(context ->
                context.isHardmode()
                        && context.isRainingHere()
        ).modifier("hallow_monsters", ModTags.Biomes.THE_HALLOW, 2, 1, 1));
        add(MonsterEntities.CLOWN, onGround(context ->
                context.isSurface()
                        && context.checkMonsterSpawnRules()
        ).when(context ->
                context.isHardmode()
                        && context.isBloodMoon()
                        && context.isNight()
        ).modifier("common_forest", ModTags.Biomes.IS_FOREST, 8, 1, 1));
        add(MonsterEntities.SKELETON_ARCHER, onGround(context ->
                context.isCavern()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .modifier("common_forest", ModTags.Biomes.IS_FOREST, 25, 1, 1));
        add(MonsterEntities.FLOATY_GROSS, onGround(context ->
                context.isBelowSurface()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .biome(ModBiomes.THE_CRIMSON, MobCategory.MONSTER, 18, 1, 1)
                .biome(ModBiomes.THE_CRIMSON_DESERT, MobCategory.MONSTER, 18, 1, 1)
                .biome(ModBiomes.THE_CRIMSON_TUNDRA, MobCategory.MONSTER, 18, 1, 1));
        add(MonsterEntities.ICHOR_STICKER, onGround(context ->
                context.isBelowSurface()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .biome(ModBiomes.THE_CRIMSON, MobCategory.MONSTER, 18, 1, 1)
                .biome(ModBiomes.THE_CRIMSON_DESERT, MobCategory.MONSTER, 18, 1, 1)
                .biome(ModBiomes.THE_CRIMSON_TUNDRA, MobCategory.MONSTER, 18, 1, 1));
        add(MonsterEntities.MOTH, onGround(context ->
                context.ground(NatureBlocks.JUNGLE_GRASS_BLOCK.get())
                        && context.isBelowSurface()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .modifier("common_jungle", List.of(PortTags.Biomes.IS_JUNGLE, PortTags.Biomes.IS_LUSH), 2, 1, 1));
        add(MonsterEntities.TORTURED_SOUL, onGround(context ->
                context.lockedNpc(NpcEntities.TAX_COLLECTOR.get())
                        && context.isUnderworld()
                        && context.checkMonsterSpawnRules()
                        && context.worldLimit(1)
        ).when(SpawnConditions::isHardmode)
                .modifier("common_nether_wastes", PortTags.Biomes.IS_NETHER, 8, 1, 1));
        add(MonsterEntities.ANGRY_DANDELION, onGround(context ->
                context.canSeeSky()
                        && context.ground(Blocks.GRASS_BLOCK)
                        && context.isSurface()
                        && context.checkMonsterSpawnRules()
                        && context.isUpwind()
        ).when(context ->
                context.isDay()
                        && context.isDry()
                        && context.isWindy()
        ).modifier("common_forest", ModTags.Biomes.IS_FOREST, 10, 1, 2));
        add(MonsterEntities.WINDY_BALLOON, onGround(context ->
                context.canSeeSky()
                        && context.ground(Blocks.GRASS_BLOCK)
                        && context.isSurface()
                        && context.checkMonsterSpawnRules()
                        && context.isUpwind()
        ).when(context ->
                context.isDay()
                        && context.isDry()
                        && context.isWindy()
        ).modifier("common_forest", ModTags.Biomes.IS_FOREST, 10, 1, 1));
        add(MonsterEntities.GNOME, onGround(context ->
                !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
                        && (!context.isSkyblock() || context.chance(1, 20))
                        && context.structure(ModStructures.Keys.LIVING_TREE)
        ).modifier("common_forest", ModTags.Biomes.IS_FOREST, 35, 1, 1));
        add(CritterEntities.MYSTIC_FROG, onGround(context ->
                (context.biome(PortTags.Biomes.IS_JUNGLE) || context.biome(PortTags.Biomes.IS_LUSH))
                        && !context.isBelowSurface()
                        && context.chance(1, 30)
                        && context.checkMobSpawnRules()
                        && context.rescue(NpcEntities.MYSTIC_SLIME.get())
        ).when(SpawnConditions::isOverworld).modifier("common_jungle", List.of(PortTags.Biomes.IS_JUNGLE, PortTags.Biomes.IS_LUSH), 10, 1, 1));
        add(MonsterEntities.OLD_SHAKING_CHEST, onGround(context ->
                context.isCavern()
                        && !context.canSeeSky()
                        && context.hasSturdyGround()
                        && context.isFluidEmpty()
                        && context.rescue(NpcEntities.ELDER_SLIME.get())
        ).when(context ->
                context.after(BossEntities.SKELETRON.get())
                        && context.isOverworld()
        ).modifier("common_overworld", PortTags.Biomes.IS_OVERWORLD, 1, 1, 1));
        add(MonsterEntities.SPORE_BAT, onGround(context ->
                context.isBelowSurface()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).biome(ModBiomes.GLOWING_MUSHROOM, MobCategory.MONSTER, 60, 1, 2));
        add(MonsterEntities.SPORE_SKELETON, onGround(context ->
                context.isBelowSurface()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).biome(ModBiomes.GLOWING_MUSHROOM, MobCategory.MONSTER, 60, 1, 2));
        add(MonsterEntities.ICE_BAT, onGround(context ->
                context.isCavern()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).modifier("common_icy", List.of(PortTags.Biomes.IS_SNOWY, PortTags.Biomes.IS_ICY), 210, 1, 2));
        add(MonsterEntities.CAVE_BAT, onGround(context ->
                context.isCavern()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).modifier("common_forest", ModTags.Biomes.IS_FOREST, 145, 1, 2));
        add(MonsterEntities.HELL_BAT, onGround(context ->
                context.isUnderworld()
                        && context.checkMonsterSpawnRules()
        ).modifier("common_nether_wastes", PortTags.Biomes.IS_NETHER, 20, 1, 1)
                .biome(ModBiomes.ASH_FOREST, MobCategory.MONSTER, 60, 1, 2)
                .biome(ModBiomes.ASH_WASTELAND, MobCategory.MONSTER, 40, 1, 2));
        add(MonsterEntities.BONE_SERPENT, onGround(context ->
                context.isUnderworld()
                        && context.checkMonsterSpawnRules()
        ).modifier("common_nether_wastes", PortTags.Biomes.IS_NETHER, 1, 1, 1)
                .modifier("common_soul_sand_valley_spawns", Biomes.SOUL_SAND_VALLEY, 1, 1, 1)
                .biome(ModBiomes.ASH_FOREST, MobCategory.MONSTER, 1, 1, 1)
                .biome(ModBiomes.ASH_WASTELAND, MobCategory.MONSTER, 1, 1, 1));
        add(MonsterEntities.WITHER_BONE_SERPENT, onGround(context ->
                context.isUnderworld()
                        && context.checkMonsterSpawnRules()
        ).modifier("common_soul_sand_valley_spawns", Biomes.SOUL_SAND_VALLEY, 1, 1, 1));
        add(MonsterEntities.DEVOURER, onGround(context ->
                context.biome(ModTags.Biomes.THE_CORRUPTION)
                        && context.isBelowSpace()
                        && context.checkMonsterSpawnRules()
        ).biome(ModBiomes.THE_CORRUPTION, MobCategory.MONSTER, 3, 1, 1)
                .biome(ModBiomes.THE_CORRUPTION_DESERT, MobCategory.MONSTER, 3, 1, 1)
                .biome(ModBiomes.THE_CORRUPTION_TUNDRA, MobCategory.MONSTER, 3, 1, 1));
        add(MonsterEntities.GIANT_WORM, onGround(context ->
                !(context.biome(PortTags.Biomes.IS_SNOWY) || context.biome(PortTags.Biomes.IS_ICY))
                        && context.isBelowSurface()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).modifier("common_forest", ModTags.Biomes.IS_FOREST, 60, 1, 1));
        add(MonsterEntities.DIGGER, onGround(context ->
                ((context.isUnderground() && !(context.biome(PortTags.Biomes.IS_SNOWY)
                        || context.biome(PortTags.Biomes.IS_ICY)))
                        || (!context.isUnderground() && !context.biome(ModTags.Biomes.THE_HALLOW)))
                        && context.isBelowSurface()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode).modifier("common_forest", ModTags.Biomes.IS_FOREST, 30, 1, 1));
        add(MonsterEntities.WORLD_FEEDER, onGround(context ->
                context.biome(ModTags.Biomes.THE_CORRUPTION)
                        && context.isBelowSpace()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .biome(ModBiomes.THE_CORRUPTION, MobCategory.MONSTER, 9, 1, 1)
                .biome(ModBiomes.THE_CORRUPTION_DESERT, MobCategory.MONSTER, 9, 1, 1)
                .biome(ModBiomes.THE_CORRUPTION_TUNDRA, MobCategory.MONSTER, 9, 1, 1));
        add(MonsterEntities.WYVERN, unrestricted(context ->
                context.isSpace()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .custom("space_wyvern", 2, 1, 1));
        add(MonsterEntities.ARCH_WYVERN, unrestricted(context ->
                context.isSpace()
                        && context.checkMonsterSpawnRules()
        ).when(context ->
                context.isHardmode()
                        && context.isNewYear()
        ));
        add(MonsterEntities.GHOST, onGround(context ->
                context.environment(ModDynamicBiomes.GRAVEYARD)
                        && context.isBelowSpace()
                        && context.checkMonsterSpawnRules()
        ).modifier("common_overworld", PortTags.Biomes.IS_OVERWORLD, 5, 1, 1));
        add(MonsterEntities.METEOR_HEAD, unrestricted(context ->
                context.isBelowSpace()
                        && context.checkMonsterSpawnRules()
        ));
        add(MonsterEntities.GRANITE_GOLEM, onGround(context ->
                context.isCavern()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).structure(ModStructures.Keys.GRANITE_CAVE, ModDynamicBiomes.GRANITE_CAVE, 60, 1, 1));
        // TODO 海洋分支的条件概率按 NPC.SpawnNPC 的判定顺序记录，接入时另配生成权重。
        // add(MonsterEntities.SEA_SNAIL, water(context -> context.isSurface() && context.biome(PortTags.Biomes.IS_OCEAN) && context.chance(1, 40) ));
        // add(MonsterEntities.SQUID, water(context -> context.isSurface() && context.biome(PortTags.Biomes.IS_OCEAN) && context.chance(1, 18) ));
        // add(CritterEntities.SEAHORSE, water(context -> context.isSurface() && context.biome(PortTags.Biomes.IS_OCEAN) ));
        // add(CritterEntities.PUFFERFISH, water(context -> context.isSurface() && context.biome(PortTags.Biomes.IS_OCEAN) ));
        // 海鸥、海龟、海豚还需搜索水面。金海马在海马分支按幸运值替换。
        add(MonsterEntities.SHARK, water(context ->
                context.isSurface()
                        && context.waterDepth(2)
        ).modifier("common_ocean", PortTags.Biomes.IS_OCEAN, 1, 1, 1));
        add(MonsterEntities.DERPLING, onGround(context ->
                context.isSurface()
                        && context.checkMobSpawnRules()
        ).when(context ->
                context.isHardmode()
                        && context.isDay()
        ).modifier("common_jungle", List.of(PortTags.Biomes.IS_JUNGLE, PortTags.Biomes.IS_LUSH), 120, 1, 1));
        add(MonsterEntities.HERPLING, onGround(context ->
                context.isBelowSpace()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .biome(ModBiomes.THE_CRIMSON, MobCategory.MONSTER, 60, 1, 1)
                .biome(ModBiomes.THE_CRIMSON_DESERT, MobCategory.MONSTER, 60, 1, 1)
                .biome(ModBiomes.THE_CRIMSON_TUNDRA, MobCategory.MONSTER, 60, 1, 1));
        add(MonsterEntities.SAND_POACHER, onGround(context ->
                !(context.biome(ModTags.Biomes.THE_CRIMSON) || context.biome(ModTags.Biomes.THE_CORRUPTION))
                        && (context.biome(PortTags.Biomes.IS_DESERT) || context.biome(PortTags.Biomes.IS_BADLANDS))
                        && context.isBelowSurface()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode).modifier("common_desert", List.of(PortTags.Biomes.IS_DESERT, PortTags.Biomes.IS_BADLANDS), 68, 1, 1));
        // TODO 猪龙还需检查雪地或冰面及蠕虫生成限制。
        add(MonsterEntities.PIGRON_CORRUPTION, onGround(context ->
                context.isCavern() && context.biome(ModTags.Biomes.THE_CORRUPTION)
                        && context.ground(BlockTags.ICE) && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode).modifier("common_overworld", PortTags.Biomes.IS_OVERWORLD, 10, 1, 1));
        add(MonsterEntities.PIGRON_CRIMSON, onGround(context ->
                context.isCavern() && context.biome(ModTags.Biomes.THE_CRIMSON)
                        && context.ground(BlockTags.ICE) && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode).modifier("common_overworld", PortTags.Biomes.IS_OVERWORLD, 10, 1, 1));
        add(MonsterEntities.PIGRON_HALLOW, onGround(context ->
                context.isCavern() && context.biome(ModTags.Biomes.THE_HALLOW)
                        && context.ground(BlockTags.ICE) && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode).modifier("common_overworld", PortTags.Biomes.IS_OVERWORLD, 10, 1, 1));
        add(MonsterEntities.WANDERING_EYE, onGround(context ->
                context.isSurface() && context.checkMonsterSpawnRules()
        ).when(context -> context.isHardmode() && context.isNight()).modifier("common_overworld", PortTags.Biomes.IS_OVERWORLD, 18, 1, 1));
        add(MonsterEntities.GLARE, onGround(context ->
                context.isSurface() && context.checkMobSpawnRules() && context.localLimit(1, 32, 16)
        ).modifier("jungle_glare", PortTags.Biomes.IS_JUNGLE, 2, 1, 1));
        add(MonsterEntities.PARROTERA, onGround(SpawnConditions::checkMobSpawnRules)
                .when(context -> context.after(BossEntities.PLANTERA.get()))
                .modifier("jungle_parrotera", PortTags.Biomes.IS_JUNGLE, 8, 1, 1));
        add(MonsterEntities.EBONY_LORD, onGround(SpawnConditions::checkMonsterSpawnRules)
                .modifier("corruption_ebony_lord", ModTags.Biomes.THE_CORRUPTION, 2, 1, 1));
        // TODO 神圣怒目怪和爆破灵的生成条件待定。雪人军团开放后由事件投放三种雪人。
        add(MonsterEntities.ICE_TORTOISE, onGround(context ->
                context.isCavern()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .modifier("common_icy", List.of(PortTags.Biomes.IS_SNOWY, PortTags.Biomes.IS_ICY), 25, 1, 1));
        // TODO 地牢尖刺球、烈焰火轮需先检查地牢墙和陷阱的活动空间。
        add(MonsterEntities.CURSED_SKULL, onGround(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(context -> context.after(BossEntities.SKELETRON.get()))
                .structure(ModStructures.Keys.DUNGEON, 200, 3, 4));
        add(MonsterEntities.DRIPPLER, onGround(context ->
                context.isSurface()
                        && context.checkMonsterSpawnRules()
        ));
        add(MonsterEntities.BLUE_JELLYFISH, water(context ->
                context.isBelowSurface()
                        && !context.canSeeSky()
                        && context.waterDepth(2)
        ).modifier("common_forest", ModTags.Biomes.IS_FOREST, 5, 1, 1));
        add(MonsterEntities.GREEN_JELLYFISH, water(context ->
                context.isBelowSurface()
                        && !context.canSeeSky()
                        && context.waterDepth(2)
        ).when(SpawnConditions::isHardmode)
                .modifier("common_forest", ModTags.Biomes.IS_FOREST, 5, 1, 1));
        add(MonsterEntities.ANGLER_FISH, water(context ->
                ((context.isCavern() && !context.canSeeSky()) || (context.biome(PortTags.Biomes.IS_JUNGLE) || context.biome(PortTags.Biomes.IS_LUSH)))
                        && context.isBelowSpace()
                        && context.waterDepth(2)
        ).when(SpawnConditions::isHardmode).modifier("common_overworld", PortTags.Biomes.IS_OVERWORLD, 20, 1, 2));
        add(MonsterEntities.GRANITE_ELEMENTAL, unrestricted(context ->
                context.isCavern()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
                        && context.localLimit(1, 64, 32)
        ).structure(ModStructures.Keys.GRANITE_CAVE, ModDynamicBiomes.GRANITE_CAVE, 30, 1, 1));
        add(MonsterEntities.GIANT_SHELLY, onGround(context ->
                context.isCavern()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).modifier("common_forest", ModTags.Biomes.IS_FOREST, 90, 1, 1));
        add(MonsterEntities.CRAWDAD, onGround(context ->
                context.isCavern()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).modifier("common_forest", ModTags.Biomes.IS_FOREST, 90, 1, 1));
        add(MonsterEntities.DECAYEDER, onGround(context ->
                context.isBelowSpace()
                        && context.checkMonsterSpawnRules()
        ).biome(ModBiomes.THE_CORRUPTION, MobCategory.MONSTER, 35, 1, 1)
                .biome(ModBiomes.THE_CORRUPTION_DESERT, MobCategory.MONSTER, 22, 1, 1)
                .biome(ModBiomes.THE_CORRUPTION_TUNDRA, MobCategory.MONSTER, 22, 1, 1));
        add(MonsterEntities.BASE_BONES, onGround(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(context -> context.after(BossEntities.SKELETRON.get())));
        add(MonsterEntities.ANGER_BONES, onGround(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(context -> context.after(BossEntities.SKELETRON.get()))
                .structure(ModStructures.Keys.DUNGEON, 240, 8, 9));
        add(MonsterEntities.SHORT_BONES, onGround(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(context -> context.after(BossEntities.SKELETRON.get()))
                .structure(ModStructures.Keys.DUNGEON, 240, 8, 9));
        add(MonsterEntities.BIG_BONES, onGround(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(context -> context.after(BossEntities.SKELETRON.get()))
                .structure(ModStructures.Keys.DUNGEON, 240, 8, 9));
        add(MonsterEntities.BIG_ANGER_BONES, onGround(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(context -> context.after(BossEntities.SKELETRON.get()))
                .structure(ModStructures.Keys.DUNGEON, 240, 8, 9));
        add(MonsterEntities.BIG_MUSCLE_ANGER_BONES, onGround(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(context -> context.after(BossEntities.SKELETRON.get()))
                .structure(ModStructures.Keys.DUNGEON, 240, 8, 9));
        add(MonsterEntities.BIG_HELMET_ANGER_BONES, onGround(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(context -> context.after(BossEntities.SKELETRON.get()))
                .structure(ModStructures.Keys.DUNGEON, 240, 8, 9));
        add(MonsterEntities.SPORE_ZOMBIE, onGround(context ->
                context.isSurface()
                        && context.checkMonsterSpawnRules()
        ).biome(ModBiomes.GLOWING_MUSHROOM, MobCategory.MONSTER, 45, 1, 2));
        add(MonsterEntities.HAT_SPORE_ZOMBIE, onGround(context ->
                context.isSurface()
                        && context.checkMonsterSpawnRules()
        ).biome(ModBiomes.GLOWING_MUSHROOM, MobCategory.MONSTER, 15, 1, 2));
        add(MonsterEntities.GOBLIN_PEON, onGround(context ->
                context.isSurface()
                        && context.checkMonsterSpawnRules()
        ));
        add(MonsterEntities.GOBLIN_ARCHER, onGround(context ->
                context.isSurface()
                        && context.checkMonsterSpawnRules()
        ));
        add(MonsterEntities.GOBLIN_WARRIOR, onGround(context ->
                context.isSurface()
                        && context.checkMonsterSpawnRules()
        ));
        add(MonsterEntities.GOBLIN_THIEF, onGround(context ->
                context.isSurface()
                        && context.checkMonsterSpawnRules()
        ));
        add(MonsterEntities.ANGER_GOBLIN, onGround(context ->
                context.isSurface()
                        && context.checkMonsterSpawnRules()
        ));
        add(MonsterEntities.BLOOD_ZOMBIE, onGround(context ->
                context.isSurface()
                        && context.checkMonsterSpawnRules()
        ));
        add(MonsterEntities.GOBLIN_SCOUT, onGround(context ->
                context.isSurface()
                        && context.checkMobSpawnRules()
        ).when(SpawnConditions::isDay)
                .modifier("common_beach", PortTags.Biomes.IS_BEACH, 15, 1, 1));
        // TODO 雨衣僵尸、雪原僵尸、火把僵尸、苔藓僵尸和蛆虫僵尸在僵尸分支中按环境选取。
        add(MonsterEntities.ZOMBIE, onGround(context ->
                context.isSurface()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isNight));
        add(MonsterEntities.DOCTOR_BONES, onGround(context ->
                context.ground(NatureBlocks.JUNGLE_GRASS_BLOCK.get())
                        && context.isBelowSpace()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isNight)
                .modifier("common_forest", ModTags.Biomes.IS_FOREST, 1, 1, 1));
        add(MonsterEntities.THE_GROOM, onGround(context ->
                ((context.isBloodMoon() && context.isSurface() && context.checkMonsterSpawnRules())
                        || (context.chance(1, 5) && context.environment(ModDynamicBiomes.GRAVEYARD) && context.isBelowSpace() && context.checkMonsterSpawnRules()))
        ).modifier("common_forest", ModTags.Biomes.IS_FOREST, 2, 1, 1));
        add(MonsterEntities.THE_BRIDE, onGround(context ->
                ((context.isBloodMoon() && context.isSurface() && context.checkMonsterSpawnRules())
                        || (context.chance(1, 5) && context.environment(ModDynamicBiomes.GRAVEYARD) && context.isBelowSpace() && context.checkMonsterSpawnRules()))
        ).modifier("common_forest", ModTags.Biomes.IS_FOREST, 2, 1, 1));
        add(MonsterEntities.FLYING_FISH, onGround(context ->
                context.isSurface()
                        && context.checkMobSpawnRules()
        ).when(SpawnConditions::isRaining)
                .modifier("common_forest", ModTags.Biomes.IS_FOREST, 60, 1, 2));
        add(MonsterEntities.WEREWOLF, onGround(context ->
                context.isSurface()
                        && context.checkMonsterSpawnRules()
        ).when(context ->
                context.isHardmode()
                        && context.isNight()
                        && context.moon(MoonPhase.FULL_MOON)
        ).modifier("common_overworld", PortTags.Biomes.IS_OVERWORLD, 40, 1, 2));
        add(MonsterEntities.ILLUMINANT_BAT, onGround(context ->
                context.isCavern()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .modifier("hallow_monsters", ModTags.Biomes.THE_HALLOW, 30, 1, 2));
        add(MonsterEntities.ARMORED_VIKING, onGround(context ->
                context.isCavern()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .modifier("common_icy", List.of(PortTags.Biomes.IS_SNOWY, PortTags.Biomes.IS_ICY), 30, 1, 1));
        add(MonsterEntities.SNOW_FLINX, onGround(context ->
                context.isCavern()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).modifier("common_icy", List.of(PortTags.Biomes.IS_SNOWY, PortTags.Biomes.IS_ICY), 195, 1, 2));
        add(MonsterEntities.UNDEAD_VIKING, onGround(context ->
                context.isCavern()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).modifier("common_icy", List.of(PortTags.Biomes.IS_SNOWY, PortTags.Biomes.IS_ICY), 210, 1, 2));
        add(MonsterEntities.GHOUL, onGround(context ->
                !(context.biome(ModTags.Biomes.THE_CRIMSON) || context.biome(ModTags.Biomes.THE_CORRUPTION) || context.biome(ModTags.Biomes.THE_HALLOW))
                        && (context.biome(PortTags.Biomes.IS_DESERT) || context.biome(PortTags.Biomes.IS_BADLANDS))
                        && context.isBelowSurface()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode).modifier("common_desert", List.of(PortTags.Biomes.IS_DESERT, PortTags.Biomes.IS_BADLANDS), 53, 2, 3));
        add(MonsterEntities.LIGHT_LAMIA, onGround(context ->
                !(context.biome(ModTags.Biomes.THE_CRIMSON) || context.biome(ModTags.Biomes.THE_CORRUPTION))
                        && (context.biome(PortTags.Biomes.IS_DESERT) || context.biome(PortTags.Biomes.IS_BADLANDS))
                        && context.isBelowSurface()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode).modifier("common_desert", List.of(PortTags.Biomes.IS_DESERT, PortTags.Biomes.IS_BADLANDS), 68, 1, 1)
                .biome(ModBiomes.THE_HALLOW_DESERT, MobCategory.MONSTER, 45, 1, 1));
        add(MonsterEntities.DARK_LAMIA, onGround(context ->
                (context.biome(ModTags.Biomes.THE_CRIMSON) || context.biome(ModTags.Biomes.THE_CORRUPTION))
                        && (context.biome(PortTags.Biomes.IS_DESERT) || context.biome(PortTags.Biomes.IS_BADLANDS))
                        && context.isBelowSurface()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode).biome(ModBiomes.THE_CORRUPTION_DESERT, MobCategory.MONSTER, 45, 1, 1)
                .biome(ModBiomes.THE_CRIMSON_DESERT, MobCategory.MONSTER, 45, 1, 1));
        add(MonsterEntities.VILE_GHOUL, onGround(context ->
                context.biome(ModTags.Biomes.THE_CORRUPTION)
                        && (context.biome(PortTags.Biomes.IS_DESERT) || context.biome(PortTags.Biomes.IS_BADLANDS))
                        && context.isBelowSurface()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode).biome(ModBiomes.THE_CORRUPTION_DESERT, MobCategory.MONSTER, 35, 2, 3));
        add(MonsterEntities.TAINTED_GHOUL, onGround(context ->
                context.biome(ModTags.Biomes.THE_CRIMSON)
                        && (context.biome(PortTags.Biomes.IS_DESERT) || context.biome(PortTags.Biomes.IS_BADLANDS))
                        && context.isBelowSurface()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode).biome(ModBiomes.THE_CRIMSON_DESERT, MobCategory.MONSTER, 35, 2, 3));
        add(MonsterEntities.DREAMER_GHOUL, onGround(context ->
                context.biome(ModTags.Biomes.THE_HALLOW)
                        && (context.biome(PortTags.Biomes.IS_DESERT) || context.biome(PortTags.Biomes.IS_BADLANDS))
                        && context.isBelowSurface()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode).biome(ModBiomes.THE_HALLOW_DESERT, MobCategory.MONSTER, 35, 2, 3));
        add(MonsterEntities.MUMMY, onGround(context ->
                (context.biome(PortTags.Biomes.IS_DESERT) || context.biome(PortTags.Biomes.IS_BADLANDS))
                        && context.isBelowSpace()
                        && context.ground(Blocks.SAND)
                        && context.checkMobSpawnRules()
        ).when(SpawnConditions::isHardmode).modifier("common_desert", List.of(PortTags.Biomes.IS_DESERT, PortTags.Biomes.IS_BADLANDS), 53, 1, 2));
        add(MonsterEntities.DARK_MUMMY, onGround(context ->
                (context.biome(PortTags.Biomes.IS_DESERT) || context.biome(PortTags.Biomes.IS_BADLANDS))
                        && context.isBelowSpace()
                        && context.ground(NatureBlocks.EBONSAND.get())
                        && context.checkMobSpawnRules()
        ).when(SpawnConditions::isHardmode).biome(ModBiomes.THE_CORRUPTION_DESERT, MobCategory.MONSTER, 35, 1, 2));
        add(MonsterEntities.BLOOD_MUMMY, onGround(context ->
                (context.biome(PortTags.Biomes.IS_DESERT) || context.biome(PortTags.Biomes.IS_BADLANDS))
                        && context.isBelowSpace()
                        && context.ground(NatureBlocks.CRIMSAND.get())
                        && context.checkMobSpawnRules()
        ).when(SpawnConditions::isHardmode).biome(ModBiomes.THE_CRIMSON_DESERT, MobCategory.MONSTER, 35, 1, 2));
        add(MonsterEntities.LIGHT_MUMMY, onGround(context ->
                (context.biome(PortTags.Biomes.IS_DESERT) || context.biome(PortTags.Biomes.IS_BADLANDS))
                        && context.isBelowSpace()
                        && context.ground(NatureBlocks.PEARLSAND.get())
                        && context.checkMobSpawnRules()
        ).when(SpawnConditions::isHardmode).biome(ModBiomes.THE_HALLOW_DESERT, MobCategory.MONSTER, 35, 1, 2));
        add(MonsterEntities.BASILISK, onGround(context ->
                context.isBelowSurface()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .modifier("common_desert", List.of(PortTags.Biomes.IS_DESERT, PortTags.Biomes.IS_BADLANDS), 30, 1, 1));
        add(MonsterEntities.LAVA_BAT, onGround(context ->
                context.isUnderworld()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::afterMech)
                .modifier("common_nether_wastes", PortTags.Biomes.IS_NETHER, 20, 1, 1));
        add(MonsterEntities.GIANT_FLYING_FOX, onGround(context ->
                context.isSurface()
                        && context.checkMonsterSpawnRules()
        ).when(context ->
                context.isHardmode()
                        && context.isNight()
        ).modifier("common_jungle", List.of(PortTags.Biomes.IS_JUNGLE, PortTags.Biomes.IS_LUSH), 60, 1, 1));
        add(MonsterEntities.GIANT_BAT, onGround(context ->
                context.isCavern()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .modifier("common_overworld", PortTags.Biomes.IS_OVERWORLD, 40, 1, 2));
        add(MonsterEntities.ICE_MIMIC, onGround(context ->
                context.isCavern()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .modifier("common_icy", List.of(PortTags.Biomes.IS_SNOWY, PortTags.Biomes.IS_ICY), 9, 1, 1));
        add(MonsterEntities.ARMORED_SKELETON, onGround(context ->
                context.isCavern()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .modifier("common_overworld", PortTags.Biomes.IS_OVERWORLD, 40, 1, 2));
        add(MonsterEntities.WOODEN_MIMIC, onGround(context ->
                context.isSurface()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .modifier("common_desert", List.of(PortTags.Biomes.IS_DESERT, PortTags.Biomes.IS_BADLANDS), 3, 1, 1)
                .modifier("common_icy", List.of(PortTags.Biomes.IS_SNOWY, PortTags.Biomes.IS_ICY), 3, 1, 1)
                .modifier("common_jungle", List.of(PortTags.Biomes.IS_JUNGLE, PortTags.Biomes.IS_LUSH), 3, 1, 1)
                .modifier("common_forest", ModTags.Biomes.IS_FOREST, 2, 1, 1)
                .biome(ModBiomes.GLOWING_MUSHROOM, MobCategory.MONSTER, 1, 1, 1));
        add(MonsterEntities.GOLDEN_MIMIC, onGround(context ->
                context.isBelowSurface()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .modifier("common_desert", List.of(PortTags.Biomes.IS_DESERT, PortTags.Biomes.IS_BADLANDS), 3, 1, 1)
                .modifier("common_jungle", List.of(PortTags.Biomes.IS_JUNGLE, PortTags.Biomes.IS_LUSH), 3, 1, 1)
                .modifier("common_forest", ModTags.Biomes.IS_FOREST, 2, 1, 1)
                .biome(ModBiomes.GLOWING_MUSHROOM, MobCategory.MONSTER, 1, 1, 1));
        add(MonsterEntities.CRIMSON_MIMIC, onGround(context ->
                context.isBelowSurface()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .biome(ModBiomes.THE_CRIMSON, MobCategory.MONSTER, 1, 1, 1)
                .biome(ModBiomes.THE_CRIMSON_DESERT, MobCategory.MONSTER, 1, 1, 1)
                .biome(ModBiomes.THE_CRIMSON_TUNDRA, MobCategory.MONSTER, 1, 1, 1));
        add(MonsterEntities.CORRUPT_MIMIC, onGround(context ->
                context.isBelowSurface()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .biome(ModBiomes.THE_CORRUPTION, MobCategory.MONSTER, 1, 1, 1)
                .biome(ModBiomes.THE_CORRUPTION_DESERT, MobCategory.MONSTER, 1, 1, 1)
                .biome(ModBiomes.THE_CORRUPTION_TUNDRA, MobCategory.MONSTER, 1, 1, 1));
        add(MonsterEntities.HALLOWED_MIMIC, onGround(context ->
                context.isBelowSurface()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .biome(ModBiomes.THE_HALLOW, MobCategory.MONSTER, 1, 1, 1)
                .biome(ModBiomes.THE_HALLOW_DESERT, MobCategory.MONSTER, 1, 1, 1)
                .biome(ModBiomes.THE_HALLOW_TUNDRA, MobCategory.MONSTER, 1, 1, 1));
        add(MonsterEntities.JUNGLE_MIMIC, onGround(context ->
                context.isBelowSurface()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode));
        add(MonsterEntities.SHADOW_MIMIC, onGround(context ->
                context.isUnderworld()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .modifier("common_nether_wastes", PortTags.Biomes.IS_NETHER, 1, 1, 1)
                .biome(ModBiomes.ASH_FOREST, MobCategory.MONSTER, 1, 1, 1)
                .biome(ModBiomes.ASH_WASTELAND, MobCategory.MONSTER, 1, 1, 1));
        add(MonsterEntities.BLUE_SLIME, onGround(context ->
                context.canSeeSky()
                        && context.isSurface()
                        && context.checkMobSpawnRules()
        ).when(SpawnConditions::isDay)
                .modifier("common_forest", ModTags.Biomes.IS_FOREST, 30, 2, 4));
        add(MonsterEntities.GREEN_SLIME, onGround(context ->
                context.canSeeSky()
                        && context.isSurface()
                        && context.checkMobSpawnRules()
        ).when(SpawnConditions::isDay)
                .modifier("common_forest", ModTags.Biomes.IS_FOREST, 45, 3, 3));
        add(MonsterEntities.PURPLE_SLIME, onGround(context ->
                context.canSeeSky()
                        && context.isSurface()
                        && context.checkMobSpawnRules()
        ).when(SpawnConditions::isDay)
                .modifier("common_forest", ModTags.Biomes.IS_FOREST, 15, 1, 3));
        add(MonsterEntities.PINK_SLIME, onGround(context ->
                context.canSeeSky()
                        && context.isSurface()
                        && context.checkMobSpawnRules()
        ).when(SpawnConditions::isDay)
                .modifier("common_forest", ModTags.Biomes.IS_FOREST, 2, 1, 1));
        add(MonsterEntities.SWAMP_SLIME, onGround(context ->
                context.canSeeSky()
                        && context.isSurface()
                        && context.checkMobSpawnRules()
        ).when(SpawnConditions::isDay)
                .modifier("common_swamp", PortTags.Biomes.IS_SWAMP, 90, 1, 3));
        add(MonsterEntities.TROPIC_SLIME, onGround(context ->
                context.canSeeSky()
                        && context.isSurface()
                        && context.checkMobSpawnRules()
        ).when(SpawnConditions::isDay)
                .modifier("common_beach", PortTags.Biomes.IS_BEACH, 7, 1, 2));
        add(MonsterEntities.ICE_SLIME, onGround(context ->
                (context.biome(PortTags.Biomes.IS_SNOWY) || context.biome(PortTags.Biomes.IS_ICY))
                        && context.canSeeSky()
                        && context.isSurface()
                        && context.checkMobSpawnRules()
        ).when(SpawnConditions::isDay)
                .modifier("common_icy", List.of(PortTags.Biomes.IS_SNOWY, PortTags.Biomes.IS_ICY), 23, 1, 2));
        add(MonsterEntities.JUNGLE_SLIME, onGround(context ->
                (context.biome(PortTags.Biomes.IS_JUNGLE) || context.biome(PortTags.Biomes.IS_LUSH))
                        && context.canSeeSky()
                        && context.isSurface()
                        && context.checkMobSpawnRules()
        ).when(SpawnConditions::isDay)
                .modifier("common_jungle", List.of(PortTags.Biomes.IS_JUNGLE, PortTags.Biomes.IS_LUSH), 60, 1, 2));
        add(MonsterEntities.YELLOW_SLIME, onGround(context ->
                context.isUnderground()
                        && context.isDarkSky()
                        && context.isBelowSurface()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).modifier("common_forest", ModTags.Biomes.IS_FOREST, 45, 1, 2));
        add(MonsterEntities.RED_SLIME, onGround(context ->
                context.isUnderground()
                        && context.isDarkSky()
                        && context.isBelowSurface()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).modifier("common_forest", ModTags.Biomes.IS_FOREST, 45, 1, 2));
        add(MonsterEntities.BLACK_SLIME, onGround(context ->
                context.isDarkSky()
                        && context.isCavern()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).modifier("common_forest", ModTags.Biomes.IS_FOREST, 60, 1, 3));
        add(MonsterEntities.MOTHER_SLIME, onGround(context ->
                context.isDarkSky()
                        && context.isCavern()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).modifier("common_forest", ModTags.Biomes.IS_FOREST, 36, 1, 3));
        add(MonsterEntities.SPIKED_ICE_SLIME, onGround(context ->
                (context.biome(PortTags.Biomes.IS_SNOWY) || context.biome(PortTags.Biomes.IS_ICY))
                        && context.isDarkSky()
                        && context.isCavern()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).modifier("common_icy", List.of(PortTags.Biomes.IS_SNOWY, PortTags.Biomes.IS_ICY), 195, 1, 2));
        add(MonsterEntities.SPIKED_JUNGLE_SLIME, onGround(context ->
                (context.biome(PortTags.Biomes.IS_JUNGLE) || context.biome(PortTags.Biomes.IS_LUSH))
                        && context.isDarkSky()
                        && context.isBelowSurface()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).modifier("common_jungle", List.of(PortTags.Biomes.IS_JUNGLE, PortTags.Biomes.IS_LUSH), 150, 1, 2));
        add(MonsterEntities.DESERT_SLIME, onGround(context ->
                (context.biome(PortTags.Biomes.IS_DESERT) || context.biome(PortTags.Biomes.IS_BADLANDS))
                        && context.isDarkSky()
                        && context.isBelowSurface()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).modifier("common_desert", List.of(PortTags.Biomes.IS_DESERT, PortTags.Biomes.IS_BADLANDS), 23, 1, 2));
        add(MonsterEntities.DUNGEON_SLIME, onGround(context ->
                context.isDarkSky()
                        && context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(context -> context.after(BossEntities.SKELETRON.get()))
                .structure(ModStructures.Keys.DUNGEON, 120, 1, 2));
        add(MonsterEntities.LAVA_SLIME, onGround(context ->
                context.isUnderworld()
                        && context.checkMonsterSpawnRules()
        ).modifier("common_nether_wastes", PortTags.Biomes.IS_NETHER, 25, 1, 1)
                .biome(ModBiomes.ASH_FOREST, MobCategory.MONSTER, 80, 1, 1)
                .biome(ModBiomes.ASH_WASTELAND, MobCategory.MONSTER, 40, 1, 1));
        add(MonsterEntities.GREEN_DUMPLING_SLIME, onGround(context ->
                context.canSeeSky()
                        && context.isSurface()
                        && context.checkMobSpawnRules()
        ).when(context ->
                context.isQingming()
                        && context.isDay()
        ).modifier("common_forest", ModTags.Biomes.IS_FOREST, 30, 1, 3));
        add(MonsterEntities.VARIANT_SLIME, onGround(context ->
                context.isBelowSpace()
                        && context.checkMonsterSpawnRules()
        ).custom("skyblock", 2, 1, 1));
        add(MonsterEntities.DEMON_EYE, onGround(context ->
                context.isSurface()
                        && context.checkMonsterSpawnRules()
                        && ((context.moon(MoonPhase.NEW_MOON) && context.hasClearColumn()) || (!context.moon(MoonPhase.NEW_MOON) && context.chance(80, 99)))
        ).when(SpawnConditions::isNight).modifier("common_forest", ModTags.Biomes.IS_FOREST, 65, 1, 2));
        add(MonsterEntities.BLOODY_SPORE, onGround(context ->
                context.isBelowSpace()
                        && context.checkMonsterSpawnRules()
        ).biome(ModBiomes.THE_CRIMSON, MobCategory.MONSTER, 30, 1, 1)
                .biome(ModBiomes.THE_CRIMSON_DESERT, MobCategory.MONSTER, 30, 1, 1)
                .biome(ModBiomes.THE_CRIMSON_TUNDRA, MobCategory.MONSTER, 30, 1, 1));
        add(MonsterEntities.FACE_MONSTER, onGround(context ->
                context.isBelowSpace()
                        && context.checkMonsterSpawnRules()
        ).biome(ModBiomes.THE_CRIMSON, MobCategory.MONSTER, 60, 1, 1)
                .biome(ModBiomes.THE_CRIMSON_DESERT, MobCategory.MONSTER, 60, 1, 1)
                .biome(ModBiomes.THE_CRIMSON_TUNDRA, MobCategory.MONSTER, 60, 1, 1));
        add(MonsterEntities.CRIMERA, onGround(context ->
                context.isBelowSpace()
                        && context.checkMonsterSpawnRules()
        ).biome(ModBiomes.THE_CRIMSON, MobCategory.MONSTER, 60, 1, 1)
                .biome(ModBiomes.THE_CRIMSON_DESERT, MobCategory.MONSTER, 60, 1, 1)
                .biome(ModBiomes.THE_CRIMSON_TUNDRA, MobCategory.MONSTER, 60, 1, 1));
        add(MonsterEntities.EATER_OF_SOULS, onGround(context ->
                context.isBelowSpace()
                        && context.checkMonsterSpawnRules()
        ).biome(ModBiomes.THE_CORRUPTION, MobCategory.MONSTER, 75, 1, 2)
                .biome(ModBiomes.THE_CORRUPTION_DESERT, MobCategory.MONSTER, 75, 1, 2)
                .biome(ModBiomes.THE_CORRUPTION_TUNDRA, MobCategory.MONSTER, 75, 1, 2));
        add(MonsterEntities.BLOOD_CRAWLER, onGround(context ->
                context.isBelowSpace()
                        && context.checkMonsterSpawnRules()
        ).biome(ModBiomes.THE_CRIMSON, MobCategory.MONSTER, 60, 1, 1)
                .biome(ModBiomes.THE_CRIMSON_DESERT, MobCategory.MONSTER, 60, 1, 1)
                .biome(ModBiomes.THE_CRIMSON_TUNDRA, MobCategory.MONSTER, 60, 1, 1));
        add(MonsterEntities.JUNGLE_BAT, onGround(context ->
                context.isBelowSpace()
                        && context.checkMonsterSpawnRules()
        ).modifier("common_jungle", List.of(PortTags.Biomes.IS_JUNGLE, PortTags.Biomes.IS_LUSH), 60, 1, 2));
        add(MonsterEntities.ANTLION_CHARGER, onGround(context ->
                (context.biome(PortTags.Biomes.IS_DESERT) || context.biome(PortTags.Biomes.IS_BADLANDS))
                        && ((context.isBelowSurface() && !context.canSeeSky() && context.checkMonsterSpawnRules())
                        || (!context.isBelowSurface()
                        && context.isPreHardmode()
                        && context.isSandstorm()
                        && context.canSeeSky()
                        && context.ground(BlockTags.SAND)
                        && context.isSurface()
                        && context.checkMonsterSpawnRules()
                        && context.hasConnectedSand()))
        ).modifier("common_desert", List.of(PortTags.Biomes.IS_DESERT, PortTags.Biomes.IS_BADLANDS), 70, 1, 2));
        add(MonsterEntities.TIM, onGround(context -> {
            if (!context.isCavern() || context.canSeeSky() || !context.checkMonsterSpawnRules())
                return false;
            boolean needsHat = context.equipped(EquipmentSlot.CHEST, ModTags.Items.GEM_ROBES)
                    && !context.equipped(EquipmentSlot.HEAD, ArmorItems.WIZARD_HAT.get());
            return needsHat || context.chance(1, 5);
        }).modifier("common_forest", ModTags.Biomes.IS_FOREST, 5, 1, 1));
        add(MonsterEntities.CLUMSY_BALLOON_SLIME, unrestricted(context ->
                context.isSpace()
                        && context.canSeeSky()
                        && context.isFluidEmpty()
                        && context.rescue(NpcEntities.CLUMSY_SLIME.get())
        ).when(SpawnConditions::isOverworld).modifier("common_highlevel", PortTags.Biomes.IS_OVERWORLD, 1, 1, 1));
        add(MonsterEntities.GOBLIN_WARLOCK, onGround(context ->
                context.isSurface()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode));
        add(MonsterEntities.PIRATE_DECKHAND, onGround(context ->
                context.isSurface()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode));
        add(MonsterEntities.PIRATE_CORSAIR, onGround(context ->
                context.isSurface()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode));
        add(MonsterEntities.PIRATE_DEADEYE, onGround(context ->
                context.isSurface()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode));
        add(MonsterEntities.PIRATE_CROSSBOWER, onGround(context ->
                context.isSurface()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode));
        add(MonsterEntities.PIRATE_CAPTAIN, onGround(context ->
                context.isSurface()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode));
        add(MonsterEntities.USURPER, onGround(context ->
                context.isSurface()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode));
        add(MonsterEntities.ANGRY_TUMBLER, onGround(context ->
                (context.biome(PortTags.Biomes.IS_DESERT) || context.biome(PortTags.Biomes.IS_BADLANDS))
                        && context.canSeeSky()
                        && context.ground(BlockTags.SAND)
                        && context.isSurface()
                        && context.checkMonsterSpawnRules()
                        && context.hasConnectedSand()
        ).when(SpawnConditions::isSandstorm).modifier("common_desert", List.of(PortTags.Biomes.IS_DESERT, PortTags.Biomes.IS_BADLANDS), 60, 1, 2));
        // TODO add(MonsterEntities.SAND_ELEMENTAL, unrestricted(context -> context.isSurface() && context.canSeeSky() && context.chance(1, 20) && context.worldLimit(1) ).when(context -> context.isHardmode() && context.isSandstorm() ));
        // 沙丘吞噬怪在困难模式地下沙漠生成。
        add(MonsterEntities.SAND_SHARK, onGround(context ->
                !(context.ground(NatureBlocks.EBONSAND.get()) || context.ground(NatureBlocks.CRIMSAND.get()) || context.ground(NatureBlocks.PEARLSAND.get()))
                        && (context.biome(PortTags.Biomes.IS_DESERT) || context.biome(PortTags.Biomes.IS_BADLANDS))
                        && context.canSeeSky()
                        && context.ground(BlockTags.SAND)
                        && context.isSurface()
                        && context.checkMonsterSpawnRules()
                        && context.hasConnectedSand()
        ).when(context ->
                context.isHardmode()
                        && context.isSandstorm()
        ).modifier("common_desert", List.of(PortTags.Biomes.IS_DESERT, PortTags.Biomes.IS_BADLANDS), 60, 1, 2));
        add(MonsterEntities.BONE_BITER, onGround(context ->
                context.ground(NatureBlocks.EBONSAND.get())
                        && (context.biome(PortTags.Biomes.IS_DESERT) || context.biome(PortTags.Biomes.IS_BADLANDS))
                        && context.canSeeSky()
                        && context.ground(BlockTags.SAND)
                        && context.isSurface()
                        && context.checkMonsterSpawnRules()
                        && context.hasConnectedSand()
        ).when(context ->
                context.isHardmode()
                        && context.isSandstorm()
        ).modifier("common_desert", List.of(PortTags.Biomes.IS_DESERT, PortTags.Biomes.IS_BADLANDS), 60, 1, 2));
        add(MonsterEntities.FLESH_REAVER, onGround(context ->
                context.ground(NatureBlocks.CRIMSAND.get())
                        && (context.biome(PortTags.Biomes.IS_DESERT) || context.biome(PortTags.Biomes.IS_BADLANDS))
                        && context.canSeeSky()
                        && context.ground(BlockTags.SAND)
                        && context.isSurface()
                        && context.checkMonsterSpawnRules()
                        && context.hasConnectedSand()
        ).when(context ->
                context.isHardmode()
                        && context.isSandstorm()
        ).modifier("common_desert", List.of(PortTags.Biomes.IS_DESERT, PortTags.Biomes.IS_BADLANDS), 60, 1, 2));
        add(MonsterEntities.CRYSTAL_THRESHER, onGround(context ->
                context.ground(NatureBlocks.PEARLSAND.get())
                        && (context.biome(PortTags.Biomes.IS_DESERT) || context.biome(PortTags.Biomes.IS_BADLANDS))
                        && context.canSeeSky()
                        && context.ground(BlockTags.SAND)
                        && context.isSurface()
                        && context.checkMonsterSpawnRules()
                        && context.hasConnectedSand()
        ).when(context ->
                context.isHardmode()
                        && context.isSandstorm()
        ).modifier("common_desert", List.of(PortTags.Biomes.IS_DESERT, PortTags.Biomes.IS_BADLANDS), 60, 1, 2));
        add(MonsterEntities.FUNGI_BULB, onGround(context ->
                (context.biome(ModBiomes.GLOWING_MUSHROOM) || context.ground(NatureBlocks.MUSHROOM_GRASS_BLOCK.get()))
                        && (!context.isBelowSurface() || (context.isHardmode() && !context.canSeeSky()))
                        && context.isBelowSpace()
                        && context.checkMonsterSpawnRules()
        ).modifier("common_overworld", PortTags.Biomes.IS_OVERWORLD, 10, 1, 1));
        add(MonsterEntities.ANOMURA_FUNGUS, onGround(context ->
                (context.biome(ModBiomes.GLOWING_MUSHROOM) || context.ground(NatureBlocks.MUSHROOM_GRASS_BLOCK.get()))
                        && (!context.isBelowSurface() || (context.isHardmode() && !context.canSeeSky()))
                        && context.isBelowSpace()
                        && context.checkMonsterSpawnRules()
        ).modifier("common_overworld", PortTags.Biomes.IS_OVERWORLD, 8, 1, 1));
        add(MonsterEntities.GIANT_FUNGI_BULB, onGround(context ->
                (context.biome(ModBiomes.GLOWING_MUSHROOM) || context.ground(NatureBlocks.MUSHROOM_GRASS_BLOCK.get()))
                        && (!context.isBelowSurface() || (context.isHardmode() && !context.canSeeSky()))
                        && context.isBelowSpace()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode).modifier("common_overworld", PortTags.Biomes.IS_OVERWORLD, 10, 1, 1));
        add(MonsterEntities.CLINGER, onGround(context ->
                context.biome(ModTags.Biomes.THE_CORRUPTION)
                        && context.isBelowSurface()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .modifier("common_overworld", PortTags.Biomes.IS_OVERWORLD, 15, 1, 1));
        add(MonsterEntities.SNATCHER, onGround(context ->
                context.isSurface()
                        && context.checkMonsterSpawnRules()
        ).modifier("common_jungle", List.of(PortTags.Biomes.IS_JUNGLE, PortTags.Biomes.IS_LUSH), 75, 1, 1));
        add(MonsterEntities.GOBLIN_SORCERER, onGround(context ->
                context.isSurface()
                        && context.checkMonsterSpawnRules()
        ));
        add(MonsterEntities.MAN_EATER, onGround(context ->
                context.isBelowSurface()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).modifier("common_jungle", List.of(PortTags.Biomes.IS_JUNGLE, PortTags.Biomes.IS_LUSH), 225, 1, 1));
        add(MonsterEntities.HORNET, onGround(context ->
                context.isBelowSurface()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).modifier("common_jungle", List.of(PortTags.Biomes.IS_JUNGLE, PortTags.Biomes.IS_LUSH), 255, 1, 2));
        add(MonsterEntities.DARK_CASTER, onGround(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(context -> context.after(BossEntities.SKELETRON.get()))
                .structure(ModStructures.Keys.DUNGEON, 240, 2, 3));
        add(MonsterEntities.TOMB_CRAWLER, onGround(context ->
                (context.biome(PortTags.Biomes.IS_DESERT) || context.biome(PortTags.Biomes.IS_BADLANDS))
                        && ((context.isBelowSurface() && !context.canSeeSky() && context.checkMonsterSpawnRules())
                        || (!context.isBelowSurface()
                        && context.isSandstorm()
                        && context.canSeeSky()
                        && context.ground(BlockTags.SAND)
                        && context.isSurface()
                        && context.checkMonsterSpawnRules()
                        && context.hasConnectedSand()))
        ).modifier("common_desert", List.of(PortTags.Biomes.IS_DESERT, PortTags.Biomes.IS_BADLANDS), 270, 1, 1));
        add(MonsterEntities.NYMPH, onGround(context ->
                context.isCavern()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).modifier("common_overworld", PortTags.Biomes.IS_OVERWORLD, 3, 1, 1));
        add(MonsterEntities.FIRE_IMP, onGround(context ->
                context.isUnderworld()
                        && context.checkMonsterSpawnRules()
        ).modifier("common_nether_wastes", PortTags.Biomes.IS_NETHER, 13, 1, 1)
                .biome(ModBiomes.ASH_FOREST, MobCategory.MONSTER, 25, 1, 1)
                .biome(ModBiomes.ASH_WASTELAND, MobCategory.MONSTER, 20, 1, 1));
        add(MonsterEntities.HARPY, unrestricted(context ->
                context.isSpace()
                        && context.checkMonsterSpawnRules()
        ).modifier("common_highlevel", PortTags.Biomes.IS_OVERWORLD, 60, 1, 2)
                .custom("space_harpy", 3, 1, 1));
        add(MonsterEntities.DEMON, unrestricted(context ->
                context.isUnderworld()
                        && context.checkMonsterSpawnRules()
        ).modifier("common_nether_wastes", PortTags.Biomes.IS_NETHER, 7, 1, 1)
                .biome(ModBiomes.ASH_FOREST, MobCategory.MONSTER, 10, 1, 1)
                .biome(ModBiomes.ASH_WASTELAND, MobCategory.MONSTER, 15, 1, 1));
        add(MonsterEntities.VOODOO_DEMON, unrestricted(context ->
                context.isUnderworld()
                        && context.checkMonsterSpawnRules()
        ).biome(ModBiomes.ASH_FOREST, MobCategory.MONSTER, 4, 1, 1)
                .biome(ModBiomes.ASH_WASTELAND, MobCategory.MONSTER, 5, 1, 1));
        add(MonsterEntities.ANTLION_SWARMER, unrestricted(context ->
                (context.biome(PortTags.Biomes.IS_DESERT) || context.biome(PortTags.Biomes.IS_BADLANDS))
                        && ((context.isBelowSurface() && !context.canSeeSky() && context.checkMonsterSpawnRules())
                        || (!context.isBelowSurface()
                        && context.isSandstorm()
                        && context.canSeeSky()
                        && context.ground(BlockTags.SAND)
                        && context.isSurface()
                        && context.checkMonsterSpawnRules()
                        && context.hasConnectedSand()))
        ).modifier("common_desert", List.of(PortTags.Biomes.IS_DESERT, PortTags.Biomes.IS_BADLANDS), 750, 1, 1));
        add(MonsterEntities.GIANT_ANTLION_SWARMER, unrestricted(context ->
                (context.biome(PortTags.Biomes.IS_DESERT) || context.biome(PortTags.Biomes.IS_BADLANDS))
                        && ((context.isBelowSurface() && !context.canSeeSky() && context.checkMonsterSpawnRules())
                        || (!context.isBelowSurface()
                        && context.isSandstorm()
                        && context.canSeeSky()
                        && context.ground(BlockTags.SAND)
                        && context.isSurface()
                        && context.checkMonsterSpawnRules()
                        && context.hasConnectedSand()))
        ).modifier("common_desert", List.of(PortTags.Biomes.IS_DESERT, PortTags.Biomes.IS_BADLANDS), 300, 1, 1));
        // TODO 大理石洞穴的美杜莎与装甲步兵共用环境分支。雪地和普通洞穴还需分别核对染料甲虫。
        // 丛林神庙内按飞蛇 1/3、蜥蜴人 2/3 分配，需检测神庙区域和地砖。
        add(MonsterEntities.HOPLITE, onGround(context ->
                context.isCavern()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).structure(ModStructures.Keys.MARBLE_CAVE, ModDynamicBiomes.MARBLE_CAVE, 60, 1, 2));
        add(MonsterEntities.ANTLION, onGround(context ->
                ((context.isBelowSurface() && !context.canSeeSky() && context.isBelowSpace() && context.checkMonsterSpawnRules())
                        || (!context.isBelowSurface()
                        && context.isDay()
                        && context.ground(BlockTags.SAND)
                        && context.isSurface()
                        && context.checkMonsterSpawnRules()))
        ).modifier("common_desert", List.of(PortTags.Biomes.IS_DESERT, PortTags.Biomes.IS_BADLANDS), 60, 1, 1));
        add(MonsterEntities.DESERT_SPIRIT, onGround(context ->
                context.isUndergroundDesert()
                        && (context.biome(ModTags.Biomes.THE_CRIMSON) || context.biome(ModTags.Biomes.THE_CORRUPTION))
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode).modifier("common_desert", List.of(PortTags.Biomes.IS_DESERT, PortTags.Biomes.IS_BADLANDS), 60, 1, 2));
        add(MonsterEntities.WALL_CREEPER, onGround(context ->
                (context.isPreHardmode() || context.chance(1, 20))
                        && context.isCavern()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).structure(ModStructures.Keys.SPIDER_NEST, ModDynamicBiomes.SPIDER_NEST, 70, 1, 2));
        add(MonsterEntities.BLACK_RECLUSE, onGround(context ->
                context.isCavern()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .structure(ModStructures.Keys.SPIDER_NEST, ModDynamicBiomes.SPIDER_NEST, 70, 1, 2));
        add(MonsterEntities.RUNE_WIZARD, onGround(context ->
                context.isCavern()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .modifier("common_forest", ModTags.Biomes.IS_FOREST, 1, 1, 1));
        add(MonsterEntities.WATER_BOLT_MIMIC, unrestricted(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
                        && (WaterBoltMimic.findBookSpace(context.level(), context.pos()) != null)
        ).when(context -> context.after(BossEntities.SKELETRON.get())).structure(ModStructures.Keys.DUNGEON, 15, 1, 1));
        add(MonsterEntities.ANGRY_NIMBUS, unrestricted(context ->
                context.canSeeSky()
                        && !(context.biome(PortTags.Biomes.IS_SNOWY) || context.biome(PortTags.Biomes.IS_ICY))
                        && context.isSurface()
                        && context.checkMonsterSpawnRules()
                        && context.worldLimit(2)
        ).when(context ->
                context.isHardmode()
                        && context.isRaining()
        ).modifier("common_forest", ModTags.Biomes.IS_FOREST, 10, 1, 1));
        add(MonsterEntities.PIRANHA, water(context ->
                context.isBelowSpace()
                        && context.waterDepth(2)
        ).modifier("common_jungle", List.of(PortTags.Biomes.IS_JUNGLE, PortTags.Biomes.IS_LUSH), 40, 2, 3));
        add(MonsterEntities.PINK_JELLYFISH, water(context ->
                context.isSurface()
                        && context.waterDepth(2)
        ).modifier("common_ocean", PortTags.Biomes.IS_OCEAN, 1, 1, 1));
        add(MonsterEntities.ICY_MERMAN, onGround(context ->
                context.isCavern()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .modifier("common_icy", List.of(PortTags.Biomes.IS_SNOWY, PortTags.Biomes.IS_ICY), 30, 1, 1));
        add(MonsterEntities.MOSS_HORNET, onGround(context ->
                context.isBelowSurface()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .modifier("common_jungle", List.of(PortTags.Biomes.IS_JUNGLE, PortTags.Biomes.IS_LUSH), 60, 1, 2));
        add(MonsterEntities.JUNGLE_CREEPER, onGround(context ->
                context.isBelowSurface()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .modifier("common_jungle", List.of(PortTags.Biomes.IS_JUNGLE, PortTags.Biomes.IS_LUSH), 60, 1, 1));
        add(MonsterEntities.RED_DEVIL, unrestricted(context ->
                context.isUnderworld()
                        && context.checkMonsterSpawnRules()
        ).when(context ->
                context.isHardmode()
                        && context.afterMech()
        ).modifier("common_nether_wastes", PortTags.Biomes.IS_NETHER, 10, 1, 1));
        add(MonsterEntities.ICE_ELEMENTAL, onGround(context ->
                ((context.isBelowSurface() && !context.canSeeSky() && context.checkMonsterSpawnRules())
                        || (context.isNight() && context.isSurface() && context.checkMonsterSpawnRules()))
        ).when(SpawnConditions::isHardmode)
                .modifier("common_icy", List.of(PortTags.Biomes.IS_SNOWY, PortTags.Biomes.IS_ICY), 30, 1, 1));
        add(MonsterEntities.ICE_GOLEM, onGround(context ->
                context.canSeeSky()
                        && context.isSurface()
                        && context.checkMobSpawnRules()
                        && context.worldLimit(1)
        ).when(context ->
                context.isHardmode()
                        && context.isBlizzard()
        ).modifier("common_icy", List.of(PortTags.Biomes.IS_SNOWY, PortTags.Biomes.IS_ICY), 15, 1, 1));
        add(MonsterEntities.CORRUPTOR, unrestricted(context ->
                context.isBelowSpace()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .biome(ModBiomes.THE_CORRUPTION, MobCategory.MONSTER, 65, 1, 2)
                .biome(ModBiomes.THE_CORRUPTION_DESERT, MobCategory.MONSTER, 65, 1, 2)
                .biome(ModBiomes.THE_CORRUPTION_TUNDRA, MobCategory.MONSTER, 65, 1, 2));
        // TODO 以下两种武器还需检查深度、特殊种子与蠕虫生成限制。
        // add(MonsterEntities.CRIMSON_AXE, unrestricted(context -> context.biome(ModTags.Biomes.THE_CRIMSON) && context.chance(1, 40) ).when(SpawnConditions::isHardmode));
        // add(MonsterEntities.CURSED_HAMMER, unrestricted(context -> context.biome(ModTags.Biomes.THE_CORRUPTION) && context.chance(1, 40) ).when(SpawnConditions::isHardmode));
        add(MonsterEntities.ENCHANTED_SWORD, unrestricted(context ->
                context.isBelowSpace()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode));
        add(MonsterEntities.SLIMER, unrestricted(context ->
                context.isBelowSpace()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .biome(ModBiomes.THE_CORRUPTION, MobCategory.MONSTER, 35, 1, 1)
                .biome(ModBiomes.THE_CORRUPTION_DESERT, MobCategory.MONSTER, 35, 1, 1)
                .biome(ModBiomes.THE_CORRUPTION_TUNDRA, MobCategory.MONSTER, 35, 1, 1));
        add(MonsterEntities.GASTROPOD, unrestricted(context ->
                context.isSurface()
                        && context.checkMonsterSpawnRules()
        ).when(context ->
                        context.isHardmode()
                                && context.isNight()
                ).biome(ModBiomes.THE_HALLOW, MobCategory.MONSTER, 15, 1, 1)
                .biome(ModBiomes.THE_HALLOW_DESERT, MobCategory.MONSTER, 15, 1, 1)
                .biome(ModBiomes.THE_HALLOW_TUNDRA, MobCategory.MONSTER, 15, 1, 1));
        add(MonsterEntities.PIXIE, onGround(context ->
                context.isSurface()
                        && context.checkMobSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .biome(ModBiomes.THE_HALLOW, MobCategory.MONSTER, 60, 1, 2)
                .biome(ModBiomes.THE_HALLOW_DESERT, MobCategory.MONSTER, 60, 1, 2)
                .biome(ModBiomes.THE_HALLOW_TUNDRA, MobCategory.MONSTER, 60, 1, 2));
        add(MonsterEntities.UNICORN, onGround(context ->
                context.isSurface()
                        && context.checkMobSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .biome(ModBiomes.THE_HALLOW, MobCategory.MONSTER, 35, 1, 2)
                .biome(ModBiomes.THE_HALLOW_DESERT, MobCategory.MONSTER, 35, 1, 2)
                .biome(ModBiomes.THE_HALLOW_TUNDRA, MobCategory.MONSTER, 35, 1, 2));
        add(MonsterEntities.GIANT_TORTOISE, onGround(context ->
                context.isBelowSpace()
                        && context.checkMobSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .modifier("common_jungle", List.of(PortTags.Biomes.IS_JUNGLE, PortTags.Biomes.IS_LUSH), 60, 1, 1));
        add(MonsterEntities.CRIMSLIME, onGround(context ->
                context.isBelowSpace()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .biome(ModBiomes.THE_CRIMSON, MobCategory.MONSTER, 35, 1, 1)
                .biome(ModBiomes.THE_CRIMSON_DESERT, MobCategory.MONSTER, 35, 1, 1)
                .biome(ModBiomes.THE_CRIMSON_TUNDRA, MobCategory.MONSTER, 35, 1, 1));
        add(MonsterEntities.CORRUPT_SLIME, onGround(context ->
                context.isBelowSpace()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .biome(ModBiomes.THE_CORRUPTION, MobCategory.MONSTER, 35, 1, 1)
                .biome(ModBiomes.THE_CORRUPTION_DESERT, MobCategory.MONSTER, 35, 1, 1)
                .biome(ModBiomes.THE_CORRUPTION_TUNDRA, MobCategory.MONSTER, 35, 1, 1));
        add(MonsterEntities.CHAOS_ELEMENTAL, onGround(context ->
                context.isCavern()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .modifier("hallow_monsters", ModTags.Biomes.THE_HALLOW, 20, 1, 1));
        add(MonsterEntities.LUMINOUS_SLIME, onGround(context ->
                context.isCavern()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode)
                .biome(ModBiomes.THE_HALLOW, MobCategory.MONSTER, 35, 1, 1)
                .biome(ModBiomes.THE_HALLOW_DESERT, MobCategory.MONSTER, 35, 1, 1)
                .biome(ModBiomes.THE_HALLOW_TUNDRA, MobCategory.MONSTER, 35, 1, 1));
        add(MonsterEntities.ROCK_GOLEM, onGround(context ->
                context.ground(Blocks.STONE)
                        && !(context.biome(PortTags.Biomes.IS_SNOWY) || context.biome(PortTags.Biomes.IS_ICY))
                        && context.isCavern()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(SpawnConditions::isHardmode).modifier("common_overworld", PortTags.Biomes.IS_OVERWORLD, 3, 1, 1));
        add(MonsterEntities.GIANT_CURSED_SKULL, onGround(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(context ->
                context.isHardmode()
                        && context.after(BossEntities.SKELETRON.get())
                        && context.after(BossEntities.PLANTERA.get())
        ).structure(ModStructures.Keys.DUNGEON, 8, 1, 1));
        add(MonsterEntities.PALADIN, onGround(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
                        && context.worldLimit(1)
        ).when(context ->
                context.isHardmode()
                        && context.after(BossEntities.SKELETRON.get())
                        && context.after(BossEntities.PLANTERA.get())
        ).structure(ModStructures.Keys.DUNGEON, 30, 1, 1));
        add(MonsterEntities.BONE_LEE, onGround(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(context ->
                context.isHardmode()
                        && context.after(BossEntities.SKELETRON.get())
                        && context.after(BossEntities.PLANTERA.get())
        ).structure(ModStructures.Keys.DUNGEON, 80, 1, 1));
        add(MonsterEntities.NECROMANCER, onGround(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
                        && context.worldLimit(1)
        ).when(context ->
                context.isHardmode()
                        && context.after(BossEntities.SKELETRON.get())
                        && context.after(BossEntities.PLANTERA.get())
        ).structure(ModStructures.Keys.DUNGEON, 40, 1, 1));
        add(MonsterEntities.DIABOLIST, onGround(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
                        && context.worldLimit(1)
        ).when(context ->
                context.isHardmode()
                        && context.after(BossEntities.SKELETRON.get())
                        && context.after(BossEntities.PLANTERA.get())
        ).structure(ModStructures.Keys.DUNGEON, 40, 1, 1));
        add(MonsterEntities.RAGGED_CASTER, onGround(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
                        && context.worldLimit(1)
        ).when(context ->
                context.isHardmode()
                        && context.after(BossEntities.SKELETRON.get())
                        && context.after(BossEntities.PLANTERA.get())
        ).structure(ModStructures.Keys.DUNGEON, 40, 1, 1));
        add(MonsterEntities.RUSTY_ARMORED_BONES_AXE, onGround(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(context ->
                context.isHardmode()
                        && context.after(BossEntities.SKELETRON.get())
                        && context.after(BossEntities.PLANTERA.get())
        ).structure(ModStructures.Keys.DUNGEON, 60, 1, 2));
        add(MonsterEntities.RUSTY_ARMORED_BONES_FLAIL, onGround(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(context ->
                context.isHardmode()
                        && context.after(BossEntities.SKELETRON.get())
                        && context.after(BossEntities.PLANTERA.get())
        ).structure(ModStructures.Keys.DUNGEON, 60, 1, 2));
        add(MonsterEntities.RUSTY_ARMORED_BONES_SWORD, onGround(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(context ->
                context.isHardmode()
                        && context.after(BossEntities.SKELETRON.get())
                        && context.after(BossEntities.PLANTERA.get())
        ).structure(ModStructures.Keys.DUNGEON, 60, 1, 2));
        add(MonsterEntities.RUSTY_ARMORED_BONES_SWORD_NO_ARMOR, onGround(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(context ->
                context.isHardmode()
                        && context.after(BossEntities.SKELETRON.get())
                        && context.after(BossEntities.PLANTERA.get())
        ).structure(ModStructures.Keys.DUNGEON, 60, 1, 2));
        add(MonsterEntities.BLUE_ARMORED_BONES, onGround(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(context ->
                context.isHardmode()
                        && context.after(BossEntities.SKELETRON.get())
                        && context.after(BossEntities.PLANTERA.get())
        ).structure(ModStructures.Keys.DUNGEON, 60, 1, 2));
        add(MonsterEntities.BLUE_ARMORED_BONES_MACE, onGround(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(context ->
                context.isHardmode()
                        && context.after(BossEntities.SKELETRON.get())
                        && context.after(BossEntities.PLANTERA.get())
        ).structure(ModStructures.Keys.DUNGEON, 60, 1, 2));
        add(MonsterEntities.BLUE_ARMORED_BONES_NO_PANTS, onGround(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(context ->
                context.isHardmode()
                        && context.after(BossEntities.SKELETRON.get())
                        && context.after(BossEntities.PLANTERA.get())
        ).structure(ModStructures.Keys.DUNGEON, 60, 1, 2));
        add(MonsterEntities.BLUE_ARMORED_BONES_SWORD, onGround(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(context ->
                context.isHardmode()
                        && context.after(BossEntities.SKELETRON.get())
                        && context.after(BossEntities.PLANTERA.get())
        ).structure(ModStructures.Keys.DUNGEON, 60, 1, 2));
        add(MonsterEntities.HELL_ARMORED_BONES, onGround(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(context ->
                context.isHardmode()
                        && context.after(BossEntities.SKELETRON.get())
                        && context.after(BossEntities.PLANTERA.get())
        ).structure(ModStructures.Keys.DUNGEON, 60, 1, 2));
        add(MonsterEntities.HELL_ARMORED_BONES_SPIKE_SHIELD, onGround(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(context ->
                context.isHardmode()
                        && context.after(BossEntities.SKELETRON.get())
                        && context.after(BossEntities.PLANTERA.get())
        ).structure(ModStructures.Keys.DUNGEON, 60, 1, 2));
        add(MonsterEntities.HELL_ARMORED_BONES_MACE, onGround(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(context ->
                context.isHardmode()
                        && context.after(BossEntities.SKELETRON.get())
                        && context.after(BossEntities.PLANTERA.get())
        ).structure(ModStructures.Keys.DUNGEON, 60, 1, 2));
        add(MonsterEntities.HELL_ARMORED_BONES_SWORD, onGround(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(context ->
                context.isHardmode()
                        && context.after(BossEntities.SKELETRON.get())
                        && context.after(BossEntities.PLANTERA.get())
        ).structure(ModStructures.Keys.DUNGEON, 60, 1, 2));
        add(MonsterEntities.RAGGED_CASTER_OPEN_COAT, onGround(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
                        && context.worldLimit(1)
        ).when(context ->
                context.isHardmode()
                        && context.after(BossEntities.SKELETRON.get())
                        && context.after(BossEntities.PLANTERA.get())
        ).structure(ModStructures.Keys.DUNGEON, 40, 1, 1));
        add(MonsterEntities.NECROMANCER_ARMORED, onGround(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
                        && context.worldLimit(1)
        ).when(context ->
                context.isHardmode()
                        && context.after(BossEntities.SKELETRON.get())
                        && context.after(BossEntities.PLANTERA.get())
        ).structure(ModStructures.Keys.DUNGEON, 40, 1, 1));
        add(MonsterEntities.DIABOLIST_WHITE, onGround(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
                        && context.worldLimit(1)
        ).when(context ->
                context.isHardmode()
                        && context.after(BossEntities.SKELETRON.get())
                        && context.after(BossEntities.PLANTERA.get())
        ).structure(ModStructures.Keys.DUNGEON, 40, 1, 1));
        add(MonsterEntities.SKELETON_SNIPER, onGround(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(context ->
                context.isHardmode()
                        && context.after(BossEntities.SKELETRON.get())
                        && context.after(BossEntities.PLANTERA.get())
        ).structure(ModStructures.Keys.DUNGEON, 20, 1, 1));
        add(MonsterEntities.TACTICAL_SKELETON, onGround(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(context ->
                context.isHardmode()
                        && context.after(BossEntities.SKELETRON.get())
                        && context.after(BossEntities.PLANTERA.get())
        ).structure(ModStructures.Keys.DUNGEON, 20, 1, 1));
        add(MonsterEntities.SKELETON_COMMANDO, onGround(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
        ).when(context ->
                context.isHardmode()
                        && context.after(BossEntities.SKELETRON.get())
                        && context.after(BossEntities.PLANTERA.get())
        ).structure(ModStructures.Keys.DUNGEON, 20, 1, 1));
        add(MonsterEntities.LIBRARIAN_SKELETON, onGround(context ->
                context.isDungeonDepth()
                        && !context.canSeeSky()
                        && context.checkMonsterSpawnRules()
                        && (LibrarianSkeleton.findBookSpace(context.level(), context.pos(), true) != null)
        ).when(context -> context.after(BossEntities.SKELETRON.get()))
                .structure(ModStructures.Keys.DUNGEON, 40, 1, 1));
        add(MonsterEntities.POSSESSED_ARMOR, onGround(context ->
                context.checkMonsterSpawnRules()
                        && (context.isUnderground() || (context.isSurface() && context.isNight()))
                        && context.hasClearColumn()
        ).when(SpawnConditions::isHardmode)
                .modifier("common_forest", ModTags.Biomes.IS_FOREST, 65, 1, 2));
        add(MonsterEntities.WRAITH, onGround(context ->
                context.isSurface()
                        && context.checkMonsterSpawnRules()
                        && (context.moon(MoonPhase.NEW_MOON) || context.chance(1, 4))
        ).when(context ->
                context.isHardmode()
                        && context.isNight()
        ).modifier("common_forest", ModTags.Biomes.IS_FOREST, 65, 1, 2));
        add(MonsterEntities.BLOOD_JELLY, water(context ->
                context.biome(ModTags.Biomes.THE_CRIMSON)
                        && context.isBelowSpace()
                        && context.waterDepth(2)
        ).when(SpawnConditions::isHardmode)
                .modifier("common_overworld", PortTags.Biomes.IS_OVERWORLD, 20, 1, 2));
        add(MonsterEntities.FUNGO_FISH, water(context ->
                context.ground(NatureBlocks.MUSHROOM_GRASS_BLOCK.get())
                        && context.isBelowSpace()
                        && context.waterDepth(2)
        ).when(SpawnConditions::isHardmode)
                .modifier("common_overworld", PortTags.Biomes.IS_OVERWORLD, 20, 1, 2));
        add(MonsterEntities.CORRUPT_GOLDFISH, water(context ->
                context.biome(ModTags.Biomes.THE_CORRUPTION)
                        && context.isBelowSpace()
                        && context.waterDepth(2)
        ).modifier("common_overworld", PortTags.Biomes.IS_OVERWORLD, 20, 1, 2));
        add(MonsterEntities.VICIOUS_GOLDFISH, water(context ->
                context.biome(ModTags.Biomes.THE_CRIMSON)
                        && context.isBelowSpace()
                        && context.waterDepth(2)
        ).modifier("common_overworld", PortTags.Biomes.IS_OVERWORLD, 20, 1, 2));
        add(MonsterEntities.ARAPAIMA, water(context ->
                context.isBelowSpace()
                        && context.waterDepth(2)
        ).when(SpawnConditions::isHardmode)
                .modifier("common_jungle", List.of(PortTags.Biomes.IS_JUNGLE, PortTags.Biomes.IS_LUSH), 40, 2, 3));
        add(MonsterEntities.BLOOD_FEEDER, water(context ->
                context.isBelowSpace()
                        && context.waterDepth(2)
        ).when(SpawnConditions::isHardmode)
                .biome(ModBiomes.THE_CRIMSON, MobCategory.MONSTER, 30, 1, 2)
                .biome(ModBiomes.THE_CRIMSON_DESERT, MobCategory.MONSTER, 30, 1, 2)
                .biome(ModBiomes.THE_CRIMSON_TUNDRA, MobCategory.MONSTER, 30, 1, 2));
        // TODO 1.20.1 尚未注册倒立末影人和天花板放置类型。
    }

    /// 每种实体只向 PortLib 注册一次，直接调用放置检查时也要验证前置条件。
    public void register(PortRegisterSpawnPlacementsEvent event) {
        for (Entry entry : entries.values()) {
            event.register(entry.type, entry.placement, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    (type, level, reason, pos, random) -> entry.check(new SpawnConditions(type, level, reason, pos, random)),
                    PortRegisterSpawnPlacementsEvent.Operation.REPLACE);
        }
    }

    /// 在原版抽选前排除未解锁的生物，保留其余生成项的对象身份。
    public void select(PortLevelEvent.PotentialSpawns event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        BlockPos pos = event.getPos();
        var list = event.getSpawnerDataList();
        for (int i = list.size() - 1; i >= 0; i--) {
            SpawnerData data = list.get(i);
            if (!allowed(data, level, pos)) event.removeSpawnerData(data);
        }
        if (event.getMobCategory() == MobCategory.MONSTER && level.getChunkSource().getGenerator() instanceof Skyblock.Generator) {
            for (SpawnerData data : pools.getOrDefault("skyblock", List.of())) {
                if (allowed(data, level, pos)) event.addSpawnerData(data);
            }
        }
        if (
                level.dimension() != OverworldUtils.dimension()
                        || event.getMobCategory() != MobCategory.MONSTER && event.getMobCategory() != MobCategory.CREATURE
        ) {
            return;
        }
        var environment = ModDynamicBiomes.sample(level, pos);
        for (var entry : biomes.entrySet()) {
            var candidates = entry.getValue().get(event.getMobCategory());
            if (
                    candidates != null && !environment.biome().is(entry.getKey())
                            && environment.matches(entry.getKey())
            ) {
                supplement(event, level, pos, candidates);
            }
        }
        for (Modifier modifier : modifiers.values()) {
            if (modifier.extendsPool(environment)) {
                supplement(event, level, pos, modifier.spawns);
            }
        }
        for (var entry : environments.getOrDefault(event.getMobCategory(), Map.of()).entrySet()) {
            if (environment.is(entry.getKey())) {
                supplement(event, level, pos, entry.getValue());
            }
        }
    }

    /// 按玩家位置筛选自定义生成池，实际落点仍需通过放置检查。
    public WeightedRandomList<SpawnerData> custom(ServerLevel level, BlockPos pos, String pool) {
        List<SpawnerData> result = new ArrayList<>();
        for (SpawnerData data : pools.getOrDefault(pool, List.of())) {
            if (allowed(data, level, pos)) result.add(data);
        }
        return WeightedRandomList.create(result);
    }

    /// 同名修改器共享群系选择范围。
    public void biomeModifiers(BootstapContext<BiomeModifier> context) {
        var lookup = context.lookup(Registries.BIOME);
        modifiers.forEach((id, modifier) -> {
            HolderSet<Biome> targets;
            if (modifier.biome != null) {
                targets = HolderSet.direct(lookup.getOrThrow(modifier.biome));
            } else if (modifier.tags.size() == 1) {
                targets = lookup.getOrThrow(modifier.tags.get(0));
            } else {
                targets = new OrHolderSet<>(modifier.tags.stream().<HolderSet<Biome>>map(lookup::getOrThrow).toList());
            }
            context.register(Confluence.asResourceKey(ForgeRegistries.Keys.BIOME_MODIFIERS, "mob_spawner/" + id),
                    new ForgeBiomeModifiers.AddSpawnsBiomeModifier(targets, modifier.spawns));
        });
    }

    /// 构建自定义群系的初始生成表。
    public MobSpawnSettings biomeSpawns(ResourceKey<Biome> key) {
        var categories = biomes.get(key);
        if (categories == null) {
            return MobSpawnSettings.EMPTY;
        }
        var builder = new MobSpawnSettings.Builder();
        categories.forEach((category, candidates) -> candidates.forEach(data -> builder.addSpawn(category, data)));
        return builder.build();
    }

    /// 指定结构的怪物生成覆盖表。
    public List<SpawnerData> structureSpawns(ResourceKey<Structure> key) {
        return structures.getOrDefault(key, List.of());
    }

    /// 仅补入已有注册的汇流候选。天然群系、空岛或其他重叠环境已经提供的实体不再叠加权重。
    private void supplement(PortLevelEvent.PotentialSpawns event, ServerLevel level, BlockPos pos, List<SpawnerData> candidates) {
        candidatesLoop:
        for (SpawnerData candidate : candidates) {
            if (candidate.type.getCategory() != event.getMobCategory()) {
                continue;
            }
            for (SpawnerData existing : event.getSpawnerDataList()) {
                if (existing.type == candidate.type) {
                    continue candidatesLoop;
                }
            }
            if (allowed(candidate, level, pos)) {
                event.addSpawnerData(candidate);
            }
        }
    }

    private boolean allowed(SpawnerData data, ServerLevel level, BlockPos pos) {
        Entry entry = entries.get(data.type);
        return entry == null || entry.when == null || entry.when.test(new SpawnConditions(entry.type, level, MobSpawnType.NATURAL, pos, level.random));
    }

    /// 绑定实体并按声明顺序写入各个生成来源。
    ///
    /// @param holder  提供待注册生物的实体类型
    /// @param builder 该生物的放置条件、抽选条件和生成来源
    private void add(Supplier<? extends EntityType<? extends Mob>> holder, Builder builder) {
        var type = holder.get();
        var entry = new Entry(type, builder.placement, builder.condition, builder.when);
        if (entries.putIfAbsent(type, entry) != null)
            throw new IllegalStateException("Duplicate spawn placement for " + type);
        for (var source : builder.sources) source.accept(type);
    }

    /// 按原版地面放置规则检查落脚点，再检查传入的生成条件。
    ///
    /// @param condition 在实际生成位置执行的检查，返回 true 时允许生成
    private Builder onGround(Predicate<SpawnConditions> condition) {
        return new Builder(PortSpawnPlacementTypes.ON_GROUND, condition);
    }

    /// 依赖实时天气、昼夜或附近生物数量的地面小动物不参与新区块的初始种群生成。
    private Builder onGroundAfterGeneration(Predicate<SpawnConditions> condition) {
        return onGround(context -> context.reason() != MobSpawnType.CHUNK_GENERATION && condition.test(context));
    }

    /// 使用原版水中放置规则，水深等额外条件由调用方指定。
    ///
    /// @param condition 在实际生成位置执行的检查，返回 true 时允许生成
    private Builder water(Predicate<SpawnConditions> condition) {
        return new Builder(PortSpawnPlacementTypes.IN_WATER, condition);
    }

    /// 跳过原版放置类型限制，仍需满足传入的生成条件。
    ///
    /// @param condition 在实际生成位置执行的检查，返回 true 时允许生成
    private Builder unrestricted(Predicate<SpawnConditions> condition) {
        return new Builder(PortSpawnPlacementTypes.NO_RESTRICTIONS, condition);
    }

    private record Entry(EntityType<? extends Mob> type, PortSpawnPlacementType placement,
                         Predicate<SpawnConditions> condition, Predicate<SpawnConditions> when) {
        private boolean check(SpawnConditions context) {
            return (when == null || when.test(context)) && condition.test(context);
        }
    }

    private record Modifier(List<TagKey<Biome>> tags, @Nullable ResourceKey<Biome> biome,
                            List<SpawnerData> spawns) {
        private boolean extendsPool(ModDynamicBiomes.Sample environment) {
            if (biome != null) {
                return !environment.biome().is(biome) && environment.matches(biome);
            }
            for (var tag : tags) {
                if (environment.biome().is(tag)) {
                    return false;
                }
            }
            for (var tag : tags) {
                if (environment.matches(tag)) return true;
            }
            return false;
        }
    }

    /// 同一生物的所有生成来源共用放置条件和抽选条件。
    private final class Builder {
        private final PortSpawnPlacementType placement;
        private final Predicate<SpawnConditions> condition;
        private final List<Consumer<EntityType<? extends Mob>>> sources = new ArrayList<>();
        private Predicate<SpawnConditions> when;

        /// 指定放置类型和落点条件。未追加来源时只注册放置检查。
        ///
        /// @param placement 原版或自定义的放置类型，决定落点的空间检查方式
        /// @param condition 在实际生成位置执行的检查，返回 true 时允许生成
        private Builder(PortSpawnPlacementType placement, Predicate<SpawnConditions> condition) {
            this.placement = placement;
            this.condition = condition;
        }

        /// 抽选前过滤，落点检查时复核。只使用不消耗随机数的条件。
        ///
        /// @param predicate 抽选前和实际放置时都要满足的条件，多次调用时取交集
        private Builder when(Predicate<SpawnConditions> predicate) {
            when = when == null ? predicate : when.and(predicate);
            return this;
        }

        /// 向带指定标签的群系追加生成项。
        ///
        /// @param id     群系修改器的资源路径后缀，同名条目合并到 mob_spawner/ 下的同一文件
        /// @param tag    目标群系必须具有的标签
        /// @param weight 在同一生成池中参与抽选的相对权重
        /// @param min    每组计划生成数量的下限，含该值
        /// @param max    每组计划生成数量的上限，含该值
        private Builder modifier(String id, TagKey<Biome> tag, int weight, int min, int max) {
            return modifier(id, List.of(tag), weight, min, max);
        }

        /// 匹配任一标签即可，同一群系只追加一次。
        ///
        /// @param id     群系修改器的资源路径后缀，同名条目合并到 mob_spawner/ 下的同一文件
        /// @param tags   目标群系满足其中任一标签即可
        /// @param weight 在同一生成池中参与抽选的相对权重
        /// @param min    每组计划生成数量的下限，含该值
        /// @param max    每组计划生成数量的上限，含该值
        private Builder modifier(String id, List<TagKey<Biome>> tags, int weight, int min, int max) {
            return modifier(id, tags, null, weight, min, max);
        }

        /// 通过修改器向单个群系追加生成项。
        ///
        /// @param id     群系修改器的资源路径后缀，同名条目合并到 mob_spawner/ 下的同一文件
        /// @param biome  目标群系的注册键
        /// @param weight 在同一生成池中参与抽选的相对权重
        /// @param min    每组计划生成数量的下限，含该值
        /// @param max    每组计划生成数量的上限，含该值
        private Builder modifier(String id, ResourceKey<Biome> biome, int weight, int min, int max) {
            return modifier(id, List.of(), biome, weight, min, max);
        }

        /// 合并同名修改器，拒绝选择范围冲突和重复实体。
        ///
        /// @param id     群系修改器的资源路径后缀，同名条目合并到 mob_spawner/ 下的同一文件
        /// @param tags   按标签匹配的群系范围，指定单个群系时传空列表
        /// @param biome  单个目标群系的注册键，按标签匹配时传 null
        /// @param weight 在同一生成池中参与抽选的相对权重
        /// @param min    每组计划生成数量的下限，含该值
        /// @param max    每组计划生成数量的上限，含该值
        private Builder modifier(String id, List<TagKey<Biome>> tags, @Nullable ResourceKey<Biome> biome, int weight, int min, int max) {
            sources.add(type -> {
                Modifier modifier = modifiers.computeIfAbsent(id, key -> new Modifier(tags, biome, new ArrayList<>()));
                if (!modifier.tags.equals(tags) || modifier.biome != biome)
                    throw new IllegalStateException("Inconsistent biome selector for " + id);
                if (modifier.spawns.stream().anyMatch(data -> data.type == type))
                    throw new IllegalStateException("Duplicate spawn in " + id);
                modifier.spawns.add(new SpawnerData(type, weight, min, max));
            });
            return this;
        }

        /// 写入自定义群系的指定生物分类。
        ///
        /// @param biome    目标群系的注册键
        /// @param category 决定生成池和数量限制的生物分类
        /// @param weight   在同一生成池中参与抽选的相对权重
        /// @param min      每组计划生成数量的下限，含该值
        /// @param max      每组计划生成数量的上限，含该值
        private Builder biome(ResourceKey<Biome> biome, MobCategory category, int weight, int min, int max) {
            sources.add(type -> biomes.computeIfAbsent(biome, key -> new EnumMap<>(MobCategory.class))
                    .computeIfAbsent(category, key -> new ObjectArrayList<>())
                    .add(new SpawnerData(type, weight, min, max)));
            return this;
        }

        /// 加入指定结构的怪物生成覆盖表。
        ///
        /// @param key    使用此怪物生成覆盖表的结构注册键
        /// @param weight 在同一生成池中参与抽选的相对权重
        /// @param min    每组计划生成数量的下限，含该值
        /// @param max    每组计划生成数量的上限，含该值
        private Builder structure(ResourceKey<Structure> key, int weight, int min, int max) {
            return structure(key, null, weight, min, max);
        }

        /// 结构和人工环境复用同一条生成项。未关联环境时只在结构内生成。
        private Builder structure(ResourceKey<Structure> key, @Nullable MiniBiomeType environment, int weight, int min, int max) {
            sources.add(type -> {
                SpawnerData data = new SpawnerData(type, weight, min, max);
                structures.computeIfAbsent(key, ignored -> new ObjectArrayList<>()).add(data);
                if (environment != null) {
                    environments.computeIfAbsent(type.getCategory(), ignored -> new Reference2ObjectLinkedOpenHashMap<>())
                            .computeIfAbsent(environment, ignored -> new ObjectArrayList<>()).add(data);
                }
            });
            return this;
        }

        /// 加入自定义生成池，由对应生成器决定何时抽取。
        ///
        /// @param name   自定义生成器读取的生成池名称
        /// @param weight 在同一生成池中参与抽选的相对权重
        /// @param min    每组计划生成数量的下限，含该值
        /// @param max    每组计划生成数量的上限，含该值
        private Builder custom(String name, int weight, int min, int max) {
            sources.add(type -> pools.computeIfAbsent(name, key -> new ArrayList<>()).add(new SpawnerData(type, weight, min, max)));
            return this;
        }
    }
}
