package org.confluence.mod.common.data.gen;

import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.SignItem;
import net.minecraft.world.level.block.*;
import net.minecraftforge.client.model.generators.ItemModelBuilder;
import net.minecraftforge.client.model.generators.ItemModelProvider;
import net.minecraftforge.client.model.generators.ModelFile;
import net.minecraftforge.client.model.generators.loaders.SeparateTransformsModelBuilder;
import net.minecraftforge.common.data.ExistingFileHelper;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.block.functional.terraform.Solution;
import org.confluence.mod.common.init.block.FunctionalBlocks;
import org.confluence.mod.common.init.item.*;
import org.confluence.mod.common.item.common.BaseDyeItem;
import org.confluence.mod.common.item.paint.PaintItem;
import org.confluence.mod.common.item.soulcerer.SoulBooks;
import org.mesdag.portlib.registries.PortDeferredItem;
import org.mesdag.portlib.registries.PortItemRegistration;
import org.mesdag.portlib.registries.PortRegistryEntry;

import java.io.FileNotFoundException;
import java.util.*;

import static org.confluence.mod.Confluence.MODID;

public class ModItemModelProvider extends ItemModelProvider {
    private static final ResourceLocation MISSING_ITEM = Confluence.asResource("item/item_icon");
    private static final ResourceLocation MISSING_BLOCK = Confluence.asResource("item/blocks_icon");
    private static final Set<String> SHARED_SLIME_EGGS = Set.of(
            "black_slime_spawn_egg", "blue_slime_spawn_egg", "corrupt_slime_spawn_egg", "crimslime_spawn_egg",
            "dungeon_slime_spawn_egg", "evil_slime_spawn_egg", "golden_slime_spawn_egg", "green_dumpling_slime_spawn_egg",
            "green_slime_spawn_egg", "jungle_slime_spawn_egg", "luminous_slime_spawn_egg", "pink_slime_spawn_egg",
            "purple_slime_spawn_egg", "red_slime_spawn_egg", "swamp_slime_spawn_egg", "tropic_slime_spawn_egg",
            "yellow_slime_spawn_egg");
    private static final Map<String, String> SPAWN_EGG_TEXTURE_ALIASES = Map.ofEntries(
            Map.entry("crab_spawn_egg", "crap_spawn_egg"),
            Map.entry("eater_of_worlds_spawn_egg", "eater_of_world_spawn_egg"),
            Map.entry("eye_of_cthulhu_spawn_egg", "cthulhu_eye_spawn_egg"),
            Map.entry("female_angler_spawn_egg", "angler_spawn_egg"),
            Map.entry("giant_antlion_swarmer_spawn_egg", "giant_antlion_spawn_egg"),
            Map.entry("granite_elemental_spawn_egg", "grantite_elemental_spawn_egg"),
            Map.entry("little_hornet_spawn_egg", "hornet_spawn_egg"));
    private final ModelFile itemGenerated = new ModelFile.UncheckedModelFile(ResourceLocation.withDefaultNamespace("item/generated"));
    private final Set<Item> skip = new HashSet<>();

