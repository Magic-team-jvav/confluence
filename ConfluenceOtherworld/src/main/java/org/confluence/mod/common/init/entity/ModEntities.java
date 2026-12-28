package org.confluence.mod.common.init.entity;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.confluence.lib.common.entitiy.EmptyEntity;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.entity.*;
import org.confluence.mod.common.entity.fishing.BaseFishingHook;
import org.confluence.mod.common.entity.fishing.BloodyFishingHook;
import org.confluence.mod.common.entity.fishing.CurioFishingHook;
import org.confluence.mod.common.entity.fishing.HotlineFishingHook;
import org.confluence.mod.common.entity.flail.*;
import org.confluence.mod.common.entity.hook.*;
import org.confluence.mod.common.entity.minecart.*;
import org.confluence.mod.common.entity.monster.CreatureAttributeBuilder;
import org.confluence.mod.common.entity.mount.*;
import org.confluence.mod.common.entity.projectile.*;
import org.confluence.mod.common.entity.projectile.arrow.*;
import org.confluence.mod.common.entity.projectile.bomb.*;
import org.confluence.mod.common.entity.projectile.boulder.*;
import org.confluence.mod.common.entity.projectile.flail.DripplerCripplerProjectile;
import org.confluence.mod.common.entity.projectile.flail.FlaironBubbleProjectile;
import org.confluence.mod.common.entity.projectile.flail.FlowerPowerPetalProjectile;
import org.confluence.mod.common.entity.projectile.mana.*;
import org.confluence.mod.common.entity.projectile.spear.*;
import org.confluence.mod.common.entity.projectile.strip.CrystalVileShardProjectile;
import org.confluence.mod.common.entity.projectile.strip.VilethronProjectile;
import org.confluence.mod.common.entity.projectile.sword.*;
import org.confluence.mod.common.entity.projectile.whip.WhipAttackEntity;
import org.confluence.mod.common.entity.projectile.whip.WhipEffectProjectile;
import org.confluence.mod.common.entity.soulcerer.SoulLureProjectile;
import org.confluence.mod.common.entity.soulcerer.SoulStingProjectile;
import org.confluence.mod.common.entity.soulcerer.SpiritSurgeEntity;
import org.confluence.mod.common.entity.storage.ChesterEntity;
import org.confluence.mod.common.entity.storage.FlyingPiggyBankEntity;
import org.confluence.mod.common.entity.yoyo.*;
import org.confluence.mod.common.soulcerer.skill.SoulSkillParameters;
import org.confluence.mod.integration.sable.SableHelper;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(BuiltInRegistries.ENTITY_TYPE, Confluence.MODID);
    private static final Map<Supplier<? extends EntityType<? extends LivingEntity>>, Supplier<CreatureAttributeBuilder.Definition>> ATTRIBUTES = new LinkedHashMap<>();
    private static final Map<EntityType<?>, CreatureAttributeBuilder.Definition> CREATURE_DEFINITIONS = new LinkedHashMap<>();

    /// 牢枕专用
    public static final DeferredHolder<EntityType<?>, EntityType<EmptyEntity>> EMPTY_ENTITY = register("empty_entity", "空实体", id -> EntityType.Builder.of(EmptyEntity::new, MobCategory.MISC).build(id.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<MartianReinforcement>> MARTIAN_REINFORCEMENT = register("martian_reinforcement", "火星支援信标", id -> EntityType.Builder.of(MartianReinforcement::new, MobCategory.MISC).sized(0.1F, 0.1F).clientTrackingRange(16).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<MartianElectricBolt>> MARTIAN_ELECTRIC_BOLT = register("martian_electric_bolt", "火星电击束", id -> EntityType.Builder.of(MartianElectricBolt::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(10).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<ElectricSpear>> ELECTRIC_SPEAR = register("electric_spear", "电矛", id -> EntityType.Builder.of(ElectricSpear::new, MobCategory.MISC).sized(0.1F, 0.1F).clientTrackingRange(10).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<MonsterLaser>> MONSTER_LASER = register("monster_laser", "怪物激光", id -> EntityType.Builder.of(MonsterLaser::new, MobCategory.MISC).sized(0.2F, 0.2F).clientTrackingRange(16).updateInterval(1).build(id.toString()));

    /// 炸弹
    public static final DeferredHolder<EntityType<?>, EntityType<BaseBombEntity>> BOMB_ENTITY = registerBomb("bomb_entity", "炸弹", BaseBombEntity::new, BaseBombEntity.DIAMETER);
    public static final DeferredHolder<EntityType<?>, EntityType<BouncyBombEntity>> BOUNCY_BOMB_ENTITY = registerBomb("bouncy_bomb_entity", "弹力炸弹", BouncyBombEntity::new, BaseBombEntity.DIAMETER);
    public static final DeferredHolder<EntityType<?>, EntityType<ScarabBombEntity>> SCARAB_BOMB_ENTITY = registerBomb("scarab_bomb_entity", "圣甲虫炸弹", ScarabBombEntity::new, BaseBombEntity.DIAMETER);
    public static final DeferredHolder<EntityType<?>, EntityType<StickyBombEntity>> STICKY_BOMB_ENTITY = registerBomb("sticky_bomb_entity", "黏性炸弹", StickyBombEntity::new, BaseBombEntity.DIAMETER);
    public static final DeferredHolder<EntityType<?>, EntityType<SmokeBombEntity>> SMOKE_BOMB_ENTITY = registerBomb("smoke_bomb_entity", "烟雾弹", SmokeBombEntity::new, BaseBombEntity.DIAMETER);
    public static final DeferredHolder<EntityType<?>, EntityType<BombFishEntity>> BOMB_FISH_ENTITY = registerBomb("bomb_fish_entity", "炸弹鱼", BombFishEntity::new, BaseBombEntity.DIAMETER);
    public static final DeferredHolder<EntityType<?>, EntityType<BaseGrenadeEntity>> GRENADE = registerBomb("grenade", "手雷", BaseGrenadeEntity::new, BaseGrenadeEntity.DIAMETER);
    public static final DeferredHolder<EntityType<?>, EntityType<BouncyGrenadeEntity>> BOUNCY_GRENADE = registerBomb("bouncy_grenade", "弹力手雷", BouncyGrenadeEntity::new, BaseGrenadeEntity.DIAMETER);
    public static final DeferredHolder<EntityType<?>, EntityType<StickyGrenadeEntity>> STICKY_GRENADE = registerBomb("sticky_grenade", "黏性手雷", StickyGrenadeEntity::new, BaseGrenadeEntity.DIAMETER);
    public static final DeferredHolder<EntityType<?>, EntityType<BeenadeEntity>> BEENADE = registerBomb("beenade", "蜜蜂手雷", BeenadeEntity::new, BaseGrenadeEntity.DIAMETER);
    public static final DeferredHolder<EntityType<?>, EntityType<BaseDynamiteEntity>> DYNAMITE = registerBomb("dynamite", "炸药", BaseDynamiteEntity::new, BaseDynamiteEntity.DIAMETER);
    public static final DeferredHolder<EntityType<?>, EntityType<BouncyDynamiteEntity>> BOUNCY_DYNAMITE = registerBomb("bouncy_dynamite", "弹力炸药", BouncyDynamiteEntity::new, BaseDynamiteEntity.DIAMETER);
    public static final DeferredHolder<EntityType<?>, EntityType<StickyDynamiteEntity>> STICKY_DYNAMITE = registerBomb("sticky_dynamite", "黏性炸药", StickyDynamiteEntity::new, BaseDynamiteEntity.DIAMETER);
    public static final DeferredHolder<EntityType<?>, EntityType<BaseDirtBombEntity>> DIRT_BOMB = registerBomb("dirt_bomb", "土炸弹", BaseDirtBombEntity::new, BaseBombEntity.DIAMETER);
    public static final DeferredHolder<EntityType<?>, EntityType<StickyDirtBombEntity>> STICKY_DIRT_BOMB = registerBomb("sticky_dirt_bomb", "粘性土炸弹", StickyDirtBombEntity::new, BaseBombEntity.DIAMETER);
    public static final DeferredHolder<EntityType<?>, EntityType<DryBombEntity>> DRY_BOMB = registerBomb("dry_bomb", "干炸弹", DryBombEntity::new, BaseBombEntity.DIAMETER);
    public static final DeferredHolder<EntityType<?>, EntityType<LiquidBombEntity>> WET_BOMB = registerBomb("wet_bomb", "湿炸弹", LiquidBombEntity::new, BaseBombEntity.DIAMETER);
    public static final DeferredHolder<EntityType<?>, EntityType<LiquidBombEntity>> LAVA_BOMB = registerBomb("lava_bomb", "熔岩炸弹", LiquidBombEntity::new, BaseBombEntity.DIAMETER);
    public static final DeferredHolder<EntityType<?>, EntityType<LiquidBombEntity>> HONEY_BOMB = registerBomb("honey_bomb", "蜂蜜炸弹", LiquidBombEntity::new, BaseBombEntity.DIAMETER);

    public static final DeferredHolder<EntityType<?>, EntityType<SoulLureProjectile>> SOUL_LURE_PROJECTILE = register("soul_lure_projectile", "引魂弹幕", id -> EntityType.Builder.<SoulLureProjectile>of(SoulLureProjectile::new, MobCategory.MISC).sized(SoulSkillParameters.SOUL_LURE_ENTITY_SIZE, SoulSkillParameters.SOUL_LURE_ENTITY_SIZE).clientTrackingRange(SoulSkillParameters.SOUL_ENTITY_TRACKING_RANGE).updateInterval(SoulSkillParameters.SOUL_ENTITY_UPDATE_INTERVAL).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<SpiritSurgeEntity>> SPIRIT_SURGE = register("spirit_surge", "灵魂激荡", id -> EntityType.Builder.<SpiritSurgeEntity>of(SpiritSurgeEntity::new, MobCategory.MISC).sized(SoulSkillParameters.SOUL_ENTITY_SIZE, SoulSkillParameters.SOUL_ENTITY_SIZE).clientTrackingRange(SoulSkillParameters.SOUL_ENTITY_TRACKING_RANGE).updateInterval(SoulSkillParameters.SOUL_ENTITY_UPDATE_INTERVAL).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<SoulStingProjectile>> SOUL_STING = register("soul_sting", "魂师毒刺", id -> EntityType.Builder.<SoulStingProjectile>of(SoulStingProjectile::new, MobCategory.MISC).sized(0.4F, 0.4F).clientTrackingRange(8).updateInterval(1).noSave().build(id.toString()));

    /// 魔法
    public static final DeferredHolder<EntityType<?>, EntityType<BaseManaStaffProjectileEntity>> BASE_MANA_STAFF = register("base_mana_staff", "法杖射弹", id -> EntityType.Builder.<BaseManaStaffProjectileEntity>of(BaseManaStaffProjectileEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(10).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<VilethronProjectile>> VILETHRON = register("vilethron", "魔刺射弹", id -> EntityType.Builder.<VilethronProjectile>of(VilethronProjectile::new, MobCategory.MISC).sized(0.75F, 0.75F).clientTrackingRange(10).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CrystalVileShardProjectile>> CRYSTAL_VILE_SHARD = register("crystal_vile_shard", "魔晶碎块射弹", id -> EntityType.Builder.<CrystalVileShardProjectile>of(CrystalVileShardProjectile::new, MobCategory.MISC).sized(0.75F, 0.75F).clientTrackingRange(10).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<HurtnadoProjectile>> HURTNADO = register("hurtnado", "痛苦飓风", id -> EntityType.Builder.<HurtnadoProjectile>of(HurtnadoProjectile::new, MobCategory.MISC).sized(0.8F, 1.2F).clientTrackingRange(10).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<WaterStreamProjectile>> WATER_STREAM = register("water_stream", "水流射弹", id -> EntityType.Builder.<WaterStreamProjectile>of(WaterStreamProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(10).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<WaterBoltProjectile>> WATER_BOLT = register("water_bolt", "水弹射弹", id -> EntityType.Builder.<WaterBoltProjectile>of(WaterBoltProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(10).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<OpalStaffProjectile>> OPAL_STAFF_PROJECTILE = register("opal_staff_projectile", "欧泊洪流弹幕", id -> EntityType.Builder.<OpalStaffProjectile>of(OpalStaffProjectile::new, MobCategory.MISC).sized(0.9F, 0.9F).clientTrackingRange(10).build(id.toString()));
    /// 星体研究汇编的弹幕（基础弹幕与五种附加效果弹幕共用）。
    public static final DeferredHolder<EntityType<?>, EntityType<StellarStudiesProjectile>> STELLAR_STUDIES_PROJECTILE = registerEntityTypeWithEnglishName("stellar_studies_projectile", "星体研究汇编弹幕", "Stellar Studies Projectile", id -> EntityType.Builder.<StellarStudiesProjectile>of(StellarStudiesProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(1).build(id.toString()));
    /// 昏晓的弹幕。
    /// 昏晓的日光弹幕 / 小日光。
    public static final DeferredHolder<EntityType<?>, EntityType<LittleSunEntity>> LITTLE_SUN = registerEntityTypeWithEnglishName("little_sun", "小日光", "Little Sun", id -> EntityType.Builder.<LittleSunEntity>of(LittleSunEntity::new, MobCategory.MISC).sized(0.6F, 0.6F).clientTrackingRange(10).updateInterval(1).build(id.toString()));
    /// 昏晓的月光弹幕 / 小月光。
    public static final DeferredHolder<EntityType<?>, EntityType<LittleMoonEntity>> LITTLE_MOON = registerEntityTypeWithEnglishName("little_moon", "小月光", "Little Moon", id -> EntityType.Builder.<LittleMoonEntity>of(LittleMoonEntity::new, MobCategory.MISC).sized(0.6F, 0.6F).clientTrackingRange(10).updateInterval(1).build(id.toString()));
    /// 风页的风弹。
    public static final DeferredHolder<EntityType<?>, EntityType<WindBulletProjectile>> WIND_BULLET = registerEntityTypeWithEnglishName("wind_bullet", "风弹", "Wind Bullet", id -> EntityType.Builder.<WindBulletProjectile>of(WindBulletProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(1).build(id.toString()));
    /// 通用的追踪坠星。
    public static final DeferredHolder<EntityType<?>, EntityType<HomingFallingStarProjectile>> HOMING_FALLING_STAR = registerEntityTypeWithEnglishName("homing_falling_star", "追踪坠星", "Homing Falling Star", id -> EntityType.Builder.<HomingFallingStarProjectile>of(HomingFallingStarProjectile::new, MobCategory.MISC).sized(0.6F, 0.6F).clientTrackingRange(10).updateInterval(1).build(id.toString()));
    /// 星乐长按蓄力时悬浮在玩家头顶的聚星（纯视觉）。
    public static final DeferredHolder<EntityType<?>, EntityType<StarMusicChargeEntity>> STAR_MUSIC_CHARGE = registerEntityTypeWithEnglishName("star_music_charge", "星乐聚星", "Star Music Charge", id -> EntityType.Builder.<StarMusicChargeEntity>of(StarMusicChargeEntity::new, MobCategory.MISC).sized(0.6F, 0.6F).clientTrackingRange(10).updateInterval(1).build(id.toString()));
    /// 星惧逃出的坠星。
    public static final DeferredHolder<EntityType<?>, EntityType<StarFearStarEntity>> STAR_FEAR_STAR = registerEntityTypeWithEnglishName("star_fear_star", "星惧坠星", "Star Fear Star", id -> EntityType.Builder.<StarFearStarEntity>of(StarFearStarEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(1).build(id.toString()));
    /// 风眼的旋风。
    public static final DeferredHolder<EntityType<?>, EntityType<WindEyeTornadoEntity>> WIND_EYE_TORNADO = registerEntityTypeWithEnglishName("wind_eye_tornado", "风眼旋风", "Wind Eye Tornado", id -> EntityType.Builder.<WindEyeTornadoEntity>of(WindEyeTornadoEntity::new, MobCategory.MISC).sized(1.0F, 1.0F).clientTrackingRange(16).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<SeabedWaterColumnEntity>> SEABED_WATER_COLUMN = register("seabed_water_column", "海床水柱", id -> EntityType.Builder.of(SeabedWaterColumnEntity::new, MobCategory.MISC).sized(1.0F, 1.0F).clientTrackingRange(16).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<BallOfFireProjectile>> BALL_OF_FIRE = register("ball_of_fire", "火球弹", id -> EntityType.Builder.<BallOfFireProjectile>of(BallOfFireProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(10).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<EffectThrownPotion>> EFFECT_THROWN_POTION = register("effect_thrown_potion", "效果投掷药水", id -> EntityType.Builder.<EffectThrownPotion>of(EffectThrownPotion::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(4).updateInterval(10).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<MagicDaggerProjectile>> MAGIC_DAGGER = register("magic_dagger", "魔法飞刀射弹", id -> EntityType.Builder.<MagicDaggerProjectile>of(MagicDaggerProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<FlyingKnifeProjectile>> FLYING_KNIFE = register("flying_knife", "飞刀射弹", id -> EntityType.Builder.of(FlyingKnifeProjectile::new, MobCategory.MISC).sized(0.6F, 0.6F).clientTrackingRange(6).updateInterval(1).noSummon().noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<ThunderstrikeProjectile>> THUNDERSTRIKE_SPARK = register("thunderstrike_spark", "闪电之击电火花", id -> EntityType.Builder.<ThunderstrikeProjectile>of(ThunderstrikeProjectile::new, MobCategory.MISC).sized(0.2F, 0.2F).clientTrackingRange(8).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CrystalStormProjectile>> CRYSTAL_STORM = register("crystal_storm", "水晶风暴射弹", id -> EntityType.Builder.<CrystalStormProjectile>of(CrystalStormProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CursedFlamesProjectile>> CURSED_FLAMES = register("cursed_flames", "诅咒火射弹", id -> EntityType.Builder.<CursedFlamesProjectile>of(CursedFlamesProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<BallOfFrostProjectile>> BALL_OF_FROST = register("ball_of_frost", "寒霜球射弹", id -> EntityType.Builder.<BallOfFrostProjectile>of(BallOfFrostProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<DemonScytheProjectile>> DEMON_SCYTHE = register("demon_scythe", "恶魔镰刀射弹", id -> EntityType.Builder.<DemonScytheProjectile>of(DemonScytheProjectile::new, MobCategory.MISC).sized(1.5F, 1.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<SkullProjectile>> SKULL = register("skull", "骷髅头射弹", id -> EntityType.Builder.<SkullProjectile>of(SkullProjectile::new, MobCategory.MISC).sized(0.9F, 0.9F).build(id.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<SkeletronSkullProjectile>> SKELETRON_SKULL = register("skeletron_skull_projectile", "骷髅王头骨射弹", id -> EntityType.Builder.of(SkeletronSkullProjectile::new, MobCategory.MISC).sized(0.9F, 0.9F).clientTrackingRange(10).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CloudProjectile>> BLOOD_CLOUD = register("blood_cloud", "血云射弹", id -> EntityType.Builder.<CloudProjectile>of(CloudProjectile::new, MobCategory.MISC).sized(2, 0.8F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<RainProjectile>> BLOOD_RAIN = register("blood_rain", "血雨射弹", id -> EntityType.Builder.<RainProjectile>of(RainProjectile::new, MobCategory.MISC).sized(0.25F, 1.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CloudProjectile>> RAIN_CLOUD = register("rain_cloud", "雨云射弹", id -> EntityType.Builder.<CloudProjectile>of(CloudProjectile::new, MobCategory.MISC).sized(2, 0.8F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<RainProjectile>> RAIN = register("rain", "雨水射弹", id -> EntityType.Builder.<RainProjectile>of(RainProjectile::new, MobCategory.MISC).sized(0.25F, 1.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<GoldenShowerProjectile>> GOLDEN_SHOWER = register("golden_shower", "黄金雨射弹", id -> EntityType.Builder.<GoldenShowerProjectile>of(GoldenShowerProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<MagicMissileProjectile>> MAGIC_MISSILE = register("magic_missile", "魔法飞弹", id -> EntityType.Builder.<MagicMissileProjectile>of(MagicMissileProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<FlamelashProjectile>> FLAMELASH = register("flamelash", "烈焰火鞭", id -> EntityType.Builder.<FlamelashProjectile>of(FlamelashProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<RainbowProjectile>> RAINBOW = register("rainbow", "彩虹射弹", id -> EntityType.Builder.<RainbowProjectile>of(RainbowProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<SkyFractureProjectile>> SKY_FRACTURE = register("sky_fracture", "裂天剑", id -> EntityType.Builder.<SkyFractureProjectile>of(SkyFractureProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CrystalChargeProjectile>> CRYSTAL_CHARGE_1 = register("crystal_charge_1", "爆炸水晶1", id -> EntityType.Builder.<CrystalChargeProjectile>of(CrystalChargeProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CrystalChargeProjectile>> CRYSTAL_CHARGE_2 = register("crystal_charge_2", "爆炸水晶2", id -> EntityType.Builder.<CrystalChargeProjectile>of(CrystalChargeProjectile::new, MobCategory.MISC).sized(0.25F, 0.25F).build(id.toString()));

    /// 剑气
    public static final DeferredHolder<EntityType<?>, EntityType<GeoSwordProjectile>> GEO_SWORD = register("geo_sword", "地质剑射弹", id -> EntityType.Builder.of(GeoSwordProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<IceBladeSwordProjectile>> ICE_BLADE = register("ice_blade", "冰刃剑", id -> EntityType.Builder.of(IceBladeSwordProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<StarFuryProjectile>> STAR_FURY = register("star_fury", "天堂怒火", id -> EntityType.Builder.of(StarFuryProjectile::new, MobCategory.MISC).sized(1F, 1F).build(id.toString()));//星怒弹幕
    public static final DeferredHolder<EntityType<?>, EntityType<EnchantedSwordProjectile>> ENCHANTED_SWORD = registerEntityTypeWithEnglishName("enchanted_sword", "附魔剑射弹", "Enchanted Sword Projectile", id -> EntityType.Builder.of(EnchantedSwordProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<LightBaneProjectile>> LIGHTS_BANE = register("lights_bane", "魔光剑射弹", id -> EntityType.Builder.of(LightBaneProjectile::new, MobCategory.MISC).sized(1F, 1F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<IchorStreamProjectile>> ICHOR_STREAM = register("ichor_stream", "灵液流射弹", id -> EntityType.Builder.of(IchorStreamProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<MuramasaSlashProjectile>> MURAMASA_SLASH = register("muramasa_slash", "村正斩击射弹", id -> EntityType.Builder.of(MuramasaSlashProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<GrassSwordProjectile>> GRASS_SWORD = register("grass_sword", "草剑射弹", id -> EntityType.Builder.of(GrassSwordProjectile::new, MobCategory.MISC).sized(2F, 2F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<BeeKeeperProjectile>> BEE_KEEPER = registerEntityTypeWithEnglishName("bee_keeper", "养蜂人射弹", "Beekeeper Projectile", id -> EntityType.Builder.of(BeeKeeperProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<NightEdgeProjectile>> NIGHTS_EDGE = register("nights_edge", "永夜刃射弹", id -> EntityType.Builder.of(NightEdgeProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<ThrownPhasebladeProjectile>> PHASEBLADE = register("phaseblade", "晶光刃射弹", id -> EntityType.Builder.of(ThrownPhasebladeProjectile::new, MobCategory.MISC).sized(0.55F, 0.55F).clientTrackingRange(10).updateInterval(1).noSave().noSummon().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<ThrownPhasesaberProjectile>> PHASESABER = register("phasesaber", "晶光剑射弹", id -> EntityType.Builder.of(ThrownPhasesaberProjectile::new, MobCategory.MISC).sized(0.55F, 0.55F).clientTrackingRange(10).updateInterval(1).noSave().noSummon().build(id.toString()));
    /// 烟火之箭的烟花火箭射弹：只作为实体存在，没有对应物品。
    public static final DeferredHolder<EntityType<?>, EntityType<FireworksRocketProjectile>> FIREWORKS_ROCKET = register("fireworks_rocket", "烟花火箭射弹", id -> EntityType.Builder.<FireworksRocketProjectile>of(FireworksRocketProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(1).noSave().noSummon().build(id.toString()));

    /// 弓箭
    public static final DeferredHolder<EntityType<?>, EntityType<BaseArrowEntity>> BASE_ARROW = register("base_arrow", "泰拉箭", id -> EntityType.Builder.<BaseArrowEntity>of(BaseArrowEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<BeeArrowEntity>> BEE_ARROW = register("bee_arrow", "蜜蜂箭", id -> EntityType.Builder.<BeeArrowEntity>of(BeeArrowEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<HellBatArrowEntity>> HELL_BAT_ARROW = register("hell_bat_arrow", "地狱蝙蝠箭", id -> EntityType.Builder.<HellBatArrowEntity>of(HellBatArrowEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<FlamingArrowEntity>> FLAMING_ARROW = register("flaming_arrow", "烈焰箭", id -> EntityType.Builder.<FlamingArrowEntity>of(FlamingArrowEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<UnholyArrowEntity>> UNHOLY_ARROW = register("unholy_arrow", "邪箭", id -> EntityType.Builder.<UnholyArrowEntity>of(UnholyArrowEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<StarArrowEntity>> STAR_ARROW = register("star_arrow", "星辰箭", id -> EntityType.Builder.<StarArrowEntity>of(StarArrowEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<HellfireArrowEntity>> HELLFIRE_ARROW = register("hellfire_arrow", "狱炎箭", id -> EntityType.Builder.<HellfireArrowEntity>of(HellfireArrowEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<FrostburnArrowEntity>> FROSTBURN_ARROW = register("frostburn_arrow", "霜冻箭", id -> EntityType.Builder.<FrostburnArrowEntity>of(FrostburnArrowEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<BoneArrowEntity>> BONE_ARROW = register("bone_arrow", "骨箭", id -> EntityType.Builder.<BoneArrowEntity>of(BoneArrowEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<ShimmerArrowEntity>> SHIMMER_ARROW = register("shimmer_arrow", "微光箭", id -> EntityType.Builder.<ShimmerArrowEntity>of(ShimmerArrowEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<FossilArrowEntity>> FOSSIL_ARROW = register("fossil_arrow", "化石箭", id -> EntityType.Builder.<FossilArrowEntity>of(FossilArrowEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<FlyFishArrowEntity>> FLY_FISH_ARROW = register("fly_fish_arrow", "飞鱼箭", id -> EntityType.Builder.<FlyFishArrowEntity>of(FlyFishArrowEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<DeveloperArrowEntity>> DEVELOPER_ARROW = register("developer_arrow", "开发者箭", id -> EntityType.Builder.<DeveloperArrowEntity>of(DeveloperArrowEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    /// 风矢。
    public static final DeferredHolder<EntityType<?>, EntityType<WindArrowEntity>> WIND_ARROW = registerEntityTypeWithEnglishName("wind_arrow", "风矢", "Wind Arrow", id -> EntityType.Builder.<WindArrowEntity>of(WindArrowEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    /// 血雨。血雨弓把任意箭矢转化成它，从高空砸向目标；外观沿用既有的雨滴模型。
    public static final DeferredHolder<EntityType<?>, EntityType<BloodRainArrowEntity>> BLOOD_RAIN_ARROW = registerEntityTypeWithEnglishName("blood_rain_arrow", "血雨", "Blood Rain", id -> EntityType.Builder.<BloodRainArrowEntity>of(BloodRainArrowEntity::new, MobCategory.MISC).sized(0.25F, 1.5F).build(id.toString()));
    /// 叶绿箭（反弹）。
    public static final DeferredHolder<EntityType<?>, EntityType<ChlorophyteArrowEntity>> CHLOROPHYTE_ARROW = register("chlorophyte_arrow", "叶绿箭", id -> EntityType.Builder.<ChlorophyteArrowEntity>of(ChlorophyteArrowEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    /// 圣箭（召唤神圣之星）。
    public static final DeferredHolder<EntityType<?>, EntityType<HolyArrowEntity>> HOLY_ARROW = register("holy_arrow", "圣箭", id -> EntityType.Builder.<HolyArrowEntity>of(HolyArrowEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    /// 诅咒箭。
    public static final DeferredHolder<EntityType<?>, EntityType<CursedArrowEntity>> CURSED_ARROW = register("cursed_arrow", "诅咒箭", id -> EntityType.Builder.<CursedArrowEntity>of(CursedArrowEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    /// 灵液箭。
    public static final DeferredHolder<EntityType<?>, EntityType<IchorArrowEntity>> ICHOR_ARROW = register("ichor_arrow", "灵液箭", id -> EntityType.Builder.<IchorArrowEntity>of(IchorArrowEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    /// 毒液箭。
    public static final DeferredHolder<EntityType<?>, EntityType<VenomArrowEntity>> VENOM_ARROW = register("venom_arrow", "毒液箭", id -> EntityType.Builder.<VenomArrowEntity>of(VenomArrowEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    /// 夜明箭与它的尾迹。
    public static final DeferredHolder<EntityType<?>, EntityType<LuminiteArrowEntity>> LUMINITE_ARROW = register("luminite_arrow", "夜明箭", id -> EntityType.Builder.<LuminiteArrowEntity>of(LuminiteArrowEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<LuminiteArrowTrailEntity>> LUMINITE_ARROW_TRAIL = register("luminite_arrow_trail", "夜明箭尾迹", id -> EntityType.Builder.of(LuminiteArrowTrailEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(1).build(id.toString()));
    /// 暗影焰弓的专用箭（不注册物品形态）。
    public static final DeferredHolder<EntityType<?>, EntityType<ShadowflameArrowEntity>> SHADOWFLAME_ARROW = register("shadowflame_arrow", "暗影焰箭", id -> EntityType.Builder.<ShadowflameArrowEntity>of(ShadowflameArrowEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    /// 冰雪弓的专用箭（不注册物品形态）。
    public static final DeferredHolder<EntityType<?>, EntityType<FrostArrowEntity>> FROST_ARROW = register("frost_arrow", "寒霜箭", id -> EntityType.Builder.<FrostArrowEntity>of(FrostArrowEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    /// 神圣之星：圣箭击中方块/敌怪后落下的坠星。
    public static final DeferredHolder<EntityType<?>, EntityType<HomingFallingStarProjectile>> HALLOW_STAR = registerEntityTypeWithEnglishName("hallow_star", "神圣之星", "Hallow Star", id -> EntityType.Builder.<HomingFallingStarProjectile>of(HomingFallingStarProjectile::new, MobCategory.MISC).sized(0.6F, 0.6F).clientTrackingRange(10).updateInterval(1).build(id.toString()));

    /// 其它
    public static final DeferredHolder<EntityType<?>, EntityType<BoulderEntity>> BOULDER = register("boulder", "巨石", id -> EntityType.Builder.<BoulderEntity>of(BoulderEntity::new, MobCategory.MISC).sized(1, 1).clientTrackingRange(6).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<FollowerBoulderEntity>> FOLLOWER_BOULDER = register("follower_boulder", "跟踪巨石", id -> EntityType.Builder.<FollowerBoulderEntity>of(FollowerBoulderEntity::new, MobCategory.MISC).sized(1, 1).clientTrackingRange(6).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<ExplodeBoulderEntity>> EXPLODE_BOULDER = register("explode_boulder", "爆炸巨石", id -> EntityType.Builder.<ExplodeBoulderEntity>of(ExplodeBoulderEntity::new, MobCategory.MISC).sized(1, 1).clientTrackingRange(6).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<RollingCactusBoulderEntity>> ROLLING_CACTUS_BOULDER = register("rolling_cactus_boulder", "仙人球", id -> EntityType.Builder.<RollingCactusBoulderEntity>of(RollingCactusBoulderEntity::new, MobCategory.MISC).sized(1, 1).clientTrackingRange(6).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<RollingCactusBoulderEntity.SpikeProjectile>> ROLLING_CACTUS_SPIKE = register("rolling_cactus_spike", "仙人球尖刺", id -> EntityType.Builder.of(RollingCactusBoulderEntity.SpikeProjectile::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(6).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<TombstoneBoulderEntity>> TOMBSTONE_BOULDER = register("tombstone_boulder", "墓石巨石", id -> EntityType.Builder.<TombstoneBoulderEntity>of(TombstoneBoulderEntity::new, MobCategory.MISC).sized(1, 1).clientTrackingRange(6).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<BouncyBoulderEntity>> BOUNCY_BOULDER = register("bouncy_boulder", "弹力巨石", id -> EntityType.Builder.<BouncyBoulderEntity>of(BouncyBoulderEntity::new, MobCategory.MISC).sized(1, 1).clientTrackingRange(6).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<GhoulderEntity>> GHOULDER = register("ghoulder", "幽灵巨石", id -> EntityType.Builder.<GhoulderEntity>of(GhoulderEntity::new, MobCategory.MISC).sized(1, 1).clientTrackingRange(6).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<LavaBoulderEntity>> LAVA_BOULDER = register("lava_boulder", "熔岩巨石", id -> EntityType.Builder.<LavaBoulderEntity>of(LavaBoulderEntity::new, MobCategory.MISC).sized(1, 1).clientTrackingRange(6).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<PooBoulderEntity>> POO_BOULDER = register("poo_boulder", "臭臭巨石", id -> EntityType.Builder.<PooBoulderEntity>of(PooBoulderEntity::new, MobCategory.MISC).sized(1, 1).clientTrackingRange(6).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<SpiderBoulderEntity>> SPIDER_BOULDER = register("spider_boulder", "蜘蛛巨石", id -> EntityType.Builder.<SpiderBoulderEntity>of(SpiderBoulderEntity::new, MobCategory.MISC).sized(1, 1).clientTrackingRange(6).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<RainbowBoulderEntity>> RAINBOW_BOULDER = register("rainbow_boulder", "彩虹巨石", id -> EntityType.Builder.<RainbowBoulderEntity>of(RainbowBoulderEntity::new, MobCategory.MISC).sized(1, 1).clientTrackingRange(6).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<LifecrystalBoulderEntity>> LIFECRYSTAL_BOULDER = registerEntityTypeWithEnglishName("lifecrystal_boulder", "生命水晶巨石", "Life Crystal Boulder", id -> EntityType.Builder.<LifecrystalBoulderEntity>of(LifecrystalBoulderEntity::new, MobCategory.MISC).sized(1, 1).clientTrackingRange(6).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<Boulder3x3Entity>> BOULDER_3X = registerEntityTypeWithEnglishName("boulder_3x", "3x3巨石", "Boulder 3x", id -> EntityType.Builder.<Boulder3x3Entity>of(Boulder3x3Entity::new, MobCategory.MISC).sized(3, 3).clientTrackingRange(6).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<ThrowableDropSelfProjectile>> THROWN_KNIVE = register("thrown_knive", "投刀", id -> EntityType.Builder.of(ThrowableDropSelfProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<ThrowableDropSelfProjectile>> BONE_THROWN_KNIVE = register("bone_thrown_knive", "骨投刀射弹", id -> EntityType.Builder.of(ThrowableDropSelfProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<ThrowableDropSelfProjectile>> FROST_DAGGERFISH = register("frost_daggerfish", "寒霜飞鱼射弹", id -> EntityType.Builder.of(ThrowableDropSelfProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<ThrowableDropSelfProjectile>> DUNGEON_DEMON_BONE = register("dungeon_demon_bone", "地牢魔骨射弹", id -> EntityType.Builder.of(ThrowableDropSelfProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<ThrowableDropSelfProjectile>> SHURIKEN = register("shuriken", "手里剑", id -> EntityType.Builder.of(ThrowableDropSelfProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<ThrowableDropSelfProjectile>> JAVELIN = register("javelin", "标枪", id -> EntityType.Builder.of(ThrowableDropSelfProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<RopeCoilsProjectile>> ROPE_COILS = register("rope_coils", "绳索卷", id -> EntityType.Builder.<RopeCoilsProjectile>of(RopeCoilsProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<IceTofuBrickProjectile>> ICE_TOFU_BRICK = register("ice_tofu_brick", "冰豆腐砖", id -> EntityType.Builder.<IceTofuBrickProjectile>of(IceTofuBrickProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<SpikyBallProjectile>> SPIKY_BALL = register("spiky_ball", "尖球", id -> EntityType.Builder.<SpikyBallProjectile>of(SpikyBallProjectile::new, MobCategory.MISC).sized(0.25F, 0.25F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<ThrownWaterProjectile>> THROWN_WATER = register("thrown_water", "掷出的液体瓶", id -> EntityType.Builder.<ThrownWaterProjectile>of(ThrownWaterProjectile::new, MobCategory.MISC).sized(0.25F, 0.25F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<FlowerPetalProjectile>> FLOWER_PETAL = register("flower_petal", "花瓣射弹", id -> EntityType.Builder.<FlowerPetalProjectile>of(FlowerPetalProjectile::new, MobCategory.MISC).sized(0.25F, 0.25F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<SparkleSlimeBalloonProjectile>> SPARKLE_SLIME_BALLOON = register("sparkle_slime_balloon", "闪耀史莱姆气球", id -> EntityType.Builder.<SparkleSlimeBalloonProjectile>of(SparkleSlimeBalloonProjectile::new, MobCategory.MISC).sized(0.25F, 0.25F).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<GlowstickProjectile>> GLOWSTICK = register("glowstick", "荧光棒", id -> EntityType.Builder.<GlowstickProjectile>of(GlowstickProjectile::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(6).updateInterval(2).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<ForbiddenSignEntity>> FORBIDDEN_SIGN = register("forbidden_sign", "禁戒标记", id -> EntityType.Builder.<ForbiddenSignEntity>of(ForbiddenSignEntity::new, MobCategory.MISC).sized(0.9F, 0.9F).fireImmune().noSummon().noSave().clientTrackingRange(16).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CrystalLeafEntity>> CRYSTAL_LEAF = register("crystal_leaf", "叶状水晶", id -> EntityType.Builder.<CrystalLeafEntity>of(CrystalLeafEntity::new, MobCategory.MISC).sized(0.75F, 0.75F).fireImmune().noSummon().noSave().clientTrackingRange(16).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CrystalLeafShot>> CRYSTAL_LEAF_SHOT = register("crystal_leaf_shot", "叶状水晶射弹", id -> EntityType.Builder.<CrystalLeafShot>of(CrystalLeafShot::new, MobCategory.MISC).sized(0.25F, 0.25F).fireImmune().noSummon().noSave().clientTrackingRange(16).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<ForbiddenDustBeamEntity>> FORBIDDEN_DUST_BEAM = register("forbidden_dust_beam", "禁戒尘土束", id -> EntityType.Builder.<ForbiddenDustBeamEntity>of(ForbiddenDustBeamEntity::new, MobCategory.MISC).sized(0.4F, 0.4F).fireImmune().noSummon().clientTrackingRange(16).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<AncientStormEntity>> ANCIENT_STORM = register("ancient_storm", "远古风暴", id -> EntityType.Builder.of(AncientStormEntity::new, MobCategory.MISC).sized(3.0F, 4.0F).fireImmune().noSummon().clientTrackingRange(16).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<TitaniumShardsProjectile>> TITANIUM_SHARDS = register("titanium_shards", "钛金防护碎片", id -> EntityType.Builder.<TitaniumShardsProjectile>of(TitaniumShardsProjectile::new, MobCategory.MISC).sized(0, 0).fireImmune().noSummon().noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<FallingStarItemEntity>> FALLING_STAR = register("falling_star", "坠落之星", id -> EntityType.Builder.<FallingStarItemEntity>of(FallingStarItemEntity::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(16).updateInterval(20).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<TreasureBagItemEntity>> TREASURE_BAG = register("treasure_bag", "宝藏袋", id -> EntityType.Builder.<TreasureBagItemEntity>of(TreasureBagItemEntity::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(16).updateInterval(20).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CoinPortalEntity>> COIN_PORTAL = register("coin_portal", "金币传送门", id -> EntityType.Builder.<CoinPortalEntity>of(CoinPortalEntity::new, MobCategory.MISC).sized(1.0F, 1.0F).clientTrackingRange(6).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<ThrownPowderEntity>> THROWN_POWDER = register("thrown_powder", "掷出的粉末", id -> EntityType.Builder.<ThrownPowderEntity>of(ThrownPowderEntity::new, MobCategory.MISC).sized(0.0F, 0.0F).fireImmune().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<DeadBodyPartEntity>> BODY_PART = register("body_part", "身体部件", id -> EntityType.Builder.<DeadBodyPartEntity>of(DeadBodyPartEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).fireImmune().noSave().noSummon().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<FlameCloudEntity>> FLAME_CLOUD = register("flame_cloud", "火焰云", id -> EntityType.Builder.<FlameCloudEntity>of(FlameCloudEntity::new, MobCategory.MISC).sized(5, 5).clientTrackingRange(6).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<SuperSpikyBallProjectile>> SUPER_SPIKY_BALL = register("super_spiky_ball", "超级尖球射弹", id -> EntityType.Builder.<SuperSpikyBallProjectile>of(SuperSpikyBallProjectile::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(6).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<SpearEntity>> SPEAR = register("spear", "长矛", id -> EntityType.Builder.<SpearEntity>of(SpearEntity::new, MobCategory.MISC).sized(1, 1).clientTrackingRange(6).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<StormSpearProjectile>> STORM_SPEAR_SHOT = register("storm_spear_shot", "风暴之矛射弹", id -> EntityType.Builder.of(StormSpearProjectile::new, MobCategory.MISC).sized(0.75F, 0.75F).clientTrackingRange(6).fireImmune().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<SporeCloudProjectile>> SPORE_CLOUD = register("spore_cloud", "孢子云", id -> EntityType.Builder.of(SporeCloudProjectile::new, MobCategory.MISC).sized(0.75F, 0.75F).clientTrackingRange(64).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<NorthPoleProjectile>> NORTH_POLE = register("north_pole", "北极矛射弹", id -> EntityType.Builder.of(NorthPoleProjectile::new, MobCategory.MISC).sized(0.75F, 0.75F).clientTrackingRange(6).fireImmune().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<NorthPoleSubProjectile>> NORTH_POLE_SUB = register("north_pole_sub", "北极矛子射弹", id -> EntityType.Builder.of(NorthPoleSubProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(64).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<MushroomProjectile>> MUSHROOM = register("mushroom", "蘑菇孢子", id -> EntityType.Builder.of(MushroomProjectile::new, MobCategory.MISC).sized(0.75F, 0.75F).clientTrackingRange(6).fireImmune().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<GhastlyProjectile>> GHASTLY = register("ghastly", "恐魂射弹", id -> EntityType.Builder.of(GhastlyProjectile::new, MobCategory.MISC).sized(2.5F, 2.5F).clientTrackingRange(6).fireImmune().build(id.toString()));

    /// 鱼钩
    public static final DeferredHolder<EntityType<?>, EntityType<BaseFishingHook>> BASE_FISHING_HOOK = register("base_fishing_hook", "钓鱼钩", id -> EntityType.Builder.<BaseFishingHook>of(BaseFishingHook::new, MobCategory.MISC).noSave().noSummon().sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(5).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<HotlineFishingHook>> HOTLINE_FISHING_HOOK = register("hotline_fishing_hook", "熔线钓鱼钩", id -> EntityType.Builder.<HotlineFishingHook>of(HotlineFishingHook::new, MobCategory.MISC).noSave().noSummon().fireImmune().sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(5).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CurioFishingHook>> CURIO_FISHING_HOOK = register("curio_fishing_hook", "钓鱼钩", id -> EntityType.Builder.<CurioFishingHook>of(CurioFishingHook::new, MobCategory.MISC).noSave().noSummon().sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(5).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<BloodyFishingHook>> BLOODY_FISHING_HOOK = register("bloody_fishing_hook", "血腥钓鱼钩", id -> EntityType.Builder.<BloodyFishingHook>of(BloodyFishingHook::new, MobCategory.MISC).noSave().noSummon().sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(5).build(id.toString()));

    /// 钩爪
    public static final DeferredHolder<EntityType<?>, EntityType<BaseHookEntity>> BASE_HOOK = registerHook("base_hook", "钩", BaseHookEntity::new);
    public static final DeferredHolder<EntityType<?>, EntityType<AbstractHookEntity.Impl>> WEB_SLINGER = registerHook("web_slinger", "蛛丝吊索钩", AbstractHookEntity.Impl::new);
    public static final DeferredHolder<EntityType<?>, EntityType<AbstractHookEntity.Impl>> SKELETRON_HAND = registerHook("skeletron_hand_hook", "骷髅王之手", AbstractHookEntity.Impl::new);
    public static final DeferredHolder<EntityType<?>, EntityType<AbstractHookEntity.Impl>> SLIME_HOOK = registerHook("slime_hook", "史莱姆钩", AbstractHookEntity.Impl::new);
    public static final DeferredHolder<EntityType<?>, EntityType<AbstractHookEntity.Impl>> FISH_HOOK = registerHook("fish_hook", "钓鱼钩", AbstractHookEntity.Impl::new);
    public static final DeferredHolder<EntityType<?>, EntityType<AbstractHookEntity.Impl>> IVY_WHIP = registerHook("ivy_whip", "常春藤鞭", AbstractHookEntity.Impl::new);
    public static final DeferredHolder<EntityType<?>, EntityType<AbstractHookEntity.Impl>> BAT_HOOK = registerHook("bat_hook", "蝙蝠钩", AbstractHookEntity.Impl::new);
    public static final DeferredHolder<EntityType<?>, EntityType<AbstractHookEntity.Impl>> CANDY_CANE_HOOK = registerHook("candy_cane_hook", "糖棒钩", AbstractHookEntity.Impl::new);
    public static final DeferredHolder<EntityType<?>, EntityType<DualHookEntity>> DUAL_HOOK = registerHook("dual_hook", "双钩", DualHookEntity::new);
    public static final DeferredHolder<EntityType<?>, EntityType<HookOfDissonanceEntity>> HOOK_OF_DISSONANCE = registerHookWithEnglishName("hook_of_dissonance", "失谐钩爪", "Hook of Dissonance", HookOfDissonanceEntity::new);
    public static final DeferredHolder<EntityType<?>, EntityType<AbstractHookEntity.Impl>> THORN_HOOK = registerHook("thorn_hook", "荆棘钩", AbstractHookEntity.Impl::new);
    public static final DeferredHolder<EntityType<?>, EntityType<MimicHookEntity>> MIMIC_HOOK = registerHook("mimic_hook", "仿生钩", MimicHookEntity::new);
    public static final DeferredHolder<EntityType<?>, EntityType<AbstractHookEntity.Impl>> ANTI_GRAVITY_HOOK = registerHookWithEnglishName("anti_gravity_hook", "反重力钩", "Anti-Gravity Hook", AbstractHookEntity.Impl::new);
    public static final DeferredHolder<EntityType<?>, EntityType<AbstractHookEntity.Impl>> SPOOKY_HOOK = registerHook("spooky_hook", "诡异钩", AbstractHookEntity.Impl::new);
    public static final DeferredHolder<EntityType<?>, EntityType<AbstractHookEntity.Impl>> CHRISTMAS_HOOK = registerHook("christmas_hook", "圣诞钩", AbstractHookEntity.Impl::new);
    public static final DeferredHolder<EntityType<?>, EntityType<LunarHookEntity>> LUNAR_HOOK = registerHook("lunar_hook", "月亮钩", LunarHookEntity::new);
    /* todo 静止钩 */

    /// 连枷
    public static final DeferredHolder<EntityType<?>, EntityType<BaseFlailEntity>> FLAIL_ENTITY = register("flail", "链球", id -> EntityType.Builder.of(BaseFlailEntity::new, MobCategory.MISC).sized(0.75F, 0.75F).clientTrackingRange(6).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<SkeletonFlailEntity>> SKELETON_FLAIL = register("skeleton_flail", "生锈装甲骷髅连枷", id -> EntityType.Builder.of(SkeletonFlailEntity::new, MobCategory.MISC).sized(0.75F, 0.75F).clientTrackingRange(8).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<GuardianFlailEntity>> GUARDIAN_FLAIL_ENTITY = register("guardian_flail", "守卫连枷", id -> EntityType.Builder.<GuardianFlailEntity>of((type, level) -> new GuardianFlailEntity(type, level, false), MobCategory.MISC).sized(0.75F, 0.75F).clientTrackingRange(20).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<GuardianFlailEntity>> ANCIENT_GUARDIAN_FLAIL_ENTITY = register("ancient_guardian_flail", "远古守卫连枷", id -> EntityType.Builder.<GuardianFlailEntity>of((type, level) -> new GuardianFlailEntity(type, level, true), MobCategory.MISC).sized(0.75F, 0.75F).clientTrackingRange(24).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<FlowerPowerFlailEntity>> FLOWER_POWER_FLAIL = register("flower_power", "花之力", id -> EntityType.Builder.of(FlowerPowerFlailEntity::new, MobCategory.MISC).sized(0.75F, 0.75F).clientTrackingRange(20).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<DripplerCripplerFlailEntity>> DRIPPLER_CRIPPLER_FLAIL = register("drippler_crippler", "滴滴怪致残者", id -> EntityType.Builder.of(DripplerCripplerFlailEntity::new, MobCategory.MISC).sized(0.75F, 0.75F).clientTrackingRange(20).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<FlaironFlailEntity>> FLAIRON_FLAIL = register("flairon", "猪鲨链球", id -> EntityType.Builder.of(FlaironFlailEntity::new, MobCategory.MISC).sized(0.75F, 0.75F).clientTrackingRange(20).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<LaunchedFlailEntity>> CHAIN_KNIFE_FLAIL = register("chain_knife", "链刀", id -> EntityType.Builder.<LaunchedFlailEntity>of((type, level) -> new LaunchedFlailEntity(type, level, 0.0), MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(20).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<AnchorFlailEntity>> ANCHOR_FLAIL = register("anchor", "锚", id -> EntityType.Builder.of(AnchorFlailEntity::new, MobCategory.MISC).sized(0.9F, 0.9F).clientTrackingRange(24).updateInterval(1).noSave().build(id.toString()));

    /// 连枷投射物
    public static final DeferredHolder<EntityType<?>, EntityType<FlowerPowerPetalProjectile>> FLOWER_POWER_PETAL = register("flower_power_petal", "花之力花瓣", id -> EntityType.Builder.of(FlowerPowerPetalProjectile::new, MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(12).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<DripplerCripplerProjectile>> DRIPPLER_CRIPPLER_PROJECTILE = register("drippler_crippler_projectile", "血肉射弹", id -> EntityType.Builder.of(DripplerCripplerProjectile::new, MobCategory.MISC).sized(0.75F, 0.75F).clientTrackingRange(12).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<FlaironBubbleProjectile>> FLAIRON_BUBBLE = register("flairon_bubble", "泡泡", id -> EntityType.Builder.of(FlaironBubbleProjectile::new, MobCategory.MISC).sized(0.65F, 0.65F).clientTrackingRange(12).updateInterval(1).noSave().build(id.toString()));

    /// 矿车
    public static final DeferredHolder<EntityType<?>, EntityType<BaseMinecartEntity>> VANILLA_MINECART = registerMinecart("vanilla_minecart", "矿车", BaseMinecartEntity::new);
    public static final DeferredHolder<EntityType<?>, EntityType<BaseMinecartEntity>> WOODEN_MINECART = registerMinecart("wooden_minecart", "木制矿车", BaseMinecartEntity::new);
    public static final DeferredHolder<EntityType<?>, EntityType<GenericMinecartEntity>> GENERIC_MINECART = registerMinecart("generic_minecart", "矿车", GenericMinecartEntity::new);
    public static final DeferredHolder<EntityType<?>, EntityType<MechanicalCartEntity>> MECHANICAL_CART = registerMinecart("mechanical_cart", "机械矿车", MechanicalCartEntity::new);
    public static final DeferredHolder<EntityType<?>, EntityType<MinecarpEntity>> MINECARP = registerMinecart("minecarp", "鲤鱼矿车", MinecarpEntity::new);
    public static final DeferredHolder<EntityType<?>, EntityType<DemonicHellcartEntity>> DEMONIC_HELLCART = registerMinecart("demonic_hellcart", "恶魔地狱车", DemonicHellcartEntity::new);
    public static final DeferredHolder<EntityType<?>, EntityType<MeowmereMinecartEntity>> MEOWMERE_MINECART = registerMinecart("meowmere_minecart", "喵喵矿车", MeowmereMinecartEntity::new);
    public static final DeferredHolder<EntityType<?>, EntityType<DiggingMolecartEntity>> DIGGING_MOLECART = registerMinecart("digging_molecart", "挖掘地鼠车", DiggingMolecartEntity::new);

    public static final DeferredHolder<EntityType<?>, EntityType<BestiaryEntryDisplay>> BESTIARY_ENTRY_DISPLAY = withAttributes(register("bestiary_entry_display", "基础展示实体", id -> EntityType.Builder.of(BestiaryEntryDisplay::new, MobCategory.MISC)
                    .sized(1, 1)
                    .noSummon()
                    .noSave()
                    .build(id.toString())),
            () -> CreatureAttributeBuilder.living().build());

    /// 子弹
    public static final DeferredHolder<EntityType<?>, EntityType<StarCannonBulletEntity>> STAR_CANNON_BULLET = register("star_cannon_bullet", "星星炮射弹", id -> EntityType.Builder.<StarCannonBulletEntity>of(StarCannonBulletEntity::new, MobCategory.MISC).sized(0.5f, 0.5f).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<BeeGunBullet>> BEE_GUN_BULLET = register("bee_gun_bullet", "蜜蜂枪射弹", id -> EntityType.Builder.<BeeGunBullet>of(BeeGunBullet::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(6).build(id.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<RainbowSheep>> RAINBOW_SHEEP = withAttributes(register("rainbow_sheep", "彩虹羊", id -> EntityType.Builder.of(RainbowSheep::new, MobCategory.CREATURE)
                    .sized(0.9F, 1.3F)
                    .clientTrackingRange(10)
                    .build(id.toString())),
            () -> CreatureAttributeBuilder.critter().maxHealth(8).movementSpeed(0.23).build());
    public static final DeferredHolder<EntityType<?>, EntityType<InverseEnderMan>> INVERSE_ENDERMAN = register("inverse_enderman", "反相末影人", id -> InverseEntityType.create(InverseEnderMan::new, MobCategory.MONSTER, id.toString(), builder -> builder.sized(0.6F, 2.9F).eyeHeight(2.55F).passengerAttachments(2.80625F).clientTrackingRange(8)));

    public static final DeferredHolder<EntityType<?>, EntityType<AccumulatingEnergyEntity>> ACCUMULATING_ENERGY = register("accumulating_energy", "聚积能量", id -> EntityType.Builder.<AccumulatingEnergyEntity>of(AccumulatingEnergyEntity::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(1).build(id.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<SlimeSpikeEntity>> SLIME_SPIKE = register("slime_spike", "史莱姆尖刺", id -> EntityType.Builder.of(SlimeSpikeEntity::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10).build(id.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<DeerclopsThrownIceProjectile>> THROWN_ICE_PROJECTILE = register("thrown_ice_projectile", "抛射冰块", id -> EntityType.Builder.of(DeerclopsThrownIceProjectile::new, MobCategory.MISC).sized(1.0F, 1.0F).clientTrackingRange(10).updateInterval(1).noSave().noSummon().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<DeerclopsIcePillarProjectile>> ICE_PILLAR = register("ice_pillar", "冰柱", id -> EntityType.Builder.of(DeerclopsIcePillarProjectile::new, MobCategory.MISC).sized(1.0F, 1.0F).clientTrackingRange(10).updateInterval(1).noSave().noSummon().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<DeerclopsShadowHandProjectile>> SHADOW_HAND = register("shadow_hand", "暗影之手", id -> EntityType.Builder.of(DeerclopsShadowHandProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(1).noSave().noSummon().build(id.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<DestroyerLaserProjectile>> DESTROYER_LASER = register("destroyer_laser", "毁灭者激光", id -> EntityType.Builder.of(DestroyerLaserProjectile::new, MobCategory.MISC).sized(0.35F, 0.35F).clientTrackingRange(12).updateInterval(1).noSave().build(id.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<HillLavaPillarProjectile>> HILL_LAVA_PILLAR = register("hill_lava_pillar", "血肉山熔岩柱", id -> EntityType.Builder.of(HillLavaPillarProjectile::new, MobCategory.MISC).sized(1.0F, 0.2F).clientTrackingRange(10).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<HostileParticleProjectile>> HILL_FIRE_BOUND = register("hill_fire_bound", "血肉山火焰束", id -> EntityType.Builder.<HostileParticleProjectile>of((type, level) -> new HostileParticleProjectile(type, level, HostileParticleProjectile.Variant.HILL_FIRE_BOUND), MobCategory.MISC).sized(0.35F, 0.35F).clientTrackingRange(12).updateInterval(1).noSave().build(id.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<HostileParticleProjectile>> WALL_OF_FLESH_LASER = register("wall_of_flesh_laser", "血肉墙激光", id -> EntityType.Builder.<HostileParticleProjectile>of((type, level) -> new HostileParticleProjectile(type, level, HostileParticleProjectile.Variant.WALL_OF_FLESH_LASER), MobCategory.MISC).sized(0.35F, 0.35F).clientTrackingRange(12).updateInterval(1).noSave().build(id.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<PrimeVortexProjectile>> PRIME_VORTEX = register("prime_vortex", "机械骷髅王黑洞", id -> EntityType.Builder.of(PrimeVortexProjectile::new, MobCategory.MISC).sized(0.65F, 0.65F).clientTrackingRange(12).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<PrimeLaserProjectile>> PRIME_LASER = register("prime_laser", "机械激光", id -> EntityType.Builder.of(PrimeLaserProjectile::new, MobCategory.MISC).sized(0.35F, 0.35F).clientTrackingRange(12).updateInterval(1).noSave().build(id.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<PlanteraProjectile>> PLANTERA_SEED = register("plantera_seed", "世纪之花种子", id -> EntityType.Builder.<PlanteraProjectile>of((type, level) -> new PlanteraProjectile(type, level, PlanteraProjectile.Variant.SEED), MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(12).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<PlanteraProjectile>> PLANTERA_THORN_BALL = register("plantera_thorn_ball", "世纪之花刺球", id -> EntityType.Builder.<PlanteraProjectile>of((type, level) -> new PlanteraProjectile(type, level, PlanteraProjectile.Variant.THORN_BALL), MobCategory.MISC).sized(0.7F, 0.7F).clientTrackingRange(12).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<PlanteraProjectile>> PLANTERA_SPORE = register("plantera_spore", "世纪之花孢子", id -> EntityType.Builder.<PlanteraProjectile>of((type, level) -> new PlanteraProjectile(type, level, PlanteraProjectile.Variant.SPORE), MobCategory.MISC).sized(0.45F, 0.45F).clientTrackingRange(12).updateInterval(1).noSave().build(id.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<TwinEyeProjectile>> RETINAZER_LASER = register("retinazer_laser", "激光眼激光", id -> EntityType.Builder.<TwinEyeProjectile>of((type, level) -> new TwinEyeProjectile(type, level, TwinEyeProjectile.Variant.LASER), MobCategory.MISC).sized(0.35F, 0.35F).clientTrackingRange(12).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<TwinEyeProjectile>> SPAZMATISM_FLAME = register("spazmatism_flame", "魔焰眼火焰", id -> EntityType.Builder.<TwinEyeProjectile>of((type, level) -> new TwinEyeProjectile(type, level, TwinEyeProjectile.Variant.CURSED_FLAME), MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(12).updateInterval(1).noSave().build(id.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<AncientLightProjectile>> ANCIENT_LIGHT = register("ancient_light", "远古光明妖", id -> EntityType.Builder.of(AncientLightProjectile::new, MobCategory.MISC).sized(0.6F, 0.6F).clientTrackingRange(10).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CultistProjectile>> PROPHECYS_END = register("prophecys_end", "预言之末", id -> EntityType.Builder.<CultistProjectile>of((type, level) -> new CultistProjectile(type, level, CultistProjectile.Variant.PROPHECYS_END), MobCategory.MISC).sized(0.6F, 0.6F).clientTrackingRange(10).updateInterval(1).noSave().build(id.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<CultistProjectile>> CULTIST_FIREBALL = register("cultist_fireball", "教徒火球", id -> EntityType.Builder.<CultistProjectile>of((type, level) -> new CultistProjectile(type, level, CultistProjectile.Variant.FIREBALL), MobCategory.MISC).sized(0.55F, 0.55F).clientTrackingRange(10).updateInterval(1).noSave().noSummon().build(id.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<CultistProjectile>> CULTIST_ICE_MIST = register("cultist_ice_mist", "教徒冰雾", id -> EntityType.Builder.<CultistProjectile>of((type, level) -> new CultistProjectile(type, level, CultistProjectile.Variant.ICE_MIST), MobCategory.MISC).sized(0.8F, 0.8F).clientTrackingRange(10).updateInterval(1).noSave().noSummon().build(id.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<CultistProjectile>> CULTIST_LIGHTNING_ORB = register("cultist_lightning_orb", "教徒闪电球", id -> EntityType.Builder.<CultistProjectile>of((type, level) -> new CultistProjectile(type, level, CultistProjectile.Variant.LIGHTNING_ORB), MobCategory.MISC).sized(0.7F, 0.7F).clientTrackingRange(10).updateInterval(1).noSave().noSummon().build(id.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<PrimeCannonballProjectile>> PRIME_CANNONBALL = register("prime_cannonball", "机械炮弹", id -> EntityType.Builder.of(PrimeCannonballProjectile::new, MobCategory.MISC).sized(0.55F, 0.55F).clientTrackingRange(10).updateInterval(1).noSave().build(id.toString()));

    /// 魔法
    public static final DeferredHolder<EntityType<?>, EntityType<WhipAttackEntity>> WHIP_ATTACK = register("whip_attack", "鞭击", id -> EntityType.Builder.of(WhipAttackEntity::new, MobCategory.MISC).sized(0.1F, 0.1F).clientTrackingRange(10).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<WhipEffectProjectile>> COB_WHIP_SPIDER = registerWhipProjectile("cob_whip_spider", "蛛网鞭蜘蛛", WhipEffectProjectile.Kind.SPIDER);
    public static final DeferredHolder<EntityType<?>, EntityType<WhipEffectProjectile>> COOL_WHIP_SNOWFLAKE = registerWhipProjectile("cool_whip_snowflake", "冷鞭雪花", WhipEffectProjectile.Kind.SNOWFLAKE);
    public static final DeferredHolder<EntityType<?>, EntityType<WhipEffectProjectile>> STARCRASH_METEOR = registerWhipProjectile("starcrash_meteor", "星坠陨星", WhipEffectProjectile.Kind.METEOR);
    public static final DeferredHolder<EntityType<?>, EntityType<WhipEffectProjectile>> VULGAR_DISPLAY_OF_FLOWER_PETAL = registerWhipProjectile("vulgar_display_of_flower_petal", "花之粗鄙展示花瓣", WhipEffectProjectile.Kind.PETAL);
    public static final DeferredHolder<EntityType<?>, EntityType<WhipEffectProjectile>> DARK_HARVEST_SCYTHE = registerWhipProjectile("dark_harvest_scythe", "暗黑收割镰刀", WhipEffectProjectile.Kind.REAP);
    public static final DeferredHolder<EntityType<?>, EntityType<WhipEffectProjectile>> CONSTELLATION_STAR = registerWhipProjectile("constellation_star", "星座之星", WhipEffectProjectile.Kind.STAR);
    public static final DeferredHolder<EntityType<?>, EntityType<WhipEffectProjectile>> POSSESSION_EYE = registerWhipProjectile("possession_eye", "私有物之眼", WhipEffectProjectile.Kind.BEAM);

    public static final DeferredHolder<EntityType<?>, EntityType<ChesterEntity>> CHESTER = withAttributes(registerStorageCompanion("chester", "切斯特", ChesterEntity::new),
            () -> CreatureAttributeBuilder.critter().maxHealth(20).movementSpeed(0.35).flyingSpeed(0.45).followRange(32).build());
    public static final DeferredHolder<EntityType<?>, EntityType<FlyingPiggyBankEntity>> FLYING_PIGGY_BANK = withAttributes(registerStorageCompanion("piggy_bank", "飞行存钱罐", FlyingPiggyBankEntity::new),
            () -> CreatureAttributeBuilder.critter().maxHealth(20).movementSpeed(0.35).flyingSpeed(0.45).followRange(32).build());

    public static final DeferredHolder<EntityType<?>, EntityType<ChikCrystalProjectile>> CHIK_CRYSTAL = register("chik_crystal", "吉克水晶", id -> EntityType.Builder.of(ChikCrystalProjectile::new, MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(8).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<KrakenWaveProjectile>> KRAKEN_WAVE = register("kraken_wave", "克拉肯波纹", id -> EntityType.Builder.of(KrakenWaveProjectile::new, MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(8).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CthulhuEyeProjectile>> CTHULHU_EYE_PROJECTILE = register("cthulhu_eye_projectile", "克苏鲁之眼射弹", id -> EntityType.Builder.of(CthulhuEyeProjectile::new, MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(8).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CascadeFireProjectile>> CASCADE_FIRE = register("cascade_fire", "喷流火焰", id -> EntityType.Builder.of(CascadeFireProjectile::new, MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(8).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<TerrarianProjectile>> TERRARIAN_PROJECTILE = register("terrarian_projectile", "泰拉悠悠球射弹", id -> EntityType.Builder.of(TerrarianProjectile::new, MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(8).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<YoyoEntity>> YOYO = register("yoyo", "悠悠球", id -> EntityType.Builder.of(YoyoEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(1).noSummon().noSave().build(id.toString()));

    private static <E extends AbstractHookEntity> DeferredHolder<EntityType<?>, EntityType<E>> registerHook(String name, EntityType.EntityFactory<E> supplier) {
        int updateInterval = SableHelper.IS_LOADED ? 1 : 20;
        return ENTITIES.register(name, id -> EntityType.Builder.of(supplier, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(4).updateInterval(updateInterval).build(id.toString()));
    }

    public static final DeferredHolder<EntityType<?>, EntityType<ThrownRockProjectile>> THROWN_ROCK = register("thrown_rock", "掷出的岩石", id -> EntityType.Builder.of(ThrownRockProjectile::new, MobCategory.MISC).sized(0.4F, 0.4F).clientTrackingRange(10).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<DandelionSeed>> DANDELION_SEED = register("dandelion_seed", "蒲公英种子", id -> EntityType.Builder.of(DandelionSeed::new, MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(10).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<HopliteJavelin>> HOPLITE_JAVELIN = register("hoplite_javelin", "标枪", id -> EntityType.Builder.of(HopliteJavelin::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(10).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<FrostMonsterProjectile>> FROST_BLAST = register("frost_blast", "冰霜爆裂", id -> EntityType.Builder.<FrostMonsterProjectile>of((type, level) -> new FrostMonsterProjectile(type, level, FrostMonsterProjectile.Kind.BLAST), MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(10).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<FrostMonsterProjectile>> ICEWATER_SPIT = register("icewater_spit", "寒水唾液", id -> EntityType.Builder.<FrostMonsterProjectile>of((type, level) -> new FrostMonsterProjectile(type, level, FrostMonsterProjectile.Kind.SPIT), MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(10).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<FrostMonsterProjectile>> FROST_BEAM = register("frost_beam", "冰霜光束", id -> EntityType.Builder.<FrostMonsterProjectile>of((type, level) -> new FrostMonsterProjectile(type, level, FrostMonsterProjectile.Kind.BEAM), MobCategory.MISC).sized(0.2F, 0.2F).clientTrackingRange(10).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<AntlionSandBall>> ANTLION_SAND_BALL = register("antlion_sand_ball", "沙球", id -> EntityType.Builder.of(AntlionSandBall::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(10).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<DesertSpiritCurse>> DESERT_SPIRIT_CURSE = register("desert_spirit_curse", "沙漠幽魂的诅咒", id -> EntityType.Builder.of(DesertSpiritCurse::new, MobCategory.MISC).sized(0.4F, 0.4F).clientTrackingRange(10).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<HostileDemonScytheProjectile>> HOSTILE_DEMON_SCYTHE = register("hostile_demon_scythe_projectile", "敌对恶魔镰刀射弹", id -> EntityType.Builder.of(HostileDemonScytheProjectile::new, MobCategory.MISC).sized(1.5F, 1.5F).clientTrackingRange(10).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<PaladinHammerProjectile>> PALADIN_HAMMER_PROJECTILE = register("paladin_hammer_projectile", "圣骑士重锤弹幕", id -> EntityType.Builder.of(PaladinHammerProjectile::new, MobCategory.MISC).sized(0.9F, 0.9F).clientTrackingRange(10).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CreatureShot>> BLOOD_SHOT = register("blood_shot", "血弹", id -> EntityType.Builder.of(CreatureShot::new, MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(10).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CreatureShot>> LEGION_SNOWBALL = register("legion_snowball", "军团雪球", id -> EntityType.Builder.of(CreatureShot::new, MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(10).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CreatureShot>> LEGION_BULLET = register("legion_bullet", "雪人子弹", id -> EntityType.Builder.of(CreatureShot::new, MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(10).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CreatureShot>> BLAST_BOLT = register("blast_bolt", "爆破弹", id -> EntityType.Builder.of(CreatureShot::new, MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(10).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CreatureShot>> GLARE_CRYSTAL = register("glare_crystal", "追踪水晶", id -> EntityType.Builder.of(CreatureShot::new, MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(10).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CreatureShot>> MELON_ICE_BALL = register("melon_ice_ball", "冰傀儡冰球", id -> EntityType.Builder.of(CreatureShot::new, MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(10).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CreatureShot>> PLANTERA_BUD = register("plantera_bud", "世纪使者花苞", id -> EntityType.Builder.of(CreatureShot::new, MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(10).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CreatureShot>> BUD_PETAL = register("bud_petal", "花苞花瓣", id -> EntityType.Builder.of(CreatureShot::new, MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(10).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CreatureShot>> BUD_THORN = register("bud_thorn", "花苞刺球", id -> EntityType.Builder.of(CreatureShot::new, MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(10).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<LibrarianBook>> LIBRARIAN_BOOK = register("librarian_book", "魔法飞书", id -> EntityType.Builder.of(LibrarianBook::new, MobCategory.MISC).sized(0.35F, 0.35F).clientTrackingRange(10).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<DungeonShot>> DUNGEON_BULLET = register("dungeon_bullet", "地牢子弹", id -> EntityType.Builder.of(DungeonShot::new, MobCategory.MISC).sized(0.15F, 0.15F).clientTrackingRange(10).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<DungeonShot>> DUNGEON_ROCKET = register("dungeon_rocket", "地牢火箭", id -> EntityType.Builder.of(DungeonShot::new, MobCategory.MISC).sized(0.35F, 0.35F).clientTrackingRange(10).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<NimbusRain>> NIMBUS_RAIN = register("nimbus_rain", "雨滴", id -> EntityType.Builder.of(NimbusRain::new, MobCategory.MISC).sized(0.1F, 1.0F).clientTrackingRange(10).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<GaleCharge>> GALE_CHARGE = register("gale_charge", "雷霆风弹", id -> EntityType.Builder.of(GaleCharge::new, MobCategory.MISC).sized(0.4F, 0.4F).clientTrackingRange(10).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<HarpyFeatherProjectile>> HARPY_FEATHER = register("harpy_feather_projectile", "鸟妖羽毛弹幕", id -> EntityType.Builder.of(HarpyFeatherProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<HornetStingerProjectile>> HORNET_STINGER = register("hornet_stinger_projectile", "黄蜂毒刺射弹", id -> EntityType.Builder.of(HornetStingerProjectile::new, MobCategory.MISC).sized(0.35F, 0.35F).clientTrackingRange(10).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<UnholyTridentProjectile>> UNHOLY_TRIDENT = register("unholy_trident", "邪恶三叉戟", id -> EntityType.Builder.of(UnholyTridentProjectile::new, MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(10).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<PlantSpit>> CLINGER_FLAME = register("clinger_flame", "诅咒魔焰", id -> EntityType.Builder.<PlantSpit>of((type, level) -> new PlantSpit(type, level, PlantSpit.Kind.CURSED_FLAME), MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(10).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<PlantSpit>> FUNGI_SPORE = register("fungi_spore", "真菌孢子", id -> EntityType.Builder.<PlantSpit>of((type, level) -> new PlantSpit(type, level, PlantSpit.Kind.SPORE), MobCategory.MISC).sized(0.4F, 0.4F).clientTrackingRange(10).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<SpiderWebSpit>> SPIDER_WEB_SPIT = register("spider_web_spit", "蛛网喷吐", id -> EntityType.Builder.of(SpiderWebSpit::new, MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(10).updateInterval(1).build(id.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<HostileParticleProjectile>> RUNE_BLAST = register("rune_blast", "符文冲击", id -> EntityType.Builder.<HostileParticleProjectile>of((type, level) -> new HostileParticleProjectile(type, level, HostileParticleProjectile.Variant.RUNE_BLAST), MobCategory.MISC).sized(0.4F, 0.4F).clientTrackingRange(10).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<HostileParticleProjectile>> DARK_CASTER_PROJECTILE = register("dark_caster_projectile", "水球", id -> EntityType.Builder.<HostileParticleProjectile>of((type, level) -> new HostileParticleProjectile(type, level, HostileParticleProjectile.Variant.WATER_SPHERE), MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<HostileParticleProjectile>> CHAOS_BALL_PROJECTILE = register("chaos_ball_projectile", "混沌球", id -> EntityType.Builder.<HostileParticleProjectile>of((type, level) -> new HostileParticleProjectile(type, level, HostileParticleProjectile.Variant.CHAOS_BALL), MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<HostileParticleProjectile>> SHADOW_BEAM_PROJECTILE = register("shadow_beam_projectile", "暗影束", id -> EntityType.Builder.<HostileParticleProjectile>of((type, level) -> new HostileParticleProjectile(type, level, HostileParticleProjectile.Variant.SHADOW_BEAM), MobCategory.MISC).sized(0.35F, 0.35F).clientTrackingRange(10).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<HostileParticleProjectile>> INFERNO_BOLT_PROJECTILE = register("inferno_bolt_projectile", "狱火弹", id -> EntityType.Builder.<HostileParticleProjectile>of((type, level) -> new HostileParticleProjectile(type, level, HostileParticleProjectile.Variant.INFERNO_BOLT), MobCategory.MISC).sized(0.6F, 0.6F).clientTrackingRange(10).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<HostileParticleProjectile>> LOST_SOUL_PROJECTILE = register("lost_soul_projectile", "亡魂射弹", id -> EntityType.Builder.<HostileParticleProjectile>of((type, level) -> new HostileParticleProjectile(type, level, HostileParticleProjectile.Variant.LOST_SOUL), MobCategory.MISC).sized(0.45F, 0.45F).clientTrackingRange(10).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<HostileParticleProjectile>> VILE_SPIT_PROJECTILE = register("vile_spit_projectile", "魔唾液弹幕", id -> EntityType.Builder.<HostileParticleProjectile>of((type, level) -> new HostileParticleProjectile(type, level, HostileParticleProjectile.Variant.VILE_SPIT), MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<HostileParticleProjectile>> FIRE_IMP_PROJECTILE = register("fire_imp_projectile", "火焰小鬼弹幕", id -> EntityType.Builder.<HostileParticleProjectile>of((type, level) -> new HostileParticleProjectile(type, level, HostileParticleProjectile.Variant.FIRE_IMP), MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(1).noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<HostileParticleProjectile>> GASTROPOD_PROJECTILE = register("gastropod_projectile", "腹足怪能量弹幕", id -> EntityType.Builder.<HostileParticleProjectile>of((type, level) -> new HostileParticleProjectile(type, level, HostileParticleProjectile.Variant.GASTROPOD), MobCategory.MISC).sized(0.45F, 0.45F).clientTrackingRange(10).updateInterval(1).noSave().build(id.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<PirateShot>> PIRATE_BULLET = register("pirate_bullet", "海盗子弹", id -> EntityType.Builder.<PirateShot>of((type, level) -> new PirateShot(type, level, PirateShot.Kind.BULLET), MobCategory.MISC).sized(0.15F, 0.15F).clientTrackingRange(10).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<PirateShot>> PIRATE_FLAMING_ARROW = register("pirate_flaming_arrow", "海盗烈焰箭", id -> EntityType.Builder.<PirateShot>of((type, level) -> new PirateShot(type, level, PirateShot.Kind.ARROW), MobCategory.MISC).sized(0.2F, 0.2F).clientTrackingRange(10).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<PirateShot>> PIRATE_CANNONBALL = register("pirate_cannonball", "海盗炮弹", id -> EntityType.Builder.<PirateShot>of((type, level) -> new PirateShot(type, level, PirateShot.Kind.CANNONBALL), MobCategory.MISC).sized(0.4F, 0.4F).clientTrackingRange(10).updateInterval(1).build(id.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<NPCWeaponProjectile>> NPC_WEAPON_PROJECTILE = register("npc_weapon_projectile", "NPC武器射弹", id -> EntityType.Builder.<NPCWeaponProjectile>of(NPCWeaponProjectile::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(10).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CyborgExplosiveProjectile>> CYBORG_EXPLOSIVE = register("cyborg_explosive", "机器侠爆炸弹", id -> EntityType.Builder.<CyborgExplosiveProjectile>of(CyborgExplosiveProjectile::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(10).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<BoomerangProjectile>> BOOMERANG_PROJECTILE = register("boomerang_projectile", "回旋镖", id -> EntityType.Builder.of(BoomerangProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(1).build(id.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<NPCShadowflameSkullProjectile>> NPC_SHADOWFLAME_SKULL = register("npc_shadowflame_skull", "NPC暗影焰头骨", id -> EntityType.Builder.of(NPCShadowflameSkullProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(10).build(id.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<BaseBulletEntity>> BASE_BULLET_ENTITY = register("base_bullet", "子弹", id -> EntityType.Builder.<BaseBulletEntity>of(BaseBulletEntity::new, MobCategory.MISC).sized(0.1F, 0.1F).clientTrackingRange(16).updateInterval(1).setShouldReceiveVelocityUpdates(false).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CustomBulletEntity>> GRAVITY_BULLET_ENTITY = register("gravity_bullet", "重力子弹", id -> EntityType.Builder.<CustomBulletEntity>of(CustomBulletEntity::new, MobCategory.MISC).sized(0.1F, 0.1F).clientTrackingRange(16).updateInterval(1).setShouldReceiveVelocityUpdates(false).build(id.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<RideableUnicornMountEntity>> RIDEABLE_UNICORN = register("rideable_unicorn", "独角兽坐骑", id -> EntityType.Builder.of(
            AbstractMountEntity.factory(RideableUnicornMountEntity::new, new RideableUnicornMountEntity.Balance(
                    new AbstractMountEntity.Motion(1.1, 0.0155, 0.08, 0.2F), 0.9, 1.25, 0.92, 60F,
                    0.4F, 18F, 45F, 0.3F, 0.3F
            )), MobCategory.MISC).sized(1.2F, 1.6F).passengerAttachments(1.65F).clientTrackingRange(8).updateInterval(1).noSummon().noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<RideableLavaSharkMountEntity>> RIDEABLE_LAVA_SHARK = register("rideable_lava_shark", "岩浆鲨坐骑", id -> EntityType.Builder.of(
            AbstractMountEntity.factory(RideableLavaSharkMountEntity::new, new RideableLavaSharkMountEntity.Balance(
                    new AbstractMountEntity.Motion(0.2, 0.05, 0.08, 0F), 1.3, 0.2, 0.5, -0.2
            )), MobCategory.MISC).sized(1.5F, 0.8F).fireImmune().passengerAttachments(1.05F).clientTrackingRange(8).updateInterval(1).noSummon().noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<RideableSlimeMountEntity>> RIDEABLE_SLIME = register("rideable_slime", "史莱姆坐骑", id -> EntityType.Builder.of(
            AbstractMountEntity.factory(RideableSlimeMountEntity::new, new RideableSlimeMountEntity.Balance(
                    new AbstractMountEntity.Motion(0.367, 0.12, 0.12, 0.5F), 2.18, 40F, 10F, 0.5, 0.5
            )), MobCategory.MISC).sized(0.5F, 0.5F).passengerAttachments(0.825F).clientTrackingRange(8).updateInterval(1).noSummon().noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<RideableBeeMountEntity>> RIDEABLE_BEE = register("rideable_bee", "蜜蜂坐骑", id -> EntityType.Builder.of(
            AbstractMountEntity.factory(RideableBeeMountEntity::new, new RideableBeeMountEntity.Balance(
                    new AbstractMountEntity.Motion(0.183, 0.09, 0.03, 0F), 0.55, 0.727, 0.035, 214, 54,
                    0.1, 0.4, 12, 7
            )), MobCategory.MISC).sized(0.5F, 0.5F).passengerAttachments(0.825F).clientTrackingRange(8).updateInterval(1).noSummon().noSave().build(id.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<RideableGliderMountEntity>> RIDEABLE_GLIDER = register("rideable_glider", "滑行怪坐骑", id -> EntityType.Builder.of(
                    AbstractMountEntity.factory(RideableGliderMountEntity::new, new AbstractMountEntity.Motion(0.7, 0.035, 0.08, 0.2F)), MobCategory.MISC)
            .sized(1.5F, 1.2F).passengerAttachments(11 / 16F).clientTrackingRange(8).updateInterval(1).noSummon().noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<RideableBasiliskMountEntity>> RIDEABLE_BASILISK = register("rideable_basilisk", "蛇蜥怪坐骑", id -> EntityType.Builder.<RideableBasiliskMountEntity>of(
                    AbstractMountEntity.factory(RideableBasiliskMountEntity::new, new ChargingMountEntity.Balance(
                            new AbstractMountEntity.Motion(0.8, 0.025, 0.08, 0.2F), 0.9, 1.1, 0.4, 90F,
                            0.4F, 18F, 45F, 0.3F, 0.3F
                    )), MobCategory.MISC)
            .sized(1.5F, 1.2F).passengerAttachments(16.5F / 16F).clientTrackingRange(8).updateInterval(1).noSummon().noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<RollerSkatesMount>> BLUE_ROLLER_SKATES = rollerSkates("blue_roller_skates", "蓝色轮滑鞋坐骑");
    public static final DeferredHolder<EntityType<?>, EntityType<RollerSkatesMount>> GREEN_ROLLER_SKATES = rollerSkates("green_roller_skates", "绿色轮滑鞋坐骑");
    public static final DeferredHolder<EntityType<?>, EntityType<RollerSkatesMount>> CLASSIC_ROLLER_SKATES = rollerSkates("classic_roller_skates", "经典轮滑鞋坐骑");
    public static final DeferredHolder<EntityType<?>, EntityType<RollerSkatesMount>> PARTY_ROLLER_SKATES = rollerSkates("party_roller_skates", "派对轮滑鞋坐骑");
    public static final DeferredHolder<EntityType<?>, EntityType<GeomancerPillar>> GEOMANCER_PILLAR = register("geomancer_pillar", "地卜师石柱", id -> EntityType.Builder.of(GeomancerPillar::new, MobCategory.MISC)
            .sized(14 / 16F, 50 / 16F).clientTrackingRange(8).noSummon().noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<MonsterStreamProjectile>> HOSTILE_ICHOR_STREAM = register("hostile_ichor_stream", "敌怪灵液流", id -> EntityType.Builder.of(MonsterStreamProjectile::new, MobCategory.MISC)
            .sized(0.3F, 0.3F).clientTrackingRange(10).updateInterval(1).noSummon().noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<MonsterStreamProjectile>> GIANT_SKULL_SHADOWFLAME = register("giant_skull_shadowflame", "巨型骷髅暗影焰", id -> EntityType.Builder.of(MonsterStreamProjectile::new, MobCategory.MISC)
            .sized(0.3F, 0.3F).clientTrackingRange(10).updateInterval(1).noSummon().noSave().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<WitchSpell>> WITCH_CURSE = register("witch_curse", "女巫咒弹", id -> EntityType.Builder.of(WitchSpell::new, MobCategory.MISC)
            .sized(0.25F, 0.25F).clientTrackingRange(8).updateInterval(1).noSave().noSummon().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<WitchSpell>> DEMON_RAY = register("demon_ray", "魔化射线", id -> EntityType.Builder.of(WitchSpell::new, MobCategory.MISC)
            .sized(0.25F, 0.25F).clientTrackingRange(8).updateInterval(1).noSave().noSummon().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<WitchSpell>> POLYMORPH_RAY = register("polymorph_ray", "变形射线", id -> EntityType.Builder.of(WitchSpell::new, MobCategory.MISC)
            .sized(0.25F, 0.25F).clientTrackingRange(8).updateInterval(1).noSave().noSummon().build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<ClownBomb>> HAPPY_BOMB = register("happy_bomb", "快乐炸弹", id -> EntityType.Builder.of(ClownBomb::new, MobCategory.MISC)
            .sized(0.55F, 0.55F).clientTrackingRange(8).updateInterval(1).noSave().build(id.toString()));

    /// 被重力枪吸取后跟随玩家的物品与下落方块。
    public static final DeferredHolder<EntityType<?>, EntityType<GravityGunItemEntity>> GRAVITY_GUN_ITEM = register("gravity_gun_item", "重力枪吸附物品", id -> EntityType.Builder.<GravityGunItemEntity>of(GravityGunItemEntity::new, MobCategory.MISC)
            .sized(0.25F, 0.25F).clientTrackingRange(16).updateInterval(1).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<GravityGunFallingBlockEntity>> GRAVITY_GUN_FALLING_BLOCK = register("gravity_gun_falling_block", "重力枪吸附下落方块", id -> EntityType.Builder.<GravityGunFallingBlockEntity>of(GravityGunFallingBlockEntity::new, MobCategory.MISC)
            .sized(0.98F, 0.98F).clientTrackingRange(10).updateInterval(1).build(id.toString()));

    public static <T extends LivingEntity> DeferredHolder<EntityType<?>, EntityType<T>> withAttributes(DeferredHolder<EntityType<?>, EntityType<T>> type, Supplier<CreatureAttributeBuilder.Definition> attributes) {
        ATTRIBUTES.put(type, attributes);
        return type;
    }

    public static @Nullable CreatureAttributeBuilder.Definition creatureAttributes(EntityType<?> type) {
        return CREATURE_DEFINITIONS.get(type);
    }

    public static <T extends CreatureAttributeBuilder.BossBalance> T bossBalance(EntityType<?> entityType, Class<T> type) {
        var definition = creatureAttributes(entityType);
        if (definition == null || !type.isInstance(definition.bossBalance())) {
            throw new IllegalStateException("Missing " + type.getSimpleName() + " for " + entityType);
        }
        return type.cast(definition.bossBalance());
    }

    /// 提供只读登记模板，供阶段属性数据生成器统一输出。
    public static Map<EntityType<?>, CreatureAttributeBuilder.Definition> creatureDefinitions() {
        return Map.copyOf(CREATURE_DEFINITIONS);
    }

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.INVERSE_ENDERMAN.get(), InverseEnderMan.createAttributes().build());
        ATTRIBUTES.forEach((type, attributes) -> {
            CreatureAttributeBuilder.Definition definition = attributes.get();
            CREATURE_DEFINITIONS.put(type.get(), definition);
            event.put(type.get(), definition.attributes());
        });
    }

    public static void register(IEventBus eventBus) {
        for (DeferredRegister<EntityType<?>> register : getEntities()) {
            register.register(eventBus);
        }

        getEntities().stream().flatMap(r -> r.getEntries().stream()).forEach(holder -> BuiltInRegistries.ENTITY_TYPE.addAlias(ResourceLocation.fromNamespaceAndPath("terra_entity", holder.getId().getPath()), holder.getId()));
    }

    public static List<DeferredRegister<EntityType<?>>> getEntities() {
        return List.of(
                ENTITIES,
                MonsterEntities.ENTITIES,
                CritterEntities.ENTITIES,
                NpcEntities.ENTITIES,
                BossEntities.ENTITIES
        );
    }

    private static DeferredHolder<EntityType<?>, EntityType<WhipEffectProjectile>> registerWhipProjectile(String registryId, String chineseName, WhipEffectProjectile.Kind kind) {
        return register(registryId, chineseName, id -> EntityType.Builder
                .<WhipEffectProjectile>of((type, level) -> new WhipEffectProjectile(type, level, kind), MobCategory.MISC)
                .sized(0.1F, 0.1F)
                .clientTrackingRange(10)
                .updateInterval(1)
                .noSave()
                .build(id.toString()));
    }

    private static <E extends BaseMinecartEntity> DeferredHolder<EntityType<?>, EntityType<E>> registerMinecart(String registryId, String chineseName, EntityType.EntityFactory<E> factory) {
        DeferredHolder<EntityType<?>, EntityType<E>> entry = ENTITIES.register(registryId, id -> EntityType.Builder.of(factory, MobCategory.MISC).sized(0.98F, 0.7F).passengerAttachments(0.1875F).clientTrackingRange(8).build(id.toString()));
        Confluence.addLanguageProvider(language -> language.add(entry.get(), chineseName));
        return entry;
    }

    private static <E extends AbstractHookEntity> DeferredHolder<EntityType<?>, EntityType<E>> registerHook(String registryId, String chineseName, EntityType.EntityFactory<E> supplier) {
        DeferredHolder<EntityType<?>, EntityType<E>> entry = registerHook(registryId, supplier);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), chineseName));
        return entry;
    }

    private static <E extends BaseBombEntity> DeferredHolder<EntityType<?>, EntityType<E>> registerBomb(String registryId, String chineseName, EntityType.EntityFactory<E> supplier, float size) {
        DeferredHolder<EntityType<?>, EntityType<E>> entry = ENTITIES.register(registryId, id -> EntityType.Builder.of(supplier, MobCategory.MISC).sized(size, size).clientTrackingRange(4).updateInterval(10).fireImmune().build(id.toString()));
        Confluence.addLanguageProvider(language -> language.add(entry.get(), chineseName));
        return entry;
    }

    private static <E extends Entity> DeferredHolder<EntityType<?>, EntityType<E>> registerStorageCompanion(String registryId, String chineseName, EntityType.EntityFactory<E> factory) {
        DeferredHolder<EntityType<?>, EntityType<E>> entry = ENTITIES.register(registryId, id -> EntityType.Builder.of(factory, MobCategory.MISC)
                .sized(1.0F, 1.0F)
                .clientTrackingRange(10)
                .updateInterval(1)
                .noSummon()
                .noSave()
                .build(id.toString()));
        Confluence.addLanguageProvider(language -> language.add(entry.get(), chineseName));
        return entry;
    }

    private static DeferredHolder<EntityType<?>, EntityType<RollerSkatesMount>> rollerSkates(String id, String name) {
        return register(id, name, key -> EntityType.Builder.of(
                        AbstractMountEntity.factory(RollerSkatesMount::new, new AbstractMountEntity.Motion(0.1875, 0.045, 0.08, 1.0F)), MobCategory.MISC)
                .sized(0.6F, 1.8F).passengerAttachments(0.725F).clientTrackingRange(8).updateInterval(1).noSummon().noSave().build(key.toString()));
    }

    private static <T extends Entity> DeferredHolder<EntityType<?>, EntityType<T>> register(String registryId, String chineseName, Function<ResourceLocation, EntityType<T>> factory) {
        DeferredHolder<EntityType<?>, EntityType<T>> entry = ENTITIES.register(registryId, factory);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), chineseName));
        return entry;
    }

    private static <E extends AbstractHookEntity> DeferredHolder<EntityType<?>, EntityType<E>> registerHookWithEnglishName(String registryId, String chineseName, String englishName, EntityType.EntityFactory<E> supplier) {
        DeferredHolder<EntityType<?>, EntityType<E>> entry = registerHook(registryId, supplier);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), englishName, chineseName));
        return entry;
    }

    private static <T extends Entity> DeferredHolder<EntityType<?>, EntityType<T>> registerEntityTypeWithEnglishName(String registryId, String chineseName, String englishName, Function<ResourceLocation, EntityType<T>> factory) {
        DeferredHolder<EntityType<?>, EntityType<T>> entry = ENTITIES.register(registryId, factory);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), englishName, chineseName));
        return entry;
    }
}
