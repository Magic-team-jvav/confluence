package org.confluence.mod.common.menu;

import it.unimi.dsi.fastutil.objects.ObjectArrayFIFOQueue;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.confluence.mod.api.event.item.ReforgeEvent;
import org.confluence.mod.common.attachment.PlayerPiggyBankContainer;
import org.confluence.mod.common.component.prefix.ModPrefix;
import org.confluence.mod.common.component.prefix.PrefixType;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.confluence.mod.common.entity.npc.mood.NPCMood;
import org.confluence.mod.common.init.ModMenuTypes;
import org.confluence.mod.network.s2c.PiggyBankTotalMoneyPacket;
import org.confluence.mod.util.PlayerUtils;
import org.confluence.mod.util.PrefixUtils;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.event.PortEventHandler;

import java.util.List;

public class NPCReforgeMenu extends AbstractContainerMenu implements NPCServiceMenu {
    // 槽位坐标相对于界面左上角，客户端显示与服务端点击区域共用。
    public static final int REFORGE_SLOT_X = 50;
    public static final int REFORGE_SLOT_Y = 70;
    public static final int INVENTORY_X = 8;
    public static final int INVENTORY_Y = 117;
    public static final int INVENTORY_COLUMN_SPACING = 18;
    public static final int INVENTORY_ROW_SPACING = 18;
    public static final int HOTBAR_X = 8;
    public static final int HOTBAR_Y = 175;
    public static final int HOTBAR_SPACING = 18;

    public static final int BEST_PREFIX_PAUSE_TICKS = 40;

    public static final int DATA_PREFIX_TYPE = 0;
    public static final int DATA_PREFIX_ID = 1;
    public static final int DATA_REFORGE_COST = 2;
    public static final int UNAVAILABLE_COST = 0x3F3F3F3F;

    public final SimpleContainer container = new SimpleContainer(1);
    private final Player player;
    private final @Nullable BaseNPC npc;
    private final NPCMood mood;
    private final int[] data = {PrefixType.UNKNOWN.ordinal(), -1, UNAVAILABLE_COST, 0};
    private final ObjectArrayFIFOQueue<ReforgeResult> reforgeResults = new ObjectArrayFIFOQueue<>();
    private int reforgeRevision;
    private int trackedPrefix = -1;
    private @Nullable Item trackedItem;

    private long availableMoney;
    private long reforgeReadyAt;
    private boolean reforging;

