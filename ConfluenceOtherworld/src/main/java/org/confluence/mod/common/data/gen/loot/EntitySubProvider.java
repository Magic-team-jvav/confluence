package org.confluence.mod.common.data.gen.loot;

import net.minecraft.advancements.critereon.*;
import net.minecraft.data.loot.EntityLootSubProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.AlternativesEntry;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer;
import net.minecraft.world.level.storage.loot.entries.LootTableReference;
import net.minecraft.world.level.storage.loot.functions.*;
import net.minecraft.world.level.storage.loot.predicates.*;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.minecraftforge.registries.RegistryObject;
import org.confluence.mod.common.data.GamePhase;
import org.confluence.mod.common.init.ModLootTables;
import org.confluence.mod.common.init.ModSecretSeeds;
import org.confluence.mod.common.init.block.DecorativeBlocks;
import org.confluence.mod.common.init.block.FunctionalBlocks;
import org.confluence.mod.common.init.block.ModBlocks;
import org.confluence.mod.common.init.block.NatureBlocks;
import org.confluence.mod.common.init.entity.*;
import org.confluence.mod.common.init.item.*;
import org.confluence.mod.common.item.soulcerer.SoulBooks;
import org.confluence.mod.common.loot.*;
import org.confluence.mod.mixin.data.loot.EntityLootSubProviderAccessor;
import org.confluence.terra_curio.common.init.TCItems;
import org.mesdag.portlib.diff.IPortItemStack;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.confluence.mod.common.init.item.MaterialItems.RAW_DEMONITE;
import static org.confluence.mod.common.init.item.MaterialItems.SHADOW_SCALE;

public final class EntitySubProvider extends EntityLootSubProvider {
    public EntitySubProvider() {
        super(FeatureFlags.REGISTRY.allFlags());
    }

