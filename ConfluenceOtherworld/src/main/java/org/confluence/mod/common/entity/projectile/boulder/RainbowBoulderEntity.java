package org.confluence.mod.common.entity.projectile.boulder;

import PortLib.extensions.java.util.List.PortListExtension;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import org.confluence.lib.api.entity.Boss;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.lib.util.LibEntityUtils.TargetPolicy;
import org.confluence.lib.util.LibEntityUtils.WeaponTargeting;
import org.confluence.lib.util.LibMathUtils;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.util.AchievementUtils;
import org.confluence.terra_curio.common.TCCommonConfigs;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

// TODO 彩虹
public class RainbowBoulderEntity extends BoulderEntity {
    private static final WeaponTargeting TARGETING = new WeaponTargeting(TargetPolicy.ENEMY_ONLY);

    private Player protectedPlayer = null;
    private Object target = null;
    private BlockPos targetPos = null;
    private final List<Vec3> trails = new ArrayList<>();
    private List<Entity> cachedEnemies = new ArrayList<>();
    private final List<BlockPos> cachedRareBlocks = new ArrayList<>();
    private int glowingColor;

    public RainbowBoulderEntity(EntityType<? extends BoulderEntity> entityType, Level level) {
        super(entityType, level);
    }


    public RainbowBoulderEntity(Level level, Vec3 pos, BlockState blockState) {
        super(ModEntities.RAINBOW_BOULDER.get(), level, pos, blockState);
        minRemoveSpeed = 0;
        setNoGravity(true);
    }

    @Override
    public void onRemove() {
        super.onRemove();
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
    }

    @Override
    public void targetTo(@Nullable Entity entity) {
        if (entity instanceof Player) {
            return;
        }
        setDeltaMovement(Vec3.ZERO);
        Vec3 vec3 = entity == null ? Vec3.ZERO : entity.position().subtract(position());
        vec3 = new Vec3(vec3.x, vec3.y, vec3.z).normalize();
        setYRot((float) (Mth.atan2(vec3.x, vec3.z) * Mth.RAD_TO_DEG));
        setDeltaMovement(vec3.scale(speed));
        this.yRotO = getYRot();
    }

    public void targetToBlock(@Nullable BlockPos pos) {
        if (pos == null) return;
        setDeltaMovement(Vec3.ZERO);
        Vec3 targetCenter = Vec3.atCenterOf(pos);
        Vec3 dir = targetCenter.subtract(position()).normalize();
        setYRot((float) (Mth.atan2(dir.x, dir.z) * Mth.RAD_TO_DEG));
        setDeltaMovement(dir.scale(speed));
        this.yRotO = getYRot();
    }

    @Override
    public void tick() {
        super.tick();
        this.saveTrailPos();

        if (protectedPlayer == null) {
            Player player = level().getNearestPlayer(this.getX(), this.getY(), this.getZ(), 256, e -> true);
            if (player == null) {
                onRemove();
                return;
            } else {
                protectedPlayer = player;
            }
        }


        if (targetPos != null) {
            double distance = position().subtract(targetPos.getCenter()).length();
            noPhysics = distance > 1.0;
        } else {
            noPhysics = true;
        }

        if (target instanceof Entity entityTarget) {
            if (!TARGETING.canKeep(protectedPlayer, entityTarget)) {
                target = null;
                targetPos = null;
            } else {
                targetTo(entityTarget);
            }
        } else if (target instanceof BlockState stateTarget) {
            if (targetPos == null || !level().getBlockState(targetPos).equals(stateTarget) || stateTarget.isAir()) {
                target = null;
                targetPos = null;
            } else {
                targetToBlock(targetPos);
            }
        }

        if (protectedPlayer != null && target == null) {
            if (tickCount % 100 == 0) {
                AABB area = new AABB(protectedPlayer.blockPosition()).inflate(64);
                cachedEnemies = LibEntityUtils.queryHitCandidates(level(), null, area, e -> TARGETING.canAcquire(protectedPlayer, e));

                cachedRareBlocks.clear();
                BlockPos.betweenClosedStream(area).forEach(pos -> {
                    BlockState state = level().getBlockState(pos);
                    if (TCCommonConfigs.getRareBlocks().containsKey(state)) {
                        cachedRareBlocks.add(pos.immutable());
                    }
                });
            }

            cachedEnemies.removeIf(entity -> !TARGETING.canAcquire(protectedPlayer, entity));
            if (!cachedEnemies.isEmpty() && (cachedRareBlocks.isEmpty() || level().random.nextBoolean())) {
                target = cachedEnemies.get(level().random.nextInt(cachedEnemies.size()));
                targetTo((Entity) target);
            } else if (!cachedRareBlocks.isEmpty()) {
                BlockPos pos = cachedRareBlocks.get(level().random.nextInt(cachedRareBlocks.size()));
                targetPos = pos.immutable();
                target = level().getBlockState(pos);
                targetToBlock(pos);
            }
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer serverPlayer) {
        AchievementUtils.awardAchievement(serverPlayer, "fortune_favors_the_bould");
    }

    @Override
    protected void onHit(Vec3 deltaMovement) {
        if (this.noPhysics) {
            deltaMovement = deltaMovement.add(
                    Mth.sign(deltaMovement.x) * radius,
                    Mth.sign(deltaMovement.y) * radius,
                    Mth.sign(deltaMovement.z) * radius
            );
            Vec3 start = position();
            Vec3 end = start.add(deltaMovement);

            BlockHitResult blockHit = level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (blockHit.getType() != HitResult.Type.MISS) {
                if (level().random.nextFloat() < 0.3f) {
                    onHitBlock(blockHit);
                }
            }

            EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                    level(), this, start, end,
                    getBoundingBox().expandTowards(deltaMovement).inflate(1.0),
                    this::canHitEntity
            );
            if (entityHit != null) {
                onHitEntity(entityHit);
            }
        } else {
            super.onHit(deltaMovement);
        }
        updateColor();
    }

