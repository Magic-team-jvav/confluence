package org.confluence.mod.mixin.world.entity;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import it.unimi.dsi.fastutil.objects.Reference2LongMap;
import it.unimi.dsi.fastutil.objects.Reference2LongOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.fluids.FluidType;
import org.confluence.lib.ConfluenceMagicLib;
import org.confluence.lib.common.effect.HoneyEffect;
import org.confluence.mod.api.summon.OwnedSummon;
import org.confluence.mod.common.attachment.PlayerSpecialData;
import org.confluence.mod.common.block.natural.ThinIceBlock;
import org.confluence.mod.common.component.prefix.ModPrefix;
import org.confluence.mod.common.effect.beneficial.ElixirEffects;
import org.confluence.mod.common.effect.flask.FlaskEffect;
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
import org.confluence.mod.util.VoidSeaHelper;
import org.confluence.terra_curio.mixin.accessor.ItemEntityAccessor;
import org.confluence.terra_curio.util.TCUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collection;
import java.util.Map;
import java.util.Stack;
import java.util.function.Consumer;

import static org.confluence.mod.util.VoidSeaConstants.*;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin extends Entity implements ILivingEntity {
    @Shadow(remap = false)
    protected Stack<DamageContainer> damageContainers;

    @Override
    public DamageContainer confluence$getCurrentDamageContainer() {
        return damageContainers == null || damageContainers.empty() ? null : damageContainers.peek();
    }

    @Shadow
    public abstract ItemStack getLastArmorItem(EquipmentSlot slot);

    @Unique
    private final Reference2LongMap<Object> confluence$immunityDeadlines = new Reference2LongOpenHashMap<>();
    @Unique
    private boolean confluence$breakingEasyCrashBlock;
    @Unique
    private int confluence$extraInvulnerableTicks;
    @Unique
    private ServerPlayer confluence$summonExperienceRecipient;

    public LivingEntityMixin(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    @WrapOperation(method = "dropAllDeathLoot", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;dropExperience(Lnet/minecraft/world/entity/Entity;)V"))
    private void summonExperienceRecipient(LivingEntity victim, Entity killer, Operation<Void> original,
                                           @Local(argsOnly = true) DamageSource source) {
        ServerPlayer previousRecipient = confluence$summonExperienceRecipient;
        confluence$summonExperienceRecipient = source instanceof AttachmentEntityDamageSource summon
                && summon.getOwner() instanceof ServerPlayer player
                && TCUtils.hasType(player, AccessoryItems.AUTO$GET$EXPERIENCE) ? player : null;
        try {
            original.call(victim, killer);
        } finally {
            confluence$summonExperienceRecipient = previousRecipient;
        }
    }

    @WrapOperation(method = "dropExperience", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ExperienceOrb;award(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/phys/Vec3;I)V"))
    private void collectSummonExperience(ServerLevel level, Vec3 position, int reward, Operation<Void> original) {
        ServerPlayer player = confluence$summonExperienceRecipient;
        if (player != null && reward > 0) {
            int previousDelay = player.takeXpDelay;
            int uncollectedExperience = 0;
            try {
                while (reward > 0) {
                    int value = ExperienceOrb.getExperienceValue(reward);
                    reward -= value;
                    ExperienceOrb orb = new ExperienceOrb(player.serverLevel(), player.getX(), player.getY(), player.getZ(), value);
                    player.takeXpDelay = 0;
                    orb.playerTouch(player);
                    if (!orb.isRemoved()) {
                        uncollectedExperience += value;
                    }
                }
            } finally {
                player.takeXpDelay = previousDelay;
            }
            reward = uncollectedExperience;
        }
        original.call(level, position, reward);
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

    @Override
    public int confluence$getExtraInvulnerableTicks() {
        return confluence$extraInvulnerableTicks;
    }

    @Inject(method = "checkFallDamage", at = @At("HEAD"), cancellable = true)
    private void fall(CallbackInfo ci, @Local(argsOnly = true) double motionY, @Local(argsOnly = true) BlockState blockState, @Local(argsOnly = true) BlockPos blockPos) {
        LivingEntity self = confluence$self();
        if (fallDistance >= 2.5F && blockState.is(NatureBlocks.THIN_ICE_BLOCK)) {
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
        FluidType fluidType = self.getBlockStateOn().getFluidState().getType().getFluidType();
        if (fluidType == ModFluids.HONEY.type().get()) {
            if (!level().isClientSide) {
                HoneyEffect.applyHoneyEffect(self);
            }
            instance = instance.scale(0.8);
        } else if (fluidType == ModFluids.SHIMMER.type().get()) {
            if (self.getEyeInFluidType() == ModFluids.SHIMMER.type().get()) {
                ShimmerEffect.applyShimmerEffect(self, 0);
            }
            instance = instance.add(0, -0.03, 0);
        }
        if (self.hasEffect(ModEffects.FLIPPER)) {
            return original.call(instance, 0.96, 0.96, 0.96);
        }
        if (confluence$isInVoidSea()) {
            return original.call(instance, (double) HORIZONTAL_MOVEMENT_RESISTANCE, factorY, (double) HORIZONTAL_MOVEMENT_RESISTANCE);
        }
        return original.call(instance, factorX, factorY, factorZ);
    }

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

    @ModifyExpressionValue(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getFluidTypeHeight(Lnet/neoforged/neoforge/fluids/FluidType;)D"))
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

    @WrapWithCondition(method = "triggerOnDeathMobEffects", at = @At(value = "INVOKE", target = "Ljava/util/Map;clear()V"))
    private boolean cacheFlasks(Map<Holder<MobEffect>, MobEffectInstance> instance) {
        return FlaskEffect.saveFlaskEffects(instance);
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
                if (EquipmentSlotGroup.ARMOR.test(slot) && !ItemStack.isSameItem(entry.getValue(), getLastArmorItem(slot))) {
                    PlayerSpecialData.of(player).flushArmorSetBonus(player);
                    FlushArmorSetBonusPacketS2C.sendToPlayersTrackingTarget(player);
                    break;
                }
            }
        }
    }

    @Inject(method = "onBelowWorld", at = @At("HEAD"), cancellable = true)
    private void confluence$onBelowWorld(CallbackInfo ci) {
        LivingEntity livingEntity = (LivingEntity) (Object) this;
        if (VoidSeaHelper.isTrigger(livingEntity)
                && VoidSeaHelper.isDimensionalOverlapEffect(livingEntity)) {
            ci.cancel();
        }
    }
}
