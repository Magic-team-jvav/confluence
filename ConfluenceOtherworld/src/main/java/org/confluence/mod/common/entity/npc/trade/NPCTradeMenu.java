package org.confluence.mod.common.entity.npc.trade;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.neoforged.neoforge.common.NeoForge;
import org.confluence.mod.api.event.npc.NPCTradeEvent;
import org.confluence.mod.api.event.npc.NPCTradeEvent.Action;
import org.confluence.mod.api.event.npc.NPCTradeEvent.Transaction;
import org.confluence.mod.api.event.npc.NPCTradePriceEvent;
import org.confluence.mod.common.component.ValueComponent;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.confluence.mod.common.init.ModMenuTypes;
import org.confluence.mod.common.init.ModTags;
import org.confluence.mod.common.init.item.ModItems;
import org.confluence.mod.common.menu.NPCServiceMenu;
import org.confluence.mod.util.Coins;
import org.confluence.mod.util.PlayerUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;


/// NPC 商店菜单。
///
/// 商品可购买；把物品放入任意空白商店格或 Shift 点击背包即可出售，并在本次交易中回购。
public class NPCTradeMenu extends AbstractContainerMenu implements NPCServiceMenu {
    public static final String BUY_PRICE_TAG = "ConfluenceShopBuyPrice";
    /// 商店贴图内容在画布中整体下移，槽位与客户端装饰共用此偏移。
    public static final int CONTENT_OFFSET_Y = 37;
    private static final int TRADE_COLS = 9;
    private static final int TRADE_ROWS = 4;
    private static final int TRADE_TOP = 12 + CONTENT_OFFSET_Y;
    private static final int TRADE_SIZE = TRADE_COLS * TRADE_ROWS;
    private static final int OFFER_SLOTS = TRADE_SIZE;
    private static final int MONEY_SLOT_START = TRADE_SIZE;
    private static final int MONEY_SLOT_COUNT = 4;
    private static final int MONEY_SLOT_END = MONEY_SLOT_START + MONEY_SLOT_COUNT;
    private static final int PLAYER_SLOT_START = MONEY_SLOT_END;
    private static final int DATA_PAGE = 0;
    private static final int DATA_PAGE_COUNT = 1;
    private static final int DATA_OFFER_COUNT = 2;
    private static final int DATA_BUYBACK_COUNT = 3;

    private final BaseNPC npc;
    private final Player player;
    private final Container tradeContainer = new SimpleContainer(TRADE_SIZE);
    private final Container moneyContainer = new SimpleContainer(MONEY_SLOT_COUNT) {
        @Override
        public int getMaxStackSize() {
            return Integer.MAX_VALUE;
        }
    };
    private final List<NPCTradeOffer> offers;
    private final int shopRevision;
    /// 打开商店时沿用本次对话的百分比，显示、购买和售回共用。
    private final int tradePercent;
    private final List<SlotState> slotStates = new ArrayList<>(TRADE_SIZE);
    private final SimpleContainerData sellPrices = new SimpleContainerData(37 * 4);
    private final SimpleContainerData pageData = new SimpleContainerData(4);
    private final List<Buyback> buybacks = new ArrayList<>();
    private final List<Buyback> refundablePurchases = new ArrayList<>();
    private boolean settling;

    public NPCTradeMenu(int containerId, Inventory inventory, BaseNPC npc) {
        this(containerId, inventory, npc, List.of(), -1);
    }

    public NPCTradeMenu(int containerId, Inventory inventory, BaseNPC npc, List<NPCTradeOffer> offers, int shopRevision) {
        this(containerId, inventory, npc, offers, shopRevision, npc.getMood().tradePercent());
    }

