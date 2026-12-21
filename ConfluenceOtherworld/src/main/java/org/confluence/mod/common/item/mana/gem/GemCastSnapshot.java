package org.confluence.mod.common.item.mana.gem;

import org.confluence.mod.common.entity.projectile.mana.BaseManaStaffProjectileEntity.Variant;
import org.jetbrains.annotations.Nullable;

/**
 * 单次宝石法杖施法的服务端锁定快照，隔离装备变更并统一组合结算规则。
 */
public record GemCastSnapshot(
        @Nullable GemType staffGem,
        @Nullable GemType robeGem,
        int flags,
        Variant visualVariant,
        double damageMultiplier,
        float boltDamage,
        float explosionDamage,
        float knockback,
        int armorPenetration,
        int pierceBudget,
        int lifetimeSubsteps,
        double initialSpeedPerSubstep,
        long castSeq,
        long castSeed
) {
    public static final int FLAG_MATCHING = 1 << 7;
    public static final int FLAG_BEJEWELED = 1 << 8;
    public static final int BEJEWELED_BASE_FLAGS = GemType.AMETHYST.bit
            | GemType.TOPAZ.bit
            | GemType.JADE.bit
            | GemType.DIAMOND.bit
            | GemType.AMBER.bit;

    public static boolean hasFlag(int flags, GemType gem) {
        return (flags & gem.bit) != 0;
    }

    public static boolean isMatching(int flags) {
        return (flags & FLAG_MATCHING) != 0;
    }

    public static boolean isBejeweled(int flags) {
        return (flags & FLAG_BEJEWELED) != 0;
    }

    public boolean hasFlag(GemType gem) {
        return hasFlag(flags, gem);
    }

    public boolean isBejeweled() {
        return isBejeweled(flags);
    }

    public boolean shouldScheduleDelayedRubyShot() {
        return !isBejeweled() && staffGem != null && hasFlag(GemType.RUBY);
    }

    public int computeRubyTotalFrames(int baseCooldown, int actualUseTicks) {
        int baseFrames = staffGem != null ? staffGem.useTimeFrames : 28;
        if (baseCooldown > 0 && actualUseTicks > 0) {
            return Math.max(2, Math.round(baseFrames * (float) actualUseTicks / baseCooldown));
        }
        return baseFrames;
    }

    public static GemCastSnapshot resolve(
            @Nullable GemType staffGem,
            @Nullable GemType robeGem,
            boolean bejeweled,
            float projectBaseDamage,
            float modifiedWeaponDamage,
            float rawVelocity,
            float baseKnockback,
            long castSeq,
            long castSeed
    ) {
        int flags;
        Variant visualVariant;
        double damageMultiplier;
        boolean matching;
        int armorPenetration;
        int pierceBudget;
        int lifetimeSubsteps;
        int sourceBaseDamage;
        float resolvedBaseKnockback;
        if (bejeweled) {
            flags = BEJEWELED_BASE_FLAGS | (robeGem != null ? robeGem.bit : 0) | FLAG_BEJEWELED;
            visualVariant = GemType.byIndex((int) (castSeed ^ (castSeed >>> 32))).variant;
            damageMultiplier = 1.0D;
            matching = false;
            armorPenetration = 4;
            pierceBudget = 3;
            lifetimeSubsteps = 90;
            sourceBaseDamage = 27;
            // Bejeweled projectile starts from Variant.DIAMOND (source kb 5.5); scale to source kb 6.0 while preserving modifiers.
            resolvedBaseKnockback = baseKnockback > 0.0F
                    ? baseKnockback * (6.0F / GemType.DIAMOND.rawKnockback)
                    : 6.0F / 8.0F;
        } else {
            matching = robeGem != null && robeGem == staffGem;
            flags = staffGem.bit | (robeGem != null ? robeGem.bit : 0) | (matching ? FLAG_MATCHING : 0);
            visualVariant = staffGem.variant;
            double mult = 1.0D;
            if (hasFlag(flags, GemType.SAPPHIRE)) {
                mult = Math.min(mult, 0.60D);
            }
            if (hasFlag(flags, GemType.AMBER)) {
                mult = Math.min(mult, 0.80D);
            }
            if (hasFlag(flags, GemType.RUBY)) {
                mult = Math.min(mult, 0.50D);
            }
            damageMultiplier = mult;
            armorPenetration = hasFlag(flags, GemType.RUBY) ? 4 : 0;
            int extraPierce = 0;
            if (hasFlag(flags, GemType.JADE)) {
                extraPierce = Math.max(extraPierce, 1);
            }
            if (hasFlag(flags, GemType.DIAMOND)) {
                extraPierce = Math.max(extraPierce, 1);
            }
            if (hasFlag(flags, GemType.AMBER)) {
                extraPierce = Math.max(extraPierce, 2);
            }
            pierceBudget = 1 + extraPierce;
            lifetimeSubsteps = hasFlag(flags, GemType.JADE) ? 600 : 300;
            sourceBaseDamage = staffGem.sourceBaseDamage;
            resolvedBaseKnockback = baseKnockback > 0.0F ? baseKnockback : staffGem.rawKnockback / 8.0F;
        }

        // Unit mapping: project baseline damage uses (7 + 0.4 * sourceBase), while multiplier flooring
        // and same-color +4 are defined in source damage units. Convert modified weapon damage to source units
        // via (modified / projectBase) to preserve prefix/attribute buffs, resolve shot & explosion in source
        // domain, then map back into Minecraft damage ONCE via (projectBase / sourceBase).
        double mcPerSource = projectBaseDamage > 0.0F ? (double) projectBaseDamage / sourceBaseDamage : 1.0D;
        double buffFactor = projectBaseDamage > 0.0F
                ? Math.max(0.0D, (double) modifiedWeaponDamage / (double) projectBaseDamage)
                : Math.max(0.0D, (double) modifiedWeaponDamage / sourceBaseDamage);
        double sourceWeaponDamage = sourceBaseDamage * buffFactor;
        double sourceBoltDamage = Math.floor(sourceWeaponDamage * damageMultiplier + 1.0E-7D) + (matching ? 4.0D : 0.0D);
        double sourceExplosionDamage = Math.floor(sourceBoltDamage * 0.35D / damageMultiplier + 1.0E-7D);
        float boltDamage = (float) (sourceBoltDamage * mcPerSource);
        float explosionDamage = (float) (sourceExplosionDamage * mcPerSource);
        float knockback = resolvedBaseKnockback + (matching ? 1.0F / 8.0F : 0.0F);
        double pxPerFrame = rawVelocity;
        if (hasFlag(flags, GemType.AMBER)) {
            pxPerFrame *= 1.25D;
        }
        if (hasFlag(flags, GemType.JADE)) {
            pxPerFrame *= 5.0D;
        }
        double initialSpeedPerSubstep = pxPerFrame / 32.0D;

        return new GemCastSnapshot(
                staffGem,
                robeGem,
                flags,
                visualVariant,
                damageMultiplier,
                boltDamage,
                explosionDamage,
                knockback,
                armorPenetration,
                pierceBudget,
                lifetimeSubsteps,
                initialSpeedPerSubstep,
                castSeq,
                castSeed
        );
    }

    public static long mixSeed(long seed, long a, long b) {
        long z = seed ^ (a * 0x9E3779B97F4A7C15L) ^ (b * 0xBF58476D1CE4E5B9L);
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
