package org.confluence.mod.common.entity.npc.ai;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibEntityUtils;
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

    public boolean canStrike(BaseNPC npc, double range) {
        return npc.getTarget() == owner && owner.isAlive() && LibEntityUtils.canMobHit(npc, hitbox)
                && distanceSqr(npc) <= range * range && visible(npc);
    }

    public boolean visible(BaseNPC npc) {
        ClipContext ray = new ClipContext(npc.getEyePosition(), aim(npc), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, npc);
        return npc.level().clip(ray).getType() == HitResult.Type.MISS;
    }
}
