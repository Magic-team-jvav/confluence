package org.confluence.mod.common.entity.projectile.mana;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.entity.projectile.mana.BaseManaStaffProjectileEntity.Variant;
import org.jetbrains.annotations.Nullable;

/// 宝石法杖与功能长袍配对规则及 6171 例外计算
public final class GemStaffRules {
    public static final int FLAG_SAME_COLOR = 1 << 7;
    public static final int FLAG_ALL_GEMS = 1 << 8;
    public static final int ANY_GEM_MASK = 0x7F;
    public static final int ALL_GEMS_BASE_FLAGS = FLAG_ALL_GEMS
            | GemAbility.DIAMOND.bit
            | GemAbility.AMETHYST.bit
            | GemAbility.AMBER.bit
            | GemAbility.TOPAZ.bit
            | GemAbility.JADE.bit;

    private static final String MOD_NAMESPACE = Confluence.asResource("a").getNamespace();
    private static final SourceStaffStats BEJEWELED_STATS = new SourceStaffStats(27, 22, 6.0F);
    private static final Variant[] GEM_VARIANTS = {
            Variant.AMETHYST,
            Variant.TOPAZ,
            Variant.SAPPHIRE,
            Variant.JADE,
            Variant.RUBY,
            Variant.DIAMOND,
            Variant.AMBER
    };

    private GemStaffRules() {}

    public record SourceStaffStats(int baseDamage, int useFrames, float knockback) {}

    public enum GemAbility {
        AMETHYST(1 << 0, Variant.AMETHYST, "amethyst_robe", null, new SourceStaffStats(15, 37, 3.25F)),
        TOPAZ(1 << 1, Variant.TOPAZ, "topaz_robe", null, new SourceStaffStats(16, 36, 3.5F)),
        SAPPHIRE(1 << 2, Variant.SAPPHIRE, "sapphire_robe", null, new SourceStaffStats(18, 34, 4.0F)),
        JADE(1 << 3, Variant.JADE, "jade_robe", "emerald_robe", new SourceStaffStats(19, 32, 4.25F)),
        RUBY(1 << 4, Variant.RUBY, "ruby_robe", null, new SourceStaffStats(18, 28, 4.75F)),
        DIAMOND(1 << 5, Variant.DIAMOND, "diamond_robe", null, new SourceStaffStats(23, 26, 5.5F)),
        AMBER(1 << 6, Variant.AMBER, "amber_robe", null, new SourceStaffStats(21, 28, 4.75F));

        public final int bit;
        public final Variant variant;
        private final String robePath;
        private final @Nullable String altRobePath;
        public final SourceStaffStats sourceStats;

        GemAbility(int bit, Variant variant, String robePath, @Nullable String altRobePath, SourceStaffStats sourceStats) {
            this.bit = bit;
            this.variant = variant;
            this.robePath = robePath;
            this.altRobePath = altRobePath;
            this.sourceStats = sourceStats;
        }

        public static @Nullable GemAbility fromVariant(Variant variant) {
            for (GemAbility ability : values()) {
                if (ability.variant == variant) {
                    return ability;
                }
            }
            return null;
        }

        public static @Nullable GemAbility fromRobePath(String path) {
            for (GemAbility ability : values()) {
                if (ability.robePath.equals(path) || (ability.altRobePath != null && ability.altRobePath.equals(path))) {
                    return ability;
                }
            }
            return null;
        }
    }

