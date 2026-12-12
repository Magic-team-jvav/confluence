package org.confluence.mod.api.event.crafting;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.eventbus.api.Event;
import org.mesdag.portlib.event.PortEventHandler;
import org.mesdag.portlib.wrapper.world.item.crafting.PortRecipeHolder;

/**
 * 煮锅或熔炉在服务端推进有效配方的进度前，通过 Forge 游戏事件总线发布。
 * 机器在每个加工刻重新读取耗时，修改只作用于当次进度判定。
 */
public final class CookingTimeEvent extends Event {
    private final ServerLevel level;
    private final BlockEntity machine;
    private final PortRecipeHolder<?> recipe;
    private int ticks;

    private CookingTimeEvent(ServerLevel level, BlockEntity machine, Recipe<?> recipe, int ticks) {
        this.level = level;
        this.machine = machine;
        this.recipe = new PortRecipeHolder<>(recipe.getId(), recipe);
        this.ticks = ticks;
    }

    public ServerLevel getLevel() {
        return level;
    }

    public BlockEntity getMachine() {
        return machine;
    }

    /**
     * @return 本次加工使用的配方及其注册名
     */
    public PortRecipeHolder<?> getRecipe() {
        return recipe;
    }

    public int getTicks() {
        return ticks;
    }

    /**
     * @param ticks 完成配方所需的总刻数，小于 1 时按 1 处理
     */
    public void setTicks(int ticks) {
        this.ticks = Math.max(1, ticks);
    }

    /**
     * 服务端返回监听器调整后的烹饪刻数。客户端和未加入世界的方块实体沿用传入值。
     */
    public static int resolve(BlockEntity machine, Recipe<?> recipe, int ticks) {
        return machine.getLevel() instanceof ServerLevel server ? PortEventHandler.postEventWithReturn(new CookingTimeEvent(server, machine, recipe, ticks)).getTicks() : ticks;
    }
}
