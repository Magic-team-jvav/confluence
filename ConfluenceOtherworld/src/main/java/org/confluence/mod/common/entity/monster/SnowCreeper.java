package org.confluence.mod.common.entity.monster;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.init.ModEffects;

import static org.confluence.mod.common.init.entity.MonsterEntities.SNOW_CREEPER_GOLEM;

public class SnowCreeper extends CombatMonster {
    public SnowCreeper(EntityType<? extends SnowCreeper> type, Level level) {
        super(type, level, Movement.WALK);
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Monster.class, true, this::canAttack));
    }

    private static final EntityDataAccessor<Boolean> FRIENDLY = SynchedEntityData.defineId(SnowCreeper.class, EntityDataSerializers.BOOLEAN);
    private int fuse;

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FRIENDLY, false);
    }

    public boolean isFriendly() {
        return getType() == SNOW_CREEPER_GOLEM.get() || entityData.get(FRIENDLY);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(FRIENDLY, tag.getBoolean("Friendly"));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Friendly", isFriendly());
    }

    @Override
    protected boolean usesSharedTargeting() {
        return !isFriendly();
    }

    @Override
    protected boolean canTargetPlayer(LivingEntity target) {
        return !isFriendly();
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        if (target instanceof SnowCreeper) return false;
        return isFriendly() == (target instanceof Enemy) && super.canAttack(target);
    }

    @Override
    protected void stopCombat() {
        super.stopCombat();
        fuse = 0;
    }

    @Override
    protected void fight(LivingEntity target) {
        approach(target, 1.5);
        if (distanceToSqr(target) > 9 || !hasLineOfSight(target)) {
            fuse = Math.max(0, fuse - 1);
            return;
        }
        ServerLevel server = (ServerLevel) level();
        server.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY(0.5), getZ(), 4, 0.4, 0.5, 0.4, 0.04);
        if (++fuse < 24) return;
        server.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY(), getZ(), 100, 1.5, 1, 1.5, 0.2);
        for (LivingEntity victim : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(4), this::canAttack)) {
            victim.addEffect(new MobEffectInstance(ModEffects.FROZEN, 80));
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 6));
            victim.setTicksFrozen(victim.getTicksRequiredToFreeze() + 100);
            doHurtTarget(victim);
        }
        discard();
    }
}
