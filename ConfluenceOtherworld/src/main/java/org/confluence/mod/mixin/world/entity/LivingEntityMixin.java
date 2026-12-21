package org.confluence.mod.mixin.world.entity;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import it.unimi.dsi.fastutil.objects.Reference2LongMap;
import it.unimi.dsi.fastutil.objects.Reference2LongOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.fluids.FluidType;
import org.confluence.lib.ConfluenceMagicLib;
import org.confluence.lib.common.effect.HoneyEffect;
import org.confluence.mod.api.summon.OwnedSummon;
import org.confluence.mod.common.attachment.PlayerSpecialData;
import org.confluence.mod.common.block.natural.ThinIceBlock;
import org.confluence.mod.common.component.prefix.ModPrefix;
import org.confluence.mod.common.effect.beneficial.ElixirEffects;
import org.confluence.mod.common.effect.neutral.ShimmerEffect;
import org.confluence.mod.common.init.ModEffects;
import org.confluence.mod.common.init.ModFluids;
import org.confluence.mod.common.init.ModTags;
import org.confluence.mod.common.init.block.NatureBlocks;
import org.confluence.mod.common.init.item.AccessoryItems;
import org.confluence.mod.common.item.hook.BaseHookItem;
import org.confluence.mod.common.summoner.attachmentEntity.AttachmentEntity;
import org.confluence.mod.common.summoner.attachmentEntity.AttachmentEntityDamageSource;
import org.confluence.mod.common.summoner.attachmentEntity.IMomentumAttachmentEntity;
import org.confluence.mod.mixed.ILivingEntity;
import org.confluence.mod.network.s2c.FlushArmorSetBonusPacketS2C;
import org.confluence.mod.util.SoulcererUtils;
import org.confluence.mod.util.VoidSeaHelper;
import org.confluence.terra_curio.mixin.accessor.ItemEntityAccessor;
import org.confluence.terra_curio.util.TCUtils;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.Map;
import java.util.function.Consumer;