    @Override
    public void generate() {
        DateLootItemCondition.Builder halloweens = DateLootItemCondition.builder().from(Calendar.OCTOBER, 10).to(Calendar.NOVEMBER, 1);
        DateLootItemCondition.Builder christmas = DateLootItemCondition.builder().from(Calendar.DECEMBER, 15).to(Calendar.DECEMBER, 31);
        LootItemConditionalFunction.Builder<?> random0To1 = LootingEnchantFunction.lootingMultiplier(UniformGenerator.between(0.0F, 1.0F));
        LootItemConditionalFunction.Builder<?> random3To4 = LootingEnchantFunction.lootingMultiplier(UniformGenerator.between(3.0F, 4.0F));
        AlternativesEntry.Builder hearts = AlternativesEntry.alternatives(
                LootItem.lootTableItem(ModItems.HEART).when(AllOfCondition.allOf(halloweens, christmas).invert()),
                LootItem.lootTableItem(ModItems.CANDY_APPLE).when(halloweens),
                LootItem.lootTableItem(ModItems.CANDY_CANE).when(christmas)
        );
        GamePhaseLootItemCondition.Builder afterSkeletronBehindWallOfFlesh = GamePhaseLootItemCondition.builder().from(GamePhase.AFTER_SKELETRON).to(GamePhase.WALL_OF_FLESH, false);
        GamePhaseLootItemCondition.Builder beforeSkeletronBehindWallOfFlesh = GamePhaseLootItemCondition.builder().from(GamePhase.BEFORE_SKELETRON, true).to(GamePhase.WALL_OF_FLESH, false);
        LootItemConditionalFunction.Builder<?> count1To2 = SetItemCountFunction.setCount(UniformGenerator.between(1, 2));
        LootItemConditionalFunction.Builder<?> count2To5 = SetItemCountFunction.setCount(UniformGenerator.between(2, 5));
        LootItemConditionalFunction.Builder<?> count2To6 = SetItemCountFunction.setCount(UniformGenerator.between(2, 6));

        LootPoolSingletonContainer.Builder<?> boneWeight2 = LootItem.lootTableItem(Items.BONE).setWeight(2);

        add(BossEntities.EATER_OF_WORLDS.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(PercentageLootEntry.independent(false, PercentageLootEntry.rule(25, hearts))))
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(50, LootItem.lootTableItem(RAW_DEMONITE).apply(count2To5).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(50, LootItem.lootTableItem(SHADOW_SCALE).apply(count1To2).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                )
        );
        add(BossEntities.THE_DESTROYER_PROBE.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(PercentageLootEntry.independent(false, PercentageLootEntry.rule(50, hearts))))
        );
        add(BossEntities.LUNATIC_CULTIST_CLONE.get(), LootTable.lootTable());
        // 鬼魂：44% 概率掉落引渡者
        add(MonsterEntities.GHOST.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(SoulItems.SOUL_SKILL_BOOK)
                                .when(LootItemRandomChanceCondition.randomChance(0.44F))
                                .apply(BindSoulSkillFunction.bind(SoulBooks.PSYCHOPOMP)))
                )
        );
        add(MonsterEntities.VISUAL_NEURON.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(PercentageLootEntry.independent(false, PercentageLootEntry.rule(50, hearts))))
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(50, LootItem.lootTableItem(MaterialItems.RAW_CRIMTANE).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(50, LootItem.lootTableItem(MaterialItems.TISSUE_SAMPLE).apply(count2To5).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                )
        );
        add(MonsterEntities.GOBLIN_SCOUT.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(MaterialItems.TATTERED_CLOTH).apply(count1To2)).apply(random0To1)
                )
        );
        // 沙漠幽魂 缺少未加入物品：沙漠幽魂灯(Desert Spirit Lamp, 2.5%)、神灯诅咒(Djinn's Curse, 3.25%)、生命吞噬者(Eater Of Life, 0.67%)；物品齐备后再建表
        add(MonsterEntities.WALL_CREEPER.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(FoodItems.FRIED_EGG).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.03333333333333333F))))
        );
        // 黑隐士 缺少未加入物品：毒刺法杖(Poison Staff, 2.5%)
        add(MonsterEntities.BLACK_RECLUSE.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(MaterialItems.SPIDER_FANG).apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 3))))
                        .when(() -> new DifficultyChanceLootItemCondition(0.5F, 0.9F)))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(FoodItems.FRIED_EGG).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.03333333333333333F))))
        );
        // 蚁狮 掉落物已齐全（蚁狮上颚、芭菲）
        add(MonsterEntities.ANTLION.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 3, LootItem.lootTableItem(MaterialItems.ANTLION_MANDIBLE).apply(count1To2).apply(LootingBonusCountFunction.lootingBonusCount()))
                        )))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(FoodItems.BANANA_SPLIT).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.02F))))
        );
        add(MonsterEntities.ANTLION_LARVA.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 6, LootItem.lootTableItem(MaterialItems.ANTLION_MANDIBLE).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))));
        add(MonsterEntities.ANTLION_CHARGER.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 3, LootItem.lootTableItem(MaterialItems.ANTLION_MANDIBLE).apply(count1To2).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                )
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(FoodItems.BANANA_SPLIT).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.02F))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(SwordItems.MANDIBLE_BLADE).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.02F))))
        );
        add(MonsterEntities.ANTLION_SWARMER.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 3, LootItem.lootTableItem(MaterialItems.ANTLION_MANDIBLE).apply(count1To2))
                        )).apply(random0To1)
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(2, LootItem.lootTableItem(FoodItems.BANANA_SPLIT))
                        )).apply(random0To1)
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(2, LootItem.lootTableItem(SwordItems.MANDIBLE_BLADE))
                        ))
                )
        );
        add(MonsterEntities.GIANT_ANTLION_SWARMER.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 3, LootItem.lootTableItem(MaterialItems.ANTLION_MANDIBLE).apply(count1To2).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(2, LootItem.lootTableItem(FoodItems.BANANA_SPLIT))
                        )).apply(random0To1)
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(2, LootItem.lootTableItem(SwordItems.MANDIBLE_BLADE))
                        ))
                )
        );
        add(MonsterEntities.ANGER_BONES.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(ConsumableItems.DUNGEON_DEMON_BONE).apply(count2To6).apply(random0To1).setWeight(97))
                        .add(LootItem.lootTableItem(ToolItems.GOLDEN_DUNGEON_KEY).setWeight(2))
                        .add(LootItem.lootTableItem(TCItems.TALLY_COUNTER))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(AccessoryItems.CLOTHIER_VOODOO_DOLL).when(LootingScaledChanceLootItemCondition.lootingScaledChance(1F / 300)))
                )
                .withPool(LootPool.lootPool()
                        .add(boneWeight2).apply(count1To2).apply(random0To1)
                )
        );
        add(MonsterEntities.BIG_ANGER_BONES.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(ConsumableItems.DUNGEON_DEMON_BONE).apply(count2To6).apply(random0To1).setWeight(97))
                        .add(LootItem.lootTableItem(ToolItems.GOLDEN_DUNGEON_KEY).setWeight(2))
                        .add(LootItem.lootTableItem(TCItems.TALLY_COUNTER))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(AccessoryItems.CLOTHIER_VOODOO_DOLL).when(LootingScaledChanceLootItemCondition.lootingScaledChance(1F / 300)))
                )
                .withPool(LootPool.lootPool()
                        .add(boneWeight2).apply(count1To2).apply(random0To1)
                )
        );
        add(MonsterEntities.BIG_BONES.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(ConsumableItems.DUNGEON_DEMON_BONE).apply(count2To6).apply(random0To1).setWeight(97))
                        .add(LootItem.lootTableItem(ToolItems.GOLDEN_DUNGEON_KEY).setWeight(2))
                        .add(LootItem.lootTableItem(TCItems.TALLY_COUNTER))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(AccessoryItems.CLOTHIER_VOODOO_DOLL).when(LootingScaledChanceLootItemCondition.lootingScaledChance(1F / 300)))
                )
                .withPool(LootPool.lootPool()
                        .add(boneWeight2).apply(count1To2).apply(random0To1)
                )
        );
        add(MonsterEntities.BIG_HELMET_ANGER_BONES.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(ConsumableItems.DUNGEON_DEMON_BONE).apply(count2To6).apply(random0To1).setWeight(97))
                        .add(LootItem.lootTableItem(ToolItems.GOLDEN_DUNGEON_KEY).setWeight(2))
                        .add(LootItem.lootTableItem(TCItems.TALLY_COUNTER))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(AccessoryItems.CLOTHIER_VOODOO_DOLL).when(LootingScaledChanceLootItemCondition.lootingScaledChance(1F / 300)))
                )
                .withPool(LootPool.lootPool()
                        .add(boneWeight2).apply(count1To2).apply(random0To1)
                )
        );
        add(MonsterEntities.BIG_MUSCLE_ANGER_BONES.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(ConsumableItems.DUNGEON_DEMON_BONE).apply(count2To6).apply(random0To1).setWeight(97))
                        .add(LootItem.lootTableItem(ToolItems.GOLDEN_DUNGEON_KEY).setWeight(2))
                        .add(LootItem.lootTableItem(TCItems.TALLY_COUNTER))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(AccessoryItems.CLOTHIER_VOODOO_DOLL).when(LootingScaledChanceLootItemCondition.lootingScaledChance(1F / 300)))
                )
                .withPool(LootPool.lootPool()
                        .add(boneWeight2).apply(count1To2).apply(random0To1)
                )
        );
        add(MonsterEntities.SHORT_BONES.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(ConsumableItems.DUNGEON_DEMON_BONE).apply(count2To6).apply(random0To1).setWeight(97))
                        .add(LootItem.lootTableItem(ToolItems.GOLDEN_DUNGEON_KEY).setWeight(2))
                        .add(LootItem.lootTableItem(TCItems.TALLY_COUNTER))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(AccessoryItems.CLOTHIER_VOODOO_DOLL).when(LootingScaledChanceLootItemCondition.lootingScaledChance(1F / 300)))
                )
                .withPool(LootPool.lootPool()
                        .add(boneWeight2).apply(count1To2).apply(random0To1)
                )
        );
        // 水矢怪 掉落物已齐全（水矢）
        add(MonsterEntities.WATER_BOLT_MIMIC.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(ManaWeaponItems.WATER_BOLT).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.025F))))
        );
        add(MonsterEntities.DARK_CASTER.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(ConsumableItems.DUNGEON_DEMON_BONE).apply(count2To6).apply(random0To1).setWeight(97))
                        .add(LootItem.lootTableItem(ToolItems.GOLDEN_DUNGEON_KEY).setWeight(2))
                        .add(LootItem.lootTableItem(TCItems.TALLY_COUNTER))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(AccessoryItems.CLOTHIER_VOODOO_DOLL).when(LootingScaledChanceLootItemCondition.lootingScaledChance(1F / 300)))
                )
                .withPool(LootPool.lootPool()
                        .add(boneWeight2).apply(count1To2).apply(random0To1)
                )
        );
        add(MonsterEntities.CURSED_SKULL.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(ConsumableItems.DUNGEON_DEMON_BONE).apply(count2To6).apply(random0To1).setWeight(97))
                        .add(LootItem.lootTableItem(ToolItems.GOLDEN_DUNGEON_KEY).setWeight(2))
                        .add(LootItem.lootTableItem(TCItems.TALLY_COUNTER))
                )
                .withPool(LootPool.lootPool()
                        .add(boneWeight2).apply(count1To2).apply(random0To1)
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(AccessoryItems.NAZAR)).when(() -> new DifficultyChanceLootItemCondition(1 / 100F, 1.99F / 100F))
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 70, LootItem.lootTableItem(FoodItems.CREAM_SODA))
                        )).apply(random0To1)
                )
        );
        add(MonsterEntities.BLOOD_CRAWLER.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 * 33 / 99, LootItem.lootTableItem(MaterialItems.VERTEBRA).setWeight(33).setQuality(1))
                        )).apply(random0To1)
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(SwordItems.TENTACLE_MACE).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.0019F)).setQuality(1))
                )
        );
        // 从原版僵尸/骷髅转换来的独立类型：沿用原版基础掉落（腐肉 / 骨头+箭）。
        add(MonsterEntities.RAINCOAT_ZOMBIE.get(), LootTable.lootTable().withPool(LootPool.lootPool().setRolls(UniformGenerator.between(0.0F, 2.0F)).add(LootItem.lootTableItem(Items.ROTTEN_FLESH))));
        add(MonsterEntities.FROZEN_ZOMBIE.get(), LootTable.lootTable().withPool(LootPool.lootPool().setRolls(UniformGenerator.between(0.0F, 2.0F)).add(LootItem.lootTableItem(Items.ROTTEN_FLESH))));
        add(MonsterEntities.PINK_FROZEN_ZOMBIE.get(), LootTable.lootTable().withPool(LootPool.lootPool().setRolls(UniformGenerator.between(0.0F, 2.0F)).add(LootItem.lootTableItem(Items.ROTTEN_FLESH))));
        add(MonsterEntities.SLIME_ZOMBIE.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(MaterialItems.GEL).apply(count1To2)))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(SummonItems.SLIME_STAFF)
                        .when(difficultyLootChance(100F / 10000, 100F / 7000)))));
        add(MonsterEntities.UNDEAD_MINER.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(UniformGenerator.between(0.0F, 2.0F)).add(LootItem.lootTableItem(Items.BONE)))
                .withPool(LootPool.lootPool().setRolls(UniformGenerator.between(0.0F, 2.0F)).add(LootItem.lootTableItem(Items.ARROW))));
        add(MonsterEntities.BLOOD_ZOMBIE.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(TCItems.SHARK_TOOTH_NECKLACE).when(difficultyLootChance(100F / 150, 100F / 75)).setQuality(1))
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(1, LootItem.lootTableItem(ConsumableItems.BLOOD_TEAR.get()))
                        ))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(PetItems.MONEY_TROUGH.get())).when(() -> new DifficultyChanceLootItemCondition(0.5F / 100F, 1F / 100F))
                )
        );
        // 僵尸新娘 缺少未加入物品：新娘头纱(The Bride Hat, 100%)、新娘婚纱(The Bride Dress, 100%)
        add(MonsterEntities.THE_BRIDE.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(20, LootItem.lootTableItem(ConsumableItems.BLOOD_TEAR).apply(LootingBonusCountFunction.lootingBonusCount()))
                        )))
        );
        add(MonsterEntities.THE_GROOM.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(VanityArmorItems.TOP_HAT)))
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(20, LootItem.lootTableItem(ConsumableItems.BLOOD_TEAR).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                )
        );
        add(MonsterEntities.DRIPPLER.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(TCItems.SHARK_TOOTH_NECKLACE).when(difficultyLootChance(100F / 150, 100F / 75)).setQuality(1))
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(1, LootItem.lootTableItem(ConsumableItems.BLOOD_TEAR.get()))
                        ))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(PetItems.MONEY_TROUGH.get())).when(() -> new DifficultyChanceLootItemCondition(0.5F / 100F, 1F / 100F))
                )
        );
        add(MonsterEntities.BLOODY_SPORE.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(MaterialItems.BLOOD_CLOT_POWDER)).apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 3))).apply(random0To1)
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(33, LootItem.lootTableItem(MaterialItems.VERTEBRA).setWeight(33).setQuality(1))
                        )).apply(random0To1)
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(SwordItems.TENTACLE_MACE).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.0019F)).setQuality(1))
                )
        );
        add(MonsterEntities.CAVE_BAT.get(), batCommon()
        );
        add(MonsterEntities.GIANT_BAT.get(), batCommon()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(TCItems.TRIFOLD_MAP))
                        .when(() -> new DifficultyChanceLootItemCondition(0.01F, 0.0199F))));
        // 装甲骷髅 缺少未加入物品：光束剑(Beam Sword, 0.67%)
        add(MonsterEntities.ARMORED_SKELETON.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(AccessoryItems.ARMOR_POLISH))
                        .when(() -> new DifficultyChanceLootItemCondition(0.01F, 0.0199F))));
        // 岩石巨人 缺少未加入物品：岩石巨人头(Rock Golem Head, 33.33%)
        add(MonsterEntities.ROCK_GOLEM.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(Items.STONE)).apply(SetItemCountFunction.setCount(UniformGenerator.between(10, 20)))));
        add(MonsterEntities.WEREWOLF.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(TCItems.MOON_CHARM).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.016666666666666666F))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(AccessoryItems.ADHESIVE_BANDAGE))
                        .when(() -> new DifficultyChanceLootItemCondition(0.01F, 0.0199F))));
        // 夜明蝙蝠 缺少未加入物品：结晶(Crystallize, 0.67%)（苹果派、蝙蝠棍已实现）
        add(MonsterEntities.ILLUMINANT_BAT.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(FoodItems.APPLE_PIE).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.006666666666666667F))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(SwordItems.BAT_BAT).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.0033333333333333335F)))));
        add(MonsterEntities.LAVA_BAT.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(TCItems.MAGMA_STONE).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.02F))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(SwordItems.BAT_BAT).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.0033333333333333335F)))));
        add(MonsterEntities.SPORE_BAT.get(), batCommon()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(BoomerangItems.SHROOMERANG).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.025F)).setQuality(1))
                )
        );
        add(MonsterEntities.SPORE_ZOMBIE.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(Items.ROTTEN_FLESH).apply(count1To2).apply(random0To1))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(Items.IRON_INGOT))
                        .add(LootItem.lootTableItem(MaterialItems.GLOWING_MUSHROOM).apply(SmeltItemFunction.smelted().when(this.shouldSmeltLoot())))
                        .when(LootItemKilledByPlayerCondition.killedByPlayer())
                        .when(LootItemRandomChanceWithLootingCondition.randomChanceAndLootingBoost(0.025F, 0.01F))
                )
        );
        add(MonsterEntities.HAT_SPORE_ZOMBIE.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(Items.ROTTEN_FLESH).apply(count1To2).apply(random0To1))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(Items.IRON_INGOT))
                        .add(LootItem.lootTableItem(MaterialItems.GLOWING_MUSHROOM).apply(SmeltItemFunction.smelted().when(this.shouldSmeltLoot())))
                        .when(LootItemKilledByPlayerCondition.killedByPlayer())
                        .when(LootItemRandomChanceWithLootingCondition.randomChanceAndLootingBoost(0.025F, 0.01F))
                )
        );
        add(MonsterEntities.ZOMBIE.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(Items.ROTTEN_FLESH).apply(count1To2).apply(random0To1))
                )
        );
        add(MonsterEntities.SPORE_SKELETON.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(Items.BONE).apply(random0To1).apply(count1To2))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(FoodItems.CARTON_OF_MILK).when(LootingScaledChanceLootItemCondition.lootingScaledChance(1F / 150)))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(SwordItems.BONE_SWORD).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.00492525F)).setQuality(1))
                )
        );
        add(MonsterEntities.UNDEAD_VIKING.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(Items.BONE).apply(random0To1).apply(count1To2))
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(2, LootItem.lootTableItem(ArmorItems.VIKING_HELMET))
                        ))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(TCItems.COMPASS).when(LootingScaledChanceLootItemCondition.lootingScaledChance(2 / 100F)))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(MaterialItems.HOOK).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.04F)))
                )
        );
        // 冰雪巨人 缺少未加入物品：冰雪羽(Ice Feather, 33.3%)
        add(MonsterEntities.ICE_GOLEM.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(MaterialItems.FROST_CORE)))
        );
        // 装甲维京海盗 缺少未加入物品：冰雪镰刀(Ice Sickle, 1%)（罗盘已实现）
        add(MonsterEntities.ARMORED_VIKING.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(TCItems.COMPASS).when(LootingScaledChanceLootItemCondition.lootingScaledChance(2 / 100F)))
                )
        );
        // 冰雪鱼人 缺少未加入物品：冰雪镰刀(Ice Sickle, 1%)、寒冰法杖(Frost Staff, 2%)
        add(MonsterEntities.ICY_MERMAN.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(FoodItems.MILKSHAKE).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.013333333333333334F)))
                )
        );
        // 冰雪精 缺少未加入物品：冰雪镰刀(Ice Sickle, 1%)、寒冰法杖(Frost Staff, 2%)；物品齐备后再建表
        // 冰雪陆龟 缺少未加入物品：冰雪镰刀(Ice Sickle, 1%)（龟壳、奶昔已实现）
        add(MonsterEntities.ICE_TORTOISE.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(TCItems.FROZEN_TURTLE_SHELL).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.02F)))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(FoodItems.MILKSHAKE).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.013333333333333334F)))
                )
        );
        add(MonsterEntities.CRIMERA.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 * 33 / 99, LootItem.lootTableItem(MaterialItems.VERTEBRA).setWeight(33).setQuality(1))
                        )).apply(random0To1)
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(SwordItems.TENTACLE_MACE).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.0019F)).setQuality(1))
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(1, LootItem.lootTableItem(FoodItems.BURGER))
                        )).apply(random0To1)
                )
        );
        add(MonsterEntities.FACE_MONSTER.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 * 33 / 99, LootItem.lootTableItem(MaterialItems.VERTEBRA).setWeight(33).setQuality(1))
                        )).apply(random0To1)
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(SwordItems.TENTACLE_MACE).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.0019F)).setQuality(1))
                )
        );
        add(MonsterEntities.DECAYEDER.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(33, LootItem.lootTableItem(MaterialItems.ROTTEN_CHUNK).setWeight(33).setQuality(1))
                        )).apply(random0To1)
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(MaterialItems.ROTTEN_BONE)).apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 3))).apply(random0To1)
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(SwordItems.TENTACLE_MACE).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.0019F)).setQuality(1))
                )
        );
        add(MonsterEntities.DEMON_EYE.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(33, LootItem.lootTableItem(MaterialItems.LENS).setWeight(33).setQuality(1))
                        )).apply(random0To1)
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(MaterialItems.BLACK_LENS).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.01F)))
                )
        );
        // 僵尸鱼人 缺少未加入物品：鱼饵桶(Chum Bucket, 50%)
        add(MonsterEntities.ZOMBIE_MERMAN.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(SummonItems.VAMPIRE_FROG_STAFF).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.125F))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(FishingPoleItems.CHUM_CASTER).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.125F))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(ConsumableItems.BLOOD_TEAR).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.04F))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(PetItems.MONEY_TROUGH).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.0667F))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(BowItems.BLOOD_RAIN_BOW).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.125F)))));
        add(MonsterEntities.WANDERING_EYE_FISH.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(SummonItems.VAMPIRE_FROG_STAFF).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.125F))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(FishingPoleItems.CHUM_CASTER).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.125F))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(ConsumableItems.BLOOD_TEAR).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.04F))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(PetItems.MONEY_TROUGH).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.0667F))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(BowItems.BLOOD_RAIN_BOW).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.125F)))));
        add(MonsterEntities.DEVOURER.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 * 33 / 99, LootItem.lootTableItem(MaterialItems.ROTTEN_CHUNK).apply(count1To2).setWeight(33).setQuality(1))
                        )).apply(random0To1)
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(MaterialItems.WORM_TOOTH)).apply(SetItemCountFunction.setCount(UniformGenerator.between(3, 8))).apply(random0To1)
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(SwordItems.TENTACLE_MACE).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.0019F)).setQuality(1))
                )
        );
        add(MonsterEntities.DUNGEON_SLIME.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(ToolItems.GOLDEN_DUNGEON_KEY)).apply(random0To1)
                )
        );
        add(MonsterEntities.DUNGEON_SPIRIT.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(MaterialItems.ECTOPLASM)).apply(count1To2))
        );
        add(MonsterEntities.SWEET_SLIME.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(FoodItems.HONEY_GUMMI)).apply(SetItemCountFunction.setCount(UniformGenerator.between(5, 7))).apply(random3To4)
                )
        );
        add(MonsterEntities.GOLDEN_SLIME.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(ModItems.GOLD_COIN)).apply(SetItemCountFunction.setCount(ConstantValue.exactly(15)))
                )
        );
        add(MonsterEntities.NYMPH.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(TCItems.METAL_DETECTOR)).when(() -> new DifficultyChanceLootItemCondition(50F / 100F, 100F / 100F))
                )
        );
        add(MonsterEntities.SNATCHER.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 * 333 / 9990, LootItem.lootTableItem(FoodItems.COFFEE).setWeight(333).setQuality(1))
                        )).apply(random0To1)
                )
        );
        // 爬藤怪 缺少未加入物品：生命吞噬者(Eater Of Life, 普通 0.5%、专家 0.67%)（诅咒焰、绞肉机已实现）
        add(MonsterEntities.CLINGER.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(ModBlocks.CURSED_FLAME)).apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 5))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(FunctionalBlocks.MEAT_GRINDER).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.005F)))));
        add(MonsterEntities.MAN_EATER.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(MaterialItems.MAN_EATER_VINE)).apply(random0To1)
                        .when(() -> new DifficultyChanceLootItemCondition(50 / 100F, 100 / 100F))
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 * 333 / 9990, LootItem.lootTableItem(FoodItems.COFFEE).setWeight(333).setQuality(1))
                        )).apply(random0To1)
                )
        );
        add(MonsterEntities.FLYING_FISH.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(33, LootItem.lootTableItem(MaterialItems.FILAMENTOUS_FIN).setWeight(33).setQuality(1))
                        )).apply(count1To2).apply(random0To1)
                )
        );
        add(MonsterEntities.EATER_OF_SOULS.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 * 33 / 99, LootItem.lootTableItem(MaterialItems.ROTTEN_CHUNK).setWeight(33).setQuality(1))
                        )).apply(random0To1)
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(SwordItems.TENTACLE_MACE).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.0019F)).setQuality(1))
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(1, LootItem.lootTableItem(FoodItems.BURGER))
                        )).apply(random0To1)
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 * 19 / 10000, LootTableReference.lootTableReference(ModLootTables.CORRUPTION_CARRY).setWeight(19).setQuality(1))
                        ))
                )
        );
        add(MonsterEntities.GIANT_SHELLY.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(TCItems.COMPASS).when(LootingScaledChanceLootItemCondition.lootingScaledChance(79F / 6400)))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(TCItems.DEPTH_METER).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.0125F)))
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 75, LootItem.lootTableItem(FoodItems.POTATO_CHIPS))
                        )).apply(random0To1)
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 * 6241 / 96000, LootItem.lootTableItem(YoyoItems.RALLY).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                )
        );
        add(MonsterEntities.CRAWDAD.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(TCItems.COMPASS).when(LootingScaledChanceLootItemCondition.lootingScaledChance(79F / 6400)))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(TCItems.DEPTH_METER).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.0125F)))
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 75, LootItem.lootTableItem(FoodItems.POTATO_CHIPS))
                        )).apply(random0To1)
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 * 6241 / 96000, LootItem.lootTableItem(YoyoItems.RALLY).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                )
        );
        add(MonsterEntities.GIANT_WORM.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(2, LootItem.lootTableItem(ModItems.WHOOPIE_CUSHION))
                        ))
                )
        );
        add(MonsterEntities.DIGGER.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(ModItems.WHOOPIE_CUSHION).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.02F))))
        );
        // 吞世怪 缺少未加入物品：生命吞噬者(Eater Of Life, 普通 0.5%、专家 0.67%)、吞世怪风筝(World Feeder Kite, 4%)（诅咒焰、绞肉机已实现）
        add(MonsterEntities.WORLD_FEEDER.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(ModBlocks.CURSED_FLAME))
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 5)))
                )
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(FunctionalBlocks.MEAT_GRINDER).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.005F))))
        );
        add(MonsterEntities.RUNE_WIZARD.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(VanityArmorItems.RUNE_HAT)))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(VanityArmorItems.RUNE_ROBE)))
        );
        // 提姆 掉落物已齐全（巫师帽）
        add(MonsterEntities.TIM.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(ArmorItems.WIZARD_HAT)))
        );
        add(MonsterEntities.DOCTOR_BONES.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(VanityArmorItems.ARCHAEOLOGISTS_HAT)))
        );
        add(MonsterEntities.HARPY.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(MaterialItems.GIANT_HARPY_FEATHER).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.006666666666666667F)))
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(50, LootItem.lootTableItem(MaterialItems.HARPY_FEATHER).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(2, LootItem.lootTableItem(FoodItems.CHICKEN_NUGGET))
                        )).apply(random0To1)
                )
        );
        add(MonsterEntities.HELL_BAT.get(), batCommon()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(TCItems.MAGMA_STONE).when(LootingScaledChanceLootItemCondition.lootingScaledChance(1F / 150)))
                )
                .withPool(LootPool.lootPool().when(afterSkeletronBehindWallOfFlesh)
                        .add(LootItem.lootTableItem(YoyoItems.CASCADE).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.0025F)))
                )
        );
        add(MonsterEntities.FIRE_IMP.get(), LootTable.lootTable()
                // 黑曜石玫瑰：5% 掉落，抢夺影响的是掉落率而非数量
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(TCItems.OBSIDIAN_ROSE).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.05F)))
                )
                .withPool(LootPool.lootPool().when(afterSkeletronBehindWallOfFlesh)
                        .add(LootItem.lootTableItem(YoyoItems.CASCADE).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.0025F)))
                )
        );
        // 愤怒翻滚怪 掉落物已齐全（玉米片）
        add(MonsterEntities.ANGRY_TUMBLER.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(FoodItems.NACHOS).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.03333333333333333F)))));
        add(MonsterEntities.VULTURE.get(), LootTable.lootTable());
        add(MonsterEntities.CHATTERING_TEETH_BOMB.get(), LootTable.lootTable());
        LootItemCondition.Builder remixWorld = () -> new SecretFlagLootItemCondition(ModSecretSeeds.DONT_DIG_UP.getFlag() | ModSecretSeeds.GET_FIXED_BOI.getFlag(), false);
        add(MonsterEntities.CLOWN.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(FlailItems.CHAIN_KNIFE).when(remixWorld))
                        .add(LootItem.lootTableItem(FlailItems.KO_CANNON).when(remixWorld.invert())).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.2F)))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(ConsumableItems.BLOOD_TEAR).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.1F))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(BoomerangItems.BANANARANG).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.1F))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(TCItems.TRIFOLD_MAP).when(difficultyLootChance(1, 1.99F)))));
        // TODO 石巨人尚未实现；实现后补充疯狂飞斧在非专家直掉与宝藏袋中的 1/7 掉落。
        // TODO 骨髓弓注册后补充骷髅弓箭手的 0.5% 掉落。
        add(MonsterEntities.SKELETON_ARCHER.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(TCItems.MAGIC_QUIVER).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.025F)))));
        // TODO 恶心浮游怪与灵液黏黏怪共用的怪物肉和生命吞噬者掉落。
        add(MonsterEntities.FLOATY_GROSS.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(MaterialItems.VERTEBRA).when(LootingScaledChanceLootItemCondition.lootingScaledChance(1 / 3F))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(FunctionalBlocks.MEAT_GRINDER).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.005F))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(TCItems.VITAMINS).when(difficultyLootChance(1, 1.99F)))));
        // TODO 击败任意机械 Boss 后，飞蛾有 50% 概率掉落蝴蝶尘。
        add(MonsterEntities.MOTH.get(), LootTable.lootTable());
        add(MonsterEntities.ANOMURA_FUNGUS.get(), LootTable.lootTable());
        add(MonsterEntities.ICHOR_STICKER.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(MaterialItems.ICHOR).apply(count2To5))));
        add(MonsterEntities.GIANT_CURSED_SKULL.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(AccessoryItems.NAZAR).when(difficultyLootChance(1, 1.99F))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(LanceItems.SHADOW_JOUSTING_LANCE).when(difficultyLootChance(4, 7.84F))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(FoodItems.CREAM_SODA).when(LootingScaledChanceLootItemCondition.lootingScaledChance(1 / 35F)))));
        add(MonsterEntities.TORTURED_SOUL.get(), LootTable.lootTable());
        add(MonsterEntities.GLIDER.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(MountItems.GLIDER_SADDLE)
                        .when(LootItemRandomChanceCondition.randomChance(0.004F)))));
        add(MonsterEntities.NIGHTMARE.get(), LootTable.lootTable());
        add(MonsterEntities.SNOWPER.get(), LootTable.lootTable());
        add(MonsterEntities.SNOW_CREEPER_GOLEM.get(), LootTable.lootTable());
        add(MonsterEntities.SENIOR_WITCH.get(), LootTable.lootTable());
        add(MonsterEntities.SHAPESHIFT_WITCH.get(), LootTable.lootTable());
        add(MonsterEntities.DEMONIZED_WITCH.get(), LootTable.lootTable());
        add(MonsterEntities.FLYING_BROOM.get(), LootTable.lootTable());
        add(MonsterEntities.BOUNCY_WITCH.get(), LootTable.lootTable());
        add(MonsterEntities.BERSERK_CAULDRON.get(), LootTable.lootTable());
        add(MonsterEntities.ARCH_ILLAGER.get(), LootTable.lootTable());
        add(MonsterEntities.ICEOLOGER.get(), LootTable.lootTable());
        add(MonsterEntities.GEOMANCER.get(), LootTable.lootTable());
        add(MonsterEntities.RAID_ILLUSIONER.get(), LootTable.lootTable());
        add(MonsterEntities.USURPER.get(), LootTable.lootTable());
        add(MonsterEntities.MOUNTAINEER.get(), LootTable.lootTable());
        add(MonsterEntities.MOUNTAINEER_GOLDEN.get(), LootTable.lootTable());
        add(MonsterEntities.MOUNTAINEER_DIAMOND.get(), LootTable.lootTable());
        add(MonsterEntities.ROYAL_GUARD.get(), LootTable.lootTable());
        add(MonsterEntities.AIR_RAIDER.get(), LootTable.lootTable());
        add(MonsterEntities.VINDICATOR_DIAMOND.get(), LootTable.lootTable());
        add(MonsterEntities.VINDICATOR_GOLDEN.get(), LootTable.lootTable());
        add(MonsterEntities.PILLAGER_DIAMOND.get(), LootTable.lootTable());
        add(MonsterEntities.PILLAGER_GOLDEN.get(), LootTable.lootTable());
        add(MonsterEntities.ENCHANTER.get(), LootTable.lootTable());
        add(MonsterEntities.NAVIGATOR.get(), LootTable.lootTable());
        add(MonsterEntities.RAINBOW_SLIME.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(MaterialItems.GEL).apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 20)))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(DecorativeBlocks.RAINBOW_GEL_BRICKS.FULL).apply(SetItemCountFunction.setCount(UniformGenerator.between(30, 60))))));
        // TODO 雨伞帽注册后先判定 1/45 概率，未掉落时再掉落凝胶。
        add(MonsterEntities.UMBRELLA_SLIME.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(MaterialItems.GEL).apply(count2To6))));
        add(MonsterEntities.WINDY_BALLOON.get(), LootTable.lootTable());
        add(MonsterEntities.OLD_SHAKING_CHEST.get(), LootTable.lootTable());
        add(MonsterEntities.CLUMSY_BALLOON_SLIME.get(), LootTable.lootTable());
        // 红魔鬼 缺少未加入物品：邪血三叉戟(Unholy Trident, 非 Remix 1/30，工程只有同名弹射物没有物品)；烈火之花按泰拉 Remix(dont_dig_up) 种子限定
        add(MonsterEntities.RED_DEVIL.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(FoodItems.HOTDOG).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.03333333333333333F))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(MaterialItems.FIRE_FEATHER).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.02F))))
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(ManaWeaponItems.FLOWER_OF_FIRE))
                        .when(() -> new SecretFlagLootItemCondition(ModSecretSeeds.DONT_DIG_UP.getFlag(), false))
                        .when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.03333333333333333F))));
        add(MonsterEntities.DEMON.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().when(afterSkeletronBehindWallOfFlesh)
                        .add(LootItem.lootTableItem(YoyoItems.CASCADE).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.0025F)))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(ManaWeaponItems.DEMON_SCYTHE).when(LootingScaledChanceLootItemCondition.lootingScaledChance(1F / 35)))
                )
        );
        add(MonsterEntities.VOODOO_DEMON.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(AccessoryItems.GUIDE_VOODOO_DOLL))
                )
                .withPool(LootPool.lootPool().when(afterSkeletronBehindWallOfFlesh)
                        .add(LootItem.lootTableItem(YoyoItems.CASCADE).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.0025F)))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(ManaWeaponItems.DEMON_SCYTHE).when(LootingScaledChanceLootItemCondition.lootingScaledChance(1F / 35)))
                )
        );
        // 青苔黄蜂 缺少未加入物品：破碎蜂翼(Tattered Bee Wing, 1%)（蜂刺、牛黄已实现）
        add(MonsterEntities.MOSS_HORNET.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 6, LootItem.lootTableItem(MaterialItems.STINGER).apply(LootingBonusCountFunction.lootingBonusCount()))
                        )))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(TCItems.BEZOAR))
                        .when(() -> new DifficultyChanceLootItemCondition(0.01F, 0.0199F))));
        add(MonsterEntities.HORNET.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(MaterialItems.STINGER)).apply(random0To1)
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(TCItems.BEZOAR)).when(() -> new DifficultyChanceLootItemCondition(1 / 100F, 1.99F / 100F))
                )
        );
        add(MonsterEntities.ICE_BAT.get(), batCommon()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 150, LootItem.lootTableItem(FoodItems.ICE_CREAM))
                        )).apply(random0To1)
                )
        );
        add(MonsterEntities.SNOW_FLINX.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(TCItems.COMPASS).when(LootingScaledChanceLootItemCondition.lootingScaledChance(2 / 100F)))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(MaterialItems.FLINX_FUR)).apply(random0To1).apply(count1To2)
                )
        );
        add(MonsterEntities.JUNGLE_BAT.get(), batCommon()
        );
        add(MonsterEntities.PIRANHA.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(TCItems.COMPASS).when(LootingScaledChanceLootItemCondition.lootingScaledChance(1F / 75)))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(MaterialItems.HOOK).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.0332F)))
                )
        );
        add(MonsterEntities.ANGLER_FISH.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(VanityArmorItems.ROBOT_HAT).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.004F))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(AccessoryItems.ADHESIVE_BANDAGE))
                        .when(() -> new DifficultyChanceLootItemCondition(0.01F, 0.0199F)))
        );
        // 沙鲨 / 腐化沙鲨 / 猩红沙鲨 / 神圣沙鲨 缺少未加入物品：沙鲨风筝(Sand Shark Kite, 4%)
        add(MonsterEntities.SAND_SHARK.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 8, LootItem.lootTableItem(MaterialItems.SHARK_FIN).apply(LootingBonusCountFunction.lootingBonusCount()))
                        )))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(FoodItems.NACHOS).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.03333333333333333F)))));
        add(MonsterEntities.BONE_BITER.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 8, LootItem.lootTableItem(MaterialItems.SHARK_FIN).apply(LootingBonusCountFunction.lootingBonusCount()))
                        )))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(FoodItems.NACHOS).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.03333333333333333F))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(MaterialItems.DARK_SHARD).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.04F)))));
        add(MonsterEntities.FLESH_REAVER.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 8, LootItem.lootTableItem(MaterialItems.SHARK_FIN).apply(LootingBonusCountFunction.lootingBonusCount()))
                        )))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(FoodItems.NACHOS).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.03333333333333333F))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(MaterialItems.DARK_SHARD).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.04F)))));
        add(MonsterEntities.CRYSTAL_THRESHER.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 8, LootItem.lootTableItem(MaterialItems.SHARK_FIN).apply(LootingBonusCountFunction.lootingBonusCount()))
                        )))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(FoodItems.NACHOS).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.03333333333333333F))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(MaterialItems.LIGHT_SHARD).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.04F)))));
        add(MonsterEntities.SHARK.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(2, LootItem.lootTableItem(FoodItems.SHRIMP_PO_BOY))
                        ))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(TCItems.DIVING_HELMET))
                        .add(LootItem.lootTableItem(MaterialItems.SHARK_FIN).setWeight(19))
                )
        );
        add(MonsterEntities.TOMB_CRAWLER.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(MaterialItems.STURDY_FOSSIL)).apply(count1To2).apply(random0To1)
                )
        );
        add(MonsterEntities.BONE_SERPENT.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(Items.BONE_BLOCK)).apply(count1To2).apply(random0To1)
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 30, LootItem.lootTableItem(FoodItems.HOTDOG))
                        )).apply(random0To1)
                )
        );
        add(MonsterEntities.WITHER_BONE_SERPENT.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(Items.BONE_BLOCK)).apply(count1To2).apply(random0To1)
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(Items.COAL_BLOCK)).apply(count1To2).apply(random0To1)
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 * 333 / 1000, LootItem.lootTableItem(FoodItems.HOTDOG))
                        )).apply(random0To1)
                )
        );
        add(MonsterEntities.ANGER_GOBLIN.get(), goblinCommon(50F));
        add(MonsterEntities.GOBLIN_ARCHER.get(), goblinCommon(49.75F));
        add(MonsterEntities.GOBLIN_PEON.get(), goblinCommon(49.75F));
        add(MonsterEntities.GOBLIN_SORCERER.get(), goblinCommon(49.75F));
        // 哥布林术士 缺少未加入物品：暗影焰巫术娃娃(Shadowflame Hex Doll, 三选一之一)、暗影焰刀(Shadowflame Knife, 三选一之一)（暗影焰弓已实现；泰拉为三选一，普通 1/2、专家 100%）
        add(MonsterEntities.GOBLIN_WARLOCK.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(BowItems.SHADOWFLAME_BOW))
                        .when(() -> new DifficultyChanceLootItemCondition(0.5F, 1F))));
        add(MonsterEntities.SHADOWFLAME_APPARITION.get(), LootTable.lootTable());
        add(MonsterEntities.GOBLIN_THIEF.get(), goblinCommon(49.75F));
        add(MonsterEntities.GOBLIN_WARRIOR.get(), goblinCommon(49.75F));
        // 海盗七怪（水手/私船海盗/神射手/弩手/船长/诅咒/鹦鹉）缺少未加入物品：钱币枪、桶式发射器、海盗法杖、弯刀、水手帽/眼罩/水手上衣/水手裤、金平台、船长帽、诅咒之眼等
        add(MonsterEntities.PIRATE_DECKHAND.get(), pirateCommon(1));
        add(MonsterEntities.PIRATE_DEADEYE.get(), pirateCommon(1));
        add(MonsterEntities.PIRATE_CROSSBOWER.get(), pirateCommon(1));
        add(MonsterEntities.PIRATE_CORSAIR.get(), pirateCommon(1));
        add(MonsterEntities.PIRATE_CAPTAIN.get(), pirateCommon(4));
        //火星人事件
        add(MonsterEntities.MARTIAN_PROBE.get(), LootTable.lootTable());
        add(MonsterEntities.BRAIN_SCRAMBLER.get(), LootTable.lootTable());
        add(MonsterEntities.GRAY_GRUNT.get(), LootTable.lootTable());
        add(MonsterEntities.GIGAZAPPER.get(), LootTable.lootTable());
        add(MonsterEntities.GIGAZAPPER_AF2.get(), LootTable.lootTable());
        add(MonsterEntities.MARTIAN_ENGINEER.get(), LootTable.lootTable());
        add(MonsterEntities.MARTIAN_OFFICER.get(), LootTable.lootTable());
        add(MonsterEntities.MARTIAN_WALKER.get(), LootTable.lootTable());
        add(MonsterEntities.TESLA_TURRET.get(), LootTable.lootTable());
        add(MonsterEntities.RAY_GUNNER.get(), LootTable.lootTable());
        add(MonsterEntities.SCUTLIX.get(), LootTable.lootTable());
        add(NpcEntities.MECHANIC.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 8, LootItem.lootTableItem(BoomerangItems.COMBAT_WRENCH).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                )
        );
        add(NpcEntities.STYLIST.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 8, LootItem.lootTableItem(SwordItems.STYLISH_SCISSORS).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                )
        );
        add(NpcEntities.DYE_TRADER.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 8, LootItem.lootTableItem(SwordItems.EXOTIC_SCIMITAR).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                )
        );
        add(NpcEntities.TRAVELING_MERCHANT.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(VanityArmorItems.PEDDLERS_HAT))
                )
        );
        add(NpcEntities.CLOTHIER.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(VanityArmorItems.CLOTHIERS_HAT))
                )
        );
        LootPool.Builder lambChops = LootPool.lootPool().add(LootItem.lootTableItem(FoodItems.FLUTTERING_LAMB_CHOPS)
                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2)))
                .apply(random0To1)
                .apply(SmeltItemFunction.smelted().when(shouldSmeltLoot())));
        add(CritterEntities.CLOUD_SHEEP.get(), LootTable.lootTable().withPool(lambChops));
        add(CritterEntities.CLOUD_SHEEP.get(), ModLootTables.CLOUD_SHEEP_CLOUD_BLOCK, LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(NatureBlocks.CLOUD_BLOCK.get())))
                .withPool(lambChops)
        );
        LootPool.Builder glowingMushroom = LootPool.lootPool().add(LootItem.lootTableItem(MaterialItems.GLOWING_MUSHROOM)
                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2)))
                .apply(random0To1));
        add(CritterEntities.GLOWING_MOOSHROOM.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(Items.LEATHER).apply(SetItemCountFunction.setCount(UniformGenerator.between(0, 2)))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(Items.BEEF).apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 3))).apply(SmeltItemFunction.smelted().when(shouldSmeltLoot()))))
                .withPool(glowingMushroom)
        );
        LootPool.Builder cluckshroomFeather = LootPool.lootPool().add(LootItem.lootTableItem(Items.FEATHER).apply(SetItemCountFunction.setCount(UniformGenerator.between(0, 2))));
        LootPool.Builder cluckshroomMeat = LootPool.lootPool().add(LootItem.lootTableItem(Items.CHICKEN).apply(SmeltItemFunction.smelted().when(shouldSmeltLoot())));
        add(CritterEntities.CLUCKSHROOM.get(), LootTable.lootTable()
                .withPool(cluckshroomFeather)
                .withPool(cluckshroomMeat)
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(Items.RED_MUSHROOM)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2)))
                        .apply(random0To1)))
        );
        add(CritterEntities.CLUCKSHROOM.get(), ModLootTables.CLUCKSHROOM_BROWN, LootTable.lootTable()
                .withPool(cluckshroomFeather)
                .withPool(cluckshroomMeat)
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(Items.BROWN_MUSHROOM)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2)))
                        .apply(random0To1)))
        );
        add(CritterEntities.GLOWING_CLUCKSHROOM.get(), LootTable.lootTable()
                .withPool(cluckshroomFeather)
                .withPool(cluckshroomMeat)
                .withPool(glowingMushroom)
        );
        add(CritterEntities.DUCK.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(FoodItems.RAW_DUCK).apply(SmeltItemFunction.smelted().when(this.shouldSmeltLoot())).apply(random0To1)
                        )
                )
        );
        add(CritterEntities.BIRD.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(FoodItems.RAW_BIRD).apply(SmeltItemFunction.smelted().when(this.shouldSmeltLoot())).apply(random0To1)
                        )
                )
        );
        add(CritterEntities.BLUE_JAY.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(FoodItems.RAW_BIRD).apply(SmeltItemFunction.smelted().when(this.shouldSmeltLoot())).apply(random0To1)
                        )
                )
        );
        add(CritterEntities.SQUIRREL.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(FoodItems.RAW_SQUIRREL).apply(SmeltItemFunction.smelted().when(this.shouldSmeltLoot())).apply(random0To1)
                        )
                )
        );
        add(CritterEntities.CARDINAL.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(FoodItems.RAW_BIRD).apply(SmeltItemFunction.smelted().when(this.shouldSmeltLoot())).apply(random0To1)
                        )
                )
        );
        add(CritterEntities.BUNNY.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(Items.RABBIT).apply(SmeltItemFunction.smelted().when(this.shouldSmeltLoot())).apply(random0To1)
                        )
                )
        );
        add(CritterEntities.EXPLOSIVE_BUNNY.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(Items.RABBIT).apply(SmeltItemFunction.smelted().when(this.shouldSmeltLoot())).apply(random0To1)
                        )
                )
        );
        add(CritterEntities.CRAB.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(2, LootItem.lootTableItem(FoodItems.SHRIMP_PO_BOY))
                        )).apply(random0To1)
                )
        );
        // 腐化兔兔 / 猩红兔兔（CritterEntities.BUNNY 的血月变体，共用 HOSTILE_BUNNY）
        add(CritterEntities.HOSTILE_BUNNY.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(VanityArmorItems.BUNNY_HOOD).when(LootingScaledChanceLootItemCondition.lootingScaledChance(1F / 75))))
        );
        add(CritterEntities.MYSTIC_FROG.get(), LootTable.lootTable());
        // 腐化企鹅 / 猩红企鹅 缺少未加入物品：Pedguin 套装（兜帽/夹克/裤子，三选一 2%）；物品齐备后再建表
        // 臭虫、萤火虫、松露虫、蚜虫、荧光虫、金鱼三者与侏儒在泰拉均无掉落，一律不建表
        // 风页改为愤怒雨云怪掉落：与雨云魔杖各自独立成池，2% 命中，不影响雨云魔杖的概率
        add(MonsterEntities.ANGRY_NIMBUS.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 15, LootItem.lootTableItem(ManaWeaponItems.NIMBUS_ROD).apply(LootingBonusCountFunction.lootingBonusCount()))
                        )))
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(2, LootItem.lootTableItem(ManaWeaponItems.WIND_PAGE))
                        )))
        );
        // 愤怒蒲公英 掉落物已齐全（太阳花）
        add(MonsterEntities.ANGRY_DANDELION.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(50, LootItem.lootTableItem(MaterialItems.DAYBLOOM).apply(count1To2).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                )
        );
        // 花岗岩巨人 缺少未加入物品：晶洞(Geode, 5%)、夜视头盔(Night Vision Helmet, 3.3%)、响石(Snapping Stone, 1.25%)（花岗岩、意大利面已实现）
        add(MonsterEntities.GRANITE_GOLEM.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(NatureBlocks.GRANITE))
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(5, 10))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(FoodItems.SPAGHETTI).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.02F))))
        );
        add(MonsterEntities.GRANITE_ELEMENTAL.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(2, LootItem.lootTableItem(FoodItems.SPAGHETTI))
                        )).apply(random0To1)
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(NatureBlocks.GRANITE)).apply(SetItemCountFunction.setCount(UniformGenerator.between(5, 10))).apply(random0To1)
                )
        );
        // 装甲步兵 护甲四件套为工程自定（泰拉为三选一 1/7 且无靴子）
        add(MonsterEntities.HOPLITE.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(2, LootItem.lootTableItem(FoodItems.PIZZA))
                        )))
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(50, LootItem.lootTableItem(ConsumableItems.JAVELIN).apply(SetItemCountFunction.setCount(UniformGenerator.between(40, 80))).apply(LootingBonusCountFunction.lootingBonusCount()))
                        )))
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.exclusive(false,
                                PercentageLootEntry.rule(100.0 / 22, LootItem.lootTableItem(ArmorItems.GLADIATOR_HELMET)),
                                PercentageLootEntry.rule(100.0 / 22, LootItem.lootTableItem(ArmorItems.GLADIATOR_CHESTPLATE)),
                                PercentageLootEntry.rule(100.0 / 22, LootItem.lootTableItem(ArmorItems.GLADIATOR_LEGGINGS)),
                                PercentageLootEntry.rule(100.0 / 22, LootItem.lootTableItem(ArmorItems.GLADIATOR_BOOTS))
                        )))
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(5, LootItem.lootTableItem(SwordItems.GLADIUS).apply(LootingBonusCountFunction.lootingBonusCount()))
                        )))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(MaterialItems.HOOK).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.04F))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(AccessoryItems.STRESS_BALL).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.01F))))
        );
        add(MonsterEntities.METEOR_HEAD.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().when(beforeSkeletronBehindWallOfFlesh)
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(2, LootItem.lootTableItem(MaterialItems.RAW_METEORITE))
                        )).apply(random0To1)
                )
        );
        add(MonsterEntities.BLUE_SLIME.get(), slimeCommon(-10644993, 100F / 10000, 100F / 7000));
        add(MonsterEntities.DESERT_SLIME.get(), slimeCommon(-2727, 100F / 8000, 100F / 5600));
        add(MonsterEntities.GREEN_DUMPLING_SLIME.get(), slimeCommon(-8470674, 100F / 10000, 100F / 7000)
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(50, LootItem.lootTableItem(FoodItems.GREEN_DUMPLING.get()))
                        ))
                        .apply(random0To1)
                )
        );
        add(MonsterEntities.GREEN_SLIME.get(), slimeCommon(-8470674, 100F / 10000, 100F / 7000));
        add(MonsterEntities.PURPLE_SLIME.get(), slimeCommon(-6326333, 100F / 10000, 100F / 7000));
        add(MonsterEntities.RED_SLIME.get(), slimeCommon(-1079407, 100F / 10000, 100F / 7000));
        add(MonsterEntities.YELLOW_SLIME.get(), slimeCommon(-871089, 100F / 10000, 100F / 7000));
        add(MonsterEntities.SLIMELING.get(), corruptionSlimeLoot(-6522185));
        add(MonsterEntities.JUNGLE_SLIME.get(), slimeCommon(-6570130, 100F / 10000, 100F / 7000));
        add(MonsterEntities.ICE_SLIME.get(), slimeCommon(-10628609, 100F / 10000, 100F / 7000)
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 150, LootItem.lootTableItem(FoodItems.ICE_CREAM.get()))
                        ))
                        .apply(random0To1)
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(2, LootItem.lootTableItem(ModItems.ICE_TOFU_BRICK.get())
                                        .when(DamageSourceCondition.hasDamageSource(
                                                DamageSourcePredicate.Builder.damageType()
                                                        .tag(TagPredicate.is(
                                                                DamageTypeTags.IS_FALL
                                                        ))
                                        )))
                        ))
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 150, LootItem.lootTableItem(ModItems.ICE_TOFU_BRICK.get()))
                        ))
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 15, LootItem.lootTableItem(ModItems.ICE_TOFU_BRICK.get())
                                        .when(AnyOfCondition.anyOf(LootItemEntityPropertyCondition.hasProperties(LootContext.EntityTarget.KILLER_PLAYER, EntityPredicate.Builder.entity()
                                                .of(EntityType.PLAYER)
                                                .equipment(EntityEquipmentPredicate.Builder.equipment()
                                                        .mainhand(ItemPredicate.Builder.item().hasEnchantment(new EnchantmentPredicate(Enchantments.FROST_WALKER, MinMaxBounds.Ints.atLeast(1))).build()).build())))))
                        ))
                )
        );
        add(MonsterEntities.LAVA_SLIME.get(), lavaSlimeLoot());
        add(MonsterEntities.BLACK_SLIME.get(), blackSlimeLoot());
        add(MonsterEntities.MOTHER_SLIME.get(), motherSlimeLoot());
        add(MonsterEntities.BABY_SLIME.get(), blackSlimeLoot());
        add(MonsterEntities.TROPIC_SLIME.get(), slimeCommon(-10644993, 100F / 10000, 100F / 7000)
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 3, LootItem.lootTableItem(Items.TROPICAL_FISH).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                )
        );
        add(MonsterEntities.PINK_SLIME.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(5, LootTableReference.lootTableReference(ModLootTables.SLIME_CARRY))
                        ))
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(1, LootItem.lootTableItem(SummonItems.SLIME_STAFF).setQuality(1).apply(LootingBonusCountFunction.lootingBonusCount()).when(() -> new DifficultyChanceLootItemCondition(1, 0))),
                                PercentageLootEntry.rule(100.0 / 70, LootItem.lootTableItem(SummonItems.SLIME_STAFF).setQuality(1).apply(LootingBonusCountFunction.lootingBonusCount()).when(() -> new DifficultyChanceLootItemCondition(0, 1)))
                        ))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(ModItems.GOLD_COIN))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(MaterialItems.PINK_GEL))
                        .apply(random0To1)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(10, 30)))
                )
        );
        add(MonsterEntities.SWAMP_SLIME.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(5, LootTableReference.lootTableReference(ModLootTables.SLIME_CARRY))
                        ))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(SummonItems.SLIME_STAFF).when(difficultyLootChance(100F / 10000, 100F / 7000)).setQuality(1))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(Items.SKELETON_SKULL).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.025F)))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(Items.SLIME_BALL))
                        .apply(random0To1)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2)))
                )
        );
        add(MonsterEntities.SPIKED_SLIME.get(), slimeCommon(-10644993, 100F / 10000, 100F / 7000)
        );
        add(MonsterEntities.SPIKED_ICE_SLIME.get(), slimeCommon(-10628609, 100F / 10000, 100F / 7000)
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 150, LootItem.lootTableItem(FoodItems.ICE_CREAM.get()))
                        ))
                        .apply(random0To1)
                )
        );
        add(MonsterEntities.SPIKED_JUNGLE_SLIME.get(), slimeCommon(-6570130, 100F / 10000, 100F / 7000)
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(MaterialItems.STINGER.get()))
                        .apply(random0To1)
                        .when(() -> new DifficultyChanceLootItemCondition(50 / 100F, 100 / 100F))
                )
        );
        add(MonsterEntities.BLUE_JELLYFISH.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(TCItems.JELLYFISH_NECKLACE).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.01F)))
                )
        );
        add(MonsterEntities.PINK_JELLYFISH.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(TCItems.JELLYFISH_NECKLACE).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.01F)))
                )
        );
        // 肉后怪
        add(MonsterEntities.WYVERN.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(ModItems.GOLD_COIN)).apply(SetItemCountFunction.setCount(ConstantValue.exactly(2)))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(MaterialItems.SOUL_OF_FLIGHT)).apply(SetItemCountFunction.setCount(UniformGenerator.between(10, 20))).apply(random0To1)
                )
        );
        add(MonsterEntities.PIXIE.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(TCItems.FAST_CLOCK)).when(() -> new DifficultyChanceLootItemCondition(1 / 100F, 1.99F / 100F))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(AccessoryItems.MEGAPHONE)).when(() -> new DifficultyChanceLootItemCondition(1 / 100F, 1.99F / 100F))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(MaterialItems.PIXIE_DUST)).apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 3))).apply(random0To1)
                )
        );
        add(MonsterEntities.WRAITH.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(TCItems.FAST_CLOCK)).when(() -> new DifficultyChanceLootItemCondition(1 / 100F, 1.99F / 100F))
                )
        );
        // 血水母 在泰拉普通世界无掉落（怪物肉仅限特殊种子），不建表
        // 蘑菇鱼 无掉落物（仅钱币），掉落表已齐全
        add(MonsterEntities.FUNGO_FISH.get(), LootTable.lootTable());
        add(MonsterEntities.GREEN_JELLYFISH.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(AccessoryItems.MEGAPHONE)).when(() -> new DifficultyChanceLootItemCondition(1 / 100F, 1.99F / 100F))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(TCItems.JELLYFISH_NECKLACE).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.01F)))
                )
        );
        add(MonsterEntities.LUMINOUS_SLIME.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(SummonItems.SLIME_STAFF).when(difficultyLootChance(100F / 10000, 100F / 7000)).setQuality(14))
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 150, LootItem.lootTableItem(FoodItems.APPLE_PIE))
                        )).apply(random0To1)
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(MaterialItems.GEL))
                        .apply(random0To1)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2)))
                        .apply(setGelColor(-4040988))
                )
        );
        add(MonsterEntities.CRIMSLIME.get(), corruptionSlimeLoot(-3386287));
        add(MonsterEntities.CORRUPT_SLIME.get(), corruptionSlimeLoot(-6522185));
        // 宝箱怪
        add(MonsterEntities.WOODEN_MIMIC.get(), mimicCommon()
        );
        add(MonsterEntities.GOLDEN_MIMIC.get(), mimicCommon()
        );
        add(MonsterEntities.SHADOW_MIMIC.get(), mimicCommon()
        );
        add(MonsterEntities.ICE_MIMIC.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        /// 冰雪弓
                        .add(LootItem.lootTableItem(ManaWeaponItems.FLOWER_OF_FROST))
                        /// 冰雪弓
                        .add(LootItem.lootTableItem(BowItems.ICE_BOW))
                )
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(ModItems.GOLD_COIN)
                        .apply(SetItemCountFunction.setCount(ConstantValue.exactly(25)))
                ))
        );
        // todo秘密种子冰雪宝箱怪使用这个common
        /*
        add(MonsterEntities.ICE_MIMIC.get(),LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        // 玩具雪橇
                        // 冰雪弓
                        .add(LootItem.lootTableItem(TCItems.ICE_SKATES))
                        .add(LootItem.lootTableItem(TCItems.FLURRY_BOOTS))
                        .add(LootItem.lootTableItem(BoomerangItems.ICE_BOOMERANG))
                        .add(LootItem.lootTableItem(SwordItems.ICE_BLADE))
                        .add(LootItem.lootTableItem(TCItems.BLIZZARD_IN_A_BOTTLE))
                )
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(ModItems.GOLD_COIN)
                        .apply(SetItemCountFunction.setCount(ConstantValue.exactly(2)))
                ))
        );
        */
        add(MonsterEntities.CRIMSON_MIMIC.get(), bigMimicCommon()
                .withPool(LootPool.lootPool()
                        // 夺命杖
                        // 飞镖手枪
                        .add(PercentageLootEntry.exclusive(false,
                                PercentageLootEntry.rule(20, LootItem.lootTableItem(HookItems.TENDON_HOOK)),
                                PercentageLootEntry.rule(20, LootItem.lootTableItem(SwordItems.FETID_BAGHNAKHS)),
                                PercentageLootEntry.rule(20, LootItem.lootTableItem(TCItems.FLESH_KNUCKLES))
                        ))
                )
        );
        add(MonsterEntities.CORRUPT_MIMIC.get(), bigMimicCommon()
                .withPool(LootPool.lootPool()
                        // 爬藤怪法杖
                        // 飞镖步枪
                        .add(PercentageLootEntry.exclusive(false,
                                PercentageLootEntry.rule(20, LootItem.lootTableItem(FlailItems.CHAIN_GUILLOTINES)),
                                PercentageLootEntry.rule(20, LootItem.lootTableItem(HookItems.WORM_HOOK)),
                                PercentageLootEntry.rule(20, LootItem.lootTableItem(TCItems.PUTRID_SCENT))
                        ))
                )
        );
        add(MonsterEntities.HALLOWED_MIMIC.get(), bigMimicCommon()
                .withPool(LootPool.lootPool()
                        // 飞刀
                        .add(PercentageLootEntry.exclusive(false,
                                PercentageLootEntry.rule(20, LootItem.lootTableItem(ManaWeaponItems.CRYSTAL_VILE_SHARD)),
                                PercentageLootEntry.rule(20, LootItem.lootTableItem(BowItems.DAEDALUS_STORM_BOW)),
                                PercentageLootEntry.rule(20, LootItem.lootTableItem(HookItems.ILLUMINANT_HOOK))
                        ))
                )
        );
        add(MonsterEntities.JUNGLE_MIMIC.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 3, LootItem.lootTableItem(TCItems.FART_IN_A_JAR).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 3, LootItem.lootTableItem(ManaWeaponItems.GOLDEN_SHOWER).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 3, LootItem.lootTableItem(NatureBlocks.POO).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                )
                // 天使雕像
                // 水枪
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 3, LootItem.lootTableItem(ConsumableItems.SPARKLE_SLIME_BALLOON.get()).apply(SetItemCountFunction.setCount(ConstantValue.exactly(69))))
                        ))
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 3, LootItem.lootTableItem(Items.COAL).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(5, 15))))
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 3, LootItem.lootTableItem(PotionItems.RED_POTION).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(3, 5))))
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 3, LootItem.lootTableItem(PotionItems.STINK_POTION).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(5, 10))))

                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 3, LootItem.lootTableItem(BaitItems.MASTER_BAIT).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 4))))
        );
        add(MonsterEntities.MUMMY.get(), mummyCommon()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(TCItems.FAST_CLOCK).when(difficultyLootChance(1.0F, 1.99F)))
                )
        );
        add(MonsterEntities.DARK_MUMMY.get(), mummyCommon()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(TCItems.BLINDFOLD).when(difficultyLootChance(1.0F, 1.99F)))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(AccessoryItems.MEGAPHONE).when(difficultyLootChance(1.0F, 1.99F)))
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(10, LootItem.lootTableItem(MaterialItems.DARK_SHARD).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                )
        );
        add(MonsterEntities.BLOOD_MUMMY.get(), mummyCommon()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(TCItems.BLINDFOLD).when(difficultyLootChance(1.0F, 1.99F)))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(AccessoryItems.MEGAPHONE).when(difficultyLootChance(1.0F, 1.99F)))
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(10, LootItem.lootTableItem(MaterialItems.DARK_SHARD).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                )
        );
        add(MonsterEntities.LIGHT_MUMMY.get(), mummyCommon()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(TCItems.TRIFOLD_MAP).when(difficultyLootChance(1.0F, 1.99F)))
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(10, LootItem.lootTableItem(MaterialItems.LIGHT_SHARD).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                )
        );
        add(MonsterEntities.DERPLING.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 * 25 / 1000, LootItem.lootTableItem(FoodItems.GRAPE))
                        ))
                        .apply(random0To1)
                )
        );
        // 蛇蜥怪 缺少未加入物品：远古号角(Ancient Horn, 2%)（坚固化石已实现）
        add(MonsterEntities.BASILISK.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(MaterialItems.STURDY_FOSSIL)).apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 3)))));
        add(MonsterEntities.GHOUL.get(), ghoulCommon()
        );
        add(MonsterEntities.VILE_GHOUL.get(), ghoulCommon()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(0, LootItem.lootTableItem(MaterialItems.DARK_SHARD).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 15, LootItem.lootTableItem(MaterialItems.DARK_SHARD).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 3, LootItem.lootTableItem(ModBlocks.CURSED_FLAME).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 3)))
                )
        );
        add(MonsterEntities.TAINTED_GHOUL.get(), ghoulCommon()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(0, LootItem.lootTableItem(MaterialItems.DARK_SHARD).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 15, LootItem.lootTableItem(MaterialItems.DARK_SHARD).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 3, LootItem.lootTableItem(MaterialItems.ICHOR).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 3)))
                )
        );
        add(MonsterEntities.DREAMER_GHOUL.get(), ghoulCommon()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 15, LootItem.lootTableItem(MaterialItems.LIGHT_SHARD).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                )
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 3, LootItem.lootTableItem(MaterialItems.ICHOR).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 3)))
                )
        );
        add(MonsterEntities.SAND_POACHER.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 30, LootItem.lootTableItem(FoodItems.FRIED_EGG))
                        ))
                        .apply(random0To1)
                )
        );
        add(MonsterEntities.GIANT_TORTOISE.get(), LootTable.lootTable().withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 12, LootItem.lootTableItem(MaterialItems.TURTLE_SHELL).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                )
        );
        add(MonsterEntities.GIANT_FLYING_FOX.get(), batCommon()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(FoodItems.GRAPE).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.025F)))
                ));
        add(MonsterEntities.CORRUPTOR.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 * 33 / 99, LootItem.lootTableItem(MaterialItems.ROTTEN_CHUNK).setWeight(33).setQuality(1))
                        )).apply(random0To1)
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(TCItems.VITAMINS).when(difficultyLootChance(1.0F, 1.99F)))
                )
        );
        add(MonsterEntities.SLIMER.get(), LootTable.lootTable());
        add(MonsterEntities.WINGLESS_SLIMER.get(), corruptionSlimeLoot(-6522185));
        add(MonsterEntities.BLOOD_FEEDER.get(), LootTable.lootTable());
        add(MonsterEntities.UNICORN.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(MaterialItems.UNICORN_HORN)))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(MountItems.BLESSED_APPLE))
                        .when(() -> new DifficultyChanceLootItemCondition(1.0F / 40.0F, 1.0F / 30.0F))));
        add(MonsterEntities.GASTROPOD.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(MaterialItems.GEL))
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(5, 10)))
                        .apply(random0To1)));
        // 混沌精 缺少未加入物品：混乱之杖(Rod of Discord, 0.25%)（苹果派已实现，需要补 0.67% 概率）
        add(MonsterEntities.CHAOS_ELEMENTAL.get(), LootTable.lootTable()
                // 混沌传送杖
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(100.0 / 150, LootItem.lootTableItem(FoodItems.APPLE_PIE))
                        )).apply(random0To1)
                )
        );
        add(MonsterEntities.ENCHANTED_SWORD.get(), LootTable.lootTable());
        // TODO 圣骑士锤、狙击步枪、特警头盔和火箭发射器待物品注册后补入。
        add(MonsterEntities.PALADIN.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(FoodItems.BBQ_RIBS).when(LootingScaledChanceLootItemCondition.lootingScaledChance(1F / 7))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(TCItems.PALADINS_SHIELD).when(difficultyLootChance(10, 19)))));
        add(MonsterEntities.BONE_LEE.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(FoodItems.COFFEE).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.1F))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(TCItems.TABI).when(difficultyLootChance(100F / 12, 2300F / 144))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(TCItems.BLACK_BELT).when(difficultyLootChance(100F / 12, 2300F / 144)))));
        add(MonsterEntities.SKELETON_SNIPER.get(), dungeonGunnerLoot()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(TCItems.RIFLE_SCOPE).when(difficultyLootChance(100F / 12, 2300F / 144)))));
        add(MonsterEntities.TACTICAL_SKELETON.get(), dungeonGunnerLoot()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(GunItems.TACTICAL_SHOTGUN).when(difficultyLootChance(100F / 12, 2300F / 144)))));
        add(MonsterEntities.SKELETON_COMMANDO.get(), dungeonGunnerLoot());
        // TODO 三系法师的暗影束法杖、狱火叉和幽魂法杖。
        add(MonsterEntities.RAGGED_CASTER.get(), LootTable.lootTable());
        add(MonsterEntities.RAGGED_CASTER_OPEN_COAT.get(), LootTable.lootTable());
        add(MonsterEntities.NECROMANCER.get(), LootTable.lootTable());
        add(MonsterEntities.NECROMANCER_ARMORED.get(), LootTable.lootTable());
        add(MonsterEntities.DIABOLIST.get(), LootTable.lootTable());
        add(MonsterEntities.DIABOLIST_WHITE.get(), LootTable.lootTable());
        // TODO 装甲骷髅共用的骨羽、瓶中精灵、磁球、钥匙剑；晨星按源码 1/200（专家额外一次重抽）加入全部 12 种装甲骷髅。
        add(MonsterEntities.RUSTY_ARMORED_BONES_AXE.get(), LootTable.lootTable().withPool(LootPool.lootPool().add(LootItem.lootTableItem(AccessoryItems.ADHESIVE_BANDAGE).when(difficultyLootChance(1, 1.99F)))).withPool(morningStarPool()));
        add(MonsterEntities.RUSTY_ARMORED_BONES_FLAIL.get(), LootTable.lootTable().withPool(LootPool.lootPool().add(LootItem.lootTableItem(AccessoryItems.ADHESIVE_BANDAGE).when(difficultyLootChance(1, 1.99F)))).withPool(morningStarPool()));
        add(MonsterEntities.RUSTY_ARMORED_BONES_SWORD.get(), LootTable.lootTable().withPool(LootPool.lootPool().add(LootItem.lootTableItem(AccessoryItems.ADHESIVE_BANDAGE).when(difficultyLootChance(1, 1.99F)))).withPool(morningStarPool()));
        add(MonsterEntities.RUSTY_ARMORED_BONES_SWORD_NO_ARMOR.get(), LootTable.lootTable().withPool(LootPool.lootPool().add(LootItem.lootTableItem(AccessoryItems.ADHESIVE_BANDAGE).when(difficultyLootChance(1, 1.99F)))).withPool(morningStarPool()));
        add(MonsterEntities.BLUE_ARMORED_BONES.get(), LootTable.lootTable().withPool(LootPool.lootPool().add(LootItem.lootTableItem(AccessoryItems.ARMOR_POLISH).when(difficultyLootChance(1, 1.99F)))).withPool(morningStarPool()));
        add(MonsterEntities.BLUE_ARMORED_BONES_MACE.get(), LootTable.lootTable().withPool(LootPool.lootPool().add(LootItem.lootTableItem(AccessoryItems.ARMOR_POLISH).when(difficultyLootChance(1, 1.99F)))).withPool(morningStarPool()));
        add(MonsterEntities.BLUE_ARMORED_BONES_NO_PANTS.get(), LootTable.lootTable().withPool(LootPool.lootPool().add(LootItem.lootTableItem(AccessoryItems.ARMOR_POLISH).when(difficultyLootChance(1, 1.99F)))).withPool(morningStarPool()));
        add(MonsterEntities.BLUE_ARMORED_BONES_SWORD.get(), LootTable.lootTable().withPool(LootPool.lootPool().add(LootItem.lootTableItem(AccessoryItems.ARMOR_POLISH).when(difficultyLootChance(1, 1.99F)))).withPool(morningStarPool()));
        add(MonsterEntities.HELL_ARMORED_BONES.get(), LootTable.lootTable().withPool(morningStarPool()));
        add(MonsterEntities.HELL_ARMORED_BONES_SPIKE_SHIELD.get(), LootTable.lootTable().withPool(morningStarPool()));
        add(MonsterEntities.HELL_ARMORED_BONES_MACE.get(), LootTable.lootTable().withPool(morningStarPool()));
        add(MonsterEntities.HELL_ARMORED_BONES_SWORD.get(), LootTable.lootTable().withPool(morningStarPool()));
        // TODO 远古死灵头盔与骨棒。
        // TODO 补齐缺失的专属掉落与物品解锁图鉴条件。
        add(MonsterEntities.BLOOD_SQUID.get(), LootTable.lootTable());
        add(MonsterEntities.DREADNAUTILUS.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(SummonItems.SANGUINE_STAFF).when(difficultyLootChance(50, 100))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(ConsumableItems.BLOOD_TEAR).when(difficultyLootChance(50, 100)))));
        add(MonsterEntities.HEMOGOBLIN_SHARK.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(HamaxeItems.HAEMORRHAXE).when(LootItemRandomChanceCondition.randomChance(0.125F))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(ConsumableItems.BLOOD_TEAR).when(LootItemRandomChanceCondition.randomChance(0.04F)))));
        add(MonsterEntities.WANDERING_EYE.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(MaterialItems.BLACK_LENS).when(LootItemRandomChanceCondition.randomChance(0.01F))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(MaterialItems.LENS).when(LootItemRandomChanceCondition.randomChance(1F / 3)))));
        add(MonsterEntities.PIGRON_CORRUPTION.get(), pigronLoot());
        add(MonsterEntities.PIGRON_CRIMSON.get(), pigronLoot());
        add(MonsterEntities.PIGRON_HALLOW.get(), pigronLoot());
        add(MonsterEntities.SNOW_BALLA.get(), legionLoot());
        add(MonsterEntities.MISTER_STABBY.get(), legionLoot());
        add(MonsterEntities.SNOWMAN_GANGSTA.get(), legionLoot());
        add(MonsterEntities.GLARE.get(), LootTable.lootTable());
        add(MonsterEntities.HALLOW_GLARE.get(), LootTable.lootTable());
        add(MonsterEntities.BLAST_SPIRIT.get(), LootTable.lootTable());
        add(MonsterEntities.ICE_MELON_GOLEM.get(), LootTable.lootTable());
        add(MonsterEntities.PARROTERA.get(), LootTable.lootTable());
        add(MonsterEntities.EBONY_LORD.get(), LootTable.lootTable());
        add(MonsterEntities.LIBRARIAN_SKELETON.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(ConsumableItems.DUNGEON_DEMON_BONE).apply(count2To6).setWeight(193))
                        .add(LootItem.lootTableItem(ToolItems.GOLDEN_DUNGEON_KEY).setWeight(3))
                        .add(LootItem.lootTableItem(TCItems.TALLY_COUNTER).setWeight(2)))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(AccessoryItems.CLOTHIER_VOODOO_DOLL).when(LootingScaledChanceLootItemCondition.lootingScaledChance(1F / 300)))));
        add(MonsterEntities.ARCH_WYVERN.get(), LootTable.lootTable());
        LootPool.Builder rainbowSheep = LootPool.lootPool()
                .add(LootItem.lootTableItem(Items.MUTTON)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 2.0F)))
                        .apply(SmeltItemFunction.smelted().when(shouldSmeltLoot()))
                        .apply(LootingEnchantFunction.lootingMultiplier(UniformGenerator.between(0.0F, 1.0F))));
        add(ModEntities.RAINBOW_SHEEP.get(), LootTable.lootTable().withPool(rainbowSheep));
        add(ModEntities.RAINBOW_SHEEP.get(), ModLootTables.SHEEP_RAINBOW_WOOL, LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(DecorativeBlocks.RAINBOW_WOOL)))
                .withPool(rainbowSheep)
        );
        // 史莱姆女皇
        add(BossEntities.QUEEN_SLIME.get(), LootTable.lootTable().withPool(LootPool.lootPool().add(LootItem.lootTableItem(ConsumableItems.SPARKLE_SLIME_BALLOON).apply(SetItemCountFunction.setCount(UniformGenerator.between(25, 75))))));
        // 猪龙鱼公爵：电鳗（源码七选一，1/7）
        add(BossEntities.DUKE_FISHRON.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(PercentageLootEntry.exclusive(false,
                        PercentageLootEntry.rule(100.0 / 7, LootItem.lootTableItem(WhipItems.ELECTRIC_EEL))))));
        // 光之女皇：万花筒（源码四选一，1/4）
        add(BossEntities.EMPRESS_OF_LIGHT.get(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(PercentageLootEntry.exclusive(false,
                        PercentageLootEntry.rule(25, LootItem.lootTableItem(WhipItems.KALEIDOSCOPE))))));
        // 月亮领主与南瓜王尚未加入实体，私有物、暗黑收割的掉落表待对应实体加入后补写。
    }

    private AnyOfCondition.Builder shouldSmeltLoot() {
        return AnyOfCondition.anyOf(
                LootItemEntityPropertyCondition.hasProperties(LootContext.EntityTarget.THIS, EntityPredicate.Builder.entity().flags(EntityFlagsPredicate.Builder.flags().setOnFire(true).build())),
                LootItemEntityPropertyCondition.hasProperties(
                        LootContext.EntityTarget.DIRECT_KILLER,
                        EntityPredicate.Builder.entity().equipment(EntityEquipmentPredicate.Builder.equipment().mainhand(ItemPredicate.Builder.item().hasEnchantment(new EnchantmentPredicate(Enchantments.FIRE_ASPECT, MinMaxBounds.Ints.ANY)).build()).build())
                )
        );
    }

    private static LootTable.Builder ghoulCommon() {
        return LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(10, LootItem.lootTableItem(MaterialItems.ANCIENT_CLOTH).apply(LootingBonusCountFunction.lootingBonusCount()))
                        ))
                );
    }

    private static LootTable.Builder mummyCommon() {
        return LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(VanityArmorItems.MUMMY_MASK).when(LootingScaledChanceLootItemCondition.lootingScaledChance(1F / 75)))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(VanityArmorItems.MUMMY_SHIRT).when(LootingScaledChanceLootItemCondition.lootingScaledChance(1F / 75)))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(VanityArmorItems.MUMMY_PANTS).when(LootingScaledChanceLootItemCondition.lootingScaledChance(1F / 75)))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(VanityArmorItems.MUMMY_SHOES).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.0133F)))
                );
    }

    private static LootTable.Builder mimicCommon() {
        return LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(HookItems.DUAL_HOOK))
                        .add(LootItem.lootTableItem(ManaWeaponItems.MAGIC_DAGGER))
                        .add(LootItem.lootTableItem(AccessoryItems.PHILOSOPHERS_STONE))
                        .add(LootItem.lootTableItem(TCItems.TITAN_GLOVE))
                        .add(LootItem.lootTableItem(TCItems.STAR_CLOAK))
                        .add(LootItem.lootTableItem(TCItems.CROSS_NECKLACE))
                )
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(ModItems.GOLD_COIN)
                        .apply(SetItemCountFunction.setCount(ConstantValue.exactly(25)))
                ));
    }

    private static LootTable.Builder bigMimicCommon() {
        return LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(PotionItems.GREATER_HEALING_POTION)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(5, 10)))
                ))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(PotionItems.GREATER_MANA_POTION)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(5, 15)))
                ))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(ModItems.SILVER_COIN)
                        .apply(SetItemCountFunction.setCount(ConstantValue.exactly(7)))
                ))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(ModItems.GOLD_COIN)
                        .apply(SetItemCountFunction.setCount(ConstantValue.exactly(7)))
                ));
    }


    private static LootTable.Builder batCommon() {
        return LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(TCItems.DEPTH_METER).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.01F)))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(SwordItems.BAT_BAT).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.003F)).setQuality(1))
                );
    }

    // 复用凝胶和携带物掉落；法杖概率按普通、专家分别填写百分比，沙漠史莱姆使用自己的数值。
    private LootTable.Builder slimeCommon(int gelColor, float normalPercent, float expertPercent) {
        LootItemConditionalFunction.Builder<?> random0To1 = LootingEnchantFunction.lootingMultiplier(UniformGenerator.between(0.0F, 1.0F));
        return LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false,
                                PercentageLootEntry.rule(5, LootTableReference.lootTableReference(ModLootTables.SLIME_CARRY))
                        ))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(SummonItems.SLIME_STAFF).when(difficultyLootChance(normalPercent, expertPercent)).setQuality(1))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(MaterialItems.GEL))
                        .apply(random0To1)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2)))
                        .apply(setGelColor(gelColor))
                );
    }

    // 岩浆史莱姆不携带额外物品也不掉落凝胶，只保留其独立的稀有史莱姆法杖掉落。
    //
    private LootTable.Builder lavaSlimeLoot() {
        return LootTable.lootTable().withPool(LootPool.lootPool()
                .add(LootItem.lootTableItem(SummonItems.SLIME_STAFF).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.000125F)))
        );
    }

    // 史莱姆之母不携带随机物品，但保留凝胶、史莱姆法杖和指南针掉落。
    //
    private LootTable.Builder motherSlimeLoot() {
        LootItemConditionalFunction.Builder<?> random0To1 = LootingEnchantFunction.lootingMultiplier(UniformGenerator.between(0.0F, 1.0F));
        return LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(SummonItems.SLIME_STAFF).when(difficultyLootChance(100F / 10000, 100F / 7000)))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(MaterialItems.GEL))
                        .apply(random0To1)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2)))
                        .apply(setGelColor(-7697782)))
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(TCItems.COMPASS).when(LootingScaledChanceLootItemCondition.lootingScaledChance(2 / 100F)))
                );
    }

    private LootTable.Builder blackSlimeLoot() {
        return slimeCommon(-7697782, 100F / 10000, 100F / 7000)
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(TCItems.COMPASS).when(LootingScaledChanceLootItemCondition.lootingScaledChance(0.01F)))
                );
    }

    // 腐化、猩红和恶翼史莱姆族系共用凝胶、黑暗免疫饰品与史莱姆法杖掉落。
    //
    private LootTable.Builder corruptionSlimeLoot(int gelColor) {
        LootItemConditionalFunction.Builder<?> random0To1 = LootingEnchantFunction.lootingMultiplier(UniformGenerator.between(0.0F, 1.0F));
        return LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(SummonItems.SLIME_STAFF).when(difficultyLootChance(100F / 10000, 100F / 7000)))
                )
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(MaterialItems.GEL))
                        .apply(random0To1)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 4)))
                        .apply(setGelColor(gelColor)))
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(TCItems.BLINDFOLD).when(difficultyLootChance(1.0F, 1.99F)))
                );
    }

    private static LootItemConditionalFunction.Builder<?> setGelColor(int color) {
        CompoundTag component = new CompoundTag();
        component.putInt("color", color);
        CompoundTag components = new CompoundTag();
        components.put("confluence_magic_lib:nbt", component);
        CompoundTag stackTag = new CompoundTag();
        stackTag.put(IPortItemStack.DATA_COMPONENTS, components);
        return SetNbtFunction.setTag(stackTag);
    }

    private LootTable.Builder pirateCommon(int multiplier) {
        return LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(AccessoryItems.LUCKY_COIN))
                        .when(LootItemRandomChanceCondition.randomChance(0.0005F * multiplier)))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(AccessoryItems.DISCOUNT_CARD))
                        .when(LootItemRandomChanceCondition.randomChance(0.001F * multiplier)))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(AccessoryItems.GOLD_RING))
                        .when(LootItemRandomChanceCondition.randomChance(0.002F * multiplier)));
    }

    // 尖球概率直接填写百分比；普通哥布林计入鱼叉枪失败链，扩展哥布林保留原概率。
    private LootTable.Builder goblinCommon(float chancePercent) {
        LootItemConditionalFunction.Builder<?> count1To5 = SetItemCountFunction.setCount(UniformGenerator.between(1, 5));
        LootItemConditionalFunction.Builder<?> random0To1 = LootingEnchantFunction.lootingMultiplier(UniformGenerator.between(0.0F, 1.0F));
        return LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(PercentageLootEntry.independent(false, PercentageLootEntry.rule(chancePercent,
                                LootItem.lootTableItem(ConsumableItems.SPIKY_BALL)))).apply(count1To5).apply(random0To1)
                );
    }


    private static LootPool.Builder morningStarPool() {
        return LootPool.lootPool().add(LootItem.lootTableItem(WhipItems.MORNING_STAR)
                .when(difficultyLootChance(0.5F, 0.9975F)));
    }

    // 按难度选择百分比概率，并保留原有抢夺倍率；1、1.99 分别表示普通 1% 和专家 1.99%。
    private static LootItemCondition.Builder difficultyLootChance(float normalPercent, float expertPercent) {
        return AnyOfCondition.anyOf(
                AllOfCondition.allOf(() -> new DifficultyChanceLootItemCondition(1, 0),
                        LootingScaledChanceLootItemCondition.lootingScaledChance(normalPercent / 100F)),
                AllOfCondition.allOf(() -> new DifficultyChanceLootItemCondition(0, 1),
                        LootingScaledChanceLootItemCondition.lootingScaledChance(expertPercent / 100F)));
    }

    @Override
    protected Stream<EntityType<?>> getKnownEntityTypes() {
        return ModEntities.getEntities().stream().flatMap(r -> r.getEntries().stream()).map(RegistryObject::get);
    }

    @Override
    public void generate(BiConsumer<ResourceLocation, LootTable.Builder> output) {
        generate();
        EntityLootSubProviderAccessor accessor = (EntityLootSubProviderAccessor) (Object) this;
        Set<ResourceLocation> set = new HashSet<>();
        getKnownEntityTypes().map(EntityType::builtInRegistryHolder).forEach(holder -> {
            EntityType<?> entityType = holder.value();
            if (entityType.isEnabled(accessor.getAllowed())) {
                if (canHaveLootTable(entityType)) {
                    Map<ResourceLocation, LootTable.Builder> map = accessor.getMap().remove(entityType);
                    if (map != null) {
                        map.forEach((key, builder) -> {
                            if (!set.add(key)) {
                                throw new IllegalStateException(String.format(Locale.ROOT, "Duplicate loottable '%s' for '%s'", key, holder.key().location()));
                            } else {
                                output.accept(key, builder);
                            }
                        });
                    }
                } else {
                    Map<ResourceLocation, LootTable.Builder> map1 = accessor.getMap().remove(entityType);
                    if (map1 != null) {
                        throw new IllegalStateException(String.format(
                                Locale.ROOT,
                                "Weird loottables '%s' for '%s', not a LivingEntity so should not have loot",
                                map1.keySet().stream().map(ResourceLocation::toString).collect(Collectors.joining(",")),
                                holder.key().location()
                        ));
                    }
                }
            }
        });
        if (!accessor.getMap().isEmpty()) {
            throw new IllegalStateException("Created loot tables for entities not supported by datapack: " + accessor.getMap().keySet());
        }
    }

    private LootTable.Builder legionLoot() {
        return LootTable.lootTable().withPool(LootPool.lootPool()
                .add(LootItem.lootTableItem(Items.SNOW_BLOCK)).apply(SetItemCountFunction.setCount(UniformGenerator.between(5, 10))));
    }

    private LootTable.Builder pigronLoot() {
        // TODO 补齐火腿棍与大风天猪龙风筝。
        return LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(FoodItems.BACON).when(LootItemRandomChanceCondition.randomChance(1F / 15))))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(MinecartItems.PIGRON_MINECART).when(LootItemRandomChanceCondition.randomChance(0.01F))));
    }

    private LootTable.Builder dungeonGunnerLoot() {
        return LootTable.lootTable().withPool(LootPool.lootPool().add(LootItem.lootTableItem(FoodItems.BBQ_RIBS).when(LootingScaledChanceLootItemCondition.lootingScaledChance(1F / 21))));
    }

}
