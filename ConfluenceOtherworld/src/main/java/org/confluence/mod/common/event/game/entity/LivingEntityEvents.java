package org.confluence.mod.common.event.game.entity;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.eventbus.api.Event;
import org.confluence.lib.api.entity.Boss;
import org.confluence.lib.api.event.ArmorPenetrationEvent;
import org.confluence.lib.api.event.ProcessCriticalDamageEvent;
import org.confluence.lib.common.LibTags;
import org.confluence.lib.mixed.ILibMobEffectInstance;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.lib.util.LibMathUtils;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.api.event.bestiary.ToBeBestiaryEntryEvent;
import org.confluence.mod.api.event.ranged.ArrowSelectionEvent;
import org.confluence.mod.api.event.soulcerer.SoulOverdraftEvent;
import org.confluence.mod.api.summon.OwnedSummon;
import org.confluence.mod.common.ModCommonConfigs;
import org.confluence.mod.common.attachment.*;
import org.confluence.mod.common.block.functional.enemybanner.AbstractEnemyBannerBlock;
import org.confluence.mod.common.data.map.AttackEffects;
import org.confluence.mod.common.data.map.GamePhase2AttributeModifiers;
import org.confluence.mod.common.data.map.LivingInvulnerableEffects;
import org.confluence.mod.common.data.saved.Bestiary;
import org.confluence.mod.common.effect.beneficial.ArcheryEffect;
import org.confluence.mod.common.effect.beneficial.DryadsBlessingEffect;
import org.confluence.mod.common.effect.beneficial.ElixirEffects;
import org.confluence.mod.common.effect.beneficial.ThornsEffect;
import org.confluence.mod.common.effect.flask.FlaskEffect;
import org.confluence.mod.common.effect.harmful.LingeringWindEffect;
import org.confluence.mod.common.effect.harmful.ManaSicknessEffect;
import org.confluence.mod.common.enchantment.EnchantmentBehaviors;
import org.confluence.mod.common.entity.EnemyDamageRules;
import org.confluence.mod.common.entity.EnemyTargeting;
import org.confluence.mod.common.entity.boss.BossMultiplayerEnhancement;
import org.confluence.mod.common.entity.boss.BossOwnedEntity;
import org.confluence.mod.common.entity.monster.BaseMonster;
import org.confluence.mod.common.entity.monster.Decayeder;
import org.confluence.mod.common.entity.monster.DungeonSpirit;
import org.confluence.mod.common.entity.monster.TheHungry;
import org.confluence.mod.common.entity.mount.AbstractMountEntity;
import org.confluence.mod.common.entity.npc.TownPopulation;
import org.confluence.mod.common.entity.projectile.boulder.TombstoneBoulderEntity;
import org.confluence.mod.common.entity.projectile.sword.BeeKeeperProjectile;
import org.confluence.mod.common.entity.yoyo.BaseYoyoProjectile;
import org.confluence.mod.common.entity.yoyo.TerrarianProjectile;
import org.confluence.mod.common.entity.yoyo.YoyoEntity;
import org.confluence.mod.common.gameevent.BloodMoonGameEvent;
import org.confluence.mod.common.gameevent.GameEventSystem;
import org.confluence.mod.common.init.*;
import org.confluence.mod.common.init.armor.ModArmorBonus;
import org.confluence.mod.common.init.block.NatureBlocks;
import org.confluence.mod.common.init.entity.BossEntities;
import org.confluence.mod.common.init.entity.DevelopmentSpawnPolicy;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.init.item.*;
import org.confluence.mod.common.item.axe.LucyTheAxe;
import org.confluence.mod.common.item.common.BaseLanceItem;
import org.confluence.mod.common.item.common.HomingBeeItem;
import org.confluence.mod.common.item.gun.BaseGun;
import org.confluence.mod.common.item.gun.GravityGunItem;
import org.confluence.mod.common.item.mana.CrystalVileShardItem;
import org.confluence.mod.common.item.potion.HealingPotionItem;
import org.confluence.mod.common.item.sword.StarSteelSword;
import org.confluence.mod.common.item.sword.SweetSword;
import org.confluence.mod.common.item.whip.WhipDamageSource;
import org.confluence.mod.common.item.whip.WhipEffects;
import org.confluence.mod.common.soulcerer.skill.SoulSkillParameters;
import org.confluence.mod.common.summoner.attachmentEntity.AttachmentEntityDamageSource;
import org.confluence.mod.common.worldgen.secret_seed.NoTraps;
import org.confluence.mod.common.worldgen.secret_seed.Skyblock;
import org.confluence.mod.common.worldgen.secret_seed.TheConstant;
import org.confluence.mod.common.worldgen.structure.DungeonStructure;
import org.confluence.mod.mixed.Immunity;
import org.confluence.mod.network.s2c.DeathMotionPacketS2C;
import org.confluence.mod.network.s2c.VisibilityPacketS2C;
import org.confluence.mod.util.*;
import org.confluence.terra_curio.api.event.AfterAccessoryAbilitiesFlushedEvent;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.diff.Diff;
import org.mesdag.portlib.event.PortEventBusSubscriber;
import org.mesdag.portlib.event.PortEventHandler;
import org.mesdag.portlib.event.PortEventPriority;
import org.mesdag.portlib.event.PortSubscribeEvent;
import org.mesdag.portlib.event.entity.living.*;
import org.mesdag.portlib.wrapper.common.util.PortTriState;
import top.theillusivec4.curios.api.event.CurioChangeEvent;

