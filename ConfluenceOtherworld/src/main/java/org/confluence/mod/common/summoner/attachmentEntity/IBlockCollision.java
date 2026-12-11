package org.confluence.mod.common.summoner.attachmentEntity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * 方块碰撞接口，使用原版 Entity.collideBoundingBox 算法实现精确碰撞检测。
 *
 * @param <T> 附件实体类型
 */
public interface IBlockCollision<T extends AttachmentEntity & IMomentumAttachmentEntity> {

    @NotNull AABB getBlockCollisionBox();

    default boolean canCollideWithBlocks() {
        return true;
    }

    default void onBlockCollision(CollisionContext context) {
    }

    default float getElasticity() {
        return 0;
    }

    /**
     * 水平碰撞时可抬升的最大高度，0 表示不进行台阶抬升。
     */
    default double getStepHeight() {
        return 0.0;
    }

    /**
     * 碰撞轴上的速度处理：只处理与碰撞方向一致的速度，反向的速度原样保留。
     */
    default double resolveVelocity(double velocity, double motion, float elasticity) {
        double result = velocity;
        if (velocity * motion > 0.0) {
            result = Math.abs(velocity) * elasticity < 0.01 ? 0.0 : -velocity * elasticity;
        }
        return result;
    }

    default void blockCollision() {
        blockCollision(0.8, 0);
    }

    @SuppressWarnings("unchecked")
    default void blockCollision(double groundDamping, double stepHeight) {
        T entity = (T) this;
        if (canCollideWithBlocks() && !entity.getHistoryNodes().isEmpty()) {
            AttachmentEntity.CollisionPath path = entity.collisionPath();
            List<RenderKeyframe> frames = path.frames();
            Vec3 from = path.start().pos();
            Level level = entity.getLevel();
            AABB box = getBlockCollisionBox();
            for (int index = 0; index <= frames.size(); index++) {
                PathNode to = index < frames.size() ? frames.get(index).node() : path.end();
                Vec3 motion = to.pos().subtract(from);
                if (motion.lengthSqr() == 0) {
                    continue;
                }
                Vec3 corrected = Entity.collideBoundingBox(null, motion, box.move(from), level, List.of());
                boolean collisionX = corrected.x != motion.x;
                boolean collisionY = corrected.y != motion.y;
                boolean collisionZ = corrected.z != motion.z;
                if (collisionX || collisionY || collisionZ) {
                    boolean stepped = false;
                    if (stepHeight > 0 && motion.y <= 0 && (collisionX || collisionZ)) {
                        Vec3 horizontal = new Vec3(motion.x, 0, motion.z);
                        AABB raisedBox = box.move(from.add(0, stepHeight, 0));
                        Vec3 raised = Entity.collideBoundingBox(null, horizontal, raisedBox, level, List.of());
                        if (raised.x == motion.x && raised.z == motion.z
                                && Entity.collideBoundingBox(null, new Vec3(0, -0.05, 0), raisedBox.move(raised), level, List.of()).y != -0.05) {
                            corrected = new Vec3(motion.x, stepHeight, motion.z);
                            stepped = true;
                        }
                    }
                    PathNode stop = to.modifyPos(from.add(corrected));
                    entity.setPath(List.of(stop));
                    if (entity instanceof IEntityCollision<?>) {
                        if (index < frames.size()) {
                            List<RenderKeyframe> traversed = new ArrayList<>(frames.subList(0, index + 1));
                            traversed.set(index, new RenderKeyframe(frames.get(index).partialTick(), stop));
                            frames = traversed;
                        }
                        entity.blockedPath = new AttachmentEntity.CollisionPath(path.start(), frames, stop);
                    }
                    if (!stepped) {
                        boolean onGround = motion.y < 0 && collisionY;
                        Vec3 velocity = entity.getVelocity();
                        if (onGround) {
                            velocity = velocity.multiply(groundDamping, 1, groundDamping);
                        }
                        float elasticity = getElasticity();
                        entity.setVelocity(new Vec3(
                                collisionX ? resolveVelocity(velocity.x, motion.x, elasticity) : velocity.x,
                                collisionY ? resolveVelocity(velocity.y, motion.y, elasticity) : velocity.y,
                                collisionZ ? resolveVelocity(velocity.z, motion.z, elasticity) : velocity.z));
                        onBlockCollision(new CollisionContext(stop.pos(), collisionX, collisionY, collisionZ, onGround));
                    }
                    break;
                }
                from = to.pos();
            }
        }
    }

    record CollisionContext(Vec3 position, boolean collisionX, boolean collisionY, boolean collisionZ, boolean bottomSupported) {
    }
}
