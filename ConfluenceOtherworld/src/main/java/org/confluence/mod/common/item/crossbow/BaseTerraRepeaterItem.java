package org.confluence.mod.common.item.crossbow;

import com.google.common.base.Suppliers;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.ConfluenceMagicLib;
import org.confluence.lib.common.LibAttributes;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.lib.common.item.TooltipItem;
import org.confluence.lib.util.DelayTaskHolder;
import org.confluence.lib.util.LibEnchantmentUtils;
import org.confluence.mod.api.event.ranged.ArrowVolleyEvent;
import org.confluence.mod.api.event.ranged.RepeaterFeedEvent;
import org.confluence.mod.api.item.ILeftClickStateItem;
import org.confluence.mod.api.item.IWeaponTooltip;
import org.confluence.mod.common.attachment.LeftClickCooldowns;
import org.confluence.mod.common.attachment.LeftClickState;
import org.confluence.mod.common.component.RepeaterContents;
import org.confluence.mod.common.entity.projectile.arrow.BaseArrowEntity;
import org.confluence.mod.common.init.ModDataComponentTypes;
import org.confluence.mod.common.init.ModSoundEvents;
import org.confluence.mod.common.item.bow.BaseTerraBowItem;
import org.confluence.mod.common.item.tooltipcomponent.RepeaterComponent;
import org.confluence.mod.mixed.IAbstractArrow;
import org.confluence.mod.network.s2c.RepeaterShootingPayloadS2C;
import org.confluence.mod.util.ModUtils;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.mesdag.portlib.attachment.IPortAttachmentHolder;
import org.mesdag.portlib.event.PortEventHandler;
import org.mesdag.portlib.wrapper.common.extensions.IPortItemPropertiesExtension;
import org.mesdag.portlib.wrapper.common.extensions.IPortLivingEntityExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

public class BaseTerraRepeaterItem extends CrossbowItem implements ILeftClickStateItem, IWeaponTooltip {
    public static final List<Component> TOOLTIP = TooltipItem.getTooltipsFromString("repeater", 2, ChatFormatting.GRAY);

    public static final String ATTACK_SPEED_TEXT = "attribute.name.repeater.attack_speed";
    public static final String KNOCKBACK_TEXT = "attribute.name.repeater.knockback";
    public static final String TORRENT_COUNT_TEXT = "attribute.name.repeater.torrent_count";
    public static final String CONCURRENCY_COUNT_TEXT = "attribute.name.repeater.concurrency_count";
    public static final String FIRING_INTERVAL_TEXT = "attribute.name.repeater.firing_interval";
    public static final String RELOAD_SPEED_TEXT = "attribute.name.repeater.reload_speed";
    public static final String ARROW_CAPACITY_TEXT = "attribute.name.repeater.arrow_capacity";

    public static final String REPEATER_CONTINUOUS_SHOOTING = "repeater.continuous_shooting";
    public static final String REPEATER_SHOOTING = "repeater.shooting";

    private static final Supplier<List<Item>> SHARED_COOLDOWN_ITEMS = Suppliers.memoize(() ->
            BuiltInRegistries.ITEM.stream().filter(BaseTerraRepeaterItem.class::isInstance).toList());

    private boolean startSoundPlayed;
    private boolean midLoadSoundPlayed;

    /// 基础伤害
    private final float baseDamage;
    /// 击退
    private final float baseKnockback;
    /// 装弹速度
    private final int baseReloadSpeed;
    /// 射击间隔
    private final int baseShootInterval;
    /// 容量
    private final int baseCapacity;
    /// 基础箭矢速度
    private final float baseArrowSpeed;
    /// 连发个数（每次射击会射出多少支箭，每个间隔一帧）
    private final IRandomCount baseBurstCount;
    /// 并发个数（同时射出多少支箭，有一定的散射角度）
    private final IRandomCount baseConcurrentCount;
    /// 并发角度（并发个数时，每个箭的偏移角度）
    private final IRandomCount baseConcurrentAngle;
    /// 并发间隔（并发个数时，每个箭的间隔）
    private final IRandomCount baseConcurrentInterval;
    /// 弹药限制
    private final AmmunitionRestrictions ammunitionRestrictions;

    private final ModifyArrowBuilder modifyArrowBuilder;

