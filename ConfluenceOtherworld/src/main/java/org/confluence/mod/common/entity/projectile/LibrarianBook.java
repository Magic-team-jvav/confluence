package org.confluence.mod.common.entity.projectile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.entity.monster.LibrarianSkeleton;
import org.jetbrains.annotations.Nullable;

public final class LibrarianBook extends StraightMonsterProjectile implements ItemSupplier {
    private static final int RISE_TICKS = 15;
    private @Nullable LivingEntity target;

    public LibrarianBook(EntityType<? extends LibrarianBook> type, Level level) {
        super(type, level);
    }

    @Override
    public void configure(Mob owner, LivingEntity target, float damage) {
        Vec3 origin = owner instanceof LibrarianSkeleton librarian ? librarian.bookOrigin() : owner.getEyePosition();
        configure(owner, origin, new Vec3(0, 0.35, 0), damage, 140);
        this.target = target;
    }

    @Override
    public ItemStack getItem() {
        return Items.BOOK.getDefaultInstance();
    }

    @Override
    protected Vec3 modifyVelocity(Vec3 velocity) {
        if (level().isClientSide)
            level().addParticle(ParticleTypes.ENCHANT, getX(), getY(), getZ(), 0, 0.1, 0);
        if (tickCount < RISE_TICKS) return velocity.scale(0.857375);
        if (tickCount == RISE_TICKS && !level().isClientSide) {
            if (target == null || !target.isAlive() || target.level() != level()) {
                discard();
                return Vec3.ZERO;
            }
            Vec3 aim = target.getBoundingBox().getCenter().subtract(position());
            this.target = null;
            this.hasImpulse = true;
            return aim.normalize().scale(0.85);
        }
        return velocity;
    }

    // 起飞阶段无伤害，释放后只检测实体，允许穿过书架与墙壁。
    @Override
    protected HitResult findImpact() {
        Vec3 velocity = getDeltaMovement();
        Vec3 end = position().add(velocity);
        if (tickCount >= RISE_TICKS) {
            var hit = ProjectileUtil.getEntityHitResult(level(), this, position(), end, getBoundingBox().expandTowards(velocity).inflate(1), this::canHitEntity);
            if (hit != null) return hit;
        }
        return BlockHitResult.miss(end, Direction.UP, BlockPos.containing(end));
    }
}