    @Override
    protected void onHitEntity(EntityHitResult entityHitResult) {
        if (entityHitResult.getEntity() instanceof Boss) {
            onRemove();
            return;
        }
        if (!(entityHitResult.getEntity() instanceof Player)) {
            super.onHitEntity(entityHitResult);
        }
        target = null;
    }

    @Override
    protected void onHitBlock(BlockHitResult blockHitResult) {
        super.onHitBlock(blockHitResult);
        Direction direction = blockHitResult.getDirection();
        float x = (level().random.nextBoolean() ? 1 : -1) * (level().random.nextFloat() * 0.5f + 0.5f);
        float z = (level().random.nextBoolean() ? 1 : -1) * (level().random.nextFloat() * 0.5f + 0.5f);
        if (direction == Direction.UP) {
            setDeltaMovement(x, 1.5f, z);
        } else if (direction == Direction.DOWN) {
            setDeltaMovement(x, -1.5f, z);
        } else {
            Vec3 motion = LibMathUtils.relativeScale(getDeltaMovement(), blockHitResult.getDirection().getAxis(), -bounceFactor);
            setDeltaMovement(motion);
        }
//        if (targetPos != null) {
//            if (targetPos.equals(blockHitResult.getBlockPos())) {
//                IntegerRGB rgb = IntegerRGB.of(getGlowingColor());
//                DebugBlocksHelper.Singleton().addDebugBlock(targetPos, new DebugBlocksHelper.DebugInfo(rgb.red(), rgb.green(), rgb.blue(), 200));
//            }
//        }
        target = null;
        targetPos = null;
    }

    @Override
    protected void verticalHitBlock(BlockHitResult blockHitResult, Direction direction) {

    }

    @Override
    protected void horizontalHitBlock(BlockHitResult blockHitResult, Direction direction) {

    }

    private void saveTrailPos() {
        if (this.level().isClientSide) {
            Vec3 currentPos = this.position();

            if (trails.isEmpty()) {
                PortListExtension.addLast(trails, currentPos);
            }

            Vec3 lastPos = PortListExtension.getLast(trails);
            double dist = lastPos.distanceTo(currentPos);

            double spacing = 0.4;
            if (dist > spacing) {
                int steps = Mth.floor(dist / spacing);
                Vec3 delta = currentPos.subtract(lastPos).scale(1.0 / steps);
                for (int i = 1; i <= steps; i++) {
                    PortListExtension.addLast(trails, lastPos.add(delta.scale(i)));
                }
            } else {
                PortListExtension.addLast(trails, currentPos);
            }

            while (trails.size() > 20) {
                PortListExtension.removeFirst(trails);
            }
        }
    }

    private void updateColor() {
        float hue = (this.tickCount % 360) / 360.0f;
        this.glowingColor = Mth.hsvToRgb(hue, 1.0f, 1.0f);
    }

    public int getGlowingColor() {
        return glowingColor;
    }

    public List<Vec3> getTrails() {
        return trails;
    }

    @Override
    public boolean isCurrentlyGlowing() {
        return true;
    }

    @Override
    public int getTeamColor() {
        return getGlowingColor();
    }
}