    /// 构造连弩
    ///
    /// @param properties         物品属性
    /// @param baseDamage         基础伤害
    /// @param modifyArrowBuilder 箭矢修改构建器
    /// @param repeaterBuilder    连弩构建器
    public BaseTerraRepeaterItem(Properties properties, float baseDamage, ModifyArrowBuilder modifyArrowBuilder, Builder repeaterBuilder) {
        super(modifyArrowBuilder.buildProperties(properties.stacksTo(1)
                .component(ModDataComponentTypes.REPEATER_CONTENTS, RepeaterContents.fromItems(repeaterBuilder.capacity))));
        this.baseReloadSpeed = repeaterBuilder.reloadSpeed;
        this.baseShootInterval = repeaterBuilder.shootInterval;
        this.baseCapacity = repeaterBuilder.capacity;
        this.baseArrowSpeed = repeaterBuilder.arrowSpeed;
        this.baseBurstCount = repeaterBuilder.burstCount;
        this.baseConcurrentCount = repeaterBuilder.concurrentCount;
        this.ammunitionRestrictions = repeaterBuilder.ammunitionRestrictions;
        this.baseKnockback = repeaterBuilder.knockback;
        this.baseConcurrentAngle = repeaterBuilder.concurrentAngle;
        this.baseConcurrentInterval = repeaterBuilder.concurrentInterval;
        this.baseDamage = baseDamage;
        this.modifyArrowBuilder = modifyArrowBuilder;
    }

    /// 构造连弩
    ///
    /// @param baseDamage            基础伤害
    /// @param bowModifyArrowBuilder 箭矢修改构建器
    /// @param repeaterBuilder       连弩构建器
    public BaseTerraRepeaterItem(float baseDamage, ModifyArrowBuilder bowModifyArrowBuilder, Builder repeaterBuilder) {
        this(new Properties(), baseDamage, bowModifyArrowBuilder, repeaterBuilder);
    }

    public int getReloadSpeed(LivingEntity shooter, InteractionHand hand) {
        return getReloadSpeed(shooter, shooter.getItemInHand(hand));
    }

    ///  获取装填速度
    public int getReloadSpeed(LivingEntity shooter, ItemStack stack) {
        int quickChargeLevel = LibEnchantmentUtils.getEnchantmentLevel(Enchantments.QUICK_CHARGE, stack);
        return Math.max(1, baseReloadSpeed - quickChargeLevel * 5);
    }

    public int getShootInterval(LivingEntity shooter, InteractionHand hand) {
        return getShootInterval(shooter, shooter.getItemInHand(hand));
    }

    /// 获取射击间隔
    public int getShootInterval(LivingEntity shooter, ItemStack stack) {
        return baseShootInterval;
    }

    public int getCapacity() {
        return this.baseCapacity;
    }

    public float getArrowSpeed(LivingEntity shooter, InteractionHand hand) {
        return this.baseArrowSpeed;
    }

    public int getBurstCount(LivingEntity shooter, InteractionHand hand) {
        int processProjectileCount;
        if (shooter.level() instanceof ServerLevel) {
            ItemStack stack = shooter.getItemInHand(hand);
            int level = LibEnchantmentUtils.getEnchantmentLevel(Enchantments.MULTISHOT, stack);
            int count = level > 0 ? 3 : 1;
            processProjectileCount = count - level;
        } else {
            processProjectileCount = 0;
        }
        return Math.round(this.baseBurstCount.getCount(shooter.getRandom1211())) + processProjectileCount;
    }

    public int getConcurrentCount(LivingEntity shooter, InteractionHand hand) {
        return Math.round(this.baseConcurrentCount.getCount(shooter.getRandom1211()));
    }

    public float getConcurrentAngle(LivingEntity shooter, InteractionHand hand) {
        return this.baseConcurrentAngle.getCount(shooter.getRandom1211());
    }

    public float getConcurrentInterval(LivingEntity shooter, InteractionHand hand) {
        return this.baseConcurrentInterval.getCount(shooter.getRandom1211());
    }

    public float getDamage(LivingEntity shooter, InteractionHand hand) {
        return this.baseDamage;
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack stack, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess access) {
        if (other.isEmpty()) {
            return action == ClickAction.SECONDARY && unloadFirstContents(stack, player, access);
        }
        if (!getAllSupportedProjectiles(stack).test(other)) {
            return false;
        }
        int requested = switch (action) {
            case PRIMARY -> other.getCount();
            case SECONDARY -> 1;
        };
        int inserted = insertIntoContents(stack, other, requested);
        if (inserted == 0) {
            return false;
        }
        other.shrink(inserted);
        playAerialShootingSound(player);
        return true;
    }

    private boolean unloadFirstContents(ItemStack weapon, Player player, SlotAccess access) {
        RepeaterContents contents = getContents(weapon);
        List<ItemStack> stored = copyContents(contents);
        if (stored.isEmpty()) {
            return false;
        }
        if (!access.set(stored.remove(0))) {
            return false;
        }
        setContents(weapon, RepeaterContents.fromItems(stored, contents.getMaxItemCapacity()));
        playRemoveSound(player);
        return true;
    }

