package org.confluence.mod.common.data.gen.language;

import org.confluence.mod.common.data.TranslationConsumer;
import org.confluence.mod.common.init.ModEffects;
import org.confluence.mod.common.init.item.*;

/// 提供属性、状态效果、界面和物品运行时提示的中英文文本。
public final class TooltipLanguageSubProvider {
    private TooltipLanguageSubProvider() {}

    public static void addTranslations(TranslationConsumer language) {
        // ===== 法器 =====
        language.add("attribute.name.repeater.arrow_capacity", "Arrow Capacity", "箭矢容量");
        language.add("attribute.name.repeater.attack_speed", "Arrow Speed", "矢速度");
        language.add("attribute.name.repeater.concurrency_count", "Concurrency Count", "并发射击个数");
        language.add("attribute.name.repeater.firing_interval", "Firing Interval", "射击间隔");
        language.add("attribute.name.repeater.knockback", "Knockback", "击退");
        language.add("attribute.name.repeater.reload_speed", "Reload Speed", "装填速度");
        language.add("attribute.name.repeater.torrent_count", "Torrent Count", "连发射击个数");
        language.add("enchantment.confluence.arcane_protection", "Arcane Protection", "奥术防护");
        enchantmentLevels(language, "arcane_protection",
                "Each enchanted armor piece increases the mana-based damage offset by {0}% (stacks across pieces, total cap 80%); when hit, consumes that percentage of maximum mana and cancels an equal percentage of damage, and does nothing if there is not enough mana.",
                "每件附魔盔甲使受击时的魔力抵消比例提高{0}%（多件叠加，总上限80%）；受击时消耗最大魔力值的相应比例并抵消等比例伤害，魔力不足时不生效。",
                "5", "10", "15", "20");
        language.add("enchantment.confluence.arcane_protection.desc", "Each enchanted armor piece increases the mana-based damage offset by 5%/10%/15%/20% (stacks across pieces, total cap 80%).", "每件附魔盔甲使受击时的魔力抵消比例提高5%/10%/15%/20%（多件叠加，总上限80%）。");
        language.add("enchantment.confluence.artifact_cooldown", "Artifact Cooldown", "冷却");
        enchantmentLevels(language, "artifact_cooldown",
                "Each enchanted armor piece reduces artifact cooldowns by {0}% (stacks across pieces).",
                "每件附魔盔甲降低法器冷却时间{0}%（多件叠加）。",
                "9", "18", "27");
        language.add("enchantment.confluence.artifact_cooldown.desc", "Each enchanted armor piece reduces artifact cooldowns by 9%/18%/27% (stacks across pieces).", "每件附魔盔甲降低法器冷却时间9%/18%/27%（多件叠加）。");
        language.add("enchantment.confluence.beast_inspire", "Beast Inspire", "万兽鼓舞");
        enchantmentLevels(language, "beast_inspire",
                "Using a healing potion grants your summons +2 damage for 10 seconds.",
                "使用治疗药水后10秒内，你的召唤物伤害+2。",
                1);
        language.add("enchantment.confluence.beast_inspire.desc", "Using a healing potion grants your summons +2 damage for 10 seconds.", "使用治疗药水后10秒内，你的召唤物伤害+2。");
        language.add("enchantment.confluence.beast_lord", "Beast Lord", "万兽之王");
        enchantmentLevels(language, "beast_lord",
                "Increases summon damage by {0}%.",
                "召唤伤害提高{0}%。",
                "4", "6", "8");
        language.add("enchantment.confluence.beast_lord.desc", "Increases summon damage by 4%/6%/8%.", "召唤伤害提高4%/6%/8%。");
        language.add("enchantment.confluence.burst_bowstring", "Burst Bowstring", "爆裂弓弦");
        enchantmentLevels(language, "burst_bowstring",
                "Every 14 blocks moved or jumped, fires an arrow dealing 40% of your attack damage at up to {0} nearby enemies within 12 blocks.",
                "移动或跳跃每累计14格，自动向12格内最近的{0}各射出一支造成40%攻击伤害的箭。",
                new String[]{"1 enemy", "2 enemies", "2 enemies"},
                new String[]{"1名敌人", "2名敌人", "2名敌人"});
        language.add("enchantment.confluence.burst_bowstring.desc", "Every 14 blocks moved or jumped, fires arrows dealing 40% attack damage at up to 1/2/2 nearby enemies within 12 blocks.", "移动或跳跃每累计14格，自动向12格内最近的1/2/2名敌人各射出一支造成40%攻击伤害的箭。");
        language.add("enchantment.confluence.celestial_absorption", "Celestial Absorption", "天穹纳元");
        enchantmentLevels(language, "celestial_absorption",
                "Magic damage dealt with a magic weapon has a {0}% chance to drop a Mana Star at the target.",
                "使用魔法类武器造成魔法伤害时，有{0}%概率在目标处掉落1个魔力星。",
                "10", "20");
        language.add("enchantment.confluence.celestial_absorption.desc", "Magic damage dealt with a magic weapon has a 10%/20% chance to drop a Mana Star at the target.", "使用魔法类武器造成魔法伤害时，有10%/20%概率在目标处掉落1个魔力星。");
        language.add("enchantment.confluence.critical_strike", "Critical Strike", "致命一击");
        enchantmentLevels(language, "critical_strike",
                "Increases your critical damage multiplier to {0}×.",
                "暴击伤害倍率提高至{0}倍。",
                "2", "2.2", "2.4");
        language.add("enchantment.confluence.critical_strike.desc", "Increases your critical damage multiplier to 2/2.2/2.4×.", "暴击伤害倍率提高至2/2.2/2.4倍。");
        language.add("enchantment.confluence.death_bargain", "Death Bargain", "死亡交易");
        enchantmentLevels(language, "death_bargain",
                "You do not drop any items on this death; the enchantment is removed from your leggings after triggering.",
                "本次死亡不掉落任何物品；触发后从护腿上移除该附魔。",
                1);
        language.add("enchantment.confluence.death_bargain.desc", "You do not drop any items on this death; the enchantment is removed from your leggings after triggering.", "本次死亡不掉落任何物品；触发后从护腿上移除该附魔。");
        language.add("enchantment.confluence.deflect", "Deflect", "偏转");
        enchantmentLevels(language, "deflect",
                "{0}% chance to completely dodge projectile damage.",
                "有{0}%概率完全闪避投射物伤害。",
                "4", "6", "8");
        language.add("enchantment.confluence.deflect.desc", "4%/6%/8% chance to completely dodge projectile damage.", "有4%/6%/8%概率完全闪避投射物伤害。");
        language.add("enchantment.confluence.efficient_magic", "Efficient Magic", "高效魔能");
        enchantmentLevels(language, "efficient_magic",
                "Mana costs scale with your current mana: unchanged at full mana and reduced to 50% at empty mana.",
                "魔力消耗随当前魔力比例变化：满魔力时不变，魔力耗尽时降低至50%。",
                1);
        language.add("enchantment.confluence.efficient_magic.desc", "Mana costs scale with your current mana: unchanged at full mana and reduced to 50% at empty mana.", "魔力消耗随当前魔力比例变化：满魔力时不变，魔力耗尽时降低至50%。");
        language.add("enchantment.confluence.flail_turbine", "Turbine", "涡轮");
        enchantmentLevels(language, "flail_turbine",
                "While a flail is spinning, gains 1 stack every 1.5 seconds (max 4 stacks); each stack improves damage, spin/launch speed and hit intervals by 2.5% × level (up to +{0}% at this level). Stacks reset when spinning stops.",
                "连枷旋转时每1.5秒叠加1层（至多4层）；每层使伤害、旋转与投出速度提高，命中间隔缩短，幅度为2.5%×附魔等级（本级最多+{0}%），停止旋转后清零。",
                "10", "20");
        language.add("enchantment.confluence.flail_turbine.desc", "While a flail is spinning, gains 1 stack every 1.5 seconds (max 4 stacks); each stack improves damage, spin/launch speed and hit intervals by 2.5% × level (up to +10% at level I and +20% at level II). Stacks reset when spinning stops.", "连枷旋转时每1.5秒叠加1层（至多4层）；每层使伤害、旋转与投出速度提高，命中间隔缩短，幅度为2.5%×附魔等级（1级最多+10%，2级最多+20%），停止旋转后清零。");
        language.add("enchantment.confluence.flail_wind_burst", "Wind Burst", "风暴锤");
        enchantmentLevels(language, "flail_wind_burst",
                "Hitting an entity with a flail releases a wind burst within 3 blocks of the hit point that knocks nearby entities outward; power scales with level (force multiplier {0}, horizontal base 1.2, vertical base 0.6), no damage, entity hits only.",
                "连枷命中实体时在命中点3格范围内释放风暴，将附近生物向外击飞；强度随等级提高（力量倍率{0}，水平基础1.2、垂直基础0.6），不造成伤害，仅实体命中触发。",
                "1.6", "2.2", "2.8");
        language.add("enchantment.confluence.flail_wind_burst.desc", "Hitting an entity with a flail releases a wind burst within 3 blocks of the hit point that knocks nearby entities outward; force multiplier 1.6/2.2/2.8 (horizontal base 1.2, vertical base 0.6), no damage, entity hits only.", "连枷命中实体时在命中点3格范围内释放风暴，将附近生物向外击飞；力量倍率1.6/2.2/2.8（水平基础1.2、垂直基础0.6），不造成伤害，仅实体命中触发。");
        language.add("enchantment.confluence.flanking_strike", "Flanking Strike", "回击");
        enchantmentLevels(language, "flanking_strike",
                "On a successful hit, 50% chance to perform an extra sweep dealing 50% of that hit's damage.",
                "命中时有50%概率追加一次横扫，造成本次命中伤害的50%。",
                3);
        language.add("enchantment.confluence.flanking_strike.desc", "On a successful hit, 50% chance to perform an extra sweep dealing 50% of that hit's damage.", "命中时有50%概率追加一次横扫，造成本次命中伤害的50%。");
        language.add("enchantment.confluence.food_reserve", "Food Reserve", "食物储备");
        enchantmentLevels(language, "food_reserve",
                "Using a healing potion gives a random food (Bread, Cooked Beef, Cooked Porkchop, Apple or Cooked Cod); 60-second cooldown.",
                "使用治疗药水时获得一份随机食物（面包、熟牛肉、熟猪排、苹果或熟鳕鱼），冷却60秒。",
                1);
        language.add("enchantment.confluence.food_reserve.desc", "Using a healing potion gives a random food (Bread, Cooked Beef, Cooked Porkchop, Apple or Cooked Cod); 60-second cooldown.", "使用治疗药水时获得一份随机食物（面包、熟牛肉、熟猪排、苹果或熟鳕鱼），冷却60秒。");
        language.add("enchantment.confluence.mana_mending", "Mana Mending", "魔力修补");
        enchantmentLevels(language, "mana_mending",
                "When mana used in a single action exceeds {0}, repairs the damaged item's durability by the excess rounded down (no repair if the floored excess is 1 or less).",
                "单次消耗魔力超过{0}点时修复受损物品耐久，修复量为超出部分向下取整；向下取整后不超过1点时不修复。",
                "8", "6", "4");
        language.add("enchantment.confluence.mana_mending.desc", "When mana used in a single action exceeds 8/6/4, repairs the damaged item's durability by the excess rounded down (no repair if the floored excess is 1 or less).", "单次消耗魔力超过8/6/4点时修复受损物品耐久，修复量为超出部分向下取整；向下取整后不超过1点时不修复。");
        language.add("enchantment.confluence.mana_regeneration", "Mana Regeneration", "魔力再生");
        enchantmentLevels(language, "mana_regeneration",
                "Increases natural mana regeneration by {0}% per enchanted item (stacks).",
                "每件附魔装备使自然魔力恢复量提高{0}%（多件叠加）。",
                "10", "20", "30");
        language.add("enchantment.confluence.mana_regeneration.desc", "Increases natural mana regeneration by 10%/20%/30% per enchanted item (stacks).", "每件附魔装备使自然魔力恢复量提高10%/20%/30%（多件叠加）。");
        language.add("enchantment.confluence.multi_boomerang", "Multi Shoot Boomerang", "影分身");
        enchantmentLevels(language, "multi_boomerang",
                "Increases the number of boomerangs that can be in flight at once by {0}.",
                "使同一回旋镖可同时在途的数量增加{0}个。",
                "1", "2", "3");
        language.add("enchantment.confluence.multi_boomerang.desc", "Increases the number of boomerangs that can be in flight at once by 1/2/3.", "使同一回旋镖可同时在途的数量增加1/2/3个。");
        language.add("enchantment.confluence.multi_charge", "Multi Charge", "多级蓄力");
        enchantmentLevels(language, "multi_charge",
                "Each extra second of charging adds 1 round, and each round increases damage by 100%; can add up to {0} extra round(s) after full charge and auto-releases at the cap.",
                "满蓄力后每多蓄1秒增加1轮蓄力，每轮使伤害提高100%；最多额外{0}轮，蓄满后自动松弦。",
                "1", "2", "3");
        language.add("enchantment.confluence.multi_charge.desc", "Each extra second of charging adds 1 round, and each round increases damage by 100%; up to 1/2/3 extra rounds (2/3/4× total damage), auto-releases at the cap.", "满蓄力后每多蓄1秒增加1轮蓄力，每轮使伤害提高100%；最多额外1/2/3轮（总计2/3/4倍伤害），蓄满后自动松弦。");
        language.add("enchantment.confluence.mystic_surge", "Mystic Surge", "秘能激涌");
        enchantmentLevels(language, "mystic_surge",
                "Increases magic damage based on remaining mana: up to +{0}% at full mana and +0% at empty mana (linear).",
                "魔法伤害随剩余魔力比例提高：满魔力时提高{0}%，魔力耗尽时不提高（线性变化）。",
                "50", "100");
        language.add("enchantment.confluence.mystic_surge.desc", "Increases magic damage based on remaining mana: up to +50%/+100% at full mana and +0% at empty mana (linear).", "魔法伤害随剩余魔力比例提高：满魔力时提高50%/100%，魔力耗尽时不提高（线性变化）。");
        language.add("enchantment.confluence.potion_shield", "Potion Shield", "药水护盾");
        enchantmentLevels(language, "potion_shield",
                "Using a healing potion grants +4 armor for {0} seconds.",
                "使用治疗药水后{0}秒内获得4点防御。",
                "3", "5", "7");
        language.add("enchantment.confluence.potion_shield.desc", "Using a healing potion grants +4 armor for 3/5/7 seconds.", "使用治疗药水后3/5/7秒内获得4点防御。");
        language.add("enchantment.confluence.rapid_charge", "Rapid Charge", "快速蓄力");
        enchantmentLevels(language, "rapid_charge",
                "Reduces bow charge time by {0}%.",
                "减少弓的蓄力时间{0}%。",
                "30", "50", "80");
        language.add("enchantment.confluence.rapid_charge.desc", "Reduces bow charge time by 30%/50%/80%.", "减少弓的蓄力时间30%/50%/80%。");
        language.add("enchantment.confluence.reckless", "Reckless", "莽撞");
        enchantmentLevels(language, "reckless",
                "Provides no armor protection; every 10 points of armor removed increases melee damage by 1%.",
                "不再提供任何护甲防御；每10点被抵消的护甲值使近战伤害提高1%。",
                1);
        language.add("enchantment.confluence.reckless.desc", "Provides no armor protection; every 10 points of armor removed increases melee damage by 1%.", "不再提供任何护甲防御；每10点被抵消的护甲值使近战伤害提高1%。");
        language.add("enchantment.confluence.selfless_sacrifice", "Selfless Sacrifice", "舍己为人");
        enchantmentLevels(language, "selfless_sacrifice",
                "Taking a hit heals other players within {0}.",
                "自身受到攻击时，治疗{0}。",
                new String[]{"8 blocks for 1 health", "16 blocks for 3 health", "24 blocks for 5 health"},
                new String[]{"8格内的其他玩家1点生命值", "16格内的其他玩家3点生命值", "24格内的其他玩家5点生命值"});
        language.add("enchantment.confluence.selfless_sacrifice.desc", "When hit, heals other players: 1 health within 8 blocks, 3 within 16 blocks and 5 within 24 blocks.", "受到攻击时治疗周围队友：8格内1点、16格内3点、24格内5点生命值。");
        language.add("enchantment.confluence.soothed_mana", "Soothed Mana", "魔症缓释");
        enchantmentLevels(language, "soothed_mana",
                "Reduces Mana Sickness duration by {0}%.",
                "受到的魔力病持续时间缩短{0}%。",
                "10", "20");
        language.add("enchantment.confluence.soothed_mana.desc", "Reduces Mana Sickness duration by 10%/20%.", "受到的魔力病持续时间缩短10%/20%。");
        language.add("enchantment.confluence.soul_bind", "Soul Bind", "束魂");
        enchantmentLevels(language, "soul_bind",
                "When collecting a soul, {0}% chance to gain 1 extra soul.",
                "收集灵魂时有{0}%概率额外获得1点灵魂。",
                "5", "10", "15");
        language.add("enchantment.confluence.soul_bind.desc", "When collecting a soul, 5%/10%/15% chance to gain 1 extra soul.", "收集灵魂时有5%/10%/15%概率额外获得1点灵魂。");
        language.add("enchantment.confluence.soul_conduit", "Soul Conduit", "灵魂疏导");
        enchantmentLevels(language, "soul_conduit",
                "Collecting a soul restores {0} health.",
                "每次收集灵魂时回复{0}点生命值。",
                "1", "2", "3");
        language.add("enchantment.confluence.soul_conduit.desc", "Collecting a soul restores 1/2/3 health.", "每次收集灵魂时回复1/2/3点生命值。");
        language.add("enchantment.confluence.soul_haste", "Soul Haste", "灵魂促行");
        enchantmentLevels(language, "soul_haste",
                "Grants +15% movement speed for {0} seconds after collecting a soul.",
                "收集灵魂后{0}秒内移动速度提高15%。",
                "3", "5", "7");
        language.add("enchantment.confluence.soul_haste.desc", "Grants +15% movement speed for 3/5/7 seconds after collecting a soul.", "收集灵魂后3/5/7秒内移动速度提高15%。");
        language.add("enchantment.confluence.soul_resonance", "Soul Resonance", "灵魂共振");
        enchantmentLevels(language, "soul_resonance",
                "After collecting a soul, critical damage becomes {0}.",
                "获取灵魂后，暴击伤害提高至{0}。",
                new String[]{"2.2× for 3 seconds", "2.4× for 6 seconds", "2.6× for 9 seconds"},
                new String[]{"2.2倍，持续3秒", "2.4倍，持续6秒", "2.6倍，持续9秒"});
        language.add("enchantment.confluence.soul_resonance.desc", "After collecting a soul, critical damage becomes 2.2/2.4/2.6× for 3/6/9 seconds.", "获取灵魂后3/6/9秒内，暴击伤害提高至2.2/2.4/2.6倍。");
        language.add("enchantment.confluence.soul_siphon", "Soul Siphon", "灵魂虹吸");
        enchantmentLevels(language, "soul_siphon",
                "For 5 seconds after hitting an enemy, {0}% chance to gain 1 extra soul when collecting a soul.",
                "命中敌人后5秒内，收集灵魂时有{0}%概率额外获得1点灵魂。",
                "3", "5", "8");
        language.add("enchantment.confluence.soul_siphon.desc", "For 5 seconds after hitting an enemy, 3%/5%/8% chance to gain 1 extra soul when collecting a soul.", "命中敌人后5秒内，收集灵魂时有3%/5%/8%概率额外获得1点灵魂。");
        language.add("enchantment.confluence.speed_synergy", "Speed Synergy", "速度协同");
        enchantmentLevels(language, "speed_synergy",
                "Grants +20% movement speed for {0} seconds after using an artifact.",
                "使用法器后{0}秒内移动速度提高20%。",
                "1", "2", "3");
        language.add("enchantment.confluence.speed_synergy.desc", "Grants +20% movement speed for 1/2/3 seconds after using an artifact.", "使用法器后1/2/3秒内移动速度提高20%。");
        language.add("enchantment.confluence.spell_desperation", "Spell Desperation", "逆魔狂暴");
        enchantmentLevels(language, "spell_desperation",
                "Increases magic damage based on missing mana: up to +{0}% at empty mana and +0% at full mana (linear).",
                "魔法伤害随已消耗魔力比例提高：魔力耗尽时提高{0}%，满魔力时不提高（线性变化）。",
                "50", "100");
        language.add("enchantment.confluence.spell_desperation.desc", "Increases magic damage based on missing mana: up to +50%/+100% at empty mana and +0% at full mana (linear).", "魔法伤害随已消耗魔力比例提高：魔力耗尽时提高50%/100%，满魔力时不提高（线性变化）。");
        language.add("enchantment.confluence.stun", "Stun", "眩晕");
        enchantmentLevels(language, "stun",
                "{0}% chance on hit to stun the enemy for 2 seconds; the enemy cannot be stunned again for 10 seconds (hostile mobs only, bosses immune).",
                "攻击命中时有{0}%概率使敌人眩晕2秒，之后10秒内无法再次被眩晕（仅对敌对生物有效，Boss免疫）。",
                "5", "10", "15");
        language.add("enchantment.confluence.stun.desc", "5%/10%/15% chance on hit to stun the enemy for 2 seconds; the enemy cannot be stunned again for 10 seconds (hostile mobs only, bosses immune).", "攻击命中时有5%/10%/15%概率使敌人眩晕2秒，之后10秒内无法再次被眩晕（仅对敌对生物有效，Boss免疫）。");
        language.add("enchantment.confluence.summoner_pact", "Summoner's Pact", "召唤师契约");
        enchantmentLevels(language, "summoner_pact",
                "Increases minion capacity by {0}.",
                "仆从容量增加{0}。",
                "1", "1.5", "2");
        language.add("enchantment.confluence.summoner_pact.desc", "Increases minion capacity by 1/1.5/2.", "仆从容量增加1/1.5/2。");
        language.add("enchantment.confluence.super_charge", "Super Charge", "超级蓄力");
        enchantmentLevels(language, "super_charge",
                "Fully charged shots deal {0}% more damage.",
                "满蓄力射击的伤害提高{0}%。",
                "20", "40", "60");
        language.add("enchantment.confluence.super_charge.desc", "Fully charged shots deal 20%/40%/60% more damage.", "满蓄力射击的伤害提高20%/40%/60%。");
        language.add("enchantment.confluence.surprise_gift", "Surprise Gift", "惊喜礼物");
        enchantmentLevels(language, "surprise_gift",
                "Using a healing potion grants one random reward: a Heart, a Mana Star, 10-24 experience points, or 1 soul (1 mana when not in soul mode).",
                "使用治疗药水时随机获得以下之一：红心、魔力星、10~24点经验、1点灵魂（非灵魂模式时为1点魔力）。",
                1);
        language.add("enchantment.confluence.surprise_gift.desc", "Using a healing potion grants one random reward: a Heart, a Mana Star, 10-24 experience points, or 1 soul (1 mana when not in soul mode).", "使用治疗药水时随机获得以下之一：红心、魔力星、10~24点经验、1点灵魂（非灵魂模式时为1点魔力）。");
        language.add("enchantment.confluence.vigorous", "Vigorous", "精力充沛");
        enchantmentLevels(language, "vigorous",
                "Gain 1 stack for every 14 blocks moved (max 15 stacks); the next attack consumes all stacks and gains +10% damage per stack (up to +150%).",
                "移动每累计14格获得1层（至多15层）；下一次攻击消耗全部层数，每层使该次伤害提高10%（最高+150%）。",
                3);
        language.add("enchantment.confluence.vigorous.desc", "Gain 1 stack for every 14 blocks moved (max 15 stacks); the next attack consumes all stacks and gains +10% damage per stack (up to +150%).", "移动每累计14格获得1层（至多15层）；下一次攻击消耗全部层数，每层使该次伤害提高10%（最高+150%）。");
        language.add("enchantment.confluence.void_strike", "Void Strike", "虚空强袭");
        enchantmentLevels(language, "void_strike",
                "Applies Void Strike for 5 seconds: damage taken increases linearly from {0}.",
                "给予目标5秒虚空强袭：期间受到的伤害从{0}。",
                new String[]{"3% to 15%", "6% to 30%", "9% to 50%"},
                new String[]{"3%线性提升至15%", "6%线性提升至30%", "9%线性提升至50%"});
        language.add("enchantment.confluence.void_strike.desc", "Applies Void Strike for 5 seconds: damage taken increases linearly from 3%/6%/9% to 15%/30%/50%.", "给予目标5秒虚空强袭：期间受到的伤害从3%/6%/9%线性提升至15%/30%/50%。");
        language.add("enchantment.confluence.whip_sweep", "Whip Sweep", "横扫之鞭");
        enchantmentLevels(language, "whip_sweep",
                "Each whip swing has a 20% chance to become a sweeping arc: hit radius +0.5 blocks and damage +20% × level.",
                "每次挥鞭有20%概率改为横扫轨迹：命中半径增加0.5格，伤害提高20%×等级。",
                1);
        language.add("enchantment.confluence.whip_sweep.desc", "Each whip swing has a 20% chance to become a sweeping arc: hit radius +0.5 blocks and damage +20% × level.", "每次挥鞭有20%概率改为横扫轨迹：命中半径增加0.5格，伤害提高20%×等级。");
        language.add("lore.confluence.meteor_diary", "It's a very thin book, but it seems to have a faint glow.", "很薄的书，但似乎有些荧荧微光。");
        language.add("lore.confluence.mysterious_note.handwriting_0", "✒Rushed handwriting", "✒潦草的笔迹");
        language.add("lore.confluence.mysterious_note.handwriting_1", "✒Neat handwriting", "✒工整的笔迹");
        language.add("lore.confluence.mysterious_note.handwriting_2", "✒Graceful handwriting", "✒清晰的笔迹");
        language.add("lore.confluence.mysterious_note.handwriting_3", "✒Mysterious handwriting", "✒捉摸不透的笔迹");
        language.add("lore.confluence.mysterious_note_0", "Oops, you've found it. Don't tell others that the puppy is hiding here UQYQU", "呜被你发现了，不要告诉别人小狗藏在这里UQYQU");
        language.add("lore.confluence.mysterious_note_1", "Hey, since you've found it, I'll tell you. In fact, one of the animals sleeping with you is probably an informant for the prison pillow.", "嘿，既然被你找到了，就告诉你吧。其实，和你在一块睡觉的某只动物，很可能是牢枕的眼线哦");
        language.add("lore.confluence.mysterious_note_2", "The original brave didn't ask for anything in return. They only hoped that all souls yearning for adventure could freely pick up these precious gifts and shine their own light in the adventure. Please guard this kindness from the brave and don't let the shadow of interests obscure the light of freedom and hope in the afterlife.", "最初的勇者不求回报，只愿所有向往冒险的灵魂，都能自由地拾取这些珍贵馈赠，在冒险中绽放属于自己的光芒。请守护这份来自勇者的善意，莫让利益的阴霾，遮蔽了来世自由与希望的光芒。");
        language.add("lore.confluence.mysterious_note_3", "I hope that the adventurer who sees this note can have a smooth study, a successful job, and everything goes well in life. No matter what the haze is, it will pass quickly because we all have to move forward towards tomorrow.", "希望看到这张字条的冒险者可以学习顺心，工作顺利，生活事事如意，不管什么阴霾都会很快过去的因为我们都要向着明天前进。");
        language.add("lore.confluence.mysterious_note_4", "When will Confluence Fun Stuff start production? I've been waiting until I'm stupid.", "汇流乐事什么时候才开始制作啊，我都已经等的变成傻子了");
        language.add("lore.confluence.mysterious_note_5", "Late-night snacks should be breakfast. Opponents may live healthier, but much duller, lives.", "夜宵就应该当早餐吃，反对的人会度过相对健康但非常无趣的一生");
        language.add("lore.confluence.mysterious_note_structure_0_0", "I have secretly investigated this dungeon... Instead of being considered a dungeon, it is rather seen as a long lost city. Besides the creaking skeletons, there are several buildings like apartments and a wide variety of public structures. These skeletons are said to be the locals here but nobody knows how they could've fallen into this situation...", "我暗中调查了整个地牢…与其说是地牢，它却更像一座深埋在地下的城市。除了咯咯作响的骷髅们，这里有不少看起来像是居民楼以及各类公共设施的建筑；有迹象表明，那些骷髅曾是这里的原住民，真不知道它们究竟经历了什么才堕落到如此地步…");
        language.add("lore.confluence.mysterious_note_structure_0_1", "However, indeed, the wonder is those rare rooms which look like armories with a huge sword on top. Each \"armory\" contains plenty equipment, with a locked chest... which I am unable to open but it lets me know that it contains valuables.", "而真正异乎寻常的是那些少见的，装潢看上去像是军械库一样的建筑，它们的顶部插着巨剑，每一座“军械库”都包含着大量的武器装备，还有一个上了锁的箱子……我暂时还没法打开它，但我知道里面的东西绝对不简单…");
        language.add("lore.confluence.mysterious_note_structure_1_0", "Those terrifying monsters are truly mad! I wish to leave this place... However, I found some keys in these strange structures resembling churches and those disgusting slimy monsters... There must be treasure here, but I haven't found it yet...", "那些可怕的怪物实在是太疯狂了！我想离开这里…但我在类似教堂的奇怪建筑和那些恶心的粘液生物里发现了一些钥匙…这里一定有宝藏，只是我暂时还没有找到…");
        language.add("lore.confluence.mysterious_note_structure_2_0", "Mysterious clues of an evil ritual were etched into the enigmatic murals I found within the ancient ruins… I sketched them down. I had no idea what these so-called \"Crying Obsidian\" were before, but now I’ve finally found them on these towering, ancient doorframes… There must be countless secrets in this world that I still don’t know about. Additionally, near the patterns of the murals, I discovered several inscriptions. \"Confusion, confusion, look towards the direction of the falling entity. The guide that directs you to the extraterrestrial object can still offer you new guidance. Sacrifice, using the weeping stone deity. Behold, its deep, lifeless eye sockets, pointing towards its homeland, long since departed.\"", "我在神秘的遗迹中的不明壁画上看到了一些邪恶仪式的线索…我把他们描绘了下来…我原本不知道这所谓的“哭泣的黑曜石”是什么，如今终于在这些耸立的古老门框上找到了它们…这个世界上一定还有无数的秘密是我所不知道的。另外我还在壁画的图案附近发现了几段话。“迷惘，迷惘，看那天降之物的方向。指引你寻找天外来物的向导，仍能给你新的引导。祭祀，用那潸潸流泪的石神。看啊，深邃的失活的眼窝，指向它早已远离的故乡。”");
        language.add("lore.confluence.mysterious_slate_0", "“A fun fact: In fact, summoners need to communicate with their summoned creatures spiritually. The armor protection can't be too thick, otherwise it will affect the communication.”", "“冷知识：其实召唤师要和召唤物进行心灵沟通，盔甲防护不能太厚否则会影响沟通。”");
        language.add("lore.confluence.mysterious_slate_1", "“It all started when the Moon Lord sold the... (The content is covered by blood, and the whole picture can't be seen clearly)”", "“这一切要从月球领主卖的氵……（内容被血迹覆盖了，看不清全貌）”");
        language.add("lore.confluence.research_on_cloud_blocks_1", "It's obviously a very thick book, but it feels so light in the hand. Judging from the title, it seems there is another volume?", "明明很厚一本书，拿在手上却轻飘飘的。看标题的样子好像还有另一本？");
        language.add("lore.confluence.research_on_cloud_blocks_2", "The pages feel very soft, just like silk. Judging from the title, it seems there is another volume?", "书页摸起来非常柔软，就好像丝绸一样。看标题的样子好像还有另一本？");
        language.add("lore.confluence.research_on_wheat_mutation", "There are some powders mixed in the pages, but it doesn't seem to be the powder from the aging of the pages...", "书页中混杂着一些粉末，但是好像并不是书页老化出来的粉末......");
        language.add("lore.confluence.village_exploration", "It's hard to tell the exact age, but it seems to be very well - packaged...", "看不出详细的年代，但是感觉包装很精良的样子......");
        language.add("message.confluence.boss_conjuring.activated", "The device has started. It will finish summoning in %s seconds", "装置已启动，%s 秒后将完成召唤");
        language.add("message.confluence.boss_conjuring.counting", "%s seconds until the summon", "距离召唤还有 %s 秒");
        language.add("message.confluence.boss_conjuring.night_only", "This device can only be started at night", "该装置只能在夜间启动");
        language.add("message.confluence.boss_conjuring.summoned", "Something has answered the call…", "有什么东西回应了呼唤……");
        language.add("message.confluence.boss_creative_aggro_toggle.cleared", "Disabled Creative mode aggro for %s", "已关闭 %s 对你的创造模式仇恨");
        language.add("message.confluence.boss_creative_aggro_toggle.locked", "Enabled Creative mode aggro for %s", "已开启 %s 对你的创造模式仇恨");
        language.add("message.confluence.environmental_machine.disabled", "Machine disabled", "机器已关闭");
        language.add("message.confluence.environmental_machine.empty", "Empty", "无");
        language.add("message.confluence.environmental_machine.enabled", "Machine enabled", "机器已开启");
        language.add("message.confluence.environmental_machine.incompatible", "Each slot accepts one compatible solution type", "每个槽位只能存放一种适用溶液");
        language.add("message.confluence.environmental_machine.mixed", "Mixed solutions prevent starting", "混装溶液无法启动");
        language.add("message.confluence.environmental_machine.requires_terraformer", "Upgrade to a Terraformer to use this solution", "请升级为世界改造器后再使用此溶液");
        language.add("message.confluence.environmental_machine.stock", "%s: %s stored", "%s：已存放 %s 个");
        language.add("screen.confluence.environmental_machine.area", "Area: %s x %s chunks", "范围：%s×%s 区块");
        language.add("screen.confluence.environmental_machine.blocked", "Mixed solutions prevent starting", "混装溶液，无法启动");
        language.add("screen.confluence.environmental_machine.danger", "Starting will explode!", "启动将爆炸并污染地形！");
        language.add("screen.confluence.environmental_machine.empty", "Load solution", "等待装液");
        language.add("screen.confluence.environmental_machine.fuel", "Solution left", "溶液余量");
        language.add("screen.confluence.environmental_machine.locked", "Unsafe to start", "禁止启动");
        language.add("screen.confluence.environmental_machine.mixed", "Mixed solutions!", "警告：混合溶液");
        language.add("screen.confluence.environmental_machine.rate", "%s / day", "%s 个／日");
        language.add("screen.confluence.environmental_machine.resolve", "Remove conflicting solutions", "取出异种溶液以解除危险");
        language.add("screen.confluence.environmental_machine.running", "Running", "运行中");
        language.add("screen.confluence.environmental_machine.solution", "Solution: %s", "溶液：%s");
        language.add("screen.confluence.environmental_machine.stock", "Stored: %s / %s", "库存：%s／%s");
        language.add("screen.confluence.environmental_machine.stopped", "Stopped", "已停止");
        language.add("screen.confluence.environmental_machine.target", "Target: %s", "转换目标：%s");
        language.add("screen.confluence.environmental_machine.target.blue", "The Hallow", "神圣之地");
        language.add("screen.confluence.environmental_machine.target.brown", "Forest", "森林");
        language.add("screen.confluence.environmental_machine.target.dark_blue", "Glowing Mushroom", "发光蘑菇群系");
        language.add("screen.confluence.environmental_machine.target.green", "Purity", "纯净环境");
        language.add("screen.confluence.environmental_machine.target.mixed", "Undetermined", "无法确定");
        language.add("screen.confluence.environmental_machine.target.none", "Not set", "未设置");
        language.add("screen.confluence.environmental_machine.target.purple", "The Corruption", "腐化之地");
        language.add("screen.confluence.environmental_machine.target.red", "The Crimson", "猩红之地");
        language.add("screen.confluence.environmental_machine.target.white", "Snow", "雪原");
        language.add("screen.confluence.environmental_machine.target.yellow", "Desert", "沙漠");
        language.add("tooltip.confluence.ability.chlorophyte_homing", "Special Effect: Homes in on nearby targets and leaves a bright green trail", "特殊效果：会追踪附近的目标，并留下明亮的绿色轨迹");
        language.add("tooltip.confluence.ability.crystal_split", "Special Effect: Splits backward into 2 shards at 50% damage; shards pass through blocks", "特殊效果：命中后向后分裂为 2 枚碎片，伤害为原弹 50%，可穿过方块");
        language.add("tooltip.confluence.ability.cursed_debuff", "Special Effect: Applies Wither", "特殊效果：施加凋零");
        language.add("tooltip.confluence.ability.explosive", "Special Effect: Explodes on impact", "特殊效果：命中后爆炸");
        language.add("tooltip.confluence.ability.high_velocity_damage_decay", "Special Effect: Damage drops by 15% after each hit", "特殊效果：每次命中后伤害降低 15%");
        language.add("tooltip.confluence.ability.ichor_debuff", "Special Effect: Applies Ichor and reduces armor", "特殊效果：施加灵液，降低目标护甲");
        language.add("tooltip.confluence.ability.luminite_damage_decay", "Special Effect: Damage drops by 4% after each hit, down to 0", "特殊效果：每次命中后伤害降低 4%，最低降至 0");
        language.add("tooltip.confluence.ability.meteor_ricochet", "Special Effect: Bounces once or pierces one enemy, but cannot do both", "特殊效果：可反弹 1 次或穿透 1 个敌怪，但不能同时进行");
        language.add("tooltip.confluence.ability.nano_ricochet", "Special Effect: Redirects toward the nearest enemy after hitting a block at 66% damage, once", "特殊效果：击中方块后弹向最近敌怪，造成 66% 伤害，最多弹射 1 次");
        language.add("tooltip.confluence.ability.party_confetti", "Special Effect: Releases confetti when hitting an enemy or block", "特殊效果：命中敌怪或方块时释放彩纸");
        language.add("tooltip.confluence.ability.venom_debuff", "Special Effect: Applies Poison", "特殊效果：施加中毒");
        language.add("item.confluence.blade_staff.tooltip", "Don't let their small size fool you", "别被它们小小的个头给骗了");
        language.add("item.confluence.vex_totem.tooltip", "Use while in the Soul bar state", "灵魂条状态下使用");
        language.add("tooltip.confluence.armor_penetration", "Armor Penetration: %s", "盔甲穿透：%s");
        language.add("tooltip.confluence.attack_damage", "Damage: %s", "伤害：%s");
        language.add("tooltip.confluence.attack_distance", "Attack Distance: %s", "攻击距离：%s");
        language.add("tooltip.confluence.attack_duration", "Attack Duration: %s", "攻击持续总长：%s");
        language.add("tooltip.confluence.attack_interval", "Attack Interval: %s", "下次攻击间隔：%s");
        language.add("tooltip.confluence.boomerang.fly_speed", "Fly Speed", "飞行速度");
        language.add("tooltip.confluence.boomerang.max_count", "Max Count", "分身数量");
        language.add("tooltip.confluence.boomerang.penetration", "Penetrates Count", "穿透数量");
        language.add("tooltip.confluence.boomerang.log_breaking", "Breaks logs with an axe in your offhand. Otherwise passes through logs.", "副手持斧时可破坏原木，否则穿过原木");
        language.add("tooltip.confluence.boss_creative_aggro_toggle", "In Creative mode, right-click a Boss or its parts to toggle its aggro toward you.", "创造模式下，右键指定 Boss 或其部件，开启或关闭它对你的仇恨。");
        language.add("tooltip.confluence.soulcerer_skill_book.invalid", "The bound soul skill is unavailable", "绑定的灵魂技能不存在");
        language.add("tooltip.confluence.soulcerer_skill_book.psychopomp", "Soul lure skills deal 2 more damage and their projectiles bounce once more", "引魂系列技能伤害+2，且引魂弹幕额外弹射一次");
        language.add("tooltip.confluence.soulcerer_skill_book.required", "Requires permanently learning %s first", "需要先永久学会%s");
        language.add("tooltip.confluence.soulcerer_skill_book.soul_echo", "Spirit Surge has a 20% chance to trigger a second time for free", "灵魂激荡有 20% 概率免费再触发一次");
        language.add("tooltip.confluence.soulcerer_skill_book.unbound", "No soul skill is bound to this book", "此书尚未绑定灵魂技能");
        language.add("tooltip.confluence.clentaminator", "Maintains the surrounding environment and counters natural spread", "维持周围环境并干预自然蔓延");
        language.add("tooltip.confluence.environmental_machine.consumption", "Consumes %s solutions per day", "每日消耗：%s 个溶液");
        language.add("tooltip.confluence.environmental_machine.insert", "Use a solution on a tank to insert", "存入：手持溶液右键对应槽口");
        language.add("tooltip.confluence.environmental_machine.withdraw", "Sneak-use a tank with an empty hand to withdraw", "取出：潜行空手右键对应槽口");
        language.add("tooltip.confluence.environmental_machine.toggle", "Use the base with an empty hand to toggle", "启停：空手右键底座");
        language.add("tooltip.confluence.cooldown", "Cooldown: %s", "冷却：%s");
        language.add("tooltip.confluence.critical_chance", "Critical Strike Chance: %s%%", "暴击率：%s%%");
        language.add("tooltip.confluence.disabled", "Disabled", "已禁用");
        language.add("tooltip.confluence.dual_flash_lighthouse.line1", "Use to summon the Twins; they only appear at night", "右键使用以召唤双子魔眼，它只在夜间出没");
        language.add("tooltip.confluence.dual_flash_lighthouse.line2", "It can be placed on the ground during the day. When night falls, the infrared signal it emits will draw in two mechanical eyeballs that peer at all things", "在白天时可放置在地上，夜晚来临时其发出的特定波长的红外光信号会引来两只窥视万物的机械眼球");
        language.add("tooltip.confluence.dual_flash_lighthouse.quote", "\"Though this lighthouse is neither bright nor warm, the poor moths are still drawn to it\"", "“尽管这座灯塔并不明亮，并不温暖，但可怜的飞蛾们还是会被它所吸引”");
        language.add("tooltip.confluence.earthshaker_device.line1", "Use to summon the Destroyer; it only appears at night", "右键使用以召唤毁灭者，它只在夜间出没");
        language.add("tooltip.confluence.earthshaker_device.line2", "It can be placed on the ground during the day. When night falls, the oscillation waves it produces will lure in a mechanical worm capable of destroying the world", "在白天时可放置在地上，夜晚来临时其产生的特定频率的震荡波会引来一条足以摧毁世界的机械蠕虫");
        language.add("tooltip.confluence.earthshaker_device.quote", "\"Once it is placed, be sure to get away from it as soon as possible\"", "“放下后务必尽快远离它”");
        language.add("tooltip.confluence.phantom_base_station.line1", "Use to summon Skeletron Prime; it only appears at night", "右键使用以召唤机械骷髅王，它只在夜间出没");
        language.add("tooltip.confluence.phantom_base_station.line2", "It can be placed on the ground during the day. When night falls, the electromagnetic signal it broadcasts will draw in a bloodthirsty metal skull", "在白天时可放置在地上，夜晚来临时其传出的电磁波信号会引来一颗嗜血成性的金属骷髅头");
        language.add("tooltip.confluence.phantom_base_station.quote", "\"Advisory: make absolutely sure your radio cannot receive this frequency, otherwise the consequences are yours to bear\"", "“忠告：请务必确保您的收音机不会接收到这个频段的信号，否则后果自负”");
        language.add("tooltip.confluence.effect_duration", "%s minutes duration", "%s分钟持续时间");
        language.add("tooltip.confluence.hammer_power", "Hammer Power: %s%%", "锤力：%s%%");
        language.add("tooltip.confluence.knockback", "Knockback: %s", "击退：%s");
        language.add("tooltip.confluence.mana_cost", "Mana Cost: %s", "魔力消耗：%s");
        language.add("tooltip.confluence.pickaxe_power", "Pickaxe Power: %s%%", "镐力：%s%%");
        language.add("tooltip.confluence.ranged_damage", "Ranged Damage: %s", "远程伤害：%s");
        language.add("tooltip.confluence.rideable_item.desc", "Press %s to ride.", "按下 %s 以骑乘。");
        language.add("tooltip.confluence.summon.damage", "Base summon damage: %s", "基础召唤伤害：%s");
        language.add("tooltip.confluence.summon.retrieve", "Hold right-click to release all summons", "右键长按以解除所有召唤物");
        language.add("tooltip.confluence.summon.slots", "Minion slots: %s", "占用仆从栏：%s");
        language.add("tooltip.confluence.terraformer", "Maintains the surrounding environment and counters natural spread", "维持周围环境并干预自然蔓延");
        language.add("tooltip.confluence.velocity", "Projectile Speed: %s", "射弹速度：%s");
        language.add("tooltip.confluence.void_crystal.clear_hint", "Sneak + Right-click to clear recorded data", "蹲下 + 右键以清除记录的数据");
        language.add("tooltip.confluence.void_crystal.empty", "§8Right-click a Void Root to begin linking.", "§8右键点击虚空根系以开始链接。");
        language.add("tooltip.confluence.void_crystal.face", "§7Facing: §d%s", "§7记录朝向: §d%s");
        language.add("tooltip.confluence.void_crystal.pos", "§7Recorded Position: §fX:%d Y:%d Z:%d", "§7记录位置: §fX:%d Y:%d Z:%d");
        language.add("tooltip.confluence.yoyo.afterimage", "Every 7 hits summon an Eye of Cthulhu afterimage that charges nearby enemies", "每命中 7 次召唤一个克苏鲁之眼残影，冲向附近的敌怪");
        language.add("tooltip.confluence.yoyo.bees", "1/3 chance to release a bee on hit, boosted by the Hive Pack", "命中时有 1/3 概率放出蜜蜂，蜂巢背包可强化蜜蜂");
        language.add("tooltip.confluence.yoyo.blocks", "blocks", "格");
        language.add("tooltip.confluence.yoyo.blocks_per_second", "blocks/s", "格/秒");
        language.add("tooltip.confluence.yoyo.cascade", "1/3 chance to ignite for 1–4 seconds. Fires a blast every 2 hits while tethered", "命中时有 1/3 概率点燃目标 1–4 秒，未脱手时每命中 2 次发射一枚爆裂弹");
        language.add("tooltip.confluence.yoyo.critical", "+20% critical strike chance, 2.5× critical damage", "额外 20% 暴击率，暴击造成 2.5 倍伤害");
        language.add("tooltip.confluence.yoyo.crystals", "Every 3 hits scatter 5 crystal shards", "每命中 3 次向四周散射 5 枚水晶碎片");
        language.add("tooltip.confluence.yoyo.exist_time", "Base flight time", "基础滞空时间");
        language.add("tooltip.confluence.yoyo.frostbite", "2/3 chance to inflict Frostbite for 2–5 seconds on hit", "命中时有 2/3 概率施加 2–5 秒冻伤");
        language.add("tooltip.confluence.yoyo.hellfire", "Inflicts Hellfire for 3–8 seconds on hit", "命中施加 3–8 秒狱炎");
        language.add("tooltip.confluence.yoyo.hit_effect", "Hit Effect", "命中效果");
        language.add("tooltip.confluence.yoyo.max_range", "Base range", "基础射程");
        language.add("tooltip.confluence.yoyo.seconds", "s", "秒");
        language.add("tooltip.confluence.yoyo.speed", "Base tracking speed", "基础追踪速度");
        language.add("tooltip.confluence.yoyo.terrarian", "Fires an energy bolt every 0.1 seconds, targeting the nearest enemy within 25 blocks", "每 0.1 秒发射一枚能量弹，优先瞄准球体周围 25 格内最近的敌怪");
        language.add("tooltip.confluence.yoyo.unlimited", "Unlimited flight time", "滞空时间不限");
        language.add("tooltip.confluence.yoyo.venom", "Inflicts Acid Venom for 2 seconds on hit", "命中施加 2 秒酸性毒液");
        language.add("tooltip.confluence.yoyo.waves", "A whirlpool extends reach. Every 4 hits fire 3 piercing waves", "漩涡扩大攻击范围，每命中 4 次发射 3 道穿透波浪");
        language.addTooltip(ModEffects.ACID_VENOM.get(), 0, "Losing life; Cannot regenerate life", "缓慢损失生命值，无法再生生命");
        language.addTooltip(ModEffects.AMMO_BOX.get(), 0, "20% chance to save ammo", "20%几率省下弹药");
        language.addTooltip(ModEffects.ARCHERY.get(), 0, "10% increased bow damage and 20% increased arrow speed", "弓伤害提高10%，箭速度提高20%");
        language.addTooltip(ModEffects.AROMATIC_SATIATION.get(), 0, "Continuous response to hunger and satiety", "持续回复饥饿与饱和");
        language.addTooltip(ModEffects.BATTLE.get(), 0, "Increased enemy spawn rate", "提高怪物生成速度");
        language.addTooltip(ModEffects.BEWITCHED.get(), 0, "Increased max number of minions", "提高仆从数量上限");
        language.addTooltip(ModEffects.BLEEDING.get(), 0, "Cannot regenerate life", "无法再生生命");
        language.addTooltip(ModEffects.BLOOD_BUTCHERED.get(), 0, "Losing life", "持续损失生命值");
        language.addTooltip(ModEffects.BROKEN_ARMOR.get(), 0, "Defense is cut in half", "防御力减半");
        language.addTooltip(ModEffects.BUILDER.get(), 0, "Increased placement speed and range", "提高放置速度、扩大放置范围");
        language.addTooltip(ModEffects.CALM.get(), 0, "Decreased enemy spawn rate", "敌人生成速度降低");
        language.addTooltip(ModEffects.CHOKING.get(), 0, "You need water!", "你需要喝水！");
        language.addTooltip(ModEffects.CLAIRVOYANCE.get(), 0, "Magic powers are increased", "魔法能力提高");
        language.addTooltip(ModEffects.COZY_FIRE.get(), 0, "Life regen is slightly increased", "生命再生速度略有提高");
        language.addTooltip(ModEffects.CRATE.get(), 0, "Greater chance of fishing up a crate", "钓上宝匣的几率更大");
        language.addTooltip(ModEffects.CRIMSON_STORM.get(), 0, "You are trapped in the storm, there is no escape.", "你已陷入风暴，无可逃脱。");
        language.addTooltip(ModEffects.CURSED.get(), 0, "Cannot use any items", "无法使用任何物品");
        language.addTooltip(ModEffects.CURSED_INFERNO.get(), 0, "losing life", "持续损失生命值");
        language.addTooltip(ModEffects.DANGER_SENSE.get(), 0, "You can see nearby hazards; press [%s] for detailed information", "你可以看到附近的危险；按下[%s]显示具体信息");
        language.addTooltip(ModEffects.DELICIOUS.get(), 0, "Doubles positive effects, halves negative effects", "正面效果翻倍，负面效果减半");
        language.addTooltip(ModEffects.DEMONIC_THOUGHTS.get(), 0, "Being inflicted with Demonic Thoughts again spawns Eater of Souls", "再次被赋予邪念时会生成噬魂怪");
        language.addTooltip(ModEffects.DRYADS_BANE.get(), 0, "The power of nature compels you", "自然之力驱逐着你");
        language.addTooltip(ModEffects.DRYADS_BLESSING.get(), 0, "The power of nature protects you", "自然之力保护着你");
        language.addTooltip(ModEffects.ENDURANCE.get(), 0, "10% reduced damage", "所受伤害降低10%");
        language.addTooltip(ModEffects.ENEMY_BANNER.get(), 0, "Increased damage and defense from the following: %s", "提高对以下怪的伤害和防御：%s");
        language.addTooltip(ModEffects.EXQUISITELY_STUFFED.get(), 0, "All stats increased", "所有属性提升");
        language.addTooltip(ModEffects.FISHING.get(), 0, "Increased fishing power", "提高渔力");
        language.addTooltip(ModEffects.FLIPPER.get(), 0, "Move like normal in water", "在水中移动如常");
        language.addTooltip(ModEffects.FROST_BURN.get(), 0, "Losing life; Cannot regenerate life", "缓慢损失生命值，无法再生生命");
        language.addTooltip(ModEffects.FROSTBITE.get(), 0, "Slowly losing life", "持续损失生命值");
        language.addTooltip(ModEffects.FROZEN.get(), 0, "You can't move!", "你不能移动！");
        language.addTooltip(ModEffects.GARDEN_GNOME_LUCK.get(), 0, "A nearby garden gnome brings good luck", "附近的花园侏儒带来了好运");
        language.addTooltip(ModEffects.GO_OVER.get(), 0, "5% increased soul damage", "灵魂伤害提高5%");
        language.addTooltip(ModEffects.ENHANCED_SOUL.get(), 0, "12% increased soul damage", "灵魂伤害提高12%");
        /// 灵魂手环系列：切换资源条时不再清空另一种资源的值（键的命名空间与 AccessoryItems 里的 tooltips(Confluence.MODID, 1) 对应）。
        language.addTooltip(AccessoryItems.BAND_OF_SOUL.get(), 0, "Slowly regenerates soul, 1 soul every 3 seconds; gain 1 extra soul", "缓慢回复灵魂，每3秒回复1点；额外获得1点灵魂");
        language.addTooltip(AccessoryItems.BAND_OF_SOUL.get(), 1, "Switching between the soul and mana bars no longer clears the corresponding soul/mana value", "切换灵魂/魔力条不再清空对应的灵魂/魔力值");
        language.addTooltip(AccessoryItems.BAND_OF_SOUL_REGENERATION.get(), 0, "Slowly regenerates soul and life; gain 1 extra soul", "缓慢回复灵魂和生命；额外获得1点灵魂");
        language.addTooltip(AccessoryItems.BAND_OF_SOUL_REGENERATION.get(), 1, "Switching between the soul and mana bars no longer clears the corresponding soul/mana value", "切换灵魂/魔力条不再清空对应的灵魂/魔力值");
        language.addTooltip(AccessoryItems.BAND_OF_MEDIUMSHIP.get(), 0, "Slowly regenerates soul and increases maximum soul by 20; gain 1 extra soul", "缓慢回复灵魂，灵魂上限提高20；额外获得1点灵魂");
        language.addTooltip(AccessoryItems.BAND_OF_MEDIUMSHIP.get(), 1, "Switching between the soul and mana bars no longer clears the corresponding soul/mana value", "切换灵魂/魔力条不再清空对应的灵魂/魔力值");
        language.addTooltip(AccessoryItems.MEMORY_OF_BONEBRAND.get(), 0, "Keeps one weapon-granted skill usable without holding its weapon and stops other weapon skills from replacing it; gain 1 extra soul", "无需手持武器即可保留一个武器专属技能，其他武器的专属技能不会把它替换掉；额外获得1点灵魂");
        language.addTooltip(AccessoryItems.SOULCERER_EMBLEM.get(), 0, "12% increased soul damage", "灵魂伤害提高12%");
        language.addTooltip(AccessoryItems.SOUL_BINDING_CHAIN.get(), 0, "Casting any soul attach skill also casts every other equipped one; gain 1 extra soul", "施放任意附魂技能时，同时释放其余所有已装备的附魂技能；额外获得1点灵魂");
        language.addTooltip(AccessoryItems.FROSTBITE_SOUL_RING.get(), 0, "20% reduced soul skill cooldown", "灵魂技能冷却缩短20%");
        // 魂师弓 / 祈灵之刃：效果数值与 SoulSkillParameters 里的同名常量对应
        language.add("tooltip.item.confluence.soul_bow.0", "Arrows deal 3 more damage while you have more than 10 soul", "灵魂高于 10 点时，箭矢伤害 +3");
        language.add("tooltip.item.confluence.soul_bow.1", "Killing an enemy grants 2 extra soul", "击杀敌怪时额外获得 2 点灵魂");
        language.add("tooltip.item.confluence.soul_bow.2", "Dealing damage has a 50% chance to grant 1 extra soul", "造成伤害时有 50% 概率额外获得 1 点灵魂");
        language.add("tooltip.item.confluence.soul_short_bow.0", "Arrows deal 3 more damage while you have more than 10 soul", "灵魂高于 10 点时，箭矢伤害 +3");
        language.add("tooltip.item.confluence.soul_short_bow.1", "Killing an enemy grants 2 extra soul", "击杀敌怪时额外获得 2 点灵魂");
        language.add("tooltip.item.confluence.soul_short_bow.2", "Dealing damage has a 50% chance to grant 1 extra soul", "造成伤害时有 50% 概率额外获得 1 点灵魂");
        language.add("tooltip.item.confluence.spiritward_blade.0", "A fully charged swing pierces forward and also hits other enemies in its path", "满蓄力挥砍时向前贯穿，额外命中路径上的其他敌怪");
        language.add("tooltip.item.confluence.spiritward_blade.1", "Melee damage +3 while you have more than 10 soul", "灵魂高于 10 点时，近战伤害 +3");
        language.add("tooltip.item.confluence.spiritward_blade.2", "Killing an enemy grants 2 extra soul", "击杀敌怪时额外获得 2 点灵魂");
        language.add("tooltip.item.confluence.spiritward_blade.3", "Dealing damage has a 50% chance to grant 1 extra soul", "造成伤害时有 50% 概率额外获得 1 点灵魂");
        language.addTooltip(ModEffects.SOUL_SURGE.get(), 0, "Automatically casts a free Spirit Surge every 3 seconds", "每3秒自动释放一次灵魂激荡，且不消耗灵魂");
        language.addTooltip(ModEffects.BLOOD_RAGE.get(), 0, "200% increased melee and ranged damage", "近战与远程伤害提高200%");
        language.addTooltip(ModEffects.SOUL_PLUNDER.get(), 0, "25% increased melee and ranged damage", "近战与远程伤害提高25%");
        language.addTooltip(ModEffects.SOUL_DRAIN.get(), 0, "Soul costs are ignored", "施放技能不消耗灵魂");
        language.addTooltip(ModEffects.SOUL_DRAIN_LOCK.get(), 0, "Soul skills cannot be cast", "无法释放灵魂技能");
        language.addTooltip(ModEffects.STAR_CALL.get(), 0, "A falling star drops on the nearest up to 2 enemies within range", "范围内最近的至多 2 只敌怪头顶都会落下坠星");
        language.addTooltip(ModEffects.STAR_HARVEST.get(), 0, "Increased your max number of minions by 1", "仆从数量上限增加1");
        language.addTooltip(ModEffects.STAR_LINK.get(), 0, "Inherits half the value and half the duration of an expired soul damage buff as magic damage", "灵魂伤害增益结束后，继承其一半数值与一半时长的魔法增伤");
        language.addTooltip(ModEffects.LIFE_RETURN.get(), 0, "Recorded health loss returns as soul", "记录失去的生命，结束时转化为灵魂");
        language.addTooltip(ModEffects.SOUL_BUFFER.get(), 0, "Fall damage heals you instead", "摔落伤害转化为回复");
        language.addTooltip(ModEffects.SOUL_MARK.get(), 0, "Each skill hit on this enemy restores 1 soul; killing it restores 2", "每次被技能命中回复 1 点灵魂；被击杀时回复 2 点灵魂");
        language.addTooltip(ModEffects.BOILING_BLOOD.get(), 0, "Your next melee hit is empowered", "下一次近战攻击造成巨额伤害");
        language.addTooltip(ModEffects.HAPPY.get(), 0, "Movement speed increased and monster spawns reduced", "移动速度提高，怪物生成减少");
        language.addTooltip(ModEffects.HEART_LANTERN.get(), 0, "Life regen is increased ", "生命再生速度提高");
        language.addTooltip(ModEffects.HEART_REACH.get(), 0, "Increased heart pickup range", "扩大心的拾取范围");
        language.addTooltip(ModEffects.HELLFIRE.get(), 0, "Losing life", "持续损失生命值");
        language.addTooltip(ModEffects.HOLY_PROTECTION.get(), 0, "You will dodge the next attack", "你将闪避下一次攻击");
        language.addTooltip(ModEffects.HORRIFIED.get(), 0, "You have seen something nasty, there is no escape.", "你已看到污秽之物，无可逃脱。");
        language.addTooltip(ModEffects.HUNGER_DELAYED.get(), 0, "Slows hunger depletion rate", "延缓饥饿值下降速度");
        language.addTooltip(ModEffects.HUNTER.get(), 0, "Shows the location of enemies", "显示敌人位置");
        language.addTooltip(ModEffects.ICHOR.get(), 0, "Reduced defense", "降低防御力");
        language.addTooltip(ModEffects.INFERNO.get(), 0, "Nearby enemies are ignited", "附近的敌人被点燃");
        language.addTooltip(ModEffects.IRON_SKIN.get(), 0, "Increases defense by 4", "防御力增加4");
        language.addTooltip(ModEffects.JUNGLES_FURY.get(), 0, "Whip attack speed increased by 12%", "鞭子攻击速度提高12%");
        language.addTooltip(ModEffects.LIFE_FORCE.get(), 0, "20% increased max life", "最大生命提高20%");
        language.addTooltip(ModEffects.LOVE.get(), 0, "You are in love!", "你已坠入爱河！");
        language.addTooltip(ModEffects.LUCK_EFFECT.get(), 0, "You are feeling pretty lucky", "你觉得自己很幸运");
        language.addTooltip(ModEffects.MAGIC_POWER.get(), 0, "20% increased magic damage", "魔法伤害提高20%");
        language.addTooltip(ModEffects.MANA_REGENERATION.get(), 0, "Increased mana regeneration", "提高魔力再生速度");
        language.addTooltip(ModEffects.MANA_SICKNESS.get(), 0, "Magic damage reduced", "魔法伤害降低");
        language.addTooltip(ModEffects.MIDAS.get(), 0, "Drop more money on death", "死亡时掉落更多钱");
        language.addTooltip(ModEffects.OBSIDIAN_SKIN.get(), 0, "Immune to lava", "对熔岩免疫");
        language.addTooltip(ModEffects.PEACE_CANDLE.get(), 0, "Decreased monster spawn rate", "怪物生成速度降低");
        language.addTooltip(ModEffects.POTION_SICKNESS.get(), 0, "Cannot consume anymore healing items", "不能再使用治疗物品");
        language.addTooltip(ModEffects.RAGE.get(), 0, "10% increased critical chance", "暴击率提高10%");
        language.addTooltip(ModEffects.SHADOW_CANDLE.get(), 0, "Disables town protection and town critter spawning", "取消城镇保护与城镇小动物生成");
        language.addTooltip(ModEffects.SHADOWFLAME.get(), 0, "Losing life", "持续损失生命值");
        language.addTooltip(ModEffects.SHARPENED.get(), 0, "Melee weapons have armor penetration", "近战武器具有盔甲穿透力");
        language.addTooltip(ModEffects.SHIMMER.get(), 0, "You are ethereal!", "你虚化了！");
        language.addTooltip(ModEffects.SHINE.get(), 0, "Emitting light", "发光");
        language.addTooltip(ModEffects.SILENCED.get(), 0, "Cannot use items that require mana", "无法使用需要魔力的物品");
        language.addTooltip(ModEffects.SPARKLE_SLIME.get(), 0, "Covered in sparkling slime", "沾上了闪耀的史莱姆黏液");
        language.addTooltip(ModEffects.SPELUNKER.get(), 0, "Shows the location of treasure and ore; press [%s] for detailed information", "显示宝藏和矿石的位置；按下[%s]显示具体信息");
        language.addTooltip(ModEffects.STAR_IN_A_BOTTLE.get(), 0, "Increased mana regeneration", "提高魔力再生速度");
        language.addTooltip(ModEffects.STINKY.get(), 0, "You smell terrible", "你的味道真难闻");
        language.addTooltip(ModEffects.STONED.get(), 0, "You are completely petrified!", "你彻底石化了！");
        language.addTooltip(ModEffects.SUMMONING.get(), 0, "Increased your max number of minions by 1", "仆从数量上限增加1");
        language.addTooltip(ModEffects.TENTACLE_SPIKES.get(), 0, "Losing life", "持续损失生命值");
        language.addTooltip(ModEffects.THE_BAST_DEFENSE.get(), 0, "Defense is increased by 5", "防御增加5");
        language.addTooltip(ModEffects.THE_TONGUE.get(), 0, "You are being sucked into the mouth", "你被吸入嘴中");
        language.addTooltip(ModEffects.THORNS.get(), 0, "Attackers also take damage", "攻击者也会受到伤害");
        language.addTooltip(ModEffects.TIPSY.get(), 0, "Increased melee abilities, lowered defense", "提高近战能力，降低防御力");
        language.addTooltip(ModEffects.TITAN.get(), 0, "Increases knockback", "提高击退力");
        language.addTooltip(ModEffects.TITANIUM_BARRIER.get(), 0, "Defensive shards surround you", "防御碎片环绕着你");
        language.addTooltip(ModEffects.WATER_CANDLE.get(), 0, "Increased monster spawn rate", "提高怪物生成速度");
        language.addTooltip(ModEffects.WATER_WALKING.get(), 0, "Can walk on liquids.", "能在液体上行走。");
        language.addTooltip(ModEffects.WEAPON_IMBUE_FIRE.get(), 0, "Melee attacks set enemies on fire", "近战攻击会使敌人着火");
        language.addTooltip(ModEffects.WEAPON_IMBUE_GOLD.get(), 0, "Melee attacks make enemies drop more gold", "近战攻击会使敌人掉落更多金子");
        language.addTooltip(ModEffects.WEBBED.get(), 0, "You are stuck!", "你被蛛网缠住了！");
        language.addTooltip(ModEffects.WITHERED_ARMOR.get(), 0, "Your armor is lowered! Defense reduced by half", "你的盔甲降级了！防御力减半");
        language.addTooltip(ModEffects.WRATH.get(), 0, "10% increased damage", "伤害提高10%");
        language.add("tooltip.item.confluence.additional_attack_damage", "Additional Attack Damage", "额外伤害");
        language.add("tooltip.item.confluence.angler_earring.0", "Increases fishing power", "增加渔力");
        language.addTooltip(PotionItems.ARCHERY_POTION.get(), 0, "10% increased bow damage and 20% increased arrow speed", "弓伤害提高10%，箭速度提高20%");
        language.add("tooltip.item.confluence.arrow_transform", "Wooden Arrow Transform", "木箭转换");
        language.addTooltip(BoomerangItems.BEIDOU_BOOMERANG.get(), 0, "Carries a random rune; on hit, applies the matching effect for 10 seconds:", "随机携带一枚符文，命中时依符文颜色施加 10 秒效果：");
        language.addTooltip(ModItems.BESTIARY.get(), 0, "Right-click a creature to unlock its complete entry", "右键生物可获取解锁对应的完全条目");
        language.addTooltip(ModItems.BOREDOMS_PACT_FALLING_RESOLVE.get(), 0, "(Boredom's Pact - Falling Resolve)", "「无聊之咒·陨志」");
        language.add("tooltip.item.confluence.bow_full_pull_on_hit_effects", "Full Pull Effects", "蓄满效果");
        language.add("tooltip.item.confluence.can_be_extractinated.0", "Can Be Extractinated", "可提炼");
        language.add("tooltip.item.confluence.can_penetrate", "Can Penetrate", "穿透");
        language.add("tooltip.item.confluence.cause_fire", "Causes Fire", "点燃");
        language.add("tooltip.item.confluence.coin.0", "Sneak and right-click to merge into a primary coin", "潜行右键合并为上级钱币");
        language.addTooltip(ToolItems.HOMING_BEE.get(), 0, "While worn on the head, a bee hovers in your view and points to the nearest Bee Hive", "装备在头盔处时，视角里会出现一只蜜蜂，为你指向最近的蜂巢");
        language.add("tooltip.item.confluence.enemy_banner.0", "Nearby players get a bonus against: %s", "附近的玩家获得针对以下怪的加成：%s");
        language.addTooltip(AccessoryItems.GUIDE_VOODOO_DOLL.get(), 0, "'You are a terrible person'", "“你这人真可怕”");
        language.add("tooltip.item.confluence.guide_voodoo_doll.hill.0", "\"Karma's fire consumes the puppet, scarlet peaks surge with a tide of blood\"", "“业火焚傀儡，赤峰血潮腾”");
        language.add("tooltip.item.confluence.guide_voodoo_doll.hill.1", "Cast this innocent doll into the Underworld's magma, and the Hill of Flesh shall hatch from its nurturing cradle; only the Underworld's magma can satisfy the harsh heat demands of the burning sacrifice", "将这无辜的娃娃投入地狱的岩浆中，血肉之山将从温床中孵化；只有地狱里的岩浆才能满足燃烧献祭所需的苛刻的高温");
        language.add("tooltip.item.confluence.guide_voodoo_doll.hill.2", "Sealed within Its heart is the world's most primal, untamed power, which shall fully unleash when Its mortal form crumbles.", "祂的心脏中封印着这个世界最本质，最狂野的力量，将在肉身坍塌后尽数释放。");
        language.add("tooltip.item.confluence.guide_voodoo_doll.hill.3", "\"How does it feel to watch the one who guided your every step writhe in the agony of being burned alive?\"", "“亲眼看着那位指引你一步步走到今天的人在焚身的痛苦中翻滚挣扎，你作何感想？”");
        language.add("tooltip.item.confluence.guide_voodoo_doll.hill.4", "Summons the Hill of Flesh", "召唤血肉山");
        language.add("tooltip.item.confluence.guide_voodoo_doll.wall.0", "\"Karma's fire consumes the puppet, the veil of flesh is raised\"", "“业火焚傀儡，血肉帷幕启”");
        language.add("tooltip.item.confluence.guide_voodoo_doll.wall.1", "Cast this innocent doll into the Underworld's magma, and the Wall of Flesh shall emerge from hell's far side; only the Underworld's magma can satisfy the harsh heat demands of the burning sacrifice", "将这无辜的娃娃投入地狱的岩浆中，血肉之墙将于地狱彼端现身；只有地狱里的岩浆才能满足燃烧献祭所需的苛刻的高温");
        language.add("tooltip.item.confluence.guide_voodoo_doll.wall.2", "Sealed within Its heart is the world's most primal, untamed power, which shall fully unleash when Its mortal form crumbles.", "祂的心脏中封印着这个世界最本质，最狂野的力量，将在肉身坍塌后尽数释放。");
        language.add("tooltip.item.confluence.guide_voodoo_doll.wall.3", "\"How does it feel to watch the one who guided your every step writhe in the agony of being burned alive?\"", "“亲眼看着那位指引你一步步走到今天的人在焚身的痛苦中翻滚挣扎，你作何感想？”");
        language.add("tooltip.item.confluence.guide_voodoo_doll.wall.4", "Summons the Wall of Flesh", "召唤血肉墙");
        language.addTooltip(LanceItems.HALLOWED_JOUSTING_LANCE.get(), 0, "Build momentum to increase attack power", "提升速度来加强攻击力");
        language.add("tooltip.item.confluence.has_proj", "Has Projectile", "剑气");
        language.add("tooltip.item.confluence.has_proj.cooldown", "- Cooldown", "- 冷却");
        language.add("tooltip.item.confluence.has_proj.damage", "- Damage", "- 伤害");
        language.add("tooltip.item.confluence.has_proj.speed", "- Speed", "- 速度");
        language.add("tooltip.item.confluence.has_proj.track_type", "- Track Type", "- 追踪");
        language.addTooltip(LanceItems.JOUSTING_LANCE.get(), 0, "Build momentum to increase attack power", "提升速度来加强攻击力");
        language.add("tooltip.item.confluence.jousting_lance.1", "'Have at thee!'", "“纳命来！”");
        language.addTooltip(PotionItems.LIFEFORCE_POTION.get(), 0, "20% increased max life", "最大生命提高20%");
        language.addTooltip(ArmorItems.MAGIC_HAT.get(), 0, "6% increased magic damage and critical strike chance", "魔法伤害与暴击率提高6%");
        language.addTooltip(PotionItems.MAGIC_POWER_POTION.get(), 0, "20% increased magic damage", "魔法伤害提高20%");
        language.addTooltip(AccessoryItems.MAGIC_STRING.get(), 0, "Releases yoyos on letting go or expiry, retaining 75% damage and knockback", "松手或滞空时间耗尽时使球脱线飞出，保留 75% 伤害与击退");
        language.add("tooltip.item.confluence.max_count", "Arrow Count", "多重射击");
        language.addTooltip(MaterialItems.METEORITE_INGOT.get(), 0, "Warm to the touch", "摸起来是温的");
        language.addTooltip(ArmorItems.MYSTIC_ROBE.get(), 0, "6% increased magic damage and critical strike chance", "魔法伤害和暴击率各提高6%");
        language.add("tooltip.item.confluence.mystic_robe.1", "10% reduced mana cost", "魔力消耗降低10%");
        language.add("tooltip.item.confluence.no_gravity", "No Gravity", "无重力");
        language.add("tooltip.item.confluence.on_hit_effects", "On Hit Effects", "命中效果");
        language.addTooltip(PotionItems.RAGE_POTION.get(), 0, "10% increased critical chance", "暴击率提高10%");
        language.add("tooltip.item.confluence.repeater.0", "Hold left click to fire", "左键长按发射");
        language.add("tooltip.item.confluence.repeater.1", "Right click in inventory to retrieve arrows", "在背包中右键取出箭矢");
        language.addTooltip(LanceItems.SHADOW_JOUSTING_LANCE.get(), 0, "Build momentum to increase attack power", "提升速度来加强攻击力");
        language.addTooltip(SwordItems.STAR_STEEL_SWORD.get(), 0, "Upon hitting an enemy, has a chance to make them drop a Mana Star", "轻击敌怪时，概率使敌怪掉落魔力星");
        language.add("tooltip.item.confluence.star_steel_sword.1", "Within 1 second after picking up a Mana Star, triggers a 2.5x critical damage multiplier", "拾取魔力星后1秒内，触发2.5倍伤害暴击");
        language.addTooltip(PotionItems.SWIFTNESS_POTION.get(), 0, "25% increased movement speed", "移动速度提高25%");
        language.addTooltip(ArmorItems.WIZARD_HAT.get(), 0, "5% increased magic damage", "魔法伤害提高5%");
        language.addTooltip(PotionItems.WRATH_POTION.get(), 0, "10% increased damage", "伤害提高10%");
        language.add("tooltip.item.confluence.marlin_spike_sword.0", "Double jumping or raising a movement speed tier stores 1 segment (+3 damage each), up to 8 segments for +24", "二段跳或提升一次移动速度档位会积攒 1 段额外伤害（每段 +3），最多 8 段共 +24");
        language.add("tooltip.item.confluence.marlin_spike_sword.1", "At 8 segments every segment is released as a separate hit", "积满 8 段时，所有段数会拆成多次独立命中");
        language.add("tooltip.item.confluence.seafloor_cracker.0", "A full charge slams a 5x5x3 area in front, raising a water column under the enemies", "蓄力条满时砸出前方 5x5x3 的范围伤害，并在范围内掀起水柱");
        language.add("tooltip.item.confluence.seafloor_cracker.1", "Jump attacks hit 1.5x harder and raise a taller, longer-lasting column", "跳劈时伤害提升至 1.5 倍，水柱更高、更持久");
        language.add("tooltip.item.confluence.seafloor_cracker.2", "The jump attack column deals half the hammer's damage every second for 5 seconds", "跳劈水柱持续 5 秒，每秒对柱内怪物的伤害为武器伤害的一半");

        language.add("tooltip.item.confluence.lost_enchanted_page.0", "A brittle page torn out of some astronomical compendium", "从某本天文汇编中撕下的一页脆纸");
        language.add("tooltip.item.confluence.lost_enchanted_page.1", "Hold it on the cursor and left-click a Stellar Studies Compilation to bind it in", "在物品栏中左键拾起后，再左键点击星体研究汇编即可装订");
        language.add("tooltip.item.confluence.stellar_studies_compilation.missing_page", "(It is missing a crucial page)", "（它缺少了关键的一页）");
        language.add("tooltip.item.confluence.stellar_studies_compilation.remaining", "(%s more pages until it is complete!)", "（它还剩下%s页才完整！）");
        language.add("tooltip.item.confluence.stellar_studies_compilation.complete", "(Complete!)", "（已完整！）");
        language.add("tooltip.item.confluence.stellar_studies_compilation.levitation", "(15% chance to fire a projectile that grants Levitation)", "（15%发射漂浮效果的弹幕）");
        language.add("tooltip.item.confluence.stellar_studies_compilation.poison", "(15% chance to fire a projectile that grants Poison)", "（15%发射中毒效果的弹幕）");
        language.add("tooltip.item.confluence.stellar_studies_compilation.fire", "(15% chance to fire a projectile that sets the target on fire)", "（15%发射着火效果的弹幕）");
        language.add("tooltip.item.confluence.stellar_studies_compilation.wither", "(15% chance to fire a projectile that grants Wither)", "（15%发射凋零效果的弹幕）");
        language.add("tooltip.item.confluence.stellar_studies_compilation.slow", "(15% chance to fire a projectile that grants Slowness)", "（15%发射减速效果的弹幕）");
        language.add("tooltip.item.terra_curio.boredoms_pact_falling_resolve.1", "           ", "           ");
        language.add("tooltip.item.terra_curio.boredoms_pact_falling_resolve.2", "The blood of the indolent has soaked into the stardust core, condensing into this breathing cursed stone.", "怠惰者的血浸透了星核，凝成这颗会呼吸的诅咒石。");
        language.add("tooltip.item.terra_curio.boredoms_pact_falling_resolve.3", "When in motion, the veins of the earth surge, and blades cleave through the long night; when still, the earth's heart beats, and the sky opens its single eye.", "动，则岩脉奔涌，刃锋割裂长夜；静，则地心跳搏，苍穹睁开独眼。");
        language.add("tooltip.item.terra_curio.boredoms_pact_falling_resolve.4", "The ancient god inscribed punishment into the contract: eight heartbeats of stillness summon the judgment of a falling star.", "古神将惩罚编入契约：八次心跳的静止，便召来陨星审判。");
        language.add("tooltip.item.terra_curio.boredoms_pact_falling_resolve.5", "It doesn't remain silent like a golem - it cackles when boulders shatter shinbones:", "它不像魔像般沉默——巨石砸碎胫骨时会尖笑：");
        language.add("tooltip.item.terra_curio.boredoms_pact_falling_resolve.6", "'Look, even the stones understand the way of survival better than your legs.'", "'看啊，连石头都比你的双腿更懂生存之道。'");
        language.add("tooltip.item.terra_curio.boredoms_pact_falling_resolve.7", "The wearer will eventually understand that so - called 'invincibility' merely means outrunning death by a single second.", "佩戴者终将明白：所谓'不摧'，不过是逃得比死亡快一秒。");
        language.add("tooltip.item.terra_curio.boredoms_pact_falling_resolve.8", "And the soul has long been crushed into dust in the rock crevices, more desolate than the empty shell of a golem.", "而灵魂早被碾成岩缝里的尘，比魔像的空壳更荒芜。");
        language.add("tooltip.item.terra_curio.guide_voodoo_doll.1", "Hold and press to switch type", "手持并长按使用以切换形态");
        language.add("tooltip.jei.brewing_stand_terra_potion", "The intermediate product is a Chaos Potion, which needs to be used again as a raw material and mixed with the next ingredient.", "中间产物为混沌药水，需要再次将其作为原料，与下个材料混合");
        language.add("tooltip.jei.count_exact", "Count: %s", "数量：%s");
        language.add("tooltip.jei.count_range", "Count: %s-%s", "数量：%s-%s");
        language.add("tooltip.jei.drop_chance", "Chance: %s%%", "爆率：%s%%");
        language.add("tooltip.jei.intermediate_product", "Intermediate Product", "中间产物");
        language.add("tooltip.jei.shimmer_black_list", "The shimmer will prevent the item from transmutation or decompose", "微光将阻止该物品嬗变或分解");
        language.add("tooltip.jei.state_properties", "Required State Properties:", "需要的方块属性：");
        language.add("tooltip.price.buy", "Buy: ", "买入：");
        language.add("tooltip.price.copper", "Copper ", "铜 ");
        language.add("tooltip.price.gold", "Gold ", "金 ");
        language.add("tooltip.price.platinum", "Platinum ", "铂 ");
        language.add("tooltip.price.sell", "Sell: ", "卖出：");
        language.add("tooltip.price.silver", "Silver ", "银 ");
        language.add("tooltip.trade.cost", "Cost: %s × %s", "花费：%s × %s");

language.add("tooltip.item.confluence.polar_day.0", "Hits apply Polar Mark: level 1 raises a 3x3 aura that follows the foe, dealing 10% attack damage per second", "命中挂上极昼灼烧：1 级在敌怪身周产生跟随它的 3x3 光环，每秒造成 10% 攻击力伤害");
language.add("tooltip.item.confluence.polar_day.1", "Hits upgrade it to level 2 and add 5s (level 2 spits homing sunlight bolts, 50% damage); 10+ hits on a level 2 foe grant Polar Ring for 3 minutes, whose arrows carry a 5x5 aura that applies the mark", "再次命中会升级到 2 级并延长 5 秒（2 级每秒迸发索敌日光弹幕，50% 攻击力）；对 2 级目标累计命中 10 次以上获得 3 分钟的极昼环，期间箭矢自带 5x5 光环，接触的敌怪获得极昼灼烧");
        language.add("tooltip.item.confluence.wind_string.0", "Wooden arrows become Wind Arrows; deals 10%-20% more damage to foes with 0.1-1 knockback resistance", "木箭会被替换为风矢；对击退抗性 0.1-1 的敌怪额外造成 10%-20% 伤害");
        language.add("tooltip.item.confluence.hunting_bow.0", "Arrows apply the Hunt effect to struck enemies for %s seconds", "箭矢命中敌人会附加 %s 秒的狩猎效果");
        language.add("tooltip.item.confluence.hunting_bow.1", "Summons prioritise hunted enemies and deal 50%% more damage to them", "召唤物会优先攻击被狩猎标记的敌人，并对其额外造成 50%% 伤害");
        language.add("tooltip.item.confluence.scarebow.0", "Holding it drives Harpies within %s blocks away", "手持时，%s 格内的鸟妖会停止攻击并远离你");
        language.add("tooltip.item.confluence.scarebow.1", "Its arrows deal %s extra damage to Harpies", "射出的箭矢对鸟妖额外造成 %s 点伤害");
        language.add("tooltip.item.confluence.blade_bow.0", "Left-click to strike in melee, right-click to draw and fire", "左键近战攻击，右键拉弓射箭");
        language.add("tooltip.item.confluence.blade_bow.1", "A fully charged melee hit sweeps nearby enemies, just like a sword", "攻击条蓄满时左键可打出与原版剑相同的横扫");
        language.add("tooltip.item.confluence.blade_bow.2", "Melee hits have a %s%% chance to loose an extra arrow at the nearest enemy", "近战命中时有 %s%% 概率自动朝最近的敌人补上一箭");

        language.add("tooltip.item.confluence.star_weep.0", "Arrows that miss an enemy are stored as falling-star charges (max 3); the next hit on an enemy drops that many non-homing falling stars, one every 0.5 seconds", "未命中敌怪的箭矢会累积为坠星协同（最多 3 层）；下一次命中敌怪时从敌人头上释放等量坠星，每 0.5 秒落下一颗且不会追踪");

        //        add("tooltip.item.confluence.fallen_soul_core.0", "以天上的星辰通灵，右键切换魔法类型");
        language.add("tooltip.confluence.artifact.soul_cost", "Costs %s Soul", "消耗 %s 灵魂");
        language.add("tooltip.confluence.artifact.cooldown", "Cooldown: %s s", "冷却：%s 秒");
        language.add("tooltip.confluence.artifact.soul_mode_required", "Requires the Soul bar (a Band of Soul switches automatically)", "需处于灵魂条状态（佩戴灵魂手环可自动切换）");
        language.add("tooltip.item.confluence.boots_of_swiftness.0", "Right-click: +30% movement speed for 3 seconds.", "右键：3 秒内移动速度 +30%。");
        language.add("tooltip.item.confluence.light_feather.0", "Right-click: dash horizontally (ignores pitch) a shorter distance than the Shield of Cthulhu, with a small climb.", "右键：沿朝向水平冲刺（不看俯仰角），距离短于克苏鲁之盾，并带一点向上爬升。");
        language.add("tooltip.item.confluence.fireworks_arrow.0", "Right-click: your next arrow becomes a firework rocket.", "右键：下一支箭整支替换为烟花火箭射弹。");
        language.add("tooltip.item.confluence.lightning_rod.0", "Right-click: lock onto the enemy near your crosshair, then Terra lightning strikes after a warning.", "右键：自动锁定准星附近的敌怪，预警后落下泰拉闪电。");
        language.add("tooltip.item.confluence.snack_basket.0", "Right-click: receive Bread, Steak, Cooked Porkchop, Apple or Cooked Fish at random.", "右键：随机获得面包 / 熟牛排 / 熟猪排 / 苹果 / 熟鱼之一。");
        language.add("message.confluence.artifact.need_soul_mode", "Artifacts require the Soul bar", "需处于灵魂条状态才能使用法器");
        language.addTooltip(ModEffects.SCALY_SKIN.get(), 0, "Take 30% less damage with no flight accessory equipped. Equipping one changes this to Downy Skin and preserves the remaining duration.", "无飞行饰品时受到伤害减少30%；装备飞行饰品会转为羽绒皮肤，保留剩余时间。");
        language.addTooltip(ModEffects.DOWNY_SKIN.get(), 0, "Flight duration +20%, bottle double-jump strength +50%, and damage taken +20%. Removing all flight accessories restores Scaly Skin.", "飞行时间+20%，瓶子二段跳力度+50%，但受到伤害增加20%；卸下所有飞行饰品后恢复鳞甲皮肤。");
        language.addTooltip(ModEffects.TEMPLE_ROCK.get(), 0, "Hold sneak on the ground to petrify for at least 3 seconds. You cannot move or act, take 90% less damage, and are immune to knockback. Monsters are less likely to target you when other players are nearby.", "在地面按住下蹲石化，单次至少3秒；无法移动和操作，受到伤害减少90%，免疫击退；附近有其他玩家时更不容易成为怪物的目标。");
        language.addTooltip(ModEffects.PHOTOSYNTHETIC_BLESSING.get(), 0, "Damage varies with Overworld time: 125% at noon, 75% at midnight, and 100% at dawn and dusk. Remaining at or above 124.7% for over 75 seconds sets you on fire.", "伤害随主世界时间平滑变化：正午125%，午夜75%，朝阳与夕阳100%。达到124.7%并持续超过75秒会燃烧。");
        language.addTooltip(ModEffects.RIPPLE_BREATH.get(), 0, "Swim at triple speed. Walk and jump underwater as on land. Hold Sneak to fall without water resistance.", "游泳速度变为原来的3倍。水下行走和跳跃如同在陆地上，按住潜行键可消除下落水阻。");
        language.add("message.confluence.solar_elixir.sunburn", "You feel your skin burning. This is the price of tampering with time.", "你感到皮肤在燃烧，这是玩弄时间的代价");

        language.addTooltip(GunItems.GRAVITY_GUN.get(), 0, "Zero Point Energy Field Manipulator", "零点能量场牵引器");
        language.addTooltip(GunItems.GRAVITY_GUN.get(), 1, "Right click: grab and hold, release to drop; Left click: launch the held target, or shove the entity in front", "右键：抓取并保持，松开放下；左键：发射抓取目标，未抓取时冲击准星指向的实体");
        language.addTooltip(GunItems.GRAVITY_GUN.get(), 2, "Only blocks mineable with your best pickaxe can be grabbed", "仅可抓取当前最高镐力可挖掘的方块");
    }

    /// 通用 .desc 供其他模组和超出常规等级的附魔使用。
    private static void enchantmentLevels(TranslationConsumer language, String id, String english, String chinese, String... values) {
        for (int i = 0; i < values.length; i++) {
            addEnchantmentLevel(language, id, i + 1, english.replace("{0}", values[i]), chinese.replace("{0}", values[i]));
        }
    }

    private static void enchantmentLevels(TranslationConsumer language, String id, String english, String chinese, String[] englishValues, String[] chineseValues) {
        for (int i = 0; i < englishValues.length; i++) {
            addEnchantmentLevel(language, id, i + 1, english.replace("{0}", englishValues[i]), chinese.replace("{0}", chineseValues[i]));
        }
    }

    private static void enchantmentLevels(TranslationConsumer language, String id, String english, String chinese, int maxLevel) {
        for (int i = 1; i <= maxLevel; i++) {
            addEnchantmentLevel(language, id, i, english, chinese);
        }
    }

    private static void addEnchantmentLevel(TranslationConsumer language, String id, int level, String english, String chinese) {
        language.add("enchantment.confluence." + id + ".desc." + level, english, chinese);
    }
}
