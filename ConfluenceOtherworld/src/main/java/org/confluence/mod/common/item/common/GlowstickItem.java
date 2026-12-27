package org.confluence.mod.common.item.common;

import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.mod.common.entity.projectile.GlowstickProjectile;
import org.confluence.mod.common.init.ModSoundEvents;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class GlowstickItem extends ThrowableItem<GlowstickProjectile> implements GeoItem {
    public final Flight flight;
    /// 从投出开始计时，落地、粘附和悬停期间继续消耗，单位为游戏刻。
    public final int lifetime;
    public final int brightness;
    public final int color;
    /// 碰撞后保留的法向速度比例。未超过最小入射速度（格/刻）时不反弹。
    public final double bounce;
    public final double minBounceSpeed;
    public final boolean sticky;
    /// 手持和投掷后的探矿半径，单位为格。零表示不探矿。
    public final int detectionRange;
    public final @Nullable Hover hover;
    public final @Nullable Rainbow rainbow;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private GlowstickItem(Builder builder) {
        super(new Properties().stacksTo(9999), builder.rarity, builder.flight.speed(), builder.flight.inaccuracy(), GlowstickProjectile::new);
        this.flight = builder.flight;
        this.lifetime = builder.lifetime;
        this.brightness = builder.brightness;
        this.color = builder.color;
        this.bounce = builder.bounce;
        this.minBounceSpeed = builder.minBounceSpeed;
        this.sticky = builder.sticky;
        this.detectionRange = builder.detectionRange;
        this.hover = builder.hover;
        this.rainbow = builder.rainbow;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        level.playSound(player, player.getX(), player.getY(), player.getZ(), ModSoundEvents.ITEM_SWING.get(), SoundSource.PLAYERS, 0.8F, 1.0F);
        player.getCooldowns().addCooldown(this, flight.cooldown());
        return super.use(level, player, hand);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    /// @param speed      投掷初速，单位为格/刻。
    /// @param inaccuracy 原版投掷散布。
    /// @param gravity    每刻增加的下落速度，单位为格/刻²。
    /// @param cooldown   连续投掷间隔，单位为游戏刻。
    public record Flight(float speed, float inaccuracy, float gravity, int cooldown) {}

    /// @param height    相对首次命中点的最大上升高度，单位为格。
    /// @param clearance 棒心到碰撞面的预留距离，单位为格。
    /// @param drag      每刻保留的速度比例，取值在 0 和 1 之间。
    /// @param drift     撞到侧墙后沿法线漂离的距离，单位为格。
    /// @param spin      悬停时绕竖轴旋转的角度，单位为度/刻。
    public record Hover(double height, double clearance, double drag, double drift, float spin) {}

    /// 棒身、拖尾和环境光共用变色周期。周期和相邻拖尾点的延迟以游戏刻计。
    public record Rainbow(int period, float saturation, int trailLength, int trailDelay) {
        public int color(float ticks) {
            return Mth.hsvToRgb(Mth.positiveModulo(ticks, period) / period, saturation, 1) & 0xFFFFFF;
        }
    }

    public static final class Builder {
        private final ModRarity rarity;
        private final Flight flight;
        private final int lifetime;
        private final int brightness;
        private final int color;

        private double bounce;
        private double minBounceSpeed;
        private boolean sticky;
        private int detectionRange;
        private @Nullable Hover hover;
        private @Nullable Rainbow rainbow;

        /// 光照等级和 RGB 光色同时供普通动态光与彩光数据生成使用。
        public Builder(ModRarity rarity, Flight flight, int lifetime, int brightness, int color) {
            this.rarity = rarity;
            this.flight = flight;
            this.lifetime = lifetime;
            this.brightness = brightness;
            this.color = color;
        }

        public Builder bounce(double coefficient) {
            return bounce(coefficient, 0);
        }

        /// 最小入射速度以格/刻计，仅比较垂直于碰撞面的分量。
        public Builder bounce(double coefficient, double minSpeed) {
            this.bounce = coefficient;
            this.minBounceSpeed = minSpeed;
            return this;
        }

        public Builder sticky() {
            this.sticky = true;
            return this;
        }

        public Builder detectionRange(int range) {
            this.detectionRange = range;
            return this;
        }

        public Builder hover(Hover hover) {
            this.hover = hover;
            return this;
        }

        public Builder rainbow(Rainbow rainbow) {
            this.rainbow = rainbow;
            return this;
        }

        public GlowstickItem build() {
            return new GlowstickItem(this);
        }
    }
}
