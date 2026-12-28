package org.confluence.mod.common.init;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.EffectCure;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.confluence.lib.ConfluenceMagicLib;
import org.confluence.lib.common.LibAttributes;
import org.confluence.lib.common.effect.PublicMobEffect;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.effect.beneficial.*;
import org.confluence.mod.common.effect.flask.FlaskEffect;
import org.confluence.mod.common.effect.flask.FlaskOfFireEffect;
import org.confluence.mod.common.effect.flask.FlaskOfGoldEffect;
import org.confluence.mod.common.effect.harmful.*;
import org.confluence.mod.common.effect.neutral.DimensionalOverlapEffect;
import org.confluence.mod.common.effect.neutral.ShimmerEffect;
import org.confluence.mod.common.effect.neutral.SparkleSlimeEffect;
import org.confluence.mod.common.soulcerer.skill.SoulSkillParameters;

import java.util.function.Function;
import java.util.function.Supplier;

import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(BuiltInRegistries.MOB_EFFECT, Confluence.MODID);
    public static final EffectCure FLASK = EffectCure.get("confluence:flask");
    public static final EffectCure CANNOT_REMOVE_BY_NURSE = EffectCure.get("confluence:cannot_remove_by_nurse");
    public static final DeferredHolder<MobEffect, EnhancedSoulEffect> ENHANCED_SOUL = registerEffectWithEnglishName("enhanced_soul", "强力附魂", "Enhanced Soul", EnhancedSoulEffect::new);
    public static final DeferredHolder<MobEffect, GoOverEffect> GO_OVER = registerEffectWithEnglishName("go_over", "复习", "Go Over", GoOverEffect::new);

    /// 魂师「附魂」类技能对应的同名增益：效果名、图标与技能一一对应，数值写在效果里。
    public static final DeferredHolder<MobEffect, MobEffect> BLOOD_RAGE = registerEffectWithEnglishName("blood_rage", "血怒", "Blood Rage", id -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0xC02020)
            .addAttributeModifier(LibAttributes.getAttackDamage(), id, SoulSkillParameters.BLOOD_RAGE_DAMAGE_BONUS, ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(LibAttributes.getRangedDamage(), id, SoulSkillParameters.BLOOD_RAGE_DAMAGE_BONUS, ADD_MULTIPLIED_TOTAL));
    public static final DeferredHolder<MobEffect, MobEffect> SOUL_PLUNDER = registerEffectWithEnglishName("soul_plunder", "掠夺之魂", "Soul Plunder", id -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0xE0A020)
            .addAttributeModifier(LibAttributes.getAttackDamage(), id, SoulSkillParameters.SOUL_PLUNDER_DAMAGE_BONUS, ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(LibAttributes.getRangedDamage(), id, SoulSkillParameters.SOUL_PLUNDER_DAMAGE_BONUS, ADD_MULTIPLIED_TOTAL));
    public static final DeferredHolder<MobEffect, MobEffect> SOUL_DRAIN = registerEffectWithEnglishName("soul_drain", "灵魂透支", "Soul Drain", () -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0x7030C0));
    /// 灵魂透支结束后的代价：期间无法使用主武器。
    public static final DeferredHolder<MobEffect, MobEffect> SOUL_DRAIN_LOCK = registerEffectWithEnglishName("soul_drain_lock", "灵魂枯竭", "Soul Depleted", () -> new PublicMobEffect(MobEffectCategory.HARMFUL, 0x301050));
    public static final DeferredHolder<MobEffect, MobEffect> STAR_CALL = registerEffectWithEnglishName("star_call", "魂引天星", "Star Call", () -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0xFFE070));
    /// 星魂连结：灵魂增伤增益结束后继承的魔法增伤，数值与时长在 `PlayerUtils` 里按来源折半写入。
    public static final DeferredHolder<MobEffect, MobEffect> STAR_LINK = registerEffectWithEnglishName("star_link", "星魂连结", "Star Link", () -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0x8060FF));
    public static final DeferredHolder<MobEffect, MobEffect> LIFE_RETURN = registerEffectWithEnglishName("life_return", "生命归还", "Life Return", () -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0xFF80A0));
    public static final DeferredHolder<MobEffect, MobEffect> SOUL_BUFFER = registerEffectWithEnglishName("soul_buffer", "灵魂缓冲", "Soul Buffer", () -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0x80D0FF));
    /// 附魂印记（debuff，挂在**敌人**身上）：技能命中带印记的敌人回 1 魂，击杀它回 2 魂。
    public static final DeferredHolder<MobEffect, MobEffect> SOUL_MARK = registerEffectWithEnglishName("soul_mark", "附魂印记", "Soul Mark", () -> new PublicMobEffect(MobEffectCategory.HARMFUL, 0x6080FF));
    public static final DeferredHolder<MobEffect, MobEffect> BOILING_BLOOD = registerEffectWithEnglishName("boiling_blood", "血液沸腾", "Boiling Blood", () -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0x900000));
    /// 灵魂突击：增益期间持续把灵魂转成子弹。
    public static final DeferredHolder<MobEffect, MobEffect> SOUL_ASSAULT = registerEffectWithEnglishName("soul_assault", "灵魂突击", "Soul Assault", () -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0x50C0FF));
    /// 附魂激荡：增益期间每 3 秒自动释放一次灵魂激荡，且不消耗灵魂。
    public static final DeferredHolder<MobEffect, MobEffect> SOUL_SURGE = registerEffectWithEnglishName("soul_surge", "附魂激荡", "Soul Surge", () -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0xA060FF));


    public static final DeferredHolder<MobEffect, MobEffect> EXQUISITELY_STUFFED = registerEffect("exquisitely_stuffed", "酒足饭饱", id -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0xFFFF00)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, id, ADD_VALUE, v -> exquisitelyStuffed(v, 0.04, 0.06, 0.08))
            .addAttributeModifier(Attributes.ARMOR, id, ADD_VALUE, v -> exquisitelyStuffed(v, 1, 2, 3))
            .addAttributeModifier(LibAttributes.getCriticalChance(), id, ADD_MULTIPLIED_TOTAL, v -> exquisitelyStuffed(v, 0.02, 0.03, 0.04))
            .addAttributeModifier(Attributes.ATTACK_SPEED, id, ADD_MULTIPLIED_TOTAL, v -> exquisitelyStuffed(v, 0.05, 0.075, 0.10))
            .addAttributeModifier(LibAttributes.getAttackDamage(), id, ADD_MULTIPLIED_TOTAL, v -> exquisitelyStuffed(v, 0.05, 0.075, 0.10))
            .addAttributeModifier(LibAttributes.getMagicDamage(), id, ADD_MULTIPLIED_TOTAL, v -> exquisitelyStuffed(v, 0.05, 0.075, 0.10))
            .addAttributeModifier(LibAttributes.getRangedDamage(), id, ADD_MULTIPLIED_TOTAL, v -> exquisitelyStuffed(v, 0.05, 0.075, 0.10))
            .addAttributeModifier(LibAttributes.getSummonDamage(), id, ADD_MULTIPLIED_TOTAL, v -> exquisitelyStuffed(v, 0.05, 0.075, 0.10))
            .addAttributeModifier(Attributes.BLOCK_BREAK_SPEED, id, ADD_MULTIPLIED_TOTAL, v -> exquisitelyStuffed(v, 0.05, 0.075, 0.10))
            .addAttributeModifier(ConfluenceMagicLib.SUMMON_KNOCKBACK, id, ADD_MULTIPLIED_TOTAL, v -> exquisitelyStuffed(v, 0.05, 0.075, 0.10)));
    public static final DeferredHolder<MobEffect, MobEffect> IRON_SKIN = registerEffectWithEnglishName("iron_skin", "铁皮", "Ironskin", id -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0x184F5)
            .addAttributeModifier(Attributes.ARMOR, id, 4, AttributeModifier.Operation.ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> ENDURANCE = registerEffect("endurance", "耐力", id -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0x708090)
            .addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, id, 1, AttributeModifier.Operation.ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> INFERNO = registerEffect("inferno", "狱火", InfernoEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> LIFE_FORCE = registerEffectWithEnglishName("life_force", "生命力", "Lifeforce", id -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0xFFC0CB)
            .addAttributeModifier(Attributes.MAX_HEALTH, id, 0.2, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    public static final DeferredHolder<MobEffect, MobEffect> RAGE = registerEffect("rage", "暴怒", id -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0xFF4500)
            .addAttributeModifier(LibAttributes.getCriticalChance(), id, 0.1, AttributeModifier.Operation.ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> WRATH = registerEffect("wrath", "怒气", id -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0xFF8C00)
            .addAttributeModifier(LibAttributes.getAttackDamage(), id, 0.1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(LibAttributes.getRangedDamage(), id, 0.1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(LibAttributes.getMagicDamage(), id, 0.1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(LibAttributes.getSummonDamage(), id, 0.1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    public static final DeferredHolder<MobEffect, MobEffect> THORNS = registerEffect("thorns", "荆棘", ThornsEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> MANA_REGENERATION = registerEffect("mana_regeneration", "魔力再生", () -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0x6600CC));
    public static final DeferredHolder<MobEffect, MobEffect> STAR_IN_A_BOTTLE = registerEffectWithEnglishName("star_in_a_bottle", "星星瓶", "Star in a Bottle", () -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0xFFFF66));
    public static final DeferredHolder<MobEffect, MobEffect> TITAN = registerEffect("titan", "泰坦", id -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0xD2B48C)
            .addAttributeModifier(Attributes.ATTACK_KNOCKBACK, id, 0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    public static final DeferredHolder<MobEffect, MobEffect> BUILDER = registerEffect("builder", "建筑工", id -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0x8B6914)
            .addAttributeModifier(Attributes.BLOCK_INTERACTION_RANGE, id, 3, AttributeModifier.Operation.ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> FISHING = registerEffect("fishing", "钓鱼", id -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0x00BFFF)
            .addAttributeModifier(ConfluenceMagicLib.FISHING_POWER, id, 15, AttributeModifier.Operation.ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> MAGIC_POWER = registerEffect("magic_power", "魔能", id -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0xCC00CC)
            .addAttributeModifier(LibAttributes.getMagicDamage(), id, 0.2, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    public static final DeferredHolder<MobEffect, MobEffect> OBSIDIAN_SKIN = registerEffect("obsidian_skin", "黑曜石皮", () -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0x660066));
    public static final DeferredHolder<MobEffect, MobEffect> LUCK_EFFECT = registerEffect("luck", "幸运", id -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0x39C5BB)
            .addAttributeModifier(Attributes.LUCK, id, AttributeModifier.Operation.ADD_VALUE, amplifier -> (amplifier + 1) * 0.5));
    public static final DeferredHolder<MobEffect, MobEffect> WATER_WALKING = registerEffect("water_walking", "水上漂", () -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0x0000BB));
    public static final DeferredHolder<MobEffect, MobEffect> HEART_REACH = registerEffectWithEnglishName("heart_reach", "拾心", "Heartreach", () -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0xAA0099));
    public static final DeferredHolder<MobEffect, MobEffect> ARCHERY = registerEffect("archery", "箭术", ArcheryEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> FLIPPER = registerEffect("flipper", "脚蹼", () -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0x000088));
    public static final DeferredHolder<MobEffect, MobEffect> SHINE = registerEffect("shine", "光芒", () -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0xFFFF66));
    public static final DeferredHolder<MobEffect, DetectionEffect> SPELUNKER = registerEffect("spelunker", "洞穴探险", () -> new DetectionEffect(0xFFFF00, 30));
    public static final DeferredHolder<MobEffect, MobEffect> HUNTER = registerEffect("hunter", "猎人", () -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0xFFC800));
    public static final DeferredHolder<MobEffect, DetectionEffect> DANGER_SENSE = registerEffectWithEnglishName("danger_sense", "危险感", "Dangersense", () -> new DetectionEffect(0xFFAFAF, 30));
    public static final DeferredHolder<MobEffect, MobEffect> MANA_SICKNESS = registerEffect("mana_sickness", "耐魔性", ManaSicknessEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> BLEEDING = registerEffect("bleeding", "流血", BleedingEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> ACID_VENOM = registerEffect("acid_venom", "酸性毒液", AcidVenomEffect::new);
    /// 烈性酸液：每秒 24 点伤害，毒液箭的第二段减益。
    public static final DeferredHolder<MobEffect, MobEffect> VENOM = registerEffectWithEnglishName("venom", "烈性酸液", "Venom", VenomEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> CURSED_INFERNO = registerEffect("cursed_inferno", "诅咒狱火", CursedInfernoEffect::new);
    public static final DeferredHolder<MobEffect, LingeringWindEffect> LINGERING_WIND = registerEffect("lingering_wind", "滞留旋风", LingeringWindEffect::new);
    public static final DeferredHolder<MobEffect, LingeringLightningEffect> LINGERING_LIGHTNING = registerEffect("lingering_lightning", "滞留雷电", LingeringLightningEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> SILENCED = registerEffect("silenced", "沉默", () -> new PublicMobEffect(MobEffectCategory.HARMFUL, 0xFFFAFA));
    public static final DeferredHolder<MobEffect, MobEffect> CURSED = registerEffect("cursed", "诅咒", () -> new PublicMobEffect(MobEffectCategory.HARMFUL, 0x4F4F4F));
    public static final DeferredHolder<MobEffect, MobEffect> WITHERED_ARMOR = registerEffect("withered_armor", "枯萎盔甲", id -> new PublicMobEffect(MobEffectCategory.HARMFUL, 0xE0EEE0)
            .addAttributeModifier(Attributes.ARMOR, id, -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    public static final DeferredHolder<MobEffect, MobEffect> ICHOR = registerEffect("ichor", "灵液", id -> new PublicMobEffect(MobEffectCategory.HARMFUL, 0xFFD700)
            .addAttributeModifier(Attributes.ARMOR, id, -15, AttributeModifier.Operation.ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> POTION_SICKNESS = registerEffect("potion_sickness", "耐药性", PotionSicknessEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> BROKEN_ARMOR = registerEffect("broken_armor", "破损盔甲", id -> new PublicMobEffect(MobEffectCategory.HARMFUL, 0x330088)
            .addAttributeModifier(Attributes.ARMOR, id, -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    public static final DeferredHolder<MobEffect, MobEffect> STONED = registerEffect("stoned", "石化", id -> new PublicMobEffect(MobEffectCategory.HARMFUL, 0x999999)
            .addAttributeModifier(Attributes.SAFE_FALL_DISTANCE, id, -3.0, AttributeModifier.Operation.ADD_VALUE)
            .addAttributeModifier(Attributes.GRAVITY, id, 0.02, AttributeModifier.Operation.ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> BLOOD_BUTCHERED = registerEffect("blood_butchered", "血腥屠宰", BloodButcheredEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> TENTACLE_SPIKES = registerEffect("tentacle_spikes", "触手钉刺", TentacleSpikesEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> LOVE = registerEffect("love", "爱情", () -> new PublicMobEffect(MobEffectCategory.NEUTRAL, 0xEE0000));
    public static final DeferredHolder<MobEffect, MobEffect> SHIMMER = registerEffect("shimmer", "闪烁", ShimmerEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> FROZEN = registerEffect("frozen", "冰冻", () -> new PublicMobEffect(MobEffectCategory.HARMFUL, 0x66CCFF));
    public static final DeferredHolder<MobEffect, MobEffect> STINKY = registerEffect("stinky", "恶臭", StinkyEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> CRATE = registerEffect("crate", "宝匣", () -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0xD88B3F));
    public static final DeferredHolder<MobEffect, MobEffect> THE_BAST_DEFENSE = registerEffect("the_bast_defense", "巴斯特防御", id -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0x000000)
            .addAttributeModifier(Attributes.ARMOR, id, 5.0, AttributeModifier.Operation.ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> SHARPENED = registerEffect("sharpened", "锋利", id -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0xDDDDDD)); // 改为事件
    public static final DeferredHolder<MobEffect, MobEffect> BEWITCHED = registerEffect("bewitched", "着魔", id -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0xDDAA33)
            .addAttributeModifier(ConfluenceMagicLib.MINION_CAPACITY, id, 1.0, AttributeModifier.Operation.ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> AMMO_BOX = registerEffect("ammo_box", "弹药箱", () -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0x119911));
    public static final DeferredHolder<MobEffect, MobEffect> COZY_FIRE = registerEffect("cozy_fire", "温馨之火", CozyFireEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> HEART_LANTERN = registerEffect("heart_lantern", "心灯", HeartLanternEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> HUNGER_DELAYED = registerEffect("hunger_delayed", "饥饿延缓", () -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0xdd6e20));
    public static final DeferredHolder<MobEffect, MobEffect> DELICIOUS = registerEffect("delicious", "美味", () -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0xf25778));
    public static final DeferredHolder<MobEffect, MobEffect> CHOKING = registerEffect("choking", "干噎", id -> new PublicMobEffect(MobEffectCategory.HARMFUL, 0x708090)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, id, -0.30F, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    public static final DeferredHolder<MobEffect, MobEffect> MIDAS = registerEffect("midas", "迈达斯", () -> new PublicMobEffect(MobEffectCategory.HARMFUL, 0xFFAA00));
    public static final DeferredHolder<MobEffect, MobEffect> TIPSY = registerEffect("tipsy", "踉跄", id -> new PublicMobEffect(MobEffectCategory.NEUTRAL, 0xBBBB00)
            .addAttributeModifier(Attributes.ARMOR, id, -2, AttributeModifier.Operation.ADD_VALUE)
            .addAttributeModifier(LibAttributes.getCriticalChance(), id, 0.02, AttributeModifier.Operation.ADD_VALUE)
            .addAttributeModifier(Attributes.ATTACK_SPEED, id, 0.1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(LibAttributes.getAttackDamage(), id, 0.1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    public static final DeferredHolder<MobEffect, MobEffect> CLAIRVOYANCE = registerEffect("clairvoyance", "灵视", id -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0x9999FF)
            .addAttributeModifier(ConfluenceMagicLib.MAX_MANA, id, 20, AttributeModifier.Operation.ADD_VALUE)
            .addAttributeModifier(LibAttributes.getMagicDamage(), id, 0.05, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(LibAttributes.getCriticalChance(), id, 0.02, AttributeModifier.Operation.ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> HOLY_PROTECTION = registerEffect("holy_protection", "神圣防护", () -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0x8888FF));
    public static final DeferredHolder<MobEffect, MobEffect> TITANIUM_BARRIER = registerEffect("titanium_barrier", "钛金屏障", () -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0xb9bfbf));
    public static final DeferredHolder<MobEffect, MobEffect> FROSTBITE = registerEffect("frostbite", "冻伤", FrostbiteEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> SHADOWFLAME = registerEffect("shadowflame", "暗影焰", ShadowflameEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> SUMMONING = registerEffect("summoning", "召唤", id -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0x9cf257)
            .addAttributeModifier(ConfluenceMagicLib.MINION_CAPACITY, id, 1, AttributeModifier.Operation.ADD_VALUE));
    /// 星惧：鞭子打出的坠星被施法者接住后获得的增益，仆从数量 +1。
    public static final DeferredHolder<MobEffect, MobEffect> STAR_HARVEST = registerEffectWithEnglishName("star_harvest", "摘星", "Star Harvest", id -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0xFFE070)
            .addAttributeModifier(ConfluenceMagicLib.MINION_CAPACITY, id, 1.0, AttributeModifier.Operation.ADD_VALUE));
    /// 极昼：被极昼箭矢命中的敌人身上留下会灼烧的印记。
    public static final DeferredHolder<MobEffect, PolarMarkEffect> POLAR_MARK = registerEffectWithEnglishName("polar_mark", "极昼灼烧", "Polar Mark", PolarMarkEffect::new);
    /// 极昼环：反复打击 2 级极昼灼烧的敌怪后获得的强化，让极昼弓的箭矢自带赋予印记的光环。
    public static final DeferredHolder<MobEffect, MobEffect> POLAR_RING = registerEffectWithEnglishName("polar_ring", "极昼环", "Polar Ring", id -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0xFFE066));
    public static final DeferredHolder<MobEffect, MobEffect> WATER_CANDLE = registerEffect("water_candle", "水蜡烛", WaterCandleEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> SHADOW_CANDLE = registerEffect("shadow_candle", "暗影蜡烛", () -> new PublicMobEffect(MobEffectCategory.NEUTRAL, 0x9FEFFF));
    public static final DeferredHolder<MobEffect, MobEffect> PEACE_CANDLE = registerEffect("peace_candle", "和平蜡烛", id -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0xda9ae0)
            .addAttributeModifier(ConfluenceMagicLib.MOB_SPAWN_SPEED_MULTIPLIER, id, AttributeModifier.Operation.ADD_VALUE, i -> (i + 1) * -0.26)
            .addAttributeModifier(ConfluenceMagicLib.MOB_SPAWN_COUNT_MULTIPLIER, id, AttributeModifier.Operation.ADD_VALUE, i -> (i + 1) * -0.30));
    public static final DeferredHolder<MobEffect, MobEffect> HAPPY = registerEffectWithEnglishName("happy", "快乐！", "Happy!", id -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0xe6ad25)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, id.withSuffix("_doubling"), AttributeModifier.Operation.ADD_MULTIPLIED_BASE, i -> (i + 1) * 1.1)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, id, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, i -> (i + 1) * 0.1)
            .addAttributeModifier(ConfluenceMagicLib.MOB_SPAWN_SPEED_MULTIPLIER, id, AttributeModifier.Operation.ADD_VALUE, i -> (i + 1) * -0.13)
            .addAttributeModifier(ConfluenceMagicLib.MOB_SPAWN_COUNT_MULTIPLIER, id, AttributeModifier.Operation.ADD_VALUE, i -> (i + 1) * -0.20));
    public static final DeferredHolder<MobEffect, MobEffect> CALM = registerEffect("calm", "冷静", id -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0x6469ca)
            .addAttributeModifier(ConfluenceMagicLib.MOB_SPAWN_SPEED_MULTIPLIER, id, AttributeModifier.Operation.ADD_VALUE, i -> (i + 1) * -0.49)
            .addAttributeModifier(ConfluenceMagicLib.MOB_SPAWN_COUNT_MULTIPLIER, id, AttributeModifier.Operation.ADD_VALUE, i -> (i + 1) * -0.5)); //对比初始值多-0.1来拟合效果，数值暂定
    public static final DeferredHolder<MobEffect, MobEffect> BATTLE = registerEffect("battle", "战斗", id -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0x8b64ca)
            .addAttributeModifier(ConfluenceMagicLib.MOB_SPAWN_SPEED_MULTIPLIER, id, AttributeModifier.Operation.ADD_MULTIPLIED_BASE, i -> (i + 1) * 0.5)  //0.5 就大概是翻倍了，数值暂定
            .addAttributeModifier(ConfluenceMagicLib.MOB_SPAWN_COUNT_MULTIPLIER, id, AttributeModifier.Operation.ADD_MULTIPLIED_BASE, i -> (i + 1) * 0.5));
    public static final DeferredHolder<MobEffect, MobEffect> ENEMY_BANNER = registerEffect("enemy_banner", "敌怪旗", () -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0xAA0000));
    public static final DeferredHolder<MobEffect, MobEffect> AROMATIC_SATIATION = registerEffect("aromatic_satiation", "芳息饱腹", AromaticSatiationEffect::new);

    // 药剂
    public static final DeferredHolder<MobEffect, FlaskEffect> WEAPON_IMBUE_FIRE = registerEffectWithEnglishName("weapon_imbue_fire", "武器灌注：火焰", "Weapon Imbue: Fire", FlaskOfFireEffect::new);
    public static final DeferredHolder<MobEffect, FlaskEffect> WEAPON_IMBUE_GOLD = registerEffectWithEnglishName("weapon_imbue_gold", "武器灌注：金", "Weapon Imbue: Gold", FlaskOfGoldEffect::new);

    // TODO 需要细调
    public static final DeferredHolder<MobEffect, MobEffect> DIMENSIONAL_OVERLAP = registerEffect("dimensional_overlap", "维度重叠", id -> new DimensionalOverlapEffect()
            .addAttributeModifier(ConfluenceMagicLib.VOID_EROSION_DELTA, id, AttributeModifier.Operation.ADD_VALUE, i -> i <= 0 ? -128.0f : -220.0f));

    // ------------------------------------------------------------------
    // ------------------------------------------------------------------
    public static final DeferredHolder<MobEffect, MobEffect> JUNGLES_FURY = registerEffectWithEnglishName("jungles_fury", "丛林之怒", "Jungle's Fury", id -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0x669933));
    public static final DeferredHolder<MobEffect, MobEffect> DURENDALS_BLESSING = registerEffectWithEnglishName("durendals_blessing", "迪朗达尔的祝福", "Durendal's Blessing", id -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0xFFC957));
    public static final DeferredHolder<MobEffect, MobEffect> HARVEST_TIME = registerEffectWithEnglishName("harvest_time", "收割时间", "Harvest Time", id -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0x9C55CF));
    public static final DeferredHolder<MobEffect, MobEffect> SLIMED = registerEffectWithEnglishName("slimed", "黏液", "Slimed", id -> new PublicMobEffect(MobEffectCategory.HARMFUL, 0x5C9BF0));
    public static final DeferredHolder<MobEffect, MobEffect> ELECTRIC_EEL_SHOCK = registerEffectWithEnglishName("electric_eel_shock", "电击", "Electric Shock", id -> new ElectricEelEffect());
    public static final DeferredHolder<MobEffect, MobEffect> ELECTRIFIED = registerEffect("electrified", "带电", ElectrifiedEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> GARDEN_GNOME_LUCK = registerEffect("garden_gnome_luck", "花园侏儒", id -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0x8B8B8B)
            .addAttributeModifier(Attributes.LUCK, id, 0.2, ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> SPARKLE_SLIME = registerEffect("sparkle_slime", "闪耀史莱姆", SparkleSlimeEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> WEBBED = registerEffect("webbed", "被网住", id -> new PublicMobEffect(MobEffectCategory.HARMFUL, 0xDDDDCC)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, id, -1.0, ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(Attributes.JUMP_STRENGTH, id, -1.0, ADD_MULTIPLIED_TOTAL));
    public static final DeferredHolder<MobEffect, MobEffect> DEMONIC_THOUGHTS = registerEffect("demonic_toughts", "邪念", DemonicThoughtsEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> FROST_BURN = registerEffectWithEnglishName("frost_burn", "霜冻", "Frostburn", FrostburnEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> HELLFIRE = registerEffect("hellfire", "狱炎", HellFireEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> DRYADS_BANE = registerEffectWithEnglishName("dryads_bane", "树妖祸害", "Dryad's Bane", DryadsBaneEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> DRYADS_BLESSING = registerEffectWithEnglishName("dryads_blessing", "树妖祝福", "Dryad's Blessing", DryadsBlessingEffect::new);

    public static final DeferredHolder<MobEffect, MobEffect> THE_TONGUE = registerEffect("the_tongue", "狂卷之舌", TheTongueEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> HORRIFIED = registerEffect("horrified", "惊恐", HorrifiedEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> CRIMSON_STORM = registerEffect("crimson_storm", "猩红风暴", CrimsonStormEffect::new);
    /// 眩晕（附魔「眩晕」赋予）：移速、攻击伤害、攻速全部压到 0，表现为既不能移动也不能攻击。
    public static final DeferredHolder<MobEffect, MobEffect> STUN = registerEffectWithEnglishName("stun", "眩晕", "Stun", id -> new PublicMobEffect(MobEffectCategory.HARMFUL, 0xFFD24A)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, id, -1.0, ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(Attributes.JUMP_STRENGTH, id, -1.0, ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(Attributes.ATTACK_DAMAGE, id, -1.0, ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(Attributes.ATTACK_SPEED, id, -1.0, ADD_MULTIPLIED_TOTAL));
    /// 虚空强袭（附魔「虚空强袭」与虚空液体赋予）：5 秒内受到的伤害从 3%/6%/9% 线性爬到 15%/30%/50%，
    /// 具体倍率在 `EnchantmentBehaviors#voidStrikeAmplify` 里按剩余时长结算，这里只负责挂状态与图标。
    public static final DeferredHolder<MobEffect, MobEffect> VOID_STRIKE = registerEffectWithEnglishName("void_strike", "虚空强袭", "Void Strike", () -> new PublicMobEffect(MobEffectCategory.HARMFUL, 0x6A2FA0));
    public static final DeferredHolder<MobEffect, MobEffect> EMP = registerEffectWithEnglishName("emp", "电磁脉冲", "Electromagnetic Pulse", () -> new PublicMobEffect(MobEffectCategory.HARMFUL, 0x70DFFF));

    public static final DeferredHolder<MobEffect, MobEffect> SCALY_SKIN = registerEffectWithEnglishName("scaly_skin", "鳞甲皮肤", "Scaly Skin", () -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0x53862C));
    public static final DeferredHolder<MobEffect, MobEffect> DOWNY_SKIN = registerEffectWithEnglishName("downy_skin", "羽绒皮肤", "Downy Skin", () -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0xDDD6A9));
    public static final DeferredHolder<MobEffect, MobEffect> TEMPLE_ROCK = registerEffectWithEnglishName("temple_rock", "神庙之岩", "Temple Rock", () -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0x84583C));
    public static final DeferredHolder<MobEffect, MobEffect> TEMPLE_PETRIFICATION = registerEffectWithEnglishName("temple_petrification", "石化", "Petrified", id -> new PublicMobEffect(MobEffectCategory.NEUTRAL, 0x84583C).addAttributeModifier(Attributes.MOVEMENT_SPEED, id, -1, ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(ConfluenceMagicLib.AGGRO, id, -400, ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> PHOTOSYNTHETIC_BLESSING = registerEffectWithEnglishName("photosynthetic_blessing", "光合祝福", "Photosynthetic Blessing", () -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0xF4B333));
    public static final DeferredHolder<MobEffect, MobEffect> GLARE_AURA = registerEffect("glare_aura", "怒目光环", id -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0x74A648)
            .addAttributeModifier(LibAttributes.getAttackDamage(), id, 8, ADD_VALUE)
            .addAttributeModifier(Attributes.ARMOR, id, 8, ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> HALLOW_GLARE_AURA = registerEffect("hallow_glare_aura", "神圣怒目光环", id -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0xBD8ADB)
            .addAttributeModifier(LibAttributes.getArmorPenetration(), id, 10, ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> RIPPLE_BREATH = registerEffect("ripple_breath", "波纹之息", RippleBreathEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> SILVERFISH_FORM = registerEffect("silverfish_form", "蠹虫形态", id -> new PublicMobEffect(MobEffectCategory.HARMFUL, 0x919191)
            .addAttributeModifier(Attributes.SCALE, id, -0.8, ADD_MULTIPLIED_TOTAL));
    public static final DeferredHolder<MobEffect, MobEffect> RAID_ENCHANTMENT = registerEffect("raid_enchantment", "劫掠附魔", id -> new PublicMobEffect(MobEffectCategory.BENEFICIAL, 0xAB57D5)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, id, 0.5, ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(Attributes.ATTACK_DAMAGE, id, 0.5, ADD_MULTIPLIED_TOTAL));

    private static double exquisitelyStuffed(int v, double v0, double v1, double v2) {
        if (v == 1) return v1;
        if (v == 2) return v2;
        return v0;
    }

    public static float getHeartReachRange(LivingEntity living) {
        return living.hasEffect(HEART_REACH) ? 12.17F : 1.75F;
    }

    public static void onLuckEffectRemove(LivingEntity living, Holder<MobEffect> mobEffect, int amplifier) {
        if (amplifier > 0 && mobEffect == LUCK_EFFECT) {
            living.addEffect(new MobEffectInstance(mobEffect, 6000, amplifier - 1));
        }
    }

    public static void onLoveEffectAdd(MobEffectInstance mobEffectInstance, LivingEntity living, Entity entity) {
        if (mobEffectInstance.is(LOVE) && living instanceof Animal animal && !animal.isBaby()) {
            animal.setInLove(entity instanceof Player player ? player : null);
        }
    }

    private static <T extends MobEffect> DeferredHolder<MobEffect, T> registerEffect(String registryId, String chineseName, Supplier<T> factory) {
        DeferredHolder<MobEffect, T> entry = EFFECTS.register(registryId, factory);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), chineseName));
        return entry;
    }

    private static <T extends MobEffect> DeferredHolder<MobEffect, T> registerEffect(String registryId, String chineseName, Function<ResourceLocation, T> factory) {
        DeferredHolder<MobEffect, T> entry = EFFECTS.register(registryId, factory);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), chineseName));
        return entry;
    }

    private static <T extends MobEffect> DeferredHolder<MobEffect, T> registerEffectWithEnglishName(String registryId, String chineseName, String englishName, Supplier<T> factory) {
        DeferredHolder<MobEffect, T> entry = EFFECTS.register(registryId, factory);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), englishName, chineseName));
        return entry;
    }

    private static <T extends MobEffect> DeferredHolder<MobEffect, T> registerEffectWithEnglishName(String registryId, String chineseName, String englishName, Function<ResourceLocation, T> factory) {
        DeferredHolder<MobEffect, T> entry = EFFECTS.register(registryId, factory);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), englishName, chineseName));
        return entry;
    }
}