    public ModItemModelProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
        super(output, MODID, existingFileHelper);
    }

    @Override
    protected void registerModels() {
        skip.add(ToolItems.BOSS_TARGET_SELECTOR.get());
        for (var solution : Solution.values()) skip.add(solution.item());
        skip.add(FunctionalBlocks.CLENTAMINATOR.get().asItem());
        skip.add(FunctionalBlocks.TERRAFORMER.get().asItem());
        withExistingParent("shadow_candle", "item/generated").texture("layer0", Confluence.asResource("item/tool/shadow_candle"));
        GunItems.BULLET_ITEMS.forEach(item -> {
            // 占位子弹暂无贴图，跳过模型生成，避免贴图校验失败
            if (item == GunItems.DUMMY_BULLET) return;
            String path = item.getId().getPath();
            withExistingParent(path, "item/generated").texture("layer0", Confluence.asResource("item/weapon/ranged/" + path));
        });

        ModelFile.UncheckedModelFile templateReverse24x = new ModelFile.UncheckedModelFile(Confluence.asResource("item/template_reverse24x"));
        ModelFile.UncheckedModelFile templateNormal24x = new ModelFile.UncheckedModelFile(Confluence.asResource("item/template_normal24x"));

        handheldTextureAlias(SoulItems.BROKEN_GLIMMER, Confluence.asResource("item/weapon/soulcerer/broken_glimmer"));
        handheldTextureAlias(SoulItems.SOUL_CONDUIT, Confluence.asResource("item/weapon/soulcerer/soul_conduit"));
        handheldTextureAlias(SoulItems.PILLAGING_FLAME, Confluence.asResource("item/weapon/soulcerer/pillaging_flame"));
        handheldTextureAlias(SoulItems.SOUL_CHANT_GUIDE, Confluence.asResource("item/weapon/soulcerer/soul_chant_guide"));
        handheldTextureAlias(SoulItems.TRUFFLE_LANTERN, Confluence.asResource("item/weapon/soulcerer/truffle_lantern"));
        handheldTextureAlias(SoulItems.LIFE_SPLENDOR, Confluence.asResource("item/weapon/soulcerer/life_splendor"));
        handheldTextureAlias(SoulItems.STAR_SPIRIT, Confluence.asResource("item/weapon/soulcerer/star_spirit"));
        handheldTextureAlias(SoulItems.DAY_AND_NIGHT_ALIKE, Confluence.asResource("item/weapon/soulcerer/day_and_night_alike"));
        handheldTextureAlias(SoulItems.SENIOR_PATHFINDER_PRO, Confluence.asResource("item/weapon/soulcerer/senior_pathfinder_pro"));
        handheldTextureAlias(SoulItems.SPIRITWARD_BLADE, Confluence.asResource("item/weapon/soulcerer/spiritward_blade"));
        withExistingParent(SoulItems.FALLEN_SOUL_CORE.getId().getPath(), "item/generated").texture("layer0", Confluence.asResource("item/misc/fallen_soul_core"));
        skip.add(SoulItems.FALLEN_SOUL_CORE.get());
        ItemModelBuilder skillBookModel = withExistingParent(SoulItems.SOUL_SKILL_BOOK.getId().getPath(), "item/generated").texture("layer0", ResourceLocation.withDefaultNamespace("item/book"));
        for (SoulBooks.Definition book : SoulBooks.styled()) {
            String path = SoulItems.SOUL_SKILL_BOOK.getId().getPath() + "/" + book.id().getPath();
            ModelFile styledBook = withExistingParent(path, "item/generated").texture("layer0", Confluence.asResource("item/misc/" + book.id().getPath()));
            skillBookModel.override().predicate(Confluence.asResource("soul_book"), SoulBooks.styleIndex(book.id())).model(styledBook).end();
        }
        skip.add(SoulItems.SOUL_SKILL_BOOK.get());

        separateModel(SwordItems.BEE_KEEPER, templateReverse24x, "weapon/melee/");
        /// 天顶剑的物品栏模型由手写 JSON（models/item/zenith.json + zenith_gui.json）持有，
        /// 物品栏/展示位改用 32x 的 zenith_inventory 贴图，手持继续用 item/weapon/melee/zenith。
        skip.add(SwordItems.ZENITH.get());
        handheldTextureAlias(SwordItems.TRUE_COPPER_SHORTSWORD, Confluence.asResource("item/weapon/melee/copper_short_sword"));

        /// 裂天剑：物品栏用 16x 的 sky_fracture_inventory，手持/预览用 24x 的 sky_fracture；
        /// 整套模型（含毁灭刃同款手持参数）由手写 JSON 持有（models/item/sky_fracture*.json）。
        skip.add(ManaWeaponItems.SKY_FRACTURE.get());
        skip.add(ManaWeaponItems.RUBY_STAFF.get());
        skip.add(ManaWeaponItems.AMBER_STAFF.get());
        skip.add(ManaWeaponItems.TOPAZ_STAFF.get());
        skip.add(ManaWeaponItems.JADE_STAFF.get());
        skip.add(ManaWeaponItems.SAPPHIRE_STAFF.get());
        skip.add(ManaWeaponItems.AMETHYST_STAFF.get());
        skip.add(ManaWeaponItems.DIAMOND_STAFF.get());
        skip.add(ManaWeaponItems.BEJEWELED_STAFF.get());

        separateModel(SwordItems.ICE_BLADE, templateReverse24x, "weapon/melee/");
        separateModel(SwordItems.MURAMASA, templateReverse24x, "weapon/melee/");
        separateModel(SwordItems.LIGHTS_BANE, templateReverse24x, "weapon/melee/");
        separateModel(SwordItems.BLADE_OF_GRASS, templateReverse24x, "weapon/melee/");
        separateModel(SwordItems.BONE_SWORD, templateReverse24x, "weapon/melee/");
        separateModel(SwordItems.BLOOD_BUTCHERER, templateReverse24x, "weapon/melee/");
        separateModel(SwordItems.NIGHTS_EDGE, templateReverse24x, "weapon/melee/");
        separateModel(SwordItems.DEVELOPER_SWORD, templateReverse24x, "weapon/melee/");
        separateModel(SwordItems.PURPLE_CLUBBERFISH, templateReverse24x, "weapon/melee/");
        separateModel(SwordItems.CANDY_CANE_SWORD, templateReverse24x, "weapon/melee/");
        separateModel(SwordItems.BAT_BAT, templateReverse24x, "weapon/melee/");
        separateModel(SwordItems.KATANA, templateReverse24x, "weapon/melee/");
        separateModel(SwordItems.VOLCANO, templateNormal24x, "weapon/melee/");
        separateModel(SwordItems.COBALT_SWORD, templateNormal24x, "weapon/melee/");
        separateModel(SwordItems.PALLADIUM_SWORD, templateNormal24x, "weapon/melee/");
        separateModel(SwordItems.MYTHRIL_SWORD, templateNormal24x, "weapon/melee/");
        separateModel(SwordItems.ORICHALCUM_SWORD, templateNormal24x, "weapon/melee/");
        separateModel(SwordItems.ADAMANTITE_SWORD, templateNormal24x, "weapon/melee/");
        separateModel(SwordItems.TITANIUM_SWORD, templateNormal24x, "weapon/melee/");
        separateModel(HammerItems.THE_BREAKER, templateReverse24x, "digging_tool/");
        separateModel(HammerItems.FLESH_GRINDER, templateNormal24x, "digging_tool/");
        separateModel(HammerItems.ROCKFISH, templateNormal24x, "digging_tool/");
        separateModel(HammerItems.SEAFLOOR_CRACKER, templateNormal24x, "digging_tool/");
        separateModel(HamaxeItems.METEOR_HAMAXE, templateNormal24x, "digging_tool/");
        separateModel(HamaxeItems.MOLTEN_HAMAXE, templateNormal24x, "digging_tool/");
        separateModel(AxeItems.WAR_AXE_OF_THE_NIGHT, templateReverse24x, "digging_tool/");
        separateModel(AxeItems.BLOOD_LUST_CLUSTER, templateNormal24x, "digging_tool/");
        separateModel(AxeItems.COBALT_WARAXE, templateNormal24x, "digging_tool/");
        separateModel(AxeItems.PALLADIUM_WARAXE, templateNormal24x, "digging_tool/");
        separateModel(AxeItems.MYTHRIL_WARAXE, templateNormal24x, "digging_tool/");
        separateModel(AxeItems.ORICHALCUM_WARAXE, templateNormal24x, "digging_tool/");
        separateModel(AxeItems.ADAMANTITE_WARAXE, templateNormal24x, "digging_tool/");
        separateModel(AxeItems.TITANIUM_WARAXE, templateNormal24x, "digging_tool/");
        separateModel(AxeItems.AXE_OF_REGROWTH, templateNormal24x, "digging_tool/");
        separateModel(ToolItems.STAFF_OF_REGROWTH, templateNormal24x, "digging_tool/");
        separateModel(SwordItems.WAFFLES_IRON, templateNormal24x, "weapon/melee/");
        flailModel(FlailItems.MACE);
        flailModel(FlailItems.FLAMING_MACE);
        flailModel(FlailItems.WIND_ANCHOR);
        flailModel(FlailItems.GUARDIAN_FLAIL);
        flailModel(FlailItems.ANCIENT_GUARDIAN_FLAIL);
        flailModel(FlailItems.BALL_O_HURT);
        flailModel(FlailItems.THE_MEATBALL);
        flailModel(FlailItems.BLUE_MOON);
        flailModel(FlailItems.SUNFURY);
        flailModel(FlailItems.DAO_OF_POW);
        flailModel(FlailItems.FLOWER_POWER);
        flailModel(FlailItems.DRIPPLER_CRIPPLER);
        flailModel(FlailItems.FLAIRON);
        flailModel(FlailItems.CHAIN_KNIFE);
        flailModel(FlailItems.ANCHOR);
        separateModel(PickaxeItems.REAVER_SHARK_PICKAXE, templateReverse24x, "digging_tool/");

        getBuilder(SwordItems.NIGHTS_EDGE.getId().getPath()).parent(templateReverse24x).texture("layer0", SwordItems.NIGHTS_EDGE.getId().withPrefix("item/weapon/melee/"));
        skip.add(SwordItems.NIGHTS_EDGE.get());

        ResourceLocation templateDye = Confluence.asResource("item/template_dye");
        for (BaseDyeItem item : VanityArmorItems.COLORED_DYE_ITEMS) {
            withExistingParent(BuiltInRegistries.ITEM.getKey(item).getPath(), templateDye);
            skip.add(item);
        }

        ResourceLocation handheldRod = ResourceLocation.withDefaultNamespace("item/handheld_rod");
        ResourceLocation pulling = ResourceLocation.withDefaultNamespace("pulling");
        ResourceLocation pull = ResourceLocation.withDefaultNamespace("pull");
        for (PortRegistryEntry<Item, ?> entry : BowItems.ITEMS.getEntries()) {
            String path = entry.getId().getPath();
            try {
                ResourceLocation texture = Confluence.asResource("item/weapon/ranged/" + path);
                ItemModelBuilder builder = withExistingParent(path, handheldRod).texture("layer0", texture)
                        .transforms()
                        .transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND).rotation(-80, 260, -40).translation(-1, -2, 2.5F).scale(0.9F, 0.9F, 0.9F).end()
                        .transform(ItemDisplayContext.THIRD_PERSON_LEFT_HAND).rotation(-80, -280, 40).translation(-1, -2, 2.5F).scale(0.9F, 0.9F, 0.9F).end()
                        .transform(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND).rotation(0, -90, 25).translation(1.13F, 3.2F, 1.13F).scale(0.68F, 0.68F, 0.68F).end()
                        .transform(ItemDisplayContext.FIRST_PERSON_LEFT_HAND).rotation(0, 90, -25).translation(1.13F, 3.2F, 1.13F).scale(0.68F, 0.68F, 0.68F).end()
                        .end()
                        .override().predicate(pulling, 1).model(new ModelFile.UncheckedModelFile(Confluence.asResource("item/" + path + "_pulling_0"))).end();
                ResourceLocation parent = Confluence.asResource("item/" + path);
                withExistingParent(path + "_pulling_0", parent).texture("layer0", texture.withSuffix("_pulling_0"));
                if (!path.endsWith("short_bow")) {
                    builder
                            .override().predicate(pulling, 1).predicate(pull, 0.65F).model(new ModelFile.UncheckedModelFile(Confluence.asResource("item/" + path + "_pulling_1"))).end()
                            .override().predicate(pulling, 1).predicate(pull, 0.9F).model(new ModelFile.UncheckedModelFile(Confluence.asResource("item/" + path + "_pulling_2"))).end();
                    withExistingParent(path + "_pulling_1", parent).texture("layer0", texture.withSuffix("_pulling_1"));
                    withExistingParent(path + "_pulling_2", parent).texture("layer0", texture.withSuffix("_pulling_2"));
                }
            } catch (Exception e) {
                withExistingParent(path, MISSING_ITEM);
            }
            skip.add(entry.get());
        }
        for (PortRegistryEntry<Item, ?> entry : CrossbowItems.ITEMS.getEntries()) {
            String path = entry.getId().getPath();
            Item item = entry.get();
            try {
                String path1 = "item/weapon/ranged/" + path;
                ResourceLocation texture = Confluence.asResource(path1);
                /// 基础图标和拉弓图标齐全后才创建特制模型，缺图时保持占位模型。
                if (!existingFileHelper.exists(texture, PackType.CLIENT_RESOURCES, ".png", "textures")
                        || !existingFileHelper.exists(texture.withSuffix("_pulling"), PackType.CLIENT_RESOURCES, ".png", "textures")) {
                    withExistingParent(path, MISSING_ITEM);
                    skip.add(item);
                    continue;
                }
                withExistingParent(path, handheldRod).texture("layer0", texture)
                        .transforms()
                        .transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND).rotation(-90, 0, -60).translation(2, 0.1f, -3).scale(0.9F, 0.9F, 0.9F).end()
                        .transform(ItemDisplayContext.THIRD_PERSON_LEFT_HAND).rotation(-90, 0, 30).translation(2, 0.1f, -3).scale(0.9F, 0.9F, 0.9F).end()
                        .transform(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND).rotation(-90, 0, -55).translation(1.13f, 3.2f, 1.13f).scale(0.68F, 0.68F, 0.68F).end()
                        .transform(ItemDisplayContext.FIRST_PERSON_LEFT_HAND).rotation(-90, 0, 35).translation(1.13F, 3.2F, 1.13F).scale(0.68F, 0.68F, 0.68F).end()
                        .end()
                        .override().predicate(pulling, 1).model(new ModelFile.UncheckedModelFile(Confluence.asResource("item/" + path + "_pulling"))).end();
                ResourceLocation parent = Confluence.asResource("item/" + path);
                withExistingParent(path + "_pulling", parent).texture("layer0", texture.withSuffix("_pulling"));
            } catch (Exception e) {
                withExistingParent(path, MISSING_ITEM);
            }
            skip.add(item);
        }

        // 一般物品
        List<Map<PortItemRegistration, String[]>> customModels = new ArrayList<>();
        customModels.add(createDir(AccessoryItems.ITEMS, "accessory/"));
        customModels.add(createDir(ArmorItems.ITEMS, "armor/"));
        customModels.add(createDir(ArrowItems.ITEMS, "weapon/ranged/"));
        customModels.add(createDir(BoatItems.BOAT_ITEMS, "misc/"));
        customModels.add(createDir(BoatItems.CHEST_BOAT_ITEMS, "misc/"));
        customModels.add(createDir(BaitItems.ITEMS, "tool/"));
        customModels.add(createDir(ConsumableItems.ITEMS, "misc/"));
        customModels.add(createDir(FoodItems.ITEMS, "food/", "misc/"));
        /// 法器贴图统一放在 `item/artifact/` 下；还没有贴图的法器会自动落到占位图标。
        customModels.add(createDir(SoulItems.ITEMS, "misc/"));
        customModels.add(createDir(HookItems.ITEMS, "tool/"));
        customModels.add(createDir(IconItems.ITEMS, "misc/"));
        customModels.add(createDir(LightPetItems.ITEMS, "misc/"));
        customModels.add(createDir(PetItems.ITEMS, "misc/"));
        customModels.add(createDir(MaterialItems.ITEMS, "misc/"));
        customModels.add(createDir(MinecartItems.ITEMS, "misc/"));
        customModels.add(createDir(MountItems.ITEMS, "misc/"));
        customModels.add(createDir(ModItems.ITEMS, "misc/"));
        customModels.add(createDir(ModItems.HIDDEN, "misc/"));
        customModels.add(createDir(PaintItems.ITEMS, "tool/"));
        customModels.add(createDir(PotionItems.ITEMS, "potion/"));
        customModels.add(createDir(QuestedFishes.ITEMS, "misc/"));
        customModels.add(createDir(ToolItems.ITEMS, "tool/"));
        treasureBagModelAlias(TreasureBagItems.QUEEN_SLIME_TREASURE_BAG, "king_slime_treasure_bag");
        treasureBagModelAlias(TreasureBagItems.PLANTERA_TREASURE_BAG, "queen_bee_treasure_bag");
        treasureBagModelAlias(TreasureBagItems.LUNATIC_CULTIST_TREASURE_BAG, "skeletron_treasure_bag");
        treasureBagModelAlias(TreasureBagItems.QUEEN_SLIME_TREASURE_BAG, "king_slime_treasure_bag");
        customModels.add(createDir(TreasureBagItems.ITEMS, "misc/"));
        customModels.add(createDir(VanityArmorItems.ITEMS, "armor/"));
        customModels.add(createDir(YoyoItems.ITEMS, "weapon/melee/"));
        YoyoItems.ITEMS.getEntries().forEach(item -> {
            if (hasHandwrittenModel(Confluence.asResource("item/" + item.getId().getPath())))
                skip.add(item.get());
        });

        genModels(customModels, "item/generated");

        // 手持物品
        List<Map<PortItemRegistration, String[]>> handheld = new ArrayList<>();
        handheld.add(createDir(SwordItems.ITEMS, "weapon/melee/"));
        handheld.add(createDir(AxeItems.ITEMS, "digging_tool/"));
        handheld.add(createDir(HammerItems.ITEMS, "digging_tool/"));
        handheld.add(createDir(BoomerangItems.ITEMS, "weapon/melee/"));
        handheld.add(createDir(PickaxeItems.ITEMS, "digging_tool/"));
        handheld.add(createDir(PickaxeAxeItems.ITEMS, "digging_tool/"));
        handheld.add(createDir(ManaWeaponItems.ITEMS, "weapon/magic/"));
        handheld.add(createDir(SummonItems.ITEMS, "weapon/summon/"));
        handheld.add(createDir(WhipItems.ITEMS, "weapon/summon/"));
        handheld.add(createDir(HoeItems.ITEMS, "digging_tool/"));
        handheld.add(createDir(ShovelItems.ITEMS, "digging_tool/"));
        handheld.add(createDir(HamaxeItems.ITEMS, "digging_tool/"));
        handheld.add(createDir(HoeShovelItems.ITEMS, "digging_tool/"));
        handheld.add(createDir(GardenShearsItems.ITEMS, "tool/"));
        handheldTextureAlias(SummonItems.NEW_HORNET_STAFF, Confluence.asResource("item/weapon/summon/hornet_staff"));
        handheldTextureAlias(SummonItems.OPTIC_STAFF, Confluence.asResource("item/weapon/summon/eye_laser_turret_staff"));

        /// 眼球激光塔法杖：物品栏用 16x 的 eye_laser_turret_staff，手持/预览用 24x 的 eye_laser_turret_staff_display；
        /// 整套模型由手写 JSON 持有（models/item/eye_laser_turret_staff*.json）。
        skip.add(SummonItems.EYE_LASER_TURRET_STAFF.get());

        genModels(handheld, "item/handheld");

        // 方块物品
        for (PortRegistryEntry<Item, ?> entry : ModItems.BLOCK_ITEMS.getEntries()) {
            Item item = entry.get();
            String path = entry.getId().getPath();
            try {
                if (item instanceof SignItem) {
                    ResourceLocation texture = Confluence.asResource("item/misc/" + path);
                    if (existingFileHelper.exists(texture, PackType.CLIENT_RESOURCES, ".png", "textures")) {
                        withExistingParent(path, "item/generated").texture("layer0", texture);
                    } else {
                        withExistingParent(path, MISSING_BLOCK);
                    }
                } else if (item instanceof BlockItem item2) {
                    Block block = item2.getBlock();
                    if (block instanceof DoorBlock) {
                        ResourceLocation texture = Confluence.asResource("item/misc/" + path);
                        if (existingFileHelper.exists(texture, PackType.CLIENT_RESOURCES, ".png", "textures")) {
                            withExistingParent(path, "item/generated").texture("layer0", texture);
                        } else {
                            withExistingParent(path, MISSING_BLOCK);
                        }
                    } else if (block instanceof TrapDoorBlock) {
                        withExistingParent(path, Confluence.asResource("block/" + path + "_bottom"));
                    } else if (block instanceof SaplingBlock) {
                        withExistingParent(path, "item/generated").texture("layer0", "confluence:block/wood/" + path);
                    } else if (block instanceof ButtonBlock) {
                        withExistingParent(path, Confluence.asResource("block/" + path + "_inventory"));
                    } else if (block instanceof FenceBlock) {
                        withExistingParent(path, Confluence.asResource("block/" + path + "_inventory"));
                    } else if (block instanceof WallBlock) {
                        withExistingParent(path, Confluence.asResource("block/" + path + "_inventory"));
                    } else if (block instanceof ChainBlock) {
                        withExistingParent(path, "item/generated").texture("layer0", Confluence.asResource("item/misc/" + path));

                    } else if (block instanceof TorchBlock) {
                        ResourceLocation torchTexture = Confluence.asResource("block/decorative/" + path);
                        if (existingFileHelper.exists(torchTexture, PackType.CLIENT_RESOURCES, ".png", "textures")) {
                            withExistingParent(path, "item/generated").texture("layer0", torchTexture);
                        } else {
                            withExistingParent(path, Confluence.asResource("block/" + path));
                        }
                    } else {
                        withExistingParent(path, Confluence.asResource("block/" + path));
                    }
                }
            } catch (Exception ignored) {
                withExistingParent(path, MISSING_BLOCK);
            }
        }

        for (PortRegistryEntry<Item, ?> entry : PaintItems.ITEMS.getEntries()) {
            if (entry.get() instanceof PaintItem) {
                String path = entry.getId().getPath();
                if (path.startsWith("deep_")) {
                    withExistingParent(path, Confluence.asResource("item/template_deep_paint"));
                } else {
                    withExistingParent(path, Confluence.asResource("item/template_paint"));
                }
            }
        }

        for (int i = 0; i < 32; i++) {
            StringBuilder s = new StringBuilder("meteor_compass_");
            if (i < 10) s.append(0);
            String name = s.append(i).toString();
            withExistingParent(name, "item/generated").texture("layer0", Confluence.asResource("item/tool/" + name));
        }

        /// 1.21 已提供独立贴图的刷怪蛋使用普通物品模型，其余 1.20 独有刷怪蛋才回退原版颜色模板。
        for (PortRegistryEntry<Item, ?> entry : SpawnEggItems.ITEMS.getEntries()) {
            String path = entry.getId().getPath();
            String texturePath = SHARED_SLIME_EGGS.contains(path)
                    ? "slime_spawn_egg" : SPAWN_EGG_TEXTURE_ALIASES.getOrDefault(path, path);
            ResourceLocation texture = Confluence.asResource("item/spawn_egg/" + texturePath);
            if (existingFileHelper.exists(texture, PackType.CLIENT_RESOURCES, ".png", "textures")) {
                withExistingParent(path, ResourceLocation.withDefaultNamespace("item/generated")).texture("layer0", texture);
            } else {
                withExistingParent(path, ResourceLocation.withDefaultNamespace("item/template_spawn_egg"));
            }
            skip.add(entry.get());
        }

        /// 通用规则只能生成常规父模型和纹理引用，不能覆盖 Blockbench 几何、特殊 display、
        /// predicate overrides 或 forge:separate_transforms。ExistingFileHelper 的资源管理器
        /// 只查询 --existing 输入，不会把本轮刚登记的 generatedModels 当作手写资源，因此可在
        /// 所有规则执行后统一撤销误生成项，同时仍允许其他生成模型引用这些手写模型。
        generatedModels.keySet().removeIf(this::hasHandwrittenModel);
    }

    /// 手持高清但是物品栏16x
    private void separateModel(PortDeferredItem<?> deferredItem, ModelFile parentModel, String parentPath) {
        String path = deferredItem.getId().getPath();
        getBuilder(path).guiLight(BlockModel.GuiLight.FRONT).customLoader((builder, helper) -> {
            ResourceLocation none = Confluence.asResource("");
            ResourceLocation bigTexture = Confluence.asResource("item/" + parentPath + path);
            ResourceLocation headTexture = bigTexture.withSuffix("_head");
            if (!existingFileHelper.exists(headTexture, PackType.CLIENT_RESOURCES, ".png", "textures")) {
                headTexture = bigTexture;
            }
            ItemModelBuilder smallModel = new ItemModelBuilder(none, helper)
                    .parent(itemGenerated)
                    .texture("layer0", bigTexture.withSuffix("_inventory"));
            return SeparateTransformsModelBuilder.begin(builder, helper)
                    .base(new ItemModelBuilder(none, helper).parent(parentModel).texture("layer0", bigTexture))
                    .perspective(ItemDisplayContext.HEAD, new ItemModelBuilder(none, helper).parent(itemGenerated).texture("layer0", headTexture))
                    .perspective(ItemDisplayContext.GUI, smallModel)
                    .perspective(ItemDisplayContext.GROUND, smallModel)
                    .perspective(ItemDisplayContext.FIXED, smallModel);
        });
        skip.add(deferredItem.get());
    }

    /// 连枷在手中交给 Geo 手柄渲染器，物品栏与展示场景继续使用紧凑二维图标。
    private void flailModel(PortDeferredItem<?> deferredItem) {
        String path = deferredItem.getId().getPath();
        ResourceLocation none = Confluence.asResource("");
        ResourceLocation icon = Confluence.asResource("item/weapon/melee/" + path + "_inventory");
        ModelFile builtinEntity = new ModelFile.UncheckedModelFile(ResourceLocation.withDefaultNamespace("builtin/entity"));
        getBuilder(path).guiLight(BlockModel.GuiLight.FRONT)
                .customLoader((builder, helper) -> {
                    ItemModelBuilder iconModel = new ItemModelBuilder(none, helper)
                            .parent(itemGenerated)
                            .texture("layer0", icon);
                    return SeparateTransformsModelBuilder.begin(builder, helper)
                            .base(new ItemModelBuilder(none, helper)
                                    .parent(builtinEntity)
                                    .texture("particle", icon))
                            .perspective(ItemDisplayContext.GUI, iconModel)
                            .perspective(ItemDisplayContext.GROUND, iconModel)
                            .perspective(ItemDisplayContext.FIXED, iconModel);
                });
        skip.add(deferredItem.get());
    }

    private Map<PortItemRegistration, String[]> createDir(PortItemRegistration reg, String... packPaths) {
        return Map.of(reg, packPaths);
    }

    private void treasureBagModelAlias(PortDeferredItem<? extends Item> item, String textureName) {
        withExistingParent(item.getId().getPath(), "item/generated")
                .texture("layer0", Confluence.asResource("item/misc/" + textureName));
        skip.add(item.get());
    }

    private void handheldTextureAlias(PortDeferredItem<? extends Item> item, ResourceLocation texture) {
        withExistingParent(item.getId().getPath(), "item/handheld").texture("layer0", texture);
        skip.add(item.get());
    }

    /// 按候选目录检查贴图是否存在，避免依赖 texture 抛出异常而选中不存在的路径。
    private void genModels(List<Map<PortItemRegistration, String[]>> list, String parent) {
        for (Map<PortItemRegistration, String[]> map : list) {
            for (Map.Entry<PortItemRegistration, String[]> entry : map.entrySet()) {
                for (PortRegistryEntry<Item, ?> item : entry.getKey().getEntries()) {
                    if (skip.contains(item.get())) continue;
                    String path = item.getId().getPath();
                    boolean exist = false;
                    for (String packPath : entry.getValue()) {
                        ResourceLocation texture = Confluence.asResource("item/" + packPath + path);
                        if (!existingFileHelper.exists(texture, PackType.CLIENT_RESOURCES, ".png", "textures"))
                            continue;
                        withExistingParent(path, parent).texture("layer0", texture);
                        exist = true;
                        break;
                    }
                    if (!exist) withExistingParent(path, MISSING_ITEM);
                }
            }
        }
    }

    /// 判断指定物品模型是否已经由主资源目录提供。
    ///
    /// 复杂模型继续由手写 JSON 持有；只有没有手写定义的常规模型才由本 Provider 接管。
    /// 这避免通用兜底在生成目录留下同路径但功能退化的副本。
    private boolean hasHandwrittenModel(ResourceLocation model) {
        try {
            existingFileHelper.getResource(model, PackType.CLIENT_RESOURCES, ".json", "models");
            return true;
        } catch (FileNotFoundException ignored) {
            return false;
        }
    }
}
