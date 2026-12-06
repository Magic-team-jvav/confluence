package org.confluence.mod.common.init.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.ConfluenceMagicLib;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.init.ModAttachmentEntityTypes;
import org.confluence.mod.common.init.ModSoundEvents;
import org.confluence.mod.common.item.summon.EyeLaserTurretStaffItem;
import org.confluence.mod.common.item.summon.SummonerWeaponItem;
import org.confluence.mod.common.summoner.SummonerHelper;
import org.confluence.mod.common.summoner.attachmentEntity.PathNode;
import org.confluence.mod.common.summoner.minion.*;
import org.mesdag.portlib.registries.PortDeferredItem;
import org.mesdag.portlib.registries.PortItemRegistration;
import org.mesdag.portlib.registries.PortRegisterHandler;

import java.util.List;
import java.util.function.Supplier;


public class SummonItems {
    public static void init() {}
    // 取wiki 75%的数值为基础再调
    public static final PortItemRegistration ITEMS = PortRegisterHandler.item(Confluence.MODID);

    public static final PortDeferredItem<SummonerWeaponItem<FinchMinion>> FINCH_STAFF = registerItem("finch_staff", "雀杖", () -> new SummonerWeaponItem<>(
                    new Item.Properties().stacksTo(1).component(ConfluenceMagicLib.MOD_RARITY, ModRarity.BLUE),
                    ModAttachmentEntityTypes.FINCH,
                    MinionSlotType.Minion,
                    3.0F,
            0.4F,
                    0.0F,
                    ModSoundEvents.USE_MINION_WEAPON,
                    null,
                    null
            ));
    public static final PortDeferredItem<SummonerWeaponItem<HornetMinion>> NEW_HORNET_STAFF = registerItemWithEnglishName("new_hornet_staff", "黄蜂法杖", "Hornet Staff", () -> new SummonerWeaponItem<>(
                    new Item.Properties().stacksTo(1).component(ConfluenceMagicLib.MOD_RARITY, ModRarity.ORANGE),
                    ModAttachmentEntityTypes.HORNET,
                    MinionSlotType.Minion,
                    8.0F,
                    0.2F,
                    0.0F,
                    ModSoundEvents.USE_MINION_WEAPON,
                    null,
                    null
            ));
    public static final PortDeferredItem<SummonerWeaponItem<IronGolemMinion>> IRON_GOLEM_STAFF = registerItem("iron_golem_staff", "铁傀儡杖", () -> new SummonerWeaponItem<>(
                    new Item.Properties().stacksTo(1).component(ConfluenceMagicLib.MOD_RARITY, ModRarity.BLUE),
                    ModAttachmentEntityTypes.IRON_GOLEM,
                    MinionSlotType.Minion,
                    16.0F,
                    1.0F,
                    0.0F,
                    ModSoundEvents.USE_MINION_WEAPON,
                    null,
                    null
            ));
    public static final PortDeferredItem<SummonerWeaponItem<SlimeMinion>> SLIME_STAFF = registerItem("slime_staff", "史莱姆法杖", () -> new SummonerWeaponItem<>(
                    new Item.Properties().stacksTo(1).component(ConfluenceMagicLib.MOD_RARITY, ModRarity.LIGHT_RED),
                    ModAttachmentEntityTypes.SLIME,
                    MinionSlotType.Minion,
                    5.0F,
            0.2F,
                    0.0F,
                    ModSoundEvents.USE_MINION_WEAPON,
                    null,
                    null
            ));
    public static final PortDeferredItem<SummonerWeaponItem<SculkWispMinion>> SCULK_WISP_STAFF = registerItem("sculk_wisp_staff", "幽匿游灵法杖", () -> new SummonerWeaponItem<>(
                    new Item.Properties().stacksTo(1).component(ConfluenceMagicLib.MOD_RARITY, ModRarity.ORANGE),
                    ModAttachmentEntityTypes.SCULK_WISP,
                    MinionSlotType.Minion,
                    7.0F,
                    1.0F,
                    0.0F,
                    ModSoundEvents.USE_MINION_WEAPON,
                    null,
                    null
            ));
    public static final PortDeferredItem<SummonerWeaponItem<ImpMinion>> IMP_STAFF = registerItem("imp_staff", "小鬼法杖", () -> new SummonerWeaponItem<>(
                    new Item.Properties().stacksTo(1).component(ConfluenceMagicLib.MOD_RARITY, ModRarity.ORANGE),
                    ModAttachmentEntityTypes.IMP,
                    MinionSlotType.Minion,
                    14.0F,
                    1.0F,
                    0.0F,
                    ModSoundEvents.SUMMON_IMP,
                    null,
                    null
            ));
    public static final PortDeferredItem<SummonerWeaponItem<SnowFlinxMinion>> SNOW_FLINX_STAFF = registerItemWithEnglishName("snow_flinx_staff", "小雪怪法杖", "Flinx Staff", () -> new SummonerWeaponItem<>(
                    new Item.Properties().stacksTo(1).component(ConfluenceMagicLib.MOD_RARITY, ModRarity.ORANGE),
                    ModAttachmentEntityTypes.SNOW_FLINX,
                    MinionSlotType.Minion,
                    7.0F,
            0.2F,
                    0.0F,
                    ModSoundEvents.USE_MINION_WEAPON,
                    null,
                    null
            ));
    public static final PortDeferredItem<SummonerWeaponItem<VampireFrogMinion>> VAMPIRE_FROG_STAFF = registerItem("vampire_frog_staff", "吸血鬼青蛙法杖", () -> new SummonerWeaponItem<>(
                    new Item.Properties().stacksTo(1).component(ConfluenceMagicLib.MOD_RARITY, ModRarity.ORANGE),
                    ModAttachmentEntityTypes.VAMPIRE_FROG,
                    MinionSlotType.Minion,
                    11.0F,
            0.5F,
                    0.0F,
                    ModSoundEvents.USE_MINION_WEAPON,
                    null,
                    null
            ));
    public static final PortDeferredItem<SummonerWeaponItem<DeadlySphereMinion>> DEADLY_SPHERE_STAFF = registerItem("deadly_sphere_staff", "致命球法杖", () -> new SummonerWeaponItem<>(
                    new Item.Properties().stacksTo(1).component(ConfluenceMagicLib.MOD_RARITY, ModRarity.YELLOW),
                    ModAttachmentEntityTypes.DEADLY_SPHERE,
                    MinionSlotType.Minion,
                    41.0F,
            0.2F,
                    0.0F,
                    ModSoundEvents.USE_MINION_WEAPON,
                    null,
                    null
            ));
    public static final PortDeferredItem<SummonerWeaponItem<SanguineBatMinion>> SANGUINE_STAFF = registerItem("sanguine_staff", "血红法杖", () -> new SummonerWeaponItem<>(
                    new Item.Properties().stacksTo(1).component(ConfluenceMagicLib.MOD_RARITY, ModRarity.LIGHT_RED),
                    ModAttachmentEntityTypes.SANGUINE_BAT,
                    MinionSlotType.Minion,
                    27.0F,
            0.3F,
                    0.0F,
                    ModSoundEvents.USE_MINION_WEAPON,
                    null,
                    null
            ));
    public static final PortDeferredItem<SummonerWeaponItem<SpiderMinion>> SPIDER_STAFF = registerItem("spider_staff", "蜘蛛法杖", () -> new SummonerWeaponItem<>(
                    new Item.Properties().stacksTo(1).component(ConfluenceMagicLib.MOD_RARITY, ModRarity.LIGHT_RED),
                    ModAttachmentEntityTypes.SPIDER,
                    MinionSlotType.Minion,
                    19.5F,
                    1.0F,
                    0.0F,
                    ModSoundEvents.ROUTINE_SUMMON,
                    null,
                    null
            ));
    public static final PortDeferredItem<SummonerWeaponItem<DesertTigerMinion>> DESERT_TIGER_STAFF = registerItem("desert_tiger_staff", "沙漠虎杖", () -> new SummonerWeaponItem<>(
                    new Item.Properties().stacksTo(1).component(ConfluenceMagicLib.MOD_RARITY, ModRarity.YELLOW),
                    ModAttachmentEntityTypes.DESERT_TIGER,
                    MinionSlotType.Minion,
                    31.0F,
            0.25F,
                    0.0F,
                    ModSoundEvents.ROUTINE_SUMMON,
                    (weapon, player, itemStack) -> {
                        DesertTigerMinion minion = weapon.createMinion(player, itemStack);
                        SummonerHelper summonerHelper = SummonerHelper.get(player);
                        MinionSlotType slotType = weapon.getSlotType(itemStack);
                        List<DesertTigerMinion> tigers = summonerHelper.getEntityData().getGroups().getOrDefault(weapon.getEntityType(), List.of()).stream()
                                .filter(DesertTigerMinion.class::isInstance)
                                .map(DesertTigerMinion.class::cast)
                                .toList();
                        if (tigers.isEmpty()) {
                            if (summonerHelper.canSummon(slotType, minion.getSlotCost())) {
                                AABB box = player.getBoundingBox();
                                Vec3 pos = box.getCenter();
                                minion.init(new PathNode(pos.offsetRandom(player.getRandom(), 2), 0, 0, 0));
                                summonerHelper.add(minion);
                            }
                        } else if (summonerHelper.canSummon(slotType, minion.getSlotCost())) {
                            DesertTigerMinion tiger = tigers.get(0);
                            tiger.setSlotCost(tiger.getSlotCost() + minion.getSlotCost());
                            tiger.setDamage(minion.getDamage());
                            tiger.setKnockback(minion.getKnockback());
                            tiger.setArmorPierce(minion.getArmorPierce());
                        }
                    },
                    null
            ));
    public static final PortDeferredItem<SummonerWeaponItem<Twins>> OPTIC_STAFF = registerItemWithEnglishName("optic_staff", "魔眼法杖", "Optic Staff", () -> new SummonerWeaponItem<>(
                    new Item.Properties().stacksTo(1).component(ConfluenceMagicLib.MOD_RARITY, ModRarity.LIGHT_RED),
                    ModAttachmentEntityTypes.TWINS,
                    MinionSlotType.Minion,
                    2.4F,
                    0.2F,
                    0.0F,
                    ModSoundEvents.USE_TERRAPRISM,
                    (weapon, player, itemStack) -> {
                        Twins laserEye = weapon.createMinion(player, itemStack);
                        laserEye.setSlotCost(1);
                        SummonerHelper summonerHelper = SummonerHelper.get(player);
                        MinionSlotType slotType = weapon.getSlotType(itemStack);
                        if (summonerHelper.canSummon(slotType, laserEye.getSlotCost())) {
                            PathNode pathNode = new PathNode(player.getBoundingBox().getCenter().offsetRandom(player.getRandom(), 2), 0, 0, 0);
                            Twins flameEye = weapon.createMinion(player, itemStack);
                            flameEye.setLaserEye(false);
                            flameEye.setSlotCost(0);
                            flameEye.setOther(laserEye);
                            laserEye.init(pathNode);
                            flameEye.init(pathNode);
                            summonerHelper.add(laserEye);
                            summonerHelper.add(flameEye);
                        }
                    },
                    null
            ));
    public static final PortDeferredItem<SummonerWeaponItem<EnchantedThrowingKnives>> BLADE_STAFF = registerItemWithEnglishName("blade_staff", "刃杖", "Blade Staff", () -> new SummonerWeaponItem<>(
                    new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON).component(ConfluenceMagicLib.MOD_RARITY, ModRarity.BLUE),
                    ModAttachmentEntityTypes.ENCHANTED_THROWING_KNIVES,
                    MinionSlotType.Minion,
                    0.6F,
                    0.0F,
                    7.5F,
                    ModSoundEvents.USE_MINION_WEAPON,
                    (weapon, player, stack) -> {
                        EnchantedThrowingKnives minion = weapon.createMinion(player, stack);
                        SummonerHelper helper = SummonerHelper.get(player);
                        if (helper.canSummon(weapon.getSlotType(stack), minion.getSlotCost())) {
                            PathNode idle = minion.getInterpolatedIdleState(1.0F);
                            Vec3 center = player.getBoundingBox().getCenter();
                            minion.init(idle.modifyPos(new Vec3(center.x, idle.pos().y, center.z)));
                            helper.add(minion);
                        }
                    },
                    null
            ) {
                @Override
                public List<Component> getTooltips(ItemStack stack, Player player) {
                    List<Component> tooltips = super.getTooltips(stack, player);
                    tooltips.add(Component.translatable("item.confluence.blade_staff.tooltip").withStyle(ChatFormatting.GRAY));
                    return tooltips;
                }
            });
    public static final PortDeferredItem<SummonerWeaponItem<TerraprismaMinion>> TERRAPRISMA = registerItem("terraprisma", "泰拉棱镜", () -> new SummonerWeaponItem<>(
                    new Item.Properties().stacksTo(1).component(ConfluenceMagicLib.MOD_RARITY, ModRarity.PINK),
                    ModAttachmentEntityTypes.TERRAPRISMA,
                    MinionSlotType.Minion,
                    67.0F,
            0.4F,
                    0.0F,
                    ModSoundEvents.USE_TERRAPRISM,
                    (weapon, player, itemStack) -> {
                        TerraprismaMinion minion = weapon.createMinion(player, itemStack);
                        SummonerHelper summonerHelper = SummonerHelper.get(player);
                        MinionSlotType slotType = weapon.getSlotType(itemStack);
                        if (summonerHelper.canSummon(slotType, minion.getSlotCost())) {
                            minion.init(minion.getInterpolatedIdleState(1));
                            minion.setOwner(player);
                            summonerHelper.add(minion);
                        }
                    },
                    null
            ));
    public static final PortDeferredItem<SummonerWeaponItem<RuinRelicMinion>> RUINOUS_STAFF = registerItemWithEnglishName("ruinous_staff", "毁灭法杖", "Ruinous Staff", () -> new SummonerWeaponItem<>(
                    new Item.Properties().stacksTo(1).component(ConfluenceMagicLib.MOD_RARITY, ModRarity.PURPLE),
                    ModAttachmentEntityTypes.RUIN_RELIC,
                    MinionSlotType.Minion,
                    30.0F,
                    0.4F,
                    0.0F,
                    ModSoundEvents.USE_MINION_WEAPON,
                    null,
                    null
            ));
    public static final PortDeferredItem<SummonerWeaponItem<EyeLaserTurretMinion>> EYE_LASER_TURRET_STAFF = registerItem("eye_laser_turret_staff", "眼球激光塔法杖", () -> new EyeLaserTurretStaffItem(
                    new Item.Properties().stacksTo(1).component(ConfluenceMagicLib.MOD_RARITY, ModRarity.ORANGE),
                    ModAttachmentEntityTypes.EYE_LASER_TURRET,
                    MinionSlotType.Sentry,
                    18F,
                    0.25F,
                    0.0F,
                    ModSoundEvents.USE_MINION_WEAPON,
                    (weapon, player, itemStack) -> {
                        EyeLaserTurretMinion minion = weapon.createMinion(player, itemStack);
                        SummonerHelper summonerHelper = SummonerHelper.get(player);
                        MinionSlotType slotType = weapon.getSlotType(itemStack);
                        if (summonerHelper.canSummon(slotType, minion.getSlotCost())) {
                            minion.init(new PathNode(player.position().offsetRandom(minion.getRandom(), 0.1f).add(0.0, 2, 0.0), 0, 0, 0));
                            summonerHelper.add(minion);
                        }
                    },
                    null
            ));

    public static final PortDeferredItem<SummonerWeaponItem<VexTotemMinion>> VEX_TOTEM = registerItemWithEnglishName("vex_totem", "恼鬼图腾", "Vex Totem", () -> new SummonerWeaponItem<>(
                    new Item.Properties().stacksTo(1).component(ConfluenceMagicLib.MOD_RARITY, ModRarity.ORANGE),
                    ModAttachmentEntityTypes.VEX_TOTEM,
                    MinionSlotType.Minion,
                    10.0F,
                    0.5F,
                    0.0F,
                    ModSoundEvents.USE_MINION_WEAPON,
                    null,
                    null
            ) {
                @Override
                public List<Component> getTooltips(ItemStack stack, Player player) {
                    List<Component> tooltips = super.getTooltips(stack, player);
                    tooltips.add(Component.translatable("item.confluence.vex_totem.tooltip").withStyle(ChatFormatting.GRAY));
                    return tooltips;
                }
            });

    public static final PortDeferredItem<SummonerWeaponItem<MiniDestroyerMinion>> MINI_EARTH_SHAKER = registerItemWithEnglishName("mini_earth_shaker", "迷你撼地锤", "Mini Earth Shaker", () -> new SummonerWeaponItem<>(
            new Item.Properties().stacksTo(1).component(ConfluenceMagicLib.MOD_RARITY, ModRarity.BLUE),
            ModAttachmentEntityTypes.MINI_DESTROYER,
            MinionSlotType.Minion,
            3.5F,
            0.2F,
            0.0F,
            ModSoundEvents.USE_MINION_WEAPON,
            (weapon, player, itemStack) -> {
                SummonerHelper helper = SummonerHelper.get(player);
                if (helper.canSummon(weapon.getSlotType(itemStack), 1)) {
                    List<MiniDestroyerMinion> segments = helper.getEntityData().get(weapon.getEntityType());
                    MiniDestroyerMinion tail = weapon.createMinion(player, itemStack);
                    MiniDestroyerMinion body;
                    if (segments.isEmpty()) {
                        MiniDestroyerMinion head = weapon.createMinion(player, itemStack);
                        body = weapon.createMinion(player, itemStack);
                        head.setSlotCost(0);
                        body.setSlotCost(0);
                        body.setOrder(1);
                        head.setSameSize(3);
                        body.setSameSize(3);
                        head.init(new PathNode(player.position().add(0, 3, 0), 0, 0, 0));
                        body.init(head.getCurrentPathNode().modifyPos(head.getPos().add(0, 0, -body.getSegmentDistance())));
                        helper.add(head);
                        helper.add(body);
                    } else {
                        body = segments.get(segments.size() - 1);
                        for (MiniDestroyerMinion segment : segments) {
                            segment.setSameSize(segments.size() + 1);
                        }
                    }
                    tail.setOrder(body.getOrder() + 1);
                    tail.setSameSize(body.getSameSize());
                    tail.init(body.getCurrentPathNode().modifyPos(body.getPos().subtract(body.getLookAngle().scale(tail.getSegmentDistance()))));
                    MiniProbeMinion probe = new MiniProbeMinion();
                    probe.copyAttributes(tail);
                    probe.attachTo(body);
                    helper.add(tail);
                    helper.add(probe);
                }
            },
            (weapon, player, itemStack) -> {
                SummonerHelper helper = SummonerHelper.get(player);
                helper.getEntityData().remove(ModAttachmentEntityTypes.MINI_DESTROYER.get());
                helper.getEntityData().remove(ModAttachmentEntityTypes.MINI_PROBE.get());
            }
    ));

    private static <T extends Item> PortDeferredItem<T> registerItem(String registryId, String chineseName, Supplier<T> factory) {
        PortDeferredItem<T> entry = ITEMS.register(registryId, factory::get);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), chineseName));
        return entry;
    }

    private static <T extends Item> PortDeferredItem<T> registerItemWithEnglishName(String registryId, String chineseName, String englishName, Supplier<T> factory) {
        PortDeferredItem<T> entry = ITEMS.register(registryId, factory::get);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), englishName, chineseName));
        return entry;
    }
}
