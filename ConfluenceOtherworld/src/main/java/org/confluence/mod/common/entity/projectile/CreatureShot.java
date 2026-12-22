package org.confluence.mod.common.entity.projectile;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.init.entity.ModEntities;

/// 由各生物注册项定义伤害。直击、范围爆炸和留场花苞走互斥的碰撞处理。
public final class CreatureShot extends StraightMonsterProjectile implements ItemSupplier {
    private LivingEntity target;
    private int plantedAt = -1;

    public CreatureShot(EntityType<? extends CreatureShot> type, Level level) {
        super(type, level);
    }

    /// @param origin   弹体从武器或发射部位离开的位置
    /// @param velocity 初始速度，单位为格每刻
    public static void launch(EntityType<CreatureShot> type, Mob owner, LivingEntity target, Vec3 origin, Vec3 velocity) {
        CreatureShot shot = type.create(owner.level());
        if (shot == null) return;
        shot.target = target;
        shot.configure(owner, origin, velocity, (float) owner.getAttributeValue(Attributes.ATTACK_DAMAGE), 160);
        owner.level().addFreshEntity(shot);
    }

    public static void shoot(EntityType<CreatureShot> type, Mob owner, LivingEntity target, double speed) {
        Vec3 aim = target.getBoundingBox().getCenter().subtract(owner.getEyePosition()).normalize();
        launch(type, owner, target, owner.getEyePosition().add(aim.scale(owner.getBbWidth() * 0.5)), aim.scale(speed));
    }

    @Override
    public ItemStack getItem() {
        var type = getType();
        if (type == ModEntities.GLARE_CRYSTAL.get())
            return Items.AMETHYST_SHARD.getDefaultInstance();
        if (type == ModEntities.BLAST_BOLT.get()) return Items.FIRE_CHARGE.getDefaultInstance();
        if (type == ModEntities.LEGION_BULLET.get()) return Items.IRON_NUGGET.getDefaultInstance();
        if (type == ModEntities.LEGION_SNOWBALL.get() || type == ModEntities.MELON_ICE_BALL.get())
            return Items.SNOWBALL.getDefaultInstance();
        if (type == ModEntities.PLANTERA_BUD.get()) return Items.PINK_TULIP.getDefaultInstance();
        if (type == ModEntities.BUD_PETAL.get()) return Items.PINK_PETALS.getDefaultInstance();
        if (type == ModEntities.BUD_THORN.get()) return Items.SWEET_BERRIES.getDefaultInstance();
        return Items.RED_DYE.getDefaultInstance();
    }

    @Override
    protected Vec3 modifyVelocity(Vec3 velocity) {
        if (plantedAt >= 0) return Vec3.ZERO;
        if (getType() == ModEntities.GLARE_CRYSTAL.get() && target != null && target.isAlive()) {
            return velocity.lerp(target.getBoundingBox().getCenter().subtract(position()).normalize().scale(0.55), 0.09);
        }
        if (getType() == ModEntities.PLANTERA_BUD.get() || getType() == ModEntities.BUD_THORN.get()
                || getType() == ModEntities.LEGION_SNOWBALL.get() || getType() == ModEntities.MELON_ICE_BALL.get())
            return velocity.add(0, -0.035, 0);
        return velocity;
    }

    @Override
    public void tick() {
        super.tick();
        if (isRemoved() || !(level() instanceof ServerLevel server) || plantedAt < 0) return;
        int age = tickCount - plantedAt;
        if (age >= 100 || !(getOwner() instanceof Mob mob) || !mob.isAlive()) {
            discard();
            return;
        }
        if (age % 20 != 0) return;
        if (age % 40 == 0) {
            server.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, getX(), getY(), getZ(), 36, 1.5, 0.6, 1.5, 0.02);
            for (LivingEntity victim : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(2), this::canHitEntity))
                victim.hurt(damageSources().mobProjectile(this, mob), getDamage());
            if (target != null && target.isAlive())
                launch(ModEntities.BUD_THORN.get(), mob, target, position(), target.position().subtract(position()).scale(0.05).add(0, 0.37, 0));
        } else {
            for (int i = 0; i < 8; i++)
                launch(ModEntities.BUD_PETAL.get(), mob, target, position(), new Vec3(0.45, 0, 0).yRot(i * Mth.PI / 4));
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (!specialImpact(hit.getLocation())) super.onHitEntity(hit);
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        if (!specialImpact(hit.getLocation())) super.onHitBlock(hit);
    }

    private boolean specialImpact(Vec3 point) {
        if (getType() == ModEntities.PLANTERA_BUD.get()) {
            if (plantedAt < 0) {
                plantedAt = tickCount;
                setPos(point.add(0, 0.18, 0));
                setDeltaMovement(Vec3.ZERO);
            }
            return true;
        }
        boolean ice = getType() == ModEntities.MELON_ICE_BALL.get();
        if (!ice && getType() != ModEntities.BLAST_BOLT.get()) return false;
        setPos(point);
        if (level() instanceof ServerLevel server && getOwner() instanceof Mob mob) {
            server.sendParticles(ice ? ParticleTypes.SNOWFLAKE : ParticleTypes.EXPLOSION, getX(), getY(), getZ(), ice ? 20 : 1, 0.4, 0.4, 0.4, 0.05);
            for (LivingEntity victim : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(ice ? 2.5 : 1.5), this::canHitEntity))
                victim.hurt(damageSources().mobProjectile(this, mob), getDamage());
        }
        discard();
        return true;
    }

    @Override
    protected boolean ownsBlockImpactMovement(BlockHitResult hit) {
        return plantedAt >= 0;
    }

    @Override
    protected boolean ownsEntityImpactMovement(EntityHitResult hit) {
        return plantedAt >= 0;
    }
}
