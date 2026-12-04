package org.confluence.mod.common.worldgen.feature;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import org.confluence.mod.api.SecretFlagMatcher;
import org.confluence.mod.common.init.ModFeatures;

public class SecretFlagPlacement extends PlacementFilter implements SecretFlagMatcher {
    public static final MapCodec<SecretFlagPlacement> CODEC = SecretFlagMatcher.createMapCodec(SecretFlagPlacement::new);

    private final long flag;
    private final boolean flip;

    public SecretFlagPlacement(long flag, boolean flip) {
        this.flag = flag;
        this.flip = flip;
    }

    /// @see org.confluence.mod.mixed.IWorldOptions
    public static SecretFlagPlacement of(long flag) {
        return new SecretFlagPlacement(flag, false);
    }

    /// @param flip 反向判断
    /// @see org.confluence.mod.mixed.IWorldOptions
    public static SecretFlagPlacement of(long flag, boolean flip) {
        return new SecretFlagPlacement(flag, flip);
    }

    @Override
    protected boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos pos) {
        return matchesSecretFlag();
    }

    @Override
    public PlacementModifierType<?> type() {
        return ModFeatures.SECRET_FLAG_PLACEMENT_MODIFIER.get();
    }

    @Override
    public long secretFlag() {
        return flag;
    }

    @Override
    public boolean flipMatch() {
        return flip;
    }
}
