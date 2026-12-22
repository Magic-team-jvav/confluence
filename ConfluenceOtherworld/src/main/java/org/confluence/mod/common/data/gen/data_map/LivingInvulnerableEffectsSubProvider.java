package org.confluence.mod.common.data.gen.data_map;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.holdersets.AnyHolderSet;
import org.confluence.lib.common.LibEffects;
import org.confluence.mod.common.data.gen.ModDataMapProvider;
import org.confluence.mod.common.data.map.LivingInvulnerableEffects;
import org.confluence.mod.common.init.ModDataMaps;
import org.confluence.mod.common.init.ModEffects;
import org.confluence.mod.common.init.entity.BossEntities;
import org.confluence.mod.common.init.entity.CritterEntities;
import org.confluence.mod.common.init.entity.MonsterEntities;
import org.mesdag.portlib.datamap.PortDataMapProvider;

import java.util.Arrays;
import java.util.Objects;
import java.util.function.Supplier;

public final class LivingInvulnerableEffectsSubProvider {
    public static void gather(ModDataMapProvider.Appender<Builder> appender, HolderLookup.Provider provider) {
        MobEffect[] poison_confused_hellfire = {MobEffects.POISON, LibEffects.CONFUSED.get(), ModEffects.HELLFIRE.get()};
        Supplier<MobEffect> poison = () -> MobEffects.POISON;
        appender.create()
                .add(MonsterEntities.ANGER_BONES, MobEffects.POISON)
                .add(MonsterEntities.SHORT_BONES, MobEffects.POISON)
                .add(MonsterEntities.BIG_BONES, MobEffects.POISON)
                .add(MonsterEntities.BIG_ANGER_BONES, MobEffects.POISON)
                .add(MonsterEntities.BIG_MUSCLE_ANGER_BONES, MobEffects.POISON)
                .add(MonsterEntities.BIG_HELMET_ANGER_BONES, MobEffects.POISON)
                // TODO 歪尾真菌 蚁狮马/巨型蚁狮马 蚁狮幼虫
                .add(MonsterEntities.ANTLION, LibEffects.CONFUSED)
                .add(MonsterEntities.LITTLE_HORNET, MobEffects.POISON, LibEffects.CONFUSED.get())
                .add(MonsterEntities.BLACK_SLIME, MobEffects.POISON)
                .add(MonsterEntities.MOTHER_SLIME, MobEffects.POISON)
                .add(MonsterEntities.BABY_SLIME, MobEffects.POISON)
                .add(MonsterEntities.BLOOD_CRAWLER, MobEffects.POISON)
                .add(MonsterEntities.BLUE_JELLYFISH, LibEffects.CONFUSED)
                .add(MonsterEntities.PINK_JELLYFISH, LibEffects.CONFUSED)
                .add(MonsterEntities.GREEN_JELLYFISH, LibEffects.CONFUSED)
                // TODO 蘑菇鱼
                .add(MonsterEntities.BLOOD_JELLY, LibEffects.CONFUSED)
                .add(MonsterEntities.BLUE_SLIME, MobEffects.POISON)
                .add(MonsterEntities.BONE_SERPENT, MobEffects.POISON, LibEffects.CONFUSED.get(), ModEffects.HELLFIRE.get())
                .add(MonsterEntities.WITHER_BONE_SERPENT, MobEffects.POISON, MobEffects.WITHER, LibEffects.CONFUSED.get(), ModEffects.HELLFIRE.get())
                // TODO 胭脂虫 螃蟹
                .add(MonsterEntities.CRIMERA, LibEffects.CONFUSED)
                .add(MonsterEntities.CRAWDAD, LibEffects.CONFUSED)
                .add(CritterEntities.CRAB, LibEffects.CONFUSED)
                .add(MonsterEntities.CURSED_SKULL, MobEffects.POISON, LibEffects.CONFUSED.get())
                .add(BossEntities.DUNGEON_GUARDIAN, new AnyHolderSet<>(provider.lookupOrThrow(Registries.MOB_EFFECT)), LivingInvulnerableEffects.Category.HARMFUL_EXCEPT_WHIP_TAG)
                .add(MonsterEntities.DUNGEON_SPIRIT, new AnyHolderSet<>(provider.lookupOrThrow(Registries.MOB_EFFECT)), LivingInvulnerableEffects.Category.HARMFUL_EXCEPT_WHIP_TAG)
                .add(MonsterEntities.DUNGEON_SLIME, MobEffects.POISON)
                .add(MonsterEntities.EATER_OF_SOULS, LibEffects.CONFUSED)
                .add(MonsterEntities.FACE_MONSTER, MobEffects.POISON)
                .add(MonsterEntities.FIRE_IMP, LibEffects.CONFUSED, ModEffects.HELLFIRE)
                // TODO 冰冻僵尸
                .add(MonsterEntities.FUNGI_BULB, MobEffects.POISON, LibEffects.CONFUSED.get())
                .add(MonsterEntities.GIANT_FUNGI_BULB, MobEffects.POISON, LibEffects.CONFUSED.get())
                .add(MonsterEntities.GHOST, ModEffects.ACID_VENOM, ModEffects.FROSTBITE, ModEffects.SHADOWFLAME, LibEffects.CONFUSED, ModEffects.ICHOR, poison, ModEffects.FROST_BURN, ModEffects.HELLFIRE) //TODO 涂油 破晓
                .add(MonsterEntities.WRAITH, new AnyHolderSet<>(provider.lookupOrThrow(Registries.MOB_EFFECT)), LivingInvulnerableEffects.Category.HARMFUL_EXCEPT_WHIP_TAG)
                .add(MonsterEntities.GIANT_SHELLY, LibEffects.CONFUSED)
                .add(MonsterEntities.GIANT_WORM, LibEffects.CONFUSED)
                .add(MonsterEntities.DIGGER, LibEffects.CONFUSED)
                .add(MonsterEntities.WORLD_FEEDER, LibEffects.CONFUSED)
                .add(MonsterEntities.GNOME, LibEffects.CONFUSED)
                .add(MonsterEntities.GRANITE_ELEMENTAL, MobEffects.POISON, LibEffects.CONFUSED.get(), ModEffects.HELLFIRE.get())
                .add(MonsterEntities.GRANITE_GOLEM, MobEffects.POISON, LibEffects.CONFUSED.get(), ModEffects.HELLFIRE.get())
                .add(MonsterEntities.GREEN_SLIME, MobEffects.POISON)
                .add(MonsterEntities.HARPY, MobEffects.POISON)
                .add(MonsterEntities.HELL_BAT, ModEffects.HELLFIRE)
                // TODO 装甲步兵
                .add(MonsterEntities.HOPLITE, MobEffects.POISON)
                .add(MonsterEntities.HORNET, MobEffects.POISON, LibEffects.CONFUSED.get())
                .add(MonsterEntities.ICE_BAT, ModEffects.FROST_BURN, ModEffects.FROSTBITE)
                .add(MonsterEntities.ICE_SLIME, ModEffects.FROST_BURN.get(), ModEffects.FROSTBITE.get(), MobEffects.POISON)
                .add(MonsterEntities.ICE_ELEMENTAL, MobEffects.POISON, LibEffects.CONFUSED.get(), ModEffects.FROST_BURN.get(), ModEffects.FROSTBITE.get())
                .add(MonsterEntities.ICE_GOLEM, MobEffects.POISON, LibEffects.CONFUSED.get(), ModEffects.FROST_BURN.get(), ModEffects.FROSTBITE.get())
                .add(MonsterEntities.ICE_TORTOISE, ModEffects.FROST_BURN.get(), ModEffects.FROSTBITE.get())
                .add(MonsterEntities.ICY_MERMAN, ModEffects.FROST_BURN.get(), ModEffects.FROSTBITE.get())
                .add(MonsterEntities.ILLUMINANT_BAT, MobEffects.POISON)
                .add(MonsterEntities.LAVA_BAT, ModEffects.HELLFIRE)
                .add(MonsterEntities.JUNGLE_SLIME, MobEffects.POISON)
                // TODO 紫胶虫
                .add(MonsterEntities.LAVA_SLIME, MobEffects.POISON)
                .add(MonsterEntities.MAN_EATER, MobEffects.POISON, LibEffects.CONFUSED.get())
                .add(MonsterEntities.METEOR_HEAD, MobEffects.POISON, LibEffects.CONFUSED.get(), ModEffects.HELLFIRE.get())
                .add(MonsterEntities.PINK_SLIME, MobEffects.POISON)
                .add(MonsterEntities.PALADIN, LibEffects.CONFUSED)
                .add(MonsterEntities.PIRANHA, LibEffects.CONFUSED)
                .add(MonsterEntities.PURPLE_SLIME, MobEffects.POISON)
                // TODO 乌鸦
                .add(MonsterEntities.DESERT_SLIME, MobEffects.POISON)
                .add(MonsterEntities.SHARK, LibEffects.CONFUSED)
                // TODO 海蜗牛  骷髅全家桶
                .add(MonsterEntities.SNATCHER, LibEffects.CONFUSED)
                .add(MonsterEntities.SNOW_FLINX, ModEffects.FROST_BURN, ModEffects.FROSTBITE)
                .add(MonsterEntities.SPIKED_SLIME, MobEffects.POISON, ModEffects.SHIMMER.get())
                .add(MonsterEntities.SPIKED_JUNGLE_SLIME, MobEffects.POISON)
                .add(MonsterEntities.SPIKED_ICE_SLIME, MobEffects.POISON, ModEffects.FROST_BURN.get(), ModEffects.FROSTBITE.get())
                .add(MonsterEntities.SPORE_SKELETON, MobEffects.POISON)
                // TODO 乌贼
                .add(MonsterEntities.TIM, MobEffects.POISON, LibEffects.CONFUSED.get())
                .add(MonsterEntities.RUNE_WIZARD, MobEffects.POISON, LibEffects.CONFUSED.get())
                .add(MonsterEntities.TOMB_CRAWLER, LibEffects.CONFUSED)
                // TODO 不死矿工
                .add(MonsterEntities.UNDEAD_VIKING, ModEffects.FROST_BURN.get(), ModEffects.FROSTBITE.get(), MobEffects.POISON)
                .add(MonsterEntities.ARMORED_VIKING, ModEffects.FROST_BURN.get(), ModEffects.FROSTBITE.get(), MobEffects.POISON)
                .add(MonsterEntities.VOODOO_DEMON, LibEffects.CONFUSED, ModEffects.SHADOWFLAME, ModEffects.HELLFIRE)
                // TODO 秃鹰
                .add(MonsterEntities.YELLOW_SLIME, MobEffects.POISON)
                // TODO 愤怒捕手 巨骨舌鱼 黑隐士 嗜血怪 拜月教忠教徒 邪教徒弓箭手 蓝装甲骷髅 骷髅李 混沌精
                .add(MonsterEntities.ANGLER_FISH, LibEffects.CONFUSED)
                .add(MonsterEntities.ARMORED_SKELETON, MobEffects.POISON)
                .add(MonsterEntities.CLINGER, ModEffects.CURSED_INFERNO.get(), LibEffects.CONFUSED.get())
                .add(MonsterEntities.WOODEN_MIMIC, poison_confused_hellfire)
                .add(MonsterEntities.GOLDEN_MIMIC, poison_confused_hellfire)
                .add(MonsterEntities.SHADOW_MIMIC, poison_confused_hellfire)
                .add(MonsterEntities.CORRUPT_MIMIC, poison_confused_hellfire)
                .add(MonsterEntities.JUNGLE_MIMIC, poison_confused_hellfire)
                .add(MonsterEntities.CRIMSON_MIMIC, poison_confused_hellfire)
                .add(MonsterEntities.HALLOWED_MIMIC, poison_confused_hellfire)
                .add(MonsterEntities.ICE_MIMIC, poison, LibEffects.CONFUSED, ModEffects.HELLFIRE, ModEffects.FROST_BURN, ModEffects.FROSTBITE)
                .add(MonsterEntities.CORRUPT_SLIME, MobEffects.POISON)
                .add(MonsterEntities.ARAPAIMA, LibEffects.CONFUSED)
                .add(MonsterEntities.CORRUPTOR, LibEffects.CONFUSED)
                .add(MonsterEntities.CRIMSLIME, MobEffects.POISON)
                .add(MonsterEntities.CHAOS_ELEMENTAL, MobEffects.POISON)
                .add(MonsterEntities.MOSS_HORNET, MobEffects.POISON, LibEffects.CONFUSED.get())
                .add(MonsterEntities.RED_DEVIL, LibEffects.CONFUSED.get(), ModEffects.SHADOWFLAME.get(), ModEffects.HELLFIRE.get())
                .add(MonsterEntities.ROCK_GOLEM, MobEffects.POISON, LibEffects.CONFUSED.get(), ModEffects.HELLFIRE.get())
                /*
                TODO 猩红斧 诅咒锤 跳跳兽 沙漠幽魂 魔教徒 沙虫 附魔剑 恶心浮游怪 巨型诅咒骷髅头 地狱装甲骷髅
                 弹跳杰克南瓜灯 灵液黏黏怪 丛林蜥蜴 火星探测器 蛇发女妖 蛾
                  装甲幻影魔 褴褛邪教徒法师 生锈装甲骷髅 骷髅弓箭手 骷髅突击手 骷髅狙击手 骷髅特警 毒泥
                 */
                .add(MonsterEntities.WYVERN, LibEffects.CONFUSED)
                .add(MonsterEntities.GREEN_DUMPLING_SLIME, MobEffects.POISON)
                .add(MonsterEntities.GOLDEN_SLIME, ModEffects.SHIMMER)
                .add(MonsterEntities.GASTROPOD, LibEffects.CONFUSED, poison, ModEffects.BLEEDING)
                .add(MonsterEntities.HERPLING, LibEffects.CONFUSED)
                .add(MonsterEntities.DERPLING, LibEffects.CONFUSED)
                .add(MonsterEntities.SAND_POACHER, MobEffects.POISON)
                .add(MonsterEntities.LUMINOUS_SLIME, MobEffects.POISON, ModEffects.BLEEDING.get(), ModEffects.BLOOD_BUTCHERED.get())
                .add(MonsterEntities.POSSESSED_ARMOR, poison_confused_hellfire)
                .add(MonsterEntities.SLIMELING, MobEffects.POISON)
                .add(MonsterEntities.SLIMER, MobEffects.POISON)
                .add(MonsterEntities.WINGLESS_SLIMER, MobEffects.POISON)
                /// 泰拉 NPCID.Sets.DebuffImmunitySets 的剩余条目（混乱为主）
                .add(MonsterEntities.ANGRY_DANDELION, LibEffects.CONFUSED)
                .add(MonsterEntities.ANGRY_NIMBUS, MobEffects.POISON, LibEffects.CONFUSED.get())
                .add(MonsterEntities.SAND_SHARK, LibEffects.CONFUSED)
                .add(MonsterEntities.BONE_BITER, LibEffects.CONFUSED)
                .add(MonsterEntities.FLESH_REAVER, LibEffects.CONFUSED)
                .add(MonsterEntities.CRYSTAL_THRESHER, LibEffects.CONFUSED)
                .add(MonsterEntities.GOBLIN_WARLOCK, LibEffects.CONFUSED.get(), ModEffects.SHADOWFLAME.get())
                .add(MonsterEntities.PIRATE_CAPTAIN, LibEffects.CONFUSED)
                .add(MonsterEntities.CORRUPT_GOLDFISH, LibEffects.CONFUSED)
                .add(MonsterEntities.VICIOUS_GOLDFISH, LibEffects.CONFUSED)
                .add(CritterEntities.GOLDFISH, LibEffects.CONFUSED)
                .add(CritterEntities.PENGUIN, LibEffects.CONFUSED)
                .add(CritterEntities.STINKBUG, LibEffects.CONFUSED)
                .add(CritterEntities.BUGGY, LibEffects.CONFUSED)
                .add(CritterEntities.TRUFFLE_WORM, LibEffects.CONFUSED)
                .add(CritterEntities.LIGHTNING_BUG, LibEffects.CONFUSED)
                //boss
                .add(BossEntities.BRAIN_OF_CTHULHU, LibEffects.CONFUSED)
                .add(BossEntities.EATER_OF_WORLDS, LibEffects.CONFUSED, ModEffects.BLEEDING)
//                .add(BossEntities.EATER_OF_WORLDS_SEGMENT, LibEffects.CONFUSED)
                .add(BossEntities.EYE_OF_CTHULHU, LibEffects.CONFUSED)
                .add(BossEntities.KING_SLIME, ModEffects.SHIMMER.get(), LibEffects.CONFUSED.get(), MobEffects.POISON)
                .add(BossEntities.QUEEN_BEE, MobEffects.POISON, LibEffects.CONFUSED.get())
                .add(BossEntities.SKELETRON, LibEffects.CONFUSED.get(), MobEffects.POISON, ModEffects.BLOOD_BUTCHERED.get(), ModEffects.TENTACLE_SPIKES.get())
                .add(BossEntities.SKELETRON_HAND, LibEffects.CONFUSED.get(), MobEffects.POISON)
                .add(BossEntities.DEERCLOPS, MobEffects.POISON, ModEffects.SHIMMER.get(), LibEffects.CONFUSED.get())
                .add(BossEntities.HILL_OF_FLESH, LibEffects.CONFUSED, ModEffects.HELLFIRE)
                .add(BossEntities.WALL_OF_FLESH, LibEffects.CONFUSED, ModEffects.HELLFIRE)
                .add(BossEntities.RETINAZER, LibEffects.CONFUSED, poison, ModEffects.BLEEDING, ModEffects.BLOOD_BUTCHERED, ModEffects.TENTACLE_SPIKES)
                .add(BossEntities.SPAZMATISM, LibEffects.CONFUSED, poison, ModEffects.BLEEDING, ModEffects.BLOOD_BUTCHERED, ModEffects.TENTACLE_SPIKES)
                .add(BossEntities.THE_DESTROYER, LibEffects.CONFUSED, poison, ModEffects.BLEEDING, ModEffects.BLOOD_BUTCHERED, ModEffects.TENTACLE_SPIKES, ModEffects.DRYADS_BANE)
                .add(BossEntities.THE_DESTROYER_PROBE, ModEffects.DRYADS_BANE)
                .add(BossEntities.SKELETRON_PRIME, LibEffects.CONFUSED, poison, ModEffects.BLEEDING, ModEffects.BLOOD_BUTCHERED, ModEffects.TENTACLE_SPIKES)
                .add(BossEntities.SKELETRON_PRIME_PART, LibEffects.CONFUSED, poison, ModEffects.BLEEDING, ModEffects.BLOOD_BUTCHERED, ModEffects.TENTACLE_SPIKES)
                .add(BossEntities.PLANTERA, LibEffects.CONFUSED, poison, ModEffects.BLEEDING, ModEffects.BLOOD_BUTCHERED, ModEffects.TENTACLE_SPIKES)
                .add(BossEntities.PLANTERA_HOOK, LibEffects.CONFUSED, poison, ModEffects.BLEEDING, ModEffects.BLOOD_BUTCHERED, ModEffects.TENTACLE_SPIKES)
                .add(BossEntities.PLANTERA_TENTACLE, LibEffects.CONFUSED, poison, ModEffects.BLEEDING, ModEffects.BLOOD_BUTCHERED, ModEffects.TENTACLE_SPIKES)
                .add(BossEntities.QUEEN_SLIME, ModEffects.SHIMMER.get(), LibEffects.CONFUSED.get(), MobEffects.POISON)
                .add(BossEntities.CRYSTAL_SLIME, ModEffects.SHIMMER.get(), LibEffects.CONFUSED.get(), MobEffects.POISON)
                .add(BossEntities.BOUNCY_SLIME, ModEffects.SHIMMER.get(), LibEffects.CONFUSED.get(), MobEffects.POISON)
                .add(BossEntities.HEAVENLY_SLIME, ModEffects.SHIMMER.get(), LibEffects.CONFUSED.get(), MobEffects.POISON)
                .add(BossEntities.EMPRESS_OF_LIGHT, LibEffects.CONFUSED)
                .add(BossEntities.DUKE_FISHRON, LibEffects.CONFUSED)
                .add(BossEntities.SHARKRON, LibEffects.CONFUSED)
                .add(BossEntities.LUNATIC_CULTIST, ModEffects.DRYADS_BANE)
                .add(BossEntities.LUNATIC_CULTIST_CLONE, ModEffects.DRYADS_BANE)
                .add(BossEntities.PHANTASM_DRAGON, new AnyHolderSet<>(provider.lookupOrThrow(Registries.MOB_EFFECT)), LivingInvulnerableEffects.Category.HARMFUL_EXCEPT_WHIP_TAG)
                .add(BossEntities.ANCIENT_DOOM, LibEffects.CONFUSED.get(), ModEffects.SHIMMER.get())
                .add(BossEntities.ANCIENT_VISION, MobEffects.POISON, ModEffects.HELLFIRE.get(), LibEffects.CONFUSED.get(), ModEffects.CURSED_INFERNO.get(), ModEffects.FROST_BURN.get(), ModEffects.ICHOR.get(), ModEffects.ACID_VENOM.get(), ModEffects.SHADOWFLAME.get(), ModEffects.SHIMMER.get())
                // 本源末影龙无泰拉对应，沿用毁灭者等毕业 Boss 的抗性方案
                .add(BossEntities.PRIME_ENDER_DRAGON, LibEffects.CONFUSED.get(), MobEffects.POISON, ModEffects.BLEEDING.get(), ModEffects.BLOOD_BUTCHERED.get(), ModEffects.TENTACLE_SPIKES.get(), ModEffects.DRYADS_BANE.get())
                .add(BossEntities.PRIME_ENDER_DRAGON_PART, LibEffects.CONFUSED.get(), MobEffects.POISON, ModEffects.BLEEDING.get(), ModEffects.BLOOD_BUTCHERED.get(), ModEffects.TENTACLE_SPIKES.get(), ModEffects.DRYADS_BANE.get())
                //boss servant
                .add(MonsterEntities.VISUAL_NEURON, LibEffects.CONFUSED)
                .add(MonsterEntities.LEECH, LibEffects.CONFUSED)
                .add(BossEntities.SERVANT_OF_CTHULHU, ModEffects.SHIMMER, LibEffects.CONFUSED)
                .add(MonsterEntities.THE_HUNGRY, ModEffects.SHIMMER, LibEffects.CONFUSED)
                .add(MonsterEntities.HILL_HUNGRY, ModEffects.SHIMMER, LibEffects.CONFUSED)
        ;
    }

