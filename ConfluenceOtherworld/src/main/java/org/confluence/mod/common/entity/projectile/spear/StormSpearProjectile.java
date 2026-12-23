package org.confluence.mod.common.entity.projectile.spear;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import org.confluence.mod.Confluence;
import org.mesdag.particlestorm.ParticleStorm;
import org.mesdag.particlestorm.data.molang.MolangExp;
import org.mesdag.particlestorm.network.EmitterCreationPacketS2C;

/// 风暴长矛弹射物。
/// 直线加速飞行，单次命中后销毁，移除时播放闪电粒子特效。
public class StormSpearProjectile extends SpearProjectile {
    /// 风暴长矛额外伤害倍率。
    private static final float STORM_DAMAGE_MULTIPLIER = 1.6f;

    public StormSpearProjectile(EntityType<? extends StormSpearProjectile> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void updateMotion() {
        if (projComponent != null) {
            velocity = velocity.scale(projComponent.acceleration());
        }
    }

    @Override
    protected Vec3 initVelocity(LivingEntity owner, Vec3 direction, float speed) {
        return direction.scale(1.92f);
    }

    /// 风暴长矛额外 1.6 倍伤害，叠加基类的组件伤害系数。
    @Override
    protected float getDamage() {
        return super.getDamage() * STORM_DAMAGE_MULTIPLIER;
    }

    // ===== 渲染元数据 =====

    @Override
    public net.minecraft.resources.ResourceLocation getProjTexture() {
        return Confluence.asResource("textures/entity/projectile/storm_spear_shot_projectile.png");
    }

    @Override
    public void onRemovedFromWorld() {
        super.onRemovedFromWorld();
        if (!level().isClientSide) {
            ParticleStorm.CHANNEL.send(PacketDistributor.ALL.noArg(), new EmitterCreationPacketS2C(Confluence.asResource("thunder_zapper_expiration"), position().toVector3f(), MolangExp.EMPTY, -1));
        }
    }
}
