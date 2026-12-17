package org.confluence.mod.common.entity.boss;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.entity.projectile.HostileParticleProjectile;
import org.confluence.mod.common.init.entity.ModEntities;
import org.jetbrains.annotations.Nullable;

/// 肉山之眼——定位在肉山周围，跟随主体目标进行三连射。
public class HillOfFleshEye extends HillOfFlesh.Part {
    /// 肉山之眼首次射击的基础等待时间，单位 tick。
    private static final int INITIAL_SHOT_BASE_TICKS = 30;
    /// 首次射击额外随机等待的范围，单位 tick。
    private static final int INITIAL_SHOT_VARIATION_TICKS = 40;
    /// 肉山之眼每轮连续射击次数。
    private static final int SHOT_BURST_COUNT = 3;
    /// 一阶段两轮射击间的基础等待时间，单位 tick。
    private static final int PHASE_ONE_SHOT_BASE_TICKS = 40;
    /// 二阶段两轮射击间的基础等待时间，单位 tick。
    private static final int PHASE_TWO_SHOT_BASE_TICKS = 25;
    /// 两轮射击间额外随机等待的范围，单位 tick。
    private static final int SHOT_VARIATION_TICKS = 20;
    /// 同一轮连续射击的间隔，单位 tick。
    private static final int BURST_SHOT_INTERVAL_TICKS = 8;

    private @Nullable LivingEntity burstTarget;
    private int shootDelay;
    private int shootBurst;

    public HillOfFleshEye(HillOfFlesh master) {
        super(master, "entity.confluence.hill_of_flesh_eye", 3.0F);
        this.shootDelay = INITIAL_SHOT_BASE_TICKS + random.nextInt(INITIAL_SHOT_VARIATION_TICKS);
    }

    @Override
    protected void tickPart(HillOfFlesh master, @Nullable LivingEntity target) {
        // 换目标时结束当前连射，避免将末发快弹直接转给新目标。
        if (burstTarget != null && burstTarget != target) finishBurst(master);
        if (target == null || --shootDelay > 0) return;

        burstTarget = target;
        shootBurst++;
        shootAt(master, target);
        if (shootBurst == SHOT_BURST_COUNT) {
            finishBurst(master);
        } else {
            shootDelay = BURST_SHOT_INTERVAL_TICKS;
        }
    }

    private void finishBurst(HillOfFlesh master) {
        burstTarget = null;
        shootBurst = 0;
        int interval = master.isPhase2() ? PHASE_TWO_SHOT_BASE_TICKS : PHASE_ONE_SHOT_BASE_TICKS;
        shootDelay = interval + random.nextInt(SHOT_VARIATION_TICKS);
    }

    private void shootAt(HillOfFlesh master, LivingEntity target) {
        if (!(level() instanceof ServerLevel serverLevel)) return;
        Vec3 origin = getBoundingBox().getCenter();
        Vec3 dir = target.getEyePosition().subtract(origin);
        if (dir.lengthSqr() < 0.01) return;
        HostileParticleProjectile projectile = ModEntities.HILL_FIRE_BOUND.get().create(serverLevel);
        if (projectile == null) return;
        double speed = shootBurst >= SHOT_BURST_COUNT ? 1.0 : 0.5;
        projectile.configure(master, origin, dir.normalize().scale(speed), (float) master.getAttributeValue(Attributes.ATTACK_DAMAGE), 100);
        serverLevel.addFreshEntity(projectile);
    }

}
