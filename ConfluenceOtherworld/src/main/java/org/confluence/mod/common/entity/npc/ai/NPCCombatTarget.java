package org.confluence.mod.common.entity.npc.ai;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.entity.npc.BaseNPC;

/// 敌对关系和攻击准备归属本体，距离、视线和命中使用实际受击部位。
public record NPCCombatTarget(LivingEntity owner, Entity hitbox) {
    public Vec3 aim(BaseNPC npc) {
        AABB box = hitbox.getBoundingBox();
        Vec3 center = box.getCenter();
        if (hitbox == owner && !owner.isMultipartEntity()) return center;
        double y = Mth.clamp(npc.getEyeY(), center.y, box.maxY - box.getYsize() * 0.05);
        return new Vec3(center.x, y, center.z);
    }

    public double distanceSqr(BaseNPC npc) {
        return hitbox.getBoundingBox().distanceToSqr(npc.getEyePosition());
    }

    public boolean visible(BaseNPC npc) {
        ClipContext ray = new ClipContext(npc.getEyePosition(), aim(npc), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, npc);
        return npc.level().clip(ray).getType() == HitResult.Type.MISS;
    }

    /// 统一计算 NPC 弹体的抛射修正并加入世界，避免各动作重复生成逻辑。
    public void shoot(BaseNPC npc, Projectile projectile, double speed, float inaccuracy) {
        Vec3 aim = aim(npc);
        double dx = aim.x - projectile.getX();
        double dy = aim.y - projectile.getY();
        double dz = aim.z - projectile.getZ();
        projectile.shoot(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.1, dz, (float) speed, inaccuracy);
        npc.level().addFreshEntity(projectile);
    }
}
