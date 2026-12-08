package org.confluence.mod.common.data.gen.loot.modifiers;

import net.minecraft.ChatFormatting;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.functions.SetLoreFunction;
import net.minecraft.world.level.storage.loot.functions.SetNameFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.data.GamePhase;
import org.confluence.mod.common.init.item.*;
import org.confluence.mod.common.loot.GamePhaseLootItemCondition;
import org.confluence.mod.common.loot.PercentageLootEntry;
import org.confluence.mod.common.soulcerer.skill.SoulSkillParameters;
import org.confluence.terra_curio.common.init.TCItems;
import org.mesdag.portlib.PortLib;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;


/// Generates chests loot tables into loot_modifier path specified by ModLootModifiersProvider i.e. confluence/loot_table/with/chests/bat.json
///
/// @see org.confluence.mod.common.data.gen.ModLootModifiersProvider
public class AddChestLootConfluenceSubProvider implements LootTableSubProvider, SyntheticLootTableProvider {
    public AddChestLootConfluenceSubProvider() {}

    public List<AddedChestLoot> getAddedEntitiesLoot() {
        List<AddedChestLoot> entries = new ArrayList<>();
        entries.add(new AddedChestLoot(BuiltInLootTables.SIMPLE_DUNGEON,
                LootTable.lootTable().withPool(LootPool.lootPool()
                        .when(LootItemRandomChanceCondition.randomChance(SoulSkillParameters.LOOT_CHANCE_PERCENT / 100.0F))
                        .add(LootItem.lootTableItem(SoulItems.BROKEN_GLIMMER).setWeight(SoulSkillParameters.LOOT_WEIGHT)
                                .apply(SetItemCountFunction.setCount(ConstantValue.exactly(SoulSkillParameters.LOOT_COUNT)))))));
        entries.add(new AddedChestLoot(
                BuiltInLootTables.ABANDONED_MINESHAFT,
                LootTable.lootTable()
                        .withPool(LootPool.lootPool().setRolls(UniformGenerator.between(1, 1))
                                .add(PercentageLootEntry.exclusive(false,
                                        PercentageLootEntry.rule(25, LootItem.lootTableItem(MaterialItems.SILVER_INGOT)
                                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(4, 7)))),
                                        PercentageLootEntry.rule(25, LootItem.lootTableItem(MaterialItems.TUNGSTEN_INGOT)
                                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(4, 7))))
                                )))
                        .withPool(LootPool.lootPool().setRolls(UniformGenerator.between(1, 1))
                                .add(PercentageLootEntry.exclusive(false,
                                        PercentageLootEntry.rule(25, LootItem.lootTableItem(Items.IRON_INGOT)
                                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(4, 7)))),
                                        PercentageLootEntry.rule(25, LootItem.lootTableItem(MaterialItems.LEAD_INGOT)
                                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(4, 7))))
                                )))
                        .withPool(LootPool.lootPool().setRolls(UniformGenerator.between(1, 1))
                                .add(PercentageLootEntry.exclusive(false,
                                        PercentageLootEntry.rule(25, LootItem.lootTableItem(Items.ARROW)
                                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(20, 35)))),
                                        PercentageLootEntry.rule(25, LootItem.lootTableItem(ConsumableItems.SHURIKEN)
                                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(20, 35))))
                                )))
                        .withPool(LootPool.lootPool().setRolls(UniformGenerator.between(1, 1))
                                .add(PercentageLootEntry.independent(false,
                                        PercentageLootEntry.rule(50, LootItem.lootTableItem(PotionItems.LESSER_HEALING_POTION)
                                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(3, 5))))
                                )))
                        .withPool(LootPool.lootPool().setRolls(UniformGenerator.between(1, 1))
                                .add(PercentageLootEntry.exclusive(false,
                                        PercentageLootEntry.rule(100.0 * 2 / 27, LootItem.lootTableItem(PotionItems.SHINE_POTION)
                                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2)))),
                                        PercentageLootEntry.rule(100.0 * 2 / 27, LootItem.lootTableItem(PotionItems.REGENERATION_POTION)
                                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2)))),
                                        PercentageLootEntry.rule(100.0 * 2 / 27, LootItem.lootTableItem(PotionItems.NIGHT_OWL_POTION)
                                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2)))),
                                        PercentageLootEntry.rule(100.0 * 2 / 27, LootItem.lootTableItem(PotionItems.ARCHERY_POTION)
                                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2)))),
                                        PercentageLootEntry.rule(100.0 * 2 / 27, LootItem.lootTableItem(PotionItems.MINING_POTION)
                                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2)))),
                                        PercentageLootEntry.rule(100.0 * 2 / 27, LootItem.lootTableItem(PotionItems.SWIFTNESS_POTION)
                                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2)))),
                                        PercentageLootEntry.rule(100.0 * 2 / 27, LootItem.lootTableItem(PotionItems.GILLS_POTION)
                                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2)))),
                                        PercentageLootEntry.rule(100.0 * 2 / 27, LootItem.lootTableItem(PotionItems.DANGERSENSE_POTION)
                                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2)))),
                                        PercentageLootEntry.rule(100.0 * 2 / 27, LootItem.lootTableItem(PotionItems.HUNTER_POTION)
                                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                                )))
                        .withPool(LootPool.lootPool().setRolls(UniformGenerator.between(1, 1))
                                .add(LootItem.lootTableItem(Items.TORCH).setWeight(1)
                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(10, 20)))))
                        .withPool(LootPool.lootPool().setRolls(UniformGenerator.between(1, 1))
                                .add(PercentageLootEntry.independent(false,
                                        PercentageLootEntry.rule(100.0 * 2 / 3, LootItem.lootTableItem(PotionItems.RECALL_POTION)
                                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                                )))
                        .withPool(LootPool.lootPool().setRolls(UniformGenerator.between(1, 1))
                                .add(PercentageLootEntry.independent(false,
                                        PercentageLootEntry.rule(50, LootItem.lootTableItem(ModItems.SILVER_COIN)
                                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(5, 8))))
                                )))
        ));
        entries.add(new AddedChestLoot(
                BuiltInLootTables.DESERT_PYRAMID,
                LootTable.lootTable().withPool(
                        LootPool.lootPool()
                                .add(LootItem.lootTableItem(TCItems.DUNERIDER_BOOTS)
                                        .when(LootItemRandomChanceCondition.randomChance(0.3f)))
                                .add(LootItem.lootTableItem(TCItems.SANDSTORM_IN_A_BOTTLE)
                                        .when(LootItemRandomChanceCondition.randomChance(0.3f)))
                                .add(LootItem.lootTableItem(TCItems.FLYING_CARPET)
                                        .when(LootItemRandomChanceCondition.randomChance(0.3f)))
                )
        ));
        entries.add(new AddedChestLoot(
                BuiltInLootTables.JUNGLE_TEMPLE,
                LootTable.lootTable().withPool(
                        LootPool.lootPool()
                                .add(LootItem.lootTableItem(TCItems.FERAL_CLAWS)
                                        .when(LootItemRandomChanceCondition.randomChance(0.25f))
                                ).add(LootItem.lootTableItem(TCItems.ANKLET_OF_THE_WIND)
                                        .when(LootItemRandomChanceCondition.randomChance(0.25f))
                                )
                )
        ));
        entries.add(new AddedChestLoot(BuiltInLootTables.RUINED_PORTAL,
                LootTable.lootTable().withPool(LootPool.lootPool().add(LootItem.lootTableItem(ModItems.MYSTERIOUS_NOTE).apply(
                        SetLoreFunction.setLore().setReplace(true)
                                .addLine(Component.translatable("lore.confluence.mysterious_note.handwriting_0").withStyle(ChatFormatting.DARK_GRAY))
                                .addLine(Component.translatable("lore.confluence.mysterious_note_structure_2_0").withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GRAY)))
                                .addLine(Component.literal(" ").append(Component.literal("3").withStyle(style -> style.withFont(Confluence.asResource("paper_image")).withItalic(false).withColor(0xFFFFFF))))
                                .addLine(Component.literal("                       ").append(Component.literal("4").withStyle(style -> style.withFont(Confluence.asResource("paper_image")).withItalic(false).withColor(0xFFFFFF))))
                                .addLine(Component.literal("                             ").append(Blocks.AMETHYST_BLOCK.getName().withStyle(style -> style.withFont(ResourceLocation.withDefaultNamespace("uniform")).withItalic(false).withColor(0x3A2509))))
                                .addLine(Component.literal("                             ").append(PortLib.CHISELED_TUFF.get().getName().withStyle(style -> style.withFont(ResourceLocation.withDefaultNamespace("uniform")).withItalic(false).withColor(0x3A2509))))
                                .addLine(CommonComponents.EMPTY)
                                .addLine(Component.literal("                        ").append(Blocks.CRYING_OBSIDIAN.getName().withStyle(style -> style.withFont(ResourceLocation.withDefaultNamespace("uniform")).withItalic(false).withColor(0x3A2509))))
                                .addLine(CommonComponents.EMPTY)
                                .addLine(Component.literal("                        ").append(PortLib.CHISELED_TUFF.get().getName().withStyle(style -> style.withFont(ResourceLocation.withDefaultNamespace("uniform")).withItalic(false).withColor(0x3A2509))))
                                .addLine(CommonComponents.EMPTY)
                                .addLine(CommonComponents.EMPTY)
                ).apply(
                        SetNameFunction.setName(Component.translatable("item.confluence.mysterious_note.name_structure_1"))
                )))
        ));
        entries.add(new AddedChestLoot(
                BuiltInLootTables.SHIPWRECK_SUPPLY,
                LootTable.lootTable().withPool(
                        LootPool.lootPool()
                                .add(LootItem.lootTableItem(TCItems.TSUNAMI_IN_A_BOTTLE)
                                        .when(LootItemRandomChanceCondition.randomChance(1.0f)))
                                .add(LootItem.lootTableItem(TCItems.AGLET)
                                        .when(LootItemRandomChanceCondition.randomChance(1.0f)))
                                .add(LootItem.lootTableItem(TCItems.FLIPPER)
                                        .when(LootItemRandomChanceCondition.randomChance(1.0f)))
                                .add(LootItem.lootTableItem(TCItems.SAILFISH_BOOTS)
                                        .when(LootItemRandomChanceCondition.randomChance(1.0f)))
                                .add(LootItem.lootTableItem(TCItems.WATER_WALKING_BOOTS)
                                        .when(LootItemRandomChanceCondition.randomChance(1.0f)))
                )
        ));
        entries.add(new AddedChestLoot(
                BuiltInLootTables.SHIPWRECK_TREASURE,
                LootTable.lootTable().withPool(
                        LootPool.lootPool()
                                .add(LootItem.lootTableItem(TCItems.TSUNAMI_IN_A_BOTTLE)
                                        .when(LootItemRandomChanceCondition.randomChance(1.0f)))
                                .add(LootItem.lootTableItem(TCItems.AGLET)
                                        .when(LootItemRandomChanceCondition.randomChance(1.0f)))
                                .add(LootItem.lootTableItem(TCItems.FLIPPER)
                                        .when(LootItemRandomChanceCondition.randomChance(1.0f)))
                                .add(LootItem.lootTableItem(TCItems.SAILFISH_BOOTS)
                                        .when(LootItemRandomChanceCondition.randomChance(1.0f)))
                                .add(LootItem.lootTableItem(TCItems.WATER_WALKING_BOOTS)
                                        .when(LootItemRandomChanceCondition.randomChance(1.0f)))
                )
        ));
        entries.add(new AddedChestLoot(
                BuiltInLootTables.BURIED_TREASURE,
                LootTable.lootTable()
                        // 1.20.1 版专属：海底宝藏箱只给风系武器池（海床崩裂者只放在 1.21.1 版，见同名实现）
                        // 风系武器：与风锚同一个池子，一次只随机出一件，权重相同
                        .withPool(
                                LootPool.lootPool()
                                        .add(LootItem.lootTableItem(FlailItems.WIND_ANCHOR)
                                                .when(LootItemRandomChanceCondition.randomChance(1.0f)))
                                        .add(LootItem.lootTableItem(BowItems.WIND_STRING)
                                                .when(LootItemRandomChanceCondition.randomChance(1.0f)))
                                        // 风页是水晶球的产物，而水晶球由只在困难模式出场的巫师出售，掉落端同样锁到血肉墙之后
                                        .add(LootItem.lootTableItem(ManaWeaponItems.WIND_PAGE)
                                                .when(GamePhaseLootItemCondition.builder().from(GamePhase.WALL_OF_FLESH))
                                                .when(LootItemRandomChanceCondition.randomChance(1.0f)))
                                        .add(LootItem.lootTableItem(WhipItems.WIND_WHIP)
                                                .when(LootItemRandomChanceCondition.randomChance(1.0f)))
                                        .add(LootItem.lootTableItem(ManaWeaponItems.WIND_EYE)
                                                .when(LootItemRandomChanceCondition.randomChance(1.0f)))
                                        .add(LootItem.lootTableItem(ArrowItems.WIND_ARROW)
                                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(20, 30)))
                                                .when(LootItemRandomChanceCondition.randomChance(1.0f)))
                        )
        ));
        entries.add(new AddedChestLoot(
                BuiltInLootTables.SPAWN_BONUS_CHEST,
                LootTable.lootTable()
                        .withPool(LootPool.lootPool()
                                .add(LootItem.lootTableItem(SwordItems.COPPER_SHORT_SWORD)))
                        .withPool(LootPool.lootPool()
                                .add(LootItem.lootTableItem(AxeItems.COPPER_AXE)))
                        .withPool(LootPool.lootPool()
                                .add(LootItem.lootTableItem(PickaxeItems.COPPER_PICKAXE)))
        ));
        entries.add(new AddedChestLoot(
                BuiltInLootTables.STRONGHOLD_CORRIDOR,
                LootTable.lootTable()
                        .withPool(LootPool.lootPool()
                                .add(LootItem.lootTableItem(TCItems.FLASHLIGHT))
                                .when(LootItemRandomChanceCondition.randomChance(0.25f)))
                        .withPool(LootPool.lootPool()
                                .add(LootItem.lootTableItem(TCItems.SHOT_PUT))
                                .when(LootItemRandomChanceCondition.randomChance(0.25f)))
        ));
        entries.add(new AddedChestLoot(
                BuiltInLootTables.STRONGHOLD_CROSSING,
                LootTable.lootTable()
                        .withPool(LootPool.lootPool()
                                .add(LootItem.lootTableItem(TCItems.FLASHLIGHT))
                                .when(LootItemRandomChanceCondition.randomChance(0.25f)))
                        .withPool(LootPool.lootPool()
                                .add(LootItem.lootTableItem(TCItems.SHOT_PUT))
                                .when(LootItemRandomChanceCondition.randomChance(0.25f)))
        ));
        entries.add(new AddedChestLoot(
                BuiltInLootTables.UNDERWATER_RUIN_BIG,
                LootTable.lootTable().withPool(
                        LootPool.lootPool()
                                .add(LootItem.lootTableItem(TCItems.TSUNAMI_IN_A_BOTTLE)
                                        .when(LootItemRandomChanceCondition.randomChance(1.0f)))
                                .add(LootItem.lootTableItem(TCItems.AGLET)
                                        .when(LootItemRandomChanceCondition.randomChance(1.0f)))
                                .add(LootItem.lootTableItem(TCItems.FLIPPER)
                                        .when(LootItemRandomChanceCondition.randomChance(1.0f)))
                                .add(LootItem.lootTableItem(TCItems.SAILFISH_BOOTS)
                                        .when(LootItemRandomChanceCondition.randomChance(1.0f)))
                                .add(LootItem.lootTableItem(TCItems.WATER_WALKING_BOOTS)
                                        .when(LootItemRandomChanceCondition.randomChance(1.0f)))
                )
        ));
        entries.add(new AddedChestLoot(
                BuiltInLootTables.UNDERWATER_RUIN_SMALL,
                LootTable.lootTable().withPool(
                        LootPool.lootPool()
                                .add(LootItem.lootTableItem(TCItems.TSUNAMI_IN_A_BOTTLE)
                                        .when(LootItemRandomChanceCondition.randomChance(1.0f)))
                                .add(LootItem.lootTableItem(TCItems.AGLET)
                                        .when(LootItemRandomChanceCondition.randomChance(1.0f)))
                                .add(LootItem.lootTableItem(TCItems.FLIPPER)
                                        .when(LootItemRandomChanceCondition.randomChance(1.0f)))
                                .add(LootItem.lootTableItem(TCItems.SAILFISH_BOOTS)
                                        .when(LootItemRandomChanceCondition.randomChance(1.0f)))
                                .add(LootItem.lootTableItem(TCItems.WATER_WALKING_BOOTS)
                                        .when(LootItemRandomChanceCondition.randomChance(1.0f)))
                )
        ));

        // Trial Chambers loot tables
        LootTable.Builder trialChambersCorridor = LootTable.lootTable().withPool(
                LootPool.lootPool().setRolls(UniformGenerator.between(2, 2))
                        .add(LootItem.lootTableItem(PotionItems.HEALING_POTION)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 3))))
                        .add(LootItem.lootTableItem(PotionItems.MANA_POTION)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(4, 7))))
                        .add(LootItem.lootTableItem(Items.BREAD)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(4, 7))))
                        .add(LootItem.lootTableItem(Items.ARROW)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(15, 21))))
                        .add(LootItem.lootTableItem(ConsumableItems.SHURIKEN)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(15, 21))))
                        .add(LootItem.lootTableItem(Items.APPLE)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(3, 5))))
                        .add(LootItem.lootTableItem(Items.IRON_INGOT)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 4))))
                        .add(LootItem.lootTableItem(Items.TORCH)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(8, 10))))
                        .add(LootItem.lootTableItem(Items.OAK_LOG)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(5, 7))))
                        .add(LootItem.lootTableItem(PotionItems.RECALL_POTION)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
        );

        entries.add(new AddedChestLoot(
                ResourceLocation.withDefaultNamespace("chests/trial_chambers/corridor"),
                trialChambersCorridor
        ));
        entries.add(new AddedChestLoot(
                ResourceLocation.withDefaultNamespace("chests/trial_chambers/entrance"),
                trialChambersCorridor
        ));
        entries.add(new AddedChestLoot(
                ResourceLocation.withDefaultNamespace("chests/trial_chambers/intersection"),
                trialChambersCorridor
        ));
        entries.add(new AddedChestLoot(
                ResourceLocation.withDefaultNamespace("chests/trial_chambers/intersection_barrel"),
                LootTable.lootTable().withPool(
                        LootPool.lootPool().setRolls(UniformGenerator.between(2, 2))
                                .add(LootItem.lootTableItem(Items.BREAD)
                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(4, 7))))
                                .add(LootItem.lootTableItem(Items.APPLE)
                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(3, 5))))
                )
        ));

        LootTable.Builder trialChambersReward = LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(UniformGenerator.between(3, 3))
                        .add(LootItem.lootTableItem(PotionItems.THORNS_POTION)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                        .add(LootItem.lootTableItem(PotionItems.WATER_WALKING_POTION)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                        .add(LootItem.lootTableItem(PotionItems.INFERNO_POTION)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                        .add(LootItem.lootTableItem(PotionItems.FEATHERFALL_POTION)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                        .add(LootItem.lootTableItem(PotionItems.SPELUNKER_POTION)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                        .add(LootItem.lootTableItem(PotionItems.MANA_REGENERATION_POTION)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                        .add(LootItem.lootTableItem(PotionItems.MAGIC_POWER_POTION)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                        .add(LootItem.lootTableItem(PotionItems.RECALL_POTION)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                        .add(LootItem.lootTableItem(PotionItems.IRON_SKIN_POTION)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                        .add(LootItem.lootTableItem(PotionItems.HUNTER_POTION)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                        .add(LootItem.lootTableItem(PotionItems.LIFEFORCE_POTION)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                        .add(LootItem.lootTableItem(PotionItems.AMMO_RESERVATION_POTION)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                        .add(LootItem.lootTableItem(PotionItems.CRATE_POTION)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                        .add(LootItem.lootTableItem(PotionItems.SUMMONING_POTION)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                        .add(LootItem.lootTableItem(PotionItems.DANGERSENSE_POTION)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                        .add(LootItem.lootTableItem(PotionItems.ENDURANCE_POTION)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2)))))
                .withPool(LootPool.lootPool().setRolls(UniformGenerator.between(1, 1))
                        .add(LootItem.lootTableItem(MaterialItems.STURDY_FOSSIL)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 3))))
                        .add(LootItem.lootTableItem(MaterialItems.WINTER_MARROW)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 3))))
                        .add(LootItem.lootTableItem(MaterialItems.SPORE_ROOT)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 3))))
                        .add(LootItem.lootTableItem(MaterialItems.HEIM)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 3)))));

        entries.add(new AddedChestLoot(
                ResourceLocation.withDefaultNamespace("chests/trial_chambers/reward"),
                trialChambersReward
        ));
        entries.add(new AddedChestLoot(
                ResourceLocation.withDefaultNamespace("chests/trial_chambers/reward_ominous"),
                LootTable.lootTable()
                        .withPool(LootPool.lootPool().setRolls(UniformGenerator.between(4, 4))
                                .add(LootItem.lootTableItem(PotionItems.THORNS_POTION)
                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                                .add(LootItem.lootTableItem(PotionItems.WATER_WALKING_POTION)
                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                                .add(LootItem.lootTableItem(PotionItems.INFERNO_POTION)
                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                                .add(LootItem.lootTableItem(PotionItems.FEATHERFALL_POTION)
                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                                .add(LootItem.lootTableItem(PotionItems.SPELUNKER_POTION)
                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                                .add(LootItem.lootTableItem(PotionItems.MANA_REGENERATION_POTION)
                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                                .add(LootItem.lootTableItem(PotionItems.MAGIC_POWER_POTION)
                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                                .add(LootItem.lootTableItem(PotionItems.RECALL_POTION)
                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                                .add(LootItem.lootTableItem(PotionItems.IRON_SKIN_POTION)
                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                                .add(LootItem.lootTableItem(PotionItems.HUNTER_POTION)
                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                                .add(LootItem.lootTableItem(PotionItems.LIFEFORCE_POTION)
                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                                .add(LootItem.lootTableItem(PotionItems.AMMO_RESERVATION_POTION)
                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                                .add(LootItem.lootTableItem(PotionItems.CRATE_POTION)
                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                                .add(LootItem.lootTableItem(PotionItems.SUMMONING_POTION)
                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                                .add(LootItem.lootTableItem(PotionItems.DANGERSENSE_POTION)
                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                                .add(LootItem.lootTableItem(PotionItems.ENDURANCE_POTION)
                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2)))))
                        .withPool(LootPool.lootPool().setRolls(UniformGenerator.between(1, 1))
                                .add(LootItem.lootTableItem(MaterialItems.OPAL)
                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 3))))
                                .add(LootItem.lootTableItem(MaterialItems.GELSTONE)
                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 3))))
                                .add(LootItem.lootTableItem(MaterialItems.COLD_CRYSTAL)
                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 3))))
                                .add(LootItem.lootTableItem(MaterialItems.AMBER)
                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 3)))))
        ));
        entries.add(new AddedChestLoot(
                ResourceLocation.withDefaultNamespace("chests/trial_chambers/supply"),
                LootTable.lootTable()
                        .withPool(LootPool.lootPool().setRolls(UniformGenerator.between(1, 1))
                                .add(LootItem.lootTableItem(PotionItems.HEALING_POTION)
                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                                .add(LootItem.lootTableItem(PotionItems.MANA_POTION)
                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                                .add(LootItem.lootTableItem(Items.BREAD)
                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(3, 4)))))
                        .withPool(LootPool.lootPool().setRolls(UniformGenerator.between(1, 1))
                                .add(LootItem.lootTableItem(Items.ARROW)
                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(15, 25)))))
        ));
        entries.add(new AddedChestLoot(
                ResourceLocation.withDefaultNamespace("chests/village/village_savanna_house"),
                LootTable.lootTable().withPool(
                        LootPool.lootPool()
                                .add(PercentageLootEntry.independent(false,
                                        // 60% 概率出现，出现时在猎手弓与狩猎图腾之间二选一
                                        PercentageLootEntry.rule(60, PercentageLootEntry.exclusive(true,
                                                PercentageLootEntry.rule(50, LootItem.lootTableItem(BowItems.HUNTING_BOW)),
                                                PercentageLootEntry.rule(50, LootItem.lootTableItem(AccessoryItems.HUNTING_TOTEM))
                                        ))
                                ))
                )
        ));
        return entries;
    }

    protected ResourceLocation getResourceKey(ResourceLocation lootTable) {
        return Confluence.asResource(getPath(lootTable));
    }

    public String getPath(ResourceLocation lootTable) {
        return "with/" + lootTable.getPath();
    }

    @Override
    public void generate(BiConsumer<ResourceLocation, LootTable.Builder> output) {
        var entries = getAddedEntitiesLoot();
        for (var entry : entries) {
            output.accept(getResourceKey(entry.lootTable), entry.lootTableBuilder);
        }
    }

    @Override
    public List<String> getSyntheticLootTablePaths() {
        var paths = new ArrayList<String>();
        var entries = getAddedEntitiesLoot();
        for (var entry : entries) {
            paths.add(Confluence.asResource(getPath(entry.lootTable)).toString());
        }
        return paths;
    }

    public record AddedChestLoot(ResourceLocation lootTable,
                                 LootTable.Builder lootTableBuilder) {}
}
