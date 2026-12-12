package org.confluence.mod.common.event.game.entity;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import org.confluence.lib.api.entity.Boss;
import org.confluence.lib.common.LibDamageTypes;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.api.event.player.MinecartAbilityEvent;
import org.confluence.mod.common.ModCommonConfigs;
import org.confluence.mod.common.attachment.ExtraInventory;
import org.confluence.mod.common.attachment.PlayerSpecialData;
import org.confluence.mod.common.data.map.GamePhase2AttributeModifiers;
import org.confluence.mod.common.data.spawner.NPCSpawner;
import org.confluence.mod.common.entity.boss.BossMultiplayerEnhancement;
import org.confluence.mod.common.entity.boss.BossProjectileReflection;
import org.confluence.mod.common.entity.boss.Skeletron;
import org.confluence.mod.common.entity.monster.MonsterAttributeScaling;
import org.confluence.mod.common.entity.monster.difficulty.CreatureDifficultyScaling;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.confluence.mod.common.entity.npc.OldManNPC;
import org.confluence.mod.common.entity.projectile.FireworksRocketProjectile;
import org.confluence.mod.common.init.ModEffects;
import org.confluence.mod.common.init.ModTags;
import org.confluence.mod.common.init.armor.ModArmorBonus;
import org.confluence.mod.common.soulcerer.artifact.ArtifactEffects;
import org.confluence.mod.mixed.ILivingEntity;
import org.confluence.mod.mixed.Immunity;
import org.confluence.mod.util.AchievementUtils;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.event.PortEventHandler;
import org.mesdag.portlib.event.entity.PortEntityInvulnerabilityCheckEvent;

public final class EntityEvents {
    private static void projectileImpact(ProjectileImpactEvent event) {
        if (!event.isCanceled() && event.getRayTraceResult() instanceof EntityHitResult hit
                && BossProjectileReflection.reflect(event.getProjectile(), hit.getEntity()))
            event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
    }

    public static void init() {
        PortEventHandler.addListener(EntityEvents::joinLevel);
        PortEventHandler.addListener(EntityEvents::leaveLevel);
        PortEventHandler.addListener(EntityEvents::mount);
        PortEventHandler.addListener(EntityEvents::invulnerabilityCheck);
        PortEventHandler.addListener(EntityEvents::projectileImpact);
    }

    /// 统一处理所有生成路径最终都会触发的实体加入事件。
    ///
    /// 从区块存档恢复的 Boss 不应再次发送苏醒消息。多人强化则始终进行
    /// 一次幂等检查，以兼容未经过 {@code finalizeSpawn} 的脚本生成和直接
    /// {@code addFreshEntity} 路径。
    private static void joinLevel(EntityJoinLevelEvent event) {
        Entity entity = event.getEntity();
        /// 烟火之箭：被法器标记的下一支箭整支替换成烟花火箭射弹（箭矢本身不再存在）。
        if (!event.isCanceled() && !event.loadedFromDisk() && entity instanceof AbstractArrow arrow
                && arrow.getOwner() instanceof ServerPlayer owner && !arrow.level().isClientSide
                && ArtifactEffects.takeFireworkPayload(owner)) {
            event.setCanceled(true);
            arrow.discard();
            arrow.level().addFreshEntity(new FireworksRocketProjectile(arrow));
        }
        if (!event.isCanceled() && entity instanceof LivingEntity living) {
            if (CreatureDifficultyScaling.isManaged(living)) {
                GamePhase2AttributeModifiers.applyModifiers(living, !event.loadedFromDisk());
            }
            CreatureDifficultyScaling.apply(living, !event.loadedFromDisk());
            MonsterAttributeScaling.apply(living, !event.loadedFromDisk());
        }
        if (!(entity instanceof Boss boss) || entity.level().isClientSide) {
            return;
        }
        if (!event.loadedFromDisk()) {
            Boss.sendBossSpawnMessage(entity);
        }
        if (boss.isMainBody() && boss.shouldEnhanceMultiplayer() && entity instanceof LivingEntity living) {
            BossMultiplayerEnhancement.apply(living, !event.loadedFromDisk());
        }
    }

    private static void leaveLevel(EntityLeaveLevelEvent event) {
        Entity entity = event.getEntity();
        if (!event.getLevel().isClientSide && (entity instanceof OldManNPC || entity instanceof Skeletron)
                && entity.getRemovalReason() != null && entity.getRemovalReason().shouldDestroy()) {
            NPCSpawner.INSTANCE.dungeonEntityRemoved(entity);
        }
    }