    public NPCReforgeMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, null);
    }

    /// 创建由 NPC 交易会话授权的重铸菜单。
    ///
    /// 客户端注册工厂使用无 NPC 的构造器；服务端生产路径必须保留来源 NPC，
    /// 以便实体死亡、跨维度或玩家离开交互距离时立即关闭菜单。
    public NPCReforgeMenu(int containerId, Inventory inventory, @Nullable BaseNPC npc) {
        super(ModMenuTypes.REFORGE_MENU.get(), containerId);
        this.player = inventory.player;
        this.npc = npc;
        this.mood = npc == null ? NPCMood.NONE : npc.getMood();
        if (player instanceof ServerPlayer serverPlayer) {
            PiggyBankTotalMoneyPacket.sendToClient(serverPlayer, PlayerPiggyBankContainer.of(player), true);
        }
        container.addListener(this::slotsChanged);

        addSlot(new Slot(container, 0, REFORGE_SLOT_X, REFORGE_SLOT_Y) {
            @Override
            public boolean mayPlace(ItemStack itemStack) {
                return PrefixUtils.couldReforge(itemStack);
            }

            @Override
            public void setChanged() {}
        });

        for (int k = 0; k < 3; k++) {
            for (int l = 0; l < 9; l++) {
                addSlot(new Slot(inventory, l + k * 9 + 9, INVENTORY_X + l * INVENTORY_COLUMN_SPACING, INVENTORY_Y + k * INVENTORY_ROW_SPACING));
            }
        }
        for (int m = 0; m < 9; m++) {
            addSlot(new Slot(inventory, m, HOTBAR_X + m * HOTBAR_SPACING, HOTBAR_Y));
        }

        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return trackedPrefix;
            }

            @Override
            public void set(int value) {
                NPCReforgeMenu.this.trackedPrefix = value;
            }
        });
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return reforgeRevision;
            }

            @Override
            public void set(int value) {
                int revision = value & 0xFFFF;
                if (reforgeRevision != revision && player.level().isClientSide) {
                    reforgeResults.enqueue(new ReforgeResult(getReforgeItem().copy(), (revision & 0x8000) != 0));
                }
                NPCReforgeMenu.this.reforgeRevision = revision;
            }
        });
        addDataSlot(DataSlot.shared(data, DATA_PREFIX_TYPE));
        addDataSlot(DataSlot.shared(data, DATA_PREFIX_ID));
        for (int half = 0; half < 2; half++) {
            int shift = half * 16;
            addDataSlot(new DataSlot() {
                @Override
                public int get() {
                    return data[DATA_REFORGE_COST] >>> shift & 0xFFFF;
                }

                @Override
                public void set(int value) {
                    data[DATA_REFORGE_COST] = data[DATA_REFORGE_COST] & ~(0xFFFF << shift) | (value & 0xFFFF) << shift;
                }
            });
        }
        for (int part = 0; part < 4; part++) {
            int shift = part * 16;
            addDataSlot(new DataSlot() {
                @Override
                public int get() {
                    return (int) (availableMoney >>> shift & 0xFFFF);
                }

                @Override
                public void set(int value) {
                    NPCReforgeMenu.this.availableMoney = availableMoney & ~(0xFFFFL << shift) | (long) (value & 0xFFFF) << shift;
                }
            });
        }
        addDataSlot(DataSlot.shared(data, 3));
    }

    @Override
    public void slotsChanged(Container container) {
        // 提前决定下一个词条
        if (!player.level().isClientSide) {
            ItemStack stack = getReforgeItem();
            if (stack.isEmpty() || stack.getItem() != trackedItem) this.trackedPrefix = -1;
            this.trackedItem = stack.getItem();
            PrefixType type = PrefixUtils.getPrefixType(stack);
            data[DATA_PREFIX_TYPE] = type.ordinal();
            data[DATA_PREFIX_ID] = -1;
            if (type != PrefixType.UNKNOWN) {
                RandomSource random = RandomSource.create(stack.hashCode() | player.getRandom1211().nextInt());
                ModPrefix prefix = type.randomPrefix(random, stack);
                if (prefix != null) {
                    data[DATA_PREFIX_ID] = ModPrefix.ID_MAP.inverse().getOrDefault(prefix, -1);
                }
            }
            refreshCost();
        }
        super.slotsChanged(container);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (reforging) return false;
        if (id > 0) {
            if (
                    player.level().isClientSide || !stillValid(player)
                            || player.containerMenu != this || !getCarried().isEmpty()
            ) {
                return false;
            }
            int prefixId = id - 1;
            if (!getReforgePrefixIds().contains(prefixId)) return false;
            this.trackedPrefix = prefixId;
            broadcastChanges();
            return true;
        }
        // 重铸
        if (
                id != 0 || !getCarried().isEmpty() || !stillValid(player)
                        || player.containerMenu != this || getCooldownTicks() > 0
                        || !player.level().isClientSide && player.level().getGameTime() < reforgeReadyAt
        ) {
            return false;
        }
        this.reforging = true;
        try {
            return reforge(player);
        } finally {
            this.reforging = false;
        }
    }

    @Override
    public void broadcastChanges() {
        if (!player.level().isClientSide) {
            refreshCost();
            this.availableMoney = PlayerUtils.getMoney(player, true);
            data[3] = (int) Math.max(0, reforgeReadyAt - player.level().getGameTime());
        }
        super.broadcastChanges();
    }

    public List<Integer> getReforgePrefixIds() {
        ItemStack stack = getReforgeItem();
        PrefixType type = PrefixUtils.getPrefixType(stack);
        return type.getRollablePrefixes(stack).stream()
                .map(prefix -> ModPrefix.ID_MAP.inverse().getOrDefault(prefix, -1))
                .filter(id -> id >= 0).distinct().sorted().toList();
    }

    public int getTrackedPrefix() {
        return trackedPrefix;
    }

    public long getAvailableMoney() {
        return availableMoney;
    }

    public boolean isLastReforgeBest() {
        return (reforgeRevision & 0x8000) != 0;
    }

    public @Nullable ReforgeResult pollReforgeResult() {
        return reforgeResults.isEmpty() ? null : reforgeResults.dequeue();
    }

    public int getReforgeRevision() {
        return reforgeRevision;
    }

    public int getCooldownTicks() {
        return data[3];
    }

    public ItemStack getReforgeItem() {
        return container.getItem(0);
    }

    public int getCost() {
        return data[DATA_REFORGE_COST];
    }

    public @Nullable BaseNPC getNPC() {
        return npc;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        ItemStack itemstack = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot.hasItem()) {
            ItemStack itemstack1 = slot.getItem();
            itemstack = itemstack1.copy();
            if (index == 0) {
                if (!moveItemStackTo(itemstack1, 1, 37, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (PrefixUtils.couldReforge(itemstack1)) {
                if (!moveItemStackTo(itemstack1, 0, 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (index < 28) {
                if (!moveItemStackTo(itemstack1, 28, 37, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (index < 38 && !moveItemStackTo(itemstack1, 1, 28, false)) {
                return ItemStack.EMPTY;
            }

            if (itemstack1.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            }

            slot.setChanged();
            if (itemstack1.getCount() == itemstack.getCount()) {
                return ItemStack.EMPTY;
            }

            slot.onTake(player, itemstack1);
            broadcastChanges();
        }

        return itemstack;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.level().isClientSide || player instanceof ServerPlayer serverPlayer
                && npc != null && npc.canTradeWith(serverPlayer);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        clearContainer(player, container);
        if (npc != null) npc.endServiceSession(player, this);
    }

    private boolean reforge(Player player) {
        ItemStack stack = getReforgeItem();
        PrefixType type = PrefixUtils.getPrefixType(stack);
        ModPrefix prefix = ModPrefix.ID_MAP.get(data[DATA_PREFIX_ID]);
        if (type == PrefixType.UNKNOWN || prefix == null) return false;
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return getAvailableMoney() >= getCost();
        }

        ItemStack before = stack.copy();
        int cost = PrefixUtils.getReforgeCost(player, stack, mood);
        if (cost != getCost()) {
            broadcastChanges();
            return false;
        }
        if (cost >= UNAVAILABLE_COST) return false;
        if (
                type != PrefixType.byId(data[DATA_PREFIX_TYPE])
                        || !type.getRollablePrefixes(stack).contains(prefix)
        ) {
            slotsChanged(container);
            return false;
        }
        var request = new ReforgeEvent.Pre(serverPlayer, before, type, prefix, cost);
        if (PortEventHandler.postEventWithReturn(request).isCanceled()) return false;
        if (
                player.containerMenu != this || !stillValid(player)
                        || !getCarried().isEmpty() || getReforgeItem() != stack
        ) {
            return false;
        }
        if (
                !ItemStack.matches(stack, before)
                        || ModPrefix.ID_MAP.get(data[DATA_PREFIX_ID]) != prefix
        ) {
            return false;
        }
        if (!PlayerUtils.tryCostMoney(player, cost, true)) return false;
        PrefixUtils.setAndUpdate(stack, type, prefix);
        this.reforgeRevision = (reforgeRevision + 1) & 0x7FFF;
        if (trackedPrefix == data[DATA_PREFIX_ID]) {
            this.reforgeRevision |= 0x8000;
            this.reforgeReadyAt = player.level().getGameTime() + BEST_PREFIX_PAUSE_TICKS;
            data[3] = BEST_PREFIX_PAUSE_TICKS;
        }
        setRemoteSlot(0, stack);
        serverPlayer.connection.send(new ClientboundContainerSetSlotPacket(containerId, incrementStateId(), 0, stack));
        slotsChanged(container);
        broadcastChanges();
        PortEventHandler.postEvent(new ReforgeEvent.Post(serverPlayer, stack.copy(), type, prefix, cost));
        return true;
    }

    private void refreshCost() {
        ItemStack stack = getReforgeItem();
        data[DATA_REFORGE_COST] = data[DATA_PREFIX_ID] >= 0 && PrefixUtils.couldReforge(stack)
                ? PrefixUtils.getReforgeCost(player, stack, mood) : UNAVAILABLE_COST;
    }

    public record ReforgeResult(ItemStack item, boolean best) {}
}
