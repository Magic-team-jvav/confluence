package org.confluence.mod.mixin.world.level.storage.loot;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import org.confluence.mod.api.event.loot.ContainerLootPrefixEvent;
import org.confluence.mod.common.init.ModSecretSeeds;
import org.confluence.mod.util.PrefixUtils;
import org.mesdag.portlib.event.PortEventHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LootTable.class)
public abstract class LootTableMixin {
    @Inject(method = "fill", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/Container;setItem(ILnet/minecraft/world/item/ItemStack;)V", ordinal = 1))
    private void initPrefix(CallbackInfo ci, @Local(argsOnly = true) LootParams params, @Local ItemStack stack, @Local RandomSource randomsource) {
        if (PrefixUtils.canInit(stack)) {
            boolean celebration = ModSecretSeeds.CELEBRATIONMK10.match(params.getLevel());
            var mode = celebration ? ContainerLootPrefixEvent.Mode.CELEBRATION : ContainerLootPrefixEvent.Mode.DEFAULT;
            var event = PortEventHandler.postEventWithReturn(new ContainerLootPrefixEvent(params, stack, mode));
            switch (event.getMode()) {
                case CELEBRATION -> {
                    var type = PrefixUtils.getPrefixType(stack);
                    var prefix = type.celebrationPrefix(randomsource, stack);
                    if (prefix != null) PrefixUtils.setAndUpdate(stack, type, prefix);
                }
                case BEST -> PrefixUtils.best(randomsource, stack);
                case DEFAULT -> PrefixUtils.initPrefix(randomsource, stack);
                case SKIP -> {}
            }
        }
    }
}
