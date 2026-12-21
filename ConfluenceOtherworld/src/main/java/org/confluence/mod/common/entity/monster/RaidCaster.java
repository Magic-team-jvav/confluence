package org.confluence.mod.common.entity.monster;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.common.init.ModEffects;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.init.entity.MonsterEntities;

public final class RaidCaster extends CombatMonster {
    /// 雪云蓄积时发射寒冰弹，凝结后沿固定落点垂直下砸。
    private enum Cast {
        READY, BLIZZARD, FALLING_ICE, RAISE_PILLARS
    }

    private Cast cast = Cast.READY;
    private Vec3 impact;
    private int castTicks;
    private double height;

    public RaidCaster(EntityType<? extends RaidCaster> type, Level level) {
        super(type, level);
    }

    @Override
    protected void stopCombat() {
        super.stopCombat();
        cast = Cast.READY;
    }

    @Override
    protected void fight(LivingEntity target) {
        keepDistance(target, 7, 14);
        ServerLevel server = (ServerLevel) level();
        if (cast == Cast.READY) {
            if (cooldown > 0 || !hasLineOfSight(target) || distanceToSqr(target) > 400) return;
            castTicks = 0;
            if (getType() == MonsterEntities.ICEOLOGER.get()) {
                cast = Cast.BLIZZARD;
                height = 5;
                impact = target.position().add(position().subtract(target.position()).multiply(1, 0, 1).normalize().scale(2.5));
            } else {
                cast = Cast.RAISE_PILLARS;
                impact = target.position();
            }
        }
        castTicks++;
        switch (cast) {
            case BLIZZARD -> {
                Vec3 center = impact.add(0, height, 0);
                server.sendParticles(ParticleTypes.CLOUD, center.x, center.y, center.z, 14, 1, 0.15, 1, 0.01);
                server.sendParticles(ParticleTypes.SNOWFLAKE, center.x, center.y, center.z, 10, 1, 0.3, 1, 0.02);
                if (!clearPath(impact.add(0, 0.1, 0), center)) {
                    finishCast(10);
                    return;
                }
                if (castTicks % 8 == 0) {
                    var shard = ModEntities.FROST_BLAST.get().create(server);
                    if (shard != null) {
                        var velocity = target.getBoundingBox().getCenter().subtract(center).normalize().scale(0.8);
                        shard.configure(this, center, velocity, (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.4F, 40);
                        server.addFreshEntity(shard);
                    }
                }
                Vec3 delta = target.position().subtract(impact);
                if (castTicks >= 48 || delta.horizontalDistanceSqr() < 1.5 && delta.y >= -1 && delta.y < height) {
                    cast = Cast.FALLING_ICE;
                }
            }
            case FALLING_ICE -> {
                Vec3 start = impact.add(0, height, 0);
                height = Math.max(0, height - 1.25);
                var hit = server.clip(new ClipContext(start, impact.add(0, height, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
                if (hit.getType() != HitResult.Type.MISS) {
                    impact = hit.getLocation();
                    height = 0;
                }
                server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), impact.x, impact.y + height, impact.z, 50, 1, 0.25, 1, 0.01);
                server.sendParticles(ParticleTypes.SNOWFLAKE, impact.x, impact.y + height, impact.z, 64, 1.3, 0.25, 1.3, 0.05);
                if (height > 0) return;
                server.sendParticles(ParticleTypes.POOF, impact.x, impact.y, impact.z, 60, 2, 0.2, 2, 0.1);
                for (LivingEntity victim : server.getEntitiesOfClass(LivingEntity.class, new AABB(impact, impact).inflate(3.5, 2, 3.5), living -> LibEntityUtils.canMobHit(this, living))) {
                    if (!clearPath(impact.add(0, 0.1, 0), victim.getBoundingBox().getCenter()) || !doHurtTarget(victim))
                        continue;
                    victim.addEffect(new MobEffectInstance(ModEffects.STUN.get(), 40), this);
                }
                finishCast(70);
            }
            case RAISE_PILLARS -> {
                server.sendParticles(ParticleTypes.CRIT, impact.x, impact.y + 0.2, impact.z, 12, 1, 0.2, 1, 0.02);
                if (castTicks < 20) return;
                boolean explosive = random.nextBoolean();
                Vec3 normal = position().subtract(impact).with(Direction.Axis.Y, 0).normalize();
                Vec3 along = new Vec3(-normal.z, 0, normal.x);
                int raised = 0;
                for (int i = -1; i <= 1; i++) {
                    Vec3 offset = explosive ? normal.yRot((float) (i * 2 * Math.PI / 3)).scale(1.6) : normal.scale(1.5).add(along.scale(i * 1.45));
                    if (raisePillar(server, impact.add(offset), explosive)) raised++;
                }
                finishCast(raised == 0 ? 10 : 70);
            }
            default -> {}
        }
    }

    private boolean clearPath(Vec3 start, Vec3 end) {
        return level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    /// 从预定落点上下两格内寻找支撑面，按碰撞形状顶面贴合台阶与半砖。
    private boolean raisePillar(ServerLevel server, Vec3 point, boolean explosive) {
        var pillar = ModEntities.GEOMANCER_PILLAR.get().create(server);
        if (pillar == null) return false;
        BlockPos base = BlockPos.containing(point);
        for (int dy = 1; dy >= -3; dy--) {
            BlockPos pos = base.above(dy);
            var shape = server.getBlockState(pos).getCollisionShape(server, pos);
            if (shape.isEmpty()) continue;
            double y = pos.getY() + shape.max(Direction.Axis.Y);
            if (Math.abs(y - point.y) > 2) continue;
            pillar.moveTo(point.x, y, point.z);
            if (!server.noCollision(pillar) || server.noCollision(pillar, pillar.getBoundingBox().move(0, -0.05, 0)))
                continue;
            if (!server.getEntities(pillar, pillar.getBoundingBox(), LivingEntity.class::isInstance).isEmpty())
                continue;
            if (explosive) pillar.arm(this);
            return server.addFreshEntity(pillar);
        }
        return false;
    }

    private void finishCast(int delay) {
        cast = Cast.READY;
        cooldown = delay;
    }
}
