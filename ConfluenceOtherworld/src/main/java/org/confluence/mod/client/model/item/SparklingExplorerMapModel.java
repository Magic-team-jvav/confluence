package org.confluence.mod.client.model.item;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import org.confluence.mod.common.item.common.SparklingExplorerMap;
import org.jetbrains.annotations.Nullable;

public class SparklingExplorerMapModel extends BakedModelWrapper<BakedModel> {
    private final ItemOverrides overrides;

    public SparklingExplorerMapModel(BakedModel originalModel, BakedModel sparklingExplorerModel) {
        super(originalModel);
        this.overrides = new SparklingExplorerMapOverrides(originalModel, sparklingExplorerModel);
    }

    @Override
    public ItemOverrides getOverrides() {
        return overrides;
    }

    private static final class SparklingExplorerMapOverrides extends ItemOverrides {
        private final BakedModel originalModel;
        private final BakedModel sparklingExplorerModel;

        private SparklingExplorerMapOverrides(BakedModel originalModel, BakedModel sparklingExplorerModel) {
            this.originalModel = originalModel;
            this.sparklingExplorerModel = sparklingExplorerModel;
        }

        @Override
        public @Nullable BakedModel resolve(BakedModel model, ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed) {
            if (SparklingExplorerMap.isSparklingExplorerMap(stack)) {
                return sparklingExplorerModel;
            }
            return originalModel.getOverrides().resolve(originalModel, stack, level, entity, seed);
        }
    }
}
