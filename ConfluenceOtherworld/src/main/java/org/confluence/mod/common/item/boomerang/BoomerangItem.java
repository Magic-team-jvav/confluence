package org.confluence.mod.common.item.boomerang;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.common.LibAttributes;
import org.confluence.lib.util.LibEnchantmentUtils;
import org.confluence.mod.api.item.IWeaponTooltip;
import org.confluence.mod.common.entity.projectile.BoomerangProjectile;
import org.confluence.mod.common.init.ModAttachmentTypes;
import org.confluence.mod.common.init.ModEnchantments;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.init.item.ModItems;
import org.jetbrains.annotations.Nullable;
import org.mesdag.particlestorm.particle.ParticleEmitter;

import java.util.List;


public class BoomerangItem extends Item implements IWeaponTooltip {
    private final Settings settings;

    public BoomerangItem(Settings settings) {
        super(settings.properties().stacksTo(1).component(DataComponents.UNBREAKABLE, ModItems.UNBREAKABLE));
        this.settings = settings;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || player.isSpectator()) {
            return InteractionResultHolder.fail(stack);
        }
        if (player instanceof ServerPlayer server && !throwBoomerang(server, stack)) {
            return InteractionResultHolder.fail(stack);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public double previewDamage(ItemStack stack, @Nullable Player player, boolean baseStats, AttributePreview attributes) {
        double damage = attributes.value(getTooltipDamageAttribute(), baseDamage() - 1.0);
        return damage * attributes.value(LibAttributes.getRangedDamage(), 0);
    }

    public float baseDamage() {
        return settings.damage();
    }

    private boolean throwBoomerang(ServerPlayer player, ItemStack stack) {
        int extra = LibEnchantmentUtils.getEnchantmentLevel(ModEnchantments.MULTI_BOOMERANG, stack);
        int limit = capActiveProjectiles(settings.maxCount() + extra);
        if (player.getData(ModAttachmentTypes.ACTIVE_BOOMERANGS).getInt(this) >= limit)
            return false;
        BoomerangProjectile projectile = new BoomerangProjectile(ModEntities.BOOMERANG_PROJECTILE.get(), player.level());
        projectile.configure(player, stack, settings);
        onThrown(projectile, player, stack);
        projectile.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, settings.flySpeed(), 0.0F);
        if (!player.level().addFreshEntity(projectile)) return false;
        player.playSound(SoundEvents.TRIDENT_THROW.value(), 0.6F, 1.35F);
        player.swing(InteractionHand.MAIN_HAND, true);
        player.awardStat(Stats.ITEM_USED.get(this));
        if (!player.getAbilities().instabuild) {
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(InteractionHand.MAIN_HAND));
        }
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {

        tooltip.add(Component.translatable("tooltip.confluence.boomerang.fly_speed")
                .append(": ")
                .append(String.format("%.2f", settings.flySpeed()))
                .withStyle(ChatFormatting.GRAY));
        if (settings.maxCount() > 1) {
            tooltip.add(Component.translatable("tooltip.confluence.boomerang.max_count")
                    .append(": ")
                    .append(Integer.toString(settings.maxCount()))
                    .withStyle(ChatFormatting.GRAY));
        }
        if (settings.penetration() > 1) {
            tooltip.add(Component.translatable("tooltip.confluence.boomerang.penetration")
                    .append(": ")
                    .append(Integer.toString(settings.penetration()))
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    /// 投掷物刚生成、还没加入世界时调用一次，用来定下这一发的一次性数据（例如携带的符文）。
    public void onThrown(BoomerangProjectile projectile, ServerPlayer player, ItemStack stack) {}

    /// 射弹成功命中后在服务端结算武器专属效果。
    public void onProjectileHit(BoomerangProjectile projectile, LivingEntity owner, LivingEntity target) {}

    /// 是否在出手后寻找可见敌人。引导只改变期望速度，不改变碰撞判定。
    public boolean seeksEnemies() {
        return false;
    }

    /// 为真时，去程和返程共用命中次数与已命中目标。
    public boolean sharesHitLimit() {
        return false;
    }

    /// 成功造成伤害后执行，即使本次攻击击杀了目标。remainingHits 为本次扣减后的剩余次数。
    public void afterHit(BoomerangProjectile projectile, int remainingHits) {
        if (remainingHits <= 0) projectile.rebound();
    }

    public boolean bouncesOffBlocks() {
        return false;
    }

    protected int capActiveProjectiles(int maximumActive) {
        return maximumActive;
    }

    /// 由客户端实体 tick 生成拖尾，不依赖渲染帧率。
    public void emitFlightParticles(BoomerangProjectile projectile, Vec3 movement) {}

    /// 由客户端实体按需创建一枚跟随投掷物的粒子风暴发射器，返回 null 表示该武器不需要。
    /// 挂载与注册由 {@link BoomerangProjectile} 统一完成，这里只负责按符文挑贴图与颜色。
    public @Nullable ParticleEmitter createRuneEmitter(BoomerangProjectile projectile, int rune) {
        return null;
    }

    public @Nullable EntityDimensions projectileDimensions() {
        return settings.projectileDimensions();
    }

    public record Settings(float damage, float flySpeed, float backSpeed, int forwardTicks,
                           int maxCount, int penetration, boolean fire,
                           @Nullable EntityDimensions projectileDimensions,
                           Item.Properties properties) {
        public Settings(float damage, float flySpeed, float backSpeed, int forwardTicks,
                        int maxCount, int penetration, boolean fire, Item.Properties properties) {
            this(damage, flySpeed, backSpeed, forwardTicks, maxCount, penetration, fire, null, properties);
        }

        public Settings {
            if (damage < 0.0F || flySpeed <= 0.0F || backSpeed <= 0.0F) {
                throw new IllegalArgumentException("Boomerang speed and damage settings must be positive");
            }
            if (forwardTicks <= 0 || maxCount <= 0 || penetration <= 0) {
                throw new IllegalArgumentException("Boomerang tick and count settings must be positive");
            }
        }
    }
}
