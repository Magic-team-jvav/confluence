package org.confluence.mod.common.entity.projectile;

import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.common.init.ModEffects;
import org.confluence.mod.common.init.entity.ModEntities;

/// 灵液受重力影响且会被方块挡住，暗影焰可以穿墙。每道弹幕只命中同一实体一次。
public final class MonsterStreamProjectile extends StraightMonsterProjectile {
    private static final double ICHOR_GRAVITY = 0.16;
    private final IntSet struck = new IntOpenHashSet();

    public MonsterStreamProjectile(EntityType<? extends MonsterStreamProjectile> type, Level level) {
        super(type, level);
    }

    private boolean isIchor() {
        return getType() == ModEntities.HOSTILE_ICHOR_STREAM.get();
    }

    /// 灵液每刻先受重力再移动。按水平距离和高度差确定飞行时间，反推抵达目标时所需的初速度。
    public static Vec3 ichorVelocity(Vec3 offset) {
        double verticalTicks = Math.sqrt(2 * Math.abs(offset.y) / ICHOR_GRAVITY);
        double ticks = Math.ceil(Math.max(offset.horizontalDistance() / 1.25, verticalTicks + 4));
        return offset.scale(1 / ticks).add(0, ICHOR_GRAVITY * (ticks + 1) * 0.5, 0);
    }

    @Override
    protected Vec3 modifyVelocity(Vec3 velocity) {
        return isIchor() ? velocity.add(0, -ICHOR_GRAVITY, 0) : velocity;
    }

    @Override
    protected HitResult findImpact() {
        if (isIchor()) return super.findImpact();
        Vec3 end = position().add(getDeltaMovement());
        var hit = ProjectileUtil.getEntityHitResult(level(), this, position(), end, getBoundingBox().expandTowards(getDeltaMovement()).inflate(0.25), this::canHitEntity);
        return hit == null ? BlockHitResult.miss(end, Direction.UP, blockPosition()) : hit;
    }

    @Override
    public boolean canHitEntity(Entity target) {
        return !struck.contains(target.getId()) && super.canHitEntity(target);
    }

    @Override
    protected void finishEntityHit(EntityHitResult result) {
        struck.add(result.getEntity().getId());
    }

    @Override
    protected void onSuccessfulHit(Mob owner, LivingEntity target) {
        if (isIchor())
            target.addEffect(new MobEffectInstance(ModEffects.ICHOR.get(), LibUtils.switchByDifficulty(level(), 300, 600, 750)));
        else
            target.addEffect(new MobEffectInstance(ModEffects.CURSED.get(), LibUtils.switchByDifficulty(level(), 80, 160, 200)));
    }

    @Override
    public void tick() {
        Vec3 start = position();
        super.tick();
        if (!level().isClientSide) return;
        int steps = Math.max(1, (int) Math.ceil(start.distanceTo(position()) * 5));
        for (int i = 0; i < steps; i++) {
            Vec3 point = start.lerp(position(), (double) i / steps);
            level().addParticle(isIchor() ? ParticleTypes.DRIPPING_HONEY : ParticleTypes.WITCH, point.x, point.y, point.z, 0, 0, 0);
        }
    }
}
