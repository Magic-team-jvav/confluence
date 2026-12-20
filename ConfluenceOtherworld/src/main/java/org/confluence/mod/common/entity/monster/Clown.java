package org.confluence.mod.common.entity.monster;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.common.LibEffects;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.common.init.ModSoundEvents;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.init.entity.MonsterEntities;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

public final class Clown extends CombatMonster {
    public enum AttackType {
        /// 快乐炸弹的范围伤害。
        HAPPY_BOMB
    }

    private static final RawAnimation THROW = RawAnimation.begin().then("attack", Animation.LoopType.PLAY_ONCE);

    public Clown(EntityType<? extends Clown> type, Level level) {
        super(type, level);
        cooldown = 20;
    }

    @Override
    protected boolean hasEntityContactAttack() {
        return true;
    }

    @Override
    public boolean doHurtTarget(Entity entity) {
        if (!super.doHurtTarget(entity)) return false;
        if (entity instanceof LivingEntity living && random.nextInt(14) == 0) {
            living.addEffect(new MobEffectInstance(LibEffects.CONFUSED.get(), LibUtils.switchByDifficulty(level(), 100, 200, 250)));
        }
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!super.hurt(source, amount)) return false;
        cooldown = 20;
        return true;
    }

    @Override
    protected void fight(LivingEntity target) {
        approach(target, 0);
        if (cooldown > 0 || distanceToSqr(target) > 40 * 40) return;
        ServerLevel server = (ServerLevel) level();
        cooldown = 20;
        // 同一世界已有活着的牙齿炸弹时，其他小丑也只投掷快乐炸弹。
        if (random.nextInt(5) == 0 && server.getEntities(MonsterEntities.CHATTERING_TEETH_BOMB.get(), Entity::isAlive).isEmpty()) {
            var teeth = MonsterEntities.CHATTERING_TEETH_BOMB.get().create(server);
            if (teeth != null) {
                teeth.moveTo(position());
                teeth.setTarget(target);
                if (server.addFreshEntity(teeth)) {
                    cooldown = 60;
                    triggerAnim("throw", "attack");
                    return;
                }
            }
        }
        var bomb = ModEntities.HAPPY_BOMB.get().create(server);
        if (bomb == null) return;
        Vec3 forward = target.position().subtract(position()).multiply(1, 0, 1).normalize();
        bomb.setOwner(this);
        bomb.setPos(getEyePosition());
        bomb.setDamage(specialAttackDamage(AttackType.HAPPY_BOMB));
        bomb.setDeltaMovement(forward.scale(0.45 + random.nextDouble() * 0.6).add(0, 0.65 + random.nextDouble() * 0.2, 0));
        server.addFreshEntity(bomb);
        triggerAnim("throw", "attack");
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        super.registerControllers(controllers);
        var throwing = new AnimationController<>(this, "throw", 0, state -> PlayState.STOP);
        throwing.setAnimationSpeed(2);
        controllers.add(throwing.triggerableAnim("attack", THROW));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSoundEvents.CLOWN_FREE.get();
    }
}
