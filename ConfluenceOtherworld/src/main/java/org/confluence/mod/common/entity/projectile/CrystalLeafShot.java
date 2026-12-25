package org.confluence.mod.common.entity.projectile;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.common.LibDamageTypes;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.common.init.entity.ModEntities;

/// 叶状水晶射出的绿色晶体：直线飞行、穿透方块、不会追踪。
///
/// `Projectile` 基类只处理归属，移动与命中由这里自行完成。
/// 固定 26 点伤害与 0.9 击退，不继承玩家伤害加成，也不会暴击。
public class CrystalLeafShot extends Projectile {
    public static final float DAMAGE = 26.0F;
    public static final float KNOCKBACK = 0.9F;
    /// 飞行速度（格/刻）。
    private static final double SPEED = 1.5;
    /// 最长存在时间（刻）。
    private static final int MAX_LIFETIME = 100;

    public CrystalLeafShot(EntityType<? extends CrystalLeafShot> type, Level level) {
        super(type, level);
        setNoGravity(true);
        setInvulnerable(true);
        this.noPhysics = true;
    }

    public CrystalLeafShot(Player owner, Vec3 origin, Vec3 direction) {
        this(ModEntities.CRYSTAL_LEAF_SHOT.get(), owner.level());
        setOwner(owner);
        setPos(origin);
        setDeltaMovement(direction.normalize().scale(SPEED));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    public void tick() {
        super.tick();
        if (tickCount > MAX_LIFETIME) {
            discard();
            return;
        }
        Vec3 movement = getDeltaMovement();
        Vec3 from = position();
        Vec3 to = from.add(movement);
        if (!level().isClientSide) {
            EntityHitResult hitResult = ProjectileUtil.getEntityHitResult(this, from, to,
                    getBoundingBox().expandTowards(movement).inflate(1.0), this::canHitEntity, from.distanceToSqr(to));
            if (hitResult != null) {
                onHitEntity(hitResult);
                if (isRemoved()) return;
            }
        }
        setPos(to);
        updateRotation();
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        if (!(getOwner() instanceof Player player)) return false;
        if (target instanceof CrystalLeafEntity || target instanceof CrystalLeafShot) return false;
        if (target.isSpectator() || !target.isPickable()) return false;
        if (target instanceof Player other && (other.isCreative() || other.isSpectator())) return false;
        return LibEntityUtils.canHit(player, target);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (!level().isClientSide) {
            Entity rawTarget = result.getEntity();
            LivingEntity victim = rawTarget instanceof LivingEntity living ? living : LibEntityUtils.effectTarget(rawTarget);
            if (victim != null && getOwner() instanceof ServerPlayer player && LibEntityUtils.canHit(player, rawTarget)) {
                victim.setLastHurtByMob(player);
                DamageSource source = LibDamageTypes.of(level(), LibDamageTypes.MAGICAL_PROJECTILE, this, null);
                if (victim.hurt(source, DAMAGE)) {
                    Vec3 movement = getDeltaMovement();
                    if (movement.lengthSqr() > 1.0E-8) {
                        Vec3 direction = movement.normalize();
                        victim.knockback(KNOCKBACK, -direction.x, -direction.z);
                    }
                }
            }
        }
        discard();
    }

    /// 叶状水晶射击会穿过方块。
    @Override
    protected void onHitBlock(BlockHitResult result) {}

    @Override
    public boolean isPickable() {
        return false;
    }
}
