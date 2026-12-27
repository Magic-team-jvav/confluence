package org.confluence.mod.common.entity.npc;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.data.spawner.NPCSpawner;
import org.confluence.mod.common.entity.npc.ai.NPCCombatTarget;
import org.confluence.mod.common.entity.npc.ai.NPCCombatValues;
import org.confluence.mod.common.init.ModSecretSeeds;
import org.confluence.mod.common.init.entity.NpcEntities;
import org.mesdag.particlestorm.ParticleStorm;
import org.mesdag.particlestorm.data.molang.MolangExp;
import org.mesdag.particlestorm.network.EmitterCreationPacketS2C;

/// 公主在敌怪所在位置连续释放共鸣。每次出手重新取得受击部位，攻击间隔由城镇自卫目标控制。
public final class PrincessNPC extends BaseNPC {
    /// 原作共鸣范围直径为 104 像素，每格 16 像素。
    private static final double RESONANCE_RADIUS = 104.0 / 32;
    private static final ResourceLocation RESONANCE = Confluence.asResource("princess_resonance");

    public PrincessNPC(EntityType<? extends BaseNPC> type, Level level) {
        super(type, level);
    }

    /// 周年世界沿用原作例外。其他世界要求各常驻职业同时健在，季节限定的圣诞老人除外。
    public static boolean canMoveIn(ServerLevel level) {
        if (
                ModSecretSeeds.CELEBRATIONMK10.match(level)
                        && !ModSecretSeeds.FOR_THE_WORTHY.match(level)
                        && !ModSecretSeeds.GET_FIXED_BOI.match(level)
        ) {
            return true;
        }
        var residents = NPCSpawner.INSTANCE.getResidentProfessions(null);
        for (var type : NpcEntities.residentProfessions()) {
            if (type == NpcEntities.PRINCESS.get() || type == NpcEntities.SANTA_CLAUS.get()) {
                continue;
            }
            if (!residents.contains(type)) return false;
        }
        return true;
    }

    @Override
    public void performAttack(NPCCombatTarget target, NPCCombatValues values) {
        if (!(level() instanceof ServerLevel level)) return;
        Vec3 center = target.aim(this);
        AABB area = new AABB(center, center).inflate(RESONANCE_RADIUS);
        for (Entity hitbox : LibEntityUtils.areaTargets(level, this, area, this::canResonate)) {
            if (
                    hitbox.getBoundingBox().distanceToSqr(center) > RESONANCE_RADIUS * RESONANCE_RADIUS
            ) {
                continue;
            }
            LivingEntity enemy = LibEntityUtils.logicalLivingTarget(hitbox);
            if (enemy == null || !new NPCCombatTarget(enemy, hitbox).visible(this)) continue;
            if (hitbox.hurt(damageSources().indirectMagic(this, this), values.damage())) {
                enemy.knockback(0.3, getX() - hitbox.getX(), getZ() - hitbox.getZ());
            }
        }
        EmitterCreationPacketS2C packet = new EmitterCreationPacketS2C(
                RESONANCE, center.toVector3f(), new MolangExp("variable.radius", RESONANCE_RADIUS), -1);
        ParticleStorm.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> this), packet);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.AMETHYST_BLOCK_CHIME, getSoundSource(),
                0.55F, 1.2F + random.nextFloat() * 0.4F);
    }

    private boolean canResonate(Entity hitbox) {
        return LibEntityUtils.logicalLivingTarget(hitbox) instanceof Enemy && LibEntityUtils.canMobHit(this, hitbox);
    }
}
