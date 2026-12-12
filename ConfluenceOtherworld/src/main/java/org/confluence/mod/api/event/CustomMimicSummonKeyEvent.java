package org.confluence.mod.api.event;

import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.confluence.mod.common.entity.monster.BaseMimic;
import org.jetbrains.annotations.ApiStatus;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public class CustomMimicSummonKeyEvent extends PlayerEvent {
    private final org.confluence.mod.api.event.item.CustomMimicSummonKeyEvent e;

    public CustomMimicSummonKeyEvent(org.confluence.mod.api.event.item.CustomMimicSummonKeyEvent e) {
        super(e.getEntity());
        this.e = e;
    }

    public ItemStack getKey() {
        return e.getKey();
    }

    public ChestMenu getMenu() {
        return e.getMenu();
    }

    public ChestBlockEntity getBlockEntity() {
        return e.getBlockEntity();
    }

    public static void summon(BaseMimic mimic, ChestBlockEntity blockEntity) {
        org.confluence.mod.api.event.item.CustomMimicSummonKeyEvent.summon(mimic, blockEntity);
    }

    static {
        DeprecatedEventDispatch.register("item");
    }
}
