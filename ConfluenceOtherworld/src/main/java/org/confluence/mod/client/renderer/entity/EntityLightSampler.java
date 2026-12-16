package org.confluence.mod.client.renderer.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.function.ToIntFunction;

/// 在相邻光照格点之间插值，保留光照贴图坐标的小数级精度，避免跨格时整块跳亮。
public final class EntityLightSampler {
    private EntityLightSampler() {}

    /// 按各方块与模型的重叠体积插值。穿地时只有未被实心方块遮住的区域参与采光。
    public static int sample(Level level, AABB bounds, ToIntFunction<BlockPos> blockLight, ToIntFunction<BlockPos> skyLight) {
        double total = 0;
        double block = 0;
        double sky = 0;
        BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();
        for (int y = Mth.floor(bounds.minY); y < bounds.maxY; y++) {
            double height = overlap(y, bounds.minY, bounds.maxY);
            for (int x = Mth.floor(bounds.minX); x < bounds.maxX; x++) {
                double area = height * overlap(x, bounds.minX, bounds.maxX);
                for (int z = Mth.floor(bounds.minZ); z < bounds.maxZ; z++) {
                    probe.set(x, y, z);
                    if (level.getBlockState(probe).isSolidRender(level, probe)) {
                        continue;
                    }
                    double weight = area * overlap(z, bounds.minZ, bounds.maxZ);
                    total += weight;
                    block += blockLight.applyAsInt(probe) * weight;
                    sky += skyLight.applyAsInt(probe) * weight;
                }
            }
        }
        if (total == 0) return 0;
        // UV2 的两路坐标每级占十六单位，先乘再取整才能保留级间过渡。
        return Mth.clamp((int) Math.round(block * 16.0 / total), 0, 240) | Mth.clamp((int) Math.round(sky * 16.0 / total), 0, 240) << 16;
    }

    private static double overlap(int cell, double min, double max) {
        return Math.min(max, cell + 1) - Math.max(min, cell);
    }
}