import java.util.Collection;
import java.util.List;

import static org.confluence.mod.util.PlayerUtils.receiveMana;

@PortEventBusSubscriber
public final class LivingEntityEvents {
    @PortSubscribeEvent
    private static void knockBack(LivingKnockBackEvent event) {
        if (ElixirEffects.isPetrified(event.getEntity())) event.setCanceled(true);
        else SoulcererUtils.soulDamageKnockback(event);
    }

    @PortSubscribeEvent
    private static void death(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        DamageSource damageSource = event.getSource();

        if (victim.level() instanceof ServerLevel level) {
            if (victim instanceof Enemy && !(victim instanceof OwnedSummon)
                    && !(victim instanceof TheHungry hungry && hungry.isLootSuppressed())
                    && level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)
                    && ModUtils.isHardmode()
                    && OverworldUtils.isOcean(level.getBiome(victim.blockPosition()))
                    && victim.getRandom().nextInt(100) == 0) {
                victim.spawnAtLocation(ConsumableItems.PIRATE_MAP.get());
            }
            TombstoneBoulderEntity.createTombstoneEntity(victim);
            AchievementUtils.graveMistake(damageSource, victim);
            Entity attacker = LibEntityUtils.getOwner(damageSource);

            if (attacker instanceof ServerPlayer) {
                if (victim instanceof Enemy &&
                        ModCommonConfigs.ENEMY_DROPS_MONEY.get() &&
                        !(victim instanceof TheHungry hungry && hungry.isLootSuppressed()) &&
                        level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT) &&
                        !(victim instanceof OwnedSummon)
                ) ModUtils.enemyDropMoney(victim, level, damageSource);
                Bestiary.INSTANCE.updateEntry(victim, true);
            }
            if (attacker != null && attacker.getType().is(ModTags.EntityTypes.CORRUPT)) {
                NatureBlocks.DECOMPOSE_THE_SOURCE_EXTRACT_BLOCK.get().checkVisibilityAndSummonEntity(level, victim);
            }
            for (ServerPlayer player : level.players()) {
                if (player.position().distanceToSqr(victim.position()) > 32 * 32) continue;
                if (ManaStorage.of(player).canReceive() && player.getRandom1211().nextFloat() < 0.083F) {
                    LibEntityUtils.createItemEntity(DateUtils.getStarItem().getDefaultInstance(), victim.position(), level, 0);
                    break;
                }
            }