import static org.confluence.mod.util.VoidSeaConstants.*;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin extends Entity implements ILivingEntity {
    @Shadow
    public abstract ItemStack getLastArmorItem(EquipmentSlot slot);

    @Shadow
    public abstract boolean wasExperienceConsumed();

    @Shadow
    protected abstract boolean isAlwaysExperienceDropper();

    @Shadow
    protected int lastHurtByPlayerTime;
    @Shadow
    @Nullable
    protected Player lastHurtByPlayer;

    @Shadow
    public abstract int getExperienceReward();

    @Shadow
    @Final
    public int invulnerableDuration;
    @Unique
    private final Reference2LongMap<Object> confluence$immunityDeadlines = new Reference2LongOpenHashMap<>();
    @Unique
    private boolean confluence$breakingEasyCrashBlock;
    @Unique
    private int confluence$extraInvulnerableTicks;

    public LivingEntityMixin(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    @ModifyExpressionValue(method = "actuallyHurt", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/common/ForgeHooks;onLivingDamage(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/damagesource/DamageSource;F)F", remap = false))
    private float confluence$finalSoulHitDamage(float damage, @Local(argsOnly = true) DamageSource source) {
        return SoulcererUtils.captureSoulHitDamage((LivingEntity) (Object) this, source, damage);
    }

    @WrapWithCondition(
            method = "dropAllDeathLoot",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/LivingEntity;dropExperience()V"
            )
    )
    private boolean dropExperience(LivingEntity instance, @Local(argsOnly = true) DamageSource damageSource) {
        if (damageSource instanceof AttachmentEntityDamageSource source) {
            Player player = source.getOwner();
            if (player != null && instance.level() instanceof ServerLevel serverlevel && TCUtils.hasType(player, AccessoryItems.AUTO$GET$EXPERIENCE) && !wasExperienceConsumed() && (isAlwaysExperienceDropper() || lastHurtByPlayerTime > 0 && instance.shouldDropExperience() && serverlevel.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT))) {
                int reward = ForgeEventFactory.getExperienceDrop(instance, lastHurtByPlayer, getExperienceReward());
                Vec3 pos = instance.position();
                int takeXpDelay = player.takeXpDelay;
                while (reward > 0) {
                    int i = ExperienceOrb.getExperienceValue(reward);
                    reward -= i;
                    if (!ExperienceOrbAccessor.callTryMergeToExisting(serverlevel, pos, i)) {
                        ExperienceOrb experienceOrb = new ExperienceOrb(serverlevel, player.getX(), player.getY(), player.getZ(), i);
                        player.takeXpDelay = 0;
                        experienceOrb.playerTouch(player);
                        player.takeXpDelay = takeXpDelay;
                    }
                }
                return false;
            }
        }
        return true;
    }


    @WrapOperation(method = "dropAllDeathLoot", at = @At(value = "INVOKE", target = "Ljava/util/Collection;forEach(Ljava/util/function/Consumer;)V", remap = false))
    private void collectSummonDrops(Collection<ItemEntity> drops, Consumer<ItemEntity> output, Operation<Void> original,
                                    @Local(argsOnly = true) DamageSource source) {
        if (this instanceof Enemy && !(this instanceof OwnedSummon)
                && source instanceof AttachmentEntityDamageSource summon
                && summon.getOwner() instanceof ServerPlayer player
                && TCUtils.hasType(player, AccessoryItems.AUTO$GET$COIN)) {
            Consumer<ItemEntity> collect = item -> {
                int pickupDelay = ((ItemEntityAccessor) item).getPickupDelay();
                if (pickupDelay != Short.MAX_VALUE) {
                    item.setNoPickUpDelay();
                    item.playerTouch(player);
                    item.setPickUpDelay(pickupDelay);
                }
                if (!item.isRemoved() && !item.getItem().isEmpty()) {
                    output.accept(item);
                }
            };
            original.call(drops, collect);
        } else {
            original.call(drops, output);
        }
    }

    @Override
    public void confluence$setBreakEasyCrashBlock(boolean breaking) {
        this.confluence$breakingEasyCrashBlock = breaking;
    }

    @Override
    public boolean confluence$isBreakEasyCrashBlock() {
        return confluence$breakingEasyCrashBlock;
    }

    @Override
    public Reference2LongMap<Object> confluence$getImmunityDeadlines() {
        return confluence$immunityDeadlines;
    }

    @Override
    public void confluence$setExtraInvulnerableTicks(int ticks) {
        this.confluence$extraInvulnerableTicks = ticks;
    }

    @Override
    public int confluence$getExtraInvulnerableTicks() {
        return confluence$extraInvulnerableTicks;
    }

    @WrapOperation(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;knockback(DDD)V"))
    private void summonKnockback(LivingEntity victim, double strength, double x, double z, Operation<Void> original,
                                 @Local(argsOnly = true) DamageSource source) {
        if (source instanceof AttachmentEntityDamageSource summon && summon.appliesKnockback()) {
            AttachmentEntity entity = summon.getAttachmentEntity();
            Player owner = entity.getOwner();
            strength = entity.getKnockback();
            if (strength > 0 && owner != null) {
                AttributeInstance bonus = owner.getAttribute(ConfluenceMagicLib.SUMMON_KNOCKBACK);
                if (bonus != null) {
                    ModPrefix prefix = entity.getPrefix();
                    strength += bonus.getValue() * (prefix == null ? 1 : 1 + prefix.knockBack());
                }
                strength *= 0.8 + 0.4 * owner.getRandom().nextDouble();
            }
            if (entity instanceof IMomentumAttachmentEntity momentum) {
                Vec3 direction = momentum.getVelocity();
                if (direction.horizontalDistanceSqr() < 1.0E-10) {
                    direction = entity.getLookAngle();
                }
                if (direction.horizontalDistanceSqr() >= 1.0E-10) {
                    x = -direction.x;
                    z = -direction.z;
                }
            }
        }
        original.call(victim, strength, x, z);
    }

    @Inject(method = "checkFallDamage", at = @At("HEAD"), cancellable = true)
    private void fall(CallbackInfo ci, @Local(argsOnly = true) double motionY, @Local(argsOnly = true) BlockState blockState, @Local(argsOnly = true) BlockPos blockPos) {
        LivingEntity self = confluence$self();
        if (fallDistance >= 2.5F && blockState.is(NatureBlocks.THIN_ICE_BLOCK.get())) {
            if (TCUtils.isIceSafe(self)) return;
            ThinIceBlock.fall(self, blockPos);
            super.checkFallDamage(motionY, false, blockState, blockPos);
            ci.cancel();
            return;
        }
        confluence$setBreakEasyCrashBlock(false);
    }

    @WrapOperation(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;multiply(DDD)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 waterWalk(Vec3 instance, double factorX, double factorY, double factorZ, Operation<Vec3> original) {
        LivingEntity self = confluence$self();
        FluidType fluidType = getBlockStateOn().getFluidState().getType().getFluidType();
        if (fluidType == ModFluids.HONEY.type().get()) {
            if (!level().isClientSide) {
                HoneyEffect.applyHoneyEffect(self);
            }
            instance = instance.scale(0.8);
        } else if (fluidType == ModFluids.SHIMMER.type().get()) {
            if (getEyeInFluidType() == ModFluids.SHIMMER.type().get()) {
                ShimmerEffect.applyShimmerEffect(self, 0);
            }
            instance = instance.add(0, -0.03, 0);
        }
        if (self.hasEffect(ModEffects.FLIPPER.get())) {
            return original.call(instance, 0.96, 0.96, 0.96);
        }
        if (confluence$isInVoidSea()) {
            return original.call(instance, (double) HORIZONTAL_MOVEMENT_RESISTANCE, factorY, (double) HORIZONTAL_MOVEMENT_RESISTANCE);
        }
        return original.call(instance, factorX, factorY, factorZ);
    }

    /// 虚空海没有真实流体方块，移动时仍使用原版水下运动分支。
    @ModifyExpressionValue(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isInWater()Z"))
    private boolean confluence$voidSeaWater(boolean original) {
        return original || confluence$isInVoidSea();
    }

    @ModifyArg(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;moveRelative(FLnet/minecraft/world/phys/Vec3;)V"))
    private float confluence$voidSeaMovementSpeed(float original) {
        if (confluence$isInVoidSea()) {
            return original * (confluence$self().isSwimming() ? SWIMMING_SPEED : MOVEMENT_SPEED);
        }
        return original;
    }

    // 走陆地移动分支，保留脚下方块摩擦、移动属性和空中控制。
    @ModifyExpressionValue(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isAffectedByFluids()Z", ordinal = 0))
    private boolean confluence$useFluidTravel(boolean original) {
        return original && !ElixirEffects.usesUnderwaterFooting(confluence$self());
    }

    // 站稳时允许从水底起跳，离地后不再连续蹬水。
    @ModifyExpressionValue(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isAffectedByFluids()Z"))
    private boolean confluence$canJumpInWater(boolean original) {
        return original && (onGround() || !ElixirEffects.usesUnderwaterFooting(confluence$self()));
    }

    @ModifyExpressionValue(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getFluidTypeHeight(Lnet/minecraftforge/fluids/FluidType;)D", remap = false))
    private double confluence$jumpFluidDepth(double original) {
        return ElixirEffects.usesUnderwaterFooting(confluence$self()) ? 0.0 : original;
    }

    @ModifyArg(method = "travel", index = 1,
            slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;handleRelativeFrictionAndCalculateMovement(Lnet/minecraft/world/phys/Vec3;F)Lnet/minecraft/world/phys/Vec3;")),
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;setDeltaMovement(DDD)V"))
    private double confluence$underwaterFall(double vertical) {
        return ElixirEffects.underwaterFallSpeed(confluence$self(), vertical);
    }

    @Unique
    private boolean confluence$isInVoidSea() {
        LivingEntity self = confluence$self();
        return VoidSeaHelper.isTrigger(self);
    }

    /// 海面附近的实体随潮位差上下移动。
    @Inject(method = "tick", at = @At("TAIL"))
    private void confluence$moveWithVoidSea(CallbackInfo ci) {
        LivingEntity self = confluence$self();
        if (!VoidSeaHelper.isTrigger(self)) {
            return;
        }

        float height = VoidSeaHelper.getHeight();
        float heightO = VoidSeaHelper.getHeightO();
        if (self.getY() >= Math.min(height, heightO) - TIDE_SURFACE_RANGE
                && self.getY() <= Math.max(height, heightO)
                && height != heightO) {
            self.move(MoverType.SELF, new Vec3(0.0, height - heightO, 0.0));
        }
    }

    @ModifyExpressionValue(method = "handleOnClimbable", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isSuppressingSlidingDownLadder()Z"))
    private boolean checkRope(boolean original) {
        if (getInBlockState().is(ModTags.Blocks.ROPE)) {
            return !original;
        }
        return original;
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void readData(CompoundTag compound, CallbackInfo ci) {
        this.confluence$extraInvulnerableTicks = compound.getInt("ExtraInvulnerableTicks");
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void saveData(CompoundTag compound, CallbackInfo ci) {
        compound.putInt("ExtraInvulnerableTicks", confluence$extraInvulnerableTicks);
    }

    @ModifyExpressionValue(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;shouldDiscardFriction()Z"))
    private boolean discardWhenHasAnyHooked(boolean original) {
        return original || (confluence$self() instanceof Player player && !player.isCrouching() && BaseHookItem.hasAnyHooked(player));
    }

    @Inject(method = "handleEquipmentChanges", at = @At("HEAD"))
    private void handleArmorChanges(Map<EquipmentSlot, ItemStack> equipments, CallbackInfo ci) {
        if (confluence$self() instanceof ServerPlayer player) {
            for (Map.Entry<EquipmentSlot, ItemStack> entry : equipments.entrySet()) {
                EquipmentSlot slot = entry.getKey();
                if (slot.isArmor() && !ItemStack.isSameItem(entry.getValue(), getLastArmorItem(slot))) {
                    PlayerSpecialData.of(player).flushArmorSetBonus(player);
                    FlushArmorSetBonusPacketS2C.sendToPlayersTrackingTarget(player);
                    break;
                }
            }
        }
    }

    /// 重叠效果下的虚空海侵蚀由专用逻辑处理，取消原版世界底部伤害。
    @Inject(method = "onBelowWorld", at = @At("HEAD"), cancellable = true)
    private void confluence$onBelowWorld(CallbackInfo ci) {
        LivingEntity livingEntity = (LivingEntity) (Object) this;
        if (VoidSeaHelper.isTrigger(livingEntity)
                && VoidSeaHelper.isDimensionalOverlapEffect(livingEntity)) {
            ci.cancel();
        }
    }
}
