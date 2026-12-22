package org.confluence.mod.common.data.gen;

import java.util.List;

/// 附魔书 DataTip 使用的逐等级描述数据；数组下标对应附魔等级减一。
public final class EnchantmentBookDescriptions {
    public static final List<Entry> ENTRIES = List.of(
            new Entry("arcane_protection",
                    new String[]{
                            "Each piece of armor with this enchantment draws 5% of maximum mana when you take damage and cancels the same percentage of damage (total cap 80%).",
                            "Each piece of armor with this enchantment draws 10% of maximum mana when you take damage and cancels the same percentage of damage (total cap 80%).",
                            "Each piece of armor with this enchantment draws 15% of maximum mana when you take damage and cancels the same percentage of damage (total cap 80%).",
                            "Each piece of armor with this enchantment draws 20% of maximum mana when you take damage and cancels the same percentage of damage (total cap 80%)."
                    },
                    new String[]{
                            "受到伤害时，每件附有该附魔的盔甲抽取最大魔力值的5%并抵消等比例的伤害（总上限80%）。",
                            "受到伤害时，每件附有该附魔的盔甲抽取最大魔力值的10%并抵消等比例的伤害（总上限80%）。",
                            "受到伤害时，每件附有该附魔的盔甲抽取最大魔力值的15%并抵消等比例的伤害（总上限80%）。",
                            "受到伤害时，每件附有该附魔的盔甲抽取最大魔力值的20%并抵消等比例的伤害（总上限80%）。"
                    }),
            new Entry("artifact_cooldown",
                    new String[]{
                            "Reduces artifact cooldowns by 9%.",
                            "Reduces artifact cooldowns by 18%.",
                            "Reduces artifact cooldowns by 27%."
                    },
                    new String[]{
                            "降低法器冷却时间9%。",
                            "降低法器冷却时间18%。",
                            "降低法器冷却时间27%。"
                    }),
            new Entry("beast_inspire",
                    new String[]{"Using a healing potion grants your summons +2 damage."},
                    new String[]{"使用治疗药水会给予召唤物+2伤害。"}),
            new Entry("beast_lord",
                    new String[]{
                            "Increases summon damage by 2%.",
                            "Increases summon damage by 4%.",
                            "Increases summon damage by 6%."
                    },
                    new String[]{
                            "提升召唤伤害2%。",
                            "提升召唤伤害4%。",
                            "提升召唤伤害6%。"
                    }),
            new Entry("burst_bowstring",
                    new String[]{
                            "Moving or jumping 7 blocks fires an arrow dealing 40% weapon damage at 1 nearby enemy.",
                            "Moving or jumping 7 blocks fires an arrow dealing 40% weapon damage at 2 nearby enemies.",
                            "Moving or jumping 7 blocks fires an arrow dealing 40% weapon damage at 2 nearby enemies."
                    },
                    new String[]{
                            "跳跃或移动7格后自动向周围的1名敌人发射一根只有当前武器40%伤害的箭。",
                            "跳跃或移动7格后自动向周围的2名敌人发射一根只有当前武器40%伤害的箭。",
                            "跳跃或移动7格后自动向周围的2名敌人发射一根只有当前武器40%伤害的箭。"
                    }),
            new Entry("celestial_absorption",
                    repeat(2, "Magic weapons that deal magic damage have a chance to drop stars."),
                    repeat(2, "使用魔法类武器造成魔法伤害时有概率掉落星星。")),
            new Entry("critical_strike",
                    new String[]{
                            "Increases your critical damage to 2 times.",
                            "Increases your critical damage to 2.2 times.",
                            "Increases your critical damage to 2.4 times."
                    },
                    new String[]{
                            "提升你的暴击伤害为2倍伤害。",
                            "提升你的暴击伤害为2.2倍伤害。",
                            "提升你的暴击伤害为2.4倍伤害。"
                    }),
            new Entry("death_bargain",
                    new String[]{"You do not drop items on this death; the enchantment is removed after triggering."},
                    new String[]{"本次死亡后不掉落物品，触发后移除该附魔。"}),
            new Entry("deflect",
                    new String[]{
                            "4% chance to dodge projectiles.",
                            "6% chance to dodge projectiles.",
                            "8% chance to dodge projectiles."
                    },
                    new String[]{
                            "4%概率闪避投射物。",
                            "6%概率闪避投射物。",
                            "8%概率闪避投射物。"
                    }),
            new Entry("efficient_magic",
                    new String[]{"The less mana you have, the less mana is consumed."},
                    new String[]{"魔力值越少，魔力消耗越少。"}),
            new Entry("flail_turbine",
                    repeat(2, "The longer it spins, the higher the damage and spin speed."),
                    repeat(2, "越转越强。")),
            new Entry("flail_wind_burst",
                    repeat(3, "Hitting an enemy unleashes a wind burst that knocks back nearby enemies."),
                    repeat(3, "击中敌人时生成风暴击飞敌人。")),
            new Entry("flanking_strike",
                    new String[]{
                            "Attacks instantly refill the attack strength bar (5s cooldown).",
                            "Attacks instantly refill the attack strength bar (4s cooldown).",
                            "Attacks instantly refill the attack strength bar (3s cooldown)."
                    },
                    new String[]{
                            "攻击后立刻使攻速条回满（冷却5秒）。",
                            "攻击后立刻使攻速条回满（冷却4秒）。",
                            "攻击后立刻使攻速条回满（冷却3秒）。"
                    }),
            new Entry("food_reserve",
                    new String[]{"Using a healing potion grants a random food (60s cooldown)."},
                    new String[]{"使用治疗药水会获得随机食物（60秒冷却）。"}),
            new Entry("mana_mending",
                    repeat(3, "When the mana used once exceeds the threshold, the item's durability is restored by the amount above the threshold."),
                    repeat(3, "一次使用的魔力超过阈值时恢复物品耐久，恢复的量为超过阈值的量。")),
            new Entry("mana_regeneration",
                    repeat(3, "Increases the amount of mana that naturally regenerates."),
                    repeat(3, "提升魔力自然再生时的量。")),
            new Entry("multi_boomerang",
                    new String[]{
                            "Fires 1 additional boomerang.",
                            "Fires 2 additional boomerangs.",
                            "Fires 3 additional boomerangs."
                    },
                    new String[]{
                            "额外发射1个回旋镖。",
                            "额外发射2个回旋镖。",
                            "额外发射3个回旋镖。"
                    }),
            new Entry("multi_charge",
                    new String[]{
                            "A fully charged bow can charge 2 more rounds; each round doubles the damage.",
                            "A fully charged bow can charge 3 more rounds; each round doubles the damage.",
                            "A fully charged bow can charge 4 more rounds; each round doubles the damage."
                    },
                    new String[]{
                            "弓箭蓄力完毕后还能蓄力2轮，每蓄完一轮提升一倍伤害。",
                            "弓箭蓄力完毕后还能蓄力3轮，每蓄完一轮提升一倍伤害。",
                            "弓箭蓄力完毕后还能蓄力4轮，每蓄完一轮提升一倍伤害。"
                    }),
            new Entry("mystic_surge",
                    repeat(2, "The higher the remaining mana ratio, the higher the attack."),
                    repeat(2, "剩余魔力比值越高攻击力越高。")),
            new Entry("potion_shield",
                    new String[]{
                            "Gain 4 armor for 3 seconds after using a healing potion.",
                            "Gain 4 armor for 5 seconds after using a healing potion.",
                            "Gain 4 armor for 7 seconds after using a healing potion."
                    },
                    new String[]{
                            "使用治疗药水后的3秒内获得4防御。",
                            "使用治疗药水后的5秒内获得4防御。",
                            "使用治疗药水后的7秒内获得4防御。"
                    }),
            new Entry("rapid_charge",
                    new String[]{
                            "Reduces bow charge time by 30%.",
                            "Reduces bow charge time by 50%.",
                            "Reduces bow charge time by 80%."
                    },
                    new String[]{
                            "减少弓箭30%蓄力时间。",
                            "减少弓箭50%蓄力时间。",
                            "减少弓箭80%蓄力时间。"
                    }),
            new Entry("reckless",
                    new String[]{"Provides no defense and converts (armor value/10)% of it into melee damage."},
                    new String[]{"不提供防御，将护甲值的(X/10)%转化为近战伤害。"}),
            new Entry("selfless_sacrifice",
                    new String[]{
                            "Taking a hit heals nearby allies for 1 health.",
                            "Taking a hit heals nearby allies for 3 health.",
                            "Taking a hit heals nearby allies for 5 health."
                    },
                    new String[]{
                            "自身受到攻击会治疗周围的队友1点生命值。",
                            "自身受到攻击会治疗周围的队友3点生命值。",
                            "自身受到攻击会治疗周围的队友5点生命值。"
                    }),
            new Entry("soothed_mana",
                    repeat(2, "Reduces the duration of Mana Sickness."),
                    repeat(2, "减少魔力病持续时间。")),
            new Entry("soul_bind",
                    new String[]{
                            "Increases the soul gain chance on mob death by 5%.",
                            "Increases the soul gain chance on mob death by 10%.",
                            "Increases the soul gain chance on mob death by 15%."
                    },
                    new String[]{
                            "提升生物死亡时灵魂获取概率5%。",
                            "提升生物死亡时灵魂获取概率10%。",
                            "提升生物死亡时灵魂获取概率15%。"
                    }),
            new Entry("soul_conduit",
                    new String[]{
                            "Collected souls restore 1 health.",
                            "Collected souls restore 2 health.",
                            "Collected souls restore 3 health."
                    },
                    new String[]{
                            "获取的灵魂可以为你回复1点生命值。",
                            "获取的灵魂可以为你回复2点生命值。",
                            "获取的灵魂可以为你回复3点生命值。"
                    }),
            new Entry("soul_haste",
                    new String[]{
                            "15% movement speed for 3 seconds after collecting a soul.",
                            "15% movement speed for 5 seconds after collecting a soul.",
                            "15% movement speed for 7 seconds after collecting a soul."
                    },
                    new String[]{
                            "获取灵魂后3秒内提升15%移速。",
                            "获取灵魂后5秒内提升15%移速。",
                            "获取灵魂后7秒内提升15%移速。"
                    }),
            new Entry("soul_resonance",
                    new String[]{
                            "Critical damage becomes 2.2 times for 3 seconds after collecting a soul.",
                            "Critical damage becomes 2.4 times for 6 seconds after collecting a soul.",
                            "Critical damage becomes 2.6 times for 9 seconds after collecting a soul."
                    },
                    new String[]{
                            "获取灵魂后3秒内，提升你的暴击伤害为2.2倍伤害。",
                            "获取灵魂后6秒内，提升你的暴击伤害为2.4倍伤害。",
                            "获取灵魂后9秒内，提升你的暴击伤害为2.6倍伤害。"
                    }),
            new Entry("soul_siphon",
                    new String[]{
                            "Hitting enemies increases the soul gain chance by 3%.",
                            "Hitting enemies increases the soul gain chance by 5%.",
                            "Hitting enemies increases the soul gain chance by 8%."
                    },
                    new String[]{
                            "击中敌人提升3%灵魂获取概率。",
                            "击中敌人提升5%灵魂获取概率。",
                            "击中敌人提升8%灵魂获取概率。"
                    }),
            new Entry("speed_synergy",
                    new String[]{
                            "20% movement speed for 1 second after using an artifact.",
                            "20% movement speed for 2 seconds after using an artifact.",
                            "20% movement speed for 3 seconds after using an artifact."
                    },
                    new String[]{
                            "使用法器后1秒内提升20%移速。",
                            "使用法器后2秒内提升20%移速。",
                            "使用法器后3秒内提升20%移速。"
                    }),
            new Entry("spell_desperation",
                    repeat(2, "The lower the remaining mana ratio, the higher the attack."),
                    repeat(2, "剩余魔力比值越低攻击力越高。")),
            new Entry("stun",
                    new String[]{
                            "5% chance to stun the enemy for 2 seconds; the enemy cannot be stunned again within 10 seconds.",
                            "10% chance to stun the enemy for 2 seconds; the enemy cannot be stunned again within 10 seconds.",
                            "15% chance to stun the enemy for 2 seconds; the enemy cannot be stunned again within 10 seconds."
                    },
                    new String[]{
                            "5%概率在攻击敌人时让敌人眩晕2秒（眩晕后10秒不可再被眩晕）。",
                            "10%概率在攻击敌人时让敌人眩晕2秒（眩晕后10秒不可再被眩晕）。",
                            "15%概率在攻击敌人时让敌人眩晕2秒（眩晕后10秒不可再被眩晕）。"
                    }),
            new Entry("summoner_pact",
                    repeat(3, "Increases minion capacity."),
                    repeat(3, "提高仆从容量。")),
            new Entry("super_charge",
                    new String[]{
                            "Fully charged shots deal 20% more damage.",
                            "Fully charged shots deal 40% more damage.",
                            "Fully charged shots deal 60% more damage."
                    },
                    new String[]{
                            "蓄力完毕的射击提升20%伤害。",
                            "蓄力完毕的射击提升40%伤害。",
                            "蓄力完毕的射击提升60%伤害。"
                    }),
            new Entry("surprise_gift",
                    new String[]{"Using a healing potion randomly grants a heart, a mana star, experience, or 1 soul."},
                    new String[]{"使用治疗药水随机生成红心/魔力星/经验值，或获得1点灵魂。"}),
            new Entry("vigorous",
                    repeat(3, "Jumping, sprinting or vertical movement grants 1 stack per 7 blocks, up to 15 stacks; each stack grants the next attack +10%."),
                    repeat(3, "跳跃、冲刺或纵向移动每7格叠加1层精力充沛，至多15层，每层使下一次攻击额外提高10%。")),
            new Entry("void_strike",
                    new String[]{
                            "Applies Void Strike: damage taken ramps from 3% to 15% over 5 seconds.",
                            "Applies Void Strike: damage taken ramps from 6% to 30% over 5 seconds.",
                            "Applies Void Strike: damage taken ramps from 9% to 50% over 5 seconds."
                    },
                    new String[]{
                            "给予目标虚空强袭：5秒内受到的伤害逐渐增加，从3%提升至15%。",
                            "给予目标虚空强袭：5秒内受到的伤害逐渐增加，从6%提升至30%。",
                            "给予目标虚空强袭：5秒内受到的伤害逐渐增加，从9%提升至50%。"
                    }),
            new Entry("whip_sweep",
                    new String[]{"Chance to deal a wide area of damage."},
                    new String[]{"概率造成大范围伤害。"})
    );

    private EnchantmentBookDescriptions() {}

    private static String[] repeat(int count, String value) {
        String[] values = new String[count];
        for (int i = 0; i < count; i++) {
            values[i] = value;
        }
        return values;
    }

    public record Entry(String id, String[] english, String[] chinese) {
        public Entry {
            if (english.length == 0 || english.length != chinese.length) {
                throw new IllegalArgumentException("Enchantment descriptions must provide matching non-empty levels for " + id);
            }
        }
    }
}