    public record AimBasis(Vec3 forward, Vec3 right, Vec3 up) {
        public static AimBasis fromLook(Vec3 lookVector, float yawDeg) {
            Vec3 forward = lookVector.lengthSqr() > 1.0E-8 ? lookVector.normalize() : new Vec3(0.0, 0.0, 1.0);
            float yawRad = yawDeg * Mth.DEG_TO_RAD;
            Vec3 right = new Vec3(-Mth.cos(yawRad), 0.0, -Mth.sin(yawRad));
            Vec3 projected = right.subtract(forward.scale(right.dot(forward)));
            if (projected.lengthSqr() > 1.0E-8) {
                right = projected.normalize();
            } else {
                Vec3 fallback = Math.abs(forward.y) < 0.9 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0);
                right = forward.cross(fallback).normalize();
            }
            Vec3 up = right.cross(forward).normalize();
            return new AimBasis(forward, right, up);
        }
    }

    public record GemCastSnapshot(
            int flags,
            double damageMultiplier,
            float shotDamage,
            float explosionDamage,
            float shotKnockback,
            double initialSpeedBlocksPerStep,
            int pierceBudget,
            int maxLifetimeSteps,
            int armorPenetration,
            int castSequence,
            long seed
    ) {
        public boolean isAllGems() {
            return GemStaffRules.isAllGems(flags);
        }

        public boolean isSameColor() {
            return GemStaffRules.isSameColor(flags);
        }

        public boolean has(GemAbility ability) {
            return GemStaffRules.hasFlag(flags, ability);
        }

        public boolean hasDelayedRubyShot() {
            return !isAllGems() && has(GemAbility.RUBY);
        }

        public int volleySize() {
            if (isAllGems()) {
                return 3;
            }
            return has(GemAbility.SAPPHIRE) ? 2 : 1;
        }
    }

    public static @Nullable SourceStaffStats resolveSourceStats(@Nullable GemAbility staffGem, boolean allGems) {
        if (allGems) {
            return BEJEWELED_STATS;
        }
        return staffGem != null ? staffGem.sourceStats : null;
    }

    /// 仅检测功能胸甲槽中的宝石长袍，不参与外观槽或头盔槽
    public static @Nullable GemAbility detectFunctionalChestRobe(LivingEntity entity) {
        ItemStack chestStack = entity.getItemBySlot(EquipmentSlot.CHEST);
        if (!chestStack.isEmpty()) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(chestStack.getItem());
            if (MOD_NAMESPACE.equals(id.getNamespace())) {
                return GemAbility.fromRobePath(id.getPath());
            }
        }
        return null;
    }

    public static int resolveFlags(@Nullable GemAbility staffGem, @Nullable GemAbility robeGem, boolean allGems) {
        if (allGems) {
            int flags = ALL_GEMS_BASE_FLAGS;
            if (robeGem != null) {
                flags |= robeGem.bit;
            }
            return flags;
        }
        int flags = staffGem != null ? staffGem.bit : 0;
        if (robeGem != null) {
            flags |= robeGem.bit;
            if (robeGem == staffGem) {
                flags |= FLAG_SAME_COLOR;
            }
        }
        return flags;
    }

    public static boolean hasFlag(int flags, GemAbility ability) {
        return (flags & ability.bit) != 0;
    }

    public static boolean isAllGems(int flags) {
        return (flags & FLAG_ALL_GEMS) != 0;
    }

    public static boolean isSameColor(int flags) {
        return (flags & FLAG_SAME_COLOR) != 0;
    }

    public static boolean isGemFlags(int flags) {
        return (flags & (ANY_GEM_MASK | FLAG_ALL_GEMS)) != 0;
    }

    public static double computeDamageMultiplier(int flags) {
        if (isAllGems(flags)) {
            return 1.0;
        }
        double multiplier = 1.0;
        if (hasFlag(flags, GemAbility.SAPPHIRE)) {
            multiplier = Math.min(multiplier, 0.60);
        }
        if (hasFlag(flags, GemAbility.AMBER)) {
            multiplier = Math.min(multiplier, 0.80);
        }
        if (hasFlag(flags, GemAbility.RUBY)) {
            multiplier = Math.min(multiplier, 0.50);
        }
        return multiplier;
    }

    /// 伤害单位换算：项目基准伤害沿用 7 + 0.4 * 源基础伤害；
    /// 先按 modifiedWeaponDamage / baselineWeaponDamage 保留前缀与属性倍率，
    /// 在源伤害域内完成倍率取整、同色 +4 与爆炸 0.35 / multiplier 取整，
    /// 最后按单杖固定比例 baselineWeaponDamage / sourceBaseDamage 仅一次性映射为 MC 伤害。
    public static float computeShotDamage(double sourceModifiedDamage, double multiplier, boolean sameColor) {
        return (float) Math.floor(Math.max(0.0, sourceModifiedDamage) * multiplier + 1.0E-6) + (sameColor ? 4.0F : 0.0F);
    }

    public static float computeExplosionDamage(double sourceShotDamage, double multiplier) {
        if (multiplier <= 0.0) {
            return 0.0F;
        }
        return (float) Math.floor(Math.max(0.0, sourceShotDamage) * 0.35 / multiplier + 1.0E-6);
    }

    public static float computeRawKnockback(float baseRawKnockback, boolean sameColor) {
        return baseRawKnockback + (sameColor ? 1.0F : 0.0F);
    }

    public static int computePierceBudget(int flags) {
        if (isAllGems(flags)) {
            return 3;
        }
        int extra = 0;
        if (hasFlag(flags, GemAbility.JADE)) {
            extra = Math.max(extra, 1);
        }
        if (hasFlag(flags, GemAbility.DIAMOND)) {
            extra = Math.max(extra, 1);
        }
        if (hasFlag(flags, GemAbility.AMBER)) {
            extra = Math.max(extra, 2);
        }
        return 1 + extra;
    }

    public static int computeMaxLifetimeSteps(int flags) {
        if (isAllGems(flags)) {
            return 90;
        }
        return hasFlag(flags, GemAbility.JADE) ? 600 : 300;
    }

    public static int computeArmorPenetration(int flags) {
        return (isAllGems(flags) || hasFlag(flags, GemAbility.RUBY)) ? 4 : 0;
    }

    public static double computeInitialSpeedPxPerStep(double baseSpeedPx, int flags) {
        double speed = baseSpeedPx;
        if (hasFlag(flags, GemAbility.AMBER)) {
            speed *= 1.25;
        }
        if (hasFlag(flags, GemAbility.JADE)) {
            speed *= 5.0;
        }
        return speed;
    }

    public static double computeHomingSearchRadiusBlocks(int flags) {
        boolean extended = hasFlag(flags, GemAbility.JADE) || hasFlag(flags, GemAbility.AMBER);
        return (extended ? 1000.0 : 500.0) / 32.0;
    }

    public static double computeHitboxHalfExtentBlocks(int flags) {
        return (hasFlag(flags, GemAbility.DIAMOND) ? 35.0 : 5.0) / 32.0;
    }

    public static int computeDelayedShotDelayTicks(int totalCooldownTicks) {
        return Math.max(1, totalCooldownTicks - (totalCooldownTicks / 2));
    }

    /// 红玉延迟补射取源用法周期的一半（60Hz -> 20Hz 即 / 6），若受前缀/攻速影响则按有效冷却同比例折算
    public static int computeDelayedShotDelayTicks(int sourceUseFrames, int baseCooldownTicks, int effectiveCooldownTicks) {
        if (sourceUseFrames <= 0) {
            return computeDelayedShotDelayTicks(effectiveCooldownTicks);
        }
        double effectiveSourceFrames = (baseCooldownTicks > 0 && effectiveCooldownTicks > 0 && effectiveCooldownTicks != baseCooldownTicks)
                ? (double) sourceUseFrames * ((double) effectiveCooldownTicks / (double) baseCooldownTicks)
                : (double) sourceUseFrames;
        return Math.max(1, (int) Math.round(effectiveSourceFrames / 6.0));
    }

    public static GemCastSnapshot createSnapshot(
            @Nullable GemAbility staffGem,
            @Nullable GemAbility robeGem,
            boolean allGems,
            @Nullable SourceStaffStats sourceStats,
            float baselineWeaponDamage,
            float modifiedWeaponDamage,
            float baseSpeedPx,
            int castSequence,
            long seed
    ) {
        int flags = resolveFlags(staffGem, robeGem, allGems);
        boolean sameColor = isSameColor(flags);
        double multiplier = computeDamageMultiplier(flags);
        double mcPerSourceUnit;
        double sourceModifiedDamage;
        float baseRawKnockback;
        if (sourceStats != null && sourceStats.baseDamage() > 0 && baselineWeaponDamage > 0.0F) {
            double buffScale = (double) modifiedWeaponDamage / (double) baselineWeaponDamage;
            mcPerSourceUnit = (double) baselineWeaponDamage / (double) sourceStats.baseDamage();
            sourceModifiedDamage = (double) sourceStats.baseDamage() * buffScale;
            baseRawKnockback = sourceStats.knockback();
        } else {
            mcPerSourceUnit = 1.0;
            sourceModifiedDamage = modifiedWeaponDamage;
            baseRawKnockback = sourceStats != null ? sourceStats.knockback() : 0.0F;
        }
        float sourceShotDamage = computeShotDamage(sourceModifiedDamage, multiplier, sameColor);
        float sourceExplosionDamage = computeExplosionDamage(sourceShotDamage, multiplier);
        float shotDamage = (float) (sourceShotDamage * mcPerSourceUnit);
        float explosionDamage = (float) (sourceExplosionDamage * mcPerSourceUnit);
        float shotKnockback = computeRawKnockback(baseRawKnockback, sameColor) / 8.0F;
        double speedBlocksPerStep = computeInitialSpeedPxPerStep(baseSpeedPx, flags) / 32.0;
        int pierceBudget = computePierceBudget(flags);
        int maxLifetimeSteps = computeMaxLifetimeSteps(flags);
        int armorPen = computeArmorPenetration(flags);
        return new GemCastSnapshot(
                flags,
                multiplier,
                shotDamage,
                explosionDamage,
                shotKnockback,
                speedBlocksPerStep,
                pierceBudget,
                maxLifetimeSteps,
                armorPen,
                castSequence,
                seed
        );
    }

    public static Variant pickBejeweledVisualVariant(long seed) {
        int index = Math.floorMod(mixSeed(seed), GEM_VARIANTS.length);
        return GEM_VARIANTS[index];
    }

    public static long mixSeed(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    public static double deterministicUnitDouble(long seed) {
        return (mixSeed(seed) >>> 11) * 0x1.0p-53;
    }
}
