package org.confluence.mod.common.entity.monster.slime;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.Tags;
import org.confluence.mod.common.init.ModEffects;
import org.confluence.mod.common.init.block.NatureBlocks;
import org.confluence.mod.common.init.item.ConsumableItems;
import org.confluence.mod.common.init.item.MaterialItems;
import org.jetbrains.annotations.NotNull;

/// 泰拉的变体史莱姆。
///
/// 变体不是独立物种，而是任意史莱姆获得特殊额外掉落后换上的外观与行为，因此本实体只保存
/// 两个同步字段：
/// - {@link #DATA_TINT}：渲染用的颜色，客户端直接用它给同一张灰度史莱姆纹理上色；
/// - {@link #DATA_ITEM}：它“装着”的物品/方块，决定名称、额外掉落和数值档位。
///
/// 两个字段都走原版 {@link SynchedEntityData}，服务端写入后客户端即可拿到，无需为每种变体
/// 注册独立实体或纹理；存档同样只保存颜色与物品，枚举顺序变化不会影响旧存档。
public class VariantSlime extends BaseSlime {
    private static final String ITEM_KEY = "CarriedItem";
    private static final String TINT_KEY = "Tint";
    private static final EntityDataAccessor<Integer> DATA_TINT =
            SynchedEntityData.defineId(VariantSlime.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<ItemStack> DATA_ITEM =
            SynchedEntityData.defineId(VariantSlime.class, EntityDataSerializers.ITEM_STACK);
    /// 以蓝史莱姆为基准；变体在此基础上乘算或加算。
    private static final float BASE_HEALTH = 13.0F;
    private static final float BASE_DAMAGE = 4.0F;
    private static final float BASE_ARMOR = 1.0F;
    private static final int BASE_SIZE = 2;
    private static final double BASE_GRAVITY = 0.08;
    /// 由 {@link #readAdditionalSaveData(CompoundTag)} 置位，避免读档时把已损失的生命回满。
    private boolean variantLoadedFromSave;

    public VariantSlime(EntityType<? extends BaseSlime> type, Level level) {
        super(type, level, true);
        applyProfile();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_TINT, 0xFFFFFF);
        builder.define(DATA_ITEM, new ItemStack(Items.DIRT));
    }

    /// 渲染颜色，始终带不透明 alpha。
    public int getTintColor() {
        return 0xFF000000 | entityData.get(DATA_TINT);
    }

    public ItemStack getCarriedStack() {
        return entityData.get(DATA_ITEM);
    }

    public Item carriedItem() {
        return getCarriedStack().getItem();
    }