            if (victim.hasEffect(ModEffects.BLOOD_BUTCHERED.get())) {
                NatureBlocks.BLOODTHIRST_CRYSTALLIZED_BLOCK.get().checkVisibility(level, victim);
            }
            DeathMotionPacketS2C.sendToAll(victim);
            NoTraps.entityDropsGrenade(victim);
        }
        if (victim instanceof ServerPlayer player) GravityGunItem.releaseHeld(player);
    }

    @PortSubscribeEvent(priority = PortEventPriority.LOWEST)
    private static void death$Lowest(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level() instanceof ServerLevel) GameEventSystem.INSTANCE.countKilled(victim);
        if (victim instanceof ServerPlayer player) {
            // 在未取消的死亡结算后保留玩家灵魂，并处理击杀收魂。
            SoulStorage.of(player).onDeath();
            // 死亡未被取消后只结算一次钱币，避免假死扣款。
            PlayerUtils.dropMoney(player);
        }
        SoulcererUtils.collectSoul(victim, event.getSource());
        // 附魂印记：击杀带印记的敌人额外回 2 点灵魂（普通收魂照常结算，这是叠加的一份）。
        if (victim.hasEffect(ModEffects.SOUL_MARK.get())
                && LibEntityUtils.getOwner(event.getSource()) instanceof ServerPlayer killer
        ) {
            SoulcererUtils.adjustSoul(killer, SoulSkillParameters.SOUL_MARK_KILL_SOUL);
        }
        // 地牢幽魂：满足条件的地牢敌怪死亡后在原地生成。
        DungeonSpirit.onDeath(event);
    }

    @PortSubscribeEvent(priority = PortEventPriority.LOWEST)
    private static void heal$Lowest(PortLivingHealEvent event) {
        LivingEntity living = event.getEntity();
        if (!living.isAddedToWorld() ||
                !(living.level() instanceof ServerLevel level) ||
                !level.getServer().isSameThread()
        ) return;
        float amount = event.getAmount();

        if (living instanceof Player player) {
            amount = ModArmorBonus.applyHealAmount(player, amount);
        }
        if (EverBeneficial.of(living).isVitalCrystalUsed()) {
            amount *= 1.2F;
        }
        if (living.hasEffect(ModEffects.COZY_FIRE.get())) {
            amount *= 1.1F;
        }
        if (living.hasEffect(ModEffects.HEART_LANTERN.get())) {
            amount *= 1.2F;
        }
        event.setAmount(amount);

        InfoData.heal(amount, level, living);
    }

    @PortSubscribeEvent(priority = PortEventPriority.LOWEST, receiveCanceled = true)
    public static void incomingDamage$Lowest$ReceiveCanceled(PortLivingIncomingDamageEvent event) {
        SoulcererUtils.clearCanceledSoulDamage(event);
    }

    @PortSubscribeEvent
    private static void incomingDamage(PortLivingIncomingDamageEvent event) {
        DamageSource damageSource = event.getSource();
        if (event.getEntity().hasEffect(ModEffects.RAID_ENCHANTMENT.get()) && !damageSource.is(DamageTypeTags.BYPASSES_RESISTANCE)) {
            event.setAmount(event.getAmount() * 0.5F);
        }
        if (damageSource.is(LibTags.DamageTypes.SOUL_OVERDRAFT)) {
            if (event.getEntity() instanceof ServerPlayer player) {
                SoulOverdraftEvent overdraftEvent = PortEventHandler.postEventWithReturn(new SoulOverdraftEvent(player, event.getAmount()));
                float amount = Math.max(0.0F, overdraftEvent.getAmount());
                if (overdraftEvent.isCanceled() || !player.isAlive() || amount <= 0.0F) {
                    event.setCanceled(true);
                    return;
                }

                event.setAmount(amount);
            }

            return;
        }

        if (EnemyDamageRules.blocks(event.getEntity(), event.getSource())) {
            event.setCanceled(true);
            return;
        }
        LivingEntity living = event.getEntity();

        /// 神圣盔甲套装：神圣防护闪避下一次伤害（无法闪避无视无敌帧的伤害来源）。
        if (living instanceof ServerPlayer serverPlayer
                && !event.isCanceled()
                && event.getAmount() > 0.0F
                && serverPlayer.hasEffect(ModEffects.HOLY_PROTECTION.get())
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
        ) {
            ModArmorBonus.consumeHolyProtection(serverPlayer);
            event.setCanceled(true);
            return;
        }

        // 叶绿面具套装：所受伤害降低 5%（无视无敌帧的伤害不受影响）。
        if (living instanceof ServerPlayer serverPlayer
                && ModArmorBonus.hasType(serverPlayer, ModArmorBonus.CHLOROPHYTE$PROTECTION)
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setAmount(event.getAmount() * 0.95F);
        }

        /// 附魔：虚空强袭增伤、偏转闪避投射物、舍己为人治疗队友
        event.setAmount(EnchantmentBehaviors.incomingDamage(event, living, event.getAmount()));

        ModUtils.applyBossDefinitionDamage(event, living, damageSource);

        if (living instanceof ServerPlayer player) {
            AccessoryItems.applyHurtGetMana(player, damageSource, event.getAmount());
        }
        if (Immunity.getCause(event.getSource()) != null) {
            event.getContainer().setPostAttackInvulnerabilityTicks(living.invulnerableTime);
        }

        SoulcererUtils.soulKnifeBonusDamage(event);
        SoulcererUtils.soulBowBonusDamage(event);
        SoulcererUtils.seekerSetDamage(event);
        SoulcererUtils.enduranceDamageReduction(event);
        SoulcererUtils.souldancerDamageReduction(event);
        SoulcererUtils.soulSkillSummonDamage(event);
        SoulcererUtils.boilingBloodHit(event);
        SoulcererUtils.soulSkillOnHurt(event);
    }

    @PortSubscribeEvent(priority = PortEventPriority.LOW)
    private static void livingDamage$Pre$Low(PortLivingDamageEvent.Pre event) {
        float amount = event.getNewDamage();
        if (amount <= 0.0F) return; // 防止莫名的负数伤害
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel)) return;
        DamageSource damageSource = event.getSource();
        if (damageSource.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        @Nullable Entity attacker = damageSource.getEntity();

        ThornsEffect.onMobHurt(victim, damageSource, amount);
        DryadsBlessingEffect.reflectDamage(victim, damageSource, amount);

        if (attacker instanceof ServerPlayer player) {
            EnchantmentUtils.affect(player, victim, damageSource);
            amount = EnchantmentUtils.processMagicAttack(player, damageSource, amount);
            amount = TheConstant.applyAttackDamage(player, amount);
            amount = ManaSicknessEffect.process(player, damageSource, amount);
            amount = AbstractEnemyBannerBlock.processAttacker(player, victim, amount);
        }
        /// 附魔：法器协同 / 精力充沛 / 莽撞 / 万兽鼓舞的召唤物加伤
        amount = EnchantmentBehaviors.attackerDamage(attacker, damageSource, victim, amount);
        if (victim instanceof ServerPlayer player) {
            amount = EnchantmentUtils.processManaProtection(player, damageSource, amount);
            amount = PlayerUtils.applyTerraFire(damageSource, amount);
            amount = AbstractEnemyBannerBlock.processVictim(player, attacker, amount);
        }
        amount = ArcheryEffect.apply(victim, damageSource, amount);
        // 芦苇呼吸管对溺水伤害减半
        if (damageSource.is(DamageTypes.DROWN) && LibEntityUtils.anyHandHasItem(victim, SwordItems.BREATHING_REED.get())) {
            amount *= 0.5F;
        }
        amount = SwordItems.processEffect(damageSource, attacker, victim, amount);
        if (victim.getVehicle() instanceof AbstractMountEntity mount) {
            amount = mount.modifyRiderDamage(damageSource, amount);
        }

        amount = WhipEffects.amplifyBurning(victim, damageSource, amount);
        amount = WhipMarkTracker.process(damageSource, victim, amount);

        event.setNewDamage(ElixirEffects.modifyDamage(damageSource, victim, amount));
    }

    @PortSubscribeEvent
    private static void livingDamage$Post(PortLivingDamageEvent.Post event) {
        SoulcererUtils.commitSoulDamage(event);
        float amount = event.getNewDamage();
        if (amount <= 0.0F) return; // 防止莫名的负数伤害
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel serverLevel)) return;
        DamageSource damageSource = event.getSource();
        if (damageSource instanceof AttachmentEntityDamageSource summon && summon.getOwner() instanceof ServerPlayer owner) {
            owner.getData(ModAttachmentTypes.SUMMON_MARK_DATA).afterHit(victim, summon, amount);
        }
        SwordItems.afterSuccessfulDamage(damageSource, damageSource.getEntity(), victim);
        AttackEffects.afterDamage(victim, damageSource);
        /// 只记录实际造成伤害的外部攻击者，射弹和部件追溯到所有者。
        if (victim instanceof Mob mob && EnemyTargeting.isConfluenceEnemy(mob)) {
            LivingEntity retaliateAgainst = EnemyTargeting.attacker(damageSource);
            if (EnemyTargeting.allowsTarget(mob, retaliateAgainst)) {
                mob.setLastHurtByMob(retaliateAgainst);
                if (EnemyTargeting.applies(mob)) {
                    if (mob instanceof BaseMonster monster) {
                        monster.retaliate(retaliateAgainst);
                    } else {
                        mob.setTarget(EnemyTargeting.select(mob, retaliateAgainst));
                    }
                }
                if (mob instanceof BossOwnedEntity dependent && dependent.getBossOwner() != null)
                    dependent.getBossOwner().onEncounterHurt(damageSource);
            }
        }
        if (damageSource.is(DamageTypes.FELL_OUT_OF_WORLD) || damageSource.is(DamageTypes.GENERIC_KILL)) {
            return;
        }
        @Nullable Entity attacker = damageSource.getEntity();

        if (attacker instanceof Decayeder decayeder)
            decayeder.onDamageDealt(serverLevel, victim, damageSource);

        FlaskEffect.onLivingDamage(victim, attacker, damageSource, amount);
        Immunity.calculateInvTicks(damageSource, victim);
        if (victim instanceof ServerPlayer player) {
            AchievementUtils.luckyBreak_watchYourStep(player, damageSource, attacker);
            BaseLanceItem.cancelSting(player);
            ModArmorBonus.beAttacked(player, damageSource);
        }
        if (attacker instanceof ServerPlayer player) {
            ModArmorBonus.onAttacked(player, damageSource, victim);
            LucyTheAxe.onDamageLiving(player, victim);
            StarSteelSword.tryDropManaStar(victim, player);
            /// 附魔：眩晕 / 灵魂虹吸 / 虚空强袭 / 回击
            EnchantmentBehaviors.afterAttack(player, victim, damageSource, event.getOriginalDamage());
        }
        // 叶绿套装：叶状水晶的第二发由敌怪（或 PvP 中的玩家）受伤触发。
        ModArmorBonus.onChlorophyteDamage(serverLevel, victim, damageSource, amount);

        InfoData.post(serverLevel, amount, attacker, victim, damageSource);
    }

    @PortSubscribeEvent(priority = PortEventPriority.HIGH)
    private static void processCriticalDamage$High(ProcessCriticalDamageEvent event) {
        if (event.getDamageSource() instanceof AttachmentEntityDamageSource source) {
            Player owner = source.getOwner();
            if (owner != null) {
                event.setCritical(LibMathUtils.checkChance(source.getCriticalChance(), owner.getRandom()));
            }
        }
    }

    @PortSubscribeEvent(priority = PortEventPriority.LOW)
    private static void processCriticalDamage$Low(ProcessCriticalDamageEvent event) {
        Entity directEntity = event.getDamageSource().getDirectEntity();
        if (directEntity instanceof BeeKeeperProjectile bee) {
            event.setCritical(bee.getRandom1211().nextFloat() < bee.getCriticalChance());
        } else if (directEntity instanceof YoyoEntity yoyo) {
            event.setCritical(yoyo.getRandom1211().nextFloat() < yoyo.getCriticalChance());
            if (!yoyo.isCounterweight() && yoyo.getYoyoItem() != null) {
                event.setCriticalDamageMultiplier(yoyo.getYoyoItem().criticalDamageMultiplier());
            }
        } else if (directEntity instanceof BaseYoyoProjectile shot) {
            event.setCritical(shot.getRandom1211().nextFloat() < shot.getCriticalChance());
        } else if (directEntity instanceof TerrarianProjectile shot) {
            event.setCritical(shot.getRandom1211().nextFloat() < shot.getCriticalChance());
        } else if (event.getDamageSource().getEntity() instanceof ServerPlayer player) {
            StarSteelSword.processCriticalDamage(player, event.isCritical(), event::setCriticalDamageMultiplier);
            /// 附魔：致命一击 / 灵魂共振的暴击倍率
            EnchantmentBehaviors.criticalDamage(player, event);
            // 白南瓜全套：近战暴击回复灵魂
            if (event.isCritical() && event.getDamageSource().getDirectEntity() == player
                    && PlayerSpecialData.of(player).getArmorSetBonusKey() == ModArmorBonus.WHITE_PUMPKIN_SET) {
                SoulStorage.of(player).receive(SoulSkillParameters.WHITE_PUMPKIN_CRIT_SOUL);
            }
        }
    }

    @PortSubscribeEvent
    private static void mobEffect$Applicable(PortMobEffectEvent.Applicable event) {
        if (event.getResult() == PortMobEffectEvent.Applicable.Result.DEFAULT && !(event.getEntity() instanceof Player)) {
            MobEffect effect = event.getEffectInstance().getEffect();
            if (LivingInvulnerableEffects.isInvulnerableTo(event.getEntity(), effect)) {
                event.setPortResult(PortMobEffectEvent.Applicable.PortResult.DO_NOT_APPLY);
            }
        }
        /// 登山套装：被敌怪赋予负面效果时有 20% 概率免疫
        if (event.getResult() == MobEffectEvent.Applicable.Result.DEFAULT
                && event.getEntity() instanceof Player player
                && ModArmorBonus.isArmorSet(player, ModArmorBonus.CLIMBING_SET)
                && event.getEffectInstance().getEffect().getCategory() == MobEffectCategory.HARMFUL
                && player.getRandom().nextFloat() < 0.2F) {
            event.setPortResult(PortMobEffectEvent.Applicable.PortResult.DO_NOT_APPLY);
        }
        SweetSword.applyEffects(event);
    }

    @PortSubscribeEvent
    public static void jump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            /// 记录起跳时刻，供「跳跃后 3 秒」类套装效果结算。
            player.getPersistentData().putLong(ModArmorBonus.LAST_JUMP_TAG, player.level().getGameTime());
        }
    }

    @PortSubscribeEvent
    private static void mobEffect$Added(MobEffectEvent.Added event) {
        MobEffectInstance instance = event.getEffectInstance();
        if (event.getEffectSource() != null) {
            ModEffects.onLoveEffectAdd(instance, event.getEntity(), event.getEffectSource());
        }
        FlaskEffect.removeAnotherFlaskEffects(instance, event.getEntity());

        if (event.getEntity() instanceof Player player) {
            Object2IntMap<MobEffect> value = ModArmorBonus.getValue(player, ModArmorBonus.ENHANCE$EFFECT$DURATION);
            int extraDuration = value.getInt(instance.getEffect());
            instance.duration += extraDuration;
            /// 演艺家礼服全套：正面效果时长 +30%
            float beneficialBonus = ModArmorBonus.getValue(player, ModArmorBonus.BENEFICIAL$EFFECT$DURATION);
            if (beneficialBonus > 0.0F && instance.getEffect().isBeneficial()) {
                instance.duration = Math.round(instance.duration * (1.0F + beneficialBonus));
            }
        }
    }

    @PortSubscribeEvent
    private static void mobEffect$Remove(MobEffectEvent.Remove event) {
        MobEffectInstance effectInstance = event.getEffectInstance();
        if (effectInstance == null) return;
        if (effectInstance.getEffect() == ModEffects.LINGERING_WIND.get())
            LingeringWindEffect.burst(event.getEntity());
        ModEffects.onLuckEffectRemove(event.getEntity(), effectInstance.getEffect(), effectInstance.amplifier);
    }

    /// 服务端效果自然到期后触发风爆，取消到期时不触发。
    @PortSubscribeEvent(priority = PortEventPriority.LOWEST)
    public static void mobEffect$Expired$Lowest(MobEffectEvent.Expired event) {
        MobEffectInstance effect = event.getEffectInstance();
        if (effect != null && effect.getEffect() == ModEffects.LINGERING_WIND.get())
            LingeringWindEffect.burst(event.getEntity());
    }

    @PortSubscribeEvent
    private static void equipmentChange(LivingEquipmentChangeEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (event.getSlot() == EquipmentSlot.MAINHAND && event.getFrom().getItem() instanceof BaseGun gun) {
            gun.putAwayAnimator(event.getFrom(), player);
        }
        if (event.getSlot() == EquipmentSlot.MAINHAND && event.getTo().getItem() instanceof BaseGun gun) {
            gun.pickAnimator(event.getTo(), player);
        }
        AchievementUtils.matchingAttire_fashionStatement(event.getSlot().getType(), player);
        if (event.getSlot().getType() == EquipmentSlot.Type.HAND) {
            VisibilityPacketS2C.sendSignal(player, event.getTo().is(ModTags.Items.SHOW_SIGNAL));
        } else if (event.getSlot() == EquipmentSlot.HEAD) {
            VisibilityPacketS2C.sendSunglasses(player, event.getTo().is(VanityArmorItems.SUNGLASSES.get())
                    ? PortTriState.TRUE : PortTriState.FALSE, PortTriState.DEFAULT);
            if (event.getTo().getItem() instanceof HomingBeeItem) {
                HomingBeeItem.bindHiveTarget(player, player.getItemBySlot(EquipmentSlot.HEAD));
            }
        }
    }

    @PortSubscribeEvent(priority = PortEventPriority.LOW)
    private static void drops$Low(LivingDropsEvent event) {
        LivingEntity living = event.getEntity();
        ServerLevel level = (ServerLevel) living.level();
        Collection<ItemEntity> drops = event.getDrops();
        // 原版已经清空背包。关闭掉钱时取回原版掉落中的钱币，等复活时由 PlayerEvent.Clone 继承。
        if (living instanceof ServerPlayer player && !ModCommonConfigs.PLAYER_DROPS_MONEY.get()
                && !level.getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
            Inventory inventory = player.getInventory();
            drops.removeIf(drop -> {
                ItemStack stack = drop.getItem();
                if (!stack.is(ModTags.Items.COINS)) return false;
                int slot = inventory.getFreeSlot();
                if (slot < 0) slot = Inventory.SLOT_OFFHAND;
                if (!inventory.getItem(slot).isEmpty()) return false;
                inventory.setItem(slot, stack);
                return true;
            });
        }
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) return;
        double x = living.getX();
        double y = living.getY();
        double z = living.getZ();

        // 死亡交易在处理物品掉落时消耗护腿上的附魔。
        if (living instanceof ServerPlayer player && EnchantmentBehaviors.triggerDeathBargain(player)) {
            event.setCanceled(true);
            return;
        }
        if (LibMathUtils.checkChance(0.011F, living.getRandom1211())) dropsHolidayGift:{ // 掉落节日礼物
            Item holidayGift = DateUtils.getHolidayGift(living.getRandom1211());
            if (holidayGift == Items.AIR) break dropsHolidayGift;
            ItemEntity entity = new ItemEntity(level, x, y, z, holidayGift.getDefaultInstance());
            entity.setNoPickUpDelay();
            drops.add(entity);
        }
        boolean isEnemy = living instanceof Enemy;
        boolean nonSummonedEnemy = isEnemy && !(living instanceof OwnedSummon);
        if (nonSummonedEnemy && !(living instanceof Boss) &&
                DateUtils.isHalloween(DateUtils.getCalendar()) &&
                ModUtils.canDropHalloweenWeapon(living)) {
            if (living.getRandom().nextInt(2000) == 0) {
                drops.add(new ItemEntity(level, x, y, z, BoomerangItems.BLOODY_MACHETE.toStack()));
            } else if (living.getRandom().nextInt(2000) == 0) {
                drops.add(new ItemEntity(level, x, y, z, SwordItems.BLADED_GLOVE.toStack()));
            }
        }
        if (nonSummonedEnemy && ModUtils.isHardmode() &&
                !living.getType().is(ModTags.EntityTypes.DO_NOT_DROPS_EVIL_SOUL) &&
                (OverworldUtils.inCave(living.getY()) || ModSecretSeeds.DONT_DIG_UP.match(level) || ModSecretSeeds.GET_FIXED_BOI.match(level)) &&
                living.getRandom().nextFloat() < (LibUtils.isAtLeastExpert(level) ? 0.36F : 0.2F)) {
            var environment = ModDynamicBiomes.sample(level, living.blockPosition());
            ItemStack soul = ItemStack.EMPTY;
            if (environment.is(ModDynamicBiomes.HALLOW)) {
                soul = MaterialItems.SOUL_OF_LIGHT.toStack();
            } else if (environment.isEvil()) {
                soul = MaterialItems.SOUL_OF_NIGHT.toStack();
            }
            if (!soul.isEmpty()) {
                drops.add(new ItemEntity(level, x, y, z, soul, 0, 0.02, 0));
            }
        }
        if (isEnemy && OverworldUtils.inUnderworld(level.dimension(), living.getY()) && living.getRandom1211().nextInt(400) == 0) { // 掉落喷流球
            drops.add(new ItemEntity(level, x, y, z, YoyoItems.CASCADE.toStack()));
        }
        Skyblock.addExtraDrops(living, level, x, y, z, drops);

        for (ItemEntity entity : drops) {
            ModUtils.makeItemAntigravity(entity);
        }
    }

    @PortSubscribeEvent
    private static void getProjectile(LivingGetProjectileEvent event) {
        LivingEntity living = event.getEntity();
        event.setProjectileItemStack(ExtraInventory.getProjectile(event.getProjectileItemStack(), event.getProjectileWeaponItemStack(), living));

        if (living instanceof Player player && (event.getProjectileWeaponItemStack().getItem() instanceof BowItem
                || event.getProjectileWeaponItemStack().getItem() instanceof CrossbowItem)) {
            var selection = new ArrowSelectionEvent(player, event.getProjectileWeaponItemStack(), event.getProjectileItemStack());
            event.setProjectileItemStack(PortEventHandler.postEventWithReturn(selection).getAmmo());
        }
        ItemStack projectileItemStack = event.getProjectileItemStack();
        if (!projectileItemStack.isEmpty() && living instanceof Player player && PlayerUtils.shouldSkipConsumeAmmo(player)) {
            event.setProjectileItemStack(projectileItemStack.copy());
        }
    }

    @PortSubscribeEvent
    private static void breathe(LivingBreatheEvent event) {
        LivingEntity living = event.getEntity();
        boolean b = !living.getActiveEffectsMap().isEmpty();
        if (b && living.hasEffect(ModEffects.CHOKING.get())) {
            living.setAirSupply(living.getAirSupply() - 5);
        }
        if (event.canBreathe()) return;

        if (b && living.hasEffect(ModEffects.SHIMMER.get())) {
            event.setCanBreathe(true);
        } else if (LibEntityUtils.anyHandHasItem(living, itemStack -> !itemStack.isEmpty() && itemStack.is(SwordItems.BREATHING_REED.get()))) {
            if (living.canDrownInFluidType(living.level().getFluidState(living.blockPosition().offset(0, 2, 0)).getFluidType())) {
                event.setConsumeAirAmount(living.getRandom1211().nextInt(2) > 0 ? 0 : 1);
            } else {
                event.setCanBreathe(true);
            }
        }
        ModArmorBonus.onBreath(event);
    }

    @PortSubscribeEvent(priority = PortEventPriority.HIGHEST)
    private static void finalizeSpawn$Highest(MobSpawnEvent.FinalizeSpawn event) {
        ServerLevel level = event.getLevel().getLevel();
        Mob mob = event.getEntity();
        if (event.isSpawnCancelled()) return;
        EntityType<? extends Mob> type = ModUtils.replacementType(level, mob, event.getSpawnType());
        if (type != null) {
            Mob replacement = ModUtils.replaceSpawn(level, mob, type);
            if (replacement != null) {
                ForgeEventFactory.onFinalizeSpawn(replacement, event.getLevel(), event.getDifficulty(), event.getSpawnType(), event.getSpawnData(), event.getSpawnTag());
                if (event.getLevel().addFreshEntity(replacement)) {
                    event.setSpawnCancelled(true);
                    event.setCanceled(true);
                    return;
                }
            }
        }
        GamePhase2AttributeModifiers.applyModifiers(mob);
        if (mob instanceof Boss boss && boss.isMainBody() && boss.shouldEnhanceMultiplayer()) {
            BossMultiplayerEnhancement.apply(mob, true);
        }
    }

    @PortSubscribeEvent
    private static void useItem$Start(LivingEntityUseItemEvent.Start event) {
        if (ElixirEffects.isPetrified(event.getEntity())) {
            event.setCanceled(true);
            return;
        }
        LivingEntity living = event.getEntity();
        if (!living.level().isClientSide && living.hasEffect(ModEffects.CHOKING.get())) {
            ItemStack itemStack = event.getItem();

            if (itemStack.getFoodProperties(living) != null) {
                event.setCanceled(true);
                living.sendSystemMessage(Component.translatable("message.confluence.choking"));
            }
        }
    }

    @PortSubscribeEvent
    private static void useItem$Finish(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ItemStack itemStack = event.getItem();
        /// 治疗药水：交给套装效果结算（腐根 / 黑斑）
        if (itemStack.getItem() instanceof HealingPotionItem) {
            ModArmorBonus.onHealingPotionUsed(player, ((HealingPotionItem) itemStack.getItem()).getHealAmount());
            /// 附魔：食物储备 / 万兽鼓舞 / 药水护盾 / 惊喜礼物
            EnchantmentBehaviors.onHealingPotionUsed(player);
        }
        RandomSource random = player.getRandom1211();
        if (itemStack.is(FoodItems.GREEN_DUMPLING.get()) && random.nextInt(6) == 0) {
            player.addEffect(new MobEffectInstance(ModEffects.CHOKING.get(), 2400));
        }
        if (player.hasEffect(ModEffects.CHOKING.get()) && ModUtils.isWaterBottle(itemStack)) {
            player.removeEffect(ModEffects.CHOKING.get());
            ItemStack resultItem = itemStack.finishUsingItem(player.level(), player);
            event.setResultStack(resultItem);
        }
        if (itemStack.is(FoodItems.PIGLIN_STEW.get())) {
            player.setHealth(player.getMaxHealth());
            player.getFoodData().setFoodLevel(20);
            player.getFoodData().setSaturation(20.0f);
            receiveMana(player, () -> 1000);
            List<MobEffect> negativeEffects = player.getActiveEffects().stream()
                    .map(MobEffectInstance::getEffect)
                    .filter(effect -> !effect.isBeneficial()).toList();
            for (int i = negativeEffects.size() - 1; i >= 0; i--) {
                player.removeEffect(negativeEffects.get(i));
            }
        }
    }

    @PortSubscribeEvent
    private static void mobSpawn$PositionCheck(MobSpawnEvent.PositionCheck event) {
        if (event.getSpawnType() != MobSpawnType.NATURAL) return;
        // 墓地的额外放行不能覆盖其他监听器或游戏事件已经作出的禁止生成决定。
        if (event.getResult() == PortMobSpawnEvent.PositionCheck.PortResult.FAIL.unwrap()) return;
        Mob mob = event.getEntity();
        if (DungeonStructure.skipSpawn(mob, event.getLevel().getLevel()) || ModUtils.shouldDenyNatureSpawn()
                || TownPopulation.suppressesSpawn(event.getLevel().getLevel(), mob)) {
            event.setResult(PortMobSpawnEvent.PositionCheck.PortResult.FAIL.unwrap());
            return;
        }
        if (mob.getType().is(ModTags.EntityTypes.SPAWN_AT_GRAVEYARD)) {
            if (
                    ModDynamicBiomes.GRAVEYARD.matches(event.getLevel(), mob.blockPosition())
                            && mob.checkSpawnObstruction(event.getLevel())
            ) {
                event.setResult(PortMobSpawnEvent.PositionCheck.PortResult.SUCCEED.unwrap());
            }
        }
    }

    @PortSubscribeEvent
    private static void mobSpawn$SpawnPlacementCheck(MobSpawnEvent.SpawnPlacementCheck event) {
        if ((event.getSpawnType() == MobSpawnType.NATURAL || event.getSpawnType() == MobSpawnType.CHUNK_GENERATION)
                && !DevelopmentSpawnPolicy.allowsAutomaticSpawn(event.getEntityType())) {
            event.setResult(Event.Result.DENY);
            return;
        }
        if (event.getResult() == Event.Result.DENY) return;
        if (event.getSpawnType() == MobSpawnType.NATURAL
                && event.getResult() != Event.Result.ALLOW
                && !(event.getResult() == Event.Result.DEFAULT && event.getDefaultResult())) {
            EntityType<?> entityType = event.getEntityType();
            if (entityType.is(ModTags.EntityTypes.SPAWN_AT_GRAVEYARD)) {
                if (ModDynamicBiomes.GRAVEYARD.matches(event.getLevel(), event.getPos())) {
                    event.setResult(PortMobSpawnEvent.SpawnPlacementCheck.PortResult.SUCCEED.unwrap());
                }
            }
        }
    }

    @PortSubscribeEvent(priority = PortEventPriority.LOW)
    private static void spawnClusterSize$Low(PortSpawnClusterSizeEvent event) {
        if (BloodMoonGameEvent.INSTANCE.started()) {
            Mob mob = event.getEntity();
            if (mob instanceof Enemy && OverworldUtils.inSurface(mob.getY())) {
                event.setSize(LibMathUtils.multiplyInt(event.getSize(), 2, mob.getRandom1211()));
            }
        }
    }

    @PortSubscribeEvent
    private static void afterAccessoryAbilitiesFlushed(AfterAccessoryAbilitiesFlushedEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PlayerUtils.flushPrimitiveValueData(player);
        }
    }

    @PortSubscribeEvent
    private static void curioChange(CurioChangeEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (PrefixUtils.canInit(event.getTo())) {
                PrefixUtils.initPrefix(player.getRandom1211(), event.getTo());
            }
        }
    }

    @PortSubscribeEvent
    private static void toBeBestiaryEntry(ToBeBestiaryEntryEvent event) {
        LivingEntity living = event.getEntity();
        EntityType<?> type = living.getType();
        if (type.is(ModTags.EntityTypes.BESTIARY_BLACKLIST) || type == BossEntities.SKELETRON_HAND.get()) {
            event.setCanceled(true);
        }
    }

    @PortSubscribeEvent
    private static void armorPenetration(ArmorPenetrationEvent event) {
        DamageSource damageSource = event.getDamageSource();
        if (damageSource instanceof WhipDamageSource whipSource) {
            event.setPenetration(event.getPenetration() + whipSource.armorPenetration());
        }

        @Nullable Entity direct = damageSource.getDirectEntity();
        if (direct != null && direct.getType() == ModEntities.CRYSTAL_VILE_SHARD.get()) {
            event.setPenetration(event.getPenetration() + CrystalVileShardItem.ARMOR_PENETRATION);
        }
        if (direct != null) {
            if (direct.getType() == ModEntities.GRASS_SWORD.get()) {
                event.setPenetration(event.getPenetration() + 20.0F);
            } else if (direct.getType() == ModEntities.LIGHTS_BANE.get()) {
                event.setPenetration(event.getPenetration() + 5.0F);
            } else if (direct.getType() == ModEntities.MURAMASA_SLASH.get()) {
                event.setPenetration(event.getPenetration() + 5.0F);
            }
        }

        if (damageSource.getEntity() instanceof LivingEntity living &&
                damageSource.is(LibTags.DamageTypes.AS_MELEE_ATTACK) &&
                living.hasEffect(ModEffects.SHARPENED.get())
        ) {
            event.setPenetration(event.getPenetration() + 12);
        }

        if (damageSource instanceof AttachmentEntityDamageSource source) {
            event.setPenetration(event.getPenetration() + source.getArmorPenetration());
        }
    }

    @Diff
    @PortSubscribeEvent
    private static void potionColorCalculation(PotionColorCalculationEvent event) {
        List<MobEffectInstance> enabled = event.getEffects().stream().filter(instance -> ILibMobEffectInstance.of(instance).confluence$isEnabled()).toList();
        if (enabled.isEmpty()) {
            event.shouldHideParticles(true);
            event.setColor(0);
        } else if (enabled.size() != event.getEffects().size()) {
            event.setColor(PotionUtils.getColor(enabled));
        }
    }
}
