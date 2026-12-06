package org.confluence.mod.mixin.client.renderer;

import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.confluence.mod.client.gui.container.HouseOcclusion;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

@Mixin(RenderChunkRegion.class)
public abstract class HouseRenderRegionMixin {
    @Shadow
    @Final
    protected Level level;

    @Unique
    private Set<BlockPos> confluence$houseCutaway;

    @Inject(method = "getBlockState", at = @At("HEAD"), cancellable = true)
    private void confluence$cutawayBlock(BlockPos pos, CallbackInfoReturnable<BlockState> cir) {
        if (confluence$isCutaway(pos)) cir.setReturnValue(Blocks.AIR.defaultBlockState());
    }

    @Inject(method = "getFluidState", at = @At("HEAD"), cancellable = true)
    private void confluence$cutawayFluid(BlockPos pos, CallbackInfoReturnable<FluidState> cir) {
        if (confluence$isCutaway(pos)) cir.setReturnValue(Fluids.EMPTY.defaultFluidState());
    }

    @Inject(method = "getBlockEntity", at = @At("HEAD"), cancellable = true)
    private void confluence$cutawayBlockEntity(BlockPos pos, CallbackInfoReturnable<BlockEntity> cir) {
        if (confluence$isCutaway(pos)) cir.setReturnValue(null);
    }

    @Unique
    private boolean confluence$isCutaway(BlockPos pos) {
        if (confluence$houseCutaway == null)
            confluence$houseCutaway = HouseOcclusion.capture(level);
        return confluence$houseCutaway.contains(pos);
    }
}
