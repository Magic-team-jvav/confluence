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
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class GlowstickItem extends ThrowableItem<GlowstickProjectile> implements GeoItem {
    public static final int RAINBOW_PERIOD = 120;

    public final Kind kind;
    /// 手持和投掷后的探矿半径，单位为格。零表示不探矿。
    public final int detectionRange;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public GlowstickItem(Kind kind) {
        this(kind, 0);
    }

    public GlowstickItem(Kind kind, int detectionRange) {
        super(new Properties().stacksTo(9999), kind.rarity, 1.125F, 0.0F, GlowstickProjectile::new);
        this.kind = kind;
        this.detectionRange = detectionRange;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        level.playSound(player, player.getX(), player.getY(), player.getZ(), ModSoundEvents.ITEM_SWING.get(), SoundSource.PLAYERS, 0.8F, 1.0F);
        player.getCooldowns().addCooldown(this, 5);
        return super.use(level, player, hand);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    public static int rainbowColor(float ticks) {
        return Mth.hsvToRgb(Mth.positiveModulo(ticks, RAINBOW_PERIOD) / RAINBOW_PERIOD, 0.86F, 1) & 0xFFFFFF;
    }

    /// 发光强度同时用于普通动态光和 OpalLight。彩虹色由客户端随时间计算。
    public enum Kind {
        NORMAL(ModRarity.WHITE, 12, 0xB3FFCC),
        STICKY(ModRarity.WHITE, 12, 0xB3CCFF),
        BOUNCY(ModRarity.WHITE, 12, 0xFF99D9),
        SPELUNKER(ModRarity.BLUE, 12, 0xFFE786),
        FAIRY(ModRarity.BLUE, 15, 0xE659FF),
        RAINBOW(ModRarity.BLUE, 12, 0xFFFFFF);

        public final int brightness;
        public final int color;
        private final ModRarity rarity;

        Kind(ModRarity rarity, int brightness, int color) {
            this.rarity = rarity;
            this.brightness = brightness;
            this.color = color;
        }
    }
}
