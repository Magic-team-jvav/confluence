package org.confluence.mod.common.entity.projectile;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.init.entity.ModEntities;

public final class DungeonShot extends StraightMonsterProjectile implements ItemSupplier {
    public DungeonShot(EntityType<? extends DungeonShot> type, Level level) {
        super(type, level);
    }

    /// 从枪口向目标施加原有散布，伤害仍由射手注册项决定。
    public void fire(Mob owner, Vec3 muzzle, Vec3 aim, float damage, float speed, float spread) {
        configureAimed(owner, muzzle, aim.subtract(muzzle), damage, speed, spread, 100);
    }

    @Override
    public ItemStack getItem() {
        return (isRocket() ? Items.FIREWORK_ROCKET : Items.IRON_NUGGET).getDefaultInstance();
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide || isRemoved()) return;
        level().addParticle(isRocket() ? ParticleTypes.SMOKE : ParticleTypes.CRIT, getX(), getY(), getZ(), 0, 0, 0);
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        if (isRocket()) detonate(hit.getLocation());
        else super.onHitBlock(hit);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (isRocket()) detonate(hit.getLocation());
        else super.onHitEntity(hit);
    }

    private boolean isRocket() {
        return getType() == ModEntities.DUNGEON_ROCKET.get();
    }

    // 直击和溅射统一结算，避免重复命中或炸毁地牢。
    private void detonate(Vec3 center) {
        if (level() instanceof ServerLevel server && getOwner() instanceof Mob owner) {
            setPos(center);
            server.sendParticles(ParticleTypes.EXPLOSION, getX(), getY(), getZ(), 1, 0, 0, 0, 0);
            server.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1, 1);
            for (LivingEntity victim : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(2.5), this::canHitEntity)) {
                if (victim.getBoundingBox().distanceToSqr(center) <= 6.25)
                    victim.hurt(damageSources().mobProjectile(this, owner), getDamage());
            }
        }
        discard();
    }
}