    private NPCTradeMenu(
            int containerId, Inventory inventory, BaseNPC npc,
            List<NPCTradeOffer> offers, int shopRevision, int tradePercent
    ) {
        super(ModMenuTypes.NPC_TRADE.get(), containerId);
        this.npc = npc;
        this.player = inventory.player;
        this.offers = offers;
        this.shopRevision = shopRevision;
        this.tradePercent = tradePercent;

        for (int row = 0; row < TRADE_ROWS; row++) {
            for (int col = 0; col < TRADE_COLS; col++) {
                int index = row * TRADE_COLS + col;
                addSlot(new TradeSlot(tradeContainer, index, 19 + col * 18, TRADE_TOP + row * 18));
                slotStates.add(SlotState.EMPTY);
            }
        }
        for (int slot = 0; slot < MONEY_SLOT_COUNT; slot++) {
            addSlot(new MoneyDisplaySlot(moneyContainer, slot, 0, 0));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 19 + col * 18, 94 + CONTENT_OFFSET_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 19 + col * 18, 152 + CONTENT_OFFSET_Y));
        }

        addDataSlots(pageData);
        addDataSlots(sellPrices);
        pageData.set(DATA_OFFER_COUNT, this.offers.size());
        pageData.set(DATA_PAGE_COUNT, this.offers.size() / OFFER_SLOTS + 1);
        populatePage(0);
    }

    public static NPCTradeMenu fromNetwork(int containerId, Inventory inventory, RegistryFriendlyByteBuf data) {
        int entityId = data.readInt();
        var entity = inventory.player.level().getEntity(entityId);
        if (!(entity instanceof BaseNPC npc)) {
            throw new IllegalArgumentException("NPC trade menu requires a valid NPC entity, got entity id " + entityId);
        }
        return new NPCTradeMenu(containerId, inventory, npc, List.of(), -1, data.readUnsignedByte());
    }

    @Override
    public void clicked(int slotIndex, int button, ClickType clickType, Player player) {
        if (settling) return;
        if (slotIndex < 0 || slotIndex >= TRADE_SIZE) {
            super.clicked(slotIndex, button, clickType, player);
            return;
        }
        if (!(player instanceof ServerPlayer serverPlayer) || !canUseThisMenu(serverPlayer)) {
            return;
        }
        int offerIndex = getCurrentPage() * OFFER_SLOTS + slotIndex;
        if (offerIndex >= offers.size()) {
            int buybackIndex = offerIndex - offers.size();
            if (buybackIndex < buybacks.size()) {
                if (clickType == ClickType.PICKUP || clickType == ClickType.QUICK_MOVE) {
                    buyBack(serverPlayer, buybackIndex, clickType == ClickType.QUICK_MOVE);
                }
            } else if (clickType == ClickType.PICKUP) {
                sellCarried(serverPlayer);
            }
            return;
        }
        NPCTradeOffer offer = offers.get(offerIndex);
        if (clickType == ClickType.QUICK_MOVE || clickType == ClickType.PICKUP) {
            buy(serverPlayer, slotIndex, offer, clickType == ClickType.QUICK_MOVE);
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (settling || index < PLAYER_SLOT_START || index >= slots.size()) {
            return ItemStack.EMPTY;
        }
        if (!(player instanceof ServerPlayer serverPlayer) || !canUseThisMenu(serverPlayer)) {
            return ItemStack.EMPTY;
        }

        Slot source = slots.get(index);
        if (!source.hasItem()) return ItemStack.EMPTY;
        ItemStack soldStack = source.getItem().copy();
        if (soldStack.is(ModTags.Items.COINS)) return ItemStack.EMPTY;
        long price = confirmSellPrice(source.getItem());
        if (price <= 0) return ItemStack.EMPTY;
        Transaction sale = new Transaction(Action.SELL, soldStack, 1, price, List.of());
        boolean sold = settle(serverPlayer, sale, () -> {
            if (!ItemStack.matches(source.getItem(), soldStack)) return false;
            if (
                    !PlayerUtils.creditFromInventory(serverPlayer, source.getContainerSlot(), soldStack, price, true)
            ) {
                return false;
            }
            rememberSale(soldStack, price);
            return true;
        });
        return sold ? soldStack : ItemStack.EMPTY;
    }

    @Override
    public boolean clickMenuButton(Player player, int page) {
        if (!(player instanceof ServerPlayer serverPlayer) || !canUseThisMenu(serverPlayer)) {
            return false;
        }
        if (page < 0 || page >= getPageCount() || page == getCurrentPage()) return false;
        populatePage(page);
        return true;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        npc.endServiceSession(player, this);
        tradeContainer.clearContent();
        refundablePurchases.clear();
    }

    @Override
    public boolean stillValid(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            return shopRevision == NPCTradeList.getRevision() && npc.canTradeWith(serverPlayer);
        }
        return npc.isAlive() && player.isAlive() && player.level() == npc.level() && player.distanceToSqr(npc) <= 64.0D;
    }

    public BaseNPC getNPC() {
        return npc;
    }

    public int getCurrentPage() {
        return pageData.get(DATA_PAGE);
    }

    public int getPageCount() {
        return pageData.get(DATA_PAGE_COUNT);
    }

    public List<SlotState> getSlotStates() {
        int firstSlot = getCurrentPage() * OFFER_SLOTS;
        for (int slot = 0; slot < TRADE_SIZE; slot++) {
            int absolute = firstSlot + slot;
            slotStates.set(slot, absolute < pageData.get(DATA_OFFER_COUNT) ? SlotState.NPC_ITEM
                    : absolute < pageData.get(DATA_OFFER_COUNT) + pageData.get(DATA_BUYBACK_COUNT) ? SlotState.BUYBACK : SlotState.EMPTY);
        }
        return slotStates;
    }

    public boolean isOfferSlot(int slot) {
        return slot >= 0 && slot < OFFER_SLOTS && getCurrentPage() * OFFER_SLOTS + slot < pageData.get(DATA_OFFER_COUNT);
    }

    public int getMoneySlotStart() {
        return MONEY_SLOT_START;
    }

    public int getMoneySlotCount() {
        return MONEY_SLOT_COUNT;
    }

    @Override
    public void broadcastChanges() {
        if (!npc.level().isClientSide) {
            updateMoneyDisplay();
            for (int index = 0; index < 37; index++) {
                ItemStack stack = index == 36 ? getCarried() : slots.get(PLAYER_SLOT_START + index).getItem();
                long price = getSellPrice(stack);
                for (int part = 0; part < 4; part++) {
                    sellPrices.set(index * 4 + part, (int) (price >>> (part * 16)) & 0xFFFF);
                }
            }
        }
        super.broadcastChanges();
    }

    /// 读取服务端按当前心情及购买记录计算的整组卖出价格。
    public long getDisplayedSellPrice(ItemStack stack) {
        int index = stack == getCarried() ? 36 : -1;
        if (index < 0) {
            for (int slot = 0; slot < 36; slot++) {
                if (slots.get(PLAYER_SLOT_START + slot).getItem() == stack) {
                    index = slot;
                    break;
                }
            }
        }
        if (index < 0) return getSellPrice(stack);
        long price = 0;
        for (int part = 0; part < 4; part++) {
            price |= (long) (sellPrices.get(index * 4 + part) & 0xFFFF) << (part * 16);
        }
        return price;
    }

    private boolean canUseThisMenu(ServerPlayer player) {
        return player.containerMenu == this && stillValid(player);
    }

    private void populatePage(int page) {
        int firstOffer = page * OFFER_SLOTS;
        for (int slot = 0; slot < TRADE_SIZE; slot++) {
            int absoluteSlot = firstOffer + slot;
            SlotState state = absoluteSlot < offers.size() ? SlotState.NPC_ITEM
                    : absoluteSlot < offers.size() + buybacks.size() ? SlotState.BUYBACK : SlotState.EMPTY;
            slotStates.set(slot, state);
            if (state == SlotState.NPC_ITEM) {
                NPCTradeOffer offer = offers.get(absoluteSlot);
                ItemStack stack = offer.stack();
                List<ItemStack> costs = offer.costs();
                tradeContainer.setItem(slot, withTradeDetails(stack, costs, costs.isEmpty() ? getBuyPrice(stack) : 0));
            } else if (state == SlotState.BUYBACK) {
                Buyback sale = buybacks.get(absoluteSlot - offers.size());
                tradeContainer.setItem(slot, withTradeDetails(sale.stack(), List.of(), sale.price()));
            } else {
                tradeContainer.setItem(slot, ItemStack.EMPTY);
            }
        }
        pageData.set(DATA_PAGE, page);
        broadcastChanges();
    }

    private void updateMoneyDisplay() {
        Coins coins = PlayerUtils.decodeCoin(PlayerUtils.getMoney(player, true));
        setMoneyDisplay(0, ModItems.PLATINUM_COIN.toStack(coins.platinum()));
        setMoneyDisplay(1, ModItems.GOLD_COIN.toStack(coins.gold()));
        setMoneyDisplay(2, ModItems.SILVER_COIN.toStack(coins.silver()));
        setMoneyDisplay(3, ModItems.COPPER_COIN.toStack(coins.copper()));
    }

    private void setMoneyDisplay(int slot, ItemStack stack) {
        if (stack.getCount() <= 0) stack = ItemStack.EMPTY;
        if (!ItemStack.matches(moneyContainer.getItem(slot), stack)) {
            moneyContainer.setItem(slot, stack);
        }
    }

    private long quote(ItemStack stack, boolean buying, long price) {
        if (price <= 0 || !(player instanceof ServerPlayer serverPlayer)) return price;
        return NeoForge.EVENT_BUS.post(new NPCTradePriceEvent(serverPlayer, npc, stack.copy(), buying, price)).getPrice();
    }

    private long getBuyPrice(ItemStack stack) {
        try {
            long value = ValueComponent.getValueLong(stack, 0);
            if (value <= 0) return 0;
            return quote(stack, true, ValueComponent.scalePrice(value, 5 * tradePercent, 100));
        } catch (ArithmeticException ignored) {
            return 0;
        }
    }

    private long getSellPrice(ItemStack stack) {
        try {
            int remaining = stack.getCount();
            long refund = 0;
            for (Buyback purchase : refundablePurchases) {
                if (!ItemStack.isSameItemSameComponents(stack, purchase.stack())) continue;
                int count = Math.min(remaining, purchase.stack().getCount());
                refund = Math.addExact(refund, Math.multiplyExact(purchase.price(), count) / purchase.stack().getCount());
                remaining -= count;
                if (remaining == 0) return refund;
            }
            ItemStack ordinary = stack.copyWithCount(remaining);
            long value = ValueComponent.getValueLong(ordinary, 0);
            long price = value <= 0 ? 0 : ValueComponent.scalePrice(value, 100, tradePercent);
            return Math.addExact(refund, quote(ordinary, false, price));
        } catch (ArithmeticException ignored) {
            return 0;
        }
    }

    private long confirmSellPrice(ItemStack stack) {
        long price = getSellPrice(stack);
        if (price == getDisplayedSellPrice(stack)) return price;
        broadcastChanges();
        return 0;
    }

    private void sellCarried(ServerPlayer player) {
        ItemStack cursor = getCarried();
        if (cursor.isEmpty() || cursor.is(ModTags.Items.COINS)) return;
        ItemStack sold = cursor.copy();
        long price = confirmSellPrice(cursor);
        if (price <= 0) return;
        settle(player, new Transaction(Action.SELL, sold, 1, price, List.of()), () -> {
            if (!ItemStack.matches(getCarried(), sold) || !PlayerUtils.credit(player, price)) {
                return false;
            }
            setCarried(ItemStack.EMPTY);
            rememberSale(sold, price);
            return true;
        });
    }

    private void rememberSale(ItemStack stack, long price) {
        int remaining = stack.getCount();
        for (int index = 0; index < refundablePurchases.size() && remaining > 0; ) {
            Buyback purchase = refundablePurchases.get(index);
            if (!ItemStack.isSameItemSameComponents(stack, purchase.stack())) {
                index++;
                continue;
            }
            int count = Math.min(remaining, purchase.stack().getCount());
            long refunded = purchase.price() * count / purchase.stack().getCount();
            remaining -= count;
            if (count == purchase.stack().getCount()) refundablePurchases.remove(index);
            else {
                refundablePurchases.set(index++, new Buyback(purchase.stack().copyWithCount(purchase.stack().getCount() - count), purchase.price() - refunded));
            }
        }
        buybacks.add(new Buyback(stack.copy(), price));
        refreshStock();
    }

    private void refreshStock() {
        pageData.set(DATA_BUYBACK_COUNT, buybacks.size());
        // 商品恰好占满一页时仍提供空白页，随时可将光标物品放入商店出售。
        pageData.set(DATA_PAGE_COUNT, (offers.size() + buybacks.size()) / OFFER_SLOTS + 1);
        populatePage(Math.min(getCurrentPage(), getPageCount() - 1));
    }

    private boolean settle(ServerPlayer player, Transaction transaction, BooleanSupplier commit) {
        this.settling = true;
        try {
            if (
                    NeoForge.EVENT_BUS.post(new NPCTradeEvent.Pre(player, npc, transaction)).isCanceled()
            ) {
                return false;
            }
            if (!canUseThisMenu(player) || !commit.getAsBoolean()) return false;
            NeoForge.EVENT_BUS.post(new NPCTradeEvent.Post(player, npc, transaction));
            return true;
        } finally {
            this.settling = false;
        }
    }

    private void buyBack(ServerPlayer player, int index, boolean toInventory) {
        Buyback sale = buybacks.get(index);
        ItemStack result = sale.stack().copy();
        if (!toInventory && !canReceiveOnCursor(result)) return;
        settle(player, new Transaction(Action.BUYBACK, result, 1, sale.price(), List.of()), () -> {
            if (!deliver(player, result, sale.price(), List.of(), 1, toInventory)) return false;
            buybacks.remove(index);
            refreshStock();
            return true;
        });
    }

    private void buy(ServerPlayer player, int slotIndex, NPCTradeOffer offer, boolean toInventory) {
        if (!offer.isAvailable(player, npc)) return;
        ItemStack result = offer.stack();
        if (!toInventory && !canReceiveOnCursor(result)) return;
        List<ItemStack> costs = offer.costs();
        long price = costs.isEmpty() ? getBuyPrice(result) : 0;
        if (costs.isEmpty()) {
            // 其他模组仍可在报价事件中调价。若价格变了，先同步新标价，下次点击才成交。
            ItemStack quoted = withTradeDetails(result, costs, price);
            if (!ItemStack.matches(tradeContainer.getItem(slotIndex), quoted)) {
                tradeContainer.setItem(slotIndex, quoted);
                broadcastChanges();
                return;
            }
            if (price <= 0) return;
        }
        int batches = 1;
        if (toInventory) {
            int capacity = Math.min(10, inventoryCapacity(player, result) / result.getCount());
            if (capacity <= 0) return;
            long affordable = costs.isEmpty() ? PlayerUtils.getMoney(player, true) / price : availableCostTrades(player, costs);
            batches = (int) Math.min(capacity, affordable);
            if (batches <= 0) return;
        }
        int count = Math.multiplyExact(result.getCount(), batches);
        ItemStack total = result.copyWithCount(count);
        Transaction purchase = new Transaction(costs.isEmpty() ? Action.BUY : Action.BARTER, total, batches, Math.multiplyExact(price, batches), costs);
        settle(player, purchase, () -> deliver(player, total, purchase.price(), costs, purchase.batches(), toInventory));
    }

    private boolean canReceiveOnCursor(ItemStack result) {
        ItemStack cursor = getCarried();
        return cursor.isEmpty() || ItemStack.isSameItemSameComponents(cursor, result)
                && result.getCount() <= cursor.getMaxStackSize() - cursor.getCount();
    }

    private boolean deliver(ServerPlayer player, ItemStack result, long price, List<ItemStack> costs, int batches, boolean toInventory) {
        if (!toInventory && !canReceiveOnCursor(result)) return false;
        if (costs.isEmpty()) {
            boolean paid = toInventory ? PlayerUtils.purchase(player, price, true, result) : PlayerUtils.debit(player, price, true);
            if (!paid) return false;
            refundablePurchases.add(new Buyback(result.copy(), price));
        } else if (!consumeCosts(player, costs, batches, toInventory ? result : ItemStack.EMPTY)) {
            return false;
        }
        if (!toInventory) {
            if (getCarried().isEmpty()) setCarried(result);
            else getCarried().grow(result.getCount());
        }
        return true;
    }

    private static int inventoryCapacity(ServerPlayer player, ItemStack result) {
        long capacity = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.isEmpty()) capacity += result.getMaxStackSize();
            else if (ItemStack.isSameItemSameComponents(stack, result)) {
                capacity += Math.max(0, stack.getMaxStackSize() - stack.getCount());
            }
        }
        return (int) Math.min(Integer.MAX_VALUE, capacity);
    }

    private static int availableCostTrades(ServerPlayer player, List<ItemStack> costs) {
        int trades = Integer.MAX_VALUE;
        for (int index = 0; index < costs.size(); index++) {
            ItemStack cost = costs.get(index);
            boolean counted = false;
            long required = 0;
            for (int previous = 0; previous < costs.size(); previous++) {
                ItemStack other = costs.get(previous);
                if (!ItemStack.isSameItemSameComponents(other, cost)) continue;
                if (previous < index) counted = true;
                required += other.getCount();
            }
            if (counted) continue;
            long available = 0;
            for (ItemStack stack : player.getInventory().items) {
                if (ItemStack.isSameItemSameComponents(stack, cost)) {
                    available += stack.getCount();
                }
            }
            trades = Math.min(trades, (int) Math.min(Integer.MAX_VALUE, available / required));
        }
        return trades;
    }

    private static boolean consumeCosts(ServerPlayer player, List<ItemStack> costs, int trades, ItemStack result) {
        List<ItemStack> inventory = new ArrayList<>(player.getInventory().items.size());
        player.getInventory().items.forEach(stack -> inventory.add(stack.copy()));
        for (ItemStack cost : costs) {
            int remaining = Math.multiplyExact(cost.getCount(), trades);
            for (ItemStack stack : inventory) {
                if (remaining == 0) break;
                if (!ItemStack.isSameItemSameComponents(stack, cost)) continue;
                int consumed = Math.min(remaining, stack.getCount());
                stack.shrink(consumed);
                remaining -= consumed;
            }
            if (remaining > 0) return false;
        }
        if (!result.isEmpty() && !insertIntoInventory(result, inventory)) return false;
        for (int slot = 0; slot < inventory.size(); slot++) {
            player.getInventory().items.set(slot, inventory.get(slot));
        }
        player.getInventory().setChanged();
        return true;
    }

    private static boolean insertIntoInventory(ItemStack source, List<ItemStack> inventory) {
        ItemStack remaining = source.copy();
        for (ItemStack stack : inventory) {
            if (remaining.isEmpty()) break;
            if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, remaining)) {
                int moved = Math.min(remaining.getCount(), stack.getMaxStackSize() - stack.getCount());
                if (moved > 0) {
                    stack.grow(moved);
                    remaining.shrink(moved);
                }
            }
        }
        for (int slot = 0; slot < inventory.size() && !remaining.isEmpty(); slot++) {
            if (!inventory.get(slot).isEmpty()) continue;
            int moved = Math.min(remaining.getCount(), remaining.getMaxStackSize());
            ItemStack inserted = remaining.copy();
            inserted.setCount(moved);
            inventory.set(slot, inserted);
            remaining.shrink(moved);
        }
        return remaining.isEmpty();
    }

    private static ItemStack withTradeDetails(ItemStack source, List<ItemStack> costs, long price) {
        ItemStack display = source.copy();
        if (costs.isEmpty()) {
            if (price <= 0) return display;
            CompoundTag tag = display.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            tag.putLong(BUY_PRICE_TAG, price);
            display.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        } else {
            ItemLore lore = display.getOrDefault(DataComponents.LORE, ItemLore.EMPTY);
            for (ItemStack cost : costs) {
                Component line = Component.translatable("tooltip.trade.cost", cost.getCount(), cost.getHoverName()).withStyle(ChatFormatting.GRAY).withStyle(style -> style.withItalic(false));
                lore = lore.withLineAdded(line);
            }
            display.set(DataComponents.LORE, lore);
        }
        return display;
    }

    public enum SlotState {
        EMPTY, NPC_ITEM, BUYBACK
    }

    private record Buyback(ItemStack stack, long price) {}

    private static final class TradeSlot extends Slot {
        private TradeSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }
    }

    private static final class MoneyDisplaySlot extends Slot {
        private MoneyDisplaySlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        /// 仅保留服务端余额同步，界面自行绘制，不参与槽位显示和鼠标命中。
        @Override
        public boolean isActive() {
            return false;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }
    }
}