    public static class Builder extends PortDataMapProvider.Builder<LivingInvulnerableEffects, EntityType<?>> {
        public Builder() {
            super(ModDataMaps.LIVING_INVULNERABLE_EFFECTS);
        }

        public Builder add(Supplier<? extends EntityType<?>> holder, HolderSet<MobEffect> effects, LivingInvulnerableEffects.Category... categories) {
            super.add(Objects.requireNonNull(holder.get().builtInRegistryHolder().getKey()), new LivingInvulnerableEffects(effects, categories), false);
            return this;
        }

        public final Builder add(Supplier<? extends EntityType<?>> holder, MobEffect... effects) {
            HolderSet<MobEffect> set = HolderSet.direct(Arrays.stream(effects).map(ForgeRegistries.MOB_EFFECTS::getDelegateOrThrow).toList());
            super.add(Objects.requireNonNull(holder.get().builtInRegistryHolder().getKey()), new LivingInvulnerableEffects(set), false);
            return this;
        }

        @SafeVarargs
        public final Builder add(Supplier<? extends EntityType<?>> holder, Supplier<? extends MobEffect>... effects) {
            return add(holder, Arrays.stream(effects).map(Supplier::get).toArray(MobEffect[]::new));
        }

        public Builder add(TagKey<EntityType<?>> tagKey, HolderSet<MobEffect> effects, LivingInvulnerableEffects.Category... categories) {
            super.add(tagKey, new LivingInvulnerableEffects(effects, categories), false);
            return this;
        }

        @SafeVarargs
        public final Builder add(TagKey<EntityType<?>> tagKey, Holder<MobEffect>... effects) {
            super.add(tagKey, new LivingInvulnerableEffects(HolderSet.direct(effects)), false);
            return this;
        }
    }
}
