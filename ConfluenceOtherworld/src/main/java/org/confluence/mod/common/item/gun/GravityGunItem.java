package org.confluence.mod.common.item.gun;

import it.unimi.dsi.fastutil.objects.ObjectIntPair;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.lib.common.item.TooltipItem;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.api.item.ILeftClickStateItem;
import org.confluence.mod.common.attachment.GravityGunHold;
import org.confluence.mod.common.entity.GravityGunFallingBlockEntity;
import org.confluence.mod.common.entity.GravityGunItemEntity;
import org.confluence.mod.common.init.ModSoundEvents;
import org.confluence.mod.common.init.ModTiers;
import org.confluence.mod.util.ModUtils;
import org.confluence.mod.util.PlayerUtils;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.function.Predicate;

/// 零点能量场牵引器（重力枪）。
///
/// 右键抓取并保持，松开放下；左键发射抓取目标，未抓取时冲击准星指向的实体。
/// 只抓取掉落物和当前玩家最高镐力可挖掘的方块。
public class GravityGunItem extends TooltipItem implements GeoItem, ILeftClickStateItem {
    private static final double GRAB_RANGE = 12.0D;
    private static final double HOLD_BREAK_DISTANCE = 18.0D;
    private static final double THROW_SPEED = 1.8D;
    private static final double PUSH_SPEED = 1.2D;
    private static final float PUSH_DAMAGE = 6.7F;
    private static final double ITEM_TARGET_INFLATION = 0.35D;
    private static final int USE_DURATION = 72000;
    private static final int ANIMATION_TRANSITION_TICKS = 5;
    private static final String GUN_CONTROLLER = "gun";
    private static final String GRAB_ACTION = "grab";
    private static final String SHOOT_ACTION = "shoot";
    private static final String SHOOT_HOLD_ACTION = "shoot_hold";
    private static final RawAnimation IDLE_ANIMATION = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation GRAB_ANIMATION = RawAnimation.begin().thenPlayAndHold("grab");
    private static final RawAnimation SHOOT_ANIMATION = RawAnimation.begin()
            .then("fire", Animation.LoopType.PLAY_ONCE)
            .thenLoop("idle");
    private static final RawAnimation SHOOT_HOLD_ANIMATION = RawAnimation.begin()
            .then("fire", Animation.LoopType.PLAY_ONCE)
            .thenPlayAndHold("grab");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public GravityGunItem() {
        super(new Properties().stacksTo(1), ModRarity.CYAN, TooltipItem.getTooltipsFromString("gravity_gun", 3, ChatFormatting.GRAY));
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<GravityGunItem> controller = new GravityGunAnimationController(this, GUN_CONTROLLER, ANIMATION_TRANSITION_TICKS, state -> {
            AnimationController<GravityGunItem> animationController = state.getController();
            if (!animationController.isPlayingTriggeredAnimation()
                    && animationController.getCurrentRawAnimation() != IDLE_ANIMATION) {
                GravityGunAnimationController gravityGunController = (GravityGunAnimationController) animationController;
                gravityGunController.transitionLength(gravityGunController.consumeSmoothIdle() ? ANIMATION_TRANSITION_TICKS : 0);
                gravityGunController.setAnimation(IDLE_ANIMATION);
            }
            return PlayState.CONTINUE;
        });
        controller.triggerableAnim(GRAB_ACTION, GRAB_ANIMATION);
        controller.triggerableAnim(SHOOT_ACTION, SHOOT_ANIMATION);
        controller.triggerableAnim(SHOOT_HOLD_ACTION, SHOOT_HOLD_ANIMATION);
        controllers.add(controller);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void onLeftClick(Player player, ItemStack stack) {
        if (!(player instanceof ServerPlayer serverPlayer)
                || serverPlayer.isSpectator()) {
            return;
        }
        playShootAnimation(stack, serverPlayer);
        GravityGunHold hold = GravityGunHold.of(serverPlayer);
        Entity target = hold.getTarget();
        if (target != null && isValidTarget(serverPlayer, target)) {
            launch(serverPlayer, hold, target);
            return;
        }
        if (target != null) releaseHeld(serverPlayer);
        pushTarget(serverPlayer);
    }

    @Override
    public void onLeftRelease(Player player, ItemStack stack) {
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(stack);
        player.startUsingItem(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            playGrabAnimation(stack, serverPlayer);
            beginGrab(serverPlayer);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || context.getHand() != InteractionHand.MAIN_HAND)
            return InteractionResult.PASS;
        player.startUsingItem(context.getHand());
        if (!context.getLevel().isClientSide && player instanceof ServerPlayer serverPlayer) {
            playGrabAnimation(stack, serverPlayer);
            beginGrab(serverPlayer);
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity interactionTarget, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        player.startUsingItem(hand);
        if (!player.level().isClientSide && player instanceof ServerPlayer serverPlayer) {
            playGrabAnimation(stack, serverPlayer);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return USE_DURATION;
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entityLiving, int timeLeft) {
        if (!level.isClientSide && entityLiving instanceof ServerPlayer player) {
            releaseHeld(player);
            stopGunAnimation(stack, player);
        }
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player)) return;
        if (!(player.getMainHandItem().getItem() instanceof GravityGunItem)) {
            releaseHeld(player);
            return;
        }
        if (!isSelected || player.getMainHandItem() != stack) return;
        if (!player.isUsingItem() || !(player.getUseItem().getItem() instanceof GravityGunItem)) {
            releaseHeld(player);
            return;
        }
        serverTick(player);
    }

    @Override
    public boolean onDroppedByPlayer(ItemStack item, Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            releaseHeld(serverPlayer);
            stopGunAnimation(item, serverPlayer);
        }
        return true;
    }

