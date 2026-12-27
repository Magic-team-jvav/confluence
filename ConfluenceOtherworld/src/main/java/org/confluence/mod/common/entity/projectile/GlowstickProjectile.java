package org.confluence.mod.common.entity.projectile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.confluence.lib.util.LibMathUtils;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.init.item.ConsumableItems;
import org.confluence.mod.common.item.common.GlowstickItem;
import org.confluence.mod.common.item.common.GlowstickItem.Hover;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class GlowstickProjectile extends ThrowableItemProjectile {
    /// 棒心与碰撞面的间距，单位为格，避免反弹后立即再次撞上同一面。
    private static final double SURFACE_OFFSET = 0.07;
    /// 狭缝中的相对面可能反复在原地命中，达到上限就留在最后一次接触点。
    private static final int MAX_IMPACTS_PER_TICK = 8;

    private final List<Vec3> trail = new ArrayList<>();
    /// 原版按碰撞后的速度继续移动，下一刻才生效的速度留到 super.tick() 结束后补入。
    private @Nullable Vec3 deferredVelocity;

    public GlowstickProjectile(EntityType<? extends GlowstickProjectile> type, Level level) {
        super(type, level);
    }

    public GlowstickProjectile(LivingEntity owner) {
        super(ModEntities.GLOWSTICK.get(), owner, owner.level());
    }

    /// 按同步的物品栈取注册参数，缺失或无效时使用普通荧光棒。
    public GlowstickItem glowstick() {
        return getItemRaw().getItem() instanceof GlowstickItem stick ? stick : ConsumableItems.GLOWSTICK.get();
    }

    public List<Vec3> getTrail() {
        return trail;
    }

    @Override
    public void tick() {
        GlowstickItem stick = glowstick();
        if (!level().isClientSide && expired(stick)) {
            discard();
            return;
        }

        if (level().isClientSide && stick.rainbow != null && stick.rainbow.trailLength() > 0) {
            if (isNoGravity()) {
                if (!trail.isEmpty()) trail.remove(0);
            } else {
                if (trail.size() >= stick.rainbow.trailLength()) {
                    trail.remove(0);
                }
                trail.add(position());
            }
        }

        // 悬停阶段自行控制升力，跳过投掷物的水阻和气泡逻辑。
        if (stick.hover != null && isNoGravity()) {
            baseTick();
            if (!isResting()) riseToHover(stick.hover);
            return;
        }
        if (isResting()) {
            baseTick();
            if (!level().isClientSide && !hasSupport()) {
                setNoGravity(false);
                this.hasImpulse = true;
            }
            return;
        }

        super.tick();
        if (deferredVelocity != null) {
            setDeltaMovement(getDeltaMovement().add(deferredVelocity));
            this.deferredVelocity = null;
        }
    }

    @Override
    public boolean isPickable() {
        return isAlive() && isResting() && !expired(glowstick());
    }

    @Override
    public float getPickRadius() {
        return 0.15F;
    }

    @Override
    public boolean canBeHitByProjectile() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    /// 停稳后仅投掷者可右键取回，服务端与准星选取使用同一判定。
    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!isPickable() || !ownedBy(player)) return InteractionResult.PASS;
        if (!level().isClientSide) {
            ItemEntity drop = spawnAtLocation(getItem().copyWithCount(1));
            if (drop != null) drop.setTarget(player.getUUID());
            discard();
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean isPushedByFluid() {
        return !isNoGravity();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("ProjectileAge", tickCount);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.tickCount = Math.max(0, tag.getInt("ProjectileAge"));
    }

    @Override
    protected Item getDefaultItem() {
        return ConsumableItems.GLOWSTICK.get();
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return false;
    }

    @Override
    protected float getGravity() {
        return tickCount < 2 ? 0 : glowstick().flight.gravity();
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        GlowstickItem stick = glowstick();
        this.hasImpulse = true;
        Vec3 start = position();
        Vec3 velocity = getDeltaMovement();
        double remaining = 1;
        int impacts = 0;
        // 同一刻可能先碰侧壁再碰底。按实际命中点扣除飞行时间，棒身与墙面的间距不计入路程。
        do {
            if (hit.isInside()) {
                hit = resolveEntryFace(hit, start, velocity);
            }
            Direction face = hit.getDirection();
            if (stick.hover != null) {
                beginHover(hit.getLocation(), face, stick.hover);
                return;
            }
            Vec3 contact = hit.getLocation().relative(face, SURFACE_OFFSET);
            if (stick.sticky) {
                setPos(contact);
                rest(face);
                return;
            }

            double speedSqr = velocity.lengthSqr();
            double elapsed = speedSqr > 1.0E-12 ? hit.getLocation().subtract(start).dot(velocity) / speedSqr : remaining;
            remaining -= Mth.clamp(elapsed, 0.0, remaining);
            velocity = rebound(stick, velocity, face, start.y - contact.y);
            start = contact;
            if (face == Direction.UP && velocity.y == 0 && velocity.horizontalDistanceSqr() < 0.0016) {
                setPos(contact);
                rest(face);
                return;
            }
            if (++impacts >= MAX_IMPACTS_PER_TICK || remaining <= 0 || velocity.lengthSqr() < 1.0E-12) {
                remaining = 0;
                break;
            }
            Vec3 end = start.add(velocity.scale(remaining));
            hit = level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        } while (hit.getType() == HitResult.Type.BLOCK);

        setPos(start);
        // 原版负责最后一段位移并施加一次重力和阻力。补入下一刻的速度也要计入同样的阻力。
        float drag = isInWater() ? 0.8F : 0.99F;
        this.deferredVelocity = velocity.scale((1 - remaining) * drag);
        setDeltaMovement(velocity.scale(remaining));
    }

    @Override
    protected void updateRotation() {
        if (!isNoGravity()) super.updateRotation();
    }

    /// 起点恰好在方块面上时，原版会按速度最大分量推断命中面。沿来路回退一个棒身半径，
    /// 只与被命中的形状重新求交，避免斜向下擦墙时误判为触底。
    private BlockHitResult resolveEntryFace(BlockHitResult hit, Vec3 start, Vec3 velocity) {
        BlockPos pos = hit.getBlockPos();
        VoxelShape shape = level().getBlockState(pos).getCollisionShape(level(), pos, CollisionContext.of(this));
        Vec3 from = start.subtract(velocity.normalize().scale(SURFACE_OFFSET));
        BlockHitResult entry = shape.clip(from, hit.getLocation(), pos);
        return entry != null && !entry.isInside() ? entry : hit;
    }

    private static Vec3 rebound(GlowstickItem stick, Vec3 incoming, Direction face, double fall) {
        double speed = Math.abs(incoming.get(face.getAxis()));
        double bounce = speed > stick.minBounceSpeed ? stick.bounce : 0;
        if (face != Direction.UP) {
            return LibMathUtils.relativeScale(incoming, face.getAxis(), -bounce);
        }
        // 从本段的落差计算触地速度，扣除半刻重力，避免低速反弹凭空增高。
        double gravity = stick.flight.gravity();
        double down = Math.max(0, -incoming.y - gravity * 0.5);
        double up = Math.sqrt(Math.max(0, down * down + 2 * gravity * fall)) * bounce - gravity * 0.5;
        return up > 0.065 ? new Vec3(incoming.x, up, incoming.z) : incoming.multiply(0.82, 0, 0.82);
    }

    /// 以命中点为基准找出棒身能放下的高度范围，避免在墙角和半砖缝中从天花板内部开始上升。
    private void beginHover(Vec3 hit, Direction face, Hover hover) {
        double clearance = hover.clearance();
        boolean wall = face.getAxis().isHorizontal();
        Vec3 center = wall ? hit.relative(face, clearance) : hit;
        AABB slice = new AABB(center, center).inflate(clearance, 0, clearance);
        double height = 2 * clearance;
        Iterable<VoxelShape> shapes = level().getBlockCollisions(this, slice.inflate(0, height, 0));
        double min = Shapes.collide(Direction.Axis.Y, slice, shapes, -height) + clearance;
        double max = Shapes.collide(Direction.Axis.Y, slice, shapes, height) - clearance;
        // 放不下完整模型时停在间隙中央。
        double offset = min > max ? (min + max) * 0.5 : Mth.clamp(0.0, min, max);
        setPos(center.add(0, offset, 0));
        rest(face);
        if (face == Direction.DOWN || min > max || max <= 0) return;
        // 按等比衰减的总位移反推初速，撞侧墙时额外向外漂移。
        Vec3 drift = wall ? Vec3.ZERO.relative(face, hover.drift()) : Vec3.ZERO;
        this.deferredVelocity = drift.add(0, hover.height() - offset, 0).scale(1 - hover.drag());
    }

    /// 用旋转中的模型尺寸逐刻检测实心碰撞面。水面不会挡住上升，斜向贴墙时仍可继续向上。
    private void riseToHover(Hover hover) {
        Vec3 velocity = getDeltaMovement();
        AABB bounds = new AABB(position(), position()).inflate(hover.clearance());
        Vec3 step = Entity.collideBoundingBox(this, velocity, bounds, level(), List.of());
        setPos(position().add(step));
        Vec3 next = step.scale(hover.drag());
        if (step.y < velocity.y || next.y < 0.005) {
            rest(Direction.UP);
            this.hasImpulse = true;
        } else {
            setDeltaMovement(next);
        }
    }

    /// 落地、粘附或仙灵悬停后才静止。反弹顶点速度很小，仍属于飞行阶段。
    private boolean isResting() {
        return isNoGravity() && getDeltaMovement().lengthSqr() < 1.0E-6;
    }

    private boolean expired(GlowstickItem stick) {
        return tickCount >= stick.lifetime;
    }

    private void rest(Direction face) {
        if (face.getAxis().isHorizontal()) setYRot(-face.toYRot());
        setDeltaMovement(Vec3.ZERO);
        setNoGravity(true);
    }

    private boolean hasSupport() {
        AABB contact = new AABB(position(), position()).inflate(SURFACE_OFFSET + 0.01);
        return level().getBlockCollisions(this, contact).iterator().hasNext();
    }
}
