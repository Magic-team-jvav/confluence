package org.confluence.mod.common.item.gun;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class PirateWeaponItem extends Item implements GeoItem {
    private static final String CONTROLLER = "gun";
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private final String pickupClip;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public PirateWeaponItem() {
        this(null);
    }

    public PirateWeaponItem(String pickupClip) {
        super(new Properties().stacksTo(1));
        this.pickupClip = pickupClip;
        if (pickupClip != null) SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    public void playAnimation(LivingEntity holder, ItemStack stack, Action action) {
        if (pickupClip != null && holder.level() instanceof ServerLevel level) {
            triggerAnim(holder, GeoItem.getOrAssignId(stack, level), CONTROLLER, action.trigger);
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        if (pickupClip != null) {
            controllers.add(new AnimationController<>(this, CONTROLLER, 0, state -> state.setAndContinue(IDLE))
                    .triggerableAnim(Action.RAISE.trigger, RawAnimation.begin().then(pickupClip, Animation.LoopType.PLAY_ONCE))
                    .triggerableAnim(Action.FIRE.trigger, RawAnimation.begin().then("fire", Animation.LoopType.PLAY_ONCE)));
        }
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    public enum Action {
        RAISE("raise"), FIRE("fire");

        private final String trigger;

        Action(String trigger) {
            this.trigger = trigger;
        }
    }
}
