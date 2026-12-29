package org.confluence.mod.mixin.world.entity.player;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.mixed.ILibDamageSource;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.common.data.saved.Bestiary;
import org.confluence.mod.common.entity.flail.BaseFlailEntity;
import org.confluence.mod.common.init.ModEffects;
import org.confluence.mod.common.item.sword.BasePhasebladeItem;
import org.confluence.mod.mixed.IPlayer;
import org.confluence.mod.util.VoidSeaHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerMixin implements IPlayer {
    @Unique
    private static final EntityDataAccessor<Boolean> confluence$zenithActive =
            SynchedEntityData.defineId(Player.class, EntityDataSerializers.BOOLEAN);

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void confluence$defineZenithState(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(confluence$zenithActive, false);
    }

    @Override
    public boolean confluence$isZenithActive() {
        return confluence$self().getEntityData().get(confluence$zenithActive);
    }

    @Override
    public void confluence$setZenithActive(boolean active) {
        confluence$self().getEntityData().set(confluence$zenithActive, active);
    }

    @Unique
    private BaseFlailEntity confluence$flailEntity;
    @Unique
    private boolean confluence$voidSeaSwimming;

    @ModifyReturnValue(method = "getWeaponItem", at = @At("RETURN"))
    private ItemStack confluence$meleeWeapon(ItemStack stack) {
        return BasePhasebladeItem.heldStack(stack);
    }

    @Override
    @Deprecated
    public void confluence$setFlailBall(BaseFlailEntity entity) {
        this.confluence$flailEntity = entity;
    }

    @Override
    @Deprecated
    public BaseFlailEntity confluence$getFlailBall() {
        return confluence$flailEntity;
    }

    @Override
    public boolean confluence$isVoidSeaSwimming() {
        return confluence$voidSeaSwimming;
    }

    @Inject(method = "updateSwimming", at = @At("HEAD"), cancellable = true)
    private void confluence$voidSeaSwimming(CallbackInfo ci) {
        Player self = confluence$self();
        if (self.getAbilities().flying
                || !VoidSeaHelper.isEnd(self.level())
                || !VoidSeaHelper.isDimensionalOverlapEffect(self)) {
            confluence$voidSeaSwimming = false;
            return;
        }

        if (self.isInFluidType()) {
            confluence$voidSeaSwimming = false;
            return;
        }

        if (self.getY() < VoidSeaHelper.getHeight()) {
            confluence$voidSeaSwimming = self.isSprinting() && !self.isPassenger();
            self.setSwimming(self.isSprinting() && !self.isPassenger());
            ci.cancel();
            return;
        }

        if (!confluence$voidSeaSwimming || self.onGround() || self.isPassenger()) {
            confluence$voidSeaSwimming = false;
            return;
        }

        self.setSwimming(true);
        ci.cancel();
    }

    @Inject(method = "travel", at = @At("HEAD"))
    private void confluence$voidSeaSwimmingTravel(Vec3 travelVector, CallbackInfo ci) {
        Player self = confluence$self();
        if (!confluence$voidSeaSwimming) return;
        if (!VoidSeaHelper.isTrigger(self)) return;
        if (self.isInWater()) return;
        if (!self.isSwimming()) return;
        if (self.isPassenger()) return;
        double lookY = self.getLookAngle().y;
        double acceleration = lookY < -0.2 ? 0.085 : 0.06;
        Vec3 movement = self.getDeltaMovement();
        self.setDeltaMovement(movement.add(0.0, (lookY - movement.y) * acceleration, 0.0));
    }

    @Inject(method = "attack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
    private void attack(CallbackInfo ci, @Local DamageSource damagesource, @Local(ordinal = 2) boolean flag1) {
        ILibDamageSource lds = ILibDamageSource.of(damagesource);
        if (lds != null) lds.confluence$setCritical(flag1);
    }

    @ModifyArg(method = "causeFoodExhaustion", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/food/FoodData;addExhaustion(F)V"))
    private float exhaustionDelay(float exhaustion) {
        if (!(exhaustion > 0.0F)) return exhaustion;
        MobEffectInstance effect = confluence$self().getEffect(ModEffects.HUNGER_DELAYED);
        if (effect == null) return exhaustion;
        float i = Math.min(effect.getAmplifier() + 1, 5) * 0.2F;
        return Math.max(exhaustion - exhaustion * i, 0);
    }

    @Inject(method = "touch", at = @At("TAIL"))
    private void touch(Entity entity, CallbackInfo ci) {
        if (confluence$self().isLocalPlayer()) return;
        if (!(entity instanceof LivingEntity living)) return;
        if (!LibEntityUtils.isAnimal(living)) return;
        if (Bestiary.INSTANCE.containsKey(living)) return;
        Bestiary.INSTANCE.updateEntry(living, false);
    }
}
