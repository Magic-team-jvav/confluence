package org.confluence.mod.common.worldgen.secret_seed;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseRouterData;
import org.confluence.mod.common.ModCommonConfigs;
import org.confluence.mod.common.init.ModSecretSeeds;
import org.confluence.mod.mixed.IDensityFunctions$Ap2;
import org.confluence.mod.util.OverworldUtils;

import java.util.Objects;

/// [Wiki](https://terraria.wiki.gg/zh/wiki/Drunk_world)
public class DrunkWorld extends SecretSeed {
    public DrunkWorld(long flag, ResourceLocation id) {
        super(flag, id);
    }

    @Override
    public boolean match(String seed) {
        try {
            return Long.parseLong(seed) == 5162020L;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public static void modifyDepth(ServerLevel level) {
        /// 配置关闭时保持原版地形高度：醉酒世界只保留其它特性（双邪恶、图鉴等）。
        if (!ModCommonConfigs.DRUNK_WORLD_RAISE_SURFACE.get()) {
            return;
        }
        if (ModSecretSeeds.DRUNK_WORLD.match(level)) {
            DensityFunction function = level.registryAccess().holderOrThrow(NoiseRouterData.DEPTH).value();
            if (function instanceof IDensityFunctions$Ap2 ap2 && ap2.confluence$getType() == DensityFunctions.TwoArgumentSimpleFunction.Type.ADD) {
                DensityFunction copy = DensityFunctions.add(ap2.confluence$getArg(true), ap2.confluence$getArg(false));
                DensityFunction limit = new AboveYAddConstantDensityFunction(copy, OverworldUtils.getSeaLevel(), 0.2);
                ap2.confluence$setArgs(limit, DensityFunctions.zero());
            }
        }
    }

    public static class AboveYAddConstantDensityFunction implements DensityFunction {
        public static final MapCodec<AboveYAddConstantDensityFunction> DATA_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                DensityFunction.HOLDER_HELPER_CODEC.fieldOf("input").forGetter(AboveYAddConstantDensityFunction::input),
                Codec.INT.fieldOf("y").forGetter(AboveYAddConstantDensityFunction::y),
                Codec.DOUBLE.fieldOf("constant").forGetter(AboveYAddConstantDensityFunction::constant)
        ).apply(instance, AboveYAddConstantDensityFunction::new));
        public static final KeyDispatchDataCodec<AboveYAddConstantDensityFunction> CODEC = KeyDispatchDataCodec.of(DATA_CODEC);
        private final DensityFunction input;
        private final int y;
        private final double constant;

        private long lastPos2D = ChunkPos.INVALID_CHUNK_POS;
        private boolean lastValue;

        public AboveYAddConstantDensityFunction(DensityFunction input, int y, double constant) {
            this.input = input;
            this.y = y;
            this.constant = constant;
        }

        @Override
        public double compute(FunctionContext context) {
            double v = input.compute(context);
            if (v > 0 || context.blockY() < y || cache(context.blockX(), context.blockZ())) {
                return v;
            }
            return v + constant;
        }

        private boolean cache(int x, int z) {
            long pos = ChunkPos.asLong(x, z);
            if (lastPos2D != pos) {
                this.lastPos2D = pos;
                this.lastValue = input.compute(new SinglePointContext(x, y - 1, z)) < 0;
            }
            return lastValue;
        }

        @Override
        public void fillArray(double[] array, ContextProvider contextProvider) {
            for (int i = 0; i < array.length; i++) {
                FunctionContext context = contextProvider.forIndex(i);
                double v = input.compute(context);
                if (v > 0 || context.blockY() < y || input.compute(new SinglePointContext(context.blockX(), y - 1, context.blockZ())) < 0) {
                    array[i] = v;
                } else {
                    array[i] = v + constant;
                }
            }
        }

        @Override
        public DensityFunction mapAll(Visitor visitor) {
            return visitor.apply(new AboveYAddConstantDensityFunction(input.mapAll(visitor), y, constant));
        }

        @Override
        public double minValue() {
            return input.minValue();
        }

        @Override
        public double maxValue() {
            return input.maxValue();
        }

        @Override
        public KeyDispatchDataCodec<AboveYAddConstantDensityFunction> codec() {
            return CODEC;
        }

        public DensityFunction input() {
            return input;
        }

        public int y() {
            return y;
        }

        public double constant() {
            return constant;
        }

        @Override
        public boolean equals(Object obj) {
            if (obj == this) return true;
            if (obj == null || obj.getClass() != this.getClass()) return false;
            var that = (AboveYAddConstantDensityFunction) obj;
            return Objects.equals(this.input, that.input) &&
                    this.y == that.y &&
                    Double.doubleToLongBits(this.constant) == Double.doubleToLongBits(that.constant);
        }

        @Override
        public int hashCode() {
            return Objects.hash(input, y, constant);
        }

        @Override
        public String toString() {
            return "AboveYAddConstantDensityFunction[" +
                    "input=" + input + ", " +
                    "y=" + y + ", " +
                    "constant=" + constant + ']';
        }
    }
}
