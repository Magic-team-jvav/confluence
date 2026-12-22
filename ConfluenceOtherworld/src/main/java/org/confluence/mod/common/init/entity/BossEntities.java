package org.confluence.mod.common.init.entity;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.entity.boss.*;
import org.confluence.mod.common.entity.model.CrownOfKingSlimeModelEntity;
import org.confluence.mod.common.entity.monster.CreatureAttributeBuilder;
import org.confluence.mod.common.entity.projectile.PrimeVortexProjectile;
import org.confluence.mod.common.entity.projectile.SlimeSpikeEntity;

import static org.confluence.mod.common.entity.monster.CreatureAttributeBuilder.DynamicValue.*;
import static org.confluence.mod.common.init.entity.ModEntities.withAttributes;

public final class BossEntities {
    private BossEntities() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Confluence.MODID);

    // === 困难模式前 ===

    // 史莱姆王及王冠模型。召唤的普通史莱姆沿用 MonsterEntities 中各自的注册。
    public static final DeferredHolder<EntityType<?>, EntityType<KingSlime>> KING_SLIME = withAttributes(registerEntity("king_slime", "史莱姆王", EntityType.Builder.of(KingSlime::new, MobCategory.MONSTER).sized(3.0F, 3.0F).clientTrackingRange(10)),
            () -> CreatureAttributeBuilder.boss().maxHealth(728).armor(5).armorToughness(2).attackDamage(17).followRange(100).attackKnockback(2.2)
                    .state(KingSlime.CombatPhase.NORMAL, state -> state
                            .chargeSpeed(byDifficulty(1.1F, 1.35F, 1.55F, 1.8F)))
                    .bossBalance(new KingSlime.Balance(60, 24, 10, 3, 4))
                    .build());

    public static final DeferredHolder<EntityType<?>, EntityType<CrownOfKingSlimeModelEntity>> CROWN_OF_KING_SLIME_MODEL = registerEntity("crown_of_king_slime_model", "史莱姆王王冠模型", EntityType.Builder.<CrownOfKingSlimeModelEntity>of(CrownOfKingSlimeModelEntity::new, MobCategory.MISC).sized(0.0F, 0.0F).clientTrackingRange(10));

    // 克苏鲁之眼及克苏鲁之仆。
    public static final DeferredHolder<EntityType<?>, EntityType<EyeOfCthulhu>> EYE_OF_CTHULHU = withAttributes(registerEntityWithEnglishName("eye_of_cthulhu", "克苏鲁之眼", "Eye of Cthulhu", EntityType.Builder.of(EyeOfCthulhu::new, MobCategory.MONSTER).sized(2.6F, 2.6F).clientTrackingRange(10)),
            () -> CreatureAttributeBuilder.boss().maxHealth(947).armor(6).armorToughness(2).attackDamage(8).followRange(300).attackKnockback(2)
                    .state(EyeOfCthulhu.DefenseState.WOUNDED, state -> state.attackDamage(2))
                    .state(EyeOfCthulhu.DefenseState.CRITICAL, state -> state.attackDamage(4))
                    .state(EyeOfCthulhu.CombatState.IDLE, state -> state
                            .multiply(Attributes.ATTACK_DAMAGE, when(mob -> ((EyeOfCthulhu) mob).getCombatStage() == 2, belowHealth(0.04F, 11, 10), value(8)).divide(8))
                            .attribute(Attributes.ARMOR, when(mob -> ((EyeOfCthulhu) mob).getCombatStage() == 2, value(0), value(mob -> mob.getAttribute(Attributes.ARMOR).getBaseValue())))
                            .attribute(Attributes.ARMOR_TOUGHNESS, when(mob -> ((EyeOfCthulhu) mob).getCombatStage() == 2, 0, 2)))
                    .state(EyeOfCthulhu.CombatState.STARING, state -> state
                            .multiply(Attributes.ATTACK_DAMAGE, when(mob -> ((EyeOfCthulhu) mob).getCombatStage() == 2, belowHealth(0.04F, 11, 10), value(8)).divide(8))
                            .attribute(Attributes.ARMOR, when(mob -> ((EyeOfCthulhu) mob).getCombatStage() == 2, value(0), value(mob -> mob.getAttribute(Attributes.ARMOR).getBaseValue())))
                            .attribute(Attributes.ARMOR_TOUGHNESS, when(mob -> ((EyeOfCthulhu) mob).getCombatStage() == 2, 0, 2)))
                    .state(EyeOfCthulhu.CombatState.DASH_WINDUP, state -> state
                            .multiply(Attributes.ATTACK_DAMAGE, when(mob -> ((EyeOfCthulhu) mob).getCombatStage() == 2, belowHealth(0.04F, 11, 10), value(8)).divide(8))
                            .attribute(Attributes.ARMOR, when(mob -> ((EyeOfCthulhu) mob).getCombatStage() == 2, value(0), value(mob -> mob.getAttribute(Attributes.ARMOR).getBaseValue())))
                            .attribute(Attributes.ARMOR_TOUGHNESS, when(mob -> ((EyeOfCthulhu) mob).getCombatStage() == 2, 0, 2)))
                    .state(EyeOfCthulhu.CombatState.DASHING, state -> state
                            .multiply(Attributes.ATTACK_DAMAGE, when(mob -> ((EyeOfCthulhu) mob).getCombatStage() == 2, belowHealth(0.04F, 11, 10), value(8)).divide(8).scale(1.5))
                            .attribute(Attributes.ARMOR, when(mob -> ((EyeOfCthulhu) mob).getCombatStage() == 2, value(0), value(mob -> mob.getAttribute(Attributes.ARMOR).getBaseValue())))
                            .attribute(Attributes.ARMOR_TOUGHNESS, when(mob -> ((EyeOfCthulhu) mob).getCombatStage() == 2, 0, 2)))
                    .state(EyeOfCthulhu.CombatState.TRANSFORMING, state -> state.armor(0).attribute(Attributes.ARMOR_TOUGHNESS, 0))
                    .state(EyeOfCthulhu.CombatState.LEAVING, state -> state
                            .multiply(Attributes.ATTACK_DAMAGE, when(mob -> ((EyeOfCthulhu) mob).getCombatStage() == 2, belowHealth(0.04F, 11, 10), value(8)).divide(8))
                            .attribute(Attributes.ARMOR, when(mob -> ((EyeOfCthulhu) mob).getCombatStage() == 2, value(0), value(mob -> mob.getAttribute(Attributes.ARMOR).getBaseValue())))
                            .attribute(Attributes.ARMOR_TOUGHNESS, when(mob -> ((EyeOfCthulhu) mob).getCombatStage() == 2, 0, 2)))
                    .bossBalance(new EyeOfCthulhu.Balance(100, 16, 18, 40, 12, 20, 3, 20, 1.00, 1.50, 2.25))
                    .build());

    public static final DeferredHolder<EntityType<?>, EntityType<ServantOfCthulhu>> SERVANT_OF_CTHULHU = withAttributes(registerEntityWithEnglishName("servant_of_cthulhu", "克苏鲁之仆", "Servant of Cthulhu", EntityType.Builder.of(ServantOfCthulhu::new, MobCategory.MONSTER).sized(1.1F, 1.1F).clientTrackingRange(10)),
            () -> CreatureAttributeBuilder.boss().maxHealth(4).armor(0).armorToughness(0).attackDamage(7).followRange(30).attackKnockback(0.5).knockbackResistance(0.3).movementSpeed(0.25)
                    .bossBalance(new ServantOfCthulhu.Balance(52, 25, 0.28D, 0.78D))
                    .build());

    // 腐化地区的世界吞噬者及其体节。
    public static final DeferredHolder<EntityType<?>, EntityType<EaterOfWorlds>> EATER_OF_WORLDS = withAttributes(registerEntityWithEnglishName("eater_of_worlds", "世界吞噬怪", "Eater of Worlds", EntityType.Builder.of(EaterOfWorlds::new, MobCategory.MONSTER).sized(3.0F, 2.0F).clientTrackingRange(24).updateInterval(1)),
            () -> CreatureAttributeBuilder.boss().maxHealth(55).armor(2).armorToughness(0).attackDamage(13).followRange(300)
                    .state(EaterOfWorlds.BodySection.TAIL, state -> state.attackDamage(5).armor(5).attribute(Attributes.ARMOR_TOUGHNESS, 2))
                    .projectile(ModEntities.VILE_SPIT_PROJECTILE, projectile -> projectile.damage(5).speed(1.0).inaccuracy(0))
                    .bossBalance(new EaterOfWorlds.Balance(26, 20, 10, 24, 0.50, 0.25, 1.08, 15.0, 300.0))
                    .build());

    public static final DeferredHolder<EntityType<?>, EntityType<BossWormPart>> EATER_OF_WORLDS_SEGMENT = withAttributes(registerEntity("boss_worm_segment", "世界吞噬者体节", EntityType.Builder.of(BossWormPart::new, MobCategory.MONSTER).sized(2.0F, 2.0F).clientTrackingRange(32).updateInterval(1).noSave()),
            () -> CreatureAttributeBuilder.boss().maxHealth(55).armor(3).armorToughness(1).attackDamage(6).followRange(300).build());

    // 猩红地区的克苏鲁之脑及幻象。视神经元见 MonsterEntities.VISUAL_NEURON。
    public static final DeferredHolder<EntityType<?>, EntityType<BrainOfCthulhu>> BRAIN_OF_CTHULHU = withAttributes(registerEntityWithEnglishName("brain_of_cthulhu", "克苏鲁之脑", "Brain of Cthulhu", EntityType.Builder.of(BrainOfCthulhu::new, MobCategory.MONSTER).sized(4.0F, 4.0F).clientTrackingRange(10).updateInterval(1)),
            () -> CreatureAttributeBuilder.boss().maxHealth(553).armor(7).armorToughness(2).attackDamage(15).followRange(300).attackKnockback(2.5)
                    .bossBalance(new BrainOfCthulhu.Balance(20, 60, 2, 0.55, 1.0, 0.25, 24, 10))
                    .build());

    public static final DeferredHolder<EntityType<?>, EntityType<BrainFake>> BRAIN_FAKE = registerEntity("brain_fake", "克苏鲁之脑幻象", EntityType.Builder.of(BrainFake::new, MobCategory.MISC).sized(4.0F, 4.0F).clientTrackingRange(10).updateInterval(1).noSave());

    // 蜂王。召唤的小黄蜂见 MonsterEntities.LITTLE_HORNET。
    public static final DeferredHolder<EntityType<?>, EntityType<QueenBee>> QUEEN_BEE = withAttributes(registerEntity("queen_bee", "蜂王", EntityType.Builder.of(QueenBee::new, MobCategory.MONSTER).sized(2.5F, 3.0F).clientTrackingRange(10)),
            () -> CreatureAttributeBuilder.boss().maxHealth(1238).armor(4).armorToughness(1).attackDamage(15).followRange(300).attackKnockback(2)
                    .state(QueenBee.CombatState.IDLE, state -> state.duration(8))
                    .state(QueenBee.CombatState.SUMMONING_BEES, state -> state.duration(60).moveSpeed(value(mob -> ((QueenBee) mob).enrageStrength()).scale(0.5).add(1)))
                    .state(QueenBee.CombatState.SUMMONING_STINGERS, state -> state.duration(belowHealth(0.3F, 50, 60).asInt()).moveSpeed(1.0))
                    .state(QueenBee.CombatState.PRE_DASH_IDLE, state -> state.duration(45).moveSpeed(value(mob -> ((QueenBee) mob).enrageStrength()).scale(0.5).add(1).scale(1.2)))
                    .state(QueenBee.CombatState.PRE_DASH, state -> state.duration(value(15).subtract(value(mob -> ((QueenBee) mob).enrageStrength()).scale(3).floor()).atLeast(5).asInt()))
                    .state(QueenBee.CombatState.DASHING, state -> state
                            .duration(24)
                            .chargeSpeed(value(mob -> ((QueenBee) mob).enrageStrength()).scale(0.25).add(1).scale(1.65))
                            .attackCount(mob -> ((QueenBee) mob).getDashCount()))
                    .state(QueenBee.Temperament.CALM, state -> state
                            .armor(4, 9, healthLoss().expertOnly(0))
                            .armorToughness(1, 4, healthLoss().expertOnly(0))
                            .attackInterval(value(10).subtract(value(mob -> ((QueenBee) mob).enrageStrength()).scale(2).floor())
                                    .subtract(healthLoss().expertOnly(0).scale(3).floor()).atLeast(2).asInt()))
                    .state(QueenBee.Temperament.ENRAGED, state -> state
                            .armor(4, 9, healthLoss().expertOnly(0))
                            .armorToughness(1, 4, healthLoss().expertOnly(0))
                            .attackInterval(value(10).subtract(value(mob -> ((QueenBee) mob).enrageStrength()).scale(2).floor())
                                    .subtract(healthLoss().expertOnly(0).scale(3).floor()).atLeast(2).asInt()))
                    .projectile(ModEntities.HORNET_STINGER, projectile -> projectile.damage(12).speed(1).inaccuracy(5).lifetime(100))
                    .bossBalance(new QueenBee.Balance(11.0, 10.0, 10))
                    .build());

    // 独眼巨鹿。这里登记冰刺、冰柱和暗影手的攻击参数。
    public static final DeferredHolder<EntityType<?>, EntityType<DeerClops>> DEERCLOPS = withAttributes(registerEntity("deerclops", "独眼巨鹿", EntityType.Builder.of(DeerClops::new, MobCategory.MONSTER).sized(3.0F, 7.0F).clientTrackingRange(10)),
            () -> CreatureAttributeBuilder.boss().maxHealth(3094).armor(5).armorToughness(2).attackDamage(11).followRange(300).movementSpeed(0.4)
                    .state(DeerClops.CombatState.ATTACK, state -> state.windupTicks(12).duration(15).attackInterval(30))
                    .projectile(ModEntities.THROWN_ICE_PROJECTILE, projectile -> projectile.damage(19))
                    .projectile(ModEntities.SHADOW_HAND, projectile -> projectile.damage(11))
                    .projectile(ModEntities.ICE_PILLAR, projectile -> projectile.damage(14))
                    .bossBalance(new DeerClops.Balance(12, 240, 50.0, 240, 13.333F, 5, 20, 0.3))
                    .build());

    // 地牢的骷髅王、手部和地牢守卫。
    public static final DeferredHolder<EntityType<?>, EntityType<Skeletron>> SKELETRON = withAttributes(registerEntity("skeletron", "骷髅王", EntityType.Builder.of(Skeletron::new, MobCategory.MONSTER).sized(2.3F, 2.3F).clientTrackingRange(10)),
            () -> CreatureAttributeBuilder.boss().maxHealth(2288).armor(5).armorToughness(2).attackDamage(19).followRange(300)
                    .state(Skeletron.CombatState.FLOATING, state -> state
                            .armor(5, 11, value(mob -> ((Skeletron) mob).getRemainingHandCount()).expertOnly(0))
                            .armorToughness(2, 5, value(mob -> ((Skeletron) mob).getRemainingHandCount()).expertOnly(0))
                            .duration(value(mob -> ((Skeletron) mob).getRemainingHandCount()).scale(90).add(87).asInt()))
                    .state(Skeletron.CombatState.SPINNING, state -> state
                            .armor(0, 11.25, value(mob -> ((Skeletron) mob).getRemainingHandCount()).expertOnly(0))
                            .armorToughness(0, 5, value(mob -> ((Skeletron) mob).getRemainingHandCount()).expertOnly(0))
                            .attribute(Attributes.ATTACK_DAMAGE, value(24).expertOnly(19))
                            .duration(133))
                    .state(Skeletron.CombatState.ENRAGED, state -> state.attackDamage(9999).armor(9999))
                    .projectile(ModEntities.SKELETRON_SKULL, projectile -> projectile.damage(18).speed(0.001).lifetime(100))
                    .bossBalance(new Skeletron.Balance(26, 0.27, 0.36, 1.15, 1.4))
                    .build());

    public static final DeferredHolder<EntityType<?>, EntityType<SkeletronHand>> SKELETRON_HAND = withAttributes(registerEntity("skeletron_hand", "骷髅王之手", EntityType.Builder.of(SkeletronHand::new, MobCategory.MONSTER).sized(2.0F, 2.0F).clientTrackingRange(10).updateInterval(1).noSave()),
            () -> CreatureAttributeBuilder.boss().maxHealth(406).armor(7).armorToughness(2).attackDamage(12).followRange(300)
                    .bossBalance(new SkeletronHand.Balance(45, 30, 16, 18.0, 1.0, 1.2))
                    .build());

    public static final DeferredHolder<EntityType<?>, EntityType<DungeonGuardian>> DUNGEON_GUARDIAN = withAttributes(registerEntity("dungeon_guardian", "地牢守卫", EntityType.Builder.of(DungeonGuardian::new, MobCategory.MONSTER).sized(2.5F, 2.5F).clientTrackingRange(10).noSave()),
            () -> CreatureAttributeBuilder.boss().maxHealth(9999).armor(9999).attackDamage(9999).followRange(100)
                    .bossBalance(new DungeonGuardian.Balance(0.80))
                    .build());

    // === 困难模式入口 ===

    // 血肉墙。饿鬼、血蛭和火焰小鬼的实体定义在 MonsterEntities。
    public static final DeferredHolder<EntityType<?>, EntityType<WallOfFlesh>> WALL_OF_FLESH = withAttributes(registerEntityWithEnglishName("wall_of_flesh", "血肉墙", "Wall of Flesh", EntityType.Builder.of(WallOfFlesh::new, MobCategory.MONSTER).sized(8.0F, 8.0F).clientTrackingRange(48)),
            () -> CreatureAttributeBuilder.boss().maxHealth(2912).armor(9).armorToughness(3).attackDamage(39).followRange(120).movementSpeed(0.125)
                    .state(WallOfFlesh.BodySection.EYE, state -> state.armor(3).attribute(Attributes.ARMOR_TOUGHNESS, 1))
                    .state(WallOfFlesh.CombatState.WOUNDED, state -> state.multiply(Attributes.MOVEMENT_SPEED, 1.45))
                    .projectile(ModEntities.WALL_OF_FLESH_LASER, projectile -> projectile.damage(12))
                    .bossBalance(new WallOfFlesh.Balance(60, 4, 1200, 2, 4, 0.4F))
                    .build());

    // 血肉山也可开启困难模式。血肉山饿鬼、血肉史莱姆和血蛭见 MonsterEntities。
    public static final DeferredHolder<EntityType<?>, EntityType<HillOfFlesh>> HILL_OF_FLESH = withAttributes(registerEntity("hill_of_flesh", "血肉山", EntityType.Builder.of(HillOfFlesh::new, MobCategory.MONSTER).sized(10.0F, 10.0F).clientTrackingRange(10)),
            () -> CreatureAttributeBuilder.boss().maxHealth(3824).armor(3).attackDamage(1).followRange(75).armorToughness(1)
                    .state(HillOfFlesh.DamageZone.ATTACHED, state -> state.attackDamage(10))
                    .state(HillOfFlesh.DamageZone.INNER, state -> state.attackDamage(40))
                    .state(HillOfFlesh.DamageZone.OUTER, state -> state.attackDamage(40))
                    .projectile(ModEntities.HILL_FIRE_BOUND, projectile -> projectile.damage(10))
                    .projectile(ModEntities.HILL_LAVA_PILLAR, projectile -> projectile.damage(17))
                    .bossBalance(new HillOfFlesh.Balance(32, 300, 300, 100, 4))
                    .build());

    // === 困难模式 ===

    // 史莱姆皇后、三种仆从和凝胶弹幕。
    public static final DeferredHolder<EntityType<?>, EntityType<QueenSlime>> QUEEN_SLIME = withAttributes(registerEntity("queen_slime", "史莱姆皇后", EntityType.Builder.of(QueenSlime::new, MobCategory.MONSTER).sized(6.0F, 6.0F).clientTrackingRange(10)),
            () -> CreatureAttributeBuilder.boss().maxHealth(7488).armor(12).armorToughness(6).attackDamage(32).followRange(128)
                    .bossBalance(new QueenSlime.Balance(0.5F, 0.015F, 0.02F, 2, 16.0, 2.25, 2.625, 42, 100))
                    .projectile(BossEntities.ROYAL_GEL, projectile -> projectile.damage(32))
                    .build());

    public static final DeferredHolder<EntityType<?>, EntityType<QueenSlimeMinion>> CRYSTAL_SLIME = withAttributes(registerEntity("crystal_slime", "水晶史莱姆", EntityType.Builder.of(QueenSlimeMinion::new, MobCategory.MONSTER).sized(1.04F, 1.04F).clientTrackingRange(10)),
            () -> CreatureAttributeBuilder.slime().maxHealth(59).armor(16).armorToughness(7).attackDamage(21).followRange(160)
                    .state(QueenSlimeMinion.Attack.CRYSTAL_VOLLEY, state -> state.attackCount(3))
                    .projectile(BossEntities.CRYSTAL_SPIKE, projectile -> projectile.damage(18))
                    .bossBalance(new QueenSlimeMinion.GroundBalance(64, 64, 0.9, 0.58, 10, 34, 18))
                    .build());

    public static final DeferredHolder<EntityType<?>, EntityType<QueenSlimeMinion>> BOUNCY_SLIME = withAttributes(registerEntity("bouncy_slime", "弹力史莱姆", EntityType.Builder.of(QueenSlimeMinion::new, MobCategory.MONSTER).sized(1.04F, 1.04F).clientTrackingRange(10)),
            () -> CreatureAttributeBuilder.slime().maxHealth(59).armor(16).armorToughness(7).attackDamage(21).followRange(160)
                    .projectile(BossEntities.BOUNCY_GEL, projectile -> projectile.damage(18).speed(1.25))
                    .bossBalance(new QueenSlimeMinion.GroundBalance(64, 64, 0.9, 0.58, 10, 28, 20))
                    .build());

    public static final DeferredHolder<EntityType<?>, EntityType<QueenSlimeMinion>> HEAVENLY_SLIME = withAttributes(registerEntity("heavenly_slime", "飞翔史莱姆", EntityType.Builder.of(QueenSlimeMinion::new, MobCategory.MONSTER).sized(1.04F, 1.04F).clientTrackingRange(10)),
            () -> CreatureAttributeBuilder.slime().maxHealth(47).armor(14).armorToughness(6).attackDamage(26).followRange(160)
                    .bossBalance(new QueenSlimeMinion.FlyingBalance(1.15, 4, 8))
                    .build());

    public static final DeferredHolder<EntityType<?>, EntityType<RoyalGel>> ROYAL_GEL = registerEntity("royal_gel", "皇家凝胶", EntityType.Builder.of(RoyalGel::new, MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(12).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<SlimeSpikeEntity>> CRYSTAL_SPIKE = registerEntity("crystal_spike", "水晶尖刺", EntityType.Builder.of(SlimeSpikeEntity::new, MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(12).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<RoyalGel>> BOUNCY_GEL = registerEntity("bouncy_gel", "弹力凝胶", EntityType.Builder.of(RoyalGel::new, MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(12).updateInterval(1));

    // 双子魔眼的激光眼和魔焰眼按各自的实体定义调整。
    public static final DeferredHolder<EntityType<?>, EntityType<Retinazer>> RETINAZER = withAttributes(registerEntity("retinazer", "激光眼", EntityType.Builder.of(Retinazer::new, MobCategory.MONSTER).sized(2.6F, 2.6F).clientTrackingRange(16).updateInterval(1)),
            () -> CreatureAttributeBuilder.boss().maxHealth(7800).armor(5).armorToughness(2).attackDamage(20).followRange(300).movementSpeed(0.3).flyingSpeed(0.6)
                    .state(AbstractTwinEye.Form.TRANSFORMED, state -> state.armor(9).attackDamage(30).attribute(Attributes.ARMOR_TOUGHNESS, 4))
                    .projectile(ModEntities.RETINAZER_LASER, projectile -> projectile.damage(when(mob -> ((Retinazer) mob).isTransformed(), 18, 20)))
                    .bossBalance(new Retinazer.Balance(1.25, 18, 4, 10, 100, 1.5F, 1.8, 2.4))
                    .build());

    public static final DeferredHolder<EntityType<?>, EntityType<Spazmatism>> SPAZMATISM = withAttributes(registerEntity("spazmatism", "魔焰眼", EntityType.Builder.of(Spazmatism::new, MobCategory.MONSTER).sized(2.6F, 2.6F).clientTrackingRange(16).updateInterval(1)),
            () -> CreatureAttributeBuilder.boss().maxHealth(8970).armor(5).armorToughness(2).attackDamage(23).followRange(300).movementSpeed(0.3).flyingSpeed(0.6)
                    .state(AbstractTwinEye.Form.TRANSFORMED, state -> state.armor(13).attackDamage(34).attribute(Attributes.ARMOR_TOUGHNESS, 5))
                    .projectile(ModEntities.SPAZMATISM_FLAME, projectile -> projectile.damage(when(mob -> ((Spazmatism) mob).isTransformed(), 29, 23)))
                    .bossBalance(new Spazmatism.Balance(0.8, 0.69, 18, 1.1F, 12.0, 0.35, 2.65, 2.4, 3.4))
                    .build());

    // 毁灭者、体节状态和探测器。
    public static final DeferredHolder<EntityType<?>, EntityType<TheDestroyer>> THE_DESTROYER = withAttributes(registerEntity("the_destroyer", "毁灭者", EntityType.Builder.of(TheDestroyer::new, MobCategory.MONSTER).sized(TheDestroyer.BODY_WIDTH * TheDestroyer.HITBOX_SCALE, TheDestroyer.BODY_HEIGHT * TheDestroyer.HITBOX_SCALE).clientTrackingRange(32).updateInterval(1)),
            () -> CreatureAttributeBuilder.boss().maxHealth(31200).armor(0).armorToughness(0).attackDamage(73).followRange(300)
                    .state(TheDestroyer.BodySection.BODY, state -> state.attackDamage(25).armor(14).attribute(Attributes.ARMOR_TOUGHNESS, 6))
                    .state(TheDestroyer.BodySection.TAIL, state -> state.attackDamage(18).armor(16).attribute(Attributes.ARMOR_TOUGHNESS, 7))
                    .projectile(ModEntities.DESTROYER_LASER, projectile -> projectile.damage(19))
                    .bossBalance(new TheDestroyer.Balance(
                            100, 0.6, 10.0, 1.2, 1.6, 180, 5, 200, 3.2, 240, 2.4, 0.25F, 1.0F / 3.0F, 0.5F, 2.0F / 3.0F
                    ))
                    .build());

    public static final DeferredHolder<EntityType<?>, EntityType<TheDestroyerProbe>> THE_DESTROYER_PROBE = withAttributes(registerEntity("the_destroyer_probe", "毁灭者探测器", EntityType.Builder.of(TheDestroyerProbe::new, MobCategory.MONSTER).sized(2.0F, 2.0F).eyeHeight(1.0F).clientTrackingRange(10)),
            () -> CreatureAttributeBuilder.boss().maxHealth(78).armor(9).armorToughness(4).attackDamage(21).followRange(64)
                    .projectile(ModEntities.DESTROYER_LASER, projectile -> projectile.damage(23))
                    .bossBalance(new TheDestroyerProbe.Balance(1.125, 40, 64.0, 2.2F))
                    .build());

    // 机械骷髅王及四种机械臂的角色属性。
    public static final DeferredHolder<EntityType<?>, EntityType<SkeletronPrime>> SKELETRON_PRIME = withAttributes(registerEntity("skeletron_prime", "机械骷髅王", EntityType.Builder.of(SkeletronPrime::new, MobCategory.MONSTER).sized(4.8F, 4.8F).clientTrackingRange(10)),
            () -> CreatureAttributeBuilder.boss().maxHealth(10920).armor(11).armorToughness(4).attackDamage(21).followRange(300)
                    .state(SkeletronPrime.CombatState.HOVERING, state -> state.duration(200))
                    .state(SkeletronPrime.CombatState.SPINNING, state -> state.attackDamage(42).armor(22).attribute(Attributes.ARMOR_TOUGHNESS, 8).duration(133).chargeSpeed(0.8).attackInterval(20))
                    .state(SkeletronPrime.CombatState.ENRAGED, state -> state.attackDamage(9999).armor(9999).chargeSpeed(2.0).attackInterval(20))
                    .projectile(ModEntities.PRIME_LASER, projectile -> projectile.damage(26).speed(1.55).lifetime(80))
                    .projectile(ModEntities.PRIME_CANNONBALL, projectile -> projectile.damage(42).speed(0.72).inaccuracy(0.03).lifetime(80))
                    .bossBalance(new SkeletronPrime.Balance(
                            0.6, 0.5F, 3, 2, 2, 40, 200, 100, 1.0, 1.6, 2.4, 24, 40, 2.15,
                            new PrimeVortexProjectile.ArmVortex(
                                    new PrimeVortexProjectile.Vortex(3.3F, 0.8, 16, 22, 8, 100, 16, 0.112, 0.8F),
                                    new PrimeVortexProjectile.VortexAttack(0.48, 28, 4),
                                    new PrimeVortexProjectile.Damage(23, 10, 2.4, 36, 4),
                                    new PrimeVortexProjectile.Collapse(10, 21, 9, 4, 16)
                            ),
                            new PrimeVortexProjectile.Singularity(
                                    new PrimeVortexProjectile.Vortex(6.6F, 0.65, 26, 42, 10, 200, 32, 0.14, 1.0F),
                                    new PrimeVortexProjectile.SingularityPull(90, 1.35, 0.48, 0.34, 0.72),
                                    new PrimeVortexProjectile.Damage(32, 20, 4.8, 56, 8),
                                    new PrimeVortexProjectile.Collapse(20, 40, 16, 6, 30)
                            )
                    ))
                    .build());

    public static final DeferredHolder<EntityType<?>, EntityType<SkeletronPrimeArm>> SKELETRON_PRIME_PART = withAttributes(registerEntity("skeletron_prime_arm", "机械骷髅王机械臂", EntityType.Builder.of(SkeletronPrimeArm::new, MobCategory.MONSTER).sized(2.6F, 2.6F).clientTrackingRange(10).updateInterval(1).noSave()),
            () -> CreatureAttributeBuilder.boss().maxHealth(3510).armor(16).armorToughness(6).attackDamage(23).followRange(64)
                    .state(SkeletronPrimeArm.ArmRole.LASER, state -> state.attribute(Attributes.MAX_HEALTH, 2340).attackDamage(13).armor(9).attribute(Attributes.ARMOR_TOUGHNESS, 4))
                    .state(SkeletronPrimeArm.ArmRole.SAW, state -> state.attribute(Attributes.MAX_HEALTH, 3510).attackDamage(25).armor(18).attribute(Attributes.ARMOR_TOUGHNESS, 7))
                    .state(SkeletronPrimeArm.ArmRole.VICE, state -> state.attribute(Attributes.MAX_HEALTH, 3510).attackDamage(23).armor(16).attribute(Attributes.ARMOR_TOUGHNESS, 6))
                    .state(SkeletronPrimeArm.ArmRole.CANNON, state -> state.attribute(Attributes.MAX_HEALTH, 2730).attackDamage(14).armor(11).attribute(Attributes.ARMOR_TOUGHNESS, 4))
                    .bossBalance(new SkeletronPrimeArm.Balance(
                            32, 35, 42, 32, 60, 16, 100, 0.78,
                            1.18, 105, 10, 60, 12
                    ))
                    .build());

    // 世纪之花、花钩和触手。
    public static final DeferredHolder<EntityType<?>, EntityType<Plantera>> PLANTERA = withAttributes(registerEntity("plantera", "世纪之花", EntityType.Builder.of(Plantera::new, MobCategory.MONSTER).sized(4.0F * Plantera.MODEL_SCALE, 4.0F * Plantera.MODEL_SCALE).clientTrackingRange(10)),
            () -> CreatureAttributeBuilder.boss().maxHealth(10920).armor(17).armorToughness(7).attackDamage(26).knockbackResistance(1).followRange(300)
                    .state(Plantera.Temperament.CALM, state -> state
                            .attribute(Attributes.ATTACK_DAMAGE, when(mob -> ((Plantera) mob).getPhase() == 0, 26, 37))
                            .attribute(Attributes.ARMOR, when(mob -> ((Plantera) mob).getPhase() == 0, 17, 5))
                            .attribute(Attributes.ARMOR_TOUGHNESS, when(mob -> ((Plantera) mob).getPhase() == 0, 7, 2))
                            .moveSpeed(when(mob -> ((Plantera) mob).getPhase() == 0, 0.195, 0.39)))
                    .state(Plantera.Temperament.ENRAGED, state -> state
                            .attribute(Attributes.ATTACK_DAMAGE, when(mob -> ((Plantera) mob).getPhase() == 0, 52, 73))
                            .attribute(Attributes.ARMOR, when(mob -> ((Plantera) mob).getPhase() == 0, 33, 18))
                            .attribute(Attributes.ARMOR_TOUGHNESS, 8)
                            .moveSpeed(when(mob -> ((Plantera) mob).getPhase() == 0, 0.624, 0.819)))
                    .bossBalance(new Plantera.Balance(
                            100, 0.8F, 1.1, 0.85, 20, 3600, 1.25, 12.0, 6, 5.6, 0.1F, 60, 0.5F, 0.25F, 1.4, 0.35F,
                            0.50F, 0.75F, 0.10F, 0.30F, 0.50F
                    ))
                    .build());

    public static final DeferredHolder<EntityType<?>, EntityType<PlanteraHook>> PLANTERA_HOOK = withAttributes(registerEntity("plantera_hook", "世纪之花钩", EntityType.Builder.of(PlanteraHook::new, MobCategory.MONSTER).sized(1.25F * Plantera.MODEL_SCALE, 1.25F * Plantera.MODEL_SCALE).clientTrackingRange(10).updateInterval(1).noSave()),
            () -> CreatureAttributeBuilder.boss().maxHealth(2080).armor(11).armorToughness(4).armorPenetration(10).attackDamage(32).knockbackResistance(0.1).followRange(64)
                    .bossBalance(new PlanteraHook.Balance(20, 80))
                    .build());

    public static final DeferredHolder<EntityType<?>, EntityType<PlanteraTentacle>> PLANTERA_TENTACLE = withAttributes(registerEntity("plantera_tentacle", "世纪之花触手", EntityType.Builder.of(PlanteraTentacle::new, MobCategory.MONSTER).sized(1.5F * Plantera.MODEL_SCALE, 1.5F * Plantera.MODEL_SCALE).clientTrackingRange(10).updateInterval(1).noSave()),
            () -> CreatureAttributeBuilder.boss().maxHealth(520).armor(9).armorToughness(4).armorPenetration(11).attackDamage(36).knockbackResistance(0.1).followRange(64)
                    .bossBalance(new PlanteraTentacle.Balance(300, 9.0, 24.0, 20))
                    .build());

    // 光之女皇和棱光弹幕。
    public static final DeferredHolder<EntityType<?>, EntityType<EmpressOfLight>> EMPRESS_OF_LIGHT = withAttributes(registerEntity("empress_of_light", "光之女皇", EntityType.Builder.of(EmpressOfLight::new, MobCategory.MONSTER).sized(2.2F, 5.2F).clientTrackingRange(16).updateInterval(1)),
            () -> CreatureAttributeBuilder.boss().maxHealth(25480).armor(23).armorToughness(8).armorPenetration(8).attackDamage(28).followRange(48).knockbackResistance(1)
                    .state(EmpressOfLight.Move.CHANGE, state -> state.attribute(Attributes.ARMOR, 27))
                    .state(EmpressOfLight.Move.DASH, state -> state.attackDamage(42))
                    .state(EmpressOfLightProjectile.Kind.BOLT, state -> state.attackDamage(24))
                    .state(EmpressOfLightProjectile.Kind.LANCE, state -> state.attackDamage(28))
                    .state(EmpressOfLightProjectile.Kind.SUN, state -> state.attackDamage(32))
                    .state(EmpressOfLightProjectile.Kind.RAINBOW, state -> state.attackDamage(26))
                    .build());

    public static final DeferredHolder<EntityType<?>, EntityType<EmpressOfLightProjectile>> EMPRESS_OF_LIGHT_PROJECTILE = registerEntity("empress_of_light_projectile", "女皇棱光", EntityType.Builder.of(EmpressOfLightProjectile::new, MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(12).updateInterval(1).noSave());

    // 猪龙鱼公爵、鲨鱼龙和海洋弹幕。
    public static final DeferredHolder<EntityType<?>, EntityType<DukeFishron>> DUKE_FISHRON = withAttributes(registerEntity("duke_fishron", "猪龙鱼公爵", EntityType.Builder.of(DukeFishron::new, MobCategory.MONSTER).sized(3.2F, 3.4F).clientTrackingRange(16).updateInterval(1)),
            () -> CreatureAttributeBuilder.boss().maxHealth(20280).armor(23).armorToughness(8).armorPenetration(11).attackDamage(37).followRange(96).knockbackResistance(1)
                    .state(DukeFishron.Temperament.ENRAGED, state -> state.attribute(Attributes.ATTACK_DAMAGE, 73).attribute(Attributes.ARMOR, 45))
                    .bossBalance(new DukeFishron.Balance(
                            0.50F, 0.15F, 2.15, 3.35, 3, 5, 12, 5, 22, 200, 0.12, 22, 12, 11, 2, 0.5
                    ))
                    .build());

    public static final DeferredHolder<EntityType<?>, EntityType<Sharkron>> SHARKRON = withAttributes(registerEntity("sharkron", "鲨鱼龙", EntityType.Builder.of(Sharkron::new, MobCategory.MONSTER).sized(0.85F, 0.85F).clientTrackingRange(16).updateInterval(1)),
            () -> CreatureAttributeBuilder.aquatic().maxHealth(39).attackDamage(39).followRange(48).movementSpeed(1.2)
                    .bossBalance(new Sharkron.Balance(240, 5.0, 32, 0.95, 0.95, 1.15))
                    .build());

    public static final DeferredHolder<EntityType<?>, EntityType<FishronProjectile>> FISHRON_TORNADO = registerEntity("fishron_tornado", "鲨鱼龙卷", EntityType.Builder.of(FishronProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(16).updateInterval(1).noSave());
    public static final DeferredHolder<EntityType<?>, EntityType<FishronProjectile>> FISHRON_FLOOD = registerEntity("fishron_flood", "公爵洪流", EntityType.Builder.of(FishronProjectile::new, MobCategory.MISC).sized(0.65F, 0.65F).clientTrackingRange(16).updateInterval(1).noSave());
    public static final DeferredHolder<EntityType<?>, EntityType<FishronProjectile>> DETONATING_BUBBLE = registerEntity("detonating_bubble", "爆破泡泡", EntityType.Builder.of(FishronProjectile::new, MobCategory.MISC).sized(0.65F, 0.65F).clientTrackingRange(16).updateInterval(1).noSave());
    public static final DeferredHolder<EntityType<?>, EntityType<FishronProjectile>> RAZORBLADE_TYPHOON = registerEntity("razorblade_typhoon", "利刃台风", EntityType.Builder.of(FishronProjectile::new, MobCategory.MISC).sized(1.7F, 1.7F).clientTrackingRange(16).updateInterval(1).noSave());
    public static final DeferredHolder<EntityType<?>, EntityType<FishronProjectile>> SMALL_RAZORBLADE_TYPHOON = registerEntity("small_razorblade_typhoon", "小型利刃台风", EntityType.Builder.of(FishronProjectile::new, MobCategory.MISC).sized(0.85F, 0.85F).clientTrackingRange(16).updateInterval(1).noSave());

    // === 后期与末地 ===

    // 拜月教邪教徒、分身、幻影龙及召唤物。
    public static final DeferredHolder<EntityType<?>, EntityType<LunaticCultist>> LUNATIC_CULTIST = withAttributes(registerEntity("lunatic_cultist", "拜月教邪教徒", EntityType.Builder.of(LunaticCultist::new, MobCategory.MONSTER).sized(1.0F, 2.0F).clientTrackingRange(10)),
            () -> CreatureAttributeBuilder.boss().maxHealth(12480).armor(19).armorToughness(8).attackDamage(20).followRange(64)
                    .state(LunaticCultist.CombatState.WOUNDED, state -> state.armor(13).attribute(Attributes.ARMOR_TOUGHNESS, 5))
                    .state(LunaticCultist.CombatState.CASTING, state -> state.attackInterval(50, 69))
                    .state(LunaticCultist.CombatState.RELOCATING, state -> state.duration(20).attackInterval(60, 99))
                    .state(LunaticCultist.CombatState.RITUAL, state -> state.duration(120).attackCount(belowHealth(0.5F, 6, 5).asInt()))
                    .projectile(ModEntities.CULTIST_FIREBALL, projectile -> projectile.damage(21).speed(1.15).inaccuracy(0).lifetime(120))
                    .projectile(ModEntities.CULTIST_ICE_MIST, projectile -> projectile.damage(26).speed(0.72).inaccuracy(0).lifetime(120))
                    .projectile(ModEntities.CULTIST_LIGHTNING_ORB, projectile -> projectile.damage(32).speed(0.88).inaccuracy(0).lifetime(120))
                    .projectile(ModEntities.ANCIENT_LIGHT, projectile -> projectile.damage(47).lifetime(100))
                    .projectile(ModEntities.PROPHECYS_END, projectile -> projectile.damage(47).speed(0.8).lifetime(100))
                    .bossBalance(new LunaticCultist.Balance(60, 50, 180, 60, 5))
                    .build());

    public static final DeferredHolder<EntityType<?>, EntityType<LunaticCultistClone>> LUNATIC_CULTIST_CLONE = withAttributes(registerEntity("lunatic_cultist_clone", "拜月教邪教徒幻影", EntityType.Builder.of(LunaticCultistClone::new, MobCategory.MONSTER).sized(1.0F, 2.0F).clientTrackingRange(10)),
            () -> CreatureAttributeBuilder.boss().maxHealth(1).armor(16).armorToughness(7).attackDamage(8).followRange(64).movementSpeed(0.3).flyingSpeed(0.6)
                    .bossBalance(new LunaticCultistClone.Balance(240, 20, 24))
                    .build());

    public static final DeferredHolder<EntityType<?>, EntityType<PhantasmDragon>> PHANTASM_DRAGON = withAttributes(registerEntity("phantasm_dragon", "幻影龙", EntityType.Builder.of(PhantasmDragon::new, MobCategory.MONSTER).sized(2.0F, 1.5F).clientTrackingRange(10)),
            () -> CreatureAttributeBuilder.boss().maxHealth(3900).armor(7).armorToughness(3).attackDamage(39).followRange(48).knockbackResistance(0.5).movementSpeed(0.3).flyingSpeed(0.6)
                    .bossBalance(new PhantasmDragon.Balance(1.0, 25, 15, 0.4, 12))
                    .build());

    public static final DeferredHolder<EntityType<?>, EntityType<AncientVision>> ANCIENT_VISION = withAttributes(registerEntity("ancient_vision", "远古幻影妖", EntityType.Builder.of(AncientVision::new, MobCategory.MONSTER).sized(1.5F, 1.5F).clientTrackingRange(10).updateInterval(1).noSave()),
            () -> CreatureAttributeBuilder.boss().maxHealth(1040).armor(14).armorToughness(6).attackDamage(47).followRange(64).knockbackResistance(1)
                    .bossBalance(new AncientVision.Balance(40, 0.8))
                    .build());

    public static final DeferredHolder<EntityType<?>, EntityType<AncientDoom>> ANCIENT_DOOM = withAttributes(registerEntity("ancient_doom", "远古噩运妖", EntityType.Builder.of(AncientDoom::new, MobCategory.MONSTER).sized(1.5F, 1.5F).clientTrackingRange(10).updateInterval(1).noSave()),
            () -> CreatureAttributeBuilder.boss().maxHealth(195).armor(0).attackDamage(0).followRange(64).knockbackResistance(1)
                    .bossBalance(new AncientDoom.Balance(140))
                    .build());

    // 本源末影龙及其碰撞部件。
    public static final DeferredHolder<EntityType<?>, EntityType<PrimeEnderDragon>> PRIME_ENDER_DRAGON = withAttributes(registerEntity("prime_ender_dragon", "本源末影龙", EntityType.Builder.of(PrimeEnderDragon::new, MobCategory.MONSTER).sized(10.0F, 10.0F).clientTrackingRange(12)),
            () -> CreatureAttributeBuilder.boss().maxHealth(4624).attackDamage(32).armor(9).movementSpeed(1).followRange(300).armorToughness(4)
                    .state(PrimeEnderDragon.AttackType.LASER, state -> state.attackDamage(5))
                    .bossBalance(new PrimeEnderDragon.Balance(0.9, 100, 101, 20.0, 20, 6, 5))
                    .build());

    public static final DeferredHolder<EntityType<?>, EntityType<PrimeEnderDragonPart>> PRIME_ENDER_DRAGON_PART = registerEntity("prime_ender_dragon_part", "本源末影龙部件", EntityType.Builder.of(PrimeEnderDragonPart::new, MobCategory.MISC).sized(2.0F, 2.0F).clientTrackingRange(12).updateInterval(1).noSave());

    private static <T extends Entity> DeferredHolder<EntityType<?>, EntityType<T>> registerEntity(String registryId, String chineseName, EntityType.Builder<T> builder) {
        DeferredHolder<EntityType<?>, EntityType<T>> entry = ENTITIES.register(registryId, id -> builder.build(id.toString()));
        Confluence.addLanguageProvider(language -> language.add(entry.get(), chineseName));
        return entry;
    }

    private static <T extends Entity> DeferredHolder<EntityType<?>, EntityType<T>> registerEntityWithEnglishName(String registryId, String chineseName, String englishName, EntityType.Builder<T> builder) {
        DeferredHolder<EntityType<?>, EntityType<T>> entry = ENTITIES.register(registryId, id -> builder.build(id.toString()));
        Confluence.addLanguageProvider(language -> language.add(entry.get(), englishName, chineseName));
        return entry;
    }
}