    public static boolean isCharged(ItemStack crossbowStack) {
        RepeaterContents contents = crossbowStack.get(ModDataComponentTypes.REPEATER_CONTENTS);
        return contents != null && !contents.isEmpty();
    }

    protected static Vector3f getProjectileShotVector(LivingEntity shooter, Vec3 distance, float angle) {
        Vector3f vector3f = distance.toVector3f().normalize();
        Vector3f vector3f1 = new Vector3f(vector3f).cross(new Vector3f(0.0F, 1.0F, 0.0F));
        if ((double) vector3f1.lengthSquared() <= 1.0E-7) {
            Vec3 vec3 = shooter.getUpVector(1.0F);
            vector3f1 = new Vector3f(vector3f).cross(vec3.toVector3f());
        }

        Vector3f vector3f2 = new Vector3f(vector3f).rotateAxis(Mth.HALF_PI, vector3f1.x, vector3f1.y, vector3f1.z);
        return new Vector3f(vector3f).rotateAxis(angle * Mth.DEG_TO_RAD, vector3f2.x, vector3f2.y, vector3f2.z);
    }

    protected static float getShotPitch(RandomSource random, int index) {
        return index == 0 ? 1.0F : getRandomShotPitch((index & 1) == 1, random);
    }

    protected static float getRandomShotPitch(boolean isHighPitched, RandomSource random) {
        float f = isHighPitched ? 0.63F : 0.43F;
        return 1.0F / (random.nextFloat() * 0.5F + 1.8F) + f;
    }

    private static InteractionHand getHand(Player player, ItemStack itemStack) {
        return player.getMainHandItem() == itemStack ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
    }