    /// 放下当前目标；用于右键、死亡、退出和换手等需要中止抓取的场合。
    public static void releaseHeld(ServerPlayer player) {
        GravityGunHold hold = GravityGunHold.of(player);
        Entity target = hold.getTarget();
        hold.setTarget(null);
        if (target == null || target.isRemoved()) {
            return;
        }
        setHolder(target, null);
        target.setDeltaMovement(Vec3.ZERO);
        target.hurtMarked = true;
        target.hasImpulse = true;
        if (target instanceof ItemEntity item) item.setPickUpDelay(10);
        if (target instanceof FallingBlockEntity falling) falling.time = 0;
    }

    private static void beginGrab(ServerPlayer player) {
        GravityGunHold hold = GravityGunHold.of(player);
        Entity target = hold.getTarget();
        if (target != null && isValidTarget(player, target)) {
            setHolder(target, player);
            return;
        }
        if (target != null) releaseHeld(player);
        tryGrab(player);
    }

    private static void serverTick(ServerPlayer player) {
        GravityGunHold hold = GravityGunHold.of(player);
        Entity target = hold.getTarget();
        if (target == null) return;
        if (player.isSpectator() || !player.isAlive()
                || !(player.getMainHandItem().getItem() instanceof GravityGunItem)
                || !isValidTarget(player, target)) {
            releaseHeld(player);
        }
    }