    /// 服务端一次性写入颜色与“装着”的物品，并立即刷新数值。
    public void configure(ItemStack carried, int tint) {
        entityData.set(DATA_ITEM, carried.copy());
        entityData.set(DATA_TINT, tint & 0xFFFFFF);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_ITEM.equals(key)) applyProfile();
    }

    /// 根据“装着”的物品重算数值。生命上限、攻击、护甲和重力都以蓝史莱姆为基准，
    /// 与 wiki 的“在原史莱姆数值上乘算/加算”一致，但按模组数值尺度做了收缩。
    private void applyProfile() {
        if (level().isClientSide) {
            refreshDimensions();
            return;
        }
        boolean heart = isHeart();
        boolean ore = isOre();
        Block block = Block.byItem(carriedItem());
        float health = BASE_HEALTH;
        float damage = BASE_DAMAGE;
        float armor = BASE_ARMOR;
        double knockbackResistance = 0.0;
        double gravity = 1.0;
        if (heart) {
            health *= 2.0F;
            armor += 4.0F;
        } else if (ore) {
            health *= 3.0F;
            damage *= 2.0F;
            armor += 15.0F;
            knockbackResistance = 1.0;
        } else if (block == NatureBlocks.GRANITE.get() || block == NatureBlocks.MARBLE.get()) {
            armor += 8.0F;
            knockbackResistance = 1.0;
        } else if (block == Blocks.OAK_LOG) {
            armor += 8.0F;
        } else if (block == Blocks.STONE) {
            gravity = 3.0;
        } else if (isCloud()) {
            gravity = 0.4;
        }
        setAttribute(Attributes.MAX_HEALTH, health);
        setAttribute(Attributes.ATTACK_DAMAGE, damage);
        setAttribute(Attributes.ARMOR, armor);
        setAttribute(Attributes.KNOCKBACK_RESISTANCE, knockbackResistance);
        setAttribute(Attributes.GRAVITY, BASE_GRAVITY * gravity);
        setSlimeSize(BASE_SIZE);
        if (variantLoadedFromSave) {
            if (getHealth() > getMaxHealth()) setHealth(getMaxHealth());
        } else {
            setHealth(getMaxHealth());
        }
    }

    private void setAttribute(Holder<Attribute> attribute, double value) {
        AttributeInstance instance = getAttribute(attribute);
        if (instance != null) instance.setBaseValue(value);
    }

    /// 心之史莱姆装着生命水晶；矿石史莱姆装着粗矿。
    public boolean isHeart() {
        return carriedItem() == ConsumableItems.LIFE_CRYSTAL.get();
    }

    public boolean isOre() {
        return getCarriedStack().is(Tags.Items.RAW_MATERIALS);
    }

    /// 装着云块的云史莱姆。
    public boolean isCloud() {
        return Block.byItem(carriedItem()) == NatureBlocks.CLOUD_BLOCK.get();
    }

    /// 云史莱姆的滞空时间来自降低重力；原版 AI 的空中推进只有 0.02，
    /// 单靠低重力只会原地悬停，这里同步提高空中加速度，让它向前飘得更远。
    @Override
    protected float getFlyingSpeed() {
        return isCloud() ? 0.04F : super.getFlyingSpeed();
    }

    @Override
    public float getVisualScale() {
        return isOre() ? 1.2F : 1.0F;
    }

    @Override
    protected boolean isFireImmune() {
        return isOre();
    }

    /// 土块史莱姆的跳跃间隔明显更短。
    @Override
    protected int getJumpDelay() {
        return Block.byItem(carriedItem()) == Blocks.DIRT ? random.nextInt(10) + 5 : super.getJumpDelay();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (isHeart() || isOre()) {
            if (tickCount % 20 == 0) heal(isHeart() ? 8.0F : 12.0F);
        }
        // 蛛网史莱姆每 tick 1/120 的概率在自己碰撞箱内放置蛛网，这里按 5 tick 采样折算。
        if (Block.byItem(carriedItem()) == Blocks.COBWEB && tickCount % 5 == 0 && random.nextInt(24) == 0) {
            placeCobweb();
        }
    }

    private void placeCobweb() {
        AABB box = getBoundingBox();
        BlockPos pos = BlockPos.containing(
                box.minX + random.nextDouble() * box.getXsize(),
                box.minY + random.nextDouble() * box.getYsize(),
                box.minZ + random.nextDouble() * box.getZsize()
        );
        if (level().getBlockState(pos).isAir()) {
            level().setBlock(pos, Blocks.COBWEB.defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    /// 石块、蛛网与矿石变体在接触时附加对应减益；矿石变体随机附加一种。
    @Override
    protected void dealContactDamage(LivingEntity target) {
        super.dealContactDamage(target);
        if (level().isClientSide || !target.isAlive() || !isWithinMeleeAttackRange(target) || !hasLineOfSight(target)) {
            return;
        }
        Block block = Block.byItem(carriedItem());
        int duration = 10 + random.nextInt(10);
        if (block == Blocks.STONE) {
            target.addEffect(new MobEffectInstance(ModEffects.STONED, duration));
        } else if (block == Blocks.COBWEB) {
            target.addEffect(new MobEffectInstance(ModEffects.WEBBED, duration));
        } else if (isOre()) {
            target.addEffect(new MobEffectInstance(randomDebuff(), duration));
        }
    }

    private Holder<MobEffect> randomDebuff() {
        return switch (random.nextInt(7)) {
            case 0 -> MobEffects.CONFUSION;
            case 1 -> ModEffects.SILENCED;
            case 2 -> ModEffects.CURSED;
            case 3 -> MobEffects.MOVEMENT_SLOWDOWN;
            case 4 -> MobEffects.BLINDNESS;
            case 5 -> MobEffects.WEAKNESS;
            default -> ModEffects.BROKEN_ARMOR;
        };
    }

    /// 变体保留史莱姆的凝胶掉落，并额外掉落它装着的物品；数量按 wiki 的档位区分。
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, damageSource, recentlyHit);
        spawnAtLocation(new ItemStack(MaterialItems.GEL.get(), random.nextIntBetweenInclusive(1, 2)));
        Item item = carriedItem();
        if (item == Items.AIR) return;
        int count;
        if (isHeart()) {
            count = 1;
        } else if (isOre()) {
            count = random.nextIntBetweenInclusive(3, 13);
        } else {
            count = random.nextIntBetweenInclusive(10, 25);
        }
        spawnAtLocation(new ItemStack(item, count));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(TINT_KEY, entityData.get(DATA_TINT));
        if (!getCarriedStack().isEmpty()) {
            tag.put(ITEM_KEY, getCarriedStack().save(registryAccess()));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        variantLoadedFromSave = true;
        if (tag.contains(TINT_KEY)) {
            entityData.set(DATA_TINT, tag.getInt(TINT_KEY) & 0xFFFFFF);
        }
        if (tag.contains(ITEM_KEY)) {
            entityData.set(DATA_ITEM, ItemStack.parseOptional(registryAccess(), tag.getCompound(ITEM_KEY)));
        }
    }

    @Override
    protected @NotNull Component getTypeName() {
        ItemStack carried = getCarriedStack();
        if (carried.isEmpty()) return super.getTypeName();
        return Component.translatable("entity.confluence.variant_slime.named", carried.getHoverName());
    }
}
