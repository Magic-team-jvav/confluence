package org.confluence.mod.mixin.resources;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.neoforged.neoforge.registries.RegistryBuilder;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.worldgen.TheEndBiomeHolder;
import org.confluence.mod.common.worldgen.feature.PineTreeFeature;
import org.confluence.mod.mixin.world.level.levelgen.placement.PlacedFeatureAccessor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RegistryDataLoader.RegistryData.class)
public abstract class RegistryDataLoader$RegistryDataMixin<T> {
    @Shadow
    @Final
    private ResourceKey<? extends Registry<T>> key;

    @Inject(method = "create", at = @At(value = "INVOKE", target = "Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V"))
    private void modifyRegistry(CallbackInfoReturnable<Object> cir, @Local RegistryBuilder<T> builder) {
        if (Registries.DIMENSION_TYPE.equals(key)) {
            if (Confluence.THE_END_BIOMES) builder.onAdd((registry, id, entryKey, value) -> {
                if (BuiltinDimensionTypes.END.equals(entryKey)) {
                    TheEndBiomeHolder.modifyDimensionType((DimensionType) value);
                }
            });
        } else if (Registries.CONFIGURED_FEATURE.equals(key)) {
            builder.onAdd((registry, id, entryKey, value) -> {
                if (entryKey.location().equals(PineTreeFeature.C_PINE)) {
                    PineTreeFeature.holder = (Holder<ConfiguredFeature<?, ?>>) registry.getHolder(entryKey).orElseThrow();
                }
            });
        } else if (Registries.PLACED_FEATURE.equals(key)) {
            builder.onAdd((registry, id, entryKey, value) -> {
                if (PineTreeFeature.holder == null) return;
                PlacedFeature placed = (PlacedFeature) value;
                if (placed.feature().unwrapKey()
                        .map(key -> key.location().equals(PineTreeFeature.V_PINE))
                        .orElse(false)
                ) {
                    PineTreeFeature.original = placed.feature().value();
                    ((PlacedFeatureAccessor) (Object) placed).confluence$setFeature(PineTreeFeature.holder);
                }
            });
        }
    }
}
