package org.confluence.mod.common.event.game;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraftforge.common.BasicItemListing;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.village.VillagerTradesEvent;
import org.confluence.lib.util.range.IntegerRange;
import org.confluence.mod.ModStartupConfigs;
import org.confluence.mod.common.component.prefix.PrefixComponent;
import org.confluence.mod.common.data.AchievementOffset;
import org.confluence.mod.common.data.AnglerQuestLoader;
import org.confluence.mod.common.entity.npc.NPCNames;
import org.confluence.mod.common.entity.npc.RandomItemListing;
import org.confluence.mod.common.entity.npc.SkyVillagerItemListing;
import org.confluence.mod.common.entity.npc.SkyVillagerTreasureMapListing;
import org.confluence.mod.common.entity.npc.chat.ChatManager;
import org.confluence.mod.common.entity.npc.dialog.NPCDialogLoader;
import org.confluence.mod.common.entity.npc.mood.MoodData;
import org.confluence.mod.common.entity.npc.trade.NPCTradeList;
import org.confluence.mod.common.gameevent.EliteRaidRules;
import org.confluence.mod.common.init.ModCommands;
import org.confluence.mod.common.init.ModRecipes;
import org.confluence.mod.common.init.ModTags;
import org.confluence.mod.common.init.ModVillagers;
import org.confluence.mod.common.init.block.DecorativeBlocks;
import org.confluence.mod.common.init.block.FunctionalBlocks;
import org.confluence.mod.common.init.block.NatureBlocks;
import org.confluence.mod.common.init.item.*;
import org.confluence.mod.common.item.common.SparklingExplorerMap;
import org.confluence.mod.common.item.soulcerer.SoulBooks;
import org.confluence.mod.network.s2c.AchievementOffsetSyncPacketS2C;
import org.confluence.mod.network.s2c.ExtraInventorySyncPacketS2C;
import org.confluence.mod.network.s2c.NPCDialogSyncPacketS2C;
import org.confluence.mod.util.PrefixUtils;
import org.confluence.terra_curio.common.init.TCItems;
import org.mesdag.portlib.event.PortEventBusSubscriber;
import org.mesdag.portlib.event.PortEventPriority;
import org.mesdag.portlib.event.PortSubscribeEvent;
import org.mesdag.portlib.event.brewing.PortRegisterBrewingRecipesEvent;
import org.mesdag.portlib.event.other.PortOnDatapackSyncEvent;
import top.theillusivec4.curios.api.event.CurioAttributeModifierEvent;

import java.util.Collection;
import java.util.List;
import java.util.Map;

@PortEventBusSubscriber
public final class GameEvents {
    @PortSubscribeEvent
    private static void registerCommand(RegisterCommandsEvent event) {
        ModCommands.register(event.getDispatcher());
    }

    @PortSubscribeEvent
    private static void curioAttributeModifier(CurioAttributeModifierEvent event) {
        PrefixComponent prefix = PrefixUtils.getPrefix(event.getItemStack());
        if (prefix == null) return;
        for (Map.Entry<Attribute, Collection<AttributeModifier>> entry : prefix.modifiers().get().asMap().entrySet()) {
            Attribute attribute = entry.getKey();
            for (AttributeModifier modifier : entry.getValue()) {
                event.addModifier(attribute, modifier);
            }
        }
    }

    @PortSubscribeEvent
    private static void registerBrewingRecipes(PortRegisterBrewingRecipesEvent event) {
        if (ModStartupConfigs.brewingStandRecipe()) {
            ModRecipes.Brewing.registerRecipes(event.getBuilder()::addRecipe);
        }
    }

