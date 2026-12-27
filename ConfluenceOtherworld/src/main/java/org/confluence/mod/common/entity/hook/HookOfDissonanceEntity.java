package org.confluence.mod.common.entity.hook;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.item.hook.BaseHookItem;
import org.confluence.terra_curio.api.AccessoryMovementModifiers;

public class HookOfDissonanceEntity extends AbstractHookEntity {
    public HookOfDissonanceEntity(EntityType<? extends AbstractHookEntity> entityType, Level pLevel) {
        super(entityType, pLevel);
    }

    public HookOfDissonanceEntity(BaseHookItem item, Player player, Level level) {
        super(ModEntities.HOOK_OF_DISSONANCE.get(), item, player, level);
    }

    @Override
    protected void onHooked(BlockHitResult hitResult, ItemStack itemStack) {
        if (getOwner() instanceof Player player) {
            Vec3 destination = position().subtract(getDeltaMovement().normalize().scale(0.5));
            AccessoryMovementModifiers.getMovementTarget(player).teleportTo(destination.x, destination.y, destination.z);
        }
        super.onHooked(hitResult, itemStack);
    }
}
