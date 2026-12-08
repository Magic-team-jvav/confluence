package org.confluence.mod.mixin.integration.sodium;

import net.caffeinemc.mods.sodium.client.world.LevelSlice;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.confluence.mod.client.gui.container.HouseOcclusion;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

@Mixin(value = LevelSlice.class, remap = false)
public abstract class HouseLevelSliceMixin {
    @Shadow
    @Final
    private ClientLevel level;

    @Unique
    private Set<BlockPos> confluence$houseCutaway = Set.of();

    @Unique
    private final BlockPos.MutableBlockPos confluence$cutawayPos = new BlockPos.MutableBlockPos();

    @Inject(method = "copyData", at = @At("HEAD"))
    private void confluence$captureHouseCutaway(CallbackInfo ci) {
        confluence$houseCutaway = HouseOcclusion.capture(level);
    }

    @Inject(method = "getBlockState(III)Lnet/minecraft/world/level/block/state/BlockState;", at = @At("HEAD"), cancellable = true)
    private void confluence$cutawayBlock(int x, int y, int z, CallbackInfoReturnable<BlockState> cir) {
        if (!confluence$houseCutaway.isEmpty() && confluence$houseCutaway.contains(confluence$cutawayPos.set(x, y, z))) {
            cir.setReturnValue(Blocks.AIR.defaultBlockState());
        }
    }
}
