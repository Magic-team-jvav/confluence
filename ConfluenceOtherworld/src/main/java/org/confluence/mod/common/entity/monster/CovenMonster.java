package org.confluence.mod.common.entity.monster;

import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.init.entity.ModEntities;

import static org.confluence.mod.common.init.entity.MonsterEntities.*;

public final class CovenMonster extends CombatMonster {
    private int healDelay;

    public CovenMonster(EntityType<? extends CovenMonster> type, Level level) {
        super(type, level, type == DEMONIZED_WITCH.get() ? Movement.FLY : Movement.WALK_IDLE);
        setNoGravity(type == DEMONIZED_WITCH.get() || type == SENIOR_WITCH.get() && !level.isClientSide && random.nextBoolean());
    }

    public boolean canMountBroom() {
        return isAlive() && !isPassenger() && getType() != DEMONIZED_WITCH.get();
    }

    @Override
    protected void fight(LivingEntity target) {
        if (getHealth() <= getMaxHealth() / 2) {
            if (getType() == SHAPESHIFT_WITCH.get()) setNoGravity(true);
            else if (canMountBroom() && tickCount % 10 == 0) {
                for (FlyingBroom broom : level().getEntitiesOfClass(FlyingBroom.class, getBoundingBox().inflate(6))) {
                    if (broom.takeRider(this, target)) break;
                }
            }
        }
        if (!isPassenger()) {
            if (isNoGravity())
                flyTo(target.position().add(5 * Math.sin(tickCount * 0.04), 5, 5 * Math.cos(tickCount * 0.04)), 0.35);
            else keepDistance(target, 5, 10);
        }
        if (cooldown > 0 || distanceToSqr(target) > 324 || !hasLineOfSight(target)) return;
        var spell = getType() == SENIOR_WITCH.get() ? ModEntities.WITCH_CURSE : getType() == DEMONIZED_WITCH.get() ? ModEntities.DEMON_RAY : ModEntities.POLYMORPH_RAY;
        var bolt = spell.get().create(level());
        if (bolt == null) return;
        var origin = getEyePosition();
        var direction = target.getBoundingBox().getCenter().subtract(origin).normalize();
        bolt.configure(this, origin, direction.scale(getType() == SENIOR_WITCH.get() ? 0.85 : 3), (float) getAttributeValue(Attributes.ATTACK_DAMAGE), 40);
        level().addFreshEntity(bolt);
        cooldown = 50;
    }

    public static MobEffectInstance randomCurse(RandomSource random) {
        var effect = switch (random.nextInt(4)) {
            case 0 -> MobEffects.WEAKNESS;
            case 1 -> MobEffects.BLINDNESS;
            case 2 -> MobEffects.WITHER;
            default -> MobEffects.POISON;
        };
        return new MobEffectInstance(effect, 120);
    }

    @Override
    public void tick() {
        super.tick();
        if (healDelay > 0) healDelay--;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!super.hurt(source, amount)) return false;
        if (isAlive() && getType() == SENIOR_WITCH.get() && healDelay == 0 && random.nextInt(4) == 0) {
            heal(5);
            healDelay = 60;
        }
        return true;
    }
}
