package org.confluence.mod.mixin.resources;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.worldgen.TheEndBiomeHolder;
import org.confluence.mod.common.worldgen.feature.PineTreeFeature;
import org.confluence.mod.mixin.world.level.levelgen.placement.PlacedFeatureAccessor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(RegistryDataLoader.RegistryData.class)
public abstract class RegistryDataLoader$RegistryDataMixin<T> {
    @Shadow
    @Final
    private ResourceKey<? extends Registry<T>> key;

    @ModifyExpressionValue(method = "create", at = @At(value = "NEW", target = "(Lnet/minecraft/resources/ResourceKey;Lcom/mojang/serialization/Lifecycle;)Lnet/minecraft/core/MappedRegistry;"))
    private MappedRegistry<T> modifyRegistry(MappedRegistry<T> original) {
        if (Registries.DIMENSION_TYPE.equals(key)) {
            if (Confluence.THE_END_BIOMES) original.onAdd((registry, id, entryKey, value) -> {
                if (BuiltinDimensionTypes.END.equals(entryKey)) {
                    TheEndBiomeHolder.modifyDimensionType((DimensionType) value);
                }
            });
        } else if (Registries.CONFIGURED_FEATURE.equals(key)) {
            original.onAdd((registry, id, entryKey, value) -> {
                if (entryKey.location().equals(PineTreeFeature.C_PINE)) {
                    PineTreeFeature.holder = (Holder<ConfiguredFeature<?, ?>>) registry.getHolder(entryKey).orElseThrow();
                }
            });
        } else if (Registries.PLACED_FEATURE.equals(key)) {
            original.onAdd((registry, id, entryKey, value) -> {
                if (PineTreeFeature.holder == null) return;
                PlacedFeature placed = (PlacedFeature) value;
                if (placed.feature().unwrapKey()
                        .map(key -> key.location().equals(PineTreeFeature.V_PINE))
                        .orElse(false)
                ) {
                    PineTreeFeature.original = placed.feature().value();
                    ((PlacedFeatureAccessor) (Record) placed).setFeature(PineTreeFeature.holder);
                }
            });
        }
        return original;
    }
}
