package org.confluence.mod.mixin.world.entity.player;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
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
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.common.data.saved.Bestiary;
import org.confluence.mod.common.init.ModEffects;
import org.confluence.mod.common.item.sword.BasePhasebladeItem;
import org.confluence.mod.mixed.IPlayer;
import org.confluence.mod.util.SoulcererUtils;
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
    private static final EntityDataAccessor<Boolean> confluence$zenithFiring = SynchedEntityData.defineId(Player.class, EntityDataSerializers.BOOLEAN);

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void confluence$defineZenithFiring(CallbackInfo ci) {
        confluence$self().getEntityData().define(confluence$zenithFiring, false);
    }

    @Override
    public boolean confluence$isZenithFiring() {
        return confluence$self().getEntityData().get(confluence$zenithFiring);
    }

    @Override
    public void confluence$setZenithFiring(boolean firing) {
        confluence$self().getEntityData().set(confluence$zenithFiring, firing);
    }

    @ModifyExpressionValue(method = "actuallyHurt", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/common/ForgeHooks;onLivingDamage(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/damagesource/DamageSource;F)F", remap = false))
    private float confluence$finalSoulHitDamage(float damage, @Local(argsOnly = true) DamageSource source) {
        return SoulcererUtils.captureSoulHitDamage((LivingEntity) (Object) this, source, damage);
    }

    // 投出的剑仍占据快捷栏，但近战处理使用空手物品。
    @ModifyExpressionValue(method = "attack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getMainHandItem()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack confluence$attackStack(ItemStack stack) {
        return BasePhasebladeItem.heldStack(stack);
    }

    @WrapOperation(method = "attack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getKnockbackBonus(Lnet/minecraft/world/entity/LivingEntity;)I"))
    private int confluence$attackKnockback(LivingEntity entity, Operation<Integer> original) {
        return BasePhasebladeItem.isThrown(entity.getMainHandItem()) ? 0 : original.call(entity);
    }

    @WrapOperation(method = "attack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getFireAspect(Lnet/minecraft/world/entity/LivingEntity;)I"))
    private int confluence$attackFireAspect(LivingEntity entity, Operation<Integer> original) {
        return BasePhasebladeItem.isThrown(entity.getMainHandItem()) ? 0 : original.call(entity);
    }

    @Unique
    private boolean confluence$voidSeaSwimming;

    @Override
    public boolean confluence$isVoidSeaSwimming() {
        return confluence$voidSeaSwimming;
    }

    /// 在虚空海中允许冲刺游泳，跃出海面后保持姿态直到落地。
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

    @ModifyArg(method = "causeFoodExhaustion", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/food/FoodData;addExhaustion(F)V"))
    private float exhaustionDelay(float exhaustion) {
        if (exhaustion > 0.0F) {
            MobEffectInstance effect = confluence$self().getEffect(ModEffects.HUNGER_DELAYED.get());
            if (effect != null) {
                float i = Math.min(effect.getAmplifier() + 1, 5) * 0.2F;
                return Math.max(exhaustion - exhaustion * i, 0);
            }
        }
        return exhaustion;
    }

    @Inject(method = "touch", at = @At("TAIL"))
    private void touch(Entity entity, CallbackInfo ci) {
        if (!confluence$self().isLocalPlayer() && entity instanceof LivingEntity living && LibEntityUtils.isAnimal(living)) {
            if (!Bestiary.INSTANCE.containsKey(living)) {
                Bestiary.INSTANCE.updateEntry(living, false);
            }
        }
    }
}