    @PortSubscribeEvent(priority = PortEventPriority.LOW)
    private static void onDatapackSync(PortOnDatapackSyncEvent event) { // 需晚于Curios API
        ServerPlayer sendTo = event.getPlayer();
        for (ServerPlayer target : sendTo == null ? event.getPlayerList().getPlayers() : List.of(sendTo))
            NPCDialogSyncPacketS2C.sendToClient(target);
        if (sendTo == null) {
            for (ServerPlayer target : event.getPlayerList().getPlayers()) {
                ExtraInventorySyncPacketS2C.sendToPlayersTrackingEntityAndSelf(target, target);
            }
        } else {
            ExtraInventorySyncPacketS2C.sendToClient(sendTo, sendTo);
            AchievementOffsetSyncPacketS2C.sendToClient(sendTo);
        }
    }

    @PortSubscribeEvent
    private static void addReloadListener(AddReloadListenerEvent event) {
        event.addListener(AchievementOffset.Loader.getInstance());
        event.addListener(new EliteRaidRules.Loader());
        event.addListener(NPCDialogLoader.getInstance());
        event.addListener(NPCNames.Loader.getInstance());
        event.addListener(ChatManager.getLoader());
        event.addListener(new MoodData.Loader());
        event.addListener(NPCTradeList.Loader.getInstance());
        event.addListener(AnglerQuestLoader.getInstance());
    }

