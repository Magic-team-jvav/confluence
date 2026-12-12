package org.confluence.mod.api.event.loot;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraftforge.eventbus.api.Event;
import org.jetbrains.annotations.Nullable;

/**
 * 汇流宝箱在服务端完成战利品表填充后触发。再次打开已填充的宝箱不会重复触发。
 * 可通过 {@link #getChest()} 读取或修改实际槽位。
 */
public final class ChestLootGeneratedEvent extends Event {
    private final ChestBlockEntity chest;
    private final ResourceLocation lootTable;
    private final @Nullable Player player;

    public ChestLootGeneratedEvent(ChestBlockEntity chest, ResourceLocation lootTable, @Nullable Player player) {
        this.chest = chest;
        this.lootTable = lootTable;
        this.player = player;
    }

    public ChestBlockEntity getChest() {
        return chest;
    }

    /**
     * @return 填充前记录的战利品表键，宝箱自身在填充后已清除此键
     */
    public ResourceLocation getLootTable() {
        return lootTable;
    }

    /**
     * @return 触发生成的玩家。漏斗等自动化操作触发时可为 {@code null}
     */
    public @Nullable Player getPlayer() {
        return player;
    }
}
