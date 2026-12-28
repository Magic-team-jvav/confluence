package org.confluence.mod.common.item.whip;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.api.whip.WhipDirectHitContext;
import org.confluence.mod.common.attachment.WhipMarkTracker;
import org.confluence.mod.common.entity.projectile.whip.WhipAttackEntity;
import org.confluence.mod.common.entity.projectile.whip.WhipEffectProjectile;
import org.confluence.mod.common.init.ModEffects;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.summoner.attachmentEntity.AttachmentEntityDamageSource;
import org.confluence.mod.common.summoner.summonMark.SummonMarkInstance;
import org.confluence.mod.common.summoner.summonMark.SummonMarkType.Effect;

import java.util.List;

/// 鞭击、召唤物伤害计算与命中确认分别处理。衍生攻击使用独立伤害源，不再次触发鞭标。
public final class WhipEffects {
    private WhipEffects() {
    }

    public static double speedMultiplier(Player player) {
        if (player.hasEffect(ModEffects.HARVEST_TIME.get())) return 1.35;
        if (player.hasEffect(ModEffects.DURENDALS_BLESSING.get())) return 1.25;
        if (player.hasEffect(ModEffects.JUNGLES_FURY.get())) return 1.12;
        return 1;
    }

    public static void onReplaced(Player player, Effect effect) {
        switch (effect) {
            case THORN -> player.removeEffect(ModEffects.JUNGLES_FURY.get());
            case DURENDAL -> player.removeEffect(ModEffects.DURENDALS_BLESSING.get());
            case HARVEST -> player.removeEffect(ModEffects.HARVEST_TIME.get());
        }
    }

    public static void apply(WhipAttackEntity attack, WhipDirectHitContext hit, WhipMarkTracker tracker, SummonMarkInstance mark) {
        Player owner = hit.owner();
        LivingEntity victim = hit.target();
        switch (mark.getType().effect()) {
            case SPIDER -> tracker.summonCompanion(victim, ModEntities.COB_WHIP_SPIDER.get(), 2);
            case SNOWFLAKE -> {
                victim.addEffect(new MobEffectInstance(ModEffects.FROSTBITE.get(), 80), owner);
                tracker.summonCompanion(victim, ModEntities.COOL_WHIP_SNOWFLAKE.get(), 15);
            }
            case SLIME ->
                    victim.addEffect(new MobEffectInstance(ModEffects.SLIMED.get(), 60), owner);
            case DURENDAL -> {
                owner.addEffect(new MobEffectInstance(ModEffects.DURENDALS_BLESSING.get(), 60));
                mark.charge();
            }
            case HARVEST ->
                    owner.addEffect(new MobEffectInstance(ModEffects.HARVEST_TIME.get(), 60));
            case EEL -> {
                if (!(victim instanceof Player)) {
                    victim.addEffect(new MobEffectInstance(ModEffects.ELECTRIC_EEL_SHOCK.get(), 80, 0, false, false, false), owner);
                }
                mark.charge();
            }
            case FIRECRACKER, METEOR, PETAL -> {
                if (hit.hitIndex() == 0) mark.charge();
            }
            case POSSESSION -> mark.charge();
            case CONSTELLATION -> {
                if (mark.isCharged() && attack.releaseStars()) {
                    tracker.dischargeAll();
                    List<Vec3> points = attack.sampleWorldPoints(0);
                    int power = (int) ((int) (hit.damage() * 0.9F) * 0.44F);
                    for (int i = 0; i < 6; i++) {
                        Vec3 position = points.isEmpty() ? victim.getBoundingBox().getCenter() : points.get((i + 1) * (points.size() - 1) / 6);
                        WhipEffectProjectile.spawn(owner, victim, ModEntities.CONSTELLATION_STAR.get(), power, position, Vec3.ZERO);
                    }
                }
            }
        }
    }

    /// 仅点燃已被本次挥动抽中的目标，鞭尖入水时不能点火。
    public static void igniteTip(WhipAttackEntity attack, Player owner, Vec3 tip) {
        if (owner.level().getFluidState(BlockPos.containing(tip)).is(FluidTags.WATER)) return;
        for (LivingEntity target : owner.level().getEntitiesOfClass(LivingEntity.class, new AABB(tip, tip).inflate(1.56))) {
            if (attack.hasStruck(target) && !target.isInWater() && !target.isOnFire()) {
                target.setSecondsOnFire(3 + owner.getRandom().nextInt(3));
            }
        }
    }

    public static float amplifyBurning(LivingEntity victim, DamageSource source, float amount) {
        return source.is(DamageTypes.ON_FIRE) && victim.hasEffect(ModEffects.SLIMED.get()) ? amount * 2 : amount;
    }

    public static float modifyHit(Player owner, LivingEntity victim, SummonMarkInstance mark, AttachmentEntityDamageSource source, float damage) {
        return switch (mark.getType().effect()) {
            case FIRECRACKER -> damage * 2.75F;
            case DURENDAL -> damage + 30;
            case EEL -> {
                List<LivingEntity> targets = WhipEffectProjectile.nearby(owner, victim, 450.0 / 16, 5);
                source.setLightningTargets(targets);
                yield damage + 50 * (1 + targets.size());
            }
            default -> damage;
        };
    }

    public static void afterHit(Player owner, LivingEntity victim, SummonMarkInstance mark, AttachmentEntityDamageSource source, float damage) {
        Effect effect = mark.getType().effect();
        if (effect == Effect.CONSTELLATION) {
            mark.charge();
        } else if (effect == Effect.HARVEST) {
            WhipEffectProjectile.spawn(owner, victim, ModEntities.DARK_HARVEST_SCYTHE.get(), mark.getType().additionalDamage());
        } else if (effect == Effect.KALEIDOSCOPE && owner.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.FIREWORK, victim.getX(), victim.getY(0.5), victim.getZ(), 8, 0.3, 0.3, 0.3, 0.1);
        }
        if (!mark.isCharged() || effect == Effect.CONSTELLATION) return;
        mark.discharge();
        float base = source.untaggedDamage() > 0 ? source.untaggedDamage() : damage;
        switch (effect) {
            case FIRECRACKER ->
                    FirecrackerItem.explode(owner, victim, victim, damage, source.getArmorPenetration());
            case METEOR ->
                    WhipEffectProjectile.spawn(owner, victim, ModEntities.STARCRASH_METEOR.get(), (int) (base * 1.33F));
            case PETAL -> {
                int count = 3 + owner.getRandom().nextInt(4);
                float power = (float) Math.ceil((int) (base * 2.25F) / (double) count);
                for (int i = 0; i < count; i++) {
                    double angle = i * Math.PI * 2 / count;
                    Vec3 velocity = new Vec3(Math.cos(angle) * 0.55, 0.35, Math.sin(angle) * 0.55);
                    WhipEffectProjectile.spawn(owner, victim, ModEntities.VULGAR_DISPLAY_OF_FLOWER_PETAL.get(), power, victim.getBoundingBox().getCenter(), velocity);
                }
            }
            case EEL -> {
                for (LivingEntity target : source.lightningTargets()) {
                    if (LibEntityUtils.canHit(owner, target)) {
                        WhipEffectProjectile.lightning(owner, victim, target);
                    }
                }
            }
            case POSSESSION ->
                    WhipEffectProjectile.spawn(owner, victim, ModEntities.POSSESSION_EYE.get(), 20);
        }
    }
}
