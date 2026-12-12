package org.confluence.mod.api.event.item;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.confluence.mod.common.entity.monster.BaseMimic;

/**
 * 检查箱子内的召唤钥匙时触发。监听器可调用 {@link #summon} 生成对应的宝箱怪。
 */
public class CustomMimicSummonKeyEvent extends PlayerEvent {
    private final ItemStack key;
    private final ChestMenu menu;
    private final ChestBlockEntity blockEntity;

    public CustomMimicSummonKeyEvent(Player player, ItemStack key, ChestMenu menu, ChestBlockEntity blockEntity) {
        super(player);
        this.key = key;
        this.menu = menu;
        this.blockEntity = blockEntity;
    }

    public ItemStack getKey() {
        return key;
    }

    public ChestMenu getMenu() {
        return menu;
    }

    public ChestBlockEntity getBlockEntity() {
        return blockEntity;
    }

    /** 在箱子位置生成宝箱怪。只有实体成功加入世界后才清空并移除箱子。 */
    public static void summon(BaseMimic mimic, ChestBlockEntity blockEntity) {
        mimic.setPos(blockEntity.getBlockPos().getBottomCenter());
        if (blockEntity.isRemoved() || !mimic.level().addFreshEntity(mimic)) return;
        blockEntity.clearContent();
        mimic.level().removeBlock(blockEntity.getBlockPos(), false);
    }
}