    private static void mount(EntityMountEvent event) {
        Entity beingMounted = event.getEntityBeingMounted();
        if (beingMounted.isRemoved() || !(event.getEntityMounting() instanceof ServerPlayer player)) {
            return;
        }
        if (beingMounted instanceof LivingEntity) {
            AchievementUtils.awardAchievement(player, "the_cavalry");
        }
        if (ModCommonConfigs.RIGHT_CLICK_RIDE_MINECART.get() && event.isDismounting() && beingMounted instanceof AbstractMinecart minecart) {
            MinecartAbilityEvent.DismountOnMinecart e = PortEventHandler.postEventWithReturn(new MinecartAbilityEvent.DismountOnMinecart(player, minecart));
            ItemStack itemStack = e.getMinecartItem();
            if (e.isCanceled() || itemStack == null) return;
            ExtraInventory extraInventory = ExtraInventory.of(player);
            if (extraInventory.getMinecart(false).isEmpty()) {
                extraInventory.setEquipment(ExtraInventory.MINECART_INDEX, itemStack, false);
            } else if (!player.addItem(itemStack)) {
                player.drop(itemStack, false);
            }
            player.vehicle = null;
            minecart.removePassenger(player);
            minecart.discard();
            event.setCanceled(true);
        }
    }

    private static void invulnerabilityCheck(PortEntityInvulnerabilityCheckEvent event) {
        if (event.isInvulnerable() || !(event.getEntity() instanceof LivingEntity victim)) return;
        if (ILivingEntity.of(victim).confluence$getExtraInvulnerableTicks() > 0) return;

        DamageSource damageSource = event.getSource();
        if (damageSource.is(DamageTypes.FELL_OUT_OF_WORLD) || damageSource.is(DamageTypes.GENERIC_KILL)) {
            return;
        }
        if (victim.hasEffect(ModEffects.THE_TONGUE.get())) {
            event.setInvulnerable(true);
            return;
        }
        @Nullable Entity attacker = damageSource.getEntity();

        if (damageSource.is(LibDamageTypes.BOULDER) && victim.getType().is(Tags.EntityTypes.BOSSES)) {
            event.setInvulnerable(true);
            return;
        }
        if ((attacker == null || !attacker.getType().is(Tags.EntityTypes.BOSSES)) && victim.hasEffect(ModEffects.SHIMMER.get())) {
            event.setInvulnerable(true);
            return;
        }
        if (damageSource.is(DamageTypeTags.IS_FIRE)) {
            if (victim.getVehicle() instanceof org.confluence.mod.common.entity.mount.RideableLavaSharkMountEntity) {
                victim.clearFire();
                event.setInvulnerable(true);
                return;
            }
            if (victim.hasEffect(ModEffects.OBSIDIAN_SKIN.get()) || (victim instanceof Player player && ModArmorBonus.hasType(player, ModArmorBonus.LAVA$IMMUNE))) {
                victim.clearFire();
                event.setInvulnerable(true);
                return;
            }
        }
        if (attacker instanceof Player player && !PlayerSpecialData.of(player).isCouldHurtCritters() && !victim.getType().is(ModTags.EntityTypes.CRITTER_COMPANIONSHIP_BLACKLIST) &&
                (LibEntityUtils.isAnimal(victim) || victim.getType().is(ModTags.EntityTypes.CRITTER_COMPANIONSHIP_WHITELIST))
        ) {
            event.setInvulnerable(true);
            return;
        }
        if (attacker instanceof Player a &&
                victim instanceof Player v &&
                (!PlayerSpecialData.of(a).isPvP() || !PlayerSpecialData.of(v).isPvP())
        ) {
            event.setInvulnerable(true);
            return;
        }
        if ((victim instanceof Villager ? ModCommonConfigs.VILLAGER_INVULNERABLE_TO_PLAYER.get() :
                ModCommonConfigs.NPC_INVULNERABLE_TO_PLAYER.get() && (victim instanceof BaseNPC || victim.getType().is(ModTags.EntityTypes.NPC_INVULNERABLE_TO_PLAYER))) &&
                LibEntityUtils.getOwner(damageSource) instanceof Player player &&
                !player.isCreative()
        ) {
            event.setInvulnerable(true);
            return;
        }
        if (Immunity.isActive(Immunity.getCause(event.getSource()), victim)) {
            event.setInvulnerable(true);
        }
    }
}