    private void playRemoveSound(Entity entity) {
        entity.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8F, 0.8F + entity.level().getRandom().nextFloat() * 0.4F);
    }

    private void playAerialShootingSound(Entity entity) {
        entity.playSound(ModSoundEvents.REPEATER_ITEM_AERIAL_SHOOTING.get());
    }

    private static RepeaterFeedEvent.@Nullable Source getAmmoSource(Player player, ItemStack weapon) {
        return PortEventHandler.postEventWithReturn(new RepeaterFeedEvent(player, weapon)).getSource();
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean shootingPerform(Level level, LivingEntity shooter, InteractionHand hand, ItemStack weapon, float velocity, float inaccuracy, @Nullable LivingEntity target, boolean isConsume) {
        if (!(level instanceof ServerLevel serverlevel)) {
            return false;
        }
        List<ItemStack> itemStacks;
        var source = shooter instanceof Player player ? getAmmoSource(player, weapon) : null;
        if (source != null) {
            ItemStack arrow = source.extract(!isConsume);
            if (arrow.isEmpty()) return false;
            itemStacks = List.of(arrow);
        } else {
            itemStacks = extractFromContents(weapon, 1, !isConsume);
        }
        if (itemStacks.isEmpty()) {
            return false;
        }
        this.shoot(serverlevel, shooter, hand, weapon, itemStacks, velocity, inaccuracy, true, target);
        if (shooter instanceof ServerPlayer serverplayer) {
            // 告诉客户端玩家已发射
            RepeaterShootingPayloadS2C.sendToClient(serverplayer);
            CriteriaTriggers.SHOT_CROSSBOW.trigger(serverplayer, weapon);
            serverplayer.awardStat(Stats.ITEM_USED.get(weapon.getItem()));
        }

        return true;
    }

    protected boolean shootingPerformContinuousShooting(Player player, ItemStack itemStack, int countCount, DelayTaskHolder delayTaskHolder, InteractionHand hand, Level level, float shootingPower) {
        if (delayTaskHolder.containsTask(hand, REPEATER_CONTINUOUS_SHOOTING)) {
            return false;
        }
        int[] remainingShots = {countCount - 1};
        delayTaskHolder.addTask(hand, REPEATER_CONTINUOUS_SHOOTING, DelayTaskHolder.createTaskBilder()
                .repeatCount(countCount - 1)
                .removedTick(1)
                .resultRun((tick, maxTick, task) -> {
                    if (!LeftClickState.of(player).isPressed(itemStack)
                            || !player.isAlive() || player.isSpectator() || player.isUsingItem()
                            || player.getItemInHand(hand) != itemStack
                            || player.containerMenu != player.inventoryMenu
                            || !shootingPerform(level, player, hand, itemStack, shootingPower, 1.0F, null, true)) {
                        task.remove();
                        delayTaskHolder.removeTask(hand, REPEATER_CONTINUOUS_SHOOTING);
                        return 0;
                    }
                    if (--remainingShots[0] <= 0) {
                        task.remove();
                        delayTaskHolder.removeTask(hand, REPEATER_CONTINUOUS_SHOOTING);
                    }
                    return 0;
                }).build());
        return true;
    }

    @Override
    public void shoot(ServerLevel level, LivingEntity shooter, InteractionHand hand, ItemStack weapon, List<ItemStack> projectileItems, float velocity, float inaccuracy, boolean isCrit, @Nullable LivingEntity target) {
        ItemStack weaponSample = weapon.copy();
        ItemStack firedAmmo = ItemStack.EMPTY;
        float processProjectileSpread = 0.0F;
        int projectileItemsCount = projectileItems.size();

        float angleIncrement = projectileItemsCount == 1 ? 0.0F : 2.0F * processProjectileSpread / (float) (projectileItemsCount - 1);
        float initialAngleOffset = (float) ((projectileItemsCount - 1) % 2) * angleIncrement / 2.0F;

        int signFactor = shooter.getRandom1211().nextBoolean() ? 1 : -1;
        for (int itemstackIndex = 0; itemstackIndex < projectileItemsCount; itemstackIndex++) {
            ItemStack itemstack = projectileItems.get(itemstackIndex);
            if (itemstack.isEmpty()) {
                continue;
            }
            float projectileVelocity = itemstack.is(Items.FIREWORK_ROCKET) ? velocity * 0.507f : velocity;
            int i = (itemstackIndex % 2 == 0 ? itemstackIndex - 1 : -itemstackIndex) * signFactor;
            int concurrentCount = getConcurrentCount(shooter, hand);

            int multiShootCount = !modifyArrowBuilder.canMultiShoot.test(itemstack) ? 1 : concurrentCount;
            int signFactor1 = shooter.getRandom1211().nextBoolean() ? 1 : -1;
            for (int projectileIndex = 0; projectileIndex < concurrentCount; projectileIndex++) {
                int i1 = (projectileIndex % 2 == 0 ? projectileIndex - 1 : -projectileIndex) * signFactor1;

                float angle = projectileIndex > 0 ? getConcurrentAngle(shooter, hand) * i : 0;
                float angleY = initialAngleOffset * angleIncrement + angle;

                Projectile projectile = createProjectile(level, shooter, weapon, itemstack, isCrit);
                if (projectile instanceof AbstractArrow abstractArrow) {
                    abstractArrow.setBaseDamage(getDamage(shooter, hand));
                }
                shootProjectile(shooter, projectile, itemstackIndex, projectileVelocity, inaccuracy + modifyArrowBuilder.inaccuracy, angleY, target);
                float y = itemstackIndex > 0 ? getConcurrentInterval(shooter, hand) * i : 0;
                float z = projectileIndex > 0 ? getConcurrentInterval(shooter, hand) * i1 : 0;
                Vec3 offset = projectileItemsCount <= multiShootCount ? new Vec3(0, y, z) : new Vec3(0, z, y);
                BaseTerraBowItem.transformAndApplyOffsetToProjectile(projectile, offset);
                BaseTerraBowItem.processArrowBaseEffects(shooter, hand, weapon, projectile, itemstackIndex, multiShootCount);
                if (projectile instanceof IAbstractArrow abstractArrow) {
                    abstractArrow.confluence$setDamageNotAffectedBySpeedBonus(true);
                    if (itemstackIndex > 0 || projectileIndex > 0) {
                        abstractArrow.confluence$setDisappearingOnGround(true);
                    }
                }
                if (level.addFreshEntity(projectile) && firedAmmo.isEmpty()) {
                    firedAmmo = itemstack.copyWithCount(1);
                }
            }

            weapon.hurtAndBreak(this.getDurabilityUse(itemstack), shooter, IPortLivingEntityExtension.getSlotForHand(hand));
            if (weapon.isEmpty()) {
                break;
            }
        }
        if (!firedAmmo.isEmpty()) {
            PortEventHandler.postEvent(new ArrowVolleyEvent(shooter, weaponSample, firedAmmo));
        }
    }

    @Override
    public void shootProjectile(LivingEntity shooter, Projectile projectile, int index, float velocity, float inaccuracy, float angle, @Nullable LivingEntity target) {
        Vector3f vector3f;
        if (target != null) {
            double d0 = target.getX() - shooter.getX();
            double d1 = target.getZ() - shooter.getZ();
            double d2 = Math.sqrt(d0 * d0 + d1 * d1);
            double d3 = target.getY(0.3333333333333333) - projectile.getY() + d2 * 0.2F;
            vector3f = getProjectileShotVector(shooter, new Vec3(d0, d3, d1), angle);
        } else {
            Vec3 vec3 = shooter.getUpVector(1.0F);
            Quaternionf quaternionf = new Quaternionf().setAngleAxis(angle * Mth.DEG_TO_RAD, vec3.x, vec3.y, vec3.z);
            Vec3 vec31 = shooter.getViewVector(1.0F);
            vector3f = vec31.toVector3f().rotate(quaternionf);
        }

        projectile.shoot(vector3f.x(), vector3f.y(), vector3f.z(), velocity, inaccuracy);
        float f = getShotPitch(shooter.getRandom1211(), index);
        shooter.level().playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(), SoundEvents.CROSSBOW_SHOOT, shooter.getSoundSource(), 1.0F, f);
    }

    @Override
    public void onLeftClick(Player player, ItemStack itemStack) {
        if (player.level().isClientSide || !player.isAlive() || player.isSpectator()) {
            return;
        }

        InteractionHand hand = getHand(player, itemStack);
        DelayTaskHolder holder = DelayTaskHolder.of((IPortAttachmentHolder) player);
        if (holder.containsTask(hand, REPEATER_SHOOTING)) {
            return;
        }

        holder.addTask(hand, REPEATER_SHOOTING, DelayTaskHolder.createTaskBilder()
                .repeatCount(-1)
                .removedTick(0)
                .resultRun((tick, maxTick, task) -> {
                    if (!LeftClickState.of(player).isPressed(itemStack)
                            || !player.isAlive() || player.isSpectator()
                            || player.getItemInHand(hand) != itemStack
                            || player.containerMenu != player.inventoryMenu) {
                        task.remove();
                        onLeftRelease(player, itemStack);
                        return 0;
                    }

                    shootOnLeftClick(player, itemStack, false);
                    return 0;
                }).build());
        shootOnLeftClick(player, itemStack, true);
    }

    private void shootOnLeftClick(Player player, ItemStack itemStack, boolean playEmptySound) {
        if (player.isUsingItem()) {
            return;
        }

        LeftClickCooldowns cooldowns = LeftClickCooldowns.of(player);
        if (cooldowns.isOnCooldown(itemStack.getItem())) {
            return;
        }

        if (getAmmoSource(player, itemStack) == null && getContents(itemStack).isEmpty()) {
            if (playEmptySound) {
                playAerialShootingSound(player);
            }
            return;
        }

        InteractionHand hand = getHand(player, itemStack);
        Level level = player.level();
        int burstCount = getBurstCount(player, hand);
        float shootingPower = getArrowSpeed(player, hand);
        if (!shootingPerform(level, player, hand, itemStack, shootingPower, 1.0F, null, true)) {
            return;
        }

        cooldowns.addSharedCooldown(SHARED_COOLDOWN_ITEMS.get(), Math.max(1, getShootInterval(player, itemStack)));
        if (burstCount > 1) {
            shootingPerformContinuousShooting(player, itemStack, burstCount, DelayTaskHolder.of((IPortAttachmentHolder) player), hand, level, shootingPower);
        }
    }

    @Override
    public void onLeftRelease(Player player, ItemStack itemStack) {
        if (player.level().isClientSide) return;
        InteractionHand hand = InteractionHand.MAIN_HAND;
        DelayTaskHolder delayTaskHolder = DelayTaskHolder.of((IPortAttachmentHolder) player);
        delayTaskHolder.removeTask(hand, REPEATER_SHOOTING);
        delayTaskHolder.removeTask(hand, REPEATER_CONTINUOUS_SHOOTING);
    }

    @Override
    public boolean canSwitchWithoutRelease(Player player, ItemStack stack) {
        return false;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack itemstack = player.getItemInHand(hand);
        if (getAmmoSource(player, itemstack) != null)
            return InteractionResultHolder.consume(itemstack);
        RepeaterContents contents = getContents(itemstack);
        if (contents.isEmpty() && !player.getProjectile(itemstack).isEmpty()) {
            startSoundPlayed = false;
            midLoadSoundPlayed = false;
            player.startUsingItem(hand);
        }
        return InteractionResultHolder.consume(itemstack);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entityLiving, int timeLeft) {
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity livingEntity) {
        return stack;
    }

    @Override
    public void onStopUsing(ItemStack stack, LivingEntity entity, int count) {
        int i = getUseDuration(stack, entity) - count;
        float f = getPowerForTime(i, stack, entity);
        if (f < 1.0F || !tryLoadProjectiles(entity, stack)) {
            return;
        }
        Level level = entity.level();
        if (level.isClientSide) {
            level.playLocalSound(entity.getX(), entity.getY(), entity.getZ(), ModSoundEvents.BOW_COOLDOWN_RECOVERY.get(), entity.getSoundSource(), 1.0F, 1.0F, false);
        }
        level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.CROSSBOW_LOADING_END,
                entity.getSoundSource(), 1.0F, 1.0F / (level.getRandom().nextFloat() * 0.5F + 1.0F) + 0.2F);
    }

    protected boolean tryLoadProjectiles(LivingEntity shooter, ItemStack weapon) {
        if (shooter instanceof Player player && getAmmoSource(player, weapon) != null) return false;
        if (shooter.level().isClientSide) {
            return true;
        }
        boolean creative = shooter instanceof Player player && player.isCreative();
        boolean loaded = false;
        while (!getContents(weapon).isFull()) {
            ItemStack ammunition = shooter.getProjectile(weapon);
            if (ammunition.isEmpty() || !getAllSupportedProjectiles(weapon).test(ammunition)) {
                break;
            }
            int available = getContents(weapon).getMaxItemCapacity() - getContents(weapon).getItemsTotalCount();
            int inserted = insertIntoContents(weapon, ammunition, creative ? available : Math.min(available, ammunition.getCount()));
            if (inserted == 0) {
                break;
            }
            loaded = true;
            if (creative) {
                break;
            }
            ammunition.shrink(inserted);
        }
        return loaded;
    }

    private int insertIntoContents(ItemStack weapon, ItemStack ammunition, int requested) {
        if (requested <= 0 || ammunition.isEmpty() || !getAllSupportedProjectiles(weapon).test(ammunition)) {
            return 0;
        }
        RepeaterContents contents = getContents(weapon);
        int inserted = Math.min(requested, contents.getMaxItemCapacity() - contents.getItemsTotalCount());
        if (inserted <= 0) {
            return 0;
        }
        List<ItemStack> stored = copyContents(contents);
        for (int i = 0; i < stored.size(); i++) {
            ItemStack current = stored.get(i);
            if (ItemStack.isSameItemSameTags(current, ammunition)) {
                current.grow(inserted);
                setContents(weapon, RepeaterContents.fromItems(stored, contents.getMaxItemCapacity()));
                return inserted;
            }
        }
        stored.add(ammunition.copyWithCount(inserted));
        setContents(weapon, RepeaterContents.fromItems(stored, contents.getMaxItemCapacity()));
        return inserted;
    }

    private static List<ItemStack> extractFromContents(ItemStack weapon, int amount, boolean simulate) {
        RepeaterContents contents = getContents(weapon);
        if (amount <= 0 || contents.isEmpty()) {
            return List.of();
        }
        List<ItemStack> stored = copyContents(contents);
        List<ItemStack> extracted = new ArrayList<>();
        int remaining = amount;
        for (int i = 0; i < stored.size() && remaining > 0; i++) {
            ItemStack current = stored.get(i);
            int count = Math.min(remaining, current.getCount());
            extracted.add(current.copyWithCount(count));
            current.shrink(count);
            remaining -= count;
        }
        if (!simulate) {
            setContents(weapon, RepeaterContents.fromItems(stored, contents.getMaxItemCapacity()));
        }
        return extracted;
    }

    private static RepeaterContents getContents(ItemStack weapon) {
        return weapon.getOrDefault(ModDataComponentTypes.REPEATER_CONTENTS, RepeaterContents.EMPTY);
    }

    private static List<ItemStack> copyContents(RepeaterContents contents) {
        List<ItemStack> stored = new ArrayList<>(contents.getUsedSlotSize());
        for (ItemStack item : contents.nonEmptyItemsCopy()) stored.add(item);
        return stored;
    }

    private static void setContents(ItemStack weapon, RepeaterContents contents) {
        weapon.set(ModDataComponentTypes.REPEATER_CONTENTS, contents);
    }

    protected float getPowerForTime(int timeLeft, ItemStack stack, LivingEntity shooter) {
        float f = (float) timeLeft / (float) getReloadSpeed(shooter, stack);
        if (f > 1.0F) {
            f = 1.0F;
        }

        return f;
    }

    @Override
    public void onUseTick(Level level, LivingEntity livingEntity, ItemStack stack, int count) {
        if (level.isClientSide) {
            return;
        }
        float f = (float) (stack.getUseDuration(livingEntity) - count) / (float) getReloadSpeed(livingEntity, stack);
        if (f < 0.2F) {
            startSoundPlayed = false;
            midLoadSoundPlayed = false;
        }
        if (f >= 0.2F && !startSoundPlayed) {
            startSoundPlayed = true;
            level.playSound(null, livingEntity.getX(), livingEntity.getY(), livingEntity.getZ(), SoundEvents.CROSSBOW_LOADING_START, SoundSource.PLAYERS, 0.5F, 1.0F);
        }
        if (f >= 0.5F && !midLoadSoundPlayed) {
            midLoadSoundPlayed = true;
            level.playSound(null, livingEntity.getX(), livingEntity.getY(), livingEntity.getZ(), SoundEvents.CROSSBOW_LOADING_MIDDLE, SoundSource.PLAYERS, 0.5F, 1.0F);
        }
        if (f >= 1) {
            livingEntity.stopUsingItem();
        }
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return getReloadSpeed(entity, stack) + 3;
    }

    @Override
    public Predicate<ItemStack> getSupportedHeldProjectiles(ItemStack stack) {
        return ammo -> ammunitionRestrictions.test(ammo, stack);
    }

    @Override
    public Predicate<ItemStack> getAllSupportedProjectiles(ItemStack stack) {
        return ammo -> ammunitionRestrictions.test(ammo, stack);
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return true;
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return ModUtils.supportsEnchantment(stack, enchantment);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return false;
    }

    @Override
    public boolean shouldCauseBlockBreakReset(ItemStack oldStack, ItemStack newStack) {
        return ItemStack.isSameItem(oldStack, newStack);
    }

    public void modifyArrowEntity(BaseArrowEntity entity) {
        modifyArrowBuilder.applyModifiers(entity);
    }

    @Override
    public Projectile createProjectile(Level level, LivingEntity shooter, ItemStack weapon, ItemStack ammo, boolean isCrit) {
        if (ammo.is(Items.FIREWORK_ROCKET)) {
            return new FireworkRocketEntity(level, ammo, shooter, shooter.getX(), shooter.getEyeY() - 0.15F, shooter.getZ(), true);
        }
        ArrowItem arrowItem = ammo.getItem() instanceof ArrowItem item ? item : (ArrowItem) Items.ARROW;
        AbstractArrow arrow = arrowItem.createArrow(level, ammo, shooter, weapon);
        if (arrow instanceof BaseArrowEntity terraArrow) {
            terraArrow.fullPull = isCrit;
            modifyArrowEntity(terraArrow);
        }
        if (isCrit) {
            arrow.setCritArrow(true);
        }
        return arrow;
    }

    @Override
    public void appendHoverText(ItemStack weapon, @Nullable Level level, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(tooltip(ARROW_CAPACITY_TEXT).append(getTotalSize(weapon).getItemsTotalCount() + "/" + baseCapacity).withStyle(ChatFormatting.GRAY));
        tooltipComponents.add(tooltip(ATTACK_SPEED_TEXT).append(String.valueOf(baseArrowSpeed)).withStyle(ChatFormatting.GRAY));
        tooltipComponents.add(tooltip(KNOCKBACK_TEXT).append(String.valueOf(baseKnockback)).withStyle(ChatFormatting.GRAY));
        if (!IRandomCount.is(baseBurstCount, 1)) {
            tooltipComponents.add(tooltip(TORRENT_COUNT_TEXT).append(IRandomCount.getString(baseBurstCount)).withStyle(ChatFormatting.GRAY));
        }
        if (!IRandomCount.is(baseConcurrentCount, 1)) {
            tooltipComponents.add(tooltip(CONCURRENCY_COUNT_TEXT).append(IRandomCount.getString(baseConcurrentCount)).withStyle(ChatFormatting.GRAY));
        }
        tooltipComponents.add(tooltip(FIRING_INTERVAL_TEXT).append(String.valueOf(baseShootInterval / 20f)).withStyle(ChatFormatting.GRAY));
        tooltipComponents.add(tooltip(RELOAD_SPEED_TEXT).append(String.valueOf(baseReloadSpeed / 20f)).withStyle(ChatFormatting.GRAY));
        tooltipComponents.addAll(TOOLTIP);
    }

    private static RepeaterContents getTotalSize(ItemStack weapon) {
        return weapon.getComponents().getOrDefault(ModDataComponentTypes.REPEATER_CONTENTS.get(), RepeaterContents.EMPTY);
    }

    private static MutableComponent tooltip(String text) {
        return Component.translatable(text).append(": ");
    }

    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        return Optional.ofNullable(stack.get(ModDataComponentTypes.REPEATER_CONTENTS)).map(RepeaterComponent::new);
    }

    public float getBaseKnockback() {
        return baseKnockback;
    }

    public static class Builder {
        public static final AmmunitionRestrictions DEFAULT_AMMUNITION_RESTRICTIONS =
                (ammunitionStack, weaponStack) -> ammunitionStack.is(ItemTags.ARROWS) || ammunitionStack.is(Items.FIREWORK_ROCKET);
        public static final AmmunitionRestrictions DEFAULT_AMMUNITION_RESTRICTIONS_ARROWS =
                (ammunitionStack, weaponStack) -> ammunitionStack.is(ItemTags.ARROWS) || ammunitionStack.is(Items.FIREWORK_ROCKET);
        public static final AmmunitionRestrictions DEFAULT_AMMUNITION_RESTRICTIONS_FIREWORK_ROCKET =
                (ammunitionStack, weaponStack) -> ammunitionStack.is(Items.FIREWORK_ROCKET);

        /// 装弹速度
        private int reloadSpeed = Mth.floor(1.25F * 20);
        /// 射击间隔
        private int shootInterval = 5;
        /// 容量
        private int capacity = 5;
        /// 基础箭矢速度
        private float arrowSpeed = 3.15F;
        /// 击退
        private float knockback = 0;
        /// 连发个数（每次射击会射出多少支箭，每个间隔一帧）
        private IRandomCount burstCount = IRandomCount.DEFAULT;
        /// 并发个数（同时射出多少支箭，有一定的散射角度）
        private IRandomCount concurrentCount = IRandomCount.DEFAULT;
        /// 并发角度（并发个数时，每个箭的偏移角度）
        private IRandomCount concurrentAngle = IRandomCount.DEFAULT_EMPTY;
        /// 并发间隔（并发个数时，每个箭的间隔）
        private IRandomCount concurrentInterval = IRandomCount.DEFAULT_EMPTY;
        /// 弹药限制
        private AmmunitionRestrictions ammunitionRestrictions = DEFAULT_AMMUNITION_RESTRICTIONS;

        public Builder reloadTick(int reloadSpeed) {
            this.reloadSpeed = reloadSpeed;
            return this;
        }

        public Builder shootInterval(int shootInterval) {
            this.shootInterval = shootInterval;
            return this;
        }

        public Builder capacity(int capacity) {
            this.capacity = capacity;
            return this;
        }

        public Builder arrowSpeed(float arrowSpeed) {
            this.arrowSpeed = arrowSpeed;
            return this;
        }

        public Builder burstCount(IRandomCount burstCount) {
            this.burstCount = burstCount;
            return this;
        }

        public Builder burstCount(int burstCount) {
            this.burstCount = IRandomCount.create(burstCount);
            return this;
        }

        public Builder concurrentCount(IRandomCount concurrentCount) {
            this.concurrentCount = concurrentCount;
            return this;
        }

        public Builder concurrentCount(int concurrentCount) {
            this.concurrentCount = IRandomCount.create(concurrentCount);
            return this;
        }

        public Builder concurrentAngle(IRandomCount concurrentAngle) {
            this.concurrentAngle = concurrentAngle;
            return this;
        }

        public Builder concurrentAngle(float concurrentAngle) {
            this.concurrentAngle = IRandomCount.create(concurrentAngle);
            return this;
        }

        public Builder concurrentInterval(IRandomCount concurrentInterval) {
            this.concurrentInterval = concurrentInterval;
            return this;
        }

        public Builder concurrentInterval(float concurrentInterval) {
            this.concurrentInterval = IRandomCount.create(concurrentInterval);
            return this;
        }

        public Builder ammunitionRestrictions(AmmunitionRestrictions ammunitionRestrictions) {
            this.ammunitionRestrictions = ammunitionRestrictions;
            return this;
        }

        public Builder knockback(float knockback) {
            this.knockback = knockback;
            return this;
        }

    }

    @FunctionalInterface
    public interface AmmunitionRestrictions {
        boolean test(ItemStack ammunitionStack, ItemStack weaponStack);
    }

    public static class ModifyArrowBuilder {
        public List<UnaryOperator<Properties>> modifyProperties = new java.util.ArrayList<>();
        public List<Consumer<BaseArrowEntity>> modifyArrowBuilder = new java.util.ArrayList<>();
        public int multiShoot = 1;
        public java.util.function.Predicate<net.minecraft.world.item.ItemStack> canMultiShoot = ammo -> false;
        public float inaccuracy;

        public void applyModifiers(BaseArrowEntity modifyArrow) {
            modifyArrowBuilder.forEach(m -> m.accept(modifyArrow));
        }

        public ModifyArrowBuilder setUnBreakable() {
            this.modifyProperties.add(IPortItemPropertiesExtension::unbreakable);
            return this;
        }

        public ModifyArrowBuilder setRarity(ModRarity rarity) {
            this.modifyProperties.add(p -> p.component(ConfluenceMagicLib.MOD_RARITY, rarity));
            return this;
        }

        public ModifyArrowBuilder setInaccuracy(float inaccuracy) {
            this.inaccuracy = inaccuracy;
            return this;
        }

        public Properties buildProperties(Properties properties) {
            for (UnaryOperator<Properties> f : modifyProperties) {
                f.apply(properties);
            }
            return properties;
        }
    }

    @Override
    public Attribute getTooltipDamageAttribute() {
        return LibAttributes.getRangedDamage().value();
    }

    @Override
    public double getTooltipDamage(ItemStack stack, double attributeValue) {
        return baseDamage * attributeValue;
    }

    @Override
    public double getTooltipAttackSpeed(ItemStack stack, double attributeValue) {
        return 20.0 / Math.max(1, baseShootInterval);
    }
}