    private static void launch(ServerPlayer player, GravityGunHold hold, Entity target) {
        hold.setTarget(null);
        setHolder(target, null);
        markLaunched(target, player);
        target.setDeltaMovement(player.getViewVector(1.0F).scale(THROW_SPEED));
        target.hurtMarked = true;
        target.hasImpulse = true;
        if (target instanceof ItemEntity item) item.setPickUpDelay(10);
        if (target instanceof FallingBlockEntity falling) falling.time = 0;
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), ModSoundEvents.GRAB.get(), SoundSource.PLAYERS, 0.8F, 1.25F);
    }

    private static void pushTarget(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0F);
        Vec3 end = eye.add(look.scale(GRAB_RANGE));
        BlockHitResult blockHit = level.clip(new ClipContext(
                eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player
        ));
        Vec3 limit = blockHit.getType() == HitResult.Type.BLOCK ? blockHit.getLocation() : end;
        Entity target = findEntity(level, player, eye, limit, entity -> true);
        if (target == null) return;
        LibEntityUtils.knockBackA2B(player, target, PUSH_SPEED, 0.0D);
        target.hurtMarked = true;
        if (target instanceof LivingEntity living && player.canAttack(living)) {
            living.hurt(player.damageSources().playerAttack(player), PUSH_DAMAGE);
        }
        level.playSound(null, target.getX(), target.getY(), target.getZ(), ModSoundEvents.GRAB.get(), SoundSource.PLAYERS, 0.8F, 0.7F);
    }

    private static void tryGrab(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0F);
        Vec3 end = eye.add(look.scale(GRAB_RANGE));
        BlockHitResult blockHit = level.clip(new ClipContext(
                eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player
        ));
        Vec3 entityEnd = blockHit.getType() == HitResult.Type.BLOCK ? blockHit.getLocation() : end;
        Entity entity = findEntity(level, player, eye, entityEnd, GravityGunItem::canGrabEntity);
        if (entity != null) {
            if (entity instanceof ItemEntity item) {
                startHolding(player, GravityGunItemEntity.convert(item));
                return;
            }
            if (entity instanceof FallingBlockEntity falling) {
                startHolding(player, GravityGunFallingBlockEntity.convert(falling));
                return;
            }
        }
        if (blockHit.getType() != HitResult.Type.BLOCK) return;
        BlockPos pos = blockHit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (!canGrabBlock(player, pos, state)) return;
        startHolding(player, createFallingBlock(level, pos, state));
    }

    private static void startHolding(ServerPlayer player, Entity target) {
        if (!setHolder(target, player)) {
            releaseHeld(player);
            return;
        }
        GravityGunHold.of(player).setTarget(target);
        ServerLevel level = player.serverLevel();
        level.playSound(null, target.getX(), target.getY(), target.getZ(), ModSoundEvents.GRAB.get(), SoundSource.PLAYERS, 0.8F, 1.0F);
    }

    private static @Nullable Entity findEntity(ServerLevel level, Entity exclude, Vec3 eye, Vec3 end, Predicate<Entity> filter) {
        if (eye.distanceToSqr(end) < 1.0E-4D) return null;
        AABB bounds = new AABB(eye, end).inflate(1.0D);
        Entity nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (Entity entity : level.getEntities(exclude, bounds, candidate -> !candidate.isSpectator()
                && candidate.isAlive()
                && !candidate.isRemoved()
                && candidate != exclude
                && filter.test(candidate))) {
            Vec3 hit = entity.getBoundingBox()
                    .inflate(entity.getPickRadius() + (entity instanceof ItemEntity ? ITEM_TARGET_INFLATION : 0.0D))
                    .clip(eye, end)
                    .orElse(null);
            if (hit == null) continue;
            double distance = hit.distanceToSqr(eye);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = entity;
            }
        }
        return nearest;
    }

    private static boolean canGrabEntity(Entity entity) {
        return entity instanceof ItemEntity || entity instanceof FallingBlockEntity;
    }

    private static boolean canGrabBlock(ServerPlayer player, BlockPos pos, BlockState state) {
        if (ModUtils.shouldDenyGrab(player, pos, state)) return false;
        return hasDiggingPower(player, state);
    }

    private static boolean hasDiggingPower(ServerPlayer player, BlockState state) {
        ObjectIntPair<ItemStack> best = PlayerUtils.getMaxDiggingPowerItem(player);
        ItemStack pickaxe = best.left();
        int power = best.rightInt();
        return !pickaxe.isEmpty() && power > 0 && ModTiers.isCorrectToolForDrops(power, pickaxe, state);
    }

    private static GravityGunFallingBlockEntity createFallingBlock(ServerLevel level, BlockPos pos, BlockState state) {
        GravityGunFallingBlockEntity falling = GravityGunFallingBlockEntity.create(level, pos, state, null);
        level.setBlock(pos, state.getFluidState().createLegacyBlock(), 3);
        level.addFreshEntity(falling);
        return falling;
    }

    private static boolean setHolder(Entity target, @Nullable Player player) {
        if (target instanceof GravityGunItemEntity item) {
            item.setHolder(player);
            return true;
        }
        if (target instanceof GravityGunFallingBlockEntity falling) {
            falling.setHolder(player);
            return true;
        }
        return false;
    }

    private static void markLaunched(Entity target, ServerPlayer player) {
        if (target instanceof GravityGunItemEntity item) {
            item.onLaunched(player, PUSH_DAMAGE);
        } else if (target instanceof GravityGunFallingBlockEntity falling) {
            falling.onLaunched(player, PUSH_DAMAGE);
        }
    }

    private static boolean isValidTarget(ServerPlayer player, Entity target) {
        return (target instanceof ItemEntity || target instanceof FallingBlockEntity)
                && target.isAlive()
                && !target.isRemoved()
                && target.level() == player.level()
                && target.distanceToSqr(player) <= HOLD_BREAK_DISTANCE * HOLD_BREAK_DISTANCE;
    }

    private void playGrabAnimation(ItemStack stack, ServerPlayer player) {
        triggerGunAnimation(stack, player, GRAB_ACTION);
    }

    private void playShootAnimation(ItemStack stack, ServerPlayer player) {
        String action = player.isUsingItem() && player.getUseItem().getItem() instanceof GravityGunItem
                ? SHOOT_HOLD_ACTION
                : SHOOT_ACTION;
        triggerGunAnimation(stack, player, action);
    }

    private void triggerGunAnimation(ItemStack stack, ServerPlayer player, String action) {
        long instanceId = GeoItem.getOrAssignId(stack, player.serverLevel());
        stopGunAnimations(player, instanceId);
        triggerAnim(player, instanceId, GUN_CONTROLLER, action);
    }

    private void stopGunAnimation(ItemStack stack, ServerPlayer player) {
        long instanceId = GeoItem.getOrAssignId(stack, player.serverLevel());
        stopGunAnimations(player, instanceId);
    }

    private void stopGunAnimations(ServerPlayer player, long instanceId) {
        stopTriggeredAnim(player, instanceId, GUN_CONTROLLER, GRAB_ACTION);
        stopTriggeredAnim(player, instanceId, GUN_CONTROLLER, SHOOT_ACTION);
        stopTriggeredAnim(player, instanceId, GUN_CONTROLLER, SHOOT_HOLD_ACTION);
    }

    private static final class GravityGunAnimationController extends AnimationController<GravityGunItem> {
        private boolean smoothNextIdle;

        private GravityGunAnimationController(GravityGunItem animatable, String name, int transitionTicks, AnimationStateHandler<GravityGunItem> handler) {
            super(animatable, name, transitionTicks, handler);
        }

        @Override
        public boolean tryTriggerAnimation(String animName) {
            smoothNextIdle = false;
            transitionLength(0);
            return super.tryTriggerAnimation(animName);
        }

        @Override
        protected boolean stopTriggeredAnimation() {
            var animation = getCurrentAnimation();
            smoothNextIdle = animation != null && "grab".equals(animation.animation().name());
            return super.stopTriggeredAnimation();
        }

        private boolean consumeSmoothIdle() {
            boolean smooth = smoothNextIdle;
            smoothNextIdle = false;
            return smooth;
        }
    }
}
