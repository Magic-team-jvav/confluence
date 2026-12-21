package org.confluence.mod.common.item.mana.gem;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.entity.projectile.mana.BaseManaStaffProjectileEntity.Variant;
import org.jetbrains.annotations.Nullable;

/// 七种宝石法杖与对应功能长袍的基础数据表。
public enum GemType {
    AMETHYST(1, Variant.AMETHYST, 15, 37, 6.0F, 3.25F, "amethyst_robe", null),
    TOPAZ(1 << 1, Variant.TOPAZ, 16, 36, 6.5F, 3.5F, "topaz_robe", null),
    SAPPHIRE(1 << 2, Variant.SAPPHIRE, 18, 34, 7.5F, 4.0F, "sapphire_robe", null),
    JADE(1 << 3, Variant.JADE, 19, 32, 8.0F, 4.25F, "jade_robe", "emerald_robe"),
    RUBY(1 << 4, Variant.RUBY, 18, 28, 9.0F, 4.75F, "ruby_robe", null),
    DIAMOND(1 << 5, Variant.DIAMOND, 23, 26, 9.5F, 5.5F, "diamond_robe", null),
    AMBER(1 << 6, Variant.AMBER, 21, 28, 9.0F, 4.75F, "amber_robe", null);

    public final int bit;
    public final Variant variant;
    public final int sourceBaseDamage;
    public final int useTimeFrames;
    public final float rawVelocity;
    public final float rawKnockback;
    private final String robePath;
    private final @Nullable String altRobePath;

    GemType(int bit, Variant variant, int sourceBaseDamage, int useTimeFrames, float rawVelocity, float rawKnockback, String robePath, @Nullable String altRobePath) {
        this.bit = bit;
        this.variant = variant;
        this.sourceBaseDamage = sourceBaseDamage;
        this.useTimeFrames = useTimeFrames;
        this.rawVelocity = rawVelocity;
        this.rawKnockback = rawKnockback;
        this.robePath = robePath;
        this.altRobePath = altRobePath;
    }

    public static @Nullable GemType fromVariant(Variant variant) {
        for (GemType gem : values()) {
            if (gem.variant == variant) {
                return gem;
            }
        }
        return null;
    }

    public static @Nullable GemType fromRobeItem(ItemStack chestStack) {
        if (!chestStack.isEmpty()) {
            ResourceLocation key = ForgeRegistries.ITEMS.getKey(chestStack.getItem());
            if (key != null && Confluence.MODID.equals(key.getNamespace())) {
                String path = key.getPath();
                for (GemType gem : values()) {
                    if (path.equals(gem.robePath) || path.equals(gem.altRobePath)) {
                        return gem;
                    }
                }
            }
        }
        return null;
    }

    public static @Nullable GemType fromOrdinal(int ordinal) {
        GemType[] values = values();
        if (ordinal >= 0 && ordinal < values.length) {
            return values[ordinal];
        }
        return null;
    }

    public static GemType byIndex(int index) {
        GemType[] values = values();
        return values[Math.floorMod(index, values.length)];
    }
}
