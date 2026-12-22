package org.confluence.mod.common.entity.monster;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.init.ModEffects;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/// 中立怒目怪不会主动索敌，光环对玩家与敌怪一视同仁。
public final class Glare extends PathfinderMob implements GeoEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public Glare(EntityType<? extends Glare> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 20, true);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new FlyingPathNavigation(this, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new WaterAvoidingRandomFlyingGoal(this, 0.7));
        goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 8));
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && isAlive() && tickCount % 10 == 0) refreshAura(this, false);
    }

    /// 同种光环只刷新持续时间。离开范围、死亡或卸载后由效果系统自动撤销属性。
    static void refreshAura(Mob source, boolean hallow) {
        for (LivingEntity nearby : source.level().getEntitiesOfClass(LivingEntity.class, source.getBoundingBox().inflate(8),
                entity -> entity != source && entity.isAlive() && !entity.isSpectator() && source.distanceToSqr(entity) <= 64
                        && (entity instanceof Enemy || (!hallow && entity instanceof Player)))) {
            nearby.addEffect(new MobEffectInstance(hallow ? ModEffects.HALLOW_GLARE_AURA.get() : ModEffects.GLARE_AURA.get(), 15, 0, true, false, false));
        }
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}
}
