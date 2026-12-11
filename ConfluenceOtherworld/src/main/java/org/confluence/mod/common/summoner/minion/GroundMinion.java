package org.confluence.mod.common.summoner.minion;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.RegistryObject;
import org.confluence.mod.common.summoner.LyraStreamCodecs;
import org.confluence.mod.common.summoner.attachmentEntity.AttachmentEntityType;
import org.confluence.mod.common.summoner.attachmentEntity.IBlockCollision;
import org.confluence.mod.common.summoner.attachmentEntity.PathNode;
import org.confluence.mod.common.summoner.attachmentEntity.SyncFieldDispatcher;
import org.jetbrains.annotations.NotNull;

/**
 * 地面召唤物基类：位置即脚下，内置水平移动与飞行移动。
 */
public abstract class GroundMinion extends MomentumMinion implements IBlockCollision<GroundMinion> {

    private boolean flying = false;
    private boolean isWalking = false;
    private boolean onGround = false;

    public GroundMinion(RegistryObject<? extends AttachmentEntityType<?>> type) {
        super(type);
    }

    @Override
    protected void registerSyncFields(SyncFieldDispatcher fields) {
        super.registerSyncFields(fields);
        fields.field(LyraStreamCodecs.BOOL, this::isWalking, this::setWalking);
        fields.field(LyraStreamCodecs.BOOL, this::isFlying, this::setFlying);
    }

    @Override
    public void tick() {
        setWalking(false);
        setPhysics(true);
        setFlying(false);
        super.tick();
        onGround = false;
    }

    /**
     * 默认移动：只尝试水平靠近目标位置
     */
    public void moveTo(Vec3 pos, float speed) {
        Vec3 horizontal = new Vec3(pos.x - getPos().x, 0.0, pos.z - getPos().z);
        if (horizontal.lengthSqr() > 1.0E-6) {
            setWalking(true);
            addVelocity(horizontal.normalize().scale(speed));
            lookAtPos(pos);
        }
    }

    public void flyTo(Vec3 pos, float speed) {
        setFlying(true);
        Vec3 subtract = pos.subtract(getPos()).normalize().scale(speed);
        if (pos.distanceTo(getPos()) < 1) {
            setVelocity(getVelocity().scale(0.8f));
        }
        addVelocity(subtract.add(0, -getGravity(), 0));
    }

    @Override
    public void lookAtDirection(Vec3 direction) {
        if (direction.horizontalDistanceSqr() < 1.0E-14D) return;
        setDesiredRotation(PathNode.yawFromDirection(direction), 0, getRoll());
    }

    @Override
    public boolean canCollideWithBlocks() {
        return isPhysics();
    }

    @Override
    public double getStepHeight() {
        return 1.0;
    }

    @Override
    public void onBlockCollision(CollisionContext context) {
        onGround = context.bottomSupported();
    }

    public boolean isWalking() {
        return isWalking;
    }

    public void setWalking(boolean walking) {
        isWalking = walking;
    }

    public boolean isOnGround() {
        return onGround;
    }

    public void setFlying(boolean flying) {
        this.flying = flying;
    }

    public boolean isFlying() {
        return flying;
    }

    @Override
    public @NotNull AABB getBlockCollisionBox() {
        return new AABB(-0.3, 0, -0.3, 0.3, 0.8, 0.3);
    }

    @Override
    public void blockCollision() {
        if (!isFlying()) {
            IBlockCollision.super.blockCollision(0.5, isWalking() ? getStepHeight() : 0);
        }
    }
}