    @PortSubscribeEvent
    public static void villagerTrades(VillagerTradesEvent event) {
        VillagerProfession type = event.getType();
        Int2ObjectMap<List<VillagerTrades.ItemListing>> trades = event.getTrades();
        List<VillagerTrades.ItemListing> tier1 = trades.get(1);
        List<VillagerTrades.ItemListing> tier2 = trades.get(2);
        List<VillagerTrades.ItemListing> tier3 = trades.get(3);
        List<VillagerTrades.ItemListing> tier4 = trades.get(4);
        List<VillagerTrades.ItemListing> tier5 = trades.get(5);
        if (type == ModVillagers.SKY_MILLER.get()) {
            tier1.add(new RandomItemListing(Items.EMERALD, NatureBlocks.CLOUD_BLOCK.get(), IntegerRange.of(2, 3), 12, 5, 0.05f));
            tier1.add(new BasicItemListing(new ItemStack(MaterialItems.WEAVING_CLOUD_COTTON.get(), 5), new ItemStack(Items.EMERALD), 7, 5, 0.05f));
            tier2.add(new RandomItemListing(Items.DIRT, IntegerRange.of(61, 64), Items.EMERALD, 2, 10, 0.05f));
            tier3.add(new BasicItemListing(new ItemStack(ModItems.EMERALD_COIN.get()), new ItemStack(FoodItems.CLOUDWEAVER_SEED.get(), 3), 25, 10, 0.05f));
            // 灵魂缓冲技能书：绿宝石币
            tier3.add(new BasicItemListing(new ItemStack(ModItems.EMERALD_COIN.get()), SoulItems.soulBook(SoulBooks.SOUL_BUFFER), 12, 10, 0.05f));
            tier3.add(new BasicItemListing(new ItemStack(Items.WATER_BUCKET), new ItemStack(NatureBlocks.RAIN_CLOUD_BLOCK.get()), 12, 20, 0.05f));
            tier3.add(new RandomItemListing(MaterialItems.FALLING_STAR.get(), IntegerRange.of(2, 3), DecorativeBlocks.SUN_PLATE.FULL.get(), 10, 12, 20, 0.05f));
            tier4.add(new BasicItemListing(new ItemStack(Items.POWDER_SNOW_BUCKET), new ItemStack(Items.EMERALD), 12, 30, 0.05f));
            tier5.add(new BasicItemListing(new ItemStack(ModItems.EMERALD_COIN.get(), 2), new ItemStack(FunctionalBlocks.SKY_MILL.get()), 12, 30, 0.05f));
        } else if (type == VillagerProfession.FARMER) {
            tier1.add(new SkyVillagerItemListing(NatureBlocks.FLOATING_WHEAT.get(), IntegerRange.of(4, 8), Items.EMERALD, 3, 25, 0.05F));
            tier1.add(new SkyVillagerItemListing(MaterialItems.WEAVING_CLOUD_COTTON.get(), IntegerRange.of(4, 8), Items.EMERALD, 3, 25, 0.05F));
            tier1.add(new SkyVillagerItemListing(Items.EMERALD, 3, FoodItems.CLOUD_BREAD.get(), 3, 25, 0.05F));
            tier2.add(new SkyVillagerItemListing(Items.EMERALD, 2, FoodItems.APRICOT.get(), 7, 25, 0.05F));
            tier2.add(new SkyVillagerItemListing(Items.EMERALD, 2, FoodItems.PLUM.get(), 7, 25, 0.05F));
            tier2.add(new SkyVillagerItemListing(Items.EMERALD, 6, FoodItems.HONEY_MOONCAKES.get(), 7, 25, 0.05F));
            tier3.add(new SkyVillagerItemListing(MaterialItems.FALLING_STAR.get(), IntegerRange.of(20, 22), Items.EMERALD, 2, 7, 25, 0.05F));
            tier4.add(new SkyVillagerItemListing(Items.EMERALD, FoodItems.BALLOON_SEED.get(), 2, 7, 25, 0.05F));
            tier5.add(new SkyVillagerItemListing(Items.EMERALD, FoodItems.CLOUDWEAVER_SEED.get(), 2, 7, 25, 0.05F));
            tier5.add(new SkyVillagerItemListing(Items.EMERALD, FoodItems.STELLAR_BLOSSOM_SEED.get(), 2, 7, 25, 0.05F));
            tier5.add(new SkyVillagerItemListing(Items.EMERALD, FoodItems.FLOATING_WHEAT_SEED.get(), 2, 7, 25, 0.05F));
        } else if (type == VillagerProfession.ARMORER) {
            // 故意替换原版的一部分(铅和铂金部分）
            tier1.add(new RandomItemListing(Items.EMERALD, IntegerRange.of(6, 10), ArmorItems.LEAD_HELMET.get(), 5, 25, 0.05F));
            tier1.add(new RandomItemListing(Items.EMERALD, IntegerRange.of(10, 14), ArmorItems.LEAD_CHESTPLATE.get(), 5, 25, 0.05F));
            tier1.add(new RandomItemListing(Items.EMERALD, IntegerRange.of(8, 12), ArmorItems.LEAD_LEGGINGS.get(), 5, 25, 0.05F));
            tier1.add(new RandomItemListing(Items.EMERALD, IntegerRange.of(6, 10), ArmorItems.LEAD_BOOTS.get(), 5, 25, 0.05F));
            tier2.add(new BasicItemListing(new ItemStack(MaterialItems.LEAD_INGOT.get(), 5), new ItemStack(Items.EMERALD), 10, 25, 0.05F));
            tier2.add(new BasicItemListing(new ItemStack(Items.EMERALD), new ItemStack(Items.COPPER_INGOT, 8), 10, 25, 0.05F));
            tier3.add(new SkyVillagerItemListing(MaterialItems.RUBY.get(), IntegerRange.of(1, 2), Items.EMERALD, 2, 10, 25, 0.05F));
            tier3.add(new SkyVillagerItemListing(MaterialItems.AMBER.get(), IntegerRange.of(1, 2), Items.EMERALD, 2, 10, 25, 0.05F));
            tier3.add(new SkyVillagerItemListing(MaterialItems.TOPAZ.get(), IntegerRange.of(1, 2), Items.EMERALD, 2, 10, 25, 0.05F));
            tier3.add(new SkyVillagerItemListing(MaterialItems.JADE.get(), IntegerRange.of(1, 2), Items.EMERALD, 2, 10, 25, 0.05F));
            tier3.add(new SkyVillagerItemListing(MaterialItems.AMETHYST.get(), IntegerRange.of(1, 2), Items.EMERALD, 2, 10, 25, 0.05F));
            tier3.add(new SkyVillagerItemListing(MaterialItems.SAPPHIRE.get(), IntegerRange.of(1, 2), Items.EMERALD, 2, 10, 25, 0.05F));
            tier4.add(new RandomItemListing(Items.EMERALD, IntegerRange.of(7, 9), MaterialItems.PLATINUM_INGOT.get(), 10, 25, 0.05F));
            tier5.add(new RandomItemListing(Items.EMERALD, IntegerRange.of(19, 20), ArmorItems.PLATINUM_HELMET.get(), 10, 25, 0.05F));
            tier5.add(new RandomItemListing(Items.EMERALD, IntegerRange.of(22, 23), ArmorItems.PLATINUM_CHESTPLATE.get(), 10, 25, 0.05F));
            tier5.add(new RandomItemListing(Items.EMERALD, IntegerRange.of(20, 21), ArmorItems.PLATINUM_LEGGINGS.get(), 10, 25, 0.05F));
            tier5.add(new RandomItemListing(Items.EMERALD, IntegerRange.of(18, 19), ArmorItems.PLATINUM_BOOTS.get(), 10, 25, 0.05F));
        } else if (type == VillagerProfession.BUTCHER) {
            tier1.add(new SkyVillagerItemListing(Items.BEEF, IntegerRange.of(6, 7), Items.EMERALD, 5, 25, 0.05F));
            tier1.add(new SkyVillagerItemListing(Items.MUTTON, IntegerRange.of(6, 7), Items.EMERALD, 5, 25, 0.05F));
            tier1.add(new SkyVillagerItemListing(Items.PORKCHOP, IntegerRange.of(6, 7), Items.EMERALD, 5, 25, 0.05F));
            tier2.add(new SkyVillagerItemListing(Items.EMERALD, 5, FoodItems.BOWL_OF_SOUP.get(), 10, 25, 0.05F));
            tier3.add(new SkyVillagerItemListing(Items.RABBIT, 2, Items.EMERALD, 10, 25, 0.05F));
            tier3.add(new SkyVillagerItemListing(Items.CHICKEN, 10, Items.EMERALD, 2, 10, 25, 0.05F));
            tier5.add(new SkyVillagerItemListing(ModItems.EMERALD_COIN.get(), 120, TCItems.SEXTANT.get(), 10, 25, 0.05F));
        } else if (type == VillagerProfession.CARTOGRAPHER) {
            // 闪耀探险家地图：只在空岛村制图师处出售，目标为最近的微光湖结构。
            tier3.add(new SkyVillagerTreasureMapListing(14, ModTags.Structures.ON_SHIMMER_LAKE_MAPS,
                    SparklingExplorerMap.DISPLAY_NAME, MapDecoration.Type.TARGET_X, 12, 10));
            //TODO 邪恶群系指南针
        } else if (type == VillagerProfession.CLERIC) {
            // 这个有待思考，暂时没东西
        } else if (type == VillagerProfession.FISHERMAN) {
            tier1.add(new SkyVillagerItemListing(FoodItems.DAMSEL_FISH.get(), IntegerRange.of(8, 10), Items.EMERALD, 5, 25, 0.05F));
            tier1.add(new SkyVillagerItemListing(Items.PUFFERFISH, IntegerRange.of(8, 10), Items.EMERALD, 5, 25, 0.05F));
            tier3.add(new SkyVillagerItemListing(FoodItems.GOLDEN_CARP.get(), ModItems.EMERALD_COIN.get(), 20, 25, 0.05F));
            tier5.add(new SkyVillagerItemListing(ModItems.EMERALD_COIN.get(), 120, FishingPoleItems.FIBERGLASS_FISHING_POLE.get(), 10, 25, 0.05F));
            tier5.add(new SkyVillagerItemListing(ModItems.EMERALD_COIN.get(), 120, TCItems.FISHERMANS_POCKET_GUIDE.get(), 10, 25, 0.05F));
            tier5.add(new SkyVillagerItemListing(ModItems.EMERALD_COIN.get(), 120, TCItems.WEATHER_RADIO.get(), 10, 25, 0.05F));
            tier5.add(new SkyVillagerItemListing(ModItems.EMERALD_COIN.get(), 120, TCItems.SEXTANT.get(), 10, 25, 0.05F));
        } else if (type == VillagerProfession.FLETCHER) {
            tier2.add(new SkyVillagerItemListing(Items.EMERALD, 2, ArrowItems.FLAMING_ARROW.get(), 15, 10, 25, 0.05F));
            tier3.add(new SkyVillagerItemListing(Items.EMERALD, 2, BowItems.WOODEN_SHORT_BOW.get(), 10, 25, 0.05F));
            tier4.add(new SkyVillagerItemListing(Items.EMERALD, 12, BowItems.TUNGSTEN_SHORT_BOW.get(), 10, 25, 0.05F));
            tier5.add(new SkyVillagerItemListing(Items.EMERALD, 3, ArrowItems.STAR_ARROW.get(), 25, 10, 25, 0.05F));
        } else if (type == VillagerProfession.LEATHERWORKER) {
            tier3.add(new SkyVillagerItemListing(Items.EMERALD, 4, ArmorItems.SNOW_CAPS.get(), 10, 25, 0.05F));
            tier3.add(new SkyVillagerItemListing(Items.EMERALD, 4, ArmorItems.PINK_SNOW_CAPS.get(), 10, 25, 0.05F));
            tier3.add(new SkyVillagerItemListing(Items.EMERALD, 4, ArmorItems.SNOW_SUITS.get(), 10, 25, 0.05F));
            tier3.add(new SkyVillagerItemListing(Items.EMERALD, 4, ArmorItems.PINK_SNOW_SUITS.get(), 10, 25, 0.05F));
            tier4.add(new SkyVillagerItemListing(Items.EMERALD, 5, ArmorItems.INSULATED_PANTS.get(), 10, 25, 0.05F));
            tier4.add(new SkyVillagerItemListing(Items.EMERALD, 5, ArmorItems.PINK_INSULATED_PANTS.get(), 10, 25, 0.05F));
            tier4.add(new SkyVillagerItemListing(Items.EMERALD, 5, ArmorItems.INSULATED_SHOES.get(), 10, 25, 0.05F));
            tier4.add(new SkyVillagerItemListing(Items.EMERALD, 5, ArmorItems.PINK_INSULATED_SHOES.get(), 10, 25, 0.05F));
            tier5.add(new SkyVillagerItemListing(ModItems.EMERALD_COIN.get(), 60, ToolItems.GOLDEN_BUG_NET.get(), 10, 25, 0.05F));
        } else if (type == VillagerProfession.LIBRARIAN) {
            // 这个有待思考，暂时没东西
        } else if (type == VillagerProfession.MASON) {
            tier1.add(new SkyVillagerItemListing(Items.EMERALD, Blocks.MUD_BRICKS, 9, 5, 25, 0.05F));
            tier1.add(new SkyVillagerItemListing(Items.EMERALD, Blocks.BRICKS, 9, 5, 25, 0.05F));
            tier2.add(new SkyVillagerItemListing(Blocks.STONE, 20, Items.EMERALD, 2, 5, 25, 0.05F));
            tier2.add(new SkyVillagerItemListing(Items.DIRT, IntegerRange.of(61, 64), Items.EMERALD, 2, 10, 0.05f));
            tier3.add(new SkyVillagerItemListing(NatureBlocks.DESERT_FOSSIL.get(), IntegerRange.of(7, 8), Items.EMERALD, 5, 25, 0.05F));
            tier3.add(new SkyVillagerItemListing(NatureBlocks.MARINE_GRAVEL.get(), IntegerRange.of(7, 8), Items.EMERALD, 5, 25, 0.05F));
            tier5.add(new SkyVillagerItemListing(Items.EMERALD, IntegerRange.of(10, 12), HammerItems.PLATINUM_HAMMER.get(), 15, 25, 0.05F));
            tier5.add(new SkyVillagerItemListing(ModItems.EMERALD_COIN.get(), 5, FunctionalBlocks.EXTRACTINATOR.get(), 25, 25, 0.05F));
        } else if (type == VillagerProfession.SHEPHERD) {
            tier3.add(new SkyVillagerItemListing(Items.EMERALD, 4, ArmorItems.SNOW_CAPS.get(), 10, 25, 0.05F));
            tier3.add(new SkyVillagerItemListing(Items.EMERALD, 4, ArmorItems.PINK_SNOW_CAPS.get(), 10, 25, 0.05F));
            tier3.add(new SkyVillagerItemListing(Items.EMERALD, 4, ArmorItems.SNOW_SUITS.get(), 10, 25, 0.05F));
            tier3.add(new SkyVillagerItemListing(Items.EMERALD, 4, ArmorItems.PINK_SNOW_SUITS.get(), 10, 25, 0.05F));
            tier4.add(new SkyVillagerItemListing(Items.EMERALD, 5, ArmorItems.INSULATED_PANTS.get(), 10, 25, 0.05F));
            tier4.add(new SkyVillagerItemListing(Items.EMERALD, 5, ArmorItems.PINK_INSULATED_PANTS.get(), 10, 25, 0.05F));
            tier4.add(new SkyVillagerItemListing(Items.EMERALD, 5, ArmorItems.INSULATED_SHOES.get(), 10, 25, 0.05F));
            tier4.add(new SkyVillagerItemListing(Items.EMERALD, 5, ArmorItems.PINK_INSULATED_SHOES.get(), 10, 25, 0.05F));
            tier5.add(new SkyVillagerItemListing(ModItems.EMERALD_COIN.get(), 4, TCItems.HAND_WARMER.get(), 10, 25, 0.05F));
        } else if (type == VillagerProfession.WEAPONSMITH) {
            tier1.add(new BasicItemListing(new ItemStack(Items.EMERALD, 5), new ItemStack(SwordItems.LEAD_SHORT_SWORD.get()), 10, 25, 0.05F));
            tier1.add(new BasicItemListing(new ItemStack(Items.EMERALD, 7), new ItemStack(SwordItems.LEAD_BROADSWORD.get()), 10, 25, 0.05F));
            tier2.add(new BasicItemListing(new ItemStack(MaterialItems.LEAD_INGOT.get(), 5), new ItemStack(Items.EMERALD), 10, 25, 0.05F));
            tier4.add(new RandomItemListing(Items.EMERALD, IntegerRange.of(8, 9), SwordItems.PLATINUM_SHORT_SWORD.get(), 10, 25, 0.05F));
            tier4.add(new RandomItemListing(Items.EMERALD, IntegerRange.of(9, 11), SwordItems.PLATINUM_BROADSWORD.get(), 10, 25, 0.05F));
            tier5.add(new RandomItemListing(Items.EMERALD, IntegerRange.of(9, 11), BowItems.PLATINUM_SHORT_BOW.get(), 10, 25, 0.05F));
            tier5.add(new RandomItemListing(Items.EMERALD, IntegerRange.of(11, 12), BowItems.PLATINUM_BOW.get(), 10, 25, 0.05F));
        } else if (type == VillagerProfession.TOOLSMITH) {
            tier2.add(new BasicItemListing(new ItemStack(MaterialItems.LEAD_INGOT.get(), 5), new ItemStack(Items.EMERALD), 10, 25, 0.05F));
            tier4.add(new RandomItemListing(Items.EMERALD, IntegerRange.of(9, 11), AxeItems.PLATINUM_AXE.get(), 10, 25, 0.05F));
            tier4.add(new RandomItemListing(Items.EMERALD, IntegerRange.of(9, 11), PickaxeItems.PLATINUM_PICKAXE.get(), 10, 25, 0.05F));
            tier4.add(new RandomItemListing(Items.EMERALD, IntegerRange.of(7, 7), HammerItems.PLATINUM_HAMMER.get(), 10, 25, 0.05F));
        } else if (type == ModVillagers.BANKER.get()) {
            tier1.add(new BasicItemListing(new ItemStack(Items.EMERALD), new ItemStack(Blocks.CHEST), 30, 15, 0.05F));
            tier1.add(new BasicItemListing(new ItemStack(ModItems.SILVER_COIN.get(), 20), new ItemStack(Items.EMERALD), 30, 15, 0.05F));
            tier2.add(new BasicItemListing(new ItemStack(ModItems.GOLD_COIN.get(), 3), new ItemStack(ModItems.EMERALD_COIN.get()), 30, 15, 0.05F));
            tier3.add(new BasicItemListing(new ItemStack(Items.EMERALD, 20), new ItemStack(ModItems.EMERALD_COIN.get()), 30, 15, 0.05F));
            tier4.add(new BasicItemListing(new ItemStack(ModItems.SILVER_COIN.get(), 15), new ItemStack(Items.EMERALD), 45, 10, 0.05F));
            tier5.add(new BasicItemListing(new ItemStack(ModItems.GOLD_COIN.get(), 2), new ItemStack(ModItems.EMERALD_COIN.get()), 45, 10, 0.05F));
        } else if (type == ModVillagers.CHEF.get()) {
            tier1.add(new BasicItemListing(new ItemStack(Items.EMERALD), new ItemStack(Items.BREAD, 3), 12, 10, 0.05F));
            tier1.add(new BasicItemListing(new ItemStack(Items.EMERALD), new ItemStack(Items.COOKED_BEEF, 2), 12, 10, 0.05F));
            tier1.add(new BasicItemListing(new ItemStack(Items.EMERALD), new ItemStack(Items.COOKED_PORKCHOP, 2), 12, 10, 0.05F));
            tier1.add(new BasicItemListing(new ItemStack(Items.EMERALD, 3), new ItemStack(FoodItems.COOK_FISH.get()), 12, 10, 0.05F));
            tier1.add(new BasicItemListing(new ItemStack(Items.EMERALD, 2), new ItemStack(FoodItems.MARSHMALLOW.get()), 15, 10, 0.05F));
            tier2.add(new BasicItemListing(new ItemStack(Items.EMERALD, 3), new ItemStack(Items.RABBIT_STEW), 12, 10, 0.05F));
            tier2.add(new BasicItemListing(new ItemStack(Items.EMERALD, 3), new ItemStack(FoodItems.LOBSTER_TAIL.get()), 12, 10, 0.05F));
            tier2.add(new BasicItemListing(new ItemStack(Items.EMERALD, 5), new ItemStack(FoodItems.BOWL_OF_SOUP.get()), 15, 10, 0.05F));
            tier3.add(new BasicItemListing(new ItemStack(Items.EMERALD, 8), new ItemStack(FoodItems.FRIES.get()), 12, 10, 0.05F));
            tier3.add(new BasicItemListing(new ItemStack(Items.EMERALD, 5), new ItemStack(FoodItems.PEACH_SANGRIA.get()), 12, 10, 0.05F));
            tier3.add(new BasicItemListing(new ItemStack(Items.EMERALD, 10), new ItemStack(FoodItems.BANANA_SPLIT.get()), 12, 10, 0.05F));
            tier4.add(new BasicItemListing(new ItemStack(Items.EMERALD, 12), new ItemStack(FoodItems.FRIED_EGG.get()), 12, 10, 0.05F));
            tier4.add(new BasicItemListing(new ItemStack(Items.EMERALD, 4), new ItemStack(FoodItems.LEMONADE.get()), 12, 10, 0.05F));
            tier4.add(new BasicItemListing(new ItemStack(Items.EMERALD, 14), new ItemStack(FoodItems.SHRIMP_PO_BOY.get()), 12, 10, 0.05F));
            tier5.add(new BasicItemListing(new ItemStack(ModItems.EMERALD_COIN.get(), 2), new ItemStack(ConsumableItems.DELUXE_PACKAGE.get()), 5, 10, 0.05F));
            tier5.add(new BasicItemListing(new ItemStack(ModItems.EMERALD_COIN.get(), 1), new ItemStack(FoodItems.PHO.get()), 10, 10, 0.05F));
        }
    }
}
